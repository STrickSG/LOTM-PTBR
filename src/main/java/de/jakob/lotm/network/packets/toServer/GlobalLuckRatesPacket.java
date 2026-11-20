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

public record GlobalLuckRatesPacket(int luck, int misfortune, boolean multiply, boolean reset, int baseGain, boolean baseOnly, int luckChance, int misfortuneChance) implements CustomPacketPayload {
    public static final Type<GlobalLuckRatesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "global_luck_rates"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GlobalLuckRatesPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.luck());
                buf.writeVarInt(packet.misfortune());
                buf.writeBoolean(packet.multiply());
                buf.writeBoolean(packet.reset());
                buf.writeVarInt(packet.baseGain());
                buf.writeBoolean(packet.baseOnly());
                buf.writeVarInt(packet.luckChance());
                buf.writeVarInt(packet.misfortuneChance());
            },
            buf -> new GlobalLuckRatesPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GlobalLuckRatesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
            if (BeyonderData.getSequence(player) > 0) return;
            Ability ability = LOTMCraft.abilityHandler.getById("global_luck_ability");
            if (!(ability instanceof GlobalLuckAbility luck) || !luck.hasAbility(player, false)) return;
            if (packet.baseOnly()) luck.setBaseGain(player, packet.baseGain());
            else if (packet.reset()) luck.resetRates(player);
            else luck.saveRates(player, packet.luck(), packet.misfortune(), packet.luckChance(), packet.misfortuneChance());
        });
    }
}
