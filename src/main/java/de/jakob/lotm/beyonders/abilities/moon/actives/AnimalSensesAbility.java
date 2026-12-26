package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateIndex;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

public class AnimalSensesAbility extends Ability {
   private static final String UNTIL = "lotm_moon_senses_until";
   private static final String OWNER = "lotm_moon_senses_owner";
   private static final Map<UUID, UUID> LINKED = new HashMap<>();

   public AnimalSensesAbility(String id) {
      super(id, 2.0F);
      this.canBeUsedByNPC = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 8));
   }

   @Override
   protected float getSpiritualityCost() {
      return 25.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         Mob linked = linked(player);
         if (linked != null) {
            this.command(serverLevel, player, linked);
         } else if (AbilityUtil.getTargetEntity(entity, 24, 1.5F, false, true) instanceof Mob mob
            && BeastTamingAbility.isBeast(mob)
            && AdvanceAnimalAbility.ownedBy(mob, player)) {
            boolean wasSubordinate = SubordinateUtils.isSubordinateOf(mob, player.getUUID());
            if (!wasSubordinate && !SubordinateUtils.turnEntityIntoSubordinate(mob, player)) {
               MoonUtil.fail(entity, this, "lotm.moon.senses.no_pet");
            } else {
               int minutes = Math.max(1, 9 - AbilityUtil.getSeqWithArt(entity, this));
               long until = level.getGameTime() + 1200L * minutes;
               mob.getPersistentData().putLong("lotm_moon_senses_until", until);
               if (!wasSubordinate) {
                  mob.getPersistentData().putUUID("lotm_moon_senses_owner", player.getUUID());
               }

               LINKED.put(player.getUUID(), mob.getUUID());
               serverLevel.sendParticles(MoonUtil.MOON_DUST, mob.getX(), mob.getEyeY(), mob.getZ(), 16, 0.3, 0.3, 0.3, 0.01);
               serverLevel.playSound(null, mob.blockPosition(), SoundEvents.WOLF_AMBIENT, SoundSource.PLAYERS, 0.8F, 0.7F);
               MoonUtil.msg(player, -4204801, "lotm.moon.senses.linked", mob.getDisplayName(), minutes);
            }
         } else {
            MoonUtil.fail(entity, this, "lotm.moon.senses.no_pet");
         }
      }
   }

   private static Mob linked(ServerPlayer player) {
      UUID id = LINKED.get(player.getUUID());
      if (id == null) {
         return null;
      } else if (SubordinateUtils.findLoaded(player.server, id) instanceof Mob mob && mob.isAlive() && SubordinateUtils.isSubordinateOf(mob, player.getUUID())) {
         return mob;
      } else {
         LINKED.remove(player.getUUID());
         return null;
      }
   }

   private void command(ServerLevel level, ServerPlayer player, Mob mob) {
      SubordinateComponent c = (SubordinateComponent)mob.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
      LivingEntity enemy = AbilityUtil.getTargetEntity(player, 64, 1.5F);
      if (enemy != null && enemy != mob && enemy.level() == mob.level()) {
         c.setShouldAttack(true);
         c.setFollowMode(true);
         mob.setTarget(enemy);
         MoonUtil.msg(player, -4204801, "lotm.moon.senses.attack", mob.getDisplayName(), enemy.getDisplayName());
      } else {
         boolean follow = !c.isFollowMode();
         c.setFollowMode(follow);
         c.setStayPos(follow ? null : mob.blockPosition());
         mob.setTarget(null);
         MoonUtil.msg(player, -4204801, follow ? "lotm.moon.senses.follow" : "lotm.moon.senses.stay", mob.getDisplayName());
      }

      SubordinateIndex.get(level.getServer()).update(mob, c);
      AbilityUtil.refund(player, this, false, true);
   }

   public static void tick(MinecraftServer server) {
      LINKED.entrySet()
         .removeIf(
            en -> {
               ServerPlayer player = server.getPlayerList().getPlayer(en.getKey());
               if (player != null && SubordinateUtils.findLoaded(server, en.getValue()) instanceof Mob mob && mob.isAlive()) {
                  long until = mob.getPersistentData().getLong("lotm_moon_senses_until");
                  if (until > 0L && mob.level().getGameTime() >= until) {
                     end(mob);
                     MoonUtil.msg(player, -4204801, "lotm.moon.senses.ended", mob.getDisplayName());
                     return true;
                  } else {
                     for (LivingEntity near : mob.level()
                        .getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(16.0), l -> l != mob && l != player && l.isAlive())) {
                        SubordinateUtils.highlightFor(near, player, 30);
                     }

                     return false;
                  }
               } else {
                  return true;
               }
            }
         );
   }

   private static void end(Mob mob) {
      boolean temporary = mob.getPersistentData().hasUUID("lotm_moon_senses_owner");
      mob.getPersistentData().remove("lotm_moon_senses_until");
      mob.getPersistentData().remove("lotm_moon_senses_owner");
      if (temporary) {
         SubordinateUtils.release(mob);
      }
   }

   public static void tickMob(Mob mob) {
      long until = mob.getPersistentData().getLong("lotm_moon_senses_until");
      if (until > 0L && (mob.level().getGameTime() >= until || !LINKED.containsValue(mob.getUUID()))) {
         end(mob);
      }
   }
}
