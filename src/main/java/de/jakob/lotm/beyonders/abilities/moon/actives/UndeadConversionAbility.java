package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public class UndeadConversionAbility extends Ability {
   private static final int COUNT = 10;
   private static final int LIFETIME = 6000;

   public UndeadConversionAbility(String id) {
      super(id, 90.0F);
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 500.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         int seq = AbilityUtil.getSeqWithArt(entity, this);
         int undeadSeq = Math.clamp((long)(8 - (4 - seq)), 1, 8);
         MoonFx.send(server, MoonFx.Kind.SIGIL, entity.position(), 5.0F, 9046554, 60);
         server.playSound(null, entity.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.2F, 0.5F);

         for (int i = 0; i < 10; i++) {
            float a = (float) (Math.PI * 2) * i / 10.0F + server.random.nextFloat() * 0.4F;
            double r = 3.0 + server.random.nextDouble() * 2.5;
            int x = Mth.floor(entity.getX() + Mth.cos(a) * r);
            int z = Mth.floor(entity.getZ() + Mth.sin(a) * r);
            int y = server.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - entity.getY()) > 6.0) {
               y = Mth.floor(entity.getY());
            }

            BlockPos pos = new BlockPos(x, y, z);
            int roll = server.random.nextInt(10);
            EntityType<? extends Mob> type = roll < 5 ? EntityType.ZOMBIE : (roll < 8 ? EntityType.SKELETON : EntityType.WITHER_SKELETON);
            Mob mob = (Mob)type.create(server);
            if (mob != null) {
               mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, server.random.nextFloat() * 360.0F, 0.0F);
               mob.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
               mob.setPersistenceRequired();
               mob.getPersistentData().putBoolean("lotmcraft_beyonder_mob_rolled", true);
               server.addFreshEntity(mob);
               MoonMobs.makeBeyonder(mob, "moon", undeadSeq, true);
               SubordinateUtils.turnEntityIntoSubordinate(mob, entity);
               MoonFx.send(server, MoonFx.Kind.RING, mob.position(), 1.4F, 14688314, 16);
               server.sendParticles(MoonUtil.BLOOD_DUST, mob.getX(), mob.getY(0.3), mob.getZ(), 12, 0.3, 0.2, 0.3, 0.02);
               mob.getPersistentData().putLong("lotm_moon_expires", server.getGameTime() + 6000L);
            }
         }

         MoonActing.used(entity, "undead_conversion", null);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.hasTarget(entity);
   }
}
