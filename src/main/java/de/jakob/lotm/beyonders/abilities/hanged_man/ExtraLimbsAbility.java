package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ExtraLimbsAbility extends Ability {

    public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "extra_limbs_speed");
    private static final int DURATION = 20 * 30;

    public ExtraLimbsAbility(String id) {
        super(id, 35f, "flesh");
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 50;
    }

    public static boolean hasLimbs(LivingEntity entity) {
        return HangedManUtil.data(entity).hasExtraArms(entity.level().getGameTime());
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!HangedManUtil.consumeReserve(entity, 15)) return;
        long until = serverLevel.getGameTime() + DURATION;
        HangedManComponent data = HangedManUtil.data(entity);
        data.setExtraArmsUntil(until);
        data.sync(entity);

        AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_ID);
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 1f, 0.4f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.5f);

        ServerScheduler.scheduleDelayed(DURATION, () -> {
            if (HangedManUtil.data(entity).hasExtraArms(serverLevel.getGameTime())) return;
            AttributeInstance attr = entity.getAttribute(Attributes.ATTACK_SPEED);
            if (attr != null) attr.removeModifier(SPEED_ID);
            if (entity.isAlive()) FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity) * 0.7);
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 10);
    }
}
