package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenNpcDialoguePacket(
   int npcId, Component speaker, List<Component> lines, List<String> optionIds, List<Component> optionLabels, List<Integer> optionTones
) implements CustomPacketPayload {
   public static final Type<OpenNpcDialoguePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_npc_dialogue"));
   public static final StreamCodec<RegistryFriendlyByteBuf, OpenNpcDialoguePacket> STREAM_CODEC = new StreamCodec<RegistryFriendlyByteBuf, OpenNpcDialoguePacket>() {
      @NotNull
      public OpenNpcDialoguePacket decode(@NotNull RegistryFriendlyByteBuf buf) {
         int npcId = buf.readVarInt();
         Component speaker = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
         int lineCount = buf.readVarInt();
         List<Component> lines = new ArrayList<>(lineCount);

         for (int i = 0; i < lineCount; i++) {
            lines.add((Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
         }

         int optionCount = buf.readVarInt();
         List<String> ids = new ArrayList<>(optionCount);
         List<Component> labels = new ArrayList<>(optionCount);
         List<Integer> tones = new ArrayList<>(optionCount);

         for (int i = 0; i < optionCount; i++) {
            ids.add(buf.readUtf());
            labels.add((Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
            tones.add(buf.readVarInt());
         }

         return new OpenNpcDialoguePacket(npcId, speaker, lines, ids, labels, tones);
      }

      public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull OpenNpcDialoguePacket packet) {
         buf.writeVarInt(packet.npcId());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, packet.speaker());
         buf.writeVarInt(packet.lines().size());

         for (Component line : packet.lines()) {
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, line);
         }

         buf.writeVarInt(packet.optionIds().size());

         for (int i = 0; i < packet.optionIds().size(); i++) {
            buf.writeUtf(packet.optionIds().get(i));
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, packet.optionLabels().get(i));
            buf.writeVarInt(packet.optionTones().get(i));
         }
      }
   };

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenNpcDialoguePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleNpcDialoguePacket(packet));
   }
}
