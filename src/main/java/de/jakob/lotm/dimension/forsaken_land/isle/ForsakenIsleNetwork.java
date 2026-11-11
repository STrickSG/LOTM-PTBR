package de.jakob.lotm.dimension.forsaken_land.isle;

import de.jakob.lotm.LOTMCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ForsakenIsleNetwork {

    private ForsakenIsleNetwork() {}

    public record IslePayload(boolean present, int x, int z, float gap) implements CustomPacketPayload {
        public static final Type<IslePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_isle"));
        public static final StreamCodec<ByteBuf, IslePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, IslePayload::present,
                ByteBufCodecs.VAR_INT, IslePayload::x,
                ByteBufCodecs.VAR_INT, IslePayload::z,
                ByteBufCodecs.FLOAT, IslePayload::gap,
                IslePayload::new);

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record CourtPayload(boolean present, int x, int z, int quarter) implements CustomPacketPayload {
        public static final Type<CourtPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_court"));
        public static final StreamCodec<ByteBuf, CourtPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, CourtPayload::present,
                ByteBufCodecs.VAR_INT, CourtPayload::x,
                ByteBufCodecs.VAR_INT, CourtPayload::z,
                ByteBufCodecs.VAR_INT, CourtPayload::quarter,
                CourtPayload::new);

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(CourtPayload.TYPE, CourtPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> ForsakenCourt.setClientFrame(payload.present()
                        ? new CourtFrame(payload.x(), payload.z(), payload.quarter())
                        : null)));
        event.registrar("1").playToClient(IslePayload.TYPE, IslePayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> ForsakenIsle.setClientGeometry(payload.present()
                        ? new IsleGeometry(payload.x(), payload.z(), payload.gap())
                        : null)));
    }

    public static void sync(ServerPlayer player) {
        CourtFrame far = ForsakenCourt.frame();
        if (far != null && player.level().dimension().equals(ForsakenLand.DIMENSION)) {
            PacketDistributor.sendToPlayer(player, new CourtPayload(true, far.centerX(), far.centerZ(), far.quarter()));
        } else {
            PacketDistributor.sendToPlayer(player, new CourtPayload(false, 0, 0, 0));
        }
        ForsakenIsle.State state = ForsakenIsle.state();
        if (state == null || !player.level().dimension().equals(Level.OVERWORLD)) {
            PacketDistributor.sendToPlayer(player, new IslePayload(false, 0, 0, 0f));
            return;
        }
        IsleGeometry g = state.geometry();
        PacketDistributor.sendToPlayer(player, new IslePayload(true, g.centerX(), g.centerZ(), g.gapAngle()));
    }
}
