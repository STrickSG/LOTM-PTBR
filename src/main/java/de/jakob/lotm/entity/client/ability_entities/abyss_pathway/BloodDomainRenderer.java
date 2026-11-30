package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodDomainEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Blood that washes over blocks. The world is split into 0.5 x 0.5 block cells using real collisions:
 *  1) blood layer: the top lies on the block's top face + thickness (waves, boiling), and at edges and on ledges -
 *     walls down which the blood runs;
 *  2) foam: a translucent layer parallel to the top, with bubbles;
 *  3) stain: a melting rim of blood on the ground just beyond the area edge (the blood "spreads" further);
 *  4) film: on block walls rising above the blood, blood clings with tongues crawling upward.
 *
 * Against flicker (z-fighting): no surface lies in the plane of a block face - walls are shifted by
 * WALL_OFFSET into the air, the stain is raised above the ground, the foam is parallel to the top (and does not intersect it with waves).
 */
public class BloodDomainRenderer extends EntityRenderer<BloodDomainEntity> {
    private static final ResourceLocation POOL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_pool.png");
    private static final ResourceLocation FILM_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_film.png");

    private static final int SUBS = BloodDomainEntity.SUBS;
    private static final float CELL = 0.5F;
    /** How far walls and film are moved away from the block face plane. */
    private static final float WALL_OFFSET = 0.012F;
    /** Width of the stain rim beyond the area edge. */
    private static final float STAIN_WIDTH = 1.0F;
    /** Wave height on the surface. */
    private static final float AMP = 0.07F;
    /** How far the foam is raised above the blood layer. */
    private static final float FOAM_LIFT = 0.035F;

    private static final int[] DI = {1, -1, 0, 0};
    private static final int[] DJ = {0, 0, 1, -1};

    private final boolean[] inPool = new boolean[SUBS * SUBS];
    private final float[] dist = new float[SUBS * SUBS];
    private final float[] ground = new float[SUBS * SUBS];
    private final float[] top = new float[SUBS * SUBS];

    // parameters of the current pass
    private VertexConsumer vc;
    private PoseStack.Pose pose;
    private int light;
    private float t;
    private float uvScale;
    private float du;
    private float dv;
    private int alpha;
    private int tr;
    private int tg;
    private int tb;

    public BloodDomainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodDomainEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        float radius = BloodDomainEntity.RADIUS * entity.growth(age);
        float env = entity.visibility(age);
        if (radius < 0.3F || env <= 0.0F) {
            return;
        }

