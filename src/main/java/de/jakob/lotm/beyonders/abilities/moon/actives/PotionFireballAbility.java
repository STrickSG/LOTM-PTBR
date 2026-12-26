package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class PotionFireballAbility extends Ability {
   public PotionFireballAbility(String id) {
      super(id, 1.5F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeUsedByNPC = false;
      this.doesNotIncreaseDigestion = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>();
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         Vec3 look = entity.getLookAngle();

         for (int i = -1; i <= 1; i++) {
            Vec3 dir = look.add(new Vec3(-look.z, 0.0, look.x).scale(0.06 * i)).normalize();
            SmallFireball ball = new SmallFireball(server, entity, dir);
            ball.setPos(entity.getX() + look.x * 0.8, entity.getEyeY() - 0.15, entity.getZ() + look.z * 0.8);
            server.addFreshEntity(ball);
         }

         server.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
      }
   }
}
