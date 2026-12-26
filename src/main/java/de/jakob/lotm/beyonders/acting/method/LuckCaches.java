package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class LuckCaches {
   public static final String CACHE_TAG = "lotm_acting_cache";

   private LuckCaches() {
   }

   public static BlockPos create(ServerPlayer p, String kind) {
      ServerLevel level = p.serverLevel();

      for (int i = 0; i < 10; i++) {
         double a = p.getRandom().nextDouble() * Math.PI * 2.0;
         int d = 30 + p.getRandom().nextInt(30);
         int x = p.getBlockX() + (int)(Math.cos(a) * d);
         int z = p.getBlockZ() + (int)(Math.sin(a) * d);
         if (level.isLoaded(new BlockPos(x, 0, z))) {
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y - 2, z);
            if (level.getBlockState(pos).isSolid() && level.getFluidState(pos.above(2)).isEmpty()) {
               level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
               if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
                  barrel.getPersistentData().putBoolean("lotm_acting_cache", true);
                  barrel.getPersistentData().putString("kind", kind);
                  barrel.getPersistentData().putUUID("for", p.getUUID());
                  barrel.setItem(0, new ItemStack(Items.EMERALD, 2 + p.getRandom().nextInt(6)));
                  barrel.setItem(4, new ItemStack(p.getRandom().nextBoolean() ? Items.GOLDEN_APPLE : Items.DIAMOND));
                  if (p.getRandom().nextBoolean()) {
                     barrel.setItem(8, new ItemStack(Items.EXPERIENCE_BOTTLE, 3));
                  }

                  return pos;
               }
            }
         }
      }

      return null;
   }

   static void opened(ServerPlayer p, RandomizableContainerBlockEntity be, BlockPos pos) {
      String kind = be.getPersistentData().getString("kind");
      be.getPersistentData().remove("lotm_acting_cache");
      AbilityUtil.sendActionBar(
         p,
         Component.literal(kind.equals("whisper") ? "It was here, as the whisper promised." : "Your hunch was right.").withStyle(ChatFormatting.LIGHT_PURPLE)
      );
      ActingDetectors.event(p, kind.equals("whisper") ? "whisper_found" : "luck_cache", null);
   }

   public static Component direction(ServerPlayer p, BlockPos pos) {
      double dx = pos.getX() - p.getX();
      double dz = pos.getZ() - p.getZ();
      double a = Math.toDegrees(Math.atan2(-dx, dz));
      String[] dirs = new String[]{"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
      String dir = dirs[(int)Math.round((a % 360.0 + 360.0) % 360.0 / 45.0) % 8];
      return Component.translatableWithFallback("lotm.hermit.direction." + dir.replace('-', '_'), dir);
   }
}
