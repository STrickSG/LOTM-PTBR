package de.jakob.lotm.rendering.bbmodel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public final class BBFormRenderer {
    private record Form(String model, float scale, float yaw, String idle, String move, String fly, String attack) {
    }

    public record Frame(float width, float minY, float maxY, float reach) {
        public float height() {
            return maxY - minY;
        }
    }

    // abyss, black_emperor and hanged_man come from tools/blockbench/build_custom_models.py (Blockbench space, unmirrored)
    private static final Map<String, Form> FORMS = Map.ofEntries(
            Map.entry("abyss", new Form("abyss", 1.0f, 0f, "idle", "walk", "flight", "claw_strike")),
            Map.entry("black_emperor", new Form("black_emperor", 1.0f, 0f, "idle", "walk", null, "attack")),
            Map.entry("darkness", new Form("darkness", 2.0f, 180f, "idle", "walk", null, "attack")),
            Map.entry("death", new Form("death", 1.5f, 0f, "idle", "walk", "fly", "attack")),
            Map.entry("demoness", new Form("demoness", 2.0f, 0f, "invitation_idle", "catwalk", null, "serpent_surge")),
            Map.entry("error", new Form("error", 2.0f, 0f, "idle", "walk", null, "attack")),
            Map.entry("fool", new Form("fool", 3.5f, 0f, "idle", "walk", null, "attack")),
            Map.entry("hanged_man", new Form("hanged_man", 2.5f, 0f, "idle", "walk", null, "attack")),
            Map.entry("hermit_dragon", new Form("hermit_dragon", 3.6f, 0f, "idle", "walk", "fly", "attack")),
            Map.entry("sun", new Form("sun", 1.6f, 0f, "hover", "fly", null, "dive_strike")),
            Map.entry("visionary", new Form("visionary", 0.5f, 0f, "idle", "walk", "fly", "bite")),
            Map.entry("wheel_of_fortune", new Form("wheel_of_fortune", 2.5f, 0f, "idle", "walk", null, "attack")));
    private static final Map<String, Frame> FRAMES = new HashMap<>();
    private static final Map<Integer, float[]> STATES = new HashMap<>();
    private static final float BLEND_SPEED = 0.1f;

    private BBFormRenderer() {
    }

    public static boolean has(String id) {
        return FORMS.containsKey(id);
    }

    public static float relativeScale(String id) {
        Form form = FORMS.get(id);
        return form == null ? 1f : form.scale() / 2f;
    }

    public static Frame frame(String id) {
        Form form = FORMS.get(id);
        if (form == null) return null;
        return FRAMES.computeIfAbsent(id, key -> {
            BBModel model = BBModel.get(form.model());
            float s = form.scale();
            return new Frame((model.boundsMax(0) - model.boundsMin(0)) * s,
                    model.boundsMin(1) * s, model.boundsMax(1) * s,
                    Math.max(-model.boundsMin(2), model.boundsMax(2)) * s);
        });
    }

    public static void render(String id, PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity, float partialTick) {
        Form form = FORMS.get(id);
        if (form == null) return;
        BBModel model = BBModel.get(form.model());
        float age = entity.tickCount + partialTick;
        if (STATES.size() > 256) STATES.clear();
        float[] state = STATES.computeIfAbsent(entity.getId(), key -> new float[]{0f, 0f, -10000f});

        boolean moving = entity.walkAnimation.speed(partialTick) > 0.01f || entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
        boolean flying = form.fly() != null && !entity.onGround();
        state[0] = Mth.lerp(BLEND_SPEED, state[0], moving ? 1f : 0f);
        state[1] = Mth.lerp(BLEND_SPEED, state[1], flying ? 1f : 0f);

        float attackLength = model.length(form.attack()) * 20f;
        if (entity.swinging && age - state[2] > attackLength) state[2] = age;
        float attackProgress = age - state[2];
        float attack = attackProgress < 0f || attackProgress > attackLength ? 0f
                : Mth.clamp(Math.min(attackProgress / 4f, (attackLength - attackProgress) / 4f), 0f, 1f);

        float seconds = age / 20f;
        float fly = state[1];
        float move = state[0];
        model.resetPose();
        model.apply(form.idle(), seconds, (1f - move) * (1f - fly) * (1f - attack));
        model.apply(form.move(), seconds, move * (1f - fly) * (1f - attack));
        if (form.fly() != null) model.apply(form.fly(), seconds, fly * (1f - attack));
        if (attack > 0f) model.apply(form.attack(), attackProgress / 20f, attack);

        poseStack.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.scale(form.scale(), form.scale(), form.scale());
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - yaw + form.yaw()));
        model.render(poseStack, buffers, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poseStack.popPose();
    }
}
