package de.jakob.lotm.beyonders.abilities.moon.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.MultiplierModifierComponent;
import de.jakob.lotm.beyonders.abilities.common.RegenerationControlAbility;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.life.MoonLifeBody;
import de.jakob.lotm.beyonders.abilities.red_priest.CullAbility;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.WoundTickHandler;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.SpiritConditionsPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.HealingBlock;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonPassiveEvents {
   private static final String SUNLIGHT_MODIFIER = "sunlight_sensitivity";
   private static boolean registered;

   private MoonPassiveEvents() {
   }

   static void tickMoonPoisonResistanceAbility(Level level, LivingEntity entity) {
      if (MoonUtil.isMoon(entity, 4) && entity.hasEffect(MobEffects.POISON)) {
         entity.removeEffect(MobEffects.POISON);
      }
   }

   static void tickSunlightSensitivityAbility(Level level, LivingEntity entity) {
      boolean burning = !MoonUtil.isMoon(entity, 2) && MoonUtil.inSunlight(entity);
      boolean weakened = ((MultiplierModifierComponent)entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)).hasMultiplier("sunlight_sensitivity");
      if (burning && !weakened) {
         BeyonderData.addModifier(entity, "sunlight_sensitivity", 0.95);
      } else if (!burning && weakened) {
         BeyonderData.removeModifier(entity, "sunlight_sensitivity");
      }
   }

   static void tickVampirismAbility(Level level, LivingEntity entity) {
      if (entity instanceof Player player && player.getFoodData().getExhaustionLevel() > 2.0F) {
         player.getFoodData().setExhaustion(player.getFoodData().getExhaustionLevel() * 0.5F);
      }
   }

   static void tickNightmareResistanceAbility(Level level, LivingEntity entity) {
   }

   static void tickInnerMoonAbility(Level level, LivingEntity entity) {
   }

   @SubscribeEvent
   public static void onServerAboutToStart(ServerAboutToStartEvent event) {
      if (!registered) {
         registered = true;
         WoundTickHandler.REGENERATION_SOURCES.add(MoonPassiveEvents::limbRegrowth);
      }
   }

   private static int limbRegrowth(ServerPlayer player) {
      return MoonUtil.isMoon(player, 4) && !RegenerationControlAbility.suppressed(player) && !HealingBlock.blocked(player) ? 3 : 0;
   }

   static void tickMoonLifeAbility(Level level, LivingEntity entity) {
      PhysicalEnhancementsAbility.reducedRegen.remove(entity.getUUID());
      if (entity.tickCount % 1200 < 5) {
         cleanseFilth(entity);
      }

      if (entity.tickCount % 40 < 5) {
         regrowLimb(entity);
      }

      MoonLifeBody.tickLife(entity);
   }

   private static void regrowLimb(LivingEntity entity) {
      if (entity instanceof ServerPlayer player && !RegenerationControlAbility.suppressed(player) && !HealingBlock.blocked(player)) {
         WoundData data = Wounds.get(player);
         WoundData.Injury lost = null;

         for (WoundData.Injury injury : data.injuries()) {
            if (injury.kind() == InjuryType.SEVERED) {
               lost = injury;
               break;
            }
         }

         if (lost != null) {
            WoundData.Injury target = lost;
            Wounds.update(player, d -> {
               d.injuries().remove(target);
               d.setHealth(target.part(), 0.6F);
            });
            player.serverLevel().sendParticles(MoonUtil.CRIMSON_DUST, player.getX(), player.getY(0.5), player.getZ(), 24, 0.35, 0.6, 0.35, 0.02);
         }
      }
   }

   static void tickEmbodimentOfYinAbility(Level level, LivingEntity entity) {
   }

   static void tickRadiantBeautyAbility(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || entity.tickCount % 10 != 0) return;
      if (entity instanceof Player p && p.isSpectator()) return;
      Vec3 eye = entity.getEyePosition();
      for (LivingEntity viewer : serverLevel.getEntitiesOfClass(
         LivingEntity.class, entity.getBoundingBox().inflate(16.0), v -> v != entity && v.isAlive()
      )) {
         if (!AbilityUtil.mayTarget(entity, viewer)) continue;
         Vec3 look = viewer.getLookAngle();
         Vec3 to = eye.subtract(viewer.getEyePosition());
         double dist = to.length();
         if (dist < 0.1 || look.dot(to.scale(1.0 / dist)) < 0.96 || !viewer.hasLineOfSight(entity)) continue;
         CharmStacks.gazeCharm(entity, viewer, 45);
      }
   }

   public static void cleanseFilth(LivingEntity entity) {
      List<Holder<MobEffect>> bad = List.of(
         MobEffects.POISON, MobEffects.WITHER, MobEffects.HUNGER, ModEffects.CORRODED, ModEffects.DISEASE, ModEffects.PLAGUE, ModEffects.MUTATED
      );
      boolean any = false;

      for (Holder<MobEffect> e : bad) {
         if (entity.hasEffect(e)) {
            entity.removeEffect(e);
            any = true;
         }
      }

      if (any && entity.level() instanceof ServerLevel level) {
         level.sendParticles(MoonUtil.CRIMSON_DUST, entity.getX(), entity.getY(0.5), entity.getZ(), 12, 0.3, 0.5, 0.3, 0.01);
      }
   }

   public static float weakPoint(LivingEntity target) {
      if (!MoonUtil.isMoon(target, 7)) {
         return 0.0F;
      } else {
         return MoonUtil.isMoon(target, 4) ? 0.4F : 0.2F;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onIncoming(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (!MoonUtil.isMoon(target)) return;
      boolean poison = event.getSource().is(DamageTypes.WITHER) || event.getSource().is(DamageTypes.MAGIC) && target.hasEffect(MobEffects.POISON);
      if (poison) {
         if (MoonUtil.isMoon(target, 4) && !event.getSource().is(DamageTypes.WITHER)) event.setCanceled(true);
         else event.setAmount(event.getAmount() * 0.5F);
         return;
      }

      if (event.getSource().getEntity() instanceof LivingEntity attacker && CullAbility.isActive(attacker)) {
         float bonus = weakPoint(target);
         if (bonus > 0.0F) event.setAmount(event.getAmount() * (1.0F + bonus));
         MoonState.endBlessing(target);
         return;
      }

      if (MoonState.isBlessed(target) && event.getAmount() >= target.getMaxHealth() * 0.3F && headHit(target, event.getSource())) {
         MoonState.endBlessing(target);
      }
   }

   private static boolean headHit(LivingEntity target, DamageSource source) {
      Entity direct = source.getDirectEntity();
      if (direct != null && direct != source.getEntity()) {
         return direct.getY() >= target.getEyeY() - 0.4;
      } else if (source.getEntity() instanceof LivingEntity attacker) {
         Vec3 eye = attacker.getEyePosition();
         Vec3 end = eye.add(attacker.getLookAngle().scale(6.0));
         return target.getBoundingBox().clip(eye, end).map(hit -> hit.y >= target.getEyeY() - 0.4).orElse(false);
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onCrit(CriticalHitEvent event) {
      if (!event.isCriticalHit() || !(event.getTarget() instanceof LivingEntity target)) return;
      if (!"wheel_of_fortune".equals(BeyonderData.getPathway(event.getEntity())) || !BeyonderData.isBeyonder(event.getEntity())) return;
      float bonus = weakPoint(target);
      if (bonus > 0.0F) event.setDamageMultiplier(event.getDamageMultiplier() * (1.0F + bonus));
      if (!target.level().isClientSide) MoonState.endBlessing(target);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDamagePost(Post event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && MoonUtil.isMoon(target, 7)) {
         Long expiry = PhysicalEnhancementsAbility.reducedRegen.get(target.getUUID());
         if (expiry != null) {
            if (MoonUtil.isMoon(target, 2)) {
               PhysicalEnhancementsAbility.reducedRegen.remove(target.getUUID());
            } else {
               long length = MoonUtil.isMoon(target, 4) ? 3000L : 6000L;
               PhysicalEnhancementsAbility.reducedRegen.put(target.getUUID(), Math.min(expiry, System.currentTimeMillis() + length));
            }
         }
      }
   }

   public static void onDraggedIntoNightmare(LivingEntity dreamer, LivingEntity moon) {
      if (MoonUtil.isMoon(moon, 5)) {
         AbilityUtil.sealSpecificTargetAbility(moon, dreamer, "nightmare_ability", "moon_nightmare_resistance", 900);
         MoonUtil.msg(moon, "lotm.moon.nightmare_resisted");
         MoonUtil.msg(dreamer, -7705936, "lotm.moon.nightmare_sealed");
      }
   }

   private static boolean potentSpiritVision(Player player) {
      String path = BeyonderData.getPathway(player);
      int seq = BeyonderData.getSequence(player);

      return switch (path) {
         case "moon", "fool", "wheel_of_fortune" -> BeyonderData.isBeyonder(player);
         case "mother" -> seq <= 8;
         default -> false;
      };
   }

   @SubscribeEvent
   public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
      if (!potentSpiritVision(player)) return;
      if (!(LOTMCraft.abilityHandler.getById("spirit_vision_ability") instanceof ToggleAbility vision) || !vision.isActiveForEntity(player)) return;
      LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F, true, true);
      if (target == null) return;
      List<String> ids = new ArrayList<>();
      List<Integer> levels = new ArrayList<>();
      for (MobEffectInstance instance : target.getActiveEffects()) {
         ids.add(((MobEffect)instance.getEffect().value()).getDescriptionId());
         levels.add(instance.getAmplifier() + 1);
         if (ids.size() >= 8) break;
      }

      PacketHandler.sendToPlayer(player, new SpiritConditionsPacket(target.getId(), ids, levels));
   }
}
