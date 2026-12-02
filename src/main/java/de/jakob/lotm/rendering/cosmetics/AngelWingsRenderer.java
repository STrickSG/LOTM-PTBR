package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.bbmodel.BBModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** The model has no keyframes, so its wing root and wrist bones are posed in code. */
public final class AngelWingsRenderer {

    private static final String MODEL = "angel_wings";
    private static final float D = Mth.DEG_TO_RAD;

    /** Extra rotation (degrees, Blockbench axes, left wing; the right wing mirrors y and z) of root and wrist. */
    private record WingPose(float rootX, float rootY, float rootZ, float wristY, float wristZ) {
        static WingPose lerp(float f, WingPose a, WingPose b) {
            return new WingPose(Mth.lerp(f, a.rootX, b.rootX), Mth.lerp(f, a.rootY, b.rootY), Mth.lerp(f, a.rootZ, b.rootZ),
                    Mth.lerp(f, a.wristY, b.wristY), Mth.lerp(f, a.wristZ, b.wristZ));
        }
    }

    private static final WingPose REST = new WingPose(0f, 0f, 0f, 0f, 0f);
    private static final WingPose SPREAD = new WingPose(0f, 18f, 10f, 14f, 12f);
    private static final WingPose FOLD = new WingPose(6f, -40f, -7f, -30f, -8f);

    private static final int MOTES = 12;
    private static final float SCALE = 1f;

    private static final class State {
        float spread, fold, phase, rate = 0.045f, air, last = Float.NaN;
    }

    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    private AngelWingsRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart body,
                              int light, float age, float limbSwingAmount) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        State s = STATES.computeIfAbsent(player, p -> new State());
        float dt = Float.isNaN(s.last) || age < s.last ? 0 : Math.min(age - s.last, 4f);
        s.last = age;

        boolean gliding = player.isFallFlying();
        boolean airborne = !gliding && !player.onGround() && !player.isInWater() && !player.isPassenger() && !player.onClimbable();
        // only open up after a moment in the air, so ordinary jumps don't flare them
        s.air = airborne ? s.air + dt : 0f;
        float targetSpread = CosmeticDraw.smooth(5f, 14f, s.air);
        float targetFold = gliding ? 1f : airborne ? 0f
                : Mth.clamp((player.isSprinting() ? 0.5f : 0f) + limbSwingAmount * 0.25f + (player.isCrouching() ? 0.25f : 0f), 0f, 1f);
        float k = 1f - (float) Math.exp(-dt * 0.09f);
        s.spread += (targetSpread - s.spread) * k;
        s.fold += (targetFold - s.fold) * k;
        float vy = (float) (player.getY() - player.yo);
        float targetRate = s.spread > 0.3f ? (vy > -0.05f ? 0.24f : 0.13f) : 0.045f;
        s.rate += (targetRate - s.rate) * (1f - (float) Math.exp(-dt * 0.06f));
        s.phase += dt * s.rate;

        WingPose wing = WingPose.lerp(s.fold, WingPose.lerp(s.spread, REST, SPREAD), FOLD);
        float wave = Mth.sin(s.phase);
        float flap = s.spread * (wave * 0.5f + 0.1f) + (1f - s.spread) * wave * 0.03f;
        float handLag = s.spread * 0.28f * Mth.sin(s.phase - 1.1f) + (1f - s.spread) * 0.02f * Mth.sin(s.phase - 0.8f);

        BBModel model = BBModel.get("bb_models", MODEL);
        model.resetPose();
        for (int side = -1; side <= 1; side += 2) {
            String name = side > 0 ? "Left" : "Right";
            float mirror = side;
            model.addRotation(model.boneIndex(name + " Wing Root"), wing.rootX() * D,
                    mirror * wing.rootY() * D, mirror * (wing.rootZ() * D + flap));
            model.addRotation(model.boneIndex(name + " Wing Wrist"), 0f,
                    mirror * wing.wristY() * D, mirror * (wing.wristZ() * D + handLag));
        }

        int wingLight = LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light));
        boolean armour = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        float back = 2.4f + (armour ? 1f : 0f);
        pose.pushPose();
        body.translateAndRotate(pose);

        // Blockbench space (y up, feet at 0) -> player model space (y down, shoulders at 0)
        pose.pushPose();
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0f, -1.5f, armour ? 1f / 16f : 0f);
        for (int texture = 0; texture < model.textureCount(); texture++) {
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(model.texture(texture)));
            model.renderTexture(texture, pose, vc, wingLight, OverlayTexture.NO_OVERLAY, -1);
        }
        pose.popPose();

        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        motes(pose.last(), buffers, s, back, age);
        pose.popPose();
    }

    private static void motes(PoseStack.Pose p, MultiBufferSource buffers, State s, float back, float age) {
        Vector3f right = new Vector3f(), up = new Vector3f();
        CosmeticDraw.cameraAxes(p, right, up);
        VertexConsumer vc = buffers.getBuffer(CosmeticDraw.glow());
        float t = age / 20f;
        float reach = 9f + 12f * s.spread;
        for (int i = 0; i < MOTES; i++) {
            float side = i % 2 == 0 ? 1f : -1f;
            float period = 3.5f + 2.5f * CosmeticDraw.hash(i * 1.9f);
            float tt = t / period + CosmeticDraw.hash(i * 4.7f);
            int cycle = Mth.floor(tt);
            float u = tt - cycle;
            float alpha = CosmeticDraw.smooth(0f, 0.2f, u) * (1f - CosmeticDraw.smooth(0.6f, 1f, u));
            if (alpha < 0.03f) continue;
            float lateral = 3f + reach * CosmeticDraw.hash(i, cycle);
            float x = side * (lateral + Mth.sin(u * Mth.TWO_PI + i) * 0.6f);
            float y = (-8f + 18f * CosmeticDraw.hash(i * 2.3f, cycle)) * 0.8f + u * 7f;
            float z = back + 1.5f + lateral * (0.55f - 0.4f * s.spread) + CosmeticDraw.hash(i * 3.1f, cycle) * 1.5f;
            float size = (0.3f + 0.25f * CosmeticDraw.hash(i * 5.3f, cycle)) * (0.85f + 0.15f * Mth.sin(t * 4f + i));
            CosmeticDraw.star(p, vc, new Vector3f(x, y, z), right, up, size, CosmeticDraw.argb(1f, 0.93f, 0.72f, 0.75f * alpha),
                    CosmeticDraw.argb(1f, 1f, 0.95f, 0.95f * alpha), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }
}
