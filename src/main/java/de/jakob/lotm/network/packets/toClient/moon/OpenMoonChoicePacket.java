package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenMoonChoicePacket(String kind, Component title, List<String> keys, List<Component> labels) implements CustomPacketPayload {
   public static final Type<OpenMoonChoicePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_moon_choice"));
   public static final StreamCodec<RegistryFriendlyByteBuf, OpenMoonChoicePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      OpenMoonChoicePacket::kind,
      ComponentSerialization.TRUSTED_STREAM_CODEC,
      OpenMoonChoicePacket::title,
      ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8),
      OpenMoonChoicePacket::keys,
      ByteBufCodecs.collection(ArrayList::new, ComponentSerialization.TRUSTED_STREAM_CODEC),
      OpenMoonChoicePacket::labels,
      OpenMoonChoicePacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenMoonChoicePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.openMoonChoice(packet));
   }
}
