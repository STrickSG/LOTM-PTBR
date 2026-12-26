package de.jakob.lotm.faction.shop;

import de.jakob.lotm.faction.FactionRank;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public record ShopListing(
   String key, ItemStack item, String pathway, int sequence, int money, int quests, int points, @Nullable FactionRank pointsRank, int stock
) {
   public boolean pointsOnly() {
      return this.money < 0 && this.quests < 0;
   }

   public ShopListing withStock(int stock) {
      return new ShopListing(this.key, this.item, this.pathway, this.sequence, this.money, this.quests, this.points, this.pointsRank, stock);
   }

   public CompoundTag save(Provider registries) {
      CompoundTag tag = new CompoundTag();
      tag.putString("Key", this.key);
      tag.put("Item", this.item.save(registries));
      tag.putString("Pathway", this.pathway);
      tag.putInt("Sequence", this.sequence);
      tag.putInt("Money", this.money);
      tag.putInt("Quests", this.quests);
      tag.putInt("Points", this.points);
      if (this.pointsRank != null) {
         tag.putString("PointsRank", this.pointsRank.getSerializedName());
      }

      tag.putInt("Stock", this.stock);
      return tag;
   }

   @Nullable
   public static ShopListing load(CompoundTag tag, Provider registries) {
      ItemStack item = ItemStack.parse(registries, tag.getCompound("Item")).orElse(ItemStack.EMPTY);
      if (item.isEmpty()) {
         return null;
      } else {
         FactionRank rank = null;
         if (tag.contains("PointsRank")) {
            for (FactionRank r : FactionRank.values()) {
               if (r.getSerializedName().equals(tag.getString("PointsRank"))) {
                  rank = r;
               }
            }
         }

         return new ShopListing(
            tag.getString("Key"),
            item,
            tag.getString("Pathway"),
            tag.getInt("Sequence"),
            tag.getInt("Money"),
            tag.getInt("Quests"),
            tag.getInt("Points"),
            rank,
            tag.getInt("Stock")
         );
      }
   }
}
