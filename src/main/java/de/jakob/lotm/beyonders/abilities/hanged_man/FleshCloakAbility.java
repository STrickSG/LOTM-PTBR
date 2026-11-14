package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class FleshCloakAbility extends ToggleAbility {

    public FleshCloakAbility(String id) {
        super(id);
        hasOptimalDistance = false;
    }

    public static boolean isCloaked(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("flesh_cloak_ability") instanceof FleshCloakAbility cloak && cloak.isActiveForEntity(entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.5f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (entity instanceof Player && HangedManUtil.reserve(entity) < 5) {
            HangedManUtil.consumeReserve(entity, 5);
            cancel(serverLevel, entity);
            return;
        }
        HangedManComponent data = HangedManUtil.data(entity);
        data.setCloak(true);
        data.sync(entity);
        FxHandler.play(serverLevel, "flesh_cloak_on", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1f, 0.6f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || entity.tickCount % 20 != 0) return;
        if (!HangedManUtil.consumeReserve(entity, 0.5f)) cancel(serverLevel, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.hasCloak()) return;
        data.setCloak(false);
        data.sync(entity);
        FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 1f, 0.6f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
