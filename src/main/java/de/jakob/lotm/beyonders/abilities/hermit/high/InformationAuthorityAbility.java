package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class InformationAuthorityAbility extends SelectableAbility {
   private static final int REVISE_TICKS = 600;
   private static final Map<UUID, Integer> DOMAIN_HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, InformationAuthorityAbility.Revision> REVISED = new ConcurrentHashMap<>();

   public InformationAuthorityAbility(String id) {
      super(id, 4.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.cannotBeStolen = true;
      this.optimalDistance = 16.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 500.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.information_authority.copy", "ability.lotmcraft.information_authority.delete", "ability.lotmcraft.information_authority.revise"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         boolean ok = switch (index) {
            case 0 -> this.copy(serverLevel, entity);
            case 1 -> this.delete(serverLevel, entity);
            default -> this.revise(serverLevel, entity);
         };
         if (!ok) {
            if (entity instanceof Player p) {
               AbilityUtil.refund(p, this);
            }
         } else {
            level.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.5F + index * 0.3F);
         }
      }
   }

   private static Entity lookedAt(ServerLevel level, LivingEntity caster, double range, Predicate<Entity> filter) {
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      return level.getEntities(caster, caster.getBoundingBox().inflate(range), filter).stream().filter(e -> {
         Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
         double along = to.dot(look);
         if (!(along < 0.0) && !(along > range)) {
            double r = Math.max(1.2, Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5 + 0.6);
            return to.subtract(look.scale(along)).length() < r;
         } else {
            return false;
         }
      }).min(Comparator.comparingDouble(e -> e.distanceToSqr(caster))).orElse(null);
   }

   private boolean copy(ServerLevel level, LivingEntity caster) {
      Entity target = lookedAt(
         level,
         caster,
         24.0,
         e -> e instanceof Projectile
            || e instanceof ItemEntity
            || e instanceof LivingEntity l && NumerologyAbility.isSummon(l, caster)
            || e instanceof LivingEntity l2 && isOwn(l2, caster)
      );
      if (target instanceof ItemEntity item) {
         if (NumerologyAbility.isBeyonderItem(item.getItem())) {
            HermitUtil.warn(caster, "lotm.hermit.numerology.beyonder_item");
            return false;
         } else {
            level.addFreshEntity(new ItemEntity(level, item.getX(), item.getY() + 0.3, item.getZ(), item.getItem().copyWithCount(1)));
            FxHandler.play(level, "hermit_knowledge_settle", item.position(), 0.6);
            return true;
         }
      } else if (target != null) {
         Entity dup = duplicate(level, target);
         if (dup == null) {
            return false;
         } else {
            if (dup instanceof Projectile p) {
               p.setOwner(caster);
            }

            if (dup instanceof LivingEntity l && !(dup instanceof Player)) {
               if (SubordinateUtils.isSubordinate(l)) {
                  SubordinateUtils.release(l);
               }

               SubordinateUtils.turnEntityIntoSubordinate(l, caster);
            }

            FxHandler.play(level, "hermit_knowledge_settle", dup.position().add(0.0, 0.5, 0.0), 0.8);
            HermitUtil.message(caster, "lotm.hermit.authority.copied", target.getDisplayName());
            return true;
         }
      } else {
         ItemStack off = caster.getOffhandItem();
         if (!off.isEmpty() && caster instanceof Player player) {
            if (NumerologyAbility.isBeyonderItem(off)) {
               HermitUtil.warn(caster, "lotm.hermit.numerology.beyonder_item");
               return false;
            } else {
               ItemStack copy = off.copyWithCount(1);
               if (!player.getInventory().add(copy)) {
                  player.drop(copy, false);
               }

               HermitUtil.message(caster, "lotm.hermit.numerology.copied", copy.getHoverName());
               return true;
            }
         } else {
            HermitUtil.warn(caster, "lotm.hermit.no_target");
            return false;
         }
      }
   }

   private static boolean isOwn(LivingEntity e, LivingEntity caster) {
      return SubordinateUtils.isSubordinateOf(e, caster.getUUID()) || e instanceof OwnableEntity o && caster.getUUID().equals(o.getOwnerUUID());
   }

   private static Entity duplicate(ServerLevel level, Entity source) {
      CompoundTag tag = new CompoundTag();
      if (!source.save(tag)) {
         return null;
      } else {
         tag.remove("UUID");
         Entity copy = EntityType.loadEntityRecursive(tag, level, e -> e);
         if (copy == null) {
            return null;
         } else {
            copy.setUUID(UUID.randomUUID());
            Vec3 side = source.getDeltaMovement().lengthSqr() > 1.0E-4
               ? new Vec3(-source.getDeltaMovement().z, 0.0, source.getDeltaMovement().x).normalize().scale(0.6)
               : new Vec3(0.8, 0.0, 0.0);
            copy.moveTo(source.getX() + side.x, source.getY(), source.getZ() + side.z, source.getYRot(), source.getXRot());
            copy.setDeltaMovement(source.getDeltaMovement());
            level.addFreshEntity(copy);
            return copy;
         }
      }
   }

   private boolean delete(ServerLevel level, LivingEntity caster) {
      Entity target = lookedAt(
         level,
         caster,
         32.0,
         e -> !(e instanceof Player)
            && (
               e instanceof Projectile
                  || InformationSightAbility.isBarrier(e)
                  || NumerologyAbility.isAbilityEntity(e)
                  || e instanceof LivingEntity l && NumerologyAbility.isSummon(l, caster)
            )
      );
      if (target instanceof HermitFieldEntity f && f.ownerId() == caster.getId()) {
         target = null;
      }

      if (target != null) {
         if (InformationSightAbility.isBarrier(target) && ownerSequence(level, target) == 0) {
            int hits = DOMAIN_HITS.merge(target.getUUID(), 1, Integer::sum);
            if (hits < 3) {
               FxHandler.play(level, "hermit_stellar_shatter", target.position(), 1.5);
               HermitUtil.message(caster, "lotm.hermit.authority.domain_hit", hits, 3);
               return true;
            }

            DOMAIN_HITS.remove(target.getUUID());
         }

         FxHandler.play(level, "hermit_knowledge_settle", target.position().add(0.0, 0.5, 0.0), 1.0);
         HermitUtil.message(caster, "lotm.hermit.authority.deleted", target.getDisplayName());
         target.discard();
         return true;
      } else {
         LivingEntity living = AbilityUtil.getTargetEntity(caster, 32, 1.5F);
         if (living == null) {
            living = caster;
         }

         boolean ally = living == caster || Reenactments.isAlly(caster, living);
         MobEffectInstance pick = null;

         for (MobEffectInstance inst : living.getActiveEffects()) {
            boolean harmful = ((MobEffect)inst.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL;
            if (harmful == ally && (pick == null || inst.getDuration() > pick.getDuration())) {
               pick = inst;
            }
         }

         if (pick == null) {
            HermitUtil.warn(caster, "lotm.hermit.no_target");
            return false;
         } else {
            living.removeEffect(pick.getEffect());
            FxHandler.playOnBody(level, "hermit_knowledge_settle", living);
            HermitUtil.message(caster, "lotm.hermit.authority.deleted_effect", ((MobEffect)pick.getEffect().value()).getDisplayName(), living.getDisplayName());
            return true;
         }
      }
   }

   private static int ownerSequence(ServerLevel level, Entity domain) {
      try {
         Object id = null;

         try {
            id = domain.getClass().getMethod("getOwnerUUID").invoke(domain);
         } catch (NoSuchMethodException var6) {
            if (domain.getClass().getMethod("getOwner").invoke(domain) instanceof LivingEntity l) {
               return BeyonderData.getSequence(l);
            }
         }

         if (id instanceof UUID uuid && level.getEntity(uuid) instanceof LivingEntity owner) {
            return BeyonderData.getSequence(owner);
         }
      } catch (ReflectiveOperationException var7) {
      }

      return domain instanceof HermitFieldEntity f && level.getEntity(f.ownerId()) instanceof LivingEntity owner ? BeyonderData.getSequence(owner) : 9;
   }

   private boolean revise(ServerLevel level, LivingEntity caster) {
      LivingEntity target = AbilityUtil.getTargetEntity(caster, 32, 1.5F);
      if (target == null) {
         return lengthen(level, caster, caster);
      } else {
         long until = level.getGameTime() + 600L;
         if (target instanceof Mob mob && NumerologyAbility.isSummon(mob, caster)) {
            REVISED.put(mob.getUUID(), new InformationAuthorityAbility.Revision(caster.getUUID(), until));
            LivingEntity enemy = nearestEnemy(level, caster, mob);
            mob.setTarget(enemy);
            FxHandler.playOnBody(level, "hermit_knowledge_settle", mob);
            HermitUtil.message(caster, "lotm.hermit.authority.revised_side", mob.getDisplayName());
            return true;
         } else if (target instanceof Mob mob && !Reenactments.isAlly(caster, mob)) {
            REVISED.put(mob.getUUID(), new InformationAuthorityAbility.Revision(null, until));
            mob.setTarget(null);
            mob.getNavigation().stop();
            FxHandler.playOnBody(level, "hermit_knowledge_settle", mob);
            HermitUtil.message(caster, "lotm.hermit.authority.revised_neutral", mob.getDisplayName());
            return true;
         } else if (Reenactments.isAlly(caster, target)) {
            return lengthen(level, caster, target);
         } else {
            boolean any = false;

            for (MobEffectInstance inst : new ArrayList<>(target.getActiveEffects())) {
               if (((MobEffect)inst.getEffect().value()).getCategory() == MobEffectCategory.BENEFICIAL) {
                  target.removeEffect(inst.getEffect());
                  target.addEffect(
                     new MobEffectInstance(
                        inst.getEffect(), Math.max(20, inst.getDuration() / 2), inst.getAmplifier(), inst.isAmbient(), inst.isVisible(), inst.showIcon()
                     )
                  );
                  any = true;
               }
            }

            if (!any) {
               HermitUtil.warn(caster, "lotm.hermit.no_target");
               return false;
            } else {
               FxHandler.playOnBody(level, "hermit_knowledge_settle", target);
               HermitUtil.message(caster, "lotm.hermit.authority.revised_effects", target.getDisplayName());
               return true;
            }
         }
      }
   }

   private static boolean lengthen(ServerLevel level, LivingEntity caster, LivingEntity target) {
      boolean any = false;

      for (MobEffectInstance inst : new ArrayList<>(target.getActiveEffects())) {
         if (((MobEffect)inst.getEffect().value()).getCategory() == MobEffectCategory.BENEFICIAL && !inst.isInfiniteDuration()) {
            target.removeEffect(inst.getEffect());
            target.addEffect(
               new MobEffectInstance(
                  inst.getEffect(),
                  Math.min(inst.getDuration() * 2, inst.getDuration() + 2400),
                  inst.getAmplifier(),
                  inst.isAmbient(),
                  inst.isVisible(),
                  inst.showIcon()
               )
            );
            any = true;
         }
      }

      if (!any) {
         HermitUtil.warn(caster, "lotm.hermit.no_target");
         return false;
      } else {
         FxHandler.playOnBody(level, "hermit_knowledge_settle", target);
         HermitUtil.message(caster, "lotm.hermit.authority.revised_effects", target.getDisplayName());
         return true;
      }
   }

   private static LivingEntity nearestEnemy(ServerLevel level, LivingEntity caster, Mob mob) {
      LivingEntity best = null;
      double bestD = Double.MAX_VALUE;

      for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, mob.position(), 24.0)) {
         if (e != mob && AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e)) {
            double d = e.distanceToSqr(mob);
            if (d < bestD) {
               bestD = d;
               best = e;
            }
         }
      }

      return best;
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      if (!REVISED.isEmpty()) {
         LivingEntity mob = event.getEntity();
         InformationAuthorityAbility.Revision r = REVISED.get(mob.getUUID());
         if (r != null) {
            if (mob.level().getGameTime() >= r.until) {
               REVISED.remove(mob.getUUID());
            } else {
               LivingEntity next = event.getNewAboutToBeSetTarget();
               if (next != null) {
                  if (r.side == null) {
                     event.setNewAboutToBeSetTarget(null);
                  } else {
                     Entity side = ((ServerLevel)mob.level()).getEntity(r.side);
                     if (next.getUUID().equals(r.side) || side instanceof LivingEntity s && Reenactments.isAlly(s, next)) {
                        event.setNewAboutToBeSetTarget(null);
                     }
                  }
               }
            }
         }
      }
   }

   private record Revision(UUID side, long until) {
   }
}
