package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.HideCoordinatesPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DisorderAuthorityAbility extends Ability {
    private static final String CARRIER = "lotm_disorder_carrier";
    private static final String OWNER = "lotm_disorder_owner";
    private static final String COORDINATES = "lotm_disorder_f3";
    private static final int TEN_MINUTES = 20 * 60 * 10;
    private static final int TWO_HOURS = 20 * 60 * 60 * 2;
    private static final int LOOK_AWAY_SECONDS = 15;
    private static final Map<UUID, Map<UUID, Long>> nextCalamity = new HashMap<>();

    public DisorderAuthorityAbility(String id) {
        super(id, 10);
        optimalDistance = 12.0f;
        canBeShared = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 4000f, 2800f, 2000f));
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(8, 10, 12, 14));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 2000;
    }

    public static void cleanse(LivingEntity entity) {
        CompoundTag tag = entity.getPersistentData();
        tag.remove(CARRIER);
        tag.remove(OWNER);
        tag.remove(COORDINATES);
        nextCalamity.remove(entity.getUUID());
        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new HideCoordinatesPacket(0));
        }
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 2, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.disorder_authority.no_target").withColor(0xFFc0f6fc));
            return;
        }
        long now = server.getGameTime();
        CompoundTag tag = target.getPersistentData();
        tag.putLong(CARRIER, now + TWO_HOURS);
        tag.putUUID(OWNER, entity.getUUID());
        tag.putLong(COORDINATES, now + TEN_MINUTES);
        if (target instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new HideCoordinatesPacket(TEN_MINUTES));
        }
        lookAside(target);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.disorder_authority.hit", target.getName()).withColor(0xFFc0f6fc));
    }

    @SubscribeEvent
    public static void onUse(AbilityUseEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || !disordered(entity)) return;
        if (entity.level().getRandom().nextFloat() >= 0.2f) return;
        event.setCanceled(true);
        lookAside(entity);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.disorder_authority.failed").withColor(0xFFc0f6fc));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)) return;
        CompoundTag tag = entity.getPersistentData();
        long now = level.getGameTime();
        if (disordered(entity) && entity.tickCount % (20 * LOOK_AWAY_SECONDS) == 0) lookAside(entity);
        if (entity instanceof ServerPlayer player && tag.contains(COORDINATES) && player.tickCount % 100 == 0) {
            long left = tag.getLong(COORDINATES) - now;
            if (left > 0) PacketHandler.sendToPlayer(player, new HideCoordinatesPacket((int) left));
        }
        if (!tag.contains(CARRIER) || entity.tickCount % 40 != 0) return;
        if (now > tag.getLong(CARRIER)) {
            tag.remove(CARRIER);
            tag.remove(OWNER);
            return;
        }
        UUID ownerId = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        if (ready(entity.getUUID(), entity.getUUID(), now)) strike(level, entity, ownerId);
        for (LivingEntity other : AbilityUtil.getNearbyEntities(entity, level, entity.position(), 16)) {
            boolean owner = ownerId != null && other.getUUID().equals(ownerId);
            boolean ally = AllyUtil.areAllies(entity, other) || AllyUtil.areAllies(other, entity);
            boolean fought = entity.getLastHurtByMob() == other || entity.getLastHurtMob() == other;
            if (!owner && !ally && !fought) continue;
            if (!ready(entity.getUUID(), other.getUUID(), now)) continue;
            strike(level, other, ownerId);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getTarget() instanceof LivingEntity carrier)) return;
        CompoundTag tag = carrier.getPersistentData();
        if (!tag.contains(CARRIER) || level.getGameTime() > tag.getLong(CARRIER)) return;
        UUID ownerId = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        long now = level.getGameTime();
        if (ready(carrier.getUUID(), carrier.getUUID(), now)) strike(level, carrier, ownerId);
        if (!ready(carrier.getUUID(), event.getEntity().getUUID(), now)) return;
        strike(level, event.getEntity(), ownerId);
    }

    private static boolean ready(UUID carrier, UUID other, long now) {
        Map<UUID, Long> waits = nextCalamity.computeIfAbsent(carrier, id -> new HashMap<>());
        if (now < waits.getOrDefault(other, 0L)) return false;
        waits.put(other, now + 300);
        return true;
    }

    private static boolean disordered(LivingEntity entity) {
        CompoundTag tag = entity.getPersistentData();
        if (!tag.contains(COORDINATES)) return false;
        if (entity.level().getGameTime() > tag.getLong(COORDINATES)) {
            tag.remove(COORDINATES);
            return false;
        }
        return true;
    }

    private static void lookAside(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        float yaw = level.getRandom().nextFloat() * 360f;
        float pitch = level.getRandom().nextFloat() * 50f - 25f;
        entity.setYRot(yaw);
        entity.setXRot(pitch);
        entity.setYHeadRot(yaw);
        if (entity instanceof ServerPlayer player) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        }
    }

    private static void strike(ServerLevel level, LivingEntity victim, UUID ownerId) {
        Calamity calamity = switch (level.getRandom().nextInt(3)) {
            case 0 -> new Tornado();
            case 1 -> new Earthquake();
            default -> new Meteor();
        };
        LivingEntity caster = null;
        if (ownerId != null) {
            Entity found = level.getEntity(ownerId);
            if (found instanceof LivingEntity living) caster = living;
        }
        boolean grief = caster instanceof Player player && BeyonderData.isGriefingEnabled(player);
        calamity.spawnCalamity(level, victim.position(), 14f, grief, caster);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 24);
    }
}
