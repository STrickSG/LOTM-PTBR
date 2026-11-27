package de.jakob.lotm.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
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
    private static final Map<UUID, String> PENDING = new ConcurrentHashMap<>();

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
        BeyonderData.setBeyonder(player, pathway, 4);
        if (!pathway.equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) != 4) return false;
        BeyonderData.setDigestionProgress(player, 0f);
        giveForeignCharacteristic(player, pathway);
        player.getData(ModAttachments.BOOK_COMPONENT).setHasReceivedNewPlayerPerks(true);
        setMythical(player);
        teleportToSpawn(player);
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

    private static void enforce(ServerPlayer player) {
        String pathway = BeyonderData.getPathway(player);
        if (BeyonderData.implementedPathways.contains(pathway) && !CorruptionManager.get(player).getTier(pathway).isAbove(CorruptionTier.MINOR)) {
            CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.NORMAL);
        }

        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        if (sanityRestricted(player) && sanity.getSanity() > sanityCap(player)) sanity.setSanityAndSync(sanity.getSanity(), player);

        ToggleAbility form = form();
        if (form != null && formLocked(player) && player.isAlive() && !form.isActiveForEntity(player)) {
            form.onAbilityUse(player.serverLevel(), player);
        }
    }

    private static int surfaceY(ServerLevel level, int x, int z, int fallback) {
        level.getChunk(x >> 4, z >> 4);
        if (!level.dimensionType().hasCeiling()) return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int y = Math.min(fallback, level.getMaxBuildHeight() - 2); y > level.getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isSolid()) return y;
        }
        return fallback;
    }

    private static BlockPos outside(ServerLevel level, ServerPlayer player, boolean random) {
        if (!BeyonderMobData.savezoneActive(level)) return null;
        BlockPos spawn = level.getSharedSpawnPos();
        double radius = BeyonderMobData.savezoneRadius();
        double base = random ? player.getRandom().nextDouble() * Math.PI * 2
                : Math.atan2(player.getZ() - (spawn.getZ() + 0.5), player.getX() - (spawn.getX() + 0.5));
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle;
            double distance;
            if (random) {
                angle = attempt == 0 ? base : player.getRandom().nextDouble() * Math.PI * 2;
                distance = radius + 4 + player.getRandom().nextInt(Math.max(1, 572 >> (attempt / 4)));
            } else {
                int step = (attempt + 1) / 2;
                angle = base + (attempt % 2 == 0 ? step : -step) * Math.PI / 16;
                distance = radius + 4;
            }
            int x = Mth.floor(spawn.getX() + 0.5 + Math.cos(angle) * distance);
            int z = Mth.floor(spawn.getZ() + 0.5 + Math.sin(angle) * distance);
            if (level.getWorldBorder().isWithinBounds(x, z)) return new BlockPos(x, surfaceY(level, x, z, Mth.floor(player.getY())), z);
        }
        return null;
    }

    private static boolean outsideZone(ServerLevel level, BlockPos pos) {
        if (!BeyonderMobData.savezoneActive(level)) return true;
        BlockPos spawn = level.getSharedSpawnPos();
        double dx = pos.getX() + 0.5 - (spawn.getX() + 0.5);
        double dz = pos.getZ() + 0.5 - (spawn.getZ() + 0.5);
        double radius = BeyonderMobData.savezoneRadius();
        return dx * dx + dz * dz > radius * radius && level.getWorldBorder().isWithinBounds(pos);
    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    private static void teleportToSpawn(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ServerLevel level = null;
        BlockPos pos = null;
        if (persisted.contains(SPAWN_POS)) {
            ResourceLocation dimension = ResourceLocation.tryParse(persisted.getString(SPAWN_DIMENSION));
            level = dimension == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
            pos = BlockPos.of(persisted.getLong(SPAWN_POS));
            if (level != null && !outsideZone(level, pos)) level = null;
        }
        if (level == null) {
            level = player.serverLevel();
            pos = outside(level, player, true);
            if (pos == null) return;
            persisted.putLong(SPAWN_POS, pos.asLong());
            persisted.putString(SPAWN_DIMENSION, level.dimension().location().toString());
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        }
        teleport(player, level, new BlockPos(pos.getX(), surfaceY(level, pos.getX(), pos.getZ(), pos.getY()), pos.getZ()));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isMythical(player)) return;
        if (formLocked(player) && BeyonderMobData.insideSavezone(player)) {
            BlockPos edge = outside(player.serverLevel(), player, false);
            if (edge != null) teleport(player, player.serverLevel(), edge);
            AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.mythical_creature.savezone_blocked").withColor(0xFF5555));
        }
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
            teleport(player, overworld, new BlockPos(spawn.getX(), surfaceY(overworld, spawn.getX(), spawn.getZ(), spawn.getY()), spawn.getZ()));
            ServerScheduler.scheduleDelayed(10, () -> {
                if (player.isAlive() && !BeyonderData.isBeyonder(player)) PathwaySelectionMenu.openWithAllPathways(player);
            });
            return;
        }
        if (!isMythical(player)) return;
        if (formLocked(player)) teleportToSpawn(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }
}
