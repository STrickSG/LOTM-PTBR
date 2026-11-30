package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodBladeEntity;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodShared;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Volumetric blood blade.
 *  - Main blade: 12-sided cross-section with a fuller (groove) in the centre and a thick ridge, serrated edges with teeth,
 *    "vertebra" thickenings along its length, a widened base and a curled hook at the tip.
 *  - Four smaller fangs around the base, leaning outward, growing slightly later than the main blade.
 *  - A blood mound at the base and six tentacle roots spreading over the ground.
 * Passes (each builds the same geometry): flesh (blood_chain), additive glow of the veins inside (blood_chain_glow)
 * and additive glow of the edges (claw_glow). The shape is static: only growth out of the ground and sinking back change.
 */
public class BloodBladeRenderer extends EntityRenderer<BloodBladeEntity> {
    private static final ResourceLocation FLESH =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_chain.png");
    private static final ResourceLocation VEINS =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_chain_glow.png");
    private static final ResourceLocation EDGES =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/claw_glow.png");

    /** Points in the blade cross-section. */
    private static final int PTS = 12;
    private static final int MAIN_RINGS = 40;
    private static final int FANG_RINGS = 20;

    /** Fangs: {angle from the "outward" direction, degrees; distance from the base; scale; growth delay, ticks}. */
    private static final float[][] FANGS = {
            {-72.0F, 0.46F, 0.42F, 1.5F},
            {78.0F, 0.48F, 0.36F, 2.5F},
            {172.0F, 0.42F, 0.30F, 3.5F},
            {-128.0F, 0.40F, 0.26F, 4.5F}
    };
    private static final int ROOTS = 6;

    // blade cross-sections in local coordinates (x - across, y - up, z - away from the caster)
    private final float[] lx = new float[(MAIN_RINGS + 1) * PTS];
    private final float[] ly = new float[(MAIN_RINGS + 1) * PTS];
    private final float[] lz = new float[(MAIN_RINGS + 1) * PTS];
    private final float[] ringCx = new float[MAIN_RINGS + 1];
    private final float[] ringCz = new float[MAIN_RINGS + 1];
    // mound
    private final float[] mx = new float[7 * 15];
    private final float[] my = new float[7 * 15];
    private final float[] mz = new float[7 * 15];

    private VertexConsumer vc;
    private PoseStack.Pose pose;
    private int light;
    private int pass;
    private float fAge;
    // frame of the current blade: base offset and directions (forward - outward, "side" - across)
    private float baseX;
    private float baseZ;
    private float frX;
    private float frZ;
    private float sdX;
    private float sdZ;

    public BloodBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodBladeEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.fAge = entity.tickCount + partialTick;
        float h = entity.height(this.fAge);
        if (h < 0.02F) {
            return;
        }
        float g = h / BloodBladeEntity.HEIGHT;

