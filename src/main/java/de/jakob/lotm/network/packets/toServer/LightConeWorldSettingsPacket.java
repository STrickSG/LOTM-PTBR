package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.LightConeWorldAbility;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LightConeWorldSettingsPacket(int face, int[] enemy, int[] ally) implements CustomPacketPayload {
    public static final Type<LightConeWorldSettingsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "light_cone_world_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LightConeWorldSettingsPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.face());
                buf.writeVarIntArray(packet.enemy());
                buf.writeVarIntArray(packet.ally());
            },
            buf -> new LightConeWorldSettingsPacket(buf.readVarInt(), buf.readVarIntArray(LightConeWorldAbility.FACES), buf.readVarIntArray(LightConeWorldAbility.FACES))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LightConeWorldSettingsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            LightConeWorldAbility.saveSettings(player, packet.face(), packet.enemy(), packet.ally());
        });
    }
}
