package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.RoomDetector;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealRegistry;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealedRegion;
import de.jakob.lotm.network.packets.toClient.SyncSealPayload;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SealAbility extends ToggleAbility {

    public SealAbility(String id) { super(id);
        hasOptimalDistance = false; }

    public static final Map<UUID, SealedRegion> lastRegionSent = new ConcurrentHashMap<>();

    public static void clearServerState() {
        lastRegionSent.clear();
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 6);
    }

    @Override
    public float getSpiritualityCost() { return 40.0f; }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        SealedRegion region = SealRegistry.getByOwner(player.getUUID());
        if (region != null && player.tickCount % 10 == 0 && SealRegistry.isBreached(serverLevel, region)) {
            unseal(player, region);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.seal.your_seal_has_been_breached").withStyle(ChatFormatting.RED));
            forceOff(player, serverLevel);
        }
        SealedRegion inside = SealRegistry.getRegionContaining(serverLevel, player.position());
        SealedRegion previous = lastRegionSent.get(player.getUUID());

        if (inside != previous) {
            if (inside == null) {
                lastRegionSent.remove(player.getUUID());
                PacketDistributor.sendToPlayer(player, new SyncSealPayload(
                        false,
                        0.0, 0.0, 0.0,
                        0.0, 0.0, 0.0
                ));
            } else {
                lastRegionSent.put(player.getUUID(), inside);
                PacketDistributor.sendToPlayer(player, new SyncSealPayload(
                        true,
                        inside.interiorBounds.minX,
                        inside.interiorBounds.minY,
                        inside.interiorBounds.minZ,
                        inside.interiorBounds.maxX,
                        inside.interiorBounds.maxY,
                        inside.interiorBounds.maxZ
                ));
            }
        }
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;

        if (SealRegistry.getByOwner(player.getUUID()) != null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.seal.you_already_have_an_active").withStyle(ChatFormatting.RED));
            forceOff(player, serverLevel);
            return;
        }

        SealedRegion existing = SealRegistry.getRegionContaining(serverLevel, player.position());
        if (existing != null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.seal.you_cannot_seal_from_inside").withStyle(ChatFormatting.RED));
            forceOff(player, serverLevel);
            return;
        }

        RoomDetector.DetectedRoom room = RoomDetector.detect(serverLevel, player.blockPosition());
        if (room == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.seal.you_are_not_in_an").withStyle(ChatFormatting.RED));
            forceOff(player, serverLevel);
            return;
        }

        for (BlockPos pos : room.boundary()) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && state.hasProperty(BlockStateProperties.OPEN)
                    && state.getValue(BlockStateProperties.OPEN)) {
                serverLevel.setBlock(pos, state.setValue(BlockStateProperties.OPEN, false), 3);
            }
        }

        SealedRegion region = new SealedRegion(
                player.getUUID(), serverLevel.dimension(),
                room.boundary(), room.interior(), room.interiorBounds(),
                serverLevel, serverLevel.getGameTime()
        );
        SealRegistry.add(region);
        FxHandler.play(serverLevel, "room_sealed", player.position(), 1.0);

        AbilityUtil.sendActionBar(player, Component.translatable(
                "lotm.black_emperor.seal.seal_established").withStyle(ChatFormatting.GOLD).append(Component.translatable("lotm.black_emperor.seal.air_blocks", room.interior().size())).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        SealedRegion region = SealRegistry.getByOwner(player.getUUID());
        if (region != null) unseal(player, region);
    }

    private void unseal(ServerPlayer player, SealedRegion region) {
        SealRegistry.remove(region);
        releaseEveryoneTold(player, region);
        ServerLevel level = player.server.getLevel(region.dimension);
        if (level != null) {
            Vec3 middle = region.interiorBounds.getCenter();
            FxHandler.play(level, "room_unsealed", new Vec3(middle.x, region.interiorBounds.minY, middle.z), 1.0);
        }
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.seal.seal_released").withStyle(ChatFormatting.GREEN));
    }

    private static void releaseEveryoneTold(ServerPlayer player, SealedRegion region) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            SealedRegion remembered = lastRegionSent.remove(other.getUUID());
            boolean inside = other.level() instanceof ServerLevel otherLevel
                    && otherLevel.dimension().equals(region.dimension)
                    && region.contains(other.position());
            if (remembered == region || inside) {
                PacketDistributor.sendToPlayer(other, SyncSealPayload.cleared());
            }
        }
    }

    private void forceOff(ServerPlayer player, ServerLevel level) {
        cancel(level, player);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 20) && NPCAI.targetIsBeyonder(entity);
    }
}