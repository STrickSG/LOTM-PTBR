package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.EyeOfOrderGlowPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonEntityEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class EyeOfOrderAbility extends ToggleAbility {

    public static final List<EyeZone> ACTIVE_ZONES = new CopyOnWriteArrayList<>();

    private static final int TICK_RATE = 10;
    private static final int DURATION = 20 * 60 * 5;

    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(
            new Vector3f(1.0f, 0.9f, 0.3f), 1.0f);
    private static final DustParticleOptions RED_DUST = new DustParticleOptions(
            new Vector3f(0.9f, 0.2f, 0.1f), 1.0f);
    private static final DustParticleOptions BLACK_DUST = new DustParticleOptions(
            new Vector3f(0.05f, 0.05f, 0.05f), 1.0f);

    public EyeOfOrderAbility(String id) {
        super(id, "eye_of_order");
        hasOptimalDistance = false;
        canBeUsedInArtifact = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    private static int getRadiusForSequence(int seq) {
        return switch (seq) {
            case 8 -> 15;
            case 7 -> 20;
            case 6 -> 25;
            case 5 -> 30;
            case 4 -> 40;
            case 3 -> 50;
            case 2 -> 100;
            case 1 -> 150;
            case 0 -> 250;
            default -> 15;
        };
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;

        int sequence = BeyonderData.getSequence(entity);
        int radius = (int) (getRadiusForSequence(sequence) *multiplier(entity));

        BeyonderData.reduceSpirituality(entity, 36);

        EyeZone zone = new EyeZone(entity.getUUID(), entity, (ServerLevel) level, radius);
        ACTIVE_ZONES.add(zone);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, entity.position(), entity, this, interactionFlags, radius, 40));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;

        Optional<EyeZone> zoneOpt = ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(entity.getUUID()))
                .findFirst();

        if (zoneOpt.isEmpty()) return;
        EyeZone zone = zoneOpt.get();

        zone.ticksActive++;
        if (zone.ticksActive >= DURATION) {
            cancel((ServerLevel) level, entity);
            return;
        }

        if(entity instanceof ServerPlayer player)
            PacketHandler.sendToPlayer(player, new PlayPhotonEntityEffectPacket("eye_of_order", player.getId(), 0, 0, 0, 1, null, true, true, UUID.randomUUID(), true));

        if (entity.tickCount % TICK_RATE != 0) return;

        BeyonderData.reduceSpirituality(entity, 3);

        if (BeyonderData.getSpirituality(entity) <= 0) {
            if (entity instanceof ServerPlayer player) {
                player.connection.send(new ClientboundSetActionBarTextPacket(
                        Component.translatableWithFallback("lotmcraft.text.your_spirituality_is_exhausted", "Your spirituality is exhausted.").withColor(0xFF422a2a)
                ));
            }

            cancel((ServerLevel) level, entity);
            return;
        }

        applyGlow(zone);
        spawnParticles(zone);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;

        Optional<EyeZone> existing = ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(entity.getUUID()))
                .findFirst();

        if (existing.isPresent()) {
            EyeZone zone = existing.get();
            cleanupGlow(zone);
            ACTIVE_ZONES.remove(zone);
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, entity.position(), entity, this, interactionFlags, 0, 0));
    }

    private static final int RED = 0xFF3B2E;
    private static final int GOLD = 0xFFC94A;
    private static final int BLACK = 0x4A4A4A;

    private static void applyGlow(EyeZone zone) {
        LivingEntity owner = zone.owner;
        if (owner == null || owner.isRemoved()) return;

        List<LivingEntity> nearby = owner.level().getEntitiesOfClass(
                LivingEntity.class,
                owner.getBoundingBox().inflate(zone.radius),
                e -> e != owner && !VisionaryHandler.shouldStayInvisible(BeyonderData.getSequence(owner), e)
        );

        zone.redGlow.clear();
        zone.blackGlow.clear();
        zone.goldGlow.clear();
        List<Integer> ids = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        for (LivingEntity target : nearby) {
            UUID targetId = target.getUUID();
            int color;
            if (target instanceof Mob mob && (mob.getType().getCategory() == MobCategory.MONSTER || mob.getTarget() != null)) {
                zone.redGlow.add(targetId);
                color = RED;
            } else if (isEvilDisorderMadness(target)) {
                zone.blackGlow.add(targetId);
                color = BLACK;
            } else {
                zone.goldGlow.add(targetId);
                color = GOLD;
            }
            ids.add(target.getId());
            colors.add(color);
        }

        if (owner instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new EyeOfOrderGlowPacket(ids, colors));
        }
    }

    private static void cleanupGlow(EyeZone zone) {
        if (zone.owner instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, EyeOfOrderGlowPacket.off());
        }
    }

    private static void spawnParticles(EyeZone zone) {
        if (!(zone.owner instanceof ServerPlayer player)) return;
        ServerLevel level = zone.level;
        dust(level, player, zone.redGlow, RED_DUST);
        dust(level, player, zone.blackGlow, BLACK_DUST);
        dust(level, player, zone.goldGlow, GOLD_DUST);
    }

    private static void dust(ServerLevel level, ServerPlayer player, Set<UUID> ids, DustParticleOptions dust) {
        for (UUID id : ids) {
            if (level.getEntity(id) instanceof LivingEntity e) {
                level.sendParticles(player, dust, true, e.getX(), e.getY() + 0.1, e.getZ(), 3, 0.2, 0.1, 0.2, 0);
            }
        }
    }

    private static boolean isEvilDisorderMadness(LivingEntity entity) {
        return false;
    }

    public static class EyeZone {
        public final UUID ownerId;
        public final LivingEntity owner;
        public final ServerLevel level;
        public final double radius;

        public int ticksActive = 0;

        public final Set<UUID> redGlow = new HashSet<>();
        public final Set<UUID> blackGlow = new HashSet<>();
        public final Set<UUID> goldGlow = new HashSet<>();

        public EyeZone(UUID ownerId, LivingEntity owner, ServerLevel level, double radius) {
            this.ownerId = ownerId;
            this.owner = owner;
            this.level = level;
            this.radius = radius;
        }

        public Set<UUID> all() {
            Set<UUID> all = new HashSet<>();
            all.addAll(redGlow);
            all.addAll(blackGlow);
            all.addAll(goldGlow);
            return all;
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}