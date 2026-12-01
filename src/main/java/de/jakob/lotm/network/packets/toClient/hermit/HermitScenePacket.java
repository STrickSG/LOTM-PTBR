package de.jakob.lotm.network.packets.toClient.hermit;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record HermitScenePacket(double x, double y, double z, List<Ghost> ghosts) implements CustomPacketPayload {

    public record Ghost(String type, double x, double y, double z, float yaw, int age, String name) {
    }

    public static final Type<HermitScenePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_scene"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HermitScenePacket> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeVarInt(p.ghosts.size());
                for (Ghost g : p.ghosts) {
                    buf.writeUtf(g.type);
                    buf.writeDouble(g.x);
                    buf.writeDouble(g.y);
                    buf.writeDouble(g.z);
                    buf.writeFloat(g.yaw);
                    buf.writeVarInt(g.age);
                    buf.writeUtf(g.name);
                }
            },
            buf -> {
                double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
                int n = buf.readVarInt();
                List<Ghost> ghosts = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    ghosts.add(new Ghost(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
                            buf.readVarInt(), buf.readUtf()));
                }
                return new HermitScenePacket(x, y, z, ghosts);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HermitScenePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) de.jakob.lotm.rendering.hermit.HermitClient.onScene(packet);
        });
    }
}
