package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AbilityStatusPacket(String key, Component title, Component value, float progress, int marks, int litMarks, int color, int ticks)
   implements CustomPacketPayload {
   public static final Type<AbilityStatusPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "ability_status"));
   public static final StreamCodec<RegistryFriendlyByteBuf, AbilityStatusPacket> STREAM_CODEC = StreamCodec.of(
      (buf, packet) -> {
         ByteBufCodecs.STRING_UTF8.encode(buf, packet.key);
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, packet.title);
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, packet.value);
         buf.writeFloat(packet.progress);
         buf.writeVarInt(packet.marks);
         buf.writeVarInt(packet.litMarks);
         buf.writeInt(packet.color);
         buf.writeVarInt(packet.ticks);
      },
      buf -> new AbilityStatusPacket(
         (String)ByteBufCodecs.STRING_UTF8.decode(buf),
         (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
         (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
         buf.readFloat(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readInt(),
         buf.readVarInt()
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(AbilityStatusPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.handleAbilityStatus(packet);
         }
      });
   }
}
