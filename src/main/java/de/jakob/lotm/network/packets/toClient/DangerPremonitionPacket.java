package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.DangerPremonition.DangerPremonitionAbility;
import de.jakob.lotm.beyonders.abilities.abyss.DangerPremonition.DangerPremonitionScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.UUID;

public class DangerPremonitionPacket {

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(OpenProfileScreen.TYPE, OpenProfileScreen.STREAM_CODEC, OpenProfileScreen::handle);
        registrar.playToClient(ThreatOutlines.TYPE, ThreatOutlines.STREAM_CODEC, ThreatOutlines::handle);
        registrar.playToServer(ArmEcho.TYPE, ArmEcho.STREAM_CODEC, ArmEcho::handle);
    }

    public record ProfileEntry(
            String uuid,
            String name,
            int stage,
            float stageFraction,
            boolean pending,
            float startFraction,
            String direction,
            String pathway,
            int sequence,
            String coords,
            List<String> allies,
            List<String> anchors,
            boolean echoUnlocked,
            int echoCooldownSecs,
            int updateMinutes
    ) {
        void write(FriendlyByteBuf buf) {
            buf.writeUtf(uuid);
            buf.writeUtf(name);
            buf.writeVarInt(stage);
            buf.writeFloat(stageFraction);
            buf.writeBoolean(pending);
            buf.writeFloat(startFraction);
            buf.writeUtf(direction);
            buf.writeUtf(pathway);
            buf.writeVarInt(sequence);
            buf.writeUtf(coords);
            buf.writeCollection(allies, FriendlyByteBuf::writeUtf);
            buf.writeCollection(anchors, FriendlyByteBuf::writeUtf);
            buf.writeBoolean(echoUnlocked);
            buf.writeVarInt(echoCooldownSecs);
            buf.writeVarInt(updateMinutes);
        }

        static ProfileEntry read(FriendlyByteBuf buf) {
            return new ProfileEntry(
                    buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readFloat(),
                    buf.readBoolean(), buf.readFloat(), buf.readUtf(), buf.readUtf(),
                    buf.readVarInt(), buf.readUtf(),
                    buf.readList(FriendlyByteBuf::readUtf), buf.readList(FriendlyByteBuf::readUtf),
                    buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
        }
    }

    //server -> client
    public record OpenProfileScreen(List<ProfileEntry> entries) implements CustomPacketPayload {
        public static final Type<OpenProfileScreen> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "danger_premonition_open"));
        public static final StreamCodec<FriendlyByteBuf, OpenProfileScreen> STREAM_CODEC = StreamCodec.of(
                (buf, pkt) -> buf.writeCollection(pkt.entries, (b, e) -> e.write(b)),
                buf -> new OpenProfileScreen(buf.readList(ProfileEntry::read)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(OpenProfileScreen pkt, IPayloadContext ctx) {
            ctx.enqueueWork(() -> DangerPremonitionScreen.open(pkt.entries()));
        }
    }
    public record ThreatOutlines(List<Integer> ids) implements CustomPacketPayload {
        public static final Type<ThreatOutlines> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "danger_premonition_outlines"));
        public static final StreamCodec<FriendlyByteBuf, ThreatOutlines> STREAM_CODEC = StreamCodec.of(
                (buf, pkt) -> buf.writeCollection(pkt.ids, FriendlyByteBuf::writeVarInt),
                buf -> new ThreatOutlines(buf.readList(FriendlyByteBuf::readVarInt)));
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
        public static void handle(ThreatOutlines pkt, IPayloadContext ctx) {}
    }
    //client -> server
    public record ArmEcho(String targetUuid) implements CustomPacketPayload {
        public static final Type<ArmEcho> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "danger_premonition_arm_echo"));
        public static final StreamCodec<FriendlyByteBuf, ArmEcho> STREAM_CODEC = StreamCodec.of(
                (buf, pkt) -> buf.writeUtf(pkt.targetUuid),
                buf -> new ArmEcho(buf.readUtf()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(ArmEcho pkt, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer player)) return;
                try {
                    DangerPremonitionAbility.armEchoOfCorruption(player, UUID.fromString(pkt.targetUuid));
                } catch (IllegalArgumentException ignored) {
                }
            });
        }
    }
}