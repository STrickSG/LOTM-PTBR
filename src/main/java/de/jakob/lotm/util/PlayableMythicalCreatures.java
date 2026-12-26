package de.jakob.lotm.util;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.gui.custom.pathway_selection.PathwaySelectionMenu;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMythicalCreatureChoicePacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PlayableMythicalCreatures {
    private static final String KEY = "lotmcraft_playable_mythical_creature";
    public static final String KEPT_SEQUENCE = "lotmcraft_mythical_kept_sequence";
    private static final String SPAWN_POS = "lotmcraft_mythical_spawn";
    private static final String SPAWN_DIMENSION = "lotmcraft_mythical_spawn_dimension";
    private static final String RESET = "lotmcraft_mythical_reset";
    private static final String FREE = "lotmcraft_mythical_free";
    private static final Map<UUID, String> PENDING = new ConcurrentHashMap<>();
    private static final int SEARCH_PAUSE = 1200;
    private static final Map<UUID, Integer> NEXT_HOME_SEARCH = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> NEXT_EJECT = new ConcurrentHashMap<>();

    private PlayableMythicalCreatures() {
    }

    public static boolean isMythical(LivingEntity entity) {
        return entity instanceof Player player && !player.level().isClientSide
                && player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }

    private static void setMythical(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(KEY, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static boolean offer(ServerPlayer player, String pathway) {
        if (!BeyonderMobData.playableMythicalCreatures()) return false;
        PENDING.put(player.getUUID(), pathway);
        PacketHandler.sendToPlayer(player, new OpenMythicalCreatureChoicePacket(pathway));
        return true;
    }

    public static void onChoice(ServerPlayer player, boolean accept) {
        String pathway = PENDING.remove(player.getUUID());
        if (pathway == null || BeyonderData.isBeyonder(player)) return;
        if (accept && become(player, pathway)) return;
        if (accept) AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.mythical_creature.failed").withColor(0xFF5555));
        PathwaySelectionMenu.giveStarterItems(player, pathway);
    }

    private static boolean become(ServerPlayer player, String pathway) {
        CompoundTag fresh = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        fresh.remove(FREE);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, fresh);
        BeyonderData.setBeyonder(player, pathway, 4);
        if (!pathway.equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) != 4) return false;
        BeyonderData.setDigestionProgress(player, 0f);
        giveForeignCharacteristic(player, pathway);
        player.getData(ModAttachments.BOOK_COMPONENT).setHasReceivedNewPlayerPerks(true);
        setMythical(player);
        sendHome(player);
        anchorRespawn(player);
        enforce(player);
        return true;
    }

    private static void giveForeignCharacteristic(ServerPlayer player, String own) {
        List<String> options = BeyonderData.implementedPathways.stream()
                .filter(foreign -> !foreign.equals(own) && BeyonderData.pathwayInfos.containsKey(foreign)
                        && !PathwayConflicts.adjacent(own, foreign) && !PathwayConflicts.adjacent(foreign, own))
                .toList();
        if (options.isEmpty()) return;
        String foreign = options.get(player.getRandom().nextInt(options.size()));
        CorruptionManager.get(player).startNonAdj(foreign, 7, 4, own, List.of());
        CorruptionManager.sync(player);
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
    }

    public static boolean sanityRestricted(Player player) {
        return isMythical(player) && player instanceof ServerPlayer serverPlayer && CorruptionManager.get(serverPlayer).hasNonAdj();
    }

    public static float sanityCap(Player player) {
        return 0.5f + 0.3f * Mth.clamp(BeyonderData.getDigestionProgress(player), 0f, 1f);
    }

    private static ToggleAbility form() {
        return LOTMCraft.abilityHandler.getById("mythical_creature_form_ability") instanceof ToggleAbility toggle ? toggle : null;
    }

    public static boolean formLocked(LivingEntity entity) {
        return isMythical(entity) && BeyonderData.getSequence(entity) > 2;
    }

    private static boolean restricted(LivingEntity entity) {
        return formLocked(entity) && !free(entity);
    }

    private static boolean free(LivingEntity entity) {
        return entity instanceof Player player && player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(FREE);
    }

    public static boolean rebirth(ServerPlayer player, String pathway, int sequence) {
        ToggleAbility form = form();
        if (form != null && form.isActiveForEntity(player)) form.forceCancel(player.serverLevel(), player);
        CorruptionManager.clearAll(player);
        BeyonderData.setBeyonder(player, pathway, sequence);
        if (!pathway.equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) != sequence) return false;
        BeyonderData.setDigestionProgress(player, 0f);
        player.getData(ModAttachments.BOOK_COMPONENT).setHasReceivedNewPlayerPerks(true);
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(KEY, true);
        persisted.putBoolean(FREE, true);
        persisted.remove(SPAWN_POS);
        persisted.remove(SPAWN_DIMENSION);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        if (BeyonderData.implementedPathways.contains(pathway)) CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.NORMAL);
        CorruptionManager.sync(player);
        return true;
    }

    private static void enforce(ServerPlayer player) {
        String pathway = BeyonderData.getPathway(player);
        if (BeyonderData.implementedPathways.contains(pathway) && !CorruptionManager.get(player).getTier(pathway).isAbove(CorruptionTier.MINOR)) {
            CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.NORMAL);
        }

        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        if (sanityRestricted(player) && sanity.getSanity() > sanityCap(player)) sanity.setSanityAndSync(sanity.getSanity(), player);

        ToggleAbility form = form();
        if (form != null && formLocked(player) && player.isAlive() && !form.isActiveForEntity(player) && !otherTransformation(player)) {
            form.onAbilityUse(player.serverLevel(), player);
            ServerScheduler.scheduleDelayed(2, () -> {
                if (player.isAlive() && !player.hasDisconnected()) unstick(player);
            });
        }

        if (restricted(player)) anchorRespawn(player);
    }

    private record Home(ServerLevel level, int x, int z) {
    }

    private static boolean otherTransformation(ServerPlayer player) {
        TransformationComponent transformation = player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return transformation.isTransformed()
                && transformation.getTransformationIndex() != TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex();
    }

    private static double distance(ServerLevel level, double x, double z) {
        BlockPos spawn = level.getSharedSpawnPos();
        double dx = x - (spawn.getX() + 0.5);
        double dz = z - (spawn.getZ() + 0.5);
        return Math.max(Math.abs(dx), Math.abs(dz));
    }

    private static boolean insideZone(ServerLevel level, double x, double z) {
        return BeyonderMobData.savezoneActive(level) && distance(level, x, z) <= BeyonderMobData.savezoneRadius();
    }

    private static boolean homeValid(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds(x, z)) return false;
        return !BeyonderMobData.savezoneActive(level) || distance(level, x + 0.5, z + 0.5) >= BeyonderMobData.savezoneRadius() + 500;
    }

    private static boolean loadAround(ServerLevel level, AABB box, boolean loadedOnly) {
        for (int cx = Mth.floor(box.minX) >> 4; cx <= Mth.floor(box.maxX) >> 4; cx++) {
            for (int cz = Mth.floor(box.minZ) >> 4; cz <= Mth.floor(box.maxZ) >> 4; cz++) {
                if (loadedOnly && !level.hasChunk(cx, cz)) return false;
                level.getChunk(cx, cz);
            }
        }
        return true;
    }

    private static Vec3 stand(ServerLevel level, ServerPlayer player, int x, int z) {
        return stand(level, player, x, z, false);
    }

    private static Vec3 stand(ServerLevel level, ServerPlayer player, int x, int z, boolean loadedOnly) {
        if (!level.getWorldBorder().isWithinBounds(x, z)) return null;
        EntityDimensions dimensions = player.getDimensions(player.getPose());
        if (!loadAround(level, dimensions.makeBoundingBox(x + 0.5, 0, z + 0.5), loadedOnly)) return null;
        int top = level.getMaxBuildHeight() - 2;
        int y = Integer.MIN_VALUE;
        if (level.dimensionType().hasCeiling()) {
            for (int scan = Math.min(top, 120); scan > level.getMinBuildHeight(); scan--) {
                BlockPos pos = new BlockPos(x, scan, z);
                if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isSolid()) {
                    y = scan;
                    break;
                }
            }
        }
        else y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight()) return null;
        BlockPos ground = new BlockPos(x, y - 1, z);
        if (!level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.above()).isEmpty()) return null;
        for (int lift = 0; lift <= 24 && y + lift < top; lift++) {
            AABB box = dimensions.makeBoundingBox(x + 0.5, y + lift, z + 0.5);
            if (level.noCollision(player, box) && !level.containsAnyLiquid(box)) return new Vec3(x + 0.5, y + lift, z + 0.5);
        }
        return null;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, Vec3 target) {
        player.teleportTo(level, target.x, target.y, target.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    private static void unstick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int lift = 0; lift <= 24; lift++) {
            AABB box = player.getBoundingBox().move(0, lift, 0);
            if (!level.noCollision(player, box)) continue;
            if (lift > 0) player.teleportTo(level, player.getX(), player.getY() + lift, player.getZ(), player.getYRot(), player.getXRot());
            return;
        }
    }

    private static Vec3 edge(ServerLevel level, ServerPlayer player) {
        BlockPos spawn = level.getSharedSpawnPos();
        double radius = BeyonderMobData.savezoneRadius();
        double dx = player.getX() - (spawn.getX() + 0.5);
        double dz = player.getZ() - (spawn.getZ() + 0.5);
        boolean alongX = Math.abs(dx) >= Math.abs(dz);
        double side = Math.signum(alongX ? dx : dz);
        if (side == 0) side = player.getRandom().nextBoolean() ? 1 : -1;
        double along = alongX ? dz : dx;
        for (boolean loadedOnly : new boolean[]{true, false}) {
            for (double ring : new double[]{radius + 16, radius + 64}) {
                for (int attempt = 0; attempt < 32; attempt++) {
                    int step = (attempt + 1) / 2;
                    double offset = Mth.clamp(along + (attempt % 2 == 0 ? step : -step) * 16, -ring, ring);
                    double outward = side * ring;
                    int x = Mth.floor(spawn.getX() + 0.5 + (alongX ? outward : offset));
                    int z = Mth.floor(spawn.getZ() + 0.5 + (alongX ? offset : outward));
                    Vec3 target = stand(level, player, x, z, loadedOnly);
                    if (target != null) return target;
                }
            }
        }
        return null;
    }

    private static Home home(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.contains(SPAWN_POS)) {
            ResourceLocation dimension = ResourceLocation.tryParse(persisted.getString(SPAWN_DIMENSION));
            ServerLevel level = dimension == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
            BlockPos pos = BlockPos.of(persisted.getLong(SPAWN_POS));
            if (level != null && homeValid(level, pos.getX(), pos.getZ())) return new Home(level, pos.getX(), pos.getZ());
        }
        ServerLevel level = BeyonderMobData.savezoneActive(player.serverLevel()) ? player.serverLevel() : player.server.overworld();
        if (!BeyonderMobData.savezoneActive(level)) return null;
        BlockPos spawn = level.getSharedSpawnPos();
        double radius = BeyonderMobData.savezoneRadius();
        for (int attempt = 0; attempt < 48; attempt++) {
            double distance = radius + 500 + player.getRandom().nextInt(500);
            double outward = player.getRandom().nextBoolean() ? distance : -distance;
            double along = (player.getRandom().nextDouble() * 2 - 1) * distance;
            boolean alongX = player.getRandom().nextBoolean();
            int x = Mth.floor(spawn.getX() + 0.5 + (alongX ? outward : along));
            int z = Mth.floor(spawn.getZ() + 0.5 + (alongX ? along : outward));
            if (!homeValid(level, x, z) || stand(level, player, x, z) == null) continue;
            persisted.putLong(SPAWN_POS, new BlockPos(x, 0, z).asLong());
            persisted.putString(SPAWN_DIMENSION, level.dimension().location().toString());
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
            return new Home(level, x, z);
        }
        return null;
    }

    private static void forgetHome(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(SPAWN_POS);
        persisted.remove(SPAWN_DIMENSION);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static boolean sendHome(ServerPlayer player) {
        for (int attempt = 0; attempt < 2; attempt++) {
            Home home = home(player);
            if (home == null) return false;
            Vec3 target = stand(home.level(), player, home.x(), home.z());
            if (target != null) {
                teleport(player, home.level(), target);
                return true;
            }
            forgetHome(player);
        }
        return false;
    }

    private static void eject(ServerPlayer player) {
        int now = player.server.getTickCount();
        if (now < NEXT_EJECT.getOrDefault(player.getUUID(), 0)) return;
        ServerLevel level = player.serverLevel();
        Vec3 target = edge(level, player);
        if (target != null) teleport(player, level, target);
        else if (!sendHome(player)) {
            NEXT_EJECT.put(player.getUUID(), now + SEARCH_PAUSE);
            LOTMCraft.LOGGER.warn("Mythical creature {} could not be moved out of the safe zone at {}", player.getGameProfile().getName(), player.blockPosition());
        }
        AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.mythical_creature.savezone_blocked").withColor(0xFF5555));
    }

    private static void anchorRespawn(ServerPlayer player) {
        BlockPos current = player.getRespawnPosition();
        ServerLevel respawnLevel = player.server.getLevel(player.getRespawnDimension());
        if (current != null && respawnLevel != null) {
            boolean valid = player.isRespawnForced() ? homeValid(respawnLevel, current.getX(), current.getZ())
                    : !insideZone(respawnLevel, current.getX() + 0.5, current.getZ() + 0.5);
            if (valid) return;
        }
        int now = player.server.getTickCount();
        if (now < NEXT_HOME_SEARCH.getOrDefault(player.getUUID(), 0)) return;
        Home home = home(player);
        Vec3 target = home == null ? null : stand(home.level(), player, home.x(), home.z());
        if (target == null) {
            NEXT_HOME_SEARCH.put(player.getUUID(), now + SEARCH_PAUSE);
            return;
        }
        NEXT_HOME_SEARCH.remove(player.getUUID());
        player.setRespawnPosition(home.level().dimension(), BlockPos.containing(target), player.getYRot(), true, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isMythical(player)) return;
        if (player.tickCount % 5 == 0 && player.isAlive() && restricted(player) && insideZone(player.serverLevel(), player.getX(), player.getZ())) eject(player);
        if (player.tickCount % 20 == 0) enforce(player);
    }

    public static boolean reset(ServerPlayer player) {
        if (!BeyonderMobData.playableMythicalCreatures() || !isMythical(player)) return false;
        String pathway = BeyonderData.getPathway(player);
        int sequence = BeyonderData.getSequence(player);
        for (int current = sequence; current <= 4; current++) {
            BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, current);
            if (characteristic == null) continue;
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), new ItemStack(characteristic.asItem())));
        }
        ToggleAbility form = form();
        if (form != null && form.isActiveForEntity(player)) form.forceCancel(player.serverLevel(), player);
        BeyonderData.setBeyonder(player, "none", LOTMCraft.NON_BEYONDER_SEQ, true, true, false, true);
        CorruptionManager.clearAll(player);
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(KEY);
        persisted.remove(FREE);
        persisted.remove(SPAWN_POS);
        persisted.remove(SPAWN_DIMENSION);
        persisted.putBoolean(RESET, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        player.getPersistentData().remove(KEPT_SEQUENCE);
        player.getData(ModAttachments.BOOK_COMPONENT).setHasReceivedNewPlayerPerks(false);
        player.kill();
        return true;
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(RESET)) {
            persisted.remove(RESET);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            Vec3 target = stand(overworld, player, spawn.getX(), spawn.getZ());
            teleport(player, overworld, target != null ? target : Vec3.atBottomCenterOf(overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn)));
            ServerScheduler.scheduleDelayed(10, () -> {
                if (player.isAlive() && !BeyonderData.isBeyonder(player)) PathwaySelectionMenu.openWithAllPathways(player);
            });
            return;
        }
        if (!isMythical(player)) return;
        for (int delay : new int[]{1, 20}) {
            ServerScheduler.scheduleDelayed(delay, () -> {
                if (!player.isAlive() || player.hasDisconnected() || !restricted(player) || !insideZone(player.serverLevel(), player.getX(), player.getZ())) return;
                if (!sendHome(player)) eject(player);
            });
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
        NEXT_HOME_SEARCH.remove(event.getEntity().getUUID());
        NEXT_EJECT.remove(event.getEntity().getUUID());
    }
}
