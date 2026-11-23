package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record PlayerRatesPacket(UUID id, String name, int luckChance, int misfortuneChance, int luckMult, int misfortuneMult, boolean reset) implements CustomPacketPayload {
    public static final Type<PlayerRatesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "player_rates"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerRatesPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.id());
                buf.writeUtf(packet.name());
                buf.writeVarInt(packet.luckChance());
                buf.writeVarInt(packet.misfortuneChance());
                buf.writeVarInt(packet.luckMult());
                buf.writeVarInt(packet.misfortuneMult());
                buf.writeBoolean(packet.reset());
            },
            buf -> new PlayerRatesPacket(buf.readUUID(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlayerRatesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
            if (BeyonderData.getSequence(player) > 0) return;
            Ability ability = LOTMCraft.abilityHandler.getById("global_luck_ability");
            if (!(ability instanceof GlobalLuckAbility luck) || !luck.hasAbility(player, false)) return;
            if (packet.reset()) luck.resetPlayer(player, packet.id(), packet.name());
            else luck.savePlayer(player, packet.id(), packet.name(), packet.luckChance(), packet.misfortuneChance(), packet.luckMult(), packet.misfortuneMult());
        });
    }
}
