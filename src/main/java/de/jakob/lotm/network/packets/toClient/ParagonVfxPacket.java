package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Server -> client: start a visual effect. kind selects the effect, the other fields are parameters. */
public record ParagonVfxPacket(int kind, int mode, int entityId, int targetId, double x, double y, double z,
                         double x2, double y2, double z2, float yaw, List<Integer> ids)
        implements CustomPacketPayload {

    public static final int BLESSING_STAR = 0;
    public static final int STAR_CURSE = 1;
    public static final int SOLAR_STORM = 2;
    public static final int GOLEM = 3;
    public static final int ABSORB = 4;
    public static final int CRYSTAL_LIFE = 5;
    public static final int ABSORB_LIFE = 6;
    public static final int CORRUPT_TOME = 7;
    public static final int CONTROLLER = 8;
    public static final int HIDDEN_INFO = 9;
    public static final int NGRAV = 10;
    public static final int ENHANCE_R = 11;
    public static final int DISTORT_E = 12;
    public static final int DISTORT_LAW = 13;
    public static final int INGRAV = 14;
    public static final int FALL = 15;
    public static final int TRANSPORT = 16;
    public static final int FORTRESS = 17;
    public static final int SEAL = 18;
    public static final int LEARNING = 19;
    public static final int MAZE = 20;
    public static final int INT = 21;
    public static final int DIST_INF = 22;
    public static final int COR_KNOW = 23;

    public static final Type<ParagonVfxPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "paragon_vfx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ParagonVfxPacket> STREAM_CODEC =
            StreamCodec.of(ParagonVfxPacket::write, ParagonVfxPacket::read);

    public static ParagonVfxPacket simple(int kind) {
        return new ParagonVfxPacket(kind, 0, -1, -1, 0, 0, 0, 0, 0, 0, 0f, List.of());
    }

    public static ParagonVfxPacket entity(int kind, int entityId) {
        return new ParagonVfxPacket(kind, 0, entityId, -1, 0, 0, 0, 0, 0, 0, 0f, List.of());
    }

    public static ParagonVfxPacket target(int kind, int casterId, int targetId) {
        return new ParagonVfxPacket(kind, 0, casterId, targetId, 0, 0, 0, 0, 0, 0, 0f, List.of());
    }

    public static ParagonVfxPacket at(int kind, Vec3 pos, float yaw) {
        return new ParagonVfxPacket(kind, 0, -1, -1, pos.x, pos.y, pos.z, 0, 0, 0, yaw, List.of());
    }

    public static ParagonVfxPacket line(int kind, Vec3 a, Vec3 b) {
        return new ParagonVfxPacket(kind, 0, -1, -1, a.x, a.y, a.z, b.x, b.y, b.z, 0f, List.of());
    }

    public static ParagonVfxPacket ids(int kind, Vec3 center, List<Integer> ids) {
        return new ParagonVfxPacket(kind, 0, -1, -1, center.x, center.y, center.z, 0, 0, 0, 0f, ids);
    }

    /** A point in the world + surface normal + angle (fall, transport, cor_know on a block). */
    public static ParagonVfxPacket point(int kind, Vec3 pos, Vec3 normal, float yaw) {
        return new ParagonVfxPacket(kind, 0, -1, -1, pos.x, pos.y, pos.z, normal.x, normal.y, normal.z, yaw, List.of());
    }

    /** hidden_info: mode 1-3, caster, target (entity or -1), point/normal for a block or the funnel position. */
    public static ParagonVfxPacket hidden(int mode, int casterId, int targetId, Vec3 point, Vec3 normal) {
        return new ParagonVfxPacket(HIDDEN_INFO, mode, casterId, targetId, point.x, point.y, point.z,
                normal.x, normal.y, normal.z, 0f, List.of());
    }

    private static void write(RegistryFriendlyByteBuf buf, ParagonVfxPacket p) {
        buf.writeVarInt(p.kind);
        buf.writeVarInt(p.mode);
        buf.writeVarInt(p.entityId);
        buf.writeVarInt(p.targetId);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeDouble(p.x2);
        buf.writeDouble(p.y2);
        buf.writeDouble(p.z2);
        buf.writeFloat(p.yaw);
        buf.writeVarInt(p.ids.size());
        for (int id : p.ids) {
            buf.writeVarInt(id);
        }
    }

    private static ParagonVfxPacket read(RegistryFriendlyByteBuf buf) {
        int kind = buf.readVarInt();
        int mode = buf.readVarInt();
        int entityId = buf.readVarInt();
        int targetId = buf.readVarInt();
        double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
        double x2 = buf.readDouble(), y2 = buf.readDouble(), z2 = buf.readDouble();
        float yaw = buf.readFloat();
        int n = buf.readVarInt();
        List<Integer> ids = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            ids.add(buf.readVarInt());
        }
        return new ParagonVfxPacket(kind, mode, entityId, targetId, x, y, z, x2, y2, z2, yaw, ids);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ParagonVfxPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) ClientHandler.onParagonVfx(packet);
        });
    }
}
