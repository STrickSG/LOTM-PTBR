package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.faction.shop.ShopOffer;
import de.jakob.lotm.gui.custom.faction.ShopScreen;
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

public record OpenShopPacket(
   int npcId, Component title, Component subtitle, int accent, long money, int quests, int points, Component standing, Component notice, List<ShopOffer> offers
) implements CustomPacketPayload {
   public static final Type<OpenShopPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_shop"));
   public static final StreamCodec<RegistryFriendlyByteBuf, OpenShopPacket> STREAM_CODEC = new StreamCodec<RegistryFriendlyByteBuf, OpenShopPacket>() {
      @NotNull
      public OpenShopPacket decode(@NotNull RegistryFriendlyByteBuf buf) {
         int npcId = buf.readVarInt();
         Component title = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
         Component subtitle = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
         int accent = buf.readInt();
         long money = buf.readVarLong();
         int quests = buf.readVarInt();
         int points = buf.readVarInt();
         Component standing = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
         Component notice = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
         int count = buf.readVarInt();
         List<ShopOffer> offers = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            offers.add((ShopOffer)ShopOffer.STREAM_CODEC.decode(buf));
         }

         return new OpenShopPacket(npcId, title, subtitle, accent, money, quests, points, standing, notice, offers);
      }

      public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull OpenShopPacket p) {
         buf.writeVarInt(p.npcId());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.title());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.subtitle());
         buf.writeInt(p.accent());
         buf.writeVarLong(p.money());
         buf.writeVarInt(p.quests());
         buf.writeVarInt(p.points());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.standing());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.notice());
         buf.writeVarInt(p.offers().size());

         for (ShopOffer offer : p.offers()) {
            ShopOffer.STREAM_CODEC.encode(buf, offer);
         }
      }
   };

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenShopPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ShopScreen.receive(packet));
   }
}
