package de.jakob.lotm.beyonders.corruption.effect.moon;

import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;

public class MoonMinorEffects implements CorruptionEffectProvider {
   private static final String TIMER = "moon_proliferation";
   private static final int COOLDOWN = 12000;

   @Override
   public String getPathway() {
      return "moon";
   }

   @Override
   public CorruptionTier minimumTier() {
      return CorruptionTier.MINOR;
   }

   @Override
   public void tick(ServerPlayer player, CorruptionTier tier) {
      if (player.isSpectator() || !TriggerTimers.ready(player, "moon_proliferation")) return;
      List<Animal> near = player.level().getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(8.0), a -> a.isAlive() && !a.isBaby());
      if (near.isEmpty()) return;
      if (!TriggerTimers.trigger(player, "moon_proliferation", 12000)) return;
      Animal parent = near.get(player.getRandom().nextInt(near.size()));
      proliferate(player, parent, tier);
   }

   static void proliferate(ServerPlayer player, Animal parent, CorruptionTier tier) {
      ServerLevel level = player.serverLevel();
      AgeableMob child = parent.getBreedOffspring(level, parent);
      if (child != null) {
         child.setBaby(true);
         child.moveTo(parent.getX(), parent.getY(), parent.getZ(), parent.getYRot(), 0.0F);
         if (MoonUtil.isMoon(player, 0)) {
            MoonMobs.markLineage(child, true);
         } else if (MoonMobs.isLineage(parent)) {
            MoonMobs.markLineage(child, false);
         }

         if (tier.level() >= CorruptionTier.NORMAL.level()) {
            int stackSeq = extraStack(player);
            if (stackSeq > 0) {
               BeyonderData.setCharStack(player, BeyonderData.getCharStack(player, stackSeq) - 1, stackSeq, true);
               child.getPersistentData().putBoolean("lotmcraft_beyonder_mob_rolled", true);
               BeyonderData.setBeyonder(child, BeyonderData.getPathway(player), stackSeq, true, true, true, false);
               MoonUtil.msg(player, "lotm.moon.corruption.proliferation_stack");
            }
         }

         level.addFreshEntity(child);
         level.sendParticles(MoonUtil.CRIMSON_DUST, child.getX(), child.getY(0.5), child.getZ(), 14, 0.3, 0.3, 0.3, 0.01);
         level.playSound(null, child.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1.0F, 0.6F);
         MoonUtil.msg(player, "lotm.moon.corruption.proliferation");
      }
   }

   private static int extraStack(ServerPlayer player) {
      for (int s = 9; s >= 1; s--) {
         if (BeyonderData.getCharStack(player, s) > 0) {
            return s;
         }
      }

      return 0;
   }
}
