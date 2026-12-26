package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.abyss.TheCorroderAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ImprisonAbility extends Ability {

    public static final Set<UUID> IMPRISONED = ConcurrentHashMap.newKeySet();
    public static final Map<UUID, UUID[]> IMPRISON_DATA = new ConcurrentHashMap<>();

    public ImprisonAbility(String id) {
        super(id, 3f, "imprison");
        interactionRadius = 15;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 100;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity caster) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        if (IMPRISON_DATA.containsKey(caster.getUUID())) {
            cancelImprisonment(caster.getUUID());
            serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.7f);
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.imprisonment_released", "§6⚖ §eImprisonment §7released §6⚖"));
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(caster, (int) (15 * multiplier(caster)), 1.4f);
        if (target == null) return;
        if (TheCorroderAbility.isCorroding(target.getUUID())) return;

        int entitySeq = AbilityUtil.getSeqWithArt(caster, this);
        int targetSeq = BeyonderData.getSequence(target);

        if(AbilityUtil.isTargetSignificantlyStronger(entitySeq, targetSeq)) return;

        int duration = 20 * getDuration(entitySeq);

        final UUID targetId = target.getUUID();
        final UUID casterId = caster.getUUID();
        IMPRISONED.add(targetId);

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 127, false, false));

        FxHandler.playAtFeet(serverLevel, "imprison_cage_rise", target);
        FxHandler.holdAtFeet(serverLevel, "imprison_hold", target, FxHandler.bodyScale(target), 40, duration, () -> IMPRISONED.contains(targetId));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.5f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.2f, 1.1f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 0.4f);
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.imprisoned", "§6⚖ §e%s §fimprisoned §6⚖", String.valueOf(target.getType().getDescription().getString())));

        UUID velTaskId = ServerScheduler.scheduleRepeating(0, 5, -1, () -> {
            if (TheCorroderAbility.isCorroding(targetId)) { releaseTarget(targetId); return; }
            Entity e = serverLevel.getEntity(targetId);
            if (!(e instanceof LivingEntity t) || !t.isAlive()) return;
            t.setDeltaMovement(Vec3.ZERO);
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 127, false, false));
            t.setOnGround(true);
            Vec3 pos = t.position();
            t.hurtMarked = true;
            t.teleportTo(pos.x, pos.y, pos.z);
        }, serverLevel, () -> IMPRISONED.contains(targetId));

        UUID drainTaskId = ServerScheduler.scheduleRepeating(80, 80, duration, () -> {
            if (!IMPRISONED.contains(targetId) || !caster.isAlive()) {
                cancelImprisonment(caster.getUUID());
                return;
            }
            float current = BeyonderData.getSpirituality(caster);
            if (current < 300) {
                cancelImprisonment(caster.getUUID());
                serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.5f);
                AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.insufficient_spirituality_imprisonment_collapsed", "§c✗ §fInsufficient spirituality — imprisonment collapsed"));
                return;
            }
            BeyonderData.incrementSpirituality(caster, -300);
        }, serverLevel, () -> IMPRISONED.contains(targetId) && caster.isAlive());

        UUID expiryTaskId = ServerScheduler.scheduleDelayed(duration, () -> {
            IMPRISON_DATA.computeIfPresent(casterId, (k, data) -> {
                if (data[0].equals(targetId)) {
                    cancelImprisonment(casterId);
                    AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.imprisonment_has_ended", "§6⚖ §eImprisonment §7has ended §6⚖"));
                }
                return IMPRISON_DATA.get(casterId);
            });
        }, serverLevel);

        IMPRISON_DATA.put(caster.getUUID(), new UUID[]{targetId, velTaskId, drainTaskId});

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, caster.position(), caster, this, interactionFlags, 15, 0));
    }

    private static void cancelImprisonment(UUID casterUUID) {
        UUID[] data = IMPRISON_DATA.remove(casterUUID);
        if (data == null) return;
        IMPRISONED.remove(data[0]);
        playRelease(data[0]);
        for (int i = 1; i < data.length; i++) {
            if (data[i] != null) ServerScheduler.cancel(data[i]);
        }
    }

    private static void playRelease(UUID targetId) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(targetId) instanceof LivingEntity target) {
                FxHandler.playAtFeet(level, "imprison_release", target);
                return;
            }
        }
    }

    public static void releaseTarget(UUID targetId) {
        for (Map.Entry<UUID, UUID[]> e : new ArrayList<>(IMPRISON_DATA.entrySet())) {
            if (e.getValue()[0].equals(targetId)) cancelImprisonment(e.getKey());
        }
    }

    private static int getDuration(int seq){
        return switch (seq){
          case 6 -> 60;
          case 5 -> 70;
          case 4 -> 100;
          case 3 -> 120;
          case 2 -> 240;
          case 1 -> 300;
          case 0 -> 600;
          default -> 0;
        };
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 15) && !NPCAI.targetHas(entity, MobEffects.MOVEMENT_SLOWDOWN);
    }
}