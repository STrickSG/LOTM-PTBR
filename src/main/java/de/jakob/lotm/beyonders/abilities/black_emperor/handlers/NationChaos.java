package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class NationChaos {
   private static final int BEAT = 40;
   private static final List<Holder<MobEffect>> EFFECTS = List.of(
      MobEffects.MOVEMENT_SLOWDOWN,
      MobEffects.CONFUSION,
      MobEffects.BLINDNESS,
      MobEffects.DARKNESS,
      MobEffects.WEAKNESS,
      MobEffects.WITHER,
      MobEffects.POISON,
      MobEffects.HUNGER,
      MobEffects.GLOWING,
      MobEffects.REGENERATION,
      MobEffects.DAMAGE_RESISTANCE,
      MobEffects.DIG_SLOWDOWN,
      MobEffects.NIGHT_VISION,
      MobEffects.SLOW_FALLING,
      MobEffects.UNLUCK
   );

   private NationChaos() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      for (ServerLevel level : event.getServer().getAllLevels()) {
         if (level.getGameTime() % 40L == 0L) {
            List<ServerPlayer> inside = inside(level);
            if (!inside.isEmpty()) {
               switch (level.random.nextInt(6)) {
                  case 0:
                     shuffleBags(inside);
                     break;
                  case 1:
                     swapHealth(inside);
                     break;
                  case 2:
                     swapPlaces(inside);
                     break;
                  case 3:
                     scatter(level, inside);
                     break;
                  case 4:
                     rollEffects(inside);
                     break;
                  default:
                     storm(level, inside);
               }
            }
         }
      }
   }

   private static List<ServerPlayer> inside(ServerLevel level) {
      List<ServerPlayer> players = new ArrayList<>();

      for (ServerPlayer player : level.players()) {
         if (FalseLawHeaven.covers(player)) {
            players.add(player);
         }
      }

      return players;
   }

   private static void shuffleBags(List<ServerPlayer> inside) {
      for (ServerPlayer player : inside) {
         if (!(player.getRandom().nextFloat() >= 0.5F * FalseLawHeaven.grip(player))) {
            Inventory inventory = player.getInventory();

            for (int round = 0; round < 3; round++) {
               int first = player.getRandom().nextInt(36);
               int second = player.getRandom().nextInt(36);
               if (first != second) {
                  Collections.swap(inventory.items, first, second);
               }
            }

            player.containerMenu.broadcastChanges();
            AuthoritySupport.bar(player, "lotm.black_emperor.nation_chaos.the_nation_moves_your_things");
         }
      }
   }

   private static void swapHealth(List<ServerPlayer> inside) {
      if (inside.size() >= 2) {
         ServerPlayer first = inside.get(0);
         ServerPlayer second = inside.get(1 + first.getRandom().nextInt(inside.size() - 1));
         float grip = Math.min(FalseLawHeaven.grip(first), FalseLawHeaven.grip(second));
         if (!(first.getRandom().nextFloat() >= 0.6F * grip)) {
            float firstHealth = first.getHealth();
            float secondHealth = second.getHealth();
            first.setHealth(Mth.clamp(secondHealth, 1.0F, first.getMaxHealth()));
            second.setHealth(Mth.clamp(firstHealth, 1.0F, second.getMaxHealth()));
            AuthoritySupport.bar(first, "lotm.black_emperor.nation_chaos.the_nation_writes_your_wound");
            AuthoritySupport.bar(second, "lotm.black_emperor.nation_chaos.the_nation_gives_you_the");
            FxHandler.playAtFeet(first.serverLevel(), "nation_bond", first);
            FxHandler.playAtFeet(second.serverLevel(), "nation_feud", second);
         }
      }
   }

   private static void swapPlaces(List<ServerPlayer> inside) {
      if (inside.size() >= 2) {
         ServerPlayer first = inside.get(0);
         ServerPlayer second = inside.get(1 + first.getRandom().nextInt(inside.size() - 1));
         float grip = Math.min(FalseLawHeaven.grip(first), FalseLawHeaven.grip(second));
         if (!(first.getRandom().nextFloat() >= 0.6F * grip)) {
            Vec3 firstPlace = first.position();
            Vec3 secondPlace = second.position();
            float firstYaw = first.getYRot();
            float secondYaw = second.getYRot();
            first.connection.teleport(secondPlace.x, secondPlace.y, secondPlace.z, secondYaw, first.getXRot());
            second.connection.teleport(firstPlace.x, firstPlace.y, firstPlace.z, firstYaw, second.getXRot());
            AuthoritySupport.bar(first, "lotm.black_emperor.nation_chaos.the_nation_gives_you_the_2");
            AuthoritySupport.bar(second, "lotm.black_emperor.nation_chaos.the_nation_gives_you_the_2");
            FxHandler.play(first.serverLevel(), "places_exchanged", firstPlace, 1.0);
            FxHandler.play(first.serverLevel(), "places_exchanged", secondPlace, 1.0);
         }
      }
   }

   private static void scatter(ServerLevel level, List<ServerPlayer> inside) {
      for (ServerPlayer player : inside) {
         for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10.0))) {
            if (!(body instanceof ServerPlayer) && FalseLawHeaven.covers(body) && !(body.getRandom().nextFloat() >= 0.5F * FalseLawHeaven.grip(body))) {
               body.setDeltaMovement(
                  (body.getRandom().nextDouble() - 0.5) * 1.2, 0.2 + body.getRandom().nextDouble() * 0.5, (body.getRandom().nextDouble() - 0.5) * 1.2
               );
               body.hurtMarked = true;
            }
         }
      }
   }

   private static void rollEffects(List<ServerPlayer> inside) {
      for (ServerPlayer player : inside) {
         if (!(player.getRandom().nextFloat() >= 0.5F * FalseLawHeaven.grip(player))) {
            if (player.getRandom().nextInt(4) == 0 && !player.getActiveEffects().isEmpty()) {
               List<MobEffectInstance> active = new ArrayList<>(player.getActiveEffects());
               player.removeEffect(active.get(player.getRandom().nextInt(active.size())).getEffect());
               AuthoritySupport.bar(player, "lotm.black_emperor.nation_chaos.the_nation_takes_an_effect");
            } else {
               Holder<MobEffect> effect = EFFECTS.get(player.getRandom().nextInt(EFFECTS.size()));
               player.addEffect(new MobEffectInstance(effect, 120, player.getRandom().nextInt(2), false, false, true));
               AuthoritySupport.bar(player, "lotm.black_emperor.nation_chaos.the_nation_writes_an_effect");
            }
         }
      }
   }

   private static void storm(ServerLevel level, List<ServerPlayer> inside) {
      for (ServerPlayer player : inside) {
         double x = player.getX() + (player.getRandom().nextDouble() - 0.5) * 24.0;
         double y = player.getY() + player.getRandom().nextDouble() * 8.0;
         double z = player.getZ() + (player.getRandom().nextDouble() - 0.5) * 24.0;
         level.playSound(
            null, player.blockPosition(), (SoundEvent)SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1.4F, 0.2F + player.getRandom().nextFloat()
         );
         FxHandler.play(level, "nation_unrest", new Vec3(x, y, z), 1.0);
      }
   }

   @SubscribeEvent
   public static void onFall(LivingFallEvent event) {
      LivingEntity body = event.getEntity();
      if (body.level().isClientSide()) return;
      if (!FalseLawHeaven.covers(body)) return;
      if (body.getRandom().nextFloat() >= 0.5F * FalseLawHeaven.grip(body)) return;
      event.setCanceled(true);
      Vec3 motion = body.getDeltaMovement();
      body.setDeltaMovement(motion.x, 0.45 + 0.25 * body.getRandom().nextDouble(), motion.z);
      body.hurtMarked = true;
      AuthoritySupport.bar(body, "lotm.black_emperor.nation_chaos.the_nation_turns_your_fall");
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (!(event.getPlayer() instanceof ServerPlayer player)) return;
      if (!FalseLawHeaven.covers(player)) return;
      if (player.getRandom().nextFloat() >= 0.35F * FalseLawHeaven.grip(player)) return;
      ItemEntity item = event.getEntity();
      item.setPos(
         item.getX() + (player.getRandom().nextDouble() - 0.5) * 6.0,
         item.getY() + 1.0 + player.getRandom().nextDouble() * 3.0,
         item.getZ() + (player.getRandom().nextDouble() - 0.5) * 6.0
      );
      item.setDeltaMovement((player.getRandom().nextDouble() - 0.5) * 0.5, 0.3, (player.getRandom().nextDouble() - 0.5) * 0.5);
      AuthoritySupport.bar(player, "lotm.black_emperor.nation_chaos.the_nation_throws_your_throw");
   }

   @SubscribeEvent
   public static void onFood(Finish event) {
      if (!(event.getEntity() instanceof ServerPlayer player)) return;
      if (!FalseLawHeaven.covers(player)) return;
      if (event.getItem().getFoodProperties(player) == null) return;
      if (player.getRandom().nextFloat() >= 0.4F * FalseLawHeaven.grip(player)) return;
      FoodData food = player.getFoodData();
      food.setFoodLevel(Math.max(0, food.getFoodLevel() - 3));
      food.setSaturation(Math.max(0.0F, food.getSaturationLevel() - 2.0F));
      AuthoritySupport.bar(player, "lotm.black_emperor.nation_chaos.the_nation_makes_your_food");
   }
}
