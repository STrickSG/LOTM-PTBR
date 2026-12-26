package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.rendering.PressureHud;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncPressureTowardPacket(CompoundTag data) implements CustomPacketPayload {
   public static final Type<SyncPressureTowardPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_pressure_toward"));
   public static final StreamCodec<FriendlyByteBuf, SyncPressureTowardPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.COMPOUND_TAG, SyncPressureTowardPacket::data, SyncPressureTowardPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncPressureTowardPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            PressureHud.set(packet.data());
         }
      });
   }
}
