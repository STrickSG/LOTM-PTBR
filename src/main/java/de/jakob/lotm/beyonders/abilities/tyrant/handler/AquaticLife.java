package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.attachments.AquaticLifeData;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenAquaticLifePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class AquaticLife {
   public static final String TAG = "lotm_aquatic_life";
   private static final int INTERVAL = 2400;
   private static final float CHANCE = 0.25F;
   private static final int NEARBY_CAP = 4;

   private AquaticLife() {
   }

   public static String design(ResourceLocation entity, String pathway) {
      return entity + "|" + pathway;
   }

   public static void open(ServerPlayer player) {
      PacketHandler.sendToPlayer(player, new OpenAquaticLifePacket(AquaticLifeData.get(player.serverLevel()).designs()));
   }

   public static boolean aquatic(EntityType<?> type) {
      MobCategory category = type.getCategory();
      return category == MobCategory.WATER_CREATURE
         || category == MobCategory.WATER_AMBIENT
         || category == MobCategory.UNDERGROUND_WATER_CREATURE
         || category == MobCategory.AXOLOTLS
         || type.is(EntityTypeTags.AQUATIC)
         || type == EntityType.DROWNED
         || type == EntityType.FROG;
   }

   public static boolean valid(ServerLevel level, ResourceLocation id, String pathway) {
      if (!pathway.isEmpty() && !BeyonderData.pathways.contains(pathway)) {
         return false;
      } else {
         EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
         if (type != null && aquatic(type)) {
            Entity probe = type.create(level);
            boolean mob = probe instanceof Mob;
            if (probe != null) {
               probe.discard();
            }

            return mob;
         } else {
            return false;
         }
      }
   }

   public static void edit(ServerPlayer player, ResourceLocation entity, String pathway, boolean remove) {
      if (SeaKingdom.ruler(player)) {
         AquaticLifeData data = AquaticLifeData.get(player.serverLevel());
         String design = design(entity, pathway);
         if (remove) {
            data.remove(design);
         } else if (!valid(player.serverLevel(), entity, pathway) || !data.add(design)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.water_authority.aquatic_life_failed").withColor(-14780161));
            return;
         }

         open(player);
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      ServerLevel level = event.getServer().overworld();
      if (level.getGameTime() % 2400L == 0L) {
         List<String> designs = AquaticLifeData.get(level).designs();
         if (!designs.isEmpty()) {
            for (ServerPlayer player : level.players()) {
               if (!(level.random.nextFloat() > 0.25F)
                  && level.getBiome(player.blockPosition()).is(BiomeTags.IS_OCEAN)
                  && level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(64.0), mob -> mob.getTags().contains("lotm_aquatic_life"))
                        .size()
                     < 4) {
                  spawn(level, player.blockPosition(), designs.get(level.random.nextInt(designs.size())));
               }
            }
         }
      }
   }

   public static Mob spawn(ServerLevel level, BlockPos near, String design) {
      String[] parts = design.split("\\|", -1);
      if (parts.length != 2) {
         return null;
      } else {
         EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(parts[0])).orElse(null);
         if (type != null && aquatic(type)) {
            BlockPos pos = waterSpot(level, near, level.random);
            if (pos == null) {
               return null;
            } else if (type.create(level) instanceof Mob mob) {
               mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
               mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
               mob.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, -1, 0, false, false));
               mob.addTag("lotm_aquatic_life");
               if (!level.addFreshEntity(mob)) {
                  return null;
               } else {
                  if (!parts[1].isEmpty()) {
                     BeyonderData.setBeyonder(mob, parts[1], 5 + level.random.nextInt(5), true, true, true, true);
                  }

                  return mob;
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static BlockPos waterSpot(Level level, BlockPos near, RandomSource random) {
      for (int attempt = 0; attempt < 12; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         int distance = 24 + random.nextInt(25);
         int x = near.getX() + (int)(Math.cos(angle) * distance);
         int z = near.getZ() + (int)(Math.sin(angle) * distance);
         if (level.hasChunkAt(new BlockPos(x, 0, z))) {
            int top = level.getHeight(Types.WORLD_SURFACE, x, z) - 1;
            BlockPos surface = new BlockPos(x, top, z);
            if (level.getFluidState(surface).is(FluidTags.WATER)) {
               BlockPos below = surface.below(2);
               return level.getFluidState(below).is(FluidTags.WATER) ? below : surface;
            }
         }
      }

      return null;
   }
}
