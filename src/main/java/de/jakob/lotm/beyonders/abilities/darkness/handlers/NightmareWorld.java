package de.jakob.lotm.beyonders.abilities.darkness.handlers;

import de.jakob.lotm.util.helper.AllyUtil;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.NightmareBodyEntity;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.LOTMCraft;
import java.util.List;
import java.util.ArrayList;
import de.jakob.lotm.util.helper.BorderSlots;
import net.minecraft.world.phys.AABB;
import java.util.Set;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class NightmareWorld {
    private static final String RETURN = "lotm_nightmare_world_return";
    private static final int TOP = 120;
    private static final Set<UUID> RESPAWN = ConcurrentHashMap.newKeySet();
    private static final String DRAGGED = "lotm_nightmare_world_puller";
    private static final int HOLD_RADIUS = 6;
    private static final Set<NightmareBodyEntity> BODIES = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, ChunkPos> HELD = new HashMap<>();

    private NightmareWorld() {
    }

    private record Isle(int x, int z, int radius) {
    }

    public static final class Data extends SavedData {
        private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);
        private final Map<UUID, Isle> isles = new HashMap<>();

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_nightmare_world");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            isles.forEach((owner, isle) -> {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("owner", owner);
                entry.putInt("x", isle.x());
                entry.putInt("z", isle.z());
                entry.putInt("radius", isle.radius());
                list.add(entry);
            });
            tag.put("isles", list);
            return tag;
        }

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            for (int i = 0; i < tag.getList("isles", 10).size(); i++) {
                CompoundTag entry = tag.getList("isles", 10).getCompound(i);
                data.isles.put(entry.getUUID("owner"), new Isle(entry.getInt("x"), entry.getInt("z"), entry.getInt("radius")));
            }
            return data;
        }
    }

    private static ServerLevel maze(MinecraftServer server) {
        return server.getLevel(ModDimensions.DREAM_MAZE_DIMENSION_KEY);
    }

    private static void bar(ServerPlayer player, String key) {
        AbilityUtil.sendActionBar(player, Component.translatable(key).withColor(0xFF3300b5));
    }

    public static boolean inside(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || level.dimension() != ModDimensions.DREAM_MAZE_DIMENSION_KEY) return false;
        for (Isle isle : Data.get(level.getServer()).isles.values()) {
            double dx = entity.getX() - isle.x();
            double dz = entity.getZ() - isle.z();
            if (dx * dx + dz * dz <= (isle.radius() + 8) * (isle.radius() + 8)) return true;
        }
        return false;
    }

    public static float resistance(LivingEntity entity) {
        return inside(entity) ? 0.5f : 1f;
    }

    private static void shape(ServerLevel level, Isle isle, boolean clear) {
        int r = isle.radius();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > r) continue;
                double edge = 1 - distance / r;
                int depth = 2 + (int) (edge * edge * r * 0.6);
                int bump = (int) Math.round(Math.sin(dx * 0.21) * Math.cos(dz * 0.17) * 2 * edge);
                for (int dy = -depth; dy <= bump + 3; dy++) {
                    BlockPos pos = new BlockPos(isle.x() + dx, TOP + dy, isle.z() + dz);
                    BlockState state;
                    if (clear || dy > bump) state = Blocks.AIR.defaultBlockState();
                    else if (dy == bump) state = (dx * 31 + dz * 17) % 9 == 0 ? Blocks.SCULK.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState();
                    else if (dy >= bump - 2) state = Blocks.TUFF.defaultBlockState();
                    else state = Blocks.DEEPSLATE.defaultBlockState();
                    if (!clear && dy > bump) continue;
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static int radius(ServerPlayer player) {
        return BeyonderData.getSequence(player) <= 2 ? 80 : 48;
    }

    private static Isle build(ServerLevel maze, Data data, UUID owner, int radius) {
        Isle old = data.isles.remove(owner);
        if (old != null) shape(maze, old, true);
        List<BlockPos> taken = new ArrayList<>();
        for (Isle other : data.isles.values()) taken.add(new BlockPos(other.x(), TOP, other.z()));
        // negative quadrant: Dream Maze builds its mazes on a grid from (0, 0) towards positive x/z in the same dimension
        BlockPos spot = BorderSlots.free(maze, TOP, 256, radius, taken, -100000, -100000);
        data.setDirty();
        if (spot == null) return null;
        Isle isle = new Isle(spot.getX(), spot.getZ(), radius);
        shape(maze, isle, false);
        data.isles.put(owner, isle);
        return isle;
    }

    private static Isle isle(ServerPlayer player, ServerLevel maze) {
        Data data = Data.get(player.server);
        Isle isle = data.isles.get(player.getUUID());
        if (isle == null || BorderSlots.fits(maze, isle.x(), isle.z(), isle.radius())) return isle;
        return build(maze, data, player.getUUID(), isle.radius());
    }

    public static void create(ServerPlayer player) {
        ServerLevel maze = maze(player.server);
        if (maze == null) return;
        if (build(maze, Data.get(player.server), player.getUUID(), radius(player)) == null) {
            bar(player, "ability.lotmcraft.nightmare.world_no_space");
            return;
        }
        bar(player, "ability.lotmcraft.nightmare.world_created");
    }

    private static boolean send(LivingEntity entity, Isle isle, ServerLevel maze, LivingEntity puller) {
        if (entity.level() == maze) return false;
        CompoundTag back = new CompoundTag();
        back.putString("dim", entity.level().dimension().location().toString());
        back.putDouble("x", entity.getX());
        back.putDouble("y", entity.getY());
        back.putDouble("z", entity.getZ());
        NightmareBodyEntity body = new NightmareBodyEntity(ModEntities.NIGHTMARE_BODY.get(), entity.level());
        body.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
        body.yBodyRot = entity.yBodyRot;
        body.yHeadRot = entity.yHeadRot;
        body.setOwner(entity.getUUID());
        body.setSession(puller.getUUID());
        if (puller != entity) body.getPersistentData().putUUID(DRAGGED, puller.getUUID());
        if (entity instanceof ServerPlayer) body.setSkin(entity.getUUID());
        entity.level().addFreshEntity(body);
        body.holdChunk();
        back.putUUID("body", body.getUUID());
        entity.getPersistentData().put(RETURN, back);
        land(entity, isle, maze);
        return true;
    }

    private static void land(LivingEntity entity, Isle isle, ServerLevel maze) {
        double angle = entity.getRandom().nextDouble() * Math.PI * 2;
        double distance = entity.getRandom().nextDouble() * isle.radius() * 0.4;
        int x = (int) (isle.x() + Math.cos(angle) * distance);
        int z = (int) (isle.z() + Math.sin(angle) * distance);
        maze.getChunk(x >> 4, z >> 4);
        int y = TOP + 1;
        while (y < TOP + 8 && !maze.getBlockState(new BlockPos(x, y, z)).isAir()) y++;
        entity.teleportTo(maze, x + 0.5, y, z + 0.5, Set.of(), entity.getYRot(), entity.getXRot());
        FxHandler.play(maze, "requiem_cast", entity.position(), 1.5);
    }

    private static boolean ownsHere(ServerPlayer player) {
        Isle isle = Data.get(player.server).isles.get(player.getUUID());
        if (isle == null) return false;
        double dx = player.getX() - isle.x();
        double dz = player.getZ() - isle.z();
        return dx * dx + dz * dz <= (isle.radius() + 8) * (isle.radius() + 8);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !RESPAWN.contains(event.getEntity().getUUID())) return;
        CompoundTag back = event.getOriginal().getPersistentData().getCompound(RETURN);
        if (back.contains("dim")) event.getEntity().getPersistentData().put(RETURN, back.copy());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !RESPAWN.remove(player.getUUID())) return;
        ServerLevel maze = maze(player.server);
        Isle isle = maze == null ? null : isle(player, maze);
        if (isle == null) {
            dropBody(player);
            return;
        }
        land(player, isle, maze);
    }

    private static ServerLevel home(LivingEntity entity, CompoundTag back) {
        ResourceLocation id = ResourceLocation.tryParse(back.getString("dim"));
        ServerLevel level = id == null ? null : entity.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        return level == null ? entity.getServer().overworld() : level;
    }

    public static boolean escape(LivingEntity entity) {
        if (!entity.getPersistentData().contains(RETURN) || !inside(entity)) return false;
        sendBack(entity);
        return true;
    }

    private static LivingEntity sendBack(LivingEntity entity) {
        CompoundTag back = entity.getPersistentData().getCompound(RETURN);
        if (!back.contains("dim") || entity.getServer() == null) return entity;
        ServerLevel level = home(entity, back);
        Vec3 pos = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
        if (back.hasUUID("body") && level.getEntity(back.getUUID("body")) instanceof NightmareBodyEntity body) {
            pos = body.position();
            body.discard();
        }
        entity.getPersistentData().remove(RETURN);
        UUID uuid = entity.getUUID();
        entity.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), entity.getYRot(), entity.getXRot());
        LivingEntity moved = level.getEntity(uuid) instanceof LivingEntity living ? living : entity;
        moved.resetFallDistance();
        return moved;
    }

    private static void dropBody(LivingEntity entity) {
        CompoundTag back = entity.getPersistentData().getCompound(RETURN);
        if (!back.hasUUID("body") || entity.getServer() == null) return;
        if (home(entity, back).getEntity(back.getUUID("body")) instanceof NightmareBodyEntity body) body.discard();
        entity.getPersistentData().remove(RETURN);
    }

    @SubscribeEvent
    public static void onBodyHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof NightmareBodyEntity body) || body.level().isClientSide || body.getOwnerId() == null) return;
        MinecraftServer server = body.getServer();
        UUID ownerId = body.getOwnerId();
        Entity owner = server.getPlayerList().getPlayer(ownerId);
        ServerLevel maze = maze(server);
        if (owner == null && maze != null) owner = maze.getEntity(ownerId);
        if (!(owner instanceof LivingEntity living)) return;
        CompoundTag back = living.getPersistentData().getCompound(RETURN);
        if (!back.hasUUID("body") || !back.getUUID("body").equals(body.getUUID())) return;
        event.setCanceled(true);
        DamageSource source = event.getSource();
        float amount = event.getAmount();
        LivingEntity woken = sendBack(living);
        woken.invulnerableTime = 0;
        woken.hurt(source, amount);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !levelIsMaze(event.getEntity().level())) return;
        if (event.getEntity() instanceof ServerPlayer player && ownsHere(player) && player.getPersistentData().contains(RETURN)) {
            RESPAWN.add(player.getUUID());
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.getPersistentData().contains(RETURN) && allyOfOwner(entity)) {
            event.setCanceled(true);
            entity.setHealth(1f);
            entity.clearFire();
            LivingEntity woken = sendBack(entity);
            woken.setHealth(1f);
            return;
        }
        dropBody(entity);
    }

    private static boolean allyOfOwner(LivingEntity entity) {
        MinecraftServer server = entity.getServer();
        for (Map.Entry<UUID, Isle> entry : Data.get(server).isles.entrySet()) {
            Isle isle = entry.getValue();
            double dx = entity.getX() - isle.x();
            double dz = entity.getZ() - isle.z();
            if (dx * dx + dz * dz > (isle.radius() + 8) * (isle.radius() + 8)) continue;
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            return owner != null && owner != entity && AllyUtil.areAllies(owner, entity);
        }
        return false;
    }

    public static void enter(ServerPlayer player) {
        ServerLevel maze = maze(player.server);
        if (maze == null) return;
        if (inside(player)) {
            sendBack(player);
            return;
        }
        Isle isle = isle(player, maze);
        if (isle == null) {
            bar(player, "ability.lotmcraft.nightmare.world_missing");
            return;
        }
        send(player, isle, maze, player);
        maze.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 0.6f);
    }

    public static void drag(ServerPlayer player) {
        ServerLevel maze = maze(player.server);
        if (maze == null) return;
        Isle isle = isle(player, maze);
        if (isle == null) {
            bar(player, "ability.lotmcraft.nightmare.world_missing");
            return;
        }
        int radius = 150 + 100 * Math.max(0, 3 - BeyonderData.getSequence(player));
        int pulled = 0;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(player, player.serverLevel(), player.position(), radius, false, true)) {
            if (target instanceof NightmareBodyEntity || target instanceof ControlBodyDouble || target.getPersistentData().contains(RETURN)) continue;
            if (send(target, isle, maze, player)) pulled++;
        }
        if (pulled == 0) bar(player, "ability.lotmcraft.nightmare.world_drag_refused");
        else hold(player.server);
    }

    public static void release(ServerPlayer player) {
        ServerLevel maze = maze(player.server);
        Isle isle = Data.get(player.server).isles.get(player.getUUID());
        if (maze == null || isle == null) return;
        Vec3 center = new Vec3(isle.x(), TOP, isle.z());
        for (LivingEntity entity : maze.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(isle.radius() + 8, 64, isle.radius() + 8))) {
            if (entity.getPersistentData().contains(RETURN)) sendBack(entity);
        }
        bar(player, "ability.lotmcraft.nightmare.world_released");
    }

    @SubscribeEvent
    public static void onBodyJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof NightmareBodyEntity body) BODIES.add(body);
    }

    @SubscribeEvent
    public static void onBodyLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof NightmareBodyEntity body) BODIES.remove(body);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) hold(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BODIES.clear();
        HELD.clear();
    }

    private static void hold(MinecraftServer server) {
        ServerLevel maze = maze(server);
        if (maze == null) return;
        Map<UUID, Isle> isles = Data.get(server).isles;
        Set<UUID> needed = new HashSet<>();
        for (NightmareBodyEntity body : BODIES) {
            if (!body.isRemoved() && body.getPersistentData().hasUUID(DRAGGED)) needed.add(body.getPersistentData().getUUID(DRAGGED));
        }
        Iterator<Map.Entry<UUID, ChunkPos>> held = HELD.entrySet().iterator();
        while (held.hasNext()) {
            Map.Entry<UUID, ChunkPos> entry = held.next();
            Isle isle = isles.get(entry.getKey());
            if (!needed.contains(entry.getKey()) || isle == null || !entry.getValue().equals(new ChunkPos(isle.x() >> 4, isle.z() >> 4))) {
                maze.getChunkSource().removeRegionTicket(TicketType.FORCED, entry.getValue(), HOLD_RADIUS, entry.getValue());
                held.remove();
            }
        }
        for (UUID owner : needed) {
            Isle isle = isles.get(owner);
            if (isle == null || HELD.containsKey(owner)) continue;
            ChunkPos center = new ChunkPos(isle.x() >> 4, isle.z() >> 4);
            maze.getChunkSource().addRegionTicket(TicketType.FORCED, center, HOLD_RADIUS, center);
            HELD.put(owner, center);
        }
    }

    public static boolean levelIsMaze(Level level) {
        return level.dimension() == ModDimensions.DREAM_MAZE_DIMENSION_KEY;
    }
}