        float yaw = entity.getYRot() * Mth.DEG_TO_RAD;
        float fx = -Mth.sin(yaw);
        float fz = Mth.cos(yaw);
        this.pose = poseStack.last();
        this.light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 6),
                Math.max(LightTexture.sky(packedLight), 6));

        // pass 0: flesh
        this.vc = buffer.getBuffer(RenderType.entityTranslucent(FLESH));
        this.pass = 0;
        drawAll(entity, g, fx, fz);

        // pass 1: glowing veins inside
        this.vc = buffer.getBuffer(RenderType.eyes(VEINS));
        this.pass = 1;
        drawAll(entity, g, fx, fz);

        // pass 2: glowing edges
        this.vc = buffer.getBuffer(RenderType.eyes(EDGES));
        this.pass = 2;
        drawAll(entity, g, fx, fz);

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void setFrame(float bx, float bz, float fx, float fz) {
        this.baseX = bx;
        this.baseZ = bz;
        this.frX = fx;
        this.frZ = fz;
        this.sdX = -fz;
        this.sdZ = fx;
    }

    private void drawAll(BloodBladeEntity entity, float g, float fx, float fz) {
        if (this.pass != 2) {
            setFrame(0.0F, 0.0F, fx, fz);
            drawMound(g);
            drawRoots(g);
        }
        // fangs around the base
        for (float[] fang : FANGS) {
            float gf = entity.height(this.fAge - fang[3]) / BloodBladeEntity.HEIGHT * fang[2];
            float a = fang[0] * Mth.DEG_TO_RAD;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float dx = fx * ca - fz * sa;
            float dz = fx * sa + fz * ca;
            float dist = fang[1] * Math.min(1.0F, g * 2.0F);
            setFrame(dx * dist, dz * dist, dx, dz);
            drawBlade(gf, 2.2F, FANG_RINGS, false);
        }
        // main blade
        setFrame(0.0F, 0.0F, fx, fz);
        drawBlade(g, 1.0F, MAIN_RINGS, true);
    }

    // ------------------------------------------------------------------ blade

    private static float saw(float x) {
        return x - (float) Math.floor(x);
    }

    /** Blade (main or fang): gEff - growth (including scale), leanMul - outward lean multiplier. */
    private void drawBlade(float gEff, float leanMul, int rings, boolean teeth) {
        if (gEff < 0.02F) {
            return;
        }
        float hh = BloodBladeEntity.HEIGHT;
        for (int i = 0; i <= rings; i++) {
            float s = (float) i / rings;
            float w = BloodBladeEntity.halfWidth(s) * gEff;
            // "vertebra" thickenings along the length: the blade volume is not uniform
            float t = BloodBladeEntity.halfThick(s) * gEff * (1.0F + 0.12F * (0.5F + 0.5F * Mth.cos(s * Mth.TWO_PI * 5.0F)));
            float x0 = BloodBladeEntity.curveX(s) * gEff;
            float z0 = BloodBladeEntity.leanZ(s) * gEff * leanMul;
            float y = s * hh * gEff;
            // serrated edges with teeth of varying pitch on the left and right
            float wl = teeth ? w * (1.0F + 0.16F * saw(s * 9.0F)) : w;
            float wr = teeth ? w * (1.0F + 0.12F * saw(s * 7.0F + 0.35F)) : w;
            int b = i * PTS;
            set(b, x0 - wl, y, z0);                       // left edge
            set(b + 1, x0 - 0.6F * wl, y, z0 + 0.8F * t);
            set(b + 2, x0 - 0.2F * wl, y, z0 + 1.0F * t);
            set(b + 3, x0, y, z0 + 0.6F * t);             // fuller (groove)
            set(b + 4, x0 + 0.2F * wr, y, z0 + 1.0F * t);
            set(b + 5, x0 + 0.6F * wr, y, z0 + 0.8F * t);
            set(b + 6, x0 + wr, y, z0);                   // right edge
            set(b + 7, x0 + 0.6F * wr, y, z0 - 0.8F * t);
            set(b + 8, x0 + 0.2F * wr, y, z0 - 1.0F * t);
            set(b + 9, x0, y, z0 - 0.6F * t);             // fuller on the back side
            set(b + 10, x0 - 0.2F * wl, y, z0 - 1.0F * t);
            set(b + 11, x0 - 0.6F * wl, y, z0 - 0.8F * t);
            this.ringCx[i] = x0;
            this.ringCz[i] = z0;
        }

        for (int j = 0; j < PTS; j++) {
            int j1 = (j + 1) % PTS;
            for (int i = 0; i < rings; i++) {
                int a0 = i * PTS + j;
                int a1 = i * PTS + j1;
                int b1 = (i + 1) * PTS + j1;
                int b0 = (i + 1) * PTS + j;

                // face normal in the cross-section plane: perpendicular to the edge, away from the centre line
                float ex = this.lx[a1] - this.lx[a0];
                float ez = this.lz[a1] - this.lz[a0];
                float nxl = ez;
                float nzl = -ex;
                float cxm = (this.lx[a0] + this.lx[a1]) * 0.5F - this.ringCx[i];
                float czm = (this.lz[a0] + this.lz[a1]) * 0.5F - this.ringCz[i];
                if (nxl * cxm + nzl * czm < 0.0F) {
                    nxl = -nxl;
                    nzl = -nzl;
                }
                float nl = Mth.sqrt(nxl * nxl + nzl * nzl);
                if (nl > 1.0E-6F) {
                    nxl /= nl;
                    nzl /= nl;
                }

                float u0 = (float) j / PTS * 2.0F;
                float u1 = (float) (j + 1) / PTS * 2.0F;
                float v0 = (float) i / rings * hh * gEff * 0.9F;
                float v1 = (float) (i + 1) / rings * hh * gEff * 0.9F;
                boolean e0 = (j == 0 || j == 6);
                boolean e1 = (j1 == 0 || j1 == 6);
                vtx(this.lx[a0], this.ly[a0], this.lz[a0], nxl, 0.0F, nzl, u0, v0, e0);
                vtx(this.lx[a1], this.ly[a1], this.lz[a1], nxl, 0.0F, nzl, u1, v0, e1);
                vtx(this.lx[b1], this.ly[b1], this.lz[b1], nxl, 0.0F, nzl, u1, v1, e1);
                vtx(this.lx[b0], this.ly[b0], this.lz[b0], nxl, 0.0F, nzl, u0, v1, e0);
            }
        }
    }

    private void set(int idx, float x, float y, float z) {
        this.lx[idx] = x;
        this.ly[idx] = y;
        this.lz[idx] = z;
    }

    // ------------------------------------------------------------------ mound at the base

    private void drawMound(float g) {
        float gm = Math.min(1.0F, g * 2.5F);
        if (gm < 0.05F) {
            return;
        }
        float radius = 0.62F * gm;
        float height = 0.30F * gm;
        int rings = 5;
        int sides = 14;
        for (int i = 0; i <= rings; i++) {
            float phi = Mth.HALF_PI * i / rings;
            for (int j = 0; j <= sides; j++) {
                int jj = j % sides;
                float ang = Mth.TWO_PI * jj / sides;
                // uneven "bulges" toward the edge
                float lump = 1.0F + 0.3F * (BloodShared.hash(i * 31 + jj, 3) - 0.5F) * ((float) i / rings);
                float r = radius * Mth.sin(phi) * lump;
                int k = i * (sides + 1) + j;
                this.mx[k] = r * Mth.cos(ang);
                this.my[k] = height * Mth.cos(phi);
                this.mz[k] = r * Mth.sin(ang);
            }
        }
        int stride = sides + 1;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sides; j++) {
                int a0 = i * stride + j;
                int a1 = a0 + 1;
                int b1 = (i + 1) * stride + j + 1;
                int b0 = (i + 1) * stride + j;
                moundVertex(a0, radius, height, j, i);
                moundVertex(a1, radius, height, j + 1, i);
                moundVertex(b1, radius, height, j + 1, i + 1);
                moundVertex(b0, radius, height, j, i + 1);
            }
        }
    }

    private void moundVertex(int k, float radius, float height, int j, int i) {
        // ellipsoid normal
        float nx = this.mx[k] / (radius * radius);
        float ny = this.my[k] / (height * height);
        float nz = this.mz[k] / (radius * radius);
        float l = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (l > 1.0E-6F) {
            nx /= l;
            ny /= l;
            nz /= l;
        }
        vtx(this.mx[k], this.my[k], this.mz[k], nx, ny, nz, j / 14.0F * 3.0F, i * 0.4F, false);
    }

    // ------------------------------------------------------------------ tentacle roots along the ground

    private void drawRoots(float g) {
        float gr = Mth.clamp(g * 1.6F, 0.0F, 1.0F);
        if (gr < 0.05F) {
            return;
        }
        int segs = 8;
        int sides = 6;
        for (int r = 0; r < ROOTS; r++) {
            float ang = Mth.TWO_PI * r / ROOTS + 0.35F + 0.3F * BloodShared.hash(r, 1);
            float len = (0.9F + 0.7F * BloodShared.hash(r, 2)) * gr;
            Vec3[] pts = new Vec3[segs + 1];
            float[] rad = new float[segs + 1];
            for (int k = 0; k <= segs; k++) {
                float t = (float) k / segs;
                float dist = 0.4F + len * t;
                // the root rises in an arc and lies down on the ground
                float y = 0.36F * Mth.sin(Mth.PI * (float) Math.pow(t, 0.7)) * (1.0F - 0.55F * t) * gr + 0.04F;
                pts[k] = new Vec3(Mth.cos(ang) * dist, y, Mth.sin(ang) * dist);
                rad[k] = (0.13F * (float) Math.pow(1.0F - t, 0.85) + 0.012F) * gr;
            }
            for (int k = 0; k < segs; k++) {
                Vec3 t0 = tangent(pts, k);
                Vec3 t1 = tangent(pts, k + 1);
                Vec3 a0 = frameU(t0);
                Vec3 a1 = frameU(t1);
                Vec3 b0 = t0.cross(a0);
                Vec3 b1 = t1.cross(a1);
                for (int j = 0; j < sides; j++) {
                    double p0 = Math.PI * 2.0 * j / sides;
                    double p1 = Math.PI * 2.0 * (j + 1) / sides;
                    Vec3 n00 = a0.scale(Math.cos(p0)).add(b0.scale(Math.sin(p0)));
                    Vec3 n01 = a0.scale(Math.cos(p1)).add(b0.scale(Math.sin(p1)));
                    Vec3 n10 = a1.scale(Math.cos(p0)).add(b1.scale(Math.sin(p0)));
                    Vec3 n11 = a1.scale(Math.cos(p1)).add(b1.scale(Math.sin(p1)));
                    float uA = (float) j / sides;
                    float uB = (float) (j + 1) / sides;
                    float vA = k * 0.3F;
                    float vB = (k + 1) * 0.3F;
                    rootVertex(pts[k], n00, rad[k], uA, vA);
                    rootVertex(pts[k], n01, rad[k], uB, vA);
                    rootVertex(pts[k + 1], n11, rad[k + 1], uB, vB);
                    rootVertex(pts[k + 1], n10, rad[k + 1], uA, vB);
                }
            }
        }
    }

    private void rootVertex(Vec3 c, Vec3 n, float r, float u, float v) {
        vtx((float) (c.x + n.x * r), (float) (c.y + n.y * r), (float) (c.z + n.z * r),
                (float) n.x, (float) n.y, (float) n.z, u, v, false);
    }

    private static Vec3 tangent(Vec3[] p, int k) {
        Vec3 a = p[Math.max(0, k - 1)];
        Vec3 b = p[Math.min(p.length - 1, k + 1)];
        Vec3 t = b.subtract(a);
        return t.lengthSqr() < 1.0E-10 ? new Vec3(1.0, 0.0, 0.0) : t.normalize();
    }

    private static Vec3 frameU(Vec3 t) {
        Vec3 ref = Math.abs(t.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
        return t.cross(ref).normalize();
    }

    // ------------------------------------------------------------------ vertex

    /**
     * Vertex in the local coordinates of the current frame (x - across, y - up, z - away from the caster).
     * edge - the vertex lies on the blade edge (for the edge glow pass).
     */
    private void vtx(float x, float y, float z, float nx, float ny, float nz, float u, float v, boolean edge) {
        float wx = this.baseX + this.sdX * x + this.frX * z;
        float wz = this.baseZ + this.sdZ * x + this.frZ * z;
        float wnx = this.sdX * nx + this.frX * nz;
        float wnz = this.sdZ * nx + this.frZ * nz;
        if (this.pass == 0) {
            this.vc.addVertex(this.pose, wx, y, wz)
                    .setColor(190, 130, 130, 255)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(this.light)
                    .setNormal(this.pose, wnx, ny, wnz);
        } else if (this.pass == 1) {
            this.vc.addVertex(this.pose, wx + wnx * 0.008F, y + ny * 0.008F, wz + wnz * 0.008F)
                    .setColor(217, 51, 38, 255)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(this.light)
                    .setNormal(this.pose, wnx, ny, wnz);
        } else {
            this.vc.addVertex(this.pose, wx + wnx * 0.012F, y + ny * 0.012F, wz + wnz * 0.012F)
                    .setColor(255, 50, 40, 255)
                    .setUv(edge ? 0.5F : 0.04F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(this.light)
                    .setNormal(this.pose, wnx, ny, wnz);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BloodBladeEntity entity) {
        return FLESH;
    }
}
