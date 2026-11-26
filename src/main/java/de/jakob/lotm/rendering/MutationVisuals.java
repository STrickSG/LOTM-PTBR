package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Client look of the Mutated effect besides the mushrooms (see {@link MushroomRenderLayer}): tracks how long an
 * entity has been mutated so growths swell in over time, and deforms the body slightly - a lopsided lean, a slow
 * bloated heave and, on humanoids, a swollen arm, a bulging head and a puffed torso.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class MutationVisuals {
    /** Ticks the mutation takes to fully set in. */
    private static final float GROW_TICKS = 50f;

    private static final Map<Integer, Integer> startTick = new HashMap<>();
    private static final Random random = new Random();

    private static boolean pushed;
    private static HumanoidModel<?> scaledModel;

    private MutationVisuals() {
    }

    /** 0 when not mutated, rising to 1 over the first seconds of the effect. */
    public static float growth(LivingEntity entity, float partialTick) {
        if (!entity.hasEffect(ModEffects.MUTATED)) {
            startTick.remove(entity.getId());
            return 0f;
        }
        int start = startTick.computeIfAbsent(entity.getId(), id -> entity.tickCount);
        if (entity.tickCount < start) {
            startTick.put(entity.getId(), entity.tickCount);
            start = entity.tickCount;
        }
        return Mth.clamp((entity.tickCount - start + partialTick) / GROW_TICKS, 0f, 1f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        float g = growth(entity, event.getPartialTick());
        if (g <= 0) return;
        float ease = g * g * (3 - 2 * g);
        random.setSeed(entity.getUUID().getMostSignificantBits());
        float age = entity.tickCount + event.getPartialTick();

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        pushed = true;
        float heave = 0.5f + 0.5f * Mth.sin(age * 0.09f + random.nextFloat() * 6f);
        float leanX = (random.nextFloat() - 0.5f) * 12f, leanZ = (random.nextFloat() - 0.5f) * 12f;
        ps.mulPose(Axis.XP.rotationDegrees(leanX * ease));
        ps.mulPose(Axis.ZP.rotationDegrees(leanZ * ease));
        ps.scale(1f + (0.05f + 0.03f * heave) * ease, 1f - 0.035f * ease, 1f + (0.03f + 0.025f * heave) * ease);

        EntityModel<?> model = event.getRenderer().getModel();
        if (model instanceof HumanoidModel<?> humanoid) {
            scaledModel = humanoid;
            ModelPart arm = random.nextBoolean() ? humanoid.rightArm : humanoid.leftArm;
            float swell = (0.22f + 0.06f * heave) * ease;
            arm.xScale = 1f + swell;
            arm.zScale = 1f + swell;
            arm.yScale = 1f + 0.06f * ease;
            float bulge = 0.12f * ease;
            humanoid.head.xScale = 1f + bulge * (random.nextBoolean() ? 1.2f : 0.6f);
            humanoid.head.yScale = 1f + bulge * 0.5f;
            humanoid.head.zScale = 1f + bulge;
            humanoid.hat.xScale = humanoid.head.xScale;
            humanoid.hat.yScale = humanoid.head.yScale;
            humanoid.hat.zScale = humanoid.head.zScale;
            humanoid.body.xScale = 1f + (0.08f + 0.03f * heave) * ease;
            humanoid.body.zScale = 1f + (0.14f + 0.04f * heave) * ease;
        }
    }

    @SubscribeEvent
    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (!pushed) return;
        pushed = false;
        event.getPoseStack().popPose();
        if (scaledModel != null) {
            for (ModelPart part : new ModelPart[]{scaledModel.head, scaledModel.hat, scaledModel.body,
                    scaledModel.rightArm, scaledModel.leftArm}) {
                part.xScale = 1f;
                part.yScale = 1f;
                part.zScale = 1f;
            }
            scaledModel = null;
        }
    }
}
