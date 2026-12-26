package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeSpiritHandler;
import de.jakob.lotm.util.LotmText;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.DivinationAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AsyncSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.concurrent.CompletableFuture;

public record BiomeDivinationSelectedPacket(String biomeId) implements CustomPacketPayload {
    public static final Type<BiomeDivinationSelectedPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "biome_divination_selected"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BiomeDivinationSelectedPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    BiomeDivinationSelectedPacket::biomeId,
                    BiomeDivinationSelectedPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BiomeDivinationSelectedPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;

        // Only answer a screen the divination ability actually opened, and only with one of the offered biomes
        if (!PendingSelectionRequests.consume(player, DivinationAbility.BIOME_DIVINATION, packet.biomeId())) return;

        Component falseInformation = KnowledgeSpiritHandler.falseResult(player, KnowledgeSpiritHandler.KIND_BIOME, packet.biomeId(), KnowledgeSpiritHandler.readable(packet.biomeId()));
        if (falseInformation != null) {
            AbilityUtil.sendActionBar(player, falseInformation);
            return;
        }

        ServerLevel level = player.serverLevel();
        ResourceLocation biomeKey = ResourceLocation.tryParse(packet.biomeId());

        if (biomeKey == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.text.invalid_biome_id", "§cInvalid biome id"));
            return;
        }

        int maxDistance = DivinationAbility.getDivinationRange(BeyonderData.getSequence(player), level.getWorldBorder().getSize());
        BlockPos origin = player.blockPosition();

        CompletableFuture.runAsync(() -> {
            var biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME);
            var biomeHolder = biomeRegistry.getHolder(biomeKey).orElse(null);

            if (biomeHolder == null) return;

            var result = level.findClosestBiome3d(
                    holder -> holder.equals(biomeHolder),
                    origin,
                    maxDistance,
                    64,
                    64
            );

            context.enqueueWork(() -> {
                if (result == null) {
                    AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.text.no_such_biome_nearby_in_the", "§cNo such biome nearby in the sensed area"));
                    return;
                }

                BlockPos biomePos = result.getFirst();
                BlockPos playerPos = player.blockPosition();

                int dx = biomePos.getX() - playerPos.getX();
                int dz = biomePos.getZ() - playerPos.getZ();
                int distance = (int) Math.sqrt(dx * dx + dz * dz);

                net.minecraft.network.chat.MutableComponent mislead = ConcealmentAuthorityAbility.misleadPlace(player, biomePos);
                if (mislead != null) {
                    AbilityUtil.sendActionBar(player, mislead);
                    return;
                }

                String direction = getDirection(dx, dz);
                String biomeName = packet.biomeId();

                int colonIndex = biomeName.indexOf(':');
                if (colonIndex != -1) {
                    biomeName = biomeName.substring(colonIndex + 1);
                }
                biomeName = biomeName.replace('_', ' ');

                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.text.divination_sense_direction_distance", "§5You sense §d%s§5 to the §d%s§5, about §d%s blocks §5away...", biomeName, LotmText.trc(direction), String.valueOf(distance)));
            });
        }, AsyncSearch.EXECUTOR);
    }

    private static String getDirection(int dx, int dz) {
        if (dx == 0 && dz == 0) return "here";

        double angle = Math.toDegrees(Math.atan2(dz, dx));
        if (angle < 0) angle += 360;

        String[] directions = {
                "East", "South-East", "South", "South-West",
                "West", "North-West", "North", "North-East", "East"
        };

        int index = (int) Math.floor((angle + 22.5) / 45);
        return directions[index];
    }
}
