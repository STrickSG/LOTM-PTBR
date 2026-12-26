package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;

public final class SpecialTaming {
   private SpecialTaming() {
   }

   static void onInteract(ServerPlayer p, LivingEntity target, EntityInteract event) {
      if (event.isCanceled() || !p.isShiftKeyDown() || !BeyonderData.getPathway(p).equals("moon") || BeyonderData.getSequence(p) > 8) {
         return;
      }
      if (!p.getMainHandItem().has(DataComponents.FOOD)) {
         return;
      }

      boolean wild = target instanceof Animal && !(target instanceof TamableAnimal) && !(target instanceof AbstractHorse)
         || target instanceof Monster && !target.getType().is(EntityTypeTags.UNDEAD);
      if (wild && Relations.ownerOf(target) == null) {
         if (p.getRandom().nextFloat() < 0.33F) {
            target.getPersistentData().putUUID("lotm_acting_owner", p.getUUID());
            if (target instanceof Mob m) {
               m.setTarget(null);
            }

            p.serverLevel().sendParticles(ParticleTypes.HEART, target.getX(), target.getEyeY(), target.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
            AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.special_taming.the_beast_accepts_you", "The beast accepts you.").withStyle(ChatFormatting.LIGHT_PURPLE));
            ActingDetectors.event(p, "tame_special", target);
         } else {
            p.serverLevel().sendParticles(ParticleTypes.SMOKE, target.getX(), target.getEyeY(), target.getZ(), 4, 0.2, 0.2, 0.2, 0.0);
         }

         if (!p.getAbilities().instabuild) {
            p.getMainHandItem().shrink(1);
         }

         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.SUCCESS);
      }
   }
}
