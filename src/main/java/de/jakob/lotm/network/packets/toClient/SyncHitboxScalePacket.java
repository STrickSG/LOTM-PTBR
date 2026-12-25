package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncHitboxScalePacket(int entityId, float scale) implements CustomPacketPayload {
   public static final Type<SyncHitboxScalePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_hitbox_scale"));
   public static final StreamCodec<FriendlyByteBuf, SyncHitboxScalePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, SyncHitboxScalePacket::entityId, ByteBufCodecs.FLOAT, SyncHitboxScalePacket::scale, SyncHitboxScalePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncHitboxScalePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            DefinitionUtil.setClientHitbox(packet.entityId(), packet.scale());
            Entity entity = context.player().level().getEntity(packet.entityId());
            if (entity != null) {
               entity.refreshDimensions();
            }
         }
      });
   }
}
