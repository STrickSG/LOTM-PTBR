package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.attachments.SeaKingdomData;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AquaticLifeAffinityAbility extends PassiveAbility {
   public static final String ID = "aquatic_life_affinity_ability";
   private static final String LAST_TRIBUTE = "lotm_aquatic_tribute";
   private static final int TRIBUTE_INTERVAL = 24000;
   private static final int SCAN_INTERVAL = 100;
   private static final double CREATURE_RANGE = 50.0;
   private static final double INTRUDER_RANGE = 20.0;
   private static final int WARN_COOLDOWN = 600;
   private static final int COLOR = 3123400;
   private static final int KINGDOM_HEIGHT = 96;
   private static final Map<String, Long> WARNED = new ConcurrentHashMap<>();
   private static AquaticLifeAffinityAbility instance;

   public AquaticLifeAffinityAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 5));
   }

   public static boolean has(LivingEntity entity) {
      return instance != null && entity != null && instance.shouldApplyTo(entity);
   }

   public static boolean aquatic(Entity entity) {
      return entity instanceof WaterAnimal || entity instanceof Guardian || entity instanceof Drowned || entity.getType().is(EntityTypeTags.AQUATIC);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         tribute(serverLevel, player);
         if (player.tickCount % 100 < 5) {
            scan(serverLevel, player);
         }
      }
   }

   private static void kingdomScan(ServerLevel level, ServerPlayer player, SeaKingdomData.Kingdom kingdom) {
      AABB area = new AABB(kingdom.center).inflate(kingdom.radius, 96.0, kingdom.radius);
      List<Entity> creatures = level.getEntities(player, area, AquaticLifeAffinityAbility::aquatic);
      long now = level.getGameTime();

      for (LivingEntity intruder : level.getEntitiesOfClass(LivingEntity.class, area)) {
         if (intruder != player
            && intruder.isAlive()
            && BeyonderData.isBeyonder(intruder)
            && !AllyUtil.areAllies(player, intruder)
            && kingdom.contains(level, intruder.position())
            && !SeaKingdom.hidden(player, intruder)) {
            String key = player.getUUID() + "/" + intruder.getUUID();
            if (now - WARNED.getOrDefault(key, -1200L) >= 600L) {
               WARNED.put(key, now);
               Entity witness = null;
               double best = Double.MAX_VALUE;

               for (Entity creature : creatures) {
                  double distance = creature.distanceToSqr(intruder);
                  if (distance < best) {
                     best = distance;
                     witness = creature;
                  }
               }

               BlockPos at = intruder.blockPosition();
               if (witness == null) {
                  AbilityUtil.sendActionBar(
                     player,
                     Component.translatable("ability.lotmcraft.aquatic_life_affinity.warning", new Object[]{Math.round(player.distanceTo(intruder))})
                        .withColor(3123400)
                  );
                  player.playNotifySound(SoundEvents.CONDUIT_AMBIENT_SHORT, SoundSource.PLAYERS, 1.0F, 1.4F);
               } else {
                  level.sendParticles(ParticleTypes.GLOW, witness.getX(), witness.getY() + 0.5, witness.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
                  level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, witness.getX(), witness.getY(), witness.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                  SeaKingdom.report(
                     player,
                     0,
                     Component.translatable(
                        "ability.lotmcraft.aquatic_life_affinity.prayer",
                        new Object[]{witness.getDisplayName(), intruder.getDisplayName(), at.getX(), at.getY(), at.getZ()}
                     ),
                     at
                  );
               }
            }
         }
      }
   }

   private static void scan(ServerLevel level, ServerPlayer player) {
      SeaKingdomData.Kingdom kingdom = SeaKingdom.ownKingdom(player);
      if (kingdom != null) {
         kingdomScan(level, player, kingdom);
      } else {
         List<Entity> creatures = level.getEntities(player, player.getBoundingBox().inflate(50.0), AquaticLifeAffinityAbility::aquatic);
         if (!creatures.isEmpty()) {
            int sequence = BeyonderData.getSequence(player);
            long now = level.getGameTime();

            for (LivingEntity intruder : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(70.0))) {
               if (intruder != player
                  && intruder.isAlive()
                  && !intruder.isInvisible()
                  && BeyonderData.isBeyonder(intruder)
                  && BeyonderData.getSequence(intruder) <= sequence
                  && !AllyUtil.areAllies(player, intruder)) {
                  Entity witness = null;

                  for (Entity creature : creatures) {
                     if (creature.distanceToSqr(intruder) <= 400.0) {
                        witness = creature;
                        break;
                     }
                  }

                  if (witness != null) {
                     String key = player.getUUID() + "/" + intruder.getUUID();
                     if (now - WARNED.getOrDefault(key, -1200L) >= 600L) {
                        WARNED.put(key, now);
                        int distance = Math.round(player.distanceTo(intruder));
                        AbilityUtil.sendActionBar(
                           player, Component.translatable("ability.lotmcraft.aquatic_life_affinity.warning", new Object[]{distance}).withColor(3123400)
                        );
                        player.playNotifySound(SoundEvents.CONDUIT_AMBIENT_SHORT, SoundSource.PLAYERS, 1.0F, 1.4F);
                     }
                  }
               }
            }
         }
      }
   }

   private static void tribute(ServerLevel level, ServerPlayer player) {
      long now = level.getGameTime();
      if (!player.getPersistentData().contains("lotm_aquatic_tribute")) {
         player.getPersistentData().putLong("lotm_aquatic_tribute", now);
      }

      if (now - player.getPersistentData().getLong("lotm_aquatic_tribute") >= 24000L && TyrantWater.nearWater(level, player)) {
         player.getPersistentData().putLong("lotm_aquatic_tribute", now);
         RandomSource random = player.getRandom();
         int count = 1 + random.nextInt(3);
         Vec3 pos = player.position();

         for (int i = 0; i < count; i++) {
            ItemStack stack = roll(level, player, random);
            if (!stack.isEmpty()) {
               ItemEntity item = new ItemEntity(level, pos.x, pos.y + 0.3, pos.z, stack);
               item.setDefaultPickUpDelay();
               level.addFreshEntity(item);
            }
         }

         level.sendParticles(ParticleTypes.BUBBLE_POP, pos.x, pos.y + 0.3, pos.z, 30, 0.6, 0.3, 0.6, 0.05);
         level.playSound(null, player.blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.NEUTRAL, 1.0F, 1.0F);
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.aquatic_life_affinity.tribute").withColor(3123400));
      }
   }

   private static ItemStack roll(ServerLevel level, ServerPlayer player, RandomSource random) {
      int roll = random.nextInt(1000);
      if (roll < 5) {
         return new ItemStack(Items.HEART_OF_THE_SEA);
      } else {
         if (roll < 85) {
            ItemStack ingredient = ingredient(BeyonderData.getSequence(player), random);
            if (!ingredient.isEmpty()) {
               return ingredient;
            }
         }

         if (roll < 200) {
            return new ItemStack(Items.PRISMARINE_SHARD, 1 + random.nextInt(6));
         } else if (roll < 300) {
            return new ItemStack(Items.PRISMARINE_CRYSTALS, 1 + random.nextInt(4));
         } else if (roll < 315) {
            return new ItemStack(Items.TRIDENT);
         } else if (roll < 455) {
            ItemStack[] fish = new ItemStack[]{
               new ItemStack(Items.COD), new ItemStack(Items.SALMON), new ItemStack(Items.TROPICAL_FISH), new ItemStack(Items.PUFFERFISH)
            };
            ItemStack stack = fish[random.nextInt(fish.length)];
            stack.setCount(1 + random.nextInt(3));
            return stack;
         } else if (roll < 555) {
            return new ItemStack(Items.INK_SAC, 1 + random.nextInt(4));
         } else if (roll < 595) {
            return EnchantmentHelper.enchantItem(random, new ItemStack(Items.FISHING_ROD), 5 + random.nextInt(25), level.registryAccess(), Optional.empty());
         } else if (roll < 625) {
            return new ItemStack(Items.WET_SPONGE);
         } else if (roll < 640) {
            return new ItemStack(Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE);
         } else if (roll < 680) {
            return new ItemStack(Items.NAME_TAG);
         } else if (roll < 730) {
            return new ItemStack(Items.NAUTILUS_SHELL);
         } else if (roll < 760) {
            return EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 5 + random.nextInt(25), level.registryAccess(), Optional.empty());
         } else {
            ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
            boots.setDamageValue((int)(boots.getMaxDamage() * (0.3 + random.nextDouble() * 0.6)));
            return boots;
         }
      }
   }

   private static ItemStack ingredient(int sequence, RandomSource random) {
      if (!PotionRecipes.initialized) {
         PotionRecipes.initPotionRecipes();
      }

      List<ItemStack> options = new ArrayList<>();

      for (PotionRecipe recipe : PotionRecipes.RECIPES) {
         if (recipe.potion() != null && "tyrant".equals(recipe.potion().getPathway()) && recipe.potion().getSequence() >= sequence) {
            for (ItemStack stack : recipe.supplementaryIngredients()) {
               if (stack != null && !stack.isEmpty()) {
                  options.add(stack);
               }
            }
         }
      }

      return options.isEmpty() ? ItemStack.EMPTY : options.get(random.nextInt(options.size())).copyWithCount(1);
   }

   @SubscribeEvent
   public static void onChangeTarget(LivingChangeTargetEvent event) {
      LivingEntity target = event.getNewAboutToBeSetTarget();
      if (target != null && !target.level().isClientSide && aquatic(event.getEntity()) && has(target)) {
         event.setCanceled(true);
      }
   }
}
