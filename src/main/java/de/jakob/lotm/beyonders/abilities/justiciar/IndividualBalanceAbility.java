package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class IndividualBalanceAbility extends Ability {

    public static final Map<UUID, Long> INDIVIDUALLY_BALANCED = new ConcurrentHashMap<>();

    public IndividualBalanceAbility(String id) {
        super(id, 40f);
        interactionRadius = 20;
        hasOptimalDistance = true;
        optimalDistance = 10f;
        postsUsedAbilityEventManually = true;
        canBeImitated = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5f);
        if (target == null) return;

        if (!BeyonderData.isBeyonder(target)) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.individual_balance.not_beyonder")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        int DURATION = (int) (3600 * multiplier(entity));
        UUID targetId = target.getUUID();
        INDIVIDUALLY_BALANCED.put(targetId, serverLevel.getGameTime() + DURATION);
        ServerScheduler.scheduleDelayed(DURATION, () -> INDIVIDUALLY_BALANCED.remove(targetId));

        playJudgementEffect(serverLevel, target, DURATION);

        Component broadcast = Component.translatable("ability.lotmcraft.individual_balance.applied_prefix")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal(target.getDisplayName().getString())
                        .withStyle(ChatFormatting.WHITE));
        serverLevel.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level().equals(serverLevel) && p.distanceTo(entity) <= 60) {
                AbilityUtil.sendActionBar(p, broadcast);
            }
        });

        if (target instanceof ServerPlayer sp) {
            AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.individual_balance.sealed")
                    .withStyle(ChatFormatting.RED));
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, target.position(), entity, this, interactionFlags, 3, 20 * 2));
    }

    private void playJudgementEffect(ServerLevel serverLevel, LivingEntity target, int duration) {
        UUID targetId = target.getUUID();

        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.6f);
        FxHandler.playAtFeet(serverLevel, "individual_balance_judge", target);

        ServerScheduler.scheduleDelayed(38, () ->
                        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 0.5f),
                serverLevel);

        // Persistent indicator on target while the balance holds
        FxHandler.holdAtFeet(serverLevel, "individual_balance_hold", target, FxHandler.bodyScale(target), 38, duration,
                () -> INDIVIDUALLY_BALANCED.containsKey(targetId));

        // Expiry burst when balance lifts
        ServerScheduler.scheduleDelayed(duration - 1, () -> {
            if (target.isRemoved() || target.level() != serverLevel) return;
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.8f);
            FxHandler.playAtFeet(serverLevel, "individual_balance_end", target);
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20);
    }
}