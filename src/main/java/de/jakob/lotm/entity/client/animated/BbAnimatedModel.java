package de.jakob.lotm.entity.client.animated;

import de.jakob.lotm.entity.custom.animated.BbAnimatedMonster;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BbAnimatedModel<T extends BbAnimatedMonster> extends HierarchicalModel<T> {

    private static final int FADE_TICKS = 3;
    private static final int STRIDE = 9;

    private final BbModelData data;
    private final ModelPart root;
    private final ModelPart[] parts;
    private final Map<String, ModelPart> byName = new HashMap<>();
    private final ModelPart head;
    private final float[] poseA, poseB;

    public BbAnimatedModel(ModelPart root, BbModelData data) {
        this.root = root;
        this.data = data;
        List<ModelPart> all = root.getAllParts().toList();
        this.parts = all.toArray(new ModelPart[0]);
        // ModelPart keeps its child map private, so resolve every part through the export's name paths
        for (List<String> path : data.partPaths()) {
            ModelPart part = root;
            for (String name : path) part = part.getChild(name);
            byName.put(path.get(path.size() - 1), part);
        }
        this.head = byName.get("head");
        this.poseA = new float[parts.length * STRIDE];
        this.poseB = new float[parts.length * STRIDE];
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public Optional<ModelPart> getAnyDescendantWithName(String name) {
        return name.equals("root") ? Optional.of(root) : Optional.ofNullable(byName.get(name));
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float partial = ageInTicks - entity.tickCount;
        entity.idleState.startIfStopped(entity.tickCount);
        entity.walkState.startIfStopped(entity.tickCount);
        AnimationDefinition idle = data.animation(entity.idleAnimation());
        AnimationDefinition walk = data.animation(entity.walkAnimation());

        // poses blend as whole snapshots, never additively: props are hidden by scale-0 keyframes that must not stack
        float walkBlend = walk == null ? 0f : entity.walkBlend(partial);
        resetPose();
        if (walkBlend < 0.999f && idle != null) animate(entity.idleState, idle, ageInTicks, 1f);
        if (walkBlend > 0.001f) {
            if (walkBlend < 0.999f) {
                capture(poseA);
                resetPose();
                animate(entity.walkState, walk, ageInTicks, 1f);
                capture(poseB);
                blend(poseA, poseB, walkBlend);
            } else {
                animate(entity.walkState, walk, ageInTicks, 1f);
            }
        }

        float actionWeight = 0f;
        int action = entity.clientAction();
        if (action >= 0) {
            AnimationDefinition def = data.animation(entity.actions().get(action).animation());
            AnimationState state = entity.actionStates()[action];
            float t = entity.clientActionTime(partial);
            float duration = entity.actionDuration(action);
            actionWeight = Mth.clamp(Math.min(t + 1f, duration - t) / FADE_TICKS, 0f, 1f);
            if (def != null && actionWeight > 0f) {
                if (actionWeight < 1f) capture(poseA);
                resetPose();
                animate(state, def, ageInTicks, 1f);
                if (actionWeight < 1f) {
                    capture(poseB);
                    blend(poseA, poseB, actionWeight);
                }
            }
        }

        if (head != null) {
            float look = 0.6f * (1f - actionWeight);
            head.yRot += netHeadYaw * Mth.DEG_TO_RAD * look;
            head.xRot += Mth.clamp(headPitch, -30f, 30f) * Mth.DEG_TO_RAD * look;
        }
    }

    private void resetPose() {
        for (ModelPart p : parts) p.resetPose();
    }

    private void capture(float[] into) {
        int i = 0;
        for (ModelPart p : parts) {
            into[i++] = p.x; into[i++] = p.y; into[i++] = p.z;
            into[i++] = p.xRot; into[i++] = p.yRot; into[i++] = p.zRot;
            into[i++] = p.xScale; into[i++] = p.yScale; into[i++] = p.zScale;
        }
    }

    private void blend(float[] from, float[] to, float t) {
        int i = 0;
        for (ModelPart p : parts) {
            p.x = Mth.lerp(t, from[i], to[i]); i++;
            p.y = Mth.lerp(t, from[i], to[i]); i++;
            p.z = Mth.lerp(t, from[i], to[i]); i++;
            p.xRot = Mth.lerp(t, from[i], to[i]); i++;
            p.yRot = Mth.lerp(t, from[i], to[i]); i++;
            p.zRot = Mth.lerp(t, from[i], to[i]); i++;
            p.xScale = Mth.lerp(t, from[i], to[i]); i++;
            p.yScale = Mth.lerp(t, from[i], to[i]); i++;
            p.zScale = Mth.lerp(t, from[i], to[i]); i++;
        }
    }
}
