package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.beyonders.abilities.visionary.passives.MetaAwarenessAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import de.jakob.lotm.util.LotmText;

public class JurisdictionAbility extends Ability {

    public static final List<JurisdictionZone> ACTIVE_ZONES = new CopyOnWriteArrayList<>();

    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.75f, 0.0f), 1.2f);

    public JurisdictionAbility(String id) {
        super(id, 0f, "jurisdiction");
        hasOptimalDistance = false;
        this.doesNotIncreaseDigestion = true;
        canBeUsedInArtifact = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("justiciar", 8);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;

        ServerLevel serverLevel = (ServerLevel) level;
        Optional<JurisdictionZone> existing = ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(entity.getUUID()))
                .findFirst();

        if (existing.isPresent()) {
            JurisdictionZone zone = existing.get();
            zone.deactivate();
            ACTIVE_ZONES.remove(zone);
            FxHandler.cancelOnEntity(serverLevel, zone.auraEffect);
            FxHandler.play(serverLevel, "jurisdiction_dismiss", entity.position(), 1);

            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.6f);
            AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.jurisdiction_dismissed", "§6⚖ §eJurisdiction §7dismissed §6⚖"));
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, 0, 0));
            return;
        }

        int radius = (int) (200 * multiplier(entity));
        JurisdictionZone zone = new JurisdictionZone(entity.getUUID(), serverLevel, (int) entity.getX(), (int) entity.getZ(), radius);
        ACTIVE_ZONES.add(zone);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6f, 0.4f);
        AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.jurisdiction_established", "§6⚖ §eJurisdiction §festablished §6⚖"));

        spawnEstablishEffect(serverLevel, entity.position(), radius);
        zone.auraEffect = FxHandler.playAtFeet(serverLevel, "jurisdiction_aura", entity);
        startZoneTasks(zone, entity);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, radius, 0));
    }

    private void spawnEstablishEffect(ServerLevel level, Vec3 center, int radius) {
        FxHandler.play(level, "jurisdiction_establish", center, 1);
    }

    private void startZoneTasks(JurisdictionZone zone, LivingEntity owner) {
        Location ownerLoc = new Location(owner.position(), zone.level);

        ServerScheduler.scheduleRepeating(
                0, 10, -1,
                () -> {
                    if (!zone.active) return;
                    double y = owner.getY();
                    double time = System.currentTimeMillis() * 0.003;
                    for (int deg = 0; deg < 360; deg += 5) {
                        double rad = Math.toRadians(deg);
                        double x = zone.centerX + zone.radius * Math.cos(rad);
                        double z = zone.centerZ + zone.radius * Math.sin(rad);
                        double yOff = Math.sin(time + Math.toRadians(deg)) * 0.3;
                        zone.level.sendParticles(GOLD_DUST, x, y + yOff, z, 1, 0, 0.05, 0, 0);
                        if (deg % 30 == 0) {
                            zone.level.sendParticles(ParticleTypes.ENCHANT, x, y + 0.5, z, 1, 0, 0.3, 0, 0.02);
                        }
                    }
                },
                zone.level,
                () -> zone.active
        );

        ServerScheduler.scheduleRepeating(
                0, 5, -1,
                () -> {
                    if (!zone.active) return;

                    List<Player> nearby = zone.level.getEntitiesOfClass(
                            Player.class,
                            owner.getBoundingBox().inflate(zone.radius),
                            e -> e != owner
                    );

                    Set<UUID> seen = new HashSet<>();
                    for (Player e : nearby) {
                        if(VisionaryHandler.shouldStayInvisible(BeyonderData.getSequence(owner), e))
                            continue;

                        boolean inside = zone.contains(e);
                        UUID id = e.getUUID();
                        seen.add(id);



                        if (inside && !zone.inside.contains(id)) {
                            zone.inside.add(id);
                            de.jakob.lotm.util.helper.MessageUtil.actionBar(owner, Component.translatableWithFallback("lotmcraft.text.has_entered_your_jurisdiction", "§6⚖ §e%s §fhas entered your §eJurisdiction §6⚖", String.valueOf(e.getName().getString())));
                            zone.level.playSound(null, owner.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 1.5f);

                            if(owner instanceof ServerPlayer ownerServer && e instanceof ServerPlayer eServer)
                                MetaAwarenessAbility.sendWithMessage(ownerServer, eServer, LotmText.k("lotmcraft.text.you_are_under_effect_of", "You are under effect of %s", this.getId()));
                        }

                        if (!inside && zone.inside.contains(id)) {
                            zone.inside.remove(id);
                            de.jakob.lotm.util.helper.MessageUtil.actionBar(owner, Component.translatableWithFallback("lotmcraft.text.has_left_your_jurisdiction", "§6⚖ §e%s §fhas left your §eJurisdiction §6⚖", String.valueOf(e.getName().getString())));
                            zone.level.playSound(null, owner.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);

                            if(owner instanceof ServerPlayer ownerServer && e instanceof ServerPlayer eServer)
                                MetaAwarenessAbility.sendWithMessage(ownerServer, eServer, LotmText.k("lotmcraft.text.you_are_no_longer_under_effect", "You are no longer under effect of %s", this.getId()));
                        }
                    }

                    zone.inside.removeIf(id -> !seen.contains(id));
                },
                zone.level,
                () -> zone.active
        );

        ServerScheduler.scheduleRepeating(
                0, 20, -1,
                () -> {
                    if (!zone.active || !(owner instanceof ServerPlayer viewer) || owner.level() != zone.level) return;
                    List<LivingEntity> entities = zone.level.getEntitiesOfClass(
                            LivingEntity.class,
                            owner.getBoundingBox().inflate(48),
                            e -> e != owner && zone.contains(e)
                                    && !VisionaryHandler.shouldStayInvisible(BeyonderData.getSequence(owner), e)
                    );
                    for (LivingEntity target : entities) {
                        FxHandler.playAtFeetFor(viewer, "jurisdiction_mark", target);
                    }
                },
                zone.level,
                () -> zone.active
        );
    }

    public static boolean isInsideJurisdiction(LivingEntity e) {
        for (JurisdictionZone z : ACTIVE_ZONES) {
            if (z.ownerId.equals(e.getUUID()) && z.contains(e)) return true;
        }
        return false;
    }

    public static int getModifiedEyeRadius(LivingEntity e, int original) {
        return isInsideJurisdiction(e) ? original * 2 : original;
    }

    public static boolean isEyeFree(LivingEntity e) {
        return isInsideJurisdiction(e);
    }

    public static class JurisdictionZone {
        public final UUID ownerId;
        public final ServerLevel level;
        public final int centerX, centerZ;
        public final int radius;

        public boolean active = true;
        public UUID auraEffect;
        public final Set<UUID> inside = new HashSet<>();
        public final AtomicBoolean stopCondition = new AtomicBoolean(false);

        public JurisdictionZone(UUID ownerId, ServerLevel level, int x, int z, int radius) {
            this.ownerId = ownerId;
            this.level = level;
            this.centerX = x;
            this.centerZ = z;
            this.radius = radius;
        }

        public void deactivate() {
            active = false;
            stopCondition.set(true);
        }

        public boolean contains(LivingEntity e) {
            double dx = e.getX() - centerX;
            double dz = e.getZ() - centerZ;
            return (dx * dx + dz * dz) <= (radius * radius);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && NPCAI.worthy(entity);
    }
}