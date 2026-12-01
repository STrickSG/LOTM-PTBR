package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodClawEntity;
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
 * Draws the claw slash: three arc-shaped wound ribbons in a plane (on a block face, on a creature's body or in the air).
 * Layers (from the bottom to the viewer, each drawn on both sides of the plane):
 *  1) ragged flesh edge (blood_chain) - wider than the wound, with uneven borders;
 *  2) void (claw_void) - almost black, with dark red smears;
 *  3) cracks spreading from the wounds (thin ribbons);
 *  4) glow (claw_glow, additive, RenderType.eyes): a wide faint halo and a bright thin vein in the centre,
 *     pulses, and flares on the slash head at the moment of the swipe.
 * On a miss (mode 0) only the glow layer is drawn - a short flash with no marks.
 */
public class BloodClawRenderer extends EntityRenderer<BloodClawEntity> {
    private static final ResourceLocation FLESH =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_chain.png");
    private static final ResourceLocation VOID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/claw_void.png");
    private static final ResourceLocation GLOW =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/claw_glow.png");

    private static final int SEGS = 28;
    private static final int CRACKS = 4;

    private VertexConsumer vc;
    private PoseStack.Pose pose;
    private int light;
    // plane basis relative to the entity position: centre and axes
    private float bx;
    private float by;
    private float bz;
    private float rX;
    private float rY;
    private float rZ;
    private float uX;
    private float uY;
    private float uZ;
    private float nX;
    private float nY;
    private float nZ;
    private float sc = 1.0F;
    private int cr = 255;
    private int cg = 255;
    private int cb = 255;
    private boolean useInten;
    private float iScale = 1.0F;
    private float fadeI = 1.0F;
    private float curSide = 1.0F;
    private float fAge;
    private float fOpen;

    private final float[] cx = new float[SEGS + 1];
    private final float[] cy = new float[SEGS + 1];
    private final float[] tx = new float[SEGS + 1];
    private final float[] ty = new float[SEGS + 1];
    private final float[] hw = new float[SEGS + 1];
    private final float[] jl = new float[SEGS + 1];
    private final float[] jr = new float[SEGS + 1];
    private final float[] inten = new float[SEGS + 1];
    private final float[] tmp = new float[2];

