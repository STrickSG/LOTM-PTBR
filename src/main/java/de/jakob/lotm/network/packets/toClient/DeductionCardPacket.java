package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DeductionCardPacket(
   Component name,
   float health,
   float maxHealth,
   int armor,
   List<ItemStack> equipment,
   List<ItemStack> hands,
   List<ItemStack> items,
   Component pathway,
   List<Component> effects,
   int color,
   List<Component> cooldowns
) implements CustomPacketPayload {
   public static final Type<DeductionCardPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "deduction_card"));
   private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> LINES = ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
   public static final StreamCodec<RegistryFriendlyByteBuf, DeductionCardPacket> STREAM_CODEC = StreamCodec.of(
      (buf, packet) -> {
         ComponentSerialization.STREAM_CODEC.encode(buf, packet.name());
         buf.writeFloat(packet.health());
         buf.writeFloat(packet.maxHealth());
         buf.writeVarInt(packet.armor());
         ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, packet.equipment());
         ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, packet.hands());
         ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, packet.items());
         ComponentSerialization.STREAM_CODEC.encode(buf, packet.pathway());
         LINES.encode(buf, packet.effects());
         buf.writeInt(packet.color());
         LINES.encode(buf, packet.cooldowns());
      },
      buf -> new DeductionCardPacket(
         (Component)ComponentSerialization.STREAM_CODEC.decode(buf),
         buf.readFloat(),
         buf.readFloat(),
         buf.readVarInt(),
         (List<ItemStack>)ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
         (List<ItemStack>)ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
         (List<ItemStack>)ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
         (Component)ComponentSerialization.STREAM_CODEC.decode(buf),
         (List<Component>)LINES.decode(buf),
         buf.readInt(),
         (List<Component>)LINES.decode(buf)
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(DeductionCardPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleDeductionCard(packet));
   }
}
