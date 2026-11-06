package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetPassiveLuckPacket(int field, int value) implements CustomPacketPayload {
    public static final int DODGE = 0;
    public static final int DISASTERS = 1;
    public static final int FORTUNE = 2;
    public static final int LUCK = 3;
    public static final int ORDER = 4;

    public static final Type<SetPassiveLuckPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "set_passive_luck"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetPassiveLuckPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.field());
                buf.writeVarInt(packet.value());
            },
            buf -> new SetPassiveLuckPacket(buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetPassiveLuckPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
            if (BeyonderData.getSequence(player) > 5) return;
            LuckComponent component = player.getData(ModAttachments.LUCK_COMPONENT.get());
            switch (packet.field()) {
                case DODGE -> component.setDodgeEnabled(packet.value() != 0);
                case DISASTERS -> component.setDisastersEnabled(packet.value() != 0);
                case FORTUNE -> PassiveLuckAbility.setFortune(player, packet.value());
                case LUCK -> PassiveLuckAbility.setLuckOff(player, packet.value() != 0);
                case ORDER -> PassiveLuckAbility.setDodgeOrder(player, packet.value());
                default -> {
                }
            }
        });
    }
}
