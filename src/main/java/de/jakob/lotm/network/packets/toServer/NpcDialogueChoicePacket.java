package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record NpcDialogueChoicePacket(int npcId, String optionId) implements CustomPacketPayload {
   public static final Type<NpcDialogueChoicePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "npc_dialogue_choice"));
   public static final StreamCodec<ByteBuf, NpcDialogueChoicePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, NpcDialogueChoicePacket::npcId, ByteBufCodecs.stringUtf8(256), NpcDialogueChoicePacket::optionId, NpcDialogueChoicePacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(NpcDialogueChoicePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            NpcDialogue.choose(player, packet.npcId(), packet.optionId());
         }
      });
   }
}