        double ex = entity.getX();
        double ez = entity.getZ();
        int sx0 = entity.subOriginX();
        int sz0 = entity.subOriginZ();

        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                int k = j * SUBS + i;
                double cx = (sx0 + i) * 0.5 + 0.25 - ex;
                double cz = (sz0 + j) * 0.5 + 0.25 - ez;
                double d = Math.sqrt(cx * cx + cz * cz);
                this.dist[k] = (float) d;
                this.inPool[k] = d < radius;
                this.ground[k] = entity.groundRelSub(sx0 + i, sz0 + j);
                this.top[k] = this.ground[k] + BloodDomainEntity.thickness(d);
            }
        }

        this.light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 5),
                Math.max(LightTexture.sky(packedLight), 5));
        this.pose = poseStack.last();
        this.t = age;

        // ---------- pass A: blood texture (layer, stain, foam) ----------
        this.vc = buffer.getBuffer(RenderType.entityTranslucent(POOL_TEXTURE));

        // blood layer: top + walls
        this.uvScale = 0.12F;
        this.du = 0.004F;
        this.dv = 0.006F;
        setTint(205, 160, 160);
        setAlpha(env * 0.98F);
        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                int k = j * SUBS + i;
                if (!this.inPool[k]) {
                    continue;
                }
                float lx = (float) ((sx0 + i) * 0.5 - ex);
                float lz = (float) ((sz0 + j) * 0.5 - ez);
                topQuad(lx, lz, this.top[k], 0.0F);
                for (int d = 0; d < 4; d++) {
                    poolWall(i, j, k, d, lx, lz);
                }
            }
        }

        // stain on the ground beyond the area edge
        setTint(150, 100, 100);
        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                int k = j * SUBS + i;
                if (this.inPool[k] || this.dist[k] >= radius + STAIN_WIDTH) {
                    continue;
                }
                float f = 1.0F - (this.dist[k] - radius) / STAIN_WIDTH;
                setAlpha(env * 0.75F * f);
                float lx = (float) ((sx0 + i) * 0.5 - ex);
                float lz = (float) ((sz0 + j) * 0.5 - ez);
                flatQuad(lx, lz, this.ground[k] + 0.025F);
            }
        }

        // foam with bubbles (parallel to the top of the blood, drifts the other way)
        this.uvScale = 0.19F;
        this.du = -0.007F;
        this.dv = 0.003F;
        setTint(255, 110, 110);
        setAlpha(env * 0.4F);
        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                int k = j * SUBS + i;
                if (this.inPool[k]) {
                    topQuad((float) ((sx0 + i) * 0.5 - ex), (float) ((sz0 + j) * 0.5 - ez), this.top[k], FOAM_LIFT);
                }
            }
        }

        // ---------- pass B: blood film on block walls ----------
        this.vc = buffer.getBuffer(RenderType.entityTranslucent(FILM_TEXTURE));
        setTint(200, 150, 150);
        setAlpha(env * 0.92F);
        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                int k = j * SUBS + i;
                if (!this.inPool[k]) {
                    continue;
                }
                float lx = (float) ((sx0 + i) * 0.5 - ex);
                float lz = (float) ((sz0 + j) * 0.5 - ez);
                for (int d = 0; d < 4; d++) {
                    filmWall(i, j, k, d, lx, lz);
                }
            }
        }

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    // ------------------------------------------------------------------ geometry

    /** Top of the cell (waves). The foam is the same square, raised by lift. */
    private void topQuad(float lx, float lz, float baseY, float lift) {
        float xa = lx;
        float xb = lx + CELL;
        float za = lz;
        float zb = lz + CELL;
        topVertex(xa, za, baseY + lift);
        topVertex(xa, zb, baseY + lift);
        topVertex(xb, zb, baseY + lift);
        topVertex(xb, za, baseY + lift);
    }

    private void topVertex(float x, float z, float baseY) {
        vertex(x, baseY + wave(x, z) * AMP, z,
                x * this.uvScale + this.t * this.du, z * this.uvScale + this.t * this.dv,
                0.0F, 1.0F, 0.0F, this.tr, this.tg, this.tb);
    }

    /** Flat cell without waves (stain on the ground). */
    private void flatQuad(float lx, float lz, float y) {
        float xb = lx + CELL;
        float zb = lz + CELL;
        vertex(lx, y, lz, lx * this.uvScale, lz * this.uvScale, 0.0F, 1.0F, 0.0F, this.tr, this.tg, this.tb);
        vertex(lx, y, zb, lx * this.uvScale, zb * this.uvScale, 0.0F, 1.0F, 0.0F, this.tr, this.tg, this.tb);
        vertex(xb, y, zb, xb * this.uvScale, zb * this.uvScale, 0.0F, 1.0F, 0.0F, this.tr, this.tg, this.tb);
        vertex(xb, y, lz, xb * this.uvScale, lz * this.uvScale, 0.0F, 1.0F, 0.0F, this.tr, this.tg, this.tb);
    }

    /** Ends of the cell edge in direction d (ax,az -> bx,bz). */
    private static float[] edge(int d, float lx, float lz) {
        switch (d) {
            case 0:  return new float[]{lx + CELL, lz, lx + CELL, lz + CELL};   // +X
            case 1:  return new float[]{lx, lz + CELL, lx, lz};                 // -X
            case 2:  return new float[]{lx + CELL, lz + CELL, lx, lz + CELL};   // +Z
            default: return new float[]{lx, lz, lx + CELL, lz};                 // -Z
        }
    }

    /** Blood layer wall: the area edge and ledges going down. */
    private void poolWall(int i, int j, int k, int d, float lx, float lz) {
        int ni = i + DI[d];
        int nj = j + DJ[d];
        boolean inRange = ni >= 0 && ni < SUBS && nj >= 0 && nj < SUBS;
        int nk = nj * SUBS + ni;

        float bottom;
        boolean bottomWave;
        if (inRange && this.inPool[nk]) {
            if (this.top[nk] >= this.top[k] - 0.001F) {
                return;                            // the neighbour is higher or level - it draws the wall itself
            }
            bottom = this.top[nk];                 // blood runs down to the neighbour's level
            bottomWave = true;
        } else {
            float ng = inRange ? this.ground[nk] : this.ground[k];
            if (ng > this.top[k] + 0.03F) {
                return;                            // a block sticks out above the blood - the film handles it here
            }
            bottom = Math.min(this.ground[k], ng); // side edge of the area / drop-off
            bottomWave = false;
            if (this.top[k] - bottom < 0.01F) {
                return;
            }
        }

        float[] e = edge(d, lx, lz);
        float sx = DI[d] * WALL_OFFSET;            // wall shifted into the air, away from the block face plane
        float sz = DJ[d] * WALL_OFFSET;
        float yt0 = this.top[k] + wave(e[0], e[1]) * AMP;
        float yt1 = this.top[k] + wave(e[2], e[3]) * AMP;
        float yb0 = bottom + (bottomWave ? wave(e[0], e[1]) * AMP : 0.0F);
        float yb1 = bottom + (bottomWave ? wave(e[2], e[3]) * AMP : 0.0F);

        int r = this.tr * 3 / 4;
        int g = this.tg * 3 / 4;
        int b = this.tb * 3 / 4;
        float flow = this.t * 0.025F;              // the texture "runs" downward
        float nx = DI[d];
        float nz = DJ[d];
        vertex(e[0] + sx, yt0, e[1] + sz, (e[0] + e[1]) * this.uvScale, yt0 * 0.6F + flow, nx, 0.0F, nz, r, g, b);
        vertex(e[2] + sx, yt1, e[3] + sz, (e[2] + e[3]) * this.uvScale, yt1 * 0.6F + flow, nx, 0.0F, nz, r, g, b);
        vertex(e[2] + sx, yb1, e[3] + sz, (e[2] + e[3]) * this.uvScale, yb1 * 0.6F + flow, nx, 0.0F, nz, r, g, b);
        vertex(e[0] + sx, yb0, e[1] + sz, (e[0] + e[1]) * this.uvScale, yb0 * 0.6F + flow, nx, 0.0F, nz, r, g, b);
    }

    /** Film on the face of a neighbouring block that sticks out above the blood (the neighbour is outside the area). */
    private void filmWall(int i, int j, int k, int d, float lx, float lz) {
        int ni = i + DI[d];
        int nj = j + DJ[d];
        if (ni < 0 || ni >= SUBS || nj < 0 || nj >= SUBS) {
            return;
        }
        int nk = nj * SUBS + ni;
        if (this.inPool[nk]) {
            return;                                // between cells of the area the wall is drawn by the blood layer
        }
        float ng = this.ground[nk];
        if (ng <= this.top[k] + 0.03F) {
            return;                                // the block is not higher than the blood level - no film needed
        }

        // cling height: each cell has its own, it slightly "breathes"
        float h = hash(i * 4 + d, j);
        float wet = (0.25F + 0.5F * h) * (0.9F + 0.1F * Mth.sin(this.t * 0.06F + h * 6.28F));
        float yTop = Math.min(ng, this.top[k] + wet);

        float[] e = edge(d, lx, lz);
        float sx = -DI[d] * WALL_OFFSET;           // the film is shifted toward the blood, in front of the block face
        float sz = -DJ[d] * WALL_OFFSET;
        float yb0 = this.top[k] + wave(e[0], e[1]) * AMP - 0.04F;   // the bottom hides under the blood surface
        float yb1 = this.top[k] + wave(e[2], e[3]) * AMP - 0.04F;
        if (yTop - Math.max(yb0, yb1) < 0.02F) {
            return;
        }
        float nx = -DI[d];
        float nz = -DJ[d];
        float u0 = (e[0] + e[1]) * 0.9F;
        float u1 = (e[2] + e[3]) * 0.9F;
        vertex(e[0] + sx, yb0, e[1] + sz, u0, 1.0F, nx, 0.0F, nz, this.tr, this.tg, this.tb);
        vertex(e[2] + sx, yb1, e[3] + sz, u1, 1.0F, nx, 0.0F, nz, this.tr, this.tg, this.tb);
        vertex(e[2] + sx, yTop, e[3] + sz, u1, 0.0F, nx, 0.0F, nz, this.tr, this.tg, this.tb);
        vertex(e[0] + sx, yTop, e[1] + sz, u0, 0.0F, nx, 0.0F, nz, this.tr, this.tg, this.tb);
    }

    // ------------------------------------------------------------------ utilities

    private void setTint(int r, int g, int b) {
        this.tr = r;
        this.tg = g;
        this.tb = b;
    }

    private void setAlpha(float a) {
        this.alpha = (int) (255.0F * Mth.clamp(a, 0.0F, 1.0F));
    }

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz,
                        int r, int g, int b) {
        this.vc.addVertex(this.pose, x, y, z)
                .setColor(r, g, b, this.alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(this.light)
                .setNormal(this.pose, nx, ny, nz);
    }

    /** Running waves + fast "boiling" bumps. A function of local coordinates - seams between cells do not drift apart. */
    private float wave(float x, float z) {
        float w1 = Mth.sin(x * 0.85F + this.t * 0.18F) * Mth.cos(z * 0.8F - this.t * 0.15F);
        float w2 = Mth.sin((x + z) * 1.9F + this.t * 0.55F) * 0.5F;
        float w3 = Mth.cos(x * 3.1F - z * 2.3F - this.t * 0.9F) * 0.25F;
        return w1 + w2 + w3;
    }

    /** Deterministic "random" 0..1 from integer coordinates. */
    private static float hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(BloodDomainEntity entity) {
        return POOL_TEXTURE;
    }
}
