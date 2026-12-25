package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.gui.custom.advancement_unlocks.AdvancementUnlocksScreen;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AdvancementUnlocksPacket(String pathway, int sequence, List<String> abilities, List<String> passives, List<String> subAbilities)
   implements CustomPacketPayload {
   public static final String SEPARATOR = "|";
   public static final Type<AdvancementUnlocksPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "advancement_unlocks"));
   public static final StreamCodec<FriendlyByteBuf, AdvancementUnlocksPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      AdvancementUnlocksPacket::pathway,
      ByteBufCodecs.VAR_INT,
      AdvancementUnlocksPacket::sequence,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      AdvancementUnlocksPacket::abilities,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      AdvancementUnlocksPacket::passives,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      AdvancementUnlocksPacket::subAbilities,
      AdvancementUnlocksPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(AdvancementUnlocksPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> AdvancementUnlocksScreen.queue(packet));
   }
}
