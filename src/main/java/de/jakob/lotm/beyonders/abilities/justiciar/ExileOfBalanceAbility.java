package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ExileOfBalanceAbility extends Ability {

    public static final Map<UUID, Long> EXILED_ENTITIES = new ConcurrentHashMap<>();

    private static final double ZONE_RADIUS = 80.0;

    public ExileOfBalanceAbility(String id) {
        super(id, 60f);
        interactionRadius = 40;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1200;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), (int) ZONE_RADIUS);

        List<LivingEntity> casterSide = new ArrayList<>();
        List<LivingEntity> enemySide = new ArrayList<>();
        casterSide.add(entity);

        for (LivingEntity e : nearby) {
            if (e == entity) continue;
            if (!BeyonderData.isBeyonder(e)) continue;
            if (AllyUtil.areAllies(entity, e)) {
                casterSide.add(e);
            } else {
                enemySide.add(e);
            }
        }

        double casterScore = casterSide.stream()
                .filter(BeyonderData::isBeyonder)
                .mapToDouble(BeyonderData::getMultiplier)
                .sum();
        double enemyScore = enemySide.stream()
                .filter(BeyonderData::isBeyonder)
                .mapToDouble(BeyonderData::getMultiplier)
                .sum();

        double total = casterScore + enemyScore;
        if (total == 0 || Math.abs(casterScore - enemyScore) <= total * 0.10) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.exile_of_balance.already_balanced")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        boolean enemyDominant = enemyScore > casterScore;
        List<LivingEntity> dominantSide = enemyDominant ? enemySide : new ArrayList<>(casterSide);
        if (!enemyDominant) dominantSide.remove(entity);

        dominantSide.sort((e1, e2) -> Double.compare(BeyonderData.getMultiplier(e2), BeyonderData.getMultiplier(e1)));

        double weakerScore = enemyDominant ? casterScore : enemyScore;
        double dominantScore = enemyDominant ? enemyScore : casterScore;

        long gameTime = serverLevel.getGameTime();
        int exiledCount = 0;
        int MIN_EXILE_DURATION = 2400;
        int MAX_EXILE_DURATION = 4800;

        for (LivingEntity target : dominantSide) {
            if (dominantScore <= weakerScore + (weakerScore * 0.10)) break;

            double power = BeyonderData.getMultiplier(target);
            int durationTicks = MIN_EXILE_DURATION + random.nextInt(MAX_EXILE_DURATION - MIN_EXILE_DURATION + 1);
            EXILED_ENTITIES.put(target.getUUID(), gameTime + durationTicks);
            dominantScore -= power;
            exiledCount++;

            int durationSeconds = durationTicks / 20;
            if (target instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.exile_of_balance.removed_prefix")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(String.valueOf(durationSeconds)).withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable("ability.lotmcraft.exile_of_balance.removed_suffix").withStyle(ChatFormatting.GOLD)));
            }

            playExileEffect(serverLevel, target, durationTicks);
        }

        if (exiledCount == 0) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.exile_of_balance.already_balanced")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        Vec3 center = entity.position();

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.4f);

        FxHandler.playWide(serverLevel, "exile_balance_rise", center, 1, ZONE_RADIUS * 2);

        ServerScheduler.scheduleDelayed(20, () ->
                        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 0.55f),
                serverLevel);

        Component message = Component.translatable("ability.lotmcraft.exile_of_balance.declared")
                .withStyle(ChatFormatting.GOLD);
        serverLevel.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level().equals(serverLevel) && p.distanceTo(entity) <= ZONE_RADIUS) {
                AbilityUtil.sendActionBar(p, message);
            }
        });

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, center, entity, this, interactionFlags, ZONE_RADIUS, 20 * 2));
    }

    private void playExileEffect(ServerLevel serverLevel, LivingEntity target, int durationTicks) {
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, SoundSource.PLAYERS, 1.0f, 0.7f);
        FxHandler.playAtFeet(serverLevel, "exile_balance_gather", target);

        ServerScheduler.scheduleDelayed(48, () ->
                        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, 0.6f),
                serverLevel);

        ServerScheduler.scheduleDelayed(durationTicks - 1, () -> {
            if (target.isRemoved() || target.level() != serverLevel) return;
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.75f);
            FxHandler.playAtFeet(serverLevel, "exile_balance_return", target);
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 15) && NPCAI.worthy(entity);
    }
}