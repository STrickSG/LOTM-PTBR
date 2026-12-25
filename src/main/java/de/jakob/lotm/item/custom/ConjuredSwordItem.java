package de.jakob.lotm.item.custom;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Item.Properties;

public class ConjuredSwordItem extends SwordItem {
   public ConjuredSwordItem(Tier tier, Properties properties) {
      super(tier, properties);
   }

   public boolean canFitInsideContainerItems() {
      return false;
   }
}
