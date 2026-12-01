package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodChainEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the blood chain. Geometry (two passes: flesh and vein glow):
 *  - links: oval tori rotated alternately by 90 degrees, with spikes on every third one;
 *  - artery: a thin tube threaded through all the links, swells in time with the pulse;
 *  - shackle ring with spikes on the target and a spiked "bud" on the owner's chest.
 * Pass 1 - opaque flesh with veins (blood_chain texture), pass 2 - additive vein glow
 * (blood_chain_glow, RenderType.eyes), whose brightness is modulated by the pulse wave running along the chain.
 */
public class BloodChainRenderer extends EntityRenderer<BloodChainEntity> {
    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_chain.png");
    private static final ResourceLocation GLOW =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_chain_glow.png");

    private static final int MAX_LINKS = 128;
    private static final int MAX_SECTIONS = MAX_LINKS * 2 + 2;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    // frame state
    private VertexConsumer vc;
    private PoseStack.Pose pose;
    private double ox;
    private double oy;
    private double oz;
    private int light;
    private int cr;
    private int cg;
    private int cb;
    private int ca;

    private float fAge;
    private float fBrk;
    private float fU;
    private int fShoot;
    private Vec3 fA;
    private Vec3 fB;
    private double fLen;
    private float fBeat;
    private boolean fGrounded;
    private Vec3 fWaist;

    // links
    private int n;
    private final Vec3[] lc = new Vec3[MAX_LINKS];
    private final Vec3[] lt = new Vec3[MAX_LINKS];
    private final Vec3[] l1 = new Vec3[MAX_LINKS];
    private final Vec3[] l2 = new Vec3[MAX_LINKS];
    private final float[] lpulse = new float[MAX_LINKS];
    private final float[] lscale = new float[MAX_LINKS];

    // mesh buffer (torus / tube)
    private final double[] mx = new double[2048];
    private final double[] my = new double[2048];
    private final double[] mz = new double[2048];
    private final float[] mnx = new float[2048];
    private final float[] mny = new float[2048];
    private final float[] mnz = new float[2048];
    private final float[] mu = new float[2048];
    private final float[] mv = new float[2048];

    public BloodChainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodChainEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Entity owner = entity.owner();
        Entity target = entity.target();
        int shoot = entity.getShoot();
        if (target == null || (owner == null && !entity.isGrounded()) || shoot <= 0) {
            return;
        }
        float age = entity.tickCount + partialTick;
        int end = entity.getEndTick();
        float brk = end < 0 ? 0.0F : Mth.clamp((age - end) / BloodChainEntity.BREAK_TICKS, 0.0F, 1.0F);
        if (brk >= 1.0F) {
            return;
        }
        Vec3 a = entity.startPoint(partialTick);
        Vec3 b = entity.endPoint(partialTick);
        double len = a.distanceTo(b);
        if (len < 0.3) {
            return;
        }

        this.fAge = age;
        this.fBrk = brk;
        this.fU = Mth.clamp(age / shoot, 0.0F, 1.0F);
        this.fShoot = shoot;
        this.fA = a;
        this.fB = b;
        this.fLen = len;
        this.fBeat = 0.85F + 0.15F * Mth.sin(age * BloodChainEntity.PULSE_W);
        this.fGrounded = entity.isGrounded();
        this.fWaist = entity.waistPoint(partialTick);

