package de.jakob.lotm.combat;

import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class ReflectableShot {
   private final Reflection.Swap swap;
   private Vec3 direction;

   public ReflectableShot(LivingEntity caster, Vec3 direction) {
      this.swap = new Reflection.Swap(caster);
      this.direction = direction;
   }

   public Vec3 direction() {
      return this.direction;
   }

   public LivingEntity holder() {
      return this.swap.holder();
   }

   public Runnable during(Runnable body) {
      return () -> Reflection.run(this.swap, body);
   }

   public boolean tryReflect(ServerLevel level, Vec3 pos, double radius) {
      for (ServerPlayer player : level.players()) {
         if (player != this.holder()
            && ParryHandler.isParrying(player)
            && !(player.getBoundingBox().getCenter().distanceTo(pos) > radius + 1.0)
            && AbilityUtil.mayTarget(this.holder(), player)
            && SequenceGap.canCounter(player, this.holder())) {
            this.direction = ParryHandler.returnPath(player, this.holder(), pos, this.direction);
            this.swap.pass(player);
            ParryHandler.playReflect(player, pos);
            return true;
         }
      }

      return false;
   }
}
