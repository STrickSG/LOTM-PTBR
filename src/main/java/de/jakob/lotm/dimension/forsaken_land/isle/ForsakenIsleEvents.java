package de.jakob.lotm.dimension.forsaken_land.isle;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.ChatFormatting;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import de.jakob.lotm.dimension.forsaken_land.isle.court.SasrirEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry.WALL_OUTER;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ForsakenIsleEvents {

    private ForsakenIsleEvents() {}

    private static final String CAME_THROUGH_GAP = "lotmcraft_isle_inside";
    private static final double SLACK = 2.0;

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    private static final class Track {
        IsleGeometry.Zone zone;
        Vec3 pos;
        int lastWarning = -1000;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(Level.OVERWORLD)) {
            ForsakenIsle.install(level);
        }
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(ForsakenLand.DIMENSION)) {
            ForsakenCourt.install(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ForsakenIsle.reset();
        ForsakenCourt.reset();
        de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.reset();
        TRACKS.clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ForsakenIsleNetwork.sync(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) ForsakenIsleNetwork.sync(player);
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ForsakenLand.isIn(player.level())
                && !SasrirEncounter.mayLeave(player, event.getDimension())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SasrirEncounter.onRespawn(player);
        TRACKS.remove(event.getEntity().getUUID());
        ForsakenIsle.State state = ForsakenIsle.state();
        if (state != null && event.getEntity().level().dimension().equals(Level.OVERWORLD)
                && state.geometry().zone(event.getEntity().getX(), event.getEntity().getZ()) != IsleGeometry.Zone.OUTSIDE) {
            event.getEntity().getPersistentData().putBoolean(CAME_THROUGH_GAP, true);
        }
        if (event.getEntity() instanceof ServerPlayer player) ForsakenIsleNetwork.sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().dimension().equals(ForsakenLand.DIMENSION)) {
            throughThroneDoor(player);
            return;
        }
        ForsakenIsle.State state = ForsakenIsle.state();
        if (state == null || !player.level().dimension().equals(Level.OVERWORLD) || player.isSpectator()) return;

        IsleGeometry geo = state.geometry();
        double x = player.getX(), z = player.getZ();
        if (geo.distance(x, z) > WALL_OUTER + 96) {
            Track track = TRACKS.get(player.getUUID());
            if (track != null) {
                track.zone = IsleGeometry.Zone.OUTSIDE;
                track.pos = player.position();
            }
            player.getPersistentData().remove(CAME_THROUGH_GAP);
            return;
        }

        if (!player.isCreative()) {
            Vec3 back = wallVerdict(player, geo);
            if (back != null) {
                player.teleportTo(player.serverLevel(), back.x, back.y, back.z, player.getYRot(), player.getXRot());
                player.setDeltaMovement(Vec3.ZERO);
                return;
            }
        }

        if (player.isAlive() && player.onGround() && !player.isPassenger() && state.shape().isIsleGround(x, z)) {
            crossOver(player, geo);
        }
    }

    static Vec3 wallVerdict(ServerPlayer player, IsleGeometry geo) {
        Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new Track());
        CompoundTag data = player.getPersistentData();
        double x = player.getX(), z = player.getZ();
        IsleGeometry.Zone zone = geo.zone(x, z);

        switch (zone) {
            case OUTSIDE -> data.remove(CAME_THROUGH_GAP);
            case INSIDE -> {
                if (!data.getBoolean(CAME_THROUGH_GAP)) {
                    if (track.zone != IsleGeometry.Zone.GAP) return sendBack(player, geo, track);
                    data.putBoolean(CAME_THROUGH_GAP, true);
                }
            }
            case WALL -> {
                warn(player, track);
                return geo.penetration(x, z) > SLACK ? sendBack(player, geo, track) : null;
            }
            default -> { }
        }
        track.zone = zone;
        track.pos = player.position();
        if (geo.wallDistance(x, z) < 1.5) warn(player, track);
        return null;
    }

    private static Vec3 sendBack(ServerPlayer player, IsleGeometry geo, Track track) {
        ServerLevel level = player.serverLevel();
        Vec3 to = track.pos;
        if (to == null || track.zone == null || geo.zone(to.x, to.z) == IsleGeometry.Zone.WALL) {
            double r = Math.max(geo.distance(player.getX(), player.getZ()), 1);
            double tx = geo.centerX() + (player.getX() - geo.centerX()) / r * (WALL_OUTER + 6);
            double tz = geo.centerZ() + (player.getZ() - geo.centerZ()) / r * (WALL_OUTER + 6);
            int y = Math.max(level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(tx), Mth.floor(tz)), level.getSeaLevel());
            to = new Vec3(tx, y + 0.1, tz);
            track.zone = IsleGeometry.Zone.OUTSIDE;
            player.getPersistentData().remove(CAME_THROUGH_GAP);
        }
        track.pos = to;
        warn(player, track);
        return to;
    }

    private static void warn(ServerPlayer player, Track track) {
        if (player.tickCount - track.lastWarning < 60) return;
        track.lastWarning = player.tickCount;
        player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable("lotmcraft.forsaken_land.fog_barrier")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }

    private static void crossOver(ServerPlayer player, IsleGeometry geo) {
        ServerLevel dest = player.server.getLevel(ForsakenLand.DIMENSION);
        if (dest == null) return;

        Vec3 pos = ForsakenCourt.arrival(dest);
        float yaw = player.getYRot();
        if (pos != null) {
            yaw = ForsakenCourt.frame().yaw(false);
        } else {
            pos = landing(dest, Mth.floor(player.getX() - geo.centerX()), Mth.floor(player.getZ() - geo.centerZ()));
        }
        player.getPersistentData().remove(CAME_THROUGH_GAP);
        TRACKS.remove(player.getUUID());

        player.changeDimension(new DimensionTransition(dest, pos, Vec3.ZERO, yaw, 0f, DimensionTransition.DO_NOTHING));

        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false, false));
        dest.playSound(null, BlockPos.containing(pos), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), SoundSource.AMBIENT, 1.0f, 0.6f);
        dest.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8f, 0.5f);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(30, 80, 40));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("lotmcraft.forsaken_isle.arrival_subtitle")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("dimension.lotmcraft.forsaken_land")
                .withStyle(ChatFormatting.DARK_GRAY)));
    }

    private static void throughThroneDoor(ServerPlayer player) {
        CourtFrame far = ForsakenCourt.frame();
        ForsakenIsle.State isle = ForsakenIsle.state();
        if (far == null || isle == null || player.isSpectator() || player.isPassenger() || !player.isAlive()) return;
        if (!far.inThroneDoor(player.getX(), player.getY(), player.getZ())) return;
        if (!SasrirEncounter.mayPass(player, far)) return;

        ServerLevel overworld = player.server.overworld();
        CourtFrame home = CourtFrame.of(isle.geometry());
        int x = home.worldX(8, 73), z = home.worldZ(8, 73);
        Vec3 pos = new Vec3(x + 0.5, CourtFrame.THRONE_FLOOR + 1, z + 0.5);
        player.getPersistentData().putBoolean(CAME_THROUGH_GAP, true);
        player.changeDimension(new DimensionTransition(overworld, pos, Vec3.ZERO, home.yaw(true), 0f, DimensionTransition.DO_NOTHING));

        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
        overworld.playSound(null, BlockPos.containing(pos), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), SoundSource.AMBIENT, 1.0f, 0.9f);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 60, 30));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("lotmcraft.giant_kings_court.return_subtitle")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("")));
    }

    static Vec3 landing(ServerLevel dest, int x, int z) {
        ChunkGenerator generator = dest.getChunkSource().getGenerator();
        RandomState random = dest.getChunkSource().randomState();
        int px = x, pz = z;
        search:
        for (int ring = 0; ring <= 24; ring++) {
            int steps = ring == 0 ? 1 : ring * 8;
            for (int i = 0; i < steps; i++) {
                double angle = Mth.TWO_PI * i / steps;
                int cx = x + Mth.floor(Math.cos(angle) * ring * 12);
                int cz = z + Mth.floor(Math.sin(angle) * ring * 12);
                int floor = generator.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, dest, random);
                int surface = generator.getBaseHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, dest, random);
                if (floor == surface && floor > dest.getSeaLevel()) {
                    px = cx;
                    pz = cz;
                    break search;
                }
            }
        }
        dest.getChunk(px >> 4, pz >> 4);
        int y = dest.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz);
        return new Vec3(px + 0.5, y, pz + 0.5);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.dimension().equals(ForsakenLand.DIMENSION)) SasrirEncounter.tick(level);
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        ForsakenIsle.State state = ForsakenIsle.state();
        if (state == null) return;
        IsleGeometry geo = state.geometry();
        RandomSource random = level.getRandom();

        for (ServerPlayer player : level.players()) {
            float storm = geo.storm(player.getX(), player.getZ());
            if (storm < 0.3f) continue;
            if (random.nextFloat() < 0.02f * storm) {
                strike(level, geo, player, 48 + random.nextDouble() * 112, true);
            }
            if (random.nextFloat() < 0.0012f * storm) {
                strike(level, geo, player, 4 + random.nextDouble() * 20, false);
            }
        }
    }

    private static void strike(ServerLevel level, IsleGeometry geo, ServerPlayer near, double distance, boolean visualOnly) {
        float angle = level.getRandom().nextFloat() * Mth.TWO_PI;
        int x = Mth.floor(near.getX() + Mth.cos(angle) * distance);
        int z = Mth.floor(near.getZ() + Mth.sin(angle) * distance);
        if (geo.storm(x, z) < 0.5f) return;
        if (de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame.of(geo).distance(x, z) < 24) return;
        BlockPos pos = new BlockPos(x, 0, z);
        if (!level.isLoaded(pos)) return;
        pos = pos.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(pos));
        bolt.setVisualOnly(visualOnly);
        level.addFreshEntity(bolt);
    }
}
