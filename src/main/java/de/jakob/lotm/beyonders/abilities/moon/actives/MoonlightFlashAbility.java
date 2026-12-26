package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.entity.goals.NPCAI;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class MoonlightFlashAbility extends Ability {
   private static final double RANGE = 14.0;

   public MoonlightFlashAbility(String id) {
      super(id, 3.0F);
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 35.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         if (!MoonUtil.moonlightSpellsAllowed(entity)) {
            MoonUtil.fail(entity, this, "lotm.moon.moonlight.need_night");
         } else {
            Vec3 dest = destination(server, entity);
            if (dest == null) {
               MoonUtil.fail(entity, this, "lotm.moon.flash.blocked");
            } else {
               Vec3 from = entity.position();
               MoonFx.send(server, MoonFx.Kind.FLASH, from.add(0.0, entity.getBbHeight() * 0.5, 0.0), 1.6F, 15214142, 12);
               entity.teleportTo(dest.x, dest.y, dest.z);
               entity.resetFallDistance();
               MoonFx.send(server, MoonFx.Kind.FLASH, dest.add(0.0, entity.getBbHeight() * 0.5, 0.0), 1.8F, 16735856, 14);
               MoonFx.send(server, MoonFx.Kind.RING, dest, 2.4F, 15214142, 12);
               server.playSound(null, BlockPos.containing(from), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.7F);
               server.playSound(null, BlockPos.containing(dest), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.3F);
            }
         }
      }
   }

   private static Vec3 destination(ServerLevel level, LivingEntity entity) {
      Vec3 eye = entity.getEyePosition();
      Vec3 look = entity.getLookAngle();
      BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(14.0)), Block.COLLIDER, Fluid.NONE, entity));
      double dist = hit.getType() == Type.MISS ? 14.0 : Math.max(0.0, eye.distanceTo(hit.getLocation()) - 0.8);

      for (double d = dist; d >= 2.0; d -= 0.5) {
         Vec3 feet = eye.add(look.scale(d)).subtract(0.0, entity.getEyeHeight(), 0.0);
         if (level.noCollision(entity, entity.getBoundingBox().move(feet.subtract(entity.position())))) {
            return feet;
         }
      }

      return null;
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.hasTarget(entity) && MoonUtil.moonlightSpellsAllowed(entity) && entity.getRandom().nextInt(4) == 0;
   }
}
