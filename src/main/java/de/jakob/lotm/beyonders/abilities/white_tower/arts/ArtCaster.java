package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class ArtCaster {
   public static final String BOLT_FX = "mystic_art_bolt";
   public static final String IMPACT_FX = "mystic_art_impact";
   public static final double TOUCH_RANGE = 4.0;
   public static final float CHAIN_CHANCE = 0.1F;
   public static final float SMITE_BONUS = 0.05F;
   public static final double SMITE_SPEED = 1.5;

   private ArtCaster() {
   }

   public static boolean cast(ServerLevel level, LivingEntity caster, MysticArt art, float depth, float multiplier, boolean incanted) {
      float boost = (1.0F + 0.25F * Math.max(0.0F, Math.min(1.0F, depth))) * (incanted ? 2 : 1);
      ArtCaster.Cast cast = new ArtCaster.Cast(level, caster, art, multiplier * boost, boost, incanted ? art.getMaterial() : null);

      boolean delivered = switch (art.getShape()) {
         case SELF -> {
            impact(cast, List.of(caster), caster.position(), caster.position(), null, false);
            yield true;
         }
         case TOUCH -> touch(cast);
         case PROJECTILE -> projectile(cast);
         case RAY -> ray(cast);
         case EMANATION -> emanation(cast);
         case CONE -> cone(cast);
         case WALL -> wall(cast);
      };
      if (delivered) {
         level.playSound(null, caster.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6F, 1.5F);
      }

      return delivered;
   }

   public static boolean affects(ArtCaster.Cast cast, LivingEntity target, boolean single) {
      LivingEntity caster = cast.caster();
      if (target != null && target.isAlive() && !target.isSpectator()) {
         return switch (cast.art().getComponent().target) {
            case HARMFUL -> target == caster ? cast.art().getShape() == ArtShape.SELF : AbilityUtil.mayDamage(caster, target);
            case HELPFUL -> single || target == caster || AllyUtil.areAllies(caster, target);
            case BLOCK -> false;
            case SELF -> target == caster;
         };
      } else {
         return false;
      }
   }

   public static void impact(ArtCaster.Cast cast, List<LivingEntity> targets, Vec3 point, Vec3 origin, BlockHitResult block, boolean linger) {
      MysticArt art = cast.art();
      Runnable resolve = () -> {
         List<LivingEntity> alive = targets.stream().filter(target -> target.isAlive() && !target.isRemoved()).toList();
         apply(cast, alive, point, origin, block);
         ArtFx.at(cast, "mystic_art_impact", point, 1.0);
         cast.level().playSound(null, point.x, point.y, point.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.7F, 1.2F);
         if (linger && art.has(ArtModifier.LINGERING)) {
            ArtZones.linger(cast, point, art.value("lingering", "radius"), Math.round(art.value("lingering", "duration") * 20.0F));
         }

         if (art.has(ArtModifier.CHAIN)) {
            chain(cast, alive);
         }
      };
      if (!art.has(ArtModifier.DELAY)) {
         resolve.run();
      } else {
         int delay = Math.max(1, Math.round(art.value("delay", "delay") * 20.0F));
         UUID mark = ArtFx.loop(cast, "mystic_art_delay", point, 1.0);
         ServerScheduler.scheduleDelayed(delay, () -> {
            ArtFx.stop(cast, mark);
            resolve.run();
         }, cast.level());
      }
   }

   private static void deliver(ArtCaster.Cast cast, List<LivingEntity> targets, Vec3 point, Vec3 origin, BlockHitResult block, boolean linger) {
      MysticArt art = cast.art();
      if (art.has(ArtModifier.SIGIL)) {
         ArtZones.sigil(cast, ground(cast, point, block), Math.round(art.value("sigil", "duration") * 20.0F));
      } else {
         strike(cast, targets, point, origin, block, linger);
      }
   }

   public static void strike(ArtCaster.Cast cast, List<LivingEntity> targets, Vec3 point, Vec3 origin, BlockHitResult block, boolean linger) {
      if (!cast.art().has(ArtModifier.SMITE) || targets.contains(cast.caster())) {
         impact(cast, targets, point, origin, block, linger);
         return;
      }

      if (targets.isEmpty()) {
         smite(cast, point, linger);
      } else {
         for (LivingEntity target : targets) {
            smite(cast, target.position(), linger);
         }
      }
   }

   private static void smite(ArtCaster.Cast cast, Vec3 point, boolean linger) {
      ServerLevel level = cast.level();
      LivingEntity caster = cast.caster();
      Vec3 top = point.add(0.0, cast.art().value("smite", "height"), 0.0);
      BlockHitResult ceiling = level.clip(new ClipContext(point.add(0.0, 0.5, 0.0), top, Block.COLLIDER, Fluid.NONE, caster));
      Vec3 start = ceiling.getType() == Type.MISS ? top : ceiling.getLocation().subtract(0.0, 0.5, 0.0);
      double fall = Math.max(0.0, start.y - point.y);
      ArtCaster.Cast heavy = new ArtCaster.Cast(
         level, caster, cast.art(), cast.damageFactor() * (1.0F + (float)fall * 0.05F), cast.magnitudeFactor(), cast.rider()
      );
      int life = Math.max(2, (int)Math.ceil((fall + 6.0) / 1.5));
      Set<UUID> struck = new HashSet<>();
      FxProjectileEntity bolt = new FxProjectileEntity(level, caster, start, new Vec3(0.0, -1.5, 0.0), "mystic_art_smite", 0.8F)
         .maxAge(life)
         .color(cast.art().getColor());
      bolt.onEntityHit(position -> {
         LivingEntity target = nearest(heavy, position, struck);
         if (target == null) {
            return false;
         } else {
            impact(heavy, List.of(target), position, start, null, linger);
            return true;
         }
      }).onBlockHit(result -> impact(heavy, List.of(), result.getLocation(), start, result, linger));
      level.addFreshEntity(bolt);
      ArtFx.at(cast, "mystic_art_smite_mark", point, 1.0);
   }

   private static Vec3 ground(ArtCaster.Cast cast, Vec3 point, BlockHitResult block) {
      Vec3 from = block == null ? point : point.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.2));
      BlockHitResult floor = cast.level().clip(new ClipContext(from, from.subtract(0.0, 4.0, 0.0), Block.COLLIDER, Fluid.NONE, cast.caster()));
      return floor.getType() == Type.MISS ? from : floor.getLocation();
   }

   private static void chain(ArtCaster.Cast cast, List<LivingEntity> hits) {
      MysticArt art = cast.art();
      ServerLevel level = cast.level();
      double radius = art.value("chain", "radius");
      Set<UUID> struck = new HashSet<>();
      hits.forEach(hitx -> struck.add(hitx.getUUID()));

      for (LivingEntity hit : hits) {
         LivingEntity from = hit;

         for (float chance = art.value("chain", "magnitude") * 0.1F; level.random.nextFloat() < chance; chance /= 2.0F) {
            LivingEntity next = closest(cast, from, radius, struck);
            if (next == null) {
               break;
            }

            struck.add(next.getUUID());
            arc(cast, center(from), center(next));
            apply(cast, List.of(next), center(next), from.position(), null);
            from = next;
         }
      }
   }

   private static LivingEntity closest(ArtCaster.Cast cast, LivingEntity from, double radius, Set<UUID> struck) {
      LivingEntity best = null;
      double bestDistance = radius * radius;

      for (LivingEntity entity : cast.level()
         .getEntitiesOfClass(
            LivingEntity.class, from.getBoundingBox().inflate(radius), entityx -> !struck.contains(entityx.getUUID()) && affects(cast, entityx, false)
         )) {
         double distance = entity.distanceToSqr(from);
         if (!(distance > bestDistance)
            && cast.level().clip(new ClipContext(center(from), center(entity), Block.COLLIDER, Fluid.NONE, cast.caster())).getType() == Type.MISS) {
            best = entity;
            bestDistance = distance;
         }
      }

      return best;
   }

   private static void arc(ArtCaster.Cast cast, Vec3 from, Vec3 to) {
      ArtFx.beam(cast, "mystic_art_chain", from, to);
      cast.level().playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
   }

   public static void apply(ArtCaster.Cast cast, List<LivingEntity> targets, Vec3 point, Vec3 origin, BlockHitResult block) {
      ServerLevel level = cast.level();

      for (LivingEntity target : targets) {
         effect(cast, target, origin);
         if ("mirror".equals(cast.rider()) && cast.art().getComponent().target == ArtComponent.Target.HARMFUL && target != cast.caster()) {
            wound(level, target, "internal_bleeding", WoundData.Severity.MODERATE);
         }

         ArtFx.body(cast, "mystic_art_hit", target);
      }

      blocks(cast, targets, point, block);
   }

   private static void effect(ArtCaster.Cast cast, LivingEntity target, Vec3 origin) {
      ServerLevel level = cast.level();
      LivingEntity caster = cast.caster();
      switch (cast.art().getComponent()) {
         case ARCANE_DAMAGE:
            hurt(cast, target, ModDamageTypes.BEYONDER_GENERIC, cast.damage());
            break;
         case FLING:
            fling(cast, target, origin);
            break;
         case IGNITE:
            hurt(cast, target, ModDamageTypes.FIRE, cast.damage());
            target.igniteForSeconds(cast.art().value("component", "duration"));
            break;
         case FREEZE:
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, cast.ticks(), amplifier(cast.magnitude())), caster);
            ArtFx.body(cast, "mystic_art_frost", target);
            break;
         case GUST:
            gust(cast, target, origin);
            break;
         case RADIANCE:
            if (target != caster) {
               hurt(cast, target, ModDamageTypes.LIGHT, cast.damage() * (dark(target) ? ("silver".equals(cast.rider()) ? 3 : 2) : 1));
            }
            break;
         case SHROUD:
            target.addEffect(new MobEffectInstance(target == caster ? MobEffects.INVISIBILITY : MobEffects.BLINDNESS, cast.ticks(), 0), caster);
            break;
         case MEND:
            target.heal(cast.magnitude() * 2.0F);
            ArtFx.body(cast, "mystic_art_mend", target);
            break;
         case CLEANSE:
            cleanse(target, Math.round(cast.magnitude()));
            break;
         case DAZE:
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, cast.ticks(), 0), caster);
            ArtZones.daze(target, cast.magnitude() * 0.05F, cast.ticks());
            break;
         case WITHER:
            hurt(cast, target, ModDamageTypes.PLAGUE, cast.damage() * 0.5F);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, cast.ticks(), Math.min(3, (int)(cast.damage() / 5.0F))), caster);
            wound(level, target, "laceration", WoundData.Severity.MINOR);
            break;
         case WARD:
            if ("gold".equals(cast.rider())) {
               ArtZones.armor(target, 2.0F * cast.magnitude(), cast.magnitude(), cast.ticks());
            } else {
               target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, cast.ticks(), amplifier(cast.magnitude())), caster);
            }
            break;
         case BLINK:
            if (target == caster) {
               blinkSelf(cast);
            } else {
               displace(cast, target, origin);
            }
            break;
         case CONJURE:
            if (target instanceof ServerPlayer player) {
               ArtZones.conjure(player, Math.max(1, Math.min(5, Math.round(cast.magnitude()))), cast.ticks());
            }
            break;
         case IMITATE:
            imitate(cast);
            break;
         case MISFORTUNE:
            ArtHexes.misfortune(target, cast.magnitude(), cast.ticks());
            break;
         case SEAL:
            ArtHexes.seal(target, cast.ticks());
            break;
         case WORMBANE:
            if (ArtHexes.worm(target)) {
               hurt(cast, target, ModDamageTypes.BEYONDER_GENERIC, cast.damage() * 3.0F);
            }
            break;
         case STERILITY:
            ArtHexes.sterilize(target, cast.ticks());
         case BREAK:
      }
   }

   private static void blocks(ArtCaster.Cast cast, List<LivingEntity> targets, Vec3 point, BlockHitResult block) {
      ServerLevel level = cast.level();
      LivingEntity caster = cast.caster();
      boolean grief = BeyonderData.isGriefingEnabled(caster);
      switch (cast.art().getComponent()) {
         case IGNITE:
            if (block != null && grief && !cast.art().has(ArtModifier.PRECISION)) {
               BlockPos fire = block.getBlockPos().relative(block.getDirection());
               if (level.getBlockState(fire).isAir() && BaseFireBlock.canBePlacedAt(level, fire, block.getDirection())) {
                  level.setBlockAndUpdate(fire, BaseFireBlock.getState(level, fire));
               }
            }

            ArtFx.at(cast, "mystic_art_ignite", point, 1.0);
            break;
         case FREEZE:
            freeze(cast, BlockPos.containing(point), grief);
            break;
         case GUST:
            gustBlocks(cast, BlockPos.containing(point), grief);
            break;
         case RADIANCE:
            if (cast.art().getShape() == ArtShape.SELF) {
               ArtZones.follow(caster, cast.ticks());
            } else {
               ArtZones.light(level, point, cast.ticks());
            }

            if ("silver".equals(cast.rider())) {
               purify(cast, point);
            }
         case SHROUD:
         case MEND:
         case CLEANSE:
         case DAZE:
         case WITHER:
         case WARD:
         case CONJURE:
         case IMITATE:
         case MISFORTUNE:
         case SEAL:
         case WORMBANE:
         case STERILITY:
         default:
            break;
         case BLINK:
            if (targets.isEmpty() && block != null) {
               blinkTo(cast, block);
            }
            break;
         case BREAK:
            if (block != null && grief) {
               breakBlock(cast, block.getBlockPos());
            }
      }
   }

   private static boolean touch(ArtCaster.Cast cast) {
      LivingEntity caster = cast.caster();
      Vec3 eye = caster.getEyePosition();
      Vec3 end = eye.add(caster.getLookAngle().scale(4.0));
      BlockHitResult block = cast.level().clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, caster));
      Vec3 stop = block.getType() == Type.MISS ? end : block.getLocation();
      List<LivingEntity> hits = along(cast, eye, stop, 0.3);
      boolean helpful = cast.art().getComponent().target == ArtComponent.Target.HELPFUL;
      if (!hits.isEmpty()) {
         LivingEntity target = hits.get(0);
         deliver(cast, List.of(target), center(target), caster.position(), null, false);
         return true;
      } else if (block.getType() != Type.MISS) {
         deliver(cast, helpful ? List.of(caster) : List.of(), block.getLocation(), caster.position(), block, false);
         return true;
      } else if (!helpful) {
         return false;
      } else {
         impact(cast, List.of(caster), caster.position(), caster.position(), null, false);
         return true;
      }
   }

   private static boolean projectile(ArtCaster.Cast cast) {
      MysticArt art = cast.art();
      LivingEntity caster = cast.caster();
      ServerLevel level = cast.level();
      float speed = art.value("shape", "speed");
      float range = art.value("shape", "range");
      int count = art.has(ArtModifier.SPLIT) ? 1 + Math.round(art.value("split", "count")) : 1;
      int pierce = art.has(ArtModifier.PIERCING) ? Math.round(art.value("piercing", "pierce")) : 0;
      int life = Math.max(2, Math.round(range / speed));
      Vec3 look = caster.getLookAngle();

      for (int i = 0; i < count; i++) {
         Vec3 direction = look.yRot((float)Math.toRadians((i - (count - 1) / 2.0F) * 8.0F));
         Vec3 start = caster.getEyePosition().add(direction.scale(0.6)).subtract(0.0, 0.2, 0.0);
         Set<UUID> struck = new HashSet<>();
         int[] budget = new int[]{pierce + 1};
         FxProjectileEntity bolt = new FxProjectileEntity(level, caster, start, direction.scale(speed), "mystic_art_bolt", 0.6F)
            .maxAge(life)
            .color(art.getColor());
         bolt.onEntityHit(position -> {
            LivingEntity target = nearest(cast, position, struck);
            if (target == null) {
               return false;
            } else {
               struck.add(target.getUUID());
               budget[0]--;
               deliver(cast, List.of(target), position, caster.position(), null, budget[0] <= 0);
               return budget[0] <= 0;
            }
         }).onBlockHit(result -> deliver(cast, List.of(), result.getLocation(), caster.position(), result, true));
         level.addFreshEntity(bolt);
      }

      return true;
   }

   private static boolean ray(ArtCaster.Cast cast) {
      MysticArt art = cast.art();
      LivingEntity caster = cast.caster();
      ServerLevel level = cast.level();
      float range = art.value("shape", "range");
      int budget = 1 + (art.has(ArtModifier.PIERCING) ? Math.round(art.value("piercing", "pierce")) : 0);
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      Vec3 end = eye.add(look.scale(range));
      BlockHitResult block = level.clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, caster));
      Vec3 stop = block.getType() == Type.MISS ? end : block.getLocation();
      List<LivingEntity> hits = along(cast, eye, stop, 0.3);
      List<LivingEntity> targets = new ArrayList<>(hits.subList(0, Math.min(budget, hits.size())));
      boolean spent = targets.size() >= budget;
      Vec3 point = spent ? center(targets.get(targets.size() - 1)) : stop;
      ArtFx.beam(cast, "mystic_art_ray", eye.add(look.scale(0.5)).subtract(0.0, 0.2, 0.0), point);
      deliver(cast, targets, point, caster.position(), !spent && block.getType() != Type.MISS ? block : null, true);
      return true;
   }

   private static boolean emanation(ArtCaster.Cast cast) {
      LivingEntity caster = cast.caster();
      float radius = cast.art().value("shape", "radius");
      Vec3 center = caster.position();
      List<LivingEntity> targets = cast.level()
         .getEntitiesOfClass(
            LivingEntity.class,
            caster.getBoundingBox().inflate(radius),
            entity -> entity.position().distanceToSqr(center) <= radius * radius && affects(cast, entity, false)
         );
      ArtFx.at(cast, "mystic_art_emanation", center, radius);
      impact(cast, targets, center, center, null, true);
      return true;
   }

   private static boolean cone(ArtCaster.Cast cast) {
      MysticArt art = cast.art();
      LivingEntity caster = cast.caster();
      ServerLevel level = cast.level();
      float range = art.value("shape", "range");
      double half = Math.toRadians(art.value("shape", "angle") / 2.0F);
      double cos = Math.cos(half);
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      List<LivingEntity> targets = level.getEntitiesOfClass(
         LivingEntity.class,
         caster.getBoundingBox().inflate(range),
         entity -> {
            if (entity != caster && affects(cast, entity, false)) {
               Vec3 to = center(entity).subtract(eye);
               double distance = to.length();
               return !(distance > range) && !(distance < 0.001) && !(to.normalize().dot(look) < cos)
                  ? level.clip(new ClipContext(eye, center(entity), Block.COLLIDER, Fluid.NONE, caster)).getType() == Type.MISS
                  : false;
            } else {
               return false;
            }
         }
      );
      double spread = range * Math.tan(half);
      ArtFx.at(cast, "mystic_art_cone", eye.subtract(0.0, 0.2, 0.0), new Vec3(spread, spread, range), FxHandler.facing(caster, 0.0F));
      impact(cast, targets, eye.add(look.scale(range / 2.0F)), caster.position(), null, true);
      return true;
   }

   private static boolean wall(ArtCaster.Cast cast) {
      MysticArt art = cast.art();
      LivingEntity caster = cast.caster();
      boolean precise = art.has(ArtModifier.PRECISION);
      Vec3 forward = horizontal(caster.getLookAngle(), new Vec3(1.0, 0.0, 0.0));
      if (precise) {
         forward = Math.abs(forward.x) >= Math.abs(forward.z) ? new Vec3(Math.signum(forward.x), 0.0, 0.0) : new Vec3(0.0, 0.0, Math.signum(forward.z));
      }

      Vec3 axis = new Vec3(-forward.z, 0.0, forward.x);
      Vec3 center = caster.position().add(forward.scale(3.0));
      if (precise) {
         center = new Vec3(Math.floor(center.x) + 0.5, center.y, Math.floor(center.z) + 0.5);
      }

      ArtZones.wall(cast, center, axis, art.value("shape", "width"), art.value("shape", "height"), Math.round(art.value("shape", "duration") * 20.0F));
      return true;
   }

   private static List<LivingEntity> along(ArtCaster.Cast cast, Vec3 from, Vec3 to, double inflate) {
      Map<LivingEntity, Double> distance = new HashMap<>();
      AABB area = new AABB(from, to).inflate(inflate + 1.0);

      for (LivingEntity entity : cast.level().getEntitiesOfClass(LivingEntity.class, area, entityx -> entityx != cast.caster() && affects(cast, entityx, true))) {
         AABB box = entity.getBoundingBox().inflate(inflate);
         Optional<Vec3> clip = box.clip(from, to);
         if (clip.isPresent()) {
            distance.put(entity, from.distanceToSqr(clip.get()));
         } else if (box.contains(from)) {
            distance.put(entity, 0.0);
         }
      }

      List<LivingEntity> found = new ArrayList<>(distance.keySet());
      found.sort(Comparator.comparingDouble(distance::get));
      return found;
   }

   private static LivingEntity nearest(ArtCaster.Cast cast, Vec3 position, Set<UUID> struck) {
      LivingEntity best = null;
      double bestDistance = Double.MAX_VALUE;

      for (LivingEntity entity : cast.level()
         .getEntitiesOfClass(
            LivingEntity.class,
            new AABB(position, position).inflate(1.5),
            entityx -> entityx != cast.caster()
               && !struck.contains(entityx.getUUID())
               && affects(cast, entityx, true)
               && entityx.getBoundingBox().inflate(0.3).contains(position)
         )) {
         double distance = center(entity).distanceToSqr(position);
         if (distance < bestDistance) {
            best = entity;
            bestDistance = distance;
         }
      }

      return best;
   }

   private static Vec3 center(LivingEntity entity) {
      return entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0);
   }

   private static Vec3 horizontal(Vec3 vector, Vec3 fallback) {
      Vec3 flat = new Vec3(vector.x, 0.0, vector.z);
      if (flat.lengthSqr() < 1.0E-4) {
         flat = new Vec3(fallback.x, 0.0, fallback.z);
      }

      return flat.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
   }

   private static void push(LivingEntity target, Vec3 motion) {
      target.setDeltaMovement(target.getDeltaMovement().add(motion));
      target.hurtMarked = true;
      target.hasImpulse = true;
   }

   private static int amplifier(float magnitude) {
      return Math.max(0, Math.min(9, Math.round(magnitude) - 1));
   }

   private static boolean dark(LivingEntity target) {
      return target.getType().is(EntityTypeTags.UNDEAD) || "darkness".equals(BeyonderData.getPathway(target));
   }

   private static void hurt(ArtCaster.Cast cast, LivingEntity target, ResourceKey<DamageType> type, float amount) {
      if (!(amount <= 0.0F) && target != cast.caster()) {
         target.hurt(ModDamageTypes.source(cast.level(), type, cast.caster()), amount);
      }
   }

   private static void wound(ServerLevel level, LivingEntity target, String type, WoundData.Severity severity) {
      if (Wounds.enabled(level)) {
         WoundData.BodyPart[] parts = WoundData.BodyPart.values();
         Wounds.inflict(target, WoundData.Injury.create(type, parts[target.getRandom().nextInt(parts.length)], null, severity));
      }
   }

   private static void fling(ArtCaster.Cast cast, LivingEntity target, Vec3 origin) {
      double strength = cast.magnitude() * 0.4;
      if (target == cast.caster()) {
         push(target, target.getLookAngle().scale(strength).add(0.0, 0.15, 0.0));
         target.resetFallDistance();
      } else {
         Vec3 away = horizontal(target.position().subtract(origin), cast.caster().getLookAngle());
         push(target, new Vec3(away.x * strength, Math.min(0.6, 0.2 + Math.abs(strength) * 0.08), away.z * strength));
      }
   }

   private static int gustLevel(ArtCaster.Cast cast) {
      return Math.max(0, Math.min(2, Math.round(cast.magnitude())));
   }

   private static void gust(ArtCaster.Cast cast, LivingEntity target, Vec3 origin) {
      if (gustLevel(cast) >= 1) {
         target.clearFire();
      }

      if (target == cast.caster()) {
         Vec3 look = target.getLookAngle();
         push(target, new Vec3(look.x, Math.max(0.1, look.y * 0.5), look.z).scale(1.4 * cast.magnitudeFactor()).add(0.0, 0.2, 0.0));
         target.resetFallDistance();
      } else {
         Vec3 away = horizontal(target.position().subtract(origin), cast.caster().getLookAngle());
         double strength = 1.1 * cast.magnitudeFactor();
         push(target, new Vec3(away.x * strength, 0.45, away.z * strength));
      }
   }

   private static void gustBlocks(ArtCaster.Cast cast, BlockPos center, boolean grief) {
      ServerLevel level = cast.level();
      ArtFx.at(cast, "mystic_art_gust", Vec3.atCenterOf(center), 1.0);
      int strength = gustLevel(cast);
      if (strength >= 1 && !cast.art().has(ArtModifier.PRECISION)) {
         for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE)) {
               level.removeBlock(pos, false);
            } else if (strength >= 2 && grief && !state.isAir() && state.canBeReplaced() && state.getFluidState().isEmpty()) {
               level.destroyBlock(pos, true, cast.caster());
            }
         }
      }
   }

   private static void freeze(ArtCaster.Cast cast, BlockPos center, boolean grief) {
      ServerLevel level = cast.level();
      int radius = Math.max(1, Math.min(3, Math.round(cast.magnitude() / 2.0F)));
      ArtFx.at(cast, "mystic_art_frost", Vec3.atCenterOf(center), radius);
      if (grief && !cast.art().has(ArtModifier.PRECISION)) {
         for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 1, radius))) {
            if (!(pos.distSqr(center) > radius * radius + 1)) {
               BlockState state = level.getBlockState(pos);
               if (state.is(Blocks.WATER) && state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir()) {
                  BlockPos ice = pos.immutable();
                  level.setBlockAndUpdate(ice, Blocks.FROSTED_ICE.defaultBlockState());
                  level.scheduleTick(ice, Blocks.FROSTED_ICE, Mth.nextInt(level.getRandom(), 60, 120));
               } else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos) && !level.getBlockState(pos.below()).is(Blocks.SNOW)) {
                  level.setBlockAndUpdate(pos.immutable(), Blocks.SNOW.defaultBlockState());
               }
            }
         }
      }
   }

   private static void breakBlock(ArtCaster.Cast cast, BlockPos pos) {
      ServerLevel level = cast.level();
      BlockState state = level.getBlockState(pos);
      float hardness = state.getDestroySpeed(level, pos);

      float max = switch (Math.max(0, Math.min(4, Math.round(cast.magnitude())))) {
         case 0 -> 0.6F;
         case 1 -> 2.0F;
         case 2 -> 3.0F;
         case 3 -> 5.0F;
         default -> 50.0F;
      };
      if (state.isAir() || hardness < 0.0F || hardness > max) {
         return;
      }
      if (cast.caster() instanceof ServerPlayer player && !level.mayInteract(player, pos)) {
         return;
      }

      if (cast.art().has(ArtModifier.PRECISION)) {
         ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
         tool.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
         net.minecraft.world.level.block.Block.dropResources(
            state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null, cast.caster(), tool
         );
         level.destroyBlock(pos, false, cast.caster());
      } else {
         level.destroyBlock(pos, true, cast.caster());
      }
   }

   private static void cleanse(LivingEntity target, int count) {
      int removed = 0;
      if (removed < count && ArtZones.clearDaze(target)) {
         removed++;
      }

      if (removed < count && ArtHexes.cleanse(target)) {
         removed++;
      }

      List<MobEffectInstance> harmful = new ArrayList<>(
         target.getActiveEffects().stream().filter(instancex -> ((MobEffect)instancex.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL).toList()
      );
      harmful.sort(Comparator.comparingInt(MobEffectInstance::getDuration).reversed());

      for (MobEffectInstance instance : harmful) {
         if (removed >= count) {
            break;
         }

         target.removeEffect(instance.getEffect());
         removed++;
      }

      if (removed < count && target.getTicksFrozen() > 0) {
         target.setTicksFrozen(0);
      }
   }

   private static void purify(ArtCaster.Cast cast, Vec3 point) {
      LivingEntity caster = cast.caster();

      for (LivingEntity ally : cast.level()
         .getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(4.0), entity -> entity == caster || AllyUtil.areAllies(caster, entity))) {
         for (MobEffectInstance instance : new ArrayList<>(ally.getActiveEffects())) {
            if (((MobEffect)instance.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL) {
               ally.removeEffect(instance.getEffect());
            }
         }
      }
   }

   private static void blinkSelf(ArtCaster.Cast cast) {
      LivingEntity caster = cast.caster();
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      Vec3 end = eye.add(look.scale(cast.range()));
      BlockHitResult hit = cast.level().clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, caster));
      Vec3 stop = hit.getType() == Type.MISS ? end : hit.getLocation().subtract(look.scale(0.5));
      teleport(cast, caster, stop.subtract(0.0, caster.getEyeHeight(), 0.0));
   }

   private static void blinkTo(ArtCaster.Cast cast, BlockHitResult block) {
      LivingEntity caster = cast.caster();
      Vec3 destination = block.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.5));
      Vec3 delta = destination.subtract(caster.position());
      if (delta.length() > cast.range()) {
         destination = caster.position().add(delta.normalize().scale(cast.range()));
      }

      if (block.getDirection() != Direction.UP) {
         destination = destination.subtract(0.0, caster.getBbHeight() / 2.0F, 0.0);
      }

      teleport(cast, caster, destination);
   }

   private static void displace(ArtCaster.Cast cast, LivingEntity target, Vec3 origin) {
      Vec3 away = horizontal(target.position().subtract(origin), cast.caster().getLookAngle());
      teleport(cast, target, target.position().add(away.scale(cast.range())));
   }

   private static boolean teleport(ArtCaster.Cast cast, LivingEntity entity, Vec3 feet) {
      ServerLevel level = cast.level();
      if (entity.level() != level) {
         return false;
      } else {
         for (int dy : new int[]{0, 1, 2, -1, 3, -2}) {
            Vec3 candidate = feet.add(0.0, dy, 0.0);
            AABB box = entity.getBoundingBox().move(candidate.subtract(entity.position()));
            if (level.noCollision(entity, box) && level.getWorldBorder().isWithinBounds(box)) {
               Vec3 from = entity.position();
               entity.teleportTo(candidate.x, candidate.y, candidate.z);
               entity.resetFallDistance();
               double middle = entity.getBbHeight() / 2.0F;
               ArtFx.at(cast, "mystic_art_blink_out", from.add(0.0, middle, 0.0), FxHandler.bodyScale(entity));
               ArtFx.at(cast, "mystic_art_blink_in", candidate.add(0.0, middle, 0.0), FxHandler.bodyScale(entity));
               level.playSound(null, candidate.x, candidate.y, candidate.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.3F);
               return true;
            }
         }

         return false;
      }
   }

   private static void imitate(ArtCaster.Cast cast) {
      Ability ability = LOTMCraft.abilityHandler.getById(cast.art().getImitate());
      if (ability != null && ImitationHandler.learned(cast.caster(), ability.getId())) {
         ImitationHandler.castFromArt(cast.level(), cast.caster(), ability, cast.rider() != null ? 1.0F : 0.5F);
      }
   }

   public record Cast(ServerLevel level, LivingEntity caster, MysticArt art, float damageFactor, float magnitudeFactor, String rider) {
      public float damage() {
         return this.art.value("component", "damage") * this.damageFactor;
      }

      public float magnitude() {
         return this.art.value("component", "magnitude") * this.magnitudeFactor;
      }

      public int ticks() {
         return Math.round(this.art.value("component", "duration") * 20.0F);
      }

      public float range() {
         return this.art.value("component", "range");
      }
   }
}
