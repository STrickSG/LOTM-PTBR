package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class ShadowWorldStepAbility extends Ability {

    private static final int RANGE = 64;
    private static final int MAX_LIGHT = 7;
    private static final int TRANSIT = 12;

    public ShadowWorldStepAbility(String id) {
        super(id, 4f, "shadow");
        optimalDistance = 20.0f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 300;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        BlockPos block = AbilityUtil.getTargetBlock(entity, RANGE, true);
        Vec3 destination = Vec3.atBottomCenterOf(block);
        if (HangedManUtil.lightAt(serverLevel, destination.add(0, 0.2, 0)) > MAX_LIGHT) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shadow_world_step.no_shadow").withColor(HangedManUtil.SHADOW_COLOR));
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        Vec3 origin = entity.position();
        FxHandler.play(serverLevel, "shadow_lurk_enter", origin, FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.2f, 0.4f);
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, TRANSIT + 4, 0, false, false, false));
        HangedManComponent data = HangedManUtil.data(entity);
        boolean wasLurking = data.isLurking();
        data.setLurking(true);
        data.sync(entity);
        ServerScheduler.scheduleForDuration(0, 1, TRANSIT, () -> {
            entity.teleportTo(origin.x, origin.y, origin.z);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.fallDistance = 0;
        }, () -> {
            entity.teleportTo(destination.x, destination.y, destination.z);
            entity.fallDistance = 0;
            FxHandler.play(serverLevel, "shadow_lurk_exit", destination, FxHandler.bodyScale(entity));
            serverLevel.playSound(null, BlockPos.containing(destination), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.2f, 0.6f);
            HangedManComponent after = HangedManUtil.data(entity);
            after.setLurking(wasLurking && ShadowLurkingAbility.isLurking(entity));
            after.sync(entity);
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.distance(entity) > 12 && NPCAI.canSee(entity) && NPCAI.chance(entity, 0.4f);
    }
}