    public BloodClawRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodClawEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int mode = entity.getHitMode();
        this.fAge = entity.tickCount + partialTick;
        this.fOpen = BloodClawGeometry.openness(this.fAge, mode);
        if (this.fOpen <= 0.002F) {
            return;
        }
        // frame: for a slash on a creature - follows it
        BloodClawGeometry.Frame f = BloodClawGeometry.frame(entity, partialTick);
        Vec3 base = f.c().subtract(entity.position());
        this.bx = (float) base.x;
        this.by = (float) base.y;
        this.bz = (float) base.z;
        this.rX = (float) f.r().x;
        this.rY = (float) f.r().y;
        this.rZ = (float) f.r().z;
        this.uX = (float) f.u().x;
        this.uY = (float) f.u().y;
        this.uZ = (float) f.u().z;
        this.nX = (float) f.n().x;
        this.nY = (float) f.n().y;
        this.nZ = (float) f.n().z;
        this.sc = f.scale();
        this.fadeI = mode == 0 ? Mth.clamp((BloodClawEntity.MISS_LIFE - this.fAge) / 8.0F, 0.0F, 1.0F) : 1.0F;
        this.pose = poseStack.last();
        this.light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 6),
                Math.max(LightTexture.sky(packedLight), 6));

        if (mode != 0) {
            // 1) ragged flesh edge
            this.vc = buffer.getBuffer(RenderType.entityTranslucent(FLESH));
            this.useInten = false;
            setBase(150, 70, 70);
            drawClaws(1.8F, 0.004F, 3.0F);

            // 2) void + cracks
            this.vc = buffer.getBuffer(RenderType.entityTranslucent(VOID));
            setBase(255, 255, 255);
            drawClaws(1.0F, 0.010F, 2.0F);
            drawCracks(0.010F, 2.0F);
        }

        // 3) glow: halo, then a bright vein; on a hit the cracks glow too
        this.vc = buffer.getBuffer(RenderType.eyes(GLOW));
        this.useInten = true;
        this.iScale = 0.3F;
        drawClaws(2.4F, 0.014F, 1.0F);
        this.iScale = 1.0F;
        drawClaws(0.45F, 0.018F, 1.0F);
        if (mode != 0) {
            this.iScale = 0.8F;
            drawCracks(0.018F, 1.0F);
        }
        this.iScale = 1.0F;

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void setBase(int r, int g, int b) {
        this.cr = r;
        this.cg = g;
        this.cb = b;
    }

    /** Three arc-shaped wounds. wMul - how many times wider than the base wound width, off - layer offset from the plane. */
    private void drawClaws(float wMul, float off, float uvScale) {
        float jag = wMul > 1.5F ? 0.9F : 0.35F;
        for (int k = 0; k < BloodClawGeometry.CLAWS; k++) {
            float p = BloodClawGeometry.strike(k, this.fAge);
            if (p <= 0.0F) {
                continue;
            }
            int m = Mth.clamp((int) Math.ceil(p * SEGS), 1, SEGS);
            for (int i = 0; i <= m; i++) {
                float t = Math.min(p, (float) i / SEGS);
                BloodClawGeometry.point(k, t, this.tmp);
                this.cx[i] = this.tmp[0];
                this.cy[i] = this.tmp[1];
                BloodClawGeometry.tangent(k, t, this.tmp);
                this.tx[i] = this.tmp[0];
                this.ty[i] = this.tmp[1];
                // the head of a fresh swipe is pointed so the wound grows "tip first"
                float taper = p >= 1.0F ? 1.0F : Mth.clamp((p - t) / 0.12F, 0.1F, 1.0F);
                this.hw[i] = BloodClawGeometry.WMAX * BloodClawGeometry.profile(t) * taper * this.fOpen * wMul;
                this.jl[i] = 1.0F + (BloodClawGeometry.hash(k * 97 + i, 0) - 0.5F) * jag;
                this.jr[i] = 1.0F + (BloodClawGeometry.hash(k * 97 + i, 1) - 0.5F) * jag;
                float base = 0.55F + 0.45F * Mth.sin(this.fAge * 0.35F + k * 1.3F + t * 6.0F);
                float flash = p < 1.0F ? Mth.clamp(1.0F - (p - t) * 9.0F, 0.0F, 1.0F) : 0.0F;
                this.inten[i] = Math.min(1.3F, base + flash);
            }
            strip(m + 1, off, uvScale);
        }
    }

    /** Thin cracks spreading from the wounds after a swipe. */
    private void drawCracks(float off, float uvScale) {
        for (int k = 0; k < BloodClawGeometry.CLAWS; k++) {
            if (BloodClawGeometry.strike(k, this.fAge) < 1.0F) {
                continue;
            }
            for (int c = 0; c < CRACKS; c++) {
                float g = Mth.clamp((this.fAge - 8.0F - c * 2.0F - k) / 10.0F, 0.0F, 1.0F);
                if (g <= 0.0F) {
                    continue;
                }
                g = 1.0F - (1.0F - g) * (1.0F - g);
                int id = k * 13 + c;
                float t0 = 0.2F + 0.6F * BloodClawGeometry.hash(id, 7);
                BloodClawGeometry.point(k, t0, this.tmp);
                float bx0 = this.tmp[0];
                float by0 = this.tmp[1];
                BloodClawGeometry.tangent(k, t0, this.tmp);
                float sign = (c % 2 == 0) ? 1.0F : -1.0F;
                float ang = sign * (0.9F + 0.5F * BloodClawGeometry.hash(id, 11));
                float ca = Mth.cos(ang);
                float sa = Mth.sin(ang);
                float dx = this.tmp[0] * ca - this.tmp[1] * sa;
                float dy = this.tmp[0] * sa + this.tmp[1] * ca;
                float len = (0.28F + 0.35F * BloodClawGeometry.hash(id, 3)) * g;
                int segs = 6;
                for (int i = 0; i <= segs; i++) {
                    float u = (float) i / segs;
                    float jit = (BloodClawGeometry.hash(k * 131 + c * 17 + i, 5) - 0.5F) * 2.0F;
                    this.cx[i] = bx0 + dx * len * u - dy * jit * 0.05F * u;
                    this.cy[i] = by0 + dy * len * u + dx * jit * 0.05F * u;
                    this.tx[i] = dx;
                    this.ty[i] = dy;
                    this.hw[i] = 0.02F * (1.0F - u) * this.fOpen;
                    this.jl[i] = 1.0F;
                    this.jr[i] = 1.0F;
                    this.inten[i] = 0.6F;
                }
                strip(segs + 1, off, uvScale);
            }
        }
    }

    /** Ribbon from the filled arrays, on both sides of the plane. */
    private void strip(int count, float off, float uvScale) {
        for (int s = 0; s < 2; s++) {
            this.curSide = s == 0 ? 1.0F : -1.0F;
            float o = this.curSide * off;
            for (int i = 0; i < count - 1; i++) {
                put(i, true, o, uvScale);
                put(i, false, o, uvScale);
                put(i + 1, false, o, uvScale);
                put(i + 1, true, o, uvScale);
            }
        }
    }

    /** Ribbon vertex: left (left=true) or right edge at cross-section i. */
    private void put(int i, boolean left, float o, float uvScale) {
        float w = this.hw[i] * (left ? this.jl[i] : this.jr[i]);
        float sg = left ? 1.0F : -1.0F;
        // perpendicular to the tangent: (-ty, tx); the frame scale applies to both position and width
        float qx = (this.cx[i] - this.ty[i] * w * sg) * this.sc;
        float qy = (this.cy[i] + this.tx[i] * w * sg) * this.sc;
        if (this.useInten) {
            float in = Mth.clamp(this.inten[i] * this.iScale * this.fadeI, 0.0F, 1.0F);
            this.cr = (int) (255.0F * in);
            this.cg = (int) (50.0F * in);
            this.cb = (int) (40.0F * in);
        }
        float x = this.bx + this.rX * qx + this.uX * qy + this.nX * o;
        float y = this.by + this.rY * qx + this.uY * qy + this.nY * o;
        float z = this.bz + this.rZ * qx + this.uZ * qy + this.nZ * o;
        this.vc.addVertex(this.pose, x, y, z)
                .setColor(this.cr, this.cg, this.cb, 255)
                .setUv(left ? 0.0F : 1.0F, i * (1.0F / SEGS) * uvScale)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(this.light)
                .setNormal(this.pose, this.nX * this.curSide, this.nY * this.curSide, this.nZ * this.curSide);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodClawEntity entity) {
        return VOID;
    }
}
