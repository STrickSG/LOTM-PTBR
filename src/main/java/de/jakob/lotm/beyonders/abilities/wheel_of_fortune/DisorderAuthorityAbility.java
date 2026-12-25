package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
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
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DisorderAuthorityAbility extends SelectableAbility {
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
        canBeImitated = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(35000f, 22000f, 14000f, 8000f));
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
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.disorder_authority.distort",
                "ability.lotmcraft.disorder_authority.realm",
                "ability.lotmcraft.disorder_authority.luck",
                "ability.lotmcraft.disorder_authority.position",
                "ability.lotmcraft.disorder_authority.chaos"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 0) return new String[]{"ability.lotmcraft.disorder_authority.distort"};
        return getAllAbilityNames();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server)) return;
        if (selectedAbility <= 0 || BeyonderData.getSequence(entity) > 0) {
            distort(server, entity);
            return;
        }
        if (!(entity instanceof ServerPlayer caster)) return;
        List<LivingEntity> targets = targets(caster);
        switch (selectedAbility) {
            case 1 -> realm(caster, targets);
            case 2 -> luck(caster, targets);
            case 3 -> positions(caster, targets);
            default -> {
                luck(caster, targets);
                positions(caster, targets);
                realm(caster, targets);
            }
        }
        List<ServerPlayer> players = new ArrayList<>();
        for (LivingEntity living : targets) if (living instanceof ServerPlayer player) players.add(player);
        FateAbility.scramble(players);
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.disorder_authority.chaos_done", targets.size()).withColor(0xFFc0f6fc));
    }

    private void distort(ServerLevel server, LivingEntity entity) {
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
        if (entity == null || !disordered(entity) || FateKeeperAbility.hits(entity)) return;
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
        if (entity.tickCount % (20 * LOOK_AWAY_SECONDS) == 0 && disordered(entity)) lookAside(entity);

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

    private static List<LivingEntity> targets(ServerPlayer caster) {
        List<LivingEntity> found = new ArrayList<>();
        AABB box = caster.getBoundingBox().inflate(100);
        for (LivingEntity living : caster.serverLevel().getEntitiesOfClass(LivingEntity.class, box)) {
            if (living == caster || !living.isAlive() || living instanceof ArmorStand) continue;
            if (living instanceof Player player && player.isSpectator()) continue;
            if (living.distanceToSqr(caster) > 100d * 100d) continue;
            found.add(living);
        }
        return found;
    }

    private static void realm(ServerPlayer caster, List<LivingEntity> targets) {
        List<ServerLevel> worlds = new ArrayList<>();
        for (ServerLevel world : caster.server.getAllLevels()) worlds.add(world);
        if (worlds.isEmpty()) return;
        for (LivingEntity living : targets) {
            ServerLevel dest = worlds.get(caster.getRandom().nextInt(worlds.size()));
            BlockPos spot = landing(dest, caster);
            living.teleportTo(dest, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), living.getYRot(), living.getXRot());
            living.resetFallDistance();
        }
    }

    private static BlockPos landing(ServerLevel dest, ServerPlayer caster) {
        BlockPos spawn = dest.getSharedSpawnPos();
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = spawn.getX() + caster.getRandom().nextInt(65) - 32;
            int z = spawn.getZ() + caster.getRandom().nextInt(65) - 32;
            int y = surface(dest, x, z);
            if (y > dest.getMinBuildHeight()) return new BlockPos(x, y, z);
        }
        int y = surface(dest, spawn.getX(), spawn.getZ());
        if (y <= dest.getMinBuildHeight()) y = Math.max(spawn.getY(), dest.getMinBuildHeight() + 1);
        return new BlockPos(spawn.getX(), y, spawn.getZ());
    }

    private static int surface(ServerLevel dest, int x, int z) {
        dest.getChunk(x >> 4, z >> 4);
        int y = dest.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y >= dest.getMaxBuildHeight()) return dest.getMinBuildHeight();
        return y;
    }

    private static void luck(ServerPlayer caster, List<LivingEntity> targets) {
        for (LivingEntity living : targets) {
            if ("wheel_of_fortune".equals(BeyonderData.getPathway(living))) continue;
            int roll = caster.getRandom().nextInt(2001) - 1000;
            AbilityUtil.setTargetLuck(caster, living, roll);
        }
    }

    private static void positions(ServerPlayer caster, List<LivingEntity> targets) {
        if (targets.size() < 2) return;
        List<Vec3> places = new ArrayList<>();
        for (LivingEntity living : targets) places.add(living.position());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) order.add(i);
        Collections.shuffle(order);
        boolean same = true;
        for (int i = 0; i < order.size(); i++) if (order.get(i) != i) same = false;
        if (same) Collections.rotate(order, 1);
        for (int i = 0; i < targets.size(); i++) {
            Vec3 at = places.get(order.get(i));
            LivingEntity living = targets.get(i);
            living.teleportTo(at.x, at.y, at.z);
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 10, 0, false, false, true));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 24);
    }
}
