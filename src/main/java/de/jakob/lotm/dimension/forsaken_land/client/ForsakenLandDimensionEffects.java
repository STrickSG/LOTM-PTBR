package de.jakob.lotm.dimension.forsaken_land.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class ForsakenLandDimensionEffects {

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ForsakenLand.ID, new ForsakenLandEffects());
    }

    public static class ForsakenLandEffects extends DimensionSpecialEffects {

        private static final ResourceLocation CLOUDS = ResourceLocation.fromNamespaceAndPath(
                LOTMCraft.MOD_ID, "textures/environment/forsaken_storm_clouds.png");

        private static final float R = ForsakenStorm.SKY_RADIUS;

        public ForsakenLandEffects() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public @NotNull Vec3 getBrightnessDependentFogColor(@NotNull Vec3 biomeFog, float brightness) {
            return ForsakenSkyColors.horizon(0f, 0f);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture,
                                         double camX, double camY, double camZ) {
            return true;
        }

        @Override
        public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
            return true;
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
                                         float skyLight, int pixelX, int pixelY, Vector3f colors) {
            float block = LightTexture.getBrightness(level.dimensionType(), pixelX) * blockLightRedFlicker;
            float blockG = block * ((block * 0.6f + 0.4f) * 0.6f + 0.4f);
            float blockB = block * (block * block * 0.6f + 0.4f);

            float flash = ForsakenStorm.lightFlash(partialTicks);
            float sky = LightTexture.getBrightness(level.dimensionType(), pixelY) * (0.11f + flash * 0.9f);

            colors.set(
                    block  + sky * Mth.lerp(flash, 0.50f, 0.82f),
                    blockG + sky * Mth.lerp(flash, 0.56f, 0.85f),
                    blockB + sky * Mth.lerp(flash, 0.90f, 1.00f));
            colors.lerp(new Vector3f(0.75f, 0.75f, 0.75f), 0.04f);
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix,
                                 Camera camera, Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
            setupFog.run();
            float time = ticks + partialTick;
            float flash = ForsakenStorm.lightFlash(partialTick);
            Vec3 cam = camera.getPosition();
            float barrier = ForsakenLand.barrierFactor(cam.x);
            float barrierGlow = barrierGlow(cam.x);

            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();

            Matrix4f mat = new Matrix4f(modelViewMatrix);
            drawDome(mat, flash, barrier, barrierGlow, partialTick);

            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, CLOUDS);
            drawCloudDeck(mat, ForsakenStorm.CLOUD_HEIGHT + 5f, 1f / 95f, time * 0.0011f, time * -0.0007f, 0.65f, partialTick, barrier);
            drawCloudDeck(mat, ForsakenStorm.CLOUD_HEIGHT, 1f / 60f, time * -0.0016f, time * 0.0010f, 1.0f, partialTick, barrier);

            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            drawBolts(mat, partialTick, barrier);

            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            return true;
        }

        private static float barrierGlow(double camX) {
            float f = (float) ((camX - (ForsakenLand.FOG_BARRIER_X - 900)) / 900.0);
            return Mth.clamp(f, 0f, 1f);
        }

        private void drawDome(Matrix4f mat, float flash, float barrier, float barrierGlow, float partialTick) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int stacks = 24, slices = 32;
            for (int i = 0; i < stacks; i++) {
                for (int j = 0; j < slices; j++) {
                    domeVert(b, mat, i, j, stacks, slices, flash, barrier, barrierGlow, partialTick);
                    domeVert(b, mat, i + 1, j, stacks, slices, flash, barrier, barrierGlow, partialTick);
                    domeVert(b, mat, i + 1, j + 1, stacks, slices, flash, barrier, barrierGlow, partialTick);
                    domeVert(b, mat, i, j + 1, stacks, slices, flash, barrier, barrierGlow, partialTick);
                }
            }
            MeshData mesh = b.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        }

        private void domeVert(BufferBuilder b, Matrix4f mat, int stack, int slice, int stacks, int slices,
                              float flash, float barrier, float barrierGlow, float partialTick) {
            float phi = Mth.PI * stack / stacks;
            float theta = Mth.TWO_PI * slice / slices;
            float dx = Mth.sin(phi) * Mth.cos(theta);
            float dy = Mth.cos(phi);
            float dz = Mth.sin(phi) * Mth.sin(theta);

            Vec3 top = ForsakenSkyColors.zenith(flash, barrier);
            Vec3 horizon = ForsakenSkyColors.horizon(flash, barrier);
            float f = (float) Math.pow(Math.max(dy, 0f), 0.55);
            double r = Mth.lerp(f, horizon.x, top.x);
            double g = Mth.lerp(f, horizon.y, top.y);
            double bl = Mth.lerp(f, horizon.z, top.z);

            Vector3f dir = new Vector3f(dx, dy, dz);
            for (ForsakenStorm.Bolt bolt : ForsakenStorm.BOLTS) {
                float k = bolt.intensity(partialTick);
                if (k < 0.01f) continue;
                Vector3f c = new Vector3f(bolt.center).normalize();
                float d = Math.max(0f, dir.dot(c));
                float glow = k * bolt.illumination * (float) Math.pow(d, 10) * 0.55f;
                r += glow * 0.55;
                g += glow * 0.58;
                bl += glow * 0.80;
            }

            if (barrierGlow > 0f) {
                float east = (float) Math.pow(Math.max(0f, dx), 3) * (1f - Math.abs(dy) * 0.6f);
                float k = barrierGlow * east * 0.32f;
                r += k;
                g += k;
                bl += k * 1.05;
            }

            b.addVertex(mat, dx * R * 0.9f, dy * R * 0.9f, dz * R * 0.9f)
                    .setColor((float) Math.min(r, 1), (float) Math.min(g, 1), (float) Math.min(bl, 1), 1f);
        }

        private static final int GRID = 24;

        private void drawCloudDeck(Matrix4f mat, float height, float uvScale, float scrollU, float scrollV,
                                   float strength, float partialTick, float barrier) {
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float cell = 2f * R / GRID;
            for (int i = 0; i < GRID; i++) {
                for (int j = 0; j < GRID; j++) {
                    float x0 = -R + i * cell, z0 = -R + j * cell;
                    cloudVert(b, mat, x0, height, z0, uvScale, scrollU, scrollV, strength, partialTick, barrier);
                    cloudVert(b, mat, x0, height, z0 + cell, uvScale, scrollU, scrollV, strength, partialTick, barrier);
                    cloudVert(b, mat, x0 + cell, height, z0 + cell, uvScale, scrollU, scrollV, strength, partialTick, barrier);
                    cloudVert(b, mat, x0 + cell, height, z0, uvScale, scrollU, scrollV, strength, partialTick, barrier);
                }
            }
            MeshData mesh = b.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        }

        private void cloudVert(BufferBuilder b, Matrix4f mat, float x, float y, float z, float uvScale,
                               float scrollU, float scrollV, float strength, float partialTick, float barrier) {
            float dist = Mth.sqrt(x * x + z * z) / R;
            float fade = Mth.clamp((1.0f - dist) / 0.45f, 0f, 1f);
            fade = fade * fade * (3f - 2f * fade);

            float r = 0.030f, g = 0.033f, bl = 0.046f;
            for (ForsakenStorm.Bolt bolt : ForsakenStorm.BOLTS) {
                float k = bolt.intensity(partialTick);
                if (k < 0.01f) continue;
                float ddx = x - bolt.center.x, ddz = z - bolt.center.z;
                float d2 = (ddx * ddx + ddz * ddz) / (34f * 34f);
                float glow = k * (0.4f + bolt.illumination) * (float) Math.exp(-d2);
                r += glow * 0.62f;
                g += glow * 0.65f;
                bl += glow * 0.95f;
            }
            float ambient = ForsakenStorm.lightFlash(partialTick) * 0.08f;
            r += ambient; g += ambient; bl += ambient * 1.2f;

            float k = fade * strength * (1f - barrier * 0.8f);
            b.addVertex(mat, x, y, z)
                    .setUv(x * uvScale + scrollU, z * uvScale + scrollV)
                    .setColor(Math.min(r, 1f), Math.min(g, 1f), Math.min(bl, 1f), k);
        }

        private void drawBolts(Matrix4f mat, float partialTick, float barrier) {
            if (ForsakenStorm.BOLTS.isEmpty()) return;
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float visibility = 1f - barrier * 0.85f;
            for (ForsakenStorm.Bolt bolt : ForsakenStorm.BOLTS) {
                float k = bolt.intensity(partialTick) * visibility;
                if (k < 0.02f) continue;
                for (ForsakenStorm.Segment s : bolt.segments) {
                    float a = k * s.brightness();
                    ribbon(b, mat, s.from(), s.to(), s.width() * 2.6f, 0.30f, 0.34f, 0.85f, a * 0.35f);
                    ribbon(b, mat, s.from(), s.to(), s.width() * 0.45f, 0.88f, 0.90f, 1.00f, a);
                }
            }
            MeshData mesh = b.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        }

        private static void ribbon(BufferBuilder b, Matrix4f mat, Vector3f p0, Vector3f p1, float width,
                                   float r, float g, float bl, float alpha) {
            Vector3f axis = new Vector3f(p1).sub(p0);
            Vector3f view = new Vector3f(p0).add(p1).mul(0.5f);
            Vector3f side = axis.cross(view, new Vector3f());
            if (side.lengthSquared() < 1.0E-8f) return;
            float scale = view.length() / 80f;
            side.normalize(width * 0.5f * scale);

            b.addVertex(mat, p0.x - side.x, p0.y - side.y, p0.z - side.z).setColor(r, g, bl, alpha);
            b.addVertex(mat, p0.x + side.x, p0.y + side.y, p0.z + side.z).setColor(r, g, bl, alpha);
            b.addVertex(mat, p1.x + side.x, p1.y + side.y, p1.z + side.z).setColor(r, g, bl, alpha);
            b.addVertex(mat, p1.x - side.x, p1.y - side.y, p1.z - side.z).setColor(r, g, bl, alpha);
        }
    }
}
