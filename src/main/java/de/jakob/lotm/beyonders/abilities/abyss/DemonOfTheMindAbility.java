package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.joml.Vector3f;
    
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DemonOfTheMindAbility extends ToggleAbility {

    private static final double RANGE = 10;
    private static final int SCAN_INTERVAL_TICKS = 4;

    private static final int BASE_DELAY_TICKS = 10;
    private static final int DELAY_PER_SEQ_GAP = 5;
    private static final int MAX_DELAY_TICKS = 60;

    private static final DustParticleOptions MIND_DUST = new DustParticleOptions(new Vector3f(0.25f, 0f, 0.15f), 1.2f);
    private record Affect(int delay, long expireAt) {}
    private static final Set<UUID> active = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Affect> affected = new ConcurrentHashMap<>();
    // Prevents replayed abilities from being delayed again.
    private static final Set<UUID> mindReplaying = ConcurrentHashMap.newKeySet();
    // Prevents multiple delayed casts from being queued.
    private static final Set<UUID> mindPending = ConcurrentHashMap.newKeySet();

    public DemonOfTheMindAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = true;
        cannotBeStolen = true;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 4));
    }
    @Override
    protected float getSpiritualityCost() {
        return 40;
    }
    @Override
    public void start(Level level, LivingEntity entity) {if (!level.isClientSide) active.add(entity.getUUID());}
    @Override
    public void stop(Level level, LivingEntity entity) {if (!level.isClientSide) active.remove(entity.getUUID());}
    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        active.add(entity.getUUID());
        if (entity.tickCount % SCAN_INTERVAL_TICKS != 0) return;
        int casterSeq = BeyonderData.getSequence(entity);
        long expireAt = serverLevel.getGameTime() + SCAN_INTERVAL_TICKS * 2L;
        for (LivingEntity e : serverLevel.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(RANGE), x -> x != entity && x.isAlive() && x.distanceTo(entity) <= RANGE)) {
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            if (AllyUtil.areAllies(entity, e)) continue;
            int targetSeq = BeyonderData.isBeyonder(e) ? BeyonderData.getSequence(e) : 10;
            // Only weaker sequences are affected.
            if (targetSeq <= casterSeq) continue;
            int delay = Math.min(MAX_DELAY_TICKS, BASE_DELAY_TICKS + DELAY_PER_SEQ_GAP * (targetSeq - casterSeq - 1));
            affected.merge(e.getUUID(), new Affect(delay, expireAt), (a, b) -> a.delay() >= b.delay() ? new Affect(a.delay(), expireAt) : b);
            if (e.tickCount % 20 == 0) ParticleUtil.spawnParticles(serverLevel, MIND_DUST, e.getEyePosition().add(0, 0.4, 0), 3, 0.25, 0);
        }
    }
    @SubscribeEvent
    public static void onMindAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel serverLevel)) return;
        Affect affect = affected.get(user.getUUID());
        if (affect == null) return;
        if (serverLevel.getGameTime() > affect.expireAt()) {
            affected.remove(user.getUUID(), affect);
            return;
        }
        UUID id = user.getUUID();
        if (mindReplaying.contains(id)) return;
        event.setCanceled(true);
        if (!mindPending.add(id)) return;
        Ability ability = event.getAbility();
        ServerScheduler.scheduleDelayed(affect.delay(), () -> {
            mindPending.remove(id);
            if (!user.isAlive()) return;
            mindReplaying.add(id);
            try {ability.useAbility(serverLevel, user);}
            finally {mindReplaying.remove(id);}
        }, serverLevel);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        active.remove(id);
        affected.remove(id);
        mindPending.remove(id);
        mindReplaying.remove(id);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
