
package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UndyingBloodAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BloodDodgeAbility extends ToggleAbility {

    private static final float BLOOD_COST = 30f;
    private static final int COOLDOWN_TICKS = 7;
    private static final int DODGE_TICKS = 7;
    private static final double DODGE_DISTANCE = 0.65;

    private static final DustParticleOptions AFTERIMAGE =
            new DustParticleOptions(new Vector3f(0.55f, 0.02f, 0.05f), 1.6f);

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_DODGE = new ConcurrentHashMap<>();
    private static final Map<UUID, DodgeState> DODGING = new ConcurrentHashMap<>();

    private record DodgeState(Vec3 direction, Vec3 forward, int tick) {}

    public BloodDodgeAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        autoClear = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 2));
    }
    @Override
    protected float getSpiritualityCost() {
        return 0;
    }
    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.add(entity.getUUID());
    }
    @Override
    public void stop(Level level, LivingEntity entity) {
        ACTIVE.remove(entity.getUUID());
        DODGING.remove(entity.getUUID());
    }
    @Override
    public void tick(Level level, LivingEntity entity) {}
    private static boolean isDodgeable(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || UndyingBloodAbility.isPurification(source)) return false;
        if (source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_LIGHTNING)
                || source.is(DamageTypeTags.IS_DROWNING)) return false;

        return source.getDirectEntity() != null;
    }
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ACTIVE.contains(player.getUUID())) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        DamageSource source = event.getSource();
        if (!isDodgeable(source)) return;
        long now = level.getGameTime();
        Long last = LAST_DODGE.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) return;
        if (!UndyingBloodAbility.hasBloodSovereign(player)) return;
        Vec3 threat = source.getSourcePosition() != null ? source.getSourcePosition() : Objects.requireNonNull(source.getDirectEntity()).position();
        Vec3 dest = findDodgeSpot(player, threat);
        if (dest == null) return;
        if (!BloodDomainAbility.spendBloodOnly(player, BLOOD_COST)) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        LAST_DODGE.put(player.getUUID(), now);
        event.setCanceled(true);
        Vec3 from = player.position().add(0, player.getBbHeight() / 2, 0);
        ParticleUtil.spawnSphereParticles(level, AFTERIMAGE, from, 0.8, 40);
        Vec3 dodgeDirection = dest.subtract(player.position()).normalize();
        Vec3 forward = player.getLookAngle();
        forward = new Vec3(forward.x, 0, forward.z);
        if (forward.lengthSqr() < 1.0E-4) {
            forward = dodgeDirection;
        }
        forward = forward.normalize();
        DODGING.put(player.getUUID(), new DodgeState(dodgeDirection, forward, 0));
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.0f, 0.6f);
    }

    private static Vec3 findDodgeSpot(ServerPlayer player, Vec3 threat) {
        Vec3 away = player.position().subtract(threat);
        away = new Vec3(away.x, 0, away.z);
        if (away.lengthSqr() < 1.0E-4) {
            away = player.getLookAngle().multiply(-1, 0, -1);
        }
        away = away.normalize();
        Vec3 side = new Vec3(-away.z, 0, away.x);
        boolean flip = player.getRandom().nextBoolean();
        Vec3[] options = {
                side.scale(flip ? 1 : -1),
                side.scale(flip ? -1 : 1)
        };
        for (Vec3 dir : options) {
            Vec3 offset = dir.scale(DODGE_DISTANCE);
            if (player.level().noCollision(player, player.getBoundingBox().move(offset))) return player.position().add(offset);
        }
        return null;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DodgeState state = DODGING.get(player.getUUID());
        if (state == null) return;
        if (!player.isAlive() || !ACTIVE.contains(player.getUUID())) {
            DODGING.remove(player.getUUID());
            return;
        }
        int tick = state.tick();
        if (tick >= DODGE_TICKS) {
            DODGING.remove(player.getUUID());
            return;
        }
        double progress = (tick + 1.0) / DODGE_TICKS;
        double sidewaysStrength = Math.cos(progress * Math.PI / 2);
        double forwardStrength = Math.sin(progress * Math.PI / 2);
        Vec3 movement = state.direction().scale(sidewaysStrength).add(state.forward().scale(forwardStrength)).normalize().scale(0.45);
        player.setDeltaMovement(movement.x, player.getDeltaMovement().y, movement.z);
        player.hurtMarked = true;
        DODGING.put(player.getUUID(), new DodgeState(state.direction(), state.forward(), tick + 1));
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACTIVE.remove(id);
        DODGING.remove(id);
        LAST_DODGE.remove(id);
    }
}
