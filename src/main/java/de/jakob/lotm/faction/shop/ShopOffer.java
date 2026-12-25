package de.jakob.lotm.faction.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public record ShopOffer(String key, ItemStack item, int money, int quests, int points, int stock, int sequence, Component pointsLock, int loan) {
   public static final StreamCodec<RegistryFriendlyByteBuf, ShopOffer> STREAM_CODEC = new StreamCodec<RegistryFriendlyByteBuf, ShopOffer>() {
      @NotNull
      public ShopOffer decode(@NotNull RegistryFriendlyByteBuf buf) {
         return new ShopOffer(
            buf.readUtf(),
            (ItemStack)ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
            buf.readVarInt()
         );
      }

      public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull ShopOffer offer) {
         buf.writeUtf(offer.key());
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, offer.item());
         buf.writeVarInt(offer.money());
         buf.writeVarInt(offer.quests());
         buf.writeVarInt(offer.points());
         buf.writeVarInt(offer.stock());
         buf.writeVarInt(offer.sequence());
         ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, offer.pointsLock());
         buf.writeVarInt(offer.loan());
      }
   };

   public boolean pointsLocked() {
      return !this.pointsLock.getString().isEmpty();
   }
}
