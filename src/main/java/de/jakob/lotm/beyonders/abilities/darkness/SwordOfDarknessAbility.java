package de.jakob.lotm.beyonders.abilities.darkness;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DarknessSwordSurgeVisualPayload;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessTiming.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SwordOfDarknessAbility extends Ability {
    private static final Set<UUID> STRIKING = new HashSet<>();    private static final int SUMMON_TICKS = 20 * 30;
    private static final int RESURGE_DELAY_TICKS = 40;

    private static final double SLASH_RADIUS = 3;
    private static final int AIM_RANGE = 60;

    private static SwordOfDarknessAbility instance;

    private static final class Session {
        final UUID effectId;
        final long expireTick;
        int state;
        long chargeStart;
        boolean fired;
        long nextSurge;
        int cycle;

        Session(UUID effectId, long expireTick) { this.effectId = effectId; this.expireTick = expireTick; }
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    public SwordOfDarknessAbility(String id) {
        super(id, 8, "darkness");
        optimalDistance = 8.0f;
        autoClear = false;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5, 6, 8));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9500f, 6750f, 4400f, 2850f));

        baseDamage = 24;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        instance = this;

        endSession(serverLevel, entity.getUUID());
        UUID effectId = EffectManager.playMovableEffect(EffectIds.BONE_SWORDS_OF_DARKNESS, serverLevel, entity, EffectParams.asInfinite());
        Session session = new Session(effectId, serverLevel.getGameTime() + SUMMON_TICKS);
        SESSIONS.put(entity.getUUID(), session);
        ServerScheduler.scheduleDelayed(SUMMON_TICKS, () -> {
            if (SESSIONS.get(entity.getUUID()) == session) endSession(serverLevel, entity.getUUID());
        }, serverLevel);
    }

    private static void endSession(ServerLevel level, UUID owner) {
        Session old = SESSIONS.remove(owner);
        if (old != null) EffectManager.cancelEffect(old.effectId, level);
    }

    public static boolean hasActiveSwords(UUID owner) {
        return SESSIONS.containsKey(owner);
    }

    public static void surge(ServerPlayer player) {
        if (instance == null) return;
        ServerLevel level = player.serverLevel();
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;
        long now = level.getGameTime();
        if (!player.isAlive() || now > session.expireTick) { endSession(level, player.getUUID()); return; }

        if (session.state == 0) {
            if (now < session.nextSurge) return;
            session.state = 1;
            session.chargeStart = now;
            session.fired = false;
            int cycle = ++session.cycle;
            PacketHandler.sendToNearbyPlayers(new DarknessSwordSurgeVisualPayload(player.getId(), PHASE_CHARGE), level, player.position(), 128);
            ServerScheduler.scheduleDelayed(FIRE_AT, () -> {
                if (session.cycle == cycle) fire(level, player, session);
            }, level);
        } else if (!session.fired && now - session.chargeStart >= CHARGE_TICKS) {
            fire(level, player, session);
        }
    }

    private static void fire(ServerLevel level, ServerPlayer player, Session session) {
        if (session.fired) return;
        session.fired = true;
        if (SESSIONS.get(player.getUUID()) != session || !player.isAlive()) return;
        PacketHandler.sendToNearbyPlayers(new DarknessSwordSurgeVisualPayload(player.getId(), PHASE_FIRE), level, player.position(), 128);
        instance.fireSlash(level, player);
        session.state = 0;
        session.nextSurge = level.getGameTime() + RESURGE_DELAY_TICKS;
    }

    private void fireSlash(ServerLevel serverLevel, LivingEntity entity) {
        Level level = serverLevel;
        STRIKING.add(entity.getUUID());
        AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, null, 25, entity.position(),
                new MobEffectInstance(MobEffects.BLINDNESS, 20, 0, false, false, false));

        Vec3 startLoc = entity.getEyePosition().add(entity.getLookAngle().scale(1.5));
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, AIM_RANGE, 4);
        Vec3 dir = targetLoc.subtract(startLoc).normalize();
        double travel = SLASH_RANGE;
        double visualDistance = Mth.clamp(startLoc.distanceTo(targetLoc), 12, SLASH_RANGE);
        Vec3 endLoc = startLoc.add(dir.scale(visualDistance));
        int ticks = (int) Math.ceil(travel / SLASH_SPEED);
        int visualTicks = (int) Math.ceil(visualDistance / SLASH_SPEED);

        EffectManager.playDirectionalEffect(EffectIds.DARKNESS_WORLD_CUT, startLoc.x, startLoc.y, startLoc.z,
                endLoc.x, endLoc.y, endLoc.z, visualTicks + 45, serverLevel);

        float damage = baseDamage * multiplier(entity);
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        AtomicInteger step = new AtomicInteger();

        ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
            int s = step.getAndIncrement();
            double from = s * SLASH_SPEED;
            double to = Math.min(travel, (s + 1) * SLASH_SPEED);
            Vec3 center = startLoc.add(dir.scale(to));

            boolean purified = InteractionHandler.isInteractionPossible(new Location(center, level), "purification", seq);
            float damageMult = purified ? 0.5f : 1f;

            for (double y = -SLASH_HALF_HEIGHT; y <= SLASH_HALF_HEIGHT; y += 2) {
                Vec3 point = center.add(0, y, 0);
                AbilityUtil.damageNearbyEntities(serverLevel, entity, SLASH_RADIUS, damage / 2 * damageMult, point, true, false, false, 1,
                        ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity));
                AbilityUtil.damageNearbyEntities(serverLevel, entity, SLASH_RADIUS, damage / 2 * damageMult, point, true, false, false, 1,
                        ModDamageTypes.source(level, ModDamageTypes.HORROR, entity));
            }

            if (seq <= 1) {
                AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 20).forEach(e -> {
                    int actualDuration = 20;
                    e.addEffect(new MobEffectInstance(ModEffects.ASLEEP, actualDuration, 1, false, false, true));
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, actualDuration, 5, false, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, actualDuration, 4, false, false, false));
                    var pos = e.position();
                    e.setDeltaMovement(Vec3.ZERO);
                    e.setOnGround(true);
                    e.hurtMarked = true;
                    e.teleportTo(pos.x, pos.y, pos.z);

                    Location eLoc = new Location(e.position(), serverLevel);
                    boolean hasMorale = InteractionHandler.isInteractionPossibleForEntity(eLoc, "morale_boost", seq, e);
                    int duration = hasMorale ? 20 : 20 * 2;
                    BeyonderData.addModifierWithTimeLimit(e, "sword_of_darkness_multiplier_reduction", 0.7, duration);
                });
            }

            if (BeyonderData.isGriefingEnabled(entity)) {
                Set<BlockPos> cleared = new HashSet<>();
                for (double d = from; d <= to; d += 0.5) {
                    Vec3 col = startLoc.add(dir.scale(d));
                    for (double y = -SLASH_HALF_HEIGHT; y <= SLASH_HALF_HEIGHT; y += 0.5) {
                        BlockPos bp = BlockPos.containing(col.add(0, y, 0));
                        if (!cleared.add(bp)) continue;
                        if (serverLevel.getBlockState(bp).getDestroySpeed(level, bp) < 0) continue;
                        serverLevel.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }, () -> {
            STRIKING.remove(entity.getUUID());
            clearArtifactScaling(entity);
        }, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
    }

    public static boolean strikes(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || !STRIKING.contains(attacker.getUUID())) return false;
        return source.is(ModDamageTypes.DARKNESS) || source.is(ModDamageTypes.HORROR);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void weaken(LivingIncomingDamageEvent event) {
        if (!strikes(event.getSource())) return;
        String path = BeyonderData.getPathway(event.getEntity());
        if (!path.equals("twilight_giant") && !path.equals("sun") && !path.equals("tyrant")) return;
        event.setAmount(event.getAmount() * 0.3f);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3000;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20);
    }
}
