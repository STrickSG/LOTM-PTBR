package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.red_priest.PreciseWeaponizationScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenPreciseWeaponizationPacket() implements CustomPacketPayload {

    public static final Type<OpenPreciseWeaponizationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_precise_weaponization"));

    public static final StreamCodec<ByteBuf, OpenPreciseWeaponizationPacket> STREAM_CODEC = StreamCodec.unit(new OpenPreciseWeaponizationPacket());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenPreciseWeaponizationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> Minecraft.getInstance().setScreen(new PreciseWeaponizationScreen()));
    }
}
