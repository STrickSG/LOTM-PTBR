package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.sun.HolyOathAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.FearAuraDelayPacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FearAuraAbility extends ToggleAbility {

    // Pathways that are immune to the fear aura. Edit this list as needed.
    private static final Set<String> IMMUNE_PATHWAYS = Set.of("abyss","red_priest","darkness","twilight_giant");

    private static final int RADIUS = 20;
    private static final int TICK_RATE = 10;

    private static final int BASE_DELAY_TICKS = 10;
    private static final int DELAY_PER_SEQ_GAP = 5;
    private static final int MAX_DELAY_TICKS = 60;

    private static final int LOOK_RANGE = 10;
    private static final float SANITY_PER_CHECK = 0.06168f;
    private static final int NAUSEA_TICKS = 100;

    private record Affect(int delay, long expireAt) {}

    private static final Map<UUID, Affect> affected = new ConcurrentHashMap<>();
    private static final Set<UUID> fearReplaying = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> fearPending = ConcurrentHashMap.newKeySet();

    // Per-caster state
    private final Map<UUID, UUID> effects = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> movementSynced = new ConcurrentHashMap<>();

    public FearAuraAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        autoClear = false;
        postsUsedAbilityEventManually = true;
        interactionRadius = RADIUS;
        canBeCopied = false;
        canBeUsedInArtifact = true;
        canBeShared = false;
        tickRate = TICK_RATE;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(150f, 100f, 50f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 50;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        effects.put(entity.getUUID(), EffectManager.playMovableEffect(EffectIds.FEAR_AURA, serverLevel, entity, EffectParams.asInfinite()));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            UUID effect = effects.remove(entity.getUUID());
            if (effect != null) EffectManager.cancelEffect(effect, serverLevel);
            Set<UUID> synced = movementSynced.remove(entity.getUUID());
            if (synced != null) releaseMovementDelay(synced, serverLevel, Set.of());
        }
        clearArtifactScaling(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (entity.level() != serverLevel) {
            cancel(serverLevel, entity);
            return;
        }

        UUID effect = effects.get(entity.getUUID());
        if (effect != null) EffectManager.updateEffectPosition(effect, entity.getX(), entity.getY(), entity.getZ(), serverLevel);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, interactionRadius, interactionCacheTicks));

        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        Set<UUID> synced = movementSynced.computeIfAbsent(entity.getUUID(), id -> ConcurrentHashMap.newKeySet());

        Location loc = new Location(entity.position(), serverLevel);
        if (InteractionHandler.isInteractionPossible(loc, "purification", casterSeq) || InteractionHandler.isInteractionPossible(loc, "sealing", casterSeq)) {
            ParticleUtil.spawnSphereParticles(serverLevel, ParticleTypes.END_ROD, entity.getEyePosition().subtract(0, .5, 0), 1, 30);
            releaseMovementDelay(synced, serverLevel, Set.of());
            return;
        }
        // Stays valid across tick intervals, with a little slack.
        long expireAt = serverLevel.getGameTime() + TICK_RATE * 2L;
        Set<UUID> currentlyAffected = new HashSet<>();
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS * multiplier(entity))) {
            if (isImmune(entity, e, casterSeq)) continue;
            if (hasMoraleProtection(serverLevel, e, casterSeq)) continue;
            int targetSeq = BeyonderData.isBeyonder(e) ? BeyonderData.getSequence(e) : 10;
            int delay = Math.min(MAX_DELAY_TICKS, BASE_DELAY_TICKS + DELAY_PER_SEQ_GAP * (targetSeq - casterSeq - 1));
            // Ability input delay
            affected.merge(e.getUUID(), new Affect(delay, expireAt), (a, b) -> a.delay() >= b.delay() ? new Affect(a.delay(), expireAt) : b);
            if (e instanceof ServerPlayer sp) {
                currentlyAffected.add(sp.getUUID());
                synced.add(sp.getUUID());
                sendMovementDelay(sp, delay);
            }
            boolean looking = AbilityUtil.getTargetEntity(e, LOOK_RANGE, 5f, true) == entity;
            if (looking) {
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 5, false, false, false));
                e.getData(ModAttachments.SANITY_COMPONENT.get()).decreaseSanityWithSequenceDifference(
                        SANITY_PER_CHECK * multiplier(entity), e, targetSeq, casterSeq);
            }
        }

        releaseMovementDelay(synced, serverLevel, currentlyAffected);
    }

    private static boolean isImmune(LivingEntity caster, LivingEntity target, int casterSeq) {
        if (target == caster || !target.isAlive()) return true;
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return true;
        if (AllyUtil.areAllies(caster, target)) return true;

        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
        if (targetSeq < casterSeq) return true;
        if (targetSeq == casterSeq && BeyonderData.isBeyonder(target)) {
            String pathway = BeyonderData.getPathway(target);
            return pathway != null && IMMUNE_PATHWAYS.contains(pathway);
        }
        return false;
    }

    private static void releaseMovementDelay(Set<UUID> synced, ServerLevel level, Set<UUID> keepAffected) {
        synced.removeIf(id -> {
            if (keepAffected.contains(id)) return false;
            if (level.getPlayerByUUID(id) instanceof ServerPlayer sp) sendMovementDelay(sp, 0);
            return true;
        });
    }
    private static void sendMovementDelay(ServerPlayer player, int delayTicks) {
        PacketHandler.sendToPlayer(player, new FearAuraDelayPacket(delayTicks));
    }
    private static boolean hasMoraleProtection(ServerLevel level, LivingEntity target, int casterSeq) {
        Location targetLoc = new Location(target.position(), level);
        if (InteractionHandler.isInteractionPossibleForEntity(targetLoc, "morale_boost", casterSeq, target)) return true;
        int targetSeq = BeyonderData.getSequence(target);
        return ToggleAbility.getActiveAbilitiesForEntity(target).stream().anyMatch(a -> a instanceof HolyOathAbility) && targetSeq <= casterSeq;
    }

    @SubscribeEvent
    public static void onFearAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel serverLevel)) return;
        UUID id = user.getUUID();
        Affect affect = affected.get(id);
        if (affect == null) return;
        if (serverLevel.getGameTime() > affect.expireAt()) {
            affected.remove(id, affect);
            return;
        }
        if (fearReplaying.contains(id)) return;

        event.setCanceled(true);
        if (!fearPending.add(id)) return;
        Ability ability = event.getAbility();
        ServerScheduler.scheduleDelayed(affect.delay(), () -> {
            fearPending.remove(id);
            if (!user.isAlive()) return;
            fearReplaying.add(id);
            try { ability.useAbility(serverLevel, user); }
            finally { fearReplaying.remove(id); }
        }, serverLevel);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        affected.remove(id);
        fearPending.remove(id);
        fearReplaying.remove(id);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 16);
    }
}