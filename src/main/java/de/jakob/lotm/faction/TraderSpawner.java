package de.jakob.lotm.faction;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.npc.TraderNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class TraderSpawner {
   public static final TagKey<Structure> TOWNS = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("lotmcraft", "trader_towns"));

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
      if (player.tickCount % 2400 != 0) return;
      ServerLevel level = player.serverLevel();
      if (level.random.nextFloat() >= 0.25F) return;
      if (!inTown(level, player.blockPosition())) return;
      if (!level.getEntitiesOfClass(TraderNPCEntity.class, new AABB(player.blockPosition()).inflate(96.0)).isEmpty()) return;
      BlockPos pos = findSpot(level, player.blockPosition(), level.random);
      if (pos == null) return;
      TraderNPCEntity trader = (TraderNPCEntity)((EntityType)ModEntities.TRADER_NPC.get()).create(level);
      if (trader == null) return;
      trader.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
      trader.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
      level.addFreshEntity(trader);
   }

   private static boolean inTown(ServerLevel level, BlockPos pos) {
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
      return StructureLookup.startAt(level, pos, structure -> registry.wrapAsHolder(structure).is(TOWNS)) != null;
   }

   private static BlockPos findSpot(ServerLevel level, BlockPos center, RandomSource random) {
      for (int attempt = 0; attempt < 12; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         int distance = 12 + random.nextInt(21);
         int x = center.getX() + (int)(Math.cos(angle) * distance);
         int z = center.getZ() + (int)(Math.sin(angle) * distance);
         if (StructureLookup.isLoaded(level, new BlockPos(x, center.getY(), z))) {
            BlockPos pos = new BlockPos(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (FactionGarrisons.standable(level, pos) && inTown(level, pos)) {
               return pos;
            }
         }
      }

      return null;
   }
}
