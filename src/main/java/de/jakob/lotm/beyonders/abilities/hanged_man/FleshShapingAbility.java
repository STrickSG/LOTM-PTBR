package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class FleshShapingAbility extends Ability {

    private static final int DURATION = 20 * 20;

    public FleshShapingAbility(String id) {
        super(id, 30f, "flesh");
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 45;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!HangedManUtil.consumeReserve(entity, 15)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        data.setHardenedUntil(serverLevel.getGameTime() + DURATION);
        data.sync(entity);
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, DURATION, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION, 0, false, false));
        FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BONE_BLOCK_PLACE, SoundSource.PLAYERS, 1.4f, 0.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1f, 0.5f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && !entity.hasEffect(MobEffects.DAMAGE_RESISTANCE) && (NPCAI.recentlyHurt(entity, 60) || NPCAI.health(entity) < 0.7f);
    }
}
