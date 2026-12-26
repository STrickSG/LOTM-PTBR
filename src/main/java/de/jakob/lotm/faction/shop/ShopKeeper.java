package de.jakob.lotm.faction.shop;

import de.jakob.lotm.faction.Faction;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public interface ShopKeeper {
   List<ShopListing> shopListings();

   default List<ShopListing> shopListings(ServerPlayer player) {
      return this.shopListings();
   }

   default boolean showsLockedGoods() {
      return false;
   }

   @Nullable
   Faction shopFaction();

   void onSold(String var1);
}
