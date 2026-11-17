package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record FlockActionPayload(int action, Optional<UUID> soul, List<String> powers) implements CustomPacketPayload {

    public static final int ACTIVATE = 0;
    public static final int BIND = 1;
    public static final int DISMISS = 2;

    public static final Type<FlockActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "flock_action"));

    public static final StreamCodec<ByteBuf, FlockActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FlockActionPayload::action,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), FlockActionPayload::soul,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(32)), FlockActionPayload::powers,
            FlockActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FlockActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            UUID soul = payload.soul().orElse(null);
            switch (payload.action()) {
                case ACTIVATE -> {
                    if (GrazingHandler.capacity(player) > 0) GrazingHandler.activate(player, soul);
                }
                case BIND -> {
                    if (soul != null) GrazingHandler.bind(player, soul, payload.powers());
                }
                case DISMISS -> {
                    if (soul != null) GrazingHandler.dismiss(player, soul);
                }
                default -> {
                }
            }
        });
    }
}
