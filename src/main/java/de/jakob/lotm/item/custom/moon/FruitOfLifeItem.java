package de.jakob.lotm.item.custom.moon;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.life.MoonLifeBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class FruitOfLifeItem extends Item {
   public FruitOfLifeItem(Properties properties) {
      super(properties);
   }

   public boolean isFoil(ItemStack stack) {
      return true;
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         if (MoonLifeBody.ateFruit(entity)) {
            MoonUtil.msg(entity, -2562817, "lotm.moon.fruit.already");
         } else {
            MoonLifeBody.eatFruit(entity);
            MoonUtil.msg(entity, -706485, "lotm.moon.fruit.eaten");
            server.sendParticles(MoonUtil.CRIMSON_DUST, entity.getX(), entity.getY(0.6), entity.getZ(), 40, 0.4, 0.6, 0.4, 0.02);
            server.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.7F);
         }
      }

      return super.finishUsingItem(stack, level, entity);
   }
}
