package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Bribes {
   public static final String BRIBED = "lotm_bribed_until";

   private Bribes() {
   }

   private static boolean bribeItem(ItemStack s) {
      return s.is(Items.EMERALD) || s.is(Items.GOLD_INGOT) || s.is(Items.GOLD_NUGGET) || s.is(Items.DIAMOND) || s.has(DataComponents.FOOD);
   }

   static void onInteract(ServerPlayer p, LivingEntity target, EntityInteract event) {
      if (p.isShiftKeyDown() && !event.isCanceled() && bribeItem(p.getMainHandItem())) {
         boolean hostile = target instanceof Enemy || target instanceof BeyonderNPCEntity npc && npc.isHostile();
         if (hostile && target instanceof Mob m) {
            long now = p.level().getGameTime();
            FightTracker.Fight fight = FightTracker.current(p);
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "bribe";
            ctx.target = target;
            ctx.fight = fight;
            if (fight != null && fight.opponents.size() >= 2) {
               ctx.tag("enemy_ally");
            }

            if (m.getTarget() == p) {
               ctx.tag("targeting_me");
            }

            if (p.getHealth() < p.getMaxHealth() * 0.5F) {
               ctx.tag("low_health");
            }

            m.getPersistentData().putLong("lotm_bribed_until", now + 1200L);
            m.setTarget(null);
            if (!p.getAbilities().instabuild) {
               p.getMainHandItem().shrink(1);
            }

            AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.bribes.it_takes_the_bribe_and_looks", "It takes the bribe and looks away.").withStyle(ChatFormatting.GOLD));
            ActingEngine.fire(ctx);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
         }
      }
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer
         && event.getEntity().getPersistentData().getLong("lotm_bribed_until") > event.getEntity().level().getGameTime()) {
         event.setCanceled(true);
      }
   }
}