        Vec3 origin = entity.position();
        this.ox = origin.x;
        this.oy = origin.y;
        this.oz = origin.z;
        this.pose = poseStack.last();
        this.light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 8),
                Math.max(LightTexture.sky(packedLight), 8));

        prepareLinks();

        // pass 1: flesh with veins
        this.vc = buffer.getBuffer(RenderType.entityTranslucent(TEX));
        drawAll(false, target);

        // pass 2: additive vein glow, pulses as a wave
        this.vc = buffer.getBuffer(RenderType.eyes(GLOW));
        drawAll(true, target);

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    // ------------------------------------------------------------------ link preparation

    private Vec3 curve(float s) {
        return BloodChainEntity.curvePoint(this.fA, this.fB, s, this.fAge, this.fShoot, this.fGrounded);
    }

    private static Vec3 perp(Vec3 t) {
        Vec3 ref = Math.abs(t.y) < 0.95 ? UP : new Vec3(1.0, 0.0, 0.0);
        return t.cross(ref).normalize();
    }

    private static float pulse(float sAbs, float age) {
        float v = 0.5F + 0.5F * Mth.sin(sAbs * BloodChainEntity.PULSE_K - age * BloodChainEntity.PULSE_W);
        return v * v * v;
    }

    private static float hash(int a) {
        int h = a * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535.0F;
    }

    private void prepareLinks() {
        this.n = Mth.clamp(Math.round((float) (this.fLen / BloodChainEntity.LINK_PITCH)), 2, MAX_LINKS);
        for (int i = 0; i < this.n; i++) {
            float s = (i + 0.5F) / this.n;
            Vec3 p = curve(s);
            Vec3 t = curve(Math.min(1.0F, s + 0.01F)).subtract(curve(Math.max(0.0F, s - 0.01F)));
            t = t.lengthSqr() < 1.0E-10 ? this.fB.subtract(this.fA).normalize() : t.normalize();
            Vec3 n1 = perp(t);
            this.lc[i] = p;
            this.lt[i] = t;
            this.l1[i] = n1;
            this.l2[i] = t.cross(n1);
            this.lpulse[i] = pulse(s * (float) this.fLen, this.fAge);

            // a link "pops out" with a slight overshoot when the chain head reaches it
            float grow = Mth.clamp((this.fU - s) * this.n * 0.35F, 0.0F, 1.0F);
            float sc = grow + 0.25F * Mth.sin(grow * Mth.PI);
            // on disintegration the links scatter at random
            float f = Mth.clamp(1.0F - (this.fBrk * 1.5F - hash(i) * 0.5F), 0.0F, 1.0F);
            this.lscale[i] = sc * f;
        }
    }

    // ------------------------------------------------------------------ drawing

    private void setCol(boolean glow, float pulse, float fade) {
        if (glow) {
            float i = Mth.clamp((0.1F + 0.9F * pulse) * this.fBeat * fade, 0.0F, 1.0F);
            this.cr = (int) (255.0F * i);
            this.cg = (int) (55.0F * i);
            this.cb = (int) (45.0F * i);
            this.ca = 255;
        } else {
            this.cr = Mth.clamp((int) (140.0F + 115.0F * pulse), 0, 255);
            this.cg = Mth.clamp((int) (50.0F + 60.0F * pulse), 0, 255);
            this.cb = Mth.clamp((int) (50.0F + 55.0F * pulse), 0, 255);
            this.ca = 255;
        }
    }

    private void drawAll(boolean glow, Entity target) {
        // ---- links ----
        for (int i = 0; i < this.n; i++) {
            float sc = this.lscale[i];
            if (sc < 0.02F) {
                continue;
            }
            Vec3 axisA = this.lt[i];
            Vec3 axisB = (i % 2 == 0) ? this.l1[i] : this.l2[i];
            setCol(glow, this.lpulse[i], 1.0F);
            torus(this.lc[i], axisA, axisB, 0.30 * sc, 0.17 * sc, 0.062 * sc, 10, 5, 2.0F, i * 0.37F);
            if (!glow && i % 3 == 0) {
                // spikes on the sides of the link
                cone(this.lc[i].add(axisB.scale(0.17 * sc + 0.04)), axisB, 0.22 * sc, 0.05 * sc, 5);
                cone(this.lc[i].subtract(axisB.scale(0.17 * sc + 0.04)), axisB.scale(-1.0), 0.22 * sc, 0.05 * sc, 5);
            }
        }

        // ---- artery: a tube along the chain, swells in time with the pulse ----
        int sections = Math.min(MAX_SECTIONS, this.n * 2 + 1);
        int count = 0;
        Vec3[] pts = new Vec3[sections];
        Vec3[] tans = new Vec3[sections];
        float[] rad = new float[sections];
        float[] pul = new float[sections];
        for (int k = 0; k < sections; k++) {
            float s = (float) k / (sections - 1) * this.fU;
            Vec3 p = curve(s);
            Vec3 t = curve(Math.min(1.0F, s + 0.01F)).subtract(curve(Math.max(0.0F, s - 0.01F)));
            t = t.lengthSqr() < 1.0E-10 ? this.fB.subtract(this.fA).normalize() : t.normalize();
            float pl = pulse(s * (float) this.fLen, this.fAge);
            pts[count] = p;
            tans[count] = t;
            pul[count] = pl;
            rad[count] = (0.028F + 0.03F * pl) * (1.0F - this.fBrk);
            count++;
        }
        if (count >= 2) {
            tube(pts, tans, rad, pul, count, 5, glow);
        }

        // ---- shackle ring on the target ----
        float ra = Mth.clamp((this.fAge - (this.fShoot - 1)) / 4.0F, 0.0F, 1.0F);
        if (ra > 0.0F) {
            float rs = (ra + 0.25F * Mth.sin(ra * Mth.PI)) * (1.0F - this.fBrk);
            Vec3 waist = this.fWaist;
            double r = BloodChainEntity.ringRadius(target) * rs;
            double ang = 0.0;                      // the ring is stationary
            Vec3 ra1 = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
            Vec3 rb1 = new Vec3(-Math.sin(ang), 0.0, Math.cos(ang));
            setCol(glow, 0.55F, 1.0F - this.fBrk);
            torus(waist, ra1, rb1, r, r, 0.09 * rs, 20, 6, 4.0F, 0.0F);
            if (!glow) {
                setCol(false, 0.3F, 1.0F);
                for (int k = 0; k < 8; k++) {
                    double th = ang + Math.PI * 2.0 * k / 8.0;
                    Vec3 radial = ra1.scale(Math.cos(th - ang)).add(rb1.scale(Math.sin(th - ang)));
                    Vec3 dir = radial.scale(0.85).add(0.0, (k % 2 == 0 ? 0.5 : -0.5), 0.0).normalize();
                    cone(waist.add(radial.scale(r)), dir, 0.3 * rs, 0.075 * rs, 5);
                }
            }
        }

        // ---- "bud" on the owner's chest: ring + spikes pointing forward ----
        float bg = Mth.clamp(this.fAge / 3.0F, 0.0F, 1.0F);
        float bs = (bg + 0.25F * Mth.sin(bg * Mth.PI)) * (1.0F - this.fBrk);
        if (bs > 0.02F) {
            // for a chain from a domain the "bud" is a root that pierced the surface: the ring lies flat, the spikes point up
            Vec3 dir0 = this.fGrounded ? UP : this.fB.subtract(this.fA).normalize();
            Vec3 n1 = perp(dir0);
            Vec3 n2 = dir0.cross(n1);
            setCol(glow, 0.6F, 1.0F - this.fBrk);
            torus(this.fA, n1, n2, 0.22 * bs, 0.22 * bs, 0.06 * bs, 14, 5, 3.0F, 0.0F);
            if (!glow) {
                setCol(false, 0.3F, 1.0F);
                for (int k = 0; k < 5; k++) {
                    double th = Math.PI * 2.0 * k / 5.0;
                    Vec3 radial = n1.scale(Math.cos(th)).add(n2.scale(Math.sin(th)));
                    Vec3 dir = dir0.scale(0.8).add(radial.scale(0.5)).normalize();
                    cone(this.fA.add(radial.scale(0.22 * bs)), dir, 0.28 * bs, 0.06 * bs, 5);
                }
            }
        }
    }

    private Vec3 waistOf(Entity target) {
        return BloodChainEntity.chestOf(target, 1.0F, 0.5F);
    }

    // ------------------------------------------------------------------ primitives

    private void vtx(double x, double y, double z, float u, float v, float nx, float ny, float nz) {
        this.vc.addVertex(this.pose, (float) (x - this.ox), (float) (y - this.oy), (float) (z - this.oz))
                .setColor(this.cr, this.cg, this.cb, this.ca)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(this.light)
                .setNormal(this.pose, nx, ny, nz);
    }

    private void emitMesh(int i) {
        vtx(this.mx[i], this.my[i], this.mz[i], this.mu[i], this.mv[i], this.mnx[i], this.mny[i], this.mnz[i]);
    }

    /** Oval torus: an ellipse a x b in the (A, B) plane, with a tube cross-section of radius tube. */
    private void torus(Vec3 c, Vec3 A, Vec3 B, double a, double b, double tube,
                       int segs, int sides, float uRep, float vOff) {
        Vec3 W = A.cross(B);
        int idx = 0;
        for (int i = 0; i <= segs; i++) {
            double th = Math.PI * 2.0 * i / segs;
            double ct = Math.cos(th);
            double st = Math.sin(th);
            Vec3 p = c.add(A.scale(a * ct)).add(B.scale(b * st));
            Vec3 nn = A.scale(b * ct).add(B.scale(a * st)).normalize();
            for (int j = 0; j <= sides; j++) {
                double ph = Math.PI * 2.0 * j / sides;
                Vec3 nrm = nn.scale(Math.cos(ph)).add(W.scale(Math.sin(ph)));
                Vec3 pos = p.add(nrm.scale(tube));
                this.mx[idx] = pos.x;
                this.my[idx] = pos.y;
                this.mz[idx] = pos.z;
                this.mnx[idx] = (float) nrm.x;
                this.mny[idx] = (float) nrm.y;
                this.mnz[idx] = (float) nrm.z;
                this.mu[idx] = uRep * i / segs;
                this.mv[idx] = (float) j / sides + vOff;
                idx++;
            }
        }
        int stride = sides + 1;
        for (int i = 0; i < segs; i++) {
            for (int j = 0; j < sides; j++) {
                int a0 = i * stride + j;
                int b0 = (i + 1) * stride + j;
                emitMesh(a0);
                emitMesh(a0 + 1);
                emitMesh(b0 + 1);
                emitMesh(b0);
            }
        }
    }

    /** Cone spike: base point base, direction dir, length and base radius. */
    private void cone(Vec3 base, Vec3 dir, double length, double radius, int sides) {
        if (length < 0.01) {
            return;
        }
        Vec3 d = dir.normalize();
        Vec3 u = perp(d);
        Vec3 w = d.cross(u);
        Vec3 tip = base.add(d.scale(length));
        for (int j = 0; j < sides; j++) {
            double a0 = Math.PI * 2.0 * j / sides;
            double a1 = Math.PI * 2.0 * (j + 1) / sides;
            Vec3 n0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
            Vec3 n1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            Vec3 p0 = base.add(n0.scale(radius));
            Vec3 p1 = base.add(n1.scale(radius));
            Vec3 nm = n0.add(n1).scale(0.5).add(d.scale(0.4));
            float nx = (float) nm.x;
            float ny = (float) nm.y;
            float nz = (float) nm.z;
            vtx(p0.x, p0.y, p0.z, 0.0F, 0.0F, (float) n0.x, (float) n0.y, (float) n0.z);
            vtx(p1.x, p1.y, p1.z, 1.0F, 0.0F, (float) n1.x, (float) n1.y, (float) n1.z);
            vtx(tip.x, tip.y, tip.z, 1.0F, 1.0F, nx, ny, nz);
            vtx(tip.x, tip.y, tip.z, 0.0F, 1.0F, nx, ny, nz);
        }
    }

    /** Tube along a polyline (the artery). Colour and brightness follow the pulse at each section. */
    private void tube(Vec3[] pts, Vec3[] tans, float[] rad, float[] pul, int count, int sides, boolean glow) {
        int idx = 0;
        for (int k = 0; k < count; k++) {
            Vec3 n1 = perp(tans[k]);
            Vec3 n2 = tans[k].cross(n1);
            for (int j = 0; j <= sides; j++) {
                double ph = Math.PI * 2.0 * j / sides;
                Vec3 nrm = n1.scale(Math.cos(ph)).add(n2.scale(Math.sin(ph)));
                Vec3 pos = pts[k].add(nrm.scale(rad[k]));
                this.mx[idx] = pos.x;
                this.my[idx] = pos.y;
                this.mz[idx] = pos.z;
                this.mnx[idx] = (float) nrm.x;
                this.mny[idx] = (float) nrm.y;
                this.mnz[idx] = (float) nrm.z;
                this.mu[idx] = (float) j / sides;
                this.mv[idx] = k * 0.15F;
                idx++;
            }
        }
        int stride = sides + 1;
        for (int k = 0; k < count - 1; k++) {
            for (int j = 0; j < sides; j++) {
                int a0 = k * stride + j;
                int b0 = (k + 1) * stride + j;
                // section colour follows the pulse (for the artery the colour changes from section to section)
                setCol(glow, pul[k], 1.0F - this.fBrk);
                emitMesh(a0);
                emitMesh(a0 + 1);
                setCol(glow, pul[k + 1], 1.0F - this.fBrk);
                emitMesh(b0 + 1);
                emitMesh(b0);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BloodChainEntity entity) {
        return TEX;
    }
}
