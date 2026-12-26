package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.faction.shop.ShopCurrency;
import de.jakob.lotm.faction.shop.ShopService;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record ShopBuyPacket(int npcId, String offerKey, int currency) implements CustomPacketPayload {
   public static final Type<ShopBuyPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "shop_buy"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ShopBuyPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      ShopBuyPacket::npcId,
      ByteBufCodecs.STRING_UTF8,
      ShopBuyPacket::offerKey,
      ByteBufCodecs.VAR_INT,
      ShopBuyPacket::currency,
      ShopBuyPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ShopBuyPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            ShopService.buy(player, packet.npcId(), packet.offerKey(), ShopCurrency.byId(packet.currency()));
         }
      });
   }
}
