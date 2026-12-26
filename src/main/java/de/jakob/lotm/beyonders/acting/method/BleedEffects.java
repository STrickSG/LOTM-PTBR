package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class BleedEffects {
   private BleedEffects() {
   }

   public static boolean active(LivingEntity e, String effect) {
      if (!(e instanceof ServerPlayer p && BeyonderData.isBeyonder(p))) {
         return false;
      } else if (((ActingState)p.getData(ModAttachments.ACTING_STATE)).immersion < 0.9F) {
         return false;
      } else {
         PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(BeyonderData.getPathway(p));
         return pa != null && effect.equals(pa.bleed().effect());
      }
   }

   private static void say(ServerPlayer p, String key, String text) {
      AbilityUtil.sendActionBar(p, Component.translatableWithFallback(key, text).withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC}));
   }

   private static void drain(ServerPlayer p, float amount) {
      ((SanityComponent)p.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(amount, p);
   }

   static void minute(ServerPlayer p) {
      PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(BeyonderData.getPathway(p));
      if (pa != null) {
         ServerLevel level = p.serverLevel();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         String var4 = pa.bleed().effect();
         switch (var4) {
            case "unrecognised":
               st.misc.putBoolean("bleed_unrecognised", p.getRandom().nextFloat() < 0.3F);
               break;
            case "restless":
               Vec3 spot = new Vec3(st.misc.getDouble("restX"), 0.0, st.misc.getDouble("restZ"));
               if (!st.misc.contains("restX") || spot.distanceTo(new Vec3(p.getX(), 0.0, p.getZ())) > 32.0) {
                  st.misc.putDouble("restX", p.getX());
                  st.misc.putDouble("restZ", p.getZ());
                  st.misc.putLong("restSince", level.getGameTime());
               } else if (level.getGameTime() - st.misc.getLong("restSince") > 24000L) {
                  drain(p, 0.01F);
                  say(p, "lotmcraft.msg.bleed_effects.the_walls_are_too_close_you", "The walls are too close. You need to leave.");
               }
               break;
            case "dark_drain":
               if (Places.inDarkness(p)) {
                  drain(p, 0.01F);
                  say(p, "lotmcraft.msg.bleed_effects.the_dark_offends_you", "The dark offends you.");
               }
               break;
            case "nag":
               if (unreadNearby(p)) {
                  drain(p, 0.005F);
                  say(p, "lotmcraft.msg.bleed_effects.there_is_something_unread_nearby_you", "There is something unread nearby. You should read it.");
               }
               break;
            case "hunger":
               p.causeFoodExhaustion(4.0F);
               break;
            case "quarrel":
               List<Villager> vs = level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(16.0));
               if (vs.size() >= 2 && p.getRandom().nextFloat() < 0.15F) {
                  vs.get(0).hurt(level.damageSources().mobAttack((LivingEntity)vs.get(1)), 0.5F);
                  vs.get(1).hurt(level.damageSources().mobAttack((LivingEntity)vs.get(0)), 0.5F);
               }
               break;
            case "predator":
               if (p.getRandom().nextFloat() < 0.2F) {
                  level.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(3.0)).stream().findFirst().ifPresent(a -> {
                     p.attack(a);
                     say(p, "lotmcraft.msg.bleed_effects.your_hand_moved_before_you_did", "Your hand moved before you did.");
                  });
               }
               break;
            case "pull":
               if (Places.inDangerous(p) || !Places.structureAt(level, p.blockPosition()).isEmpty()) {
                  float yaw = p.getYRot() + (p.getRandom().nextFloat() - 0.5F) * 40.0F;
                  p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, p.getXRot());
                  say(p, "lotmcraft.msg.bleed_effects.something_sealed_here_wants_to_be", "Something sealed here wants to be looked at.");
               }
               break;
            case "sun_burn":
               if (Places.inSunlight(p)) {
                  p.hurt(level.damageSources().onFire(), 1.0F);
               }
               break;
            case "hostile_subjects":
               if (p.getRandom().nextFloat() < 0.1F) {
                  level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(24.0)).stream().findFirst().ifPresent(g -> g.setTarget(p));
               }
               break;
            case "night_transform":
               if (level.isNight() && p.getRandom().nextFloat() < 0.1F) {
                  p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
                  p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
                  p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 1200, 1));
                  AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.bleed_effects.the_chains_slip_the_beast_wakes", "The chains slip. The beast wakes.").withStyle(ChatFormatting.DARK_RED));
               }
               break;
            case "rule_drain":
               boolean broken = !level.getEntitiesOfClass(
                     Mob.class, p.getBoundingBox().inflate(16.0), m -> m.getTarget() instanceof Villager || m.getTarget() instanceof ServerPlayer sp && sp != p
                  )
                  .isEmpty();
               if (broken) {
                  drain(p, 0.01F);
                  say(p, "lotmcraft.msg.bleed_effects.a_law_is_being_broken_in", "A law is being broken in front of you.");
               }
         }
      }
   }

   private static boolean unreadNearby(ServerPlayer p) {
      BlockPos c = p.blockPosition();
      ServerLevel level = p.serverLevel();

      for (BlockPos b : BlockPos.betweenClosed(c.offset(-6, -2, -6), c.offset(6, 2, 6))) {
         if (level.getBlockEntity(b) instanceof LecternBlockEntity l && l.hasBook()) {
            return true;
         }
      }

      return !level.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(6.0), f -> f.getItem().is(Items.WRITTEN_BOOK)).isEmpty()
         ? true
         : !level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6.0), i -> i.getItem().is(Items.WRITTEN_BOOK)).isEmpty();
   }

   @SubscribeEvent
   public static void onOpen(Open event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || !active(p, "pocket")) {
         return;
      }
      if (p.getRandom().nextFloat() > 0.1F) {
         return;
      }

      for (Slot slot : event.getContainer().slots) {
         if (slot.container != p.getInventory() && slot.hasItem() && slot.container instanceof Container) {
            ItemStack taken = slot.remove(1);
            if (!taken.isEmpty()) {
               p.getInventory().add(taken);
               say(p, "lotmcraft.msg.bleed_effects.your_fingers_took_something_you_didn", "Your fingers took something. You didn't decide to.");
            }

            return;
         }
      }
   }

   @SubscribeEvent
   public static void onWake(PlayerWakeUpEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && active(p, "dream_wake") && p.getRandom().nextFloat() < 0.2F) {
         p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
         p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
         say(p, "lotmcraft.msg.bleed_effects.you_wake_into_another_dream", "You wake... into another dream.");
      }
   }

   @SubscribeEvent
   public static void onSleep(CanPlayerSleepEvent event) {
      ServerPlayer var2 = event.getEntity();
      if (var2 instanceof ServerPlayer && active(var2, "no_sleep") && event.getProblem() == null && var2.getRandom().nextFloat() < 0.3F) {
         event.setProblem(BedSleepingProblem.OTHER_PROBLEM);
         say(var2, "lotmcraft.msg.bleed_effects.you_cannot_sleep", "You cannot sleep.");
      }
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (event.getEntity() instanceof ServerPlayer p && active(p, "less_food")) {
         FoodData food = p.getFoodData();
         food.setFoodLevel(Math.max(0, food.getFoodLevel() - 2));
      }
   }

   @SubscribeEvent
   public static void onIncoming(LivingIncomingDamageEvent event) {
      Entity src = event.getSource().getEntity();
      if (event.getEntity() instanceof ServerPlayer p && src instanceof LivingEntity attacker && active(p, "retaliate")) {
         p.getPersistentData().putUUID("lotm_bleed_rage", attacker.getUUID());
         p.getPersistentData().putLong("lotm_bleed_rage_t", p.level().getGameTime());
         return;
      }

      if (src instanceof ServerPlayer p
         && src == event.getSource().getDirectEntity()
         && active(p, "retaliate")
         && p.getPersistentData().hasUUID("lotm_bleed_rage")
         && p.level().getGameTime() - p.getPersistentData().getLong("lotm_bleed_rage_t") < 60L
         && !event.getEntity().getUUID().equals(p.getPersistentData().getUUID("lotm_bleed_rage"))
         && p.getRandom().nextFloat() < 0.3F
         && p.serverLevel().getEntity(p.getPersistentData().getUUID("lotm_bleed_rage")) instanceof LivingEntity le
         && le.isAlive()
         && le.distanceTo(p) < 6.0F) {
         event.setCanceled(true);
         p.getPersistentData().remove("lotm_bleed_rage");
         le.hurt(p.damageSources().playerAttack(p), event.getAmount());
         say(p, "lotmcraft.msg.bleed_effects.your_rage_chose_for_you", "Your rage chose for you.");
      }
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p && active(p, "luck_swing")) {
         float r = p.getRandom().nextFloat();
         if (r < 0.1F) {
            event.getDrops().clear();
            say(p, "lotmcraft.msg.bleed_effects.the_wheel_turned_against_you", "The wheel turned against you.");
         } else if (r < 0.2F) {
            List<ItemEntity> copies = event.getDrops().stream().map(i -> new ItemEntity(i.level(), i.getX(), i.getY(), i.getZ(), i.getItem().copy())).toList();
            event.getDrops().addAll(copies);
            say(p, "lotmcraft.msg.bleed_effects.the_wheel_turned_your_way", "The wheel turned your way.");
         }
      }
   }

   @SubscribeEvent
   public static void onKill(LivingDeathEvent event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() instanceof Animal && active(p, "passive_kill")) {
         drain(p, 0.02F);
         say(p, "lotmcraft.msg.bleed_effects.that_was_one_of_your_children", "That was one of your children.");
      }
   }

   @SubscribeEvent
   public static void onTrade(TradeWithVillagerEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && active(p, "bribe_deal") && p.getRandom().nextFloat() < 0.15F) {
         p.getInventory().add(new ItemStack(Items.EMERALD, 2));
         drain(p, 0.03F);
         say(p, "lotmcraft.msg.bleed_effects.a_little_extra_between_us_you", "A little extra, between us. You took it.");
      }
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent event) {
      if (event.getPlayer() instanceof ServerPlayer p && active(p, "parts") && !(p.getRandom().nextFloat() > 0.15F)) {
         ServerLevel level = p.serverLevel();
         ItemStack self = new ItemStack(event.getState().getBlock().asItem());
         if (!self.isEmpty()) {
            for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
               CraftingRecipe recipe = (CraftingRecipe)holder.value();
               if (recipe.getResultItem(level.registryAccess()).is(self.getItem())) {
                  event.setCanceled(true);
                  level.removeBlock(event.getPos(), false);

                  for (Ingredient ing : recipe.getIngredients()) {
                     ItemStack[] items = ing.getItems();
                     if (items.length != 0) {
                        Block.popResource(level, event.getPos(), items[0].copyWithCount(1));
                     }
                  }

                  say(p, "lotmcraft.msg.bleed_effects.you_took_it_apart_without_meaning", "You took it apart without meaning to.");
                  return;
               }
            }
         }
      }
   }

   static void dayEnd(ServerPlayer p, ActingCtx ctx) {
      if (active(p, "no_fight_drain") && ctx.nums.getOrDefault("fights", 0.0F) < 1.0F) {
         drain(p, 0.03F);
         say(p, "lotmcraft.msg.bleed_effects.a_whole_day_without_glory", "A whole day without glory.");
      }
   }
}
