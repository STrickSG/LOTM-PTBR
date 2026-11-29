package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.red_priest.PreciseWeaponizationAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record PreciseWeaponizationPacket(int x, int z) implements CustomPacketPayload {

    public static final Type<PreciseWeaponizationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "precise_weaponization"));

    public static final StreamCodec<FriendlyByteBuf, PreciseWeaponizationPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PreciseWeaponizationPacket::x,
            ByteBufCodecs.VAR_INT, PreciseWeaponizationPacket::z,
            PreciseWeaponizationPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PreciseWeaponizationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) PreciseWeaponizationAbility.launch(player, packet.x(), packet.z());
        });
    }
}
