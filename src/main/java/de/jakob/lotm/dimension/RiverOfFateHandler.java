package de.jakob.lotm.dimension;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RiverOfFateHandler {

    private static final String TAG = "lotm_river_return";
    private static final double REACH = 12;
    private static final double SPEED = 1;
    private static final double SWIM = 0.3;
    private static final String SKY = "lotm_river_sky";
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "river_of_fate");
    private static final ResourceLocation SWIM_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "river_of_fate_swim");
    private static final Set<UUID> open = new HashSet<>();
    private static final Map<UUID, Long> untagged = new HashMap<>();

    public static boolean toggle(ServerLevel origin, LivingEntity caster) {
        MinecraftServer server = origin.getServer();
        ServerLevel river = server.getLevel(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY);
        if (river == null) return false;
        boolean ownsVisit = open.contains(caster.getUUID()) || caster.getUUID().equals(ownerOf(caster));
        if (ownsVisit) {
            open.remove(caster.getUUID());
            leave(server, caster.getUUID());
            return true;
        }
        if (inside(caster)) return false;
        enter(origin, river, caster);
        return true;
    }

    private static void enter(ServerLevel origin, ServerLevel river, LivingEntity caster) {
        List<LivingEntity> group = new ArrayList<>();
        group.add(caster);
        AABB box = caster.getBoundingBox().inflate(REACH);
        for (LivingEntity other : origin.getEntitiesOfClass(LivingEntity.class, box, living -> living.isAlive() && living != caster)) {
            group.add(other);
        }
        river.getChunk(0, 0);
        open.add(caster.getUUID());
        discardSkyBlocks(river);
        int count = group.size();
        for (int i = 0; i < count; i++) {
            LivingEntity living = group.get(i);
            if (!living.isAlive() || inside(living)) continue;
            remember(living, caster.getUUID());
            double angle = count == 1 ? 0 : i * Math.PI * 2 / count;
            double radius = count == 1 ? 0 : 2.5;
            living.resetFallDistance();
            living.teleportTo(river, 0.5 + Math.cos(angle) * radius, 65, 8 + Math.sin(angle) * radius,
                    Set.of(), 180f, -18f);
        }
    }

    private static void leave(MinecraftServer server, UUID caster) {
        open.remove(caster);
        List<LivingEntity> marked = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && caster.equals(ownerOf(living))) marked.add(living);
            }
        }
        for (LivingEntity living : marked) sendHome(server, living);
    }

    private static void remember(LivingEntity living, UUID caster) {
        CompoundTag data = new CompoundTag();
        data.putString("dim", living.level().dimension().location().toString());
        data.putDouble("x", living.getX());
        data.putDouble("y", living.getY());
        data.putDouble("z", living.getZ());
        data.putFloat("yRot", living.getYRot());
        data.putFloat("xRot", living.getXRot());
        data.putString("caster", caster.toString());
        living.getPersistentData().put(TAG, data);
    }

    private static void sendHome(MinecraftServer server, LivingEntity living) {
        CompoundTag data = riverTag(living);
        if (data == null) return;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(data.getString("dim")));
        double x = data.getDouble("x");
        double y = data.getDouble("y");
        double z = data.getDouble("z");
        float yRot = data.getFloat("yRot");
        float xRot = data.getFloat("xRot");
        living.getPersistentData().remove(TAG);
        clearSpeed(living);
        ServerLevel home = server.getLevel(key);
        if (home == null) home = server.overworld();
        living.resetFallDistance();
        living.teleportTo(home, x, y, z, Set.of(), yRot, xRot);
        if (living instanceof ServerPlayer) {
            ServerPlayer now = server.getPlayerList().getPlayer(living.getUUID());
            if (now != null) clearSpeed(now);
        }
    }

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY)) return;
        if (event.getChunk() instanceof LevelChunk chunk) RiverOfFateChunkGenerator.open(chunk);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        Entity ticking = event.getEntity();
        if (ticking instanceof Display.BlockDisplay && ticking.level().dimension().equals(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY)) {
            ticking.discard();
            return;
        }
        if (!(ticking instanceof LivingEntity entity) || entity.level().isClientSide()) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!inside(entity)) {
            clearSpeed(entity);
            if (level.getGameTime() % 20 == 0) hideIfEmpty(level.getServer(), level.getGameTime());
            return;
        }
        UUID owner = ownerOf(entity);
        if (owner == null) {
            if (entity instanceof ServerPlayer player) {
                long first = untagged.getOrDefault(player.getUUID(), level.getGameTime());
                untagged.put(player.getUUID(), first);
                if (level.getGameTime() - first >= 20) {
                    untagged.remove(player.getUUID());
                    ServerLevel home = level.getServer().overworld();
                    BlockPos spawn = home.getSharedSpawnPos();
                    clearSpeed(player);
                    player.teleportTo(home, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
                }
            }
            return;
        }
        untagged.remove(entity.getUUID());
        if (!open.contains(owner)) {
            sendHome(level.getServer(), entity);
            return;
        }
        if (swift(entity)) grantSpeed(entity);
        else clearSpeed(entity);
        if (entity.tickCount % 20 != 0 || !entity.isAlive()) return;
        String pathway = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);
        if ("wheel_of_fortune".equals(pathway)) return;
        if ("darkness".equals(pathway) && sequence <= 2) return;
        int low = LuckComponent.HARD_MIN;
        int high = LuckComponent.HARD_MAX;
        if ("tyrant".equals(pathway) && sequence == 0) {
            low = -5000;
            high = 500000;
        }
        LuckHandler.riverSecond(level, entity, low, high);
    }

    private static boolean inside(LivingEntity entity) {
        return entity.level().dimension().equals(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY);
    }

    private static boolean swift(LivingEntity entity) {
        String pathway = BeyonderData.getPathway(entity);
        return "wheel_of_fortune".equals(pathway) || "tyrant".equals(pathway);
    }

    private static UUID ownerOf(LivingEntity living) {
        CompoundTag data = riverTag(living);
        if (data == null || !data.contains("caster")) return null;
        try {
            return UUID.fromString(data.getString("caster"));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static CompoundTag riverTag(LivingEntity living) {
        CompoundTag data = living.getPersistentData().getCompound(TAG);
        return data.isEmpty() ? null : data;
    }

    private static void grantSpeed(LivingEntity entity) {
        grant(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        grant(entity, Attributes.WATER_MOVEMENT_EFFICIENCY, SWIM_ID, SWIM, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void clearSpeed(LivingEntity entity) {
        clear(entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
        clear(entity, Attributes.WATER_MOVEMENT_EFFICIENCY, SWIM_ID);
    }

    private static void grant(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance speed = entity.getAttribute(attribute);
        if (speed == null) return;
        AttributeModifier existing = speed.getModifier(id);
        if (amount == 0) {
            if (existing != null) speed.removeModifier(id);
            return;
        }
        if (existing != null && existing.amount() == amount) return;
        if (existing != null) speed.removeModifier(id);
        speed.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    private static void clear(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance speed = entity.getAttribute(attribute);
        if (speed != null && speed.getModifier(id) != null) speed.removeModifier(id);
    }

    private static long swept;

    private static void hideIfEmpty(MinecraftServer server, long time) {
        if (time == swept) return;
        swept = time;
        ServerLevel river = server.getLevel(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY);
        if (river == null) return;
        for (Entity entity : river.getAllEntities()) {
            if (entity instanceof LivingEntity living && living.isAlive() && ownerOf(living) != null) return;
        }
        open.clear();
    }

    private static void discardSkyBlocks(ServerLevel level) {
        List<Entity> leftover = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Display.BlockDisplay || entity.getPersistentData().getBoolean(SKY)) leftover.add(entity);
        }
        for (Entity entity : leftover) entity.discard();
    }
}
