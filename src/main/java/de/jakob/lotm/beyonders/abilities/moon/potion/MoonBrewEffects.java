package de.jakob.lotm.beyonders.abilities.moon.potion;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.ChorusFruit;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.SpreadPlayersCommand;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.TeleportCommand;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonBrewEffects {
   private static final String BREWS = "lotm_moon_brews";
   private static final Set<String> SHROUDED_PATHS = Set.of("moon", "abyss", "chained", "death", "hanged_man");
   private static final Map<UUID, List<MobEffectInstance>> SUPPRESSED = new ConcurrentHashMap<>();
   private static final Map<UUID, List<BlockPos>> OIL_POINTS = new ConcurrentHashMap<>();
   private static final Set<UUID> RESTORING = ConcurrentHashMap.newKeySet();
   private static final ThreadLocal<Boolean> CONVERTING = ThreadLocal.withInitial(() -> false);

   private MoonBrewEffects() {
   }

   private static CompoundTag brews(LivingEntity e) {
      return e.getPersistentData().getCompound("lotm_moon_brews");
   }

   private static void setBrew(LivingEntity e, String key, int ticks, float value) {
      CompoundTag all = brews(e);
      CompoundTag t = new CompoundTag();
      t.putLong("until", e.level().getGameTime() + ticks);
      t.putFloat("value", value);
      all.put(key, t);
      e.getPersistentData().put("lotm_moon_brews", all);
   }

   public static boolean has(LivingEntity e, String key) {
      CompoundTag t = brews(e).getCompound(key);
      return !t.isEmpty() && t.getLong("until") > e.level().getGameTime();
   }

   private static float value(LivingEntity e, String key) {
      return has(e, key) ? brews(e).getCompound(key).getFloat("value") : 0.0F;
   }

   private static void setValue(LivingEntity e, String key, float value) {
      CompoundTag all = brews(e);
      CompoundTag t = all.getCompound(key);
      t.putFloat("value", value);
      all.put(key, t);
      e.getPersistentData().put("lotm_moon_brews", all);
   }

   private static void clear(LivingEntity e, String key) {
      CompoundTag all = brews(e);
      all.remove(key);
      e.getPersistentData().put("lotm_moon_brews", all);
   }

   private static int dur(int potency) {
      return 20 * (30 + (Math.max(1, potency) - 1) * 22);
   }

   private static int shortDur(int potency) {
      return 20 * (10 + (Math.max(1, potency) - 1) * 12);
   }

   public static void apply(ItemStack stack, LivingEntity drinker, LivingEntity thrower, float strength) {
      if (drinker.level() instanceof ServerLevel level) {
         CompoundTag var14 = MoonPotions.data(stack);
         int p = Math.max(1, var14.getInt("potency"));
         String var7 = var14.getString("type");
         switch (var7) {
            case "universal_remedy":
               for (Holder<MobEffect> e : List.of(ModEffects.DISEASE, ModEffects.PLAGUE, ModEffects.MENTAL_PLAGUE)) {
                  drinker.removeEffect(e);
               }

               if (Wounds.enabled(level)) {
                  Wounds.update(drinker, wx -> wx.diseases().clear());
               }

               setBrew(drinker, "remedy", 1200, 1.0F);
               break;
            case "healing_propagator":
               if (Wounds.enabled(level)) {
                  Set<InjuryType> bleeding = new HashSet<>();

                  for (InjuryType t : InjuryType.values()) {
                     if (t.bleeds && t != InjuryType.SEVERED) {
                        bleeding.add(t);
                     }
                  }

                  Wounds.treatTypes(drinker, bleeding, 1.0F);
                  Wounds.treat(drinker, 0.15F, 0.0F);
               }

               drinker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
               break;
            case "swimming_ointment":
               drinker.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 1800, 0));
               break;
            case "libido_booster":
               setBrew(drinker, "libido", 6000, 1.0F);
               level.sendParticles(ParticleTypes.HEART, drinker.getX(), drinker.getY(1.1), drinker.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
               break;
            case "performance_enhancer":
               drinker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 3600, 0));
               drinker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 0));
               drinker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600, 0));
               break;
            case "rage_inducer":
               if (RageHandler.hasRage(drinker)) {
                  RageHandler.add(drinker, 100.0F);
               } else {
                  setBrew(drinker, "rage", 1200, 1.0F);
               }
               break;
            case "night_eye_drops":
               drinker.removeEffect(MobEffects.DARKNESS);
               drinker.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 12000, 0));
               setBrew(drinker, "night_eye", 12000, 1.0F);
               break;
            case "symptoms_suppressor":
               List<MobEffectInstance> held = new ArrayList<>(SUPPRESSED.getOrDefault(drinker.getUUID(), List.of()));

               for (MobEffectInstance e : new ArrayList<>(drinker.getActiveEffects())) {
                  held.add(new MobEffectInstance(e));
                  drinker.removeEffect(e.getEffect());
               }

               SUPPRESSED.put(drinker.getUUID(), held);
               setBrew(drinker, "suppress", 1200, 1.0F);
               break;
            case "potent_poison":
               drinker.addEffect(new MobEffectInstance(MobEffects.POISON, (int)(300.0F * Math.max(0.3F, strength)), 2), thrower);
               drinker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0), thrower);
               break;
            case "mind_soothing":
               for (Holder<MobEffect> e : List.of(ModEffects.MENTAL_PLAGUE, ModEffects.FEAR, ModEffects.REVERSED_CONTROLS)) {
                  drinker.removeEffect(e);
               }

               if (Wounds.enabled(level)) {
                  Wounds.update(drinker, wx -> {
                     wx.mentalInjuries().clear();
                     wx.setMentalHealth(1.0F);
                  });
               }

               ((SanityComponent)drinker.getData(ModAttachments.SANITY_COMPONENT)).increaseSanityAndSync(0.25F, drinker);
               break;
            case "solar_water":
               drinker.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
               drinker.addEffect(new MobEffectInstance(ModEffects.PURIFICATION, 160, p - 1));
               drinker.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, thrower), (6.0F + 8.0F * p) * strength);
               level.sendParticles(ParticleTypes.END_ROD, drinker.getX(), drinker.getY(1.0), drinker.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
               break;
            case "shadow":
               drinker.addEffect(new MobEffectInstance(ModEffects.SHADOW_PHANTOM, dur(p), 0));
               break;
            case "dragons_breath":
               dragonsBreath(level, drinker, p);
               break;
            case "scent_masking":
               drinker.addEffect(new MobEffectInstance(ModEffects.SCENT_MASKING, dur(p), 0));
               break;
            case "cleansing":
               drinker.removeAllEffects();
               drinker.addEffect(new MobEffectInstance(ModEffects.PURIFICATION, 200, p - 1));
               if (BeyonderData.isBeyonder(drinker) && SHROUDED_PATHS.contains(BeyonderData.getPathway(drinker))) {
                  drinker.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION), 4.0F + 4.0F * p);
               }
               break;
            case "anti_dreaming":
               drinker.removeEffect(ModEffects.ASLEEP);
               drinker.addEffect(new MobEffectInstance(ModEffects.ANTI_DREAMING, dur(p), 0));
               break;
            case "mind_fortifying":
               drinker.addEffect(new MobEffectInstance(ModEffects.INCREASED_INTELLIGENCE, dur(p), 0));
               break;
            case "love":
               UUID owner = var14.hasUUID("owner") ? var14.getUUID("owner") : null;
               LivingEntity lover = owner == null ? null : find(level, owner);
               if (lover == null || lover == drinker) {
                  return;
               }

               int stacks = 1 + p;

               for (int i = 0; i < stacks; i++) {
                  CharmStacks.charm(lover, drinker, Math.min(BeyonderData.getSequence(lover), var14.getInt("owner_seq")), false, false);
               }
               break;
            case "invisibility_draught":
               drinker.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, dur(p), 0));
               setBrew(drinker, "invis", dur(p), 1.0F);
               break;
            case "astral_anchor":
               setBrew(drinker, "anchor", shortDur(p), 1.0F);
               break;
            case "lightning_rod":
               setBrew(drinker, "lightning", 1200, 2.0F + 2.0F * p);
               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, drinker.getX(), drinker.getY(0.6), drinker.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
               level.playSound(null, drinker.blockPosition(), (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.3F, 1.8F);
               break;
            case "sin_eater":
               setBrew(drinker, "sin_eater", 12000, 15.0F * p);
               break;
            case "pale_fire":
               setBrew(drinker, "pale_fire", dur(p), 1.0F);
               break;
            case "star_light":
               setBrew(drinker, "star_light", dur(p), 0.2F + 0.08F * p);
               break;
            case "artifact_suppressing":
               ItemStack off = drinker.getOffhandItem();
               if (off.getItem() instanceof SealedArtifactItem && off.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                  off.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
                  off.set(ModDataComponents.SEALED_UNTIL, level.getGameTime() + 1200L * p);
                  MoonUtil.msg(drinker, -2562817, "lotm.moon.brew.artifact_sealed", p);
               } else {
                  MoonUtil.msg(drinker, -6090721, "lotm.moon.brew.no_artifact");
               }
               break;
            case "growth_inductor":
               CorruptionComponent corruption = CorruptionManager.get(drinker);
               corruption.addTemporary("mother", 8.0F);
               CorruptionManager.sync(drinker);
               if (Wounds.enabled(level)) {
                  WoundData w = Wounds.get(drinker);

                  for (WoundData.Injury injury : w.injuries()) {
                     if (injury.kind() == InjuryType.SEVERED) {
                        Wounds.update(drinker, x -> {
                           x.injuries().remove(injury);
                           x.setHealth(injury.part(), 0.5F);
                        });
                        break;
                     }
                  }
               }

               level.sendParticles(ParticleTypes.HAPPY_VILLAGER, drinker.getX(), drinker.getY(0.6), drinker.getZ(), 14, 0.3, 0.5, 0.3, 0.02);
               break;
            case "entropic_aerosol":
               drinker.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, thrower), (5.0F + 5.0F * p) * strength);
               drinker.addEffect(new MobEffectInstance(ModEffects.CORRODED, 120, Math.max(0, p - 2)), thrower);
               break;
            case "barrier_oil":
               MoonUtil.msg(drinker, -2562817, "lotm.moon.brew.barrier_oil_hint");
               break;
            case "liquid_luck":
               if (has(drinker, "luck")) {
                  MoonUtil.msg(drinker, -2562817, "lotm.moon.brew.luck_spent");
                  return;
               }

               ((LuckComponent)drinker.getData(ModAttachments.LUCK_COMPONENT)).addLuck(100 * p);
               setBrew(drinker, "luck", 6000, 1.0F);
               level.sendParticles(ParticleTypes.WAX_ON, drinker.getX(), drinker.getY(1.0), drinker.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
         }
      }
   }

   public static void curseBottle(ServerLevel level, CompoundTag d, Vec3 at) {
      if (d.hasUUID("owner")) {
         LivingEntity target = find(level, d.getUUID("owner"));
         if (target != null && target.level() instanceof ServerLevel tl) {
            int var8 = Math.max(1, d.getInt("potency"));
            int ticks = 20 * (5 + (var8 - 1) * 4);
            MoonFx.send(tl, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.5F, 9059008, ticks, target);
            tl.playSound(null, target.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.2F, 0.5F);
            MoonUtil.msg(target, -6090721, "lotm.moon.brew.cursed");
            boolean[] lifted = new boolean[]{false};
            ServerScheduler.scheduleForDuration(0, 20, ticks, () -> {
               if (!lifted[0]) {
                  if (target.isAlive() && !target.hasEffect(ModEffects.PURIFICATION) && !SubstitutionHelper.substitutedWithin(target, 20)) {
                     target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6, false, false, true));
                     target.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 128, false, false, false));
                     target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 3, false, false, true));
                     target.invulnerableTime = 0;
                     target.hurt(ModDamageTypes.source(tl, ModDamageTypes.CURSE), 0.5F + 0.25F * var8);
                  } else {
                     lifted[0] = true;
                     target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                     target.removeEffect(MobEffects.JUMP);
                     target.removeEffect(MobEffects.DIG_SLOWDOWN);
                  }
               }
            }, tl);
         }
      }
   }

   private static void dragonsBreath(ServerLevel level, LivingEntity drinker, int p) {
      Vec3 eye = drinker.getEyePosition();
      Vec3 look = drinker.getLookAngle();
      double range = 6.0 + p * 1.5;

      for (int i = 0; i < 40; i++) {
         double d = level.random.nextDouble() * range;
         Vec3 spread = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).scale(d * 0.18);
         Vec3 pos = eye.add(look.scale(d)).add(spread);
         level.sendParticles(i % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.01);
      }

      level.playSound(null, drinker.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.6F);
      float damage = 4.0F + 4.0F * p;

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, drinker.getBoundingBox().inflate(range), ex -> ex != drinker && ex.isAlive())) {
         Vec3 to = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0).subtract(eye);
         double dist = to.length();
         if (!(dist > range) && !(dist < 0.01) && !(look.dot(to.scale(1.0 / dist)) < 0.8)) {
            e.hurt(ModDamageTypes.source(level, ModDamageTypes.FIRE, drinker), damage);
            e.igniteForSeconds(3 + p);
         }
      }
   }

   private static LivingEntity find(ServerLevel level, UUID id) {
      Player player = level.getServer().getPlayerList().getPlayer(id);
      if (player != null) {
         return player;
      } else {
         for (ServerLevel l : level.getServer().getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
               return living;
            }
         }

         return null;
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (!(event.getEntity() instanceof LivingEntity e) || e.level().isClientSide || e.tickCount % 20 != 0) {
         return;
      }
      if (e.getPersistentData().contains("lotm_moon_brews")) {
         if (has(e, "rage") && e instanceof Player p) {
            float max = BeyonderData.getMaxSpirituality(p);
            if (max > 0.0F) {
               if (BeyonderData.getSpirituality(p) >= max) {
                  ((SanityComponent)e.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.01F, e);
               } else {
                  BeyonderData.incrementSpirituality(p, max * 0.03F);
               }
            }
         }

         if (SUPPRESSED.containsKey(e.getUUID()) && !has(e, "suppress")) {
            List<MobEffectInstance> held = SUPPRESSED.remove(e.getUUID());
            RESTORING.add(e.getUUID());

            try {
               for (MobEffectInstance m : held) {
                  e.addEffect(m);
               }
            } finally {
               RESTORING.remove(e.getUUID());
            }
         }

         if (has(e, "absorbent") && e instanceof ServerPlayer player && e.tickCount % 400 == 0) {
            float left = value(e, "absorbent");
            if (left >= 1.0F) {
               for (String path : BeyonderData.pathways) {
                  CorruptionTier tier = CorruptionManager.get(player).getTier(path);
                  if (tier != null && tier != CorruptionTier.NONE && tier.level() <= CorruptionTier.NORMAL.level()) {
                     CorruptionManager.reduceTier(player, path);
                     setValue(e, "absorbent", left - 1.0F);
                     break;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onApplicable(Applicable event) {
      LivingEntity e = event.getEntity();
      MobEffectInstance inst = event.getEffectInstance();
      if (inst != null && !e.level().isClientSide && e.getPersistentData().contains("lotm_moon_brews")) {
         Holder<MobEffect> effect = inst.getEffect();
         boolean deny = has(e, "remedy") && (effect.equals(ModEffects.DISEASE) || effect.equals(ModEffects.PLAGUE) || effect.equals(ModEffects.MENTAL_PLAGUE))
            || has(e, "night_eye") && effect.equals(MobEffects.DARKNESS);
         if (!deny && has(e, "suppress") && !RESTORING.contains(e.getUUID())) {
            SUPPRESSED.computeIfAbsent(e.getUUID(), k -> new ArrayList<>()).add(new MobEffectInstance(inst));
            deny = true;
         }

         if (deny) {
            event.setResult(Result.DO_NOT_APPLY);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onIncoming(LivingIncomingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim.level().isClientSide) {
         return;
      }
      DamageSource source = event.getSource();
      if (source.is(ModDamageTypes.CURSE) && has(victim, "sin_eater")) {
         float pool = value(victim, "sin_eater");
         float blocked = Math.min(pool, event.getAmount());
         setValue(victim, "sin_eater", pool - blocked);
         event.setAmount(event.getAmount() - blocked);
         if (pool - blocked <= 0.0F) {
            clear(victim, "sin_eater");
         }
      }

      if (has(victim, "star_light") && (source.is(ModDamageTypes.MIND_BASED) || source.is(ModDamageTypes.INFORMATION_DESTRUCTION))) {
         event.setAmount(event.getAmount() * (1.0F - value(victim, "star_light")));
      }

      if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
         return;
      }
      if (has(attacker, "pale_fire") && !CONVERTING.get() && !source.is(ModDamageTypes.SOUL_BASED)) {
         float amount = event.getAmount();
         event.setCanceled(true);
         CONVERTING.set(true);

         try {
            victim.invulnerableTime = 0;
            victim.hurt(ModDamageTypes.source(victim.level(), ModDamageTypes.SOUL_BASED, attacker), amount);
         } finally {
            CONVERTING.set(false);
         }
         return;
      }
      if (has(attacker, "lightning") && !source.is(ModDamageTypes.LIGHTNING)) {
         float extra = value(attacker, "lightning");
         ServerLevel level = (ServerLevel)victim.level();
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 12, 0.3, 0.4, 0.3, 0.3);
         ServerScheduler.scheduleDelayed(1, () -> {
            if (victim.isAlive()) {
               victim.invulnerableTime = 0;
               victim.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, attacker), extra);
            }
         }, level);
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      breakInvisibility(event.getEntity());
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      breakInvisibility(event.getEntity());
   }

   private static void breakInvisibility(LivingEntity e) {
      if (!e.level().isClientSide && has(e, "invis")) {
         clear(e, "invis");
         e.removeEffect(MobEffects.INVISIBILITY);
      }
   }

   @SubscribeEvent
   public static void onKnockback(LivingKnockBackEvent event) {
      if (!event.getEntity().level().isClientSide && has(event.getEntity(), "anchor")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTeleport(EntityTeleportEvent event) {
      if (event instanceof TeleportCommand || event instanceof SpreadPlayersCommand || event instanceof EnderPearl || event instanceof ChorusFruit) {
         return;
      }
      if (event.getEntity() instanceof LivingEntity e && !e.level().isClientSide && has(e, "anchor")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onUseItem(RightClickItem event) {
      ItemStack stack = event.getItemStack();
      Player player = event.getEntity();
      if (!player.level().isClientSide && stack.is(Items.SPONGE) && "corruption_absorbent".equals(MoonPotions.type(stack))) {
         int p = Math.max(1, MoonPotions.data(stack).getInt("potency"));
         setBrew(player, "absorbent", 400 * p + 20, p);
         if (!player.getAbilities().instabuild) {
            stack.shrink(1);
         }

         player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 0.6F);
         MoonUtil.msg(player, -2562817, "lotm.moon.brew.absorbent");
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onUseBlock(RightClickBlock event) {
      ItemStack stack = event.getItemStack();
      Player player = event.getEntity();
      if (stack.is(Items.POTION) && "barrier_oil".equals(MoonPotions.type(stack))) {
         event.setCanceled(true);
         if (!player.level().isClientSide) {
            List<BlockPos> points = OIL_POINTS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
            BlockPos pos = event.getPos().above();
            points.add(pos);
            ServerLevel level = (ServerLevel)player.level();
            level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 10, 0.2, 0.05, 0.2, 0.01);
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (points.size() < 4) {
               MoonUtil.msg(player, -2562817, "lotm.moon.brew.barrier_point", points.size());
            } else {
               OIL_POINTS.remove(player.getUUID());
               int p = Math.max(1, MoonPotions.data(stack).getInt("potency"));
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               barrier(level, player, points, dur(p));
            }
         }
      }
   }

   private static void barrier(ServerLevel level, Player owner, List<BlockPos> points, int ticks) {
      int minX = Integer.MAX_VALUE;
      int minZ = Integer.MAX_VALUE;
      int maxX = Integer.MIN_VALUE;
      int maxZ = Integer.MIN_VALUE;
      int minY = Integer.MAX_VALUE;

      for (BlockPos b : points) {
         minX = Math.min(minX, b.getX());
         maxX = Math.max(maxX, b.getX());
         minZ = Math.min(minZ, b.getZ());
         maxZ = Math.max(maxZ, b.getZ());
         minY = Math.min(minY, b.getY());
      }

      AABB box = new AABB(minX, minY - 1, minZ, maxX + 1, minY + 4, maxZ + 1);
      Set<UUID> allowed = new HashSet<>();
      allowed.add(owner.getUUID());

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
         allowed.add(e.getUUID());
      }

      MoonUtil.msg(owner, -2562817, "lotm.moon.brew.barrier_formed");
      level.playSound(null, owner.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
      ServerScheduler.scheduleForDuration(0, 2, ticks, () -> {
         for (LivingEntity ex : level.getEntitiesOfClass(LivingEntity.class, box.inflate(1.0))) {
            if (!allowed.contains(ex.getUUID())) {
               Vec3 c = box.getCenter();
               Vec3 out = ex.position().subtract(c.x, ex.getY(), c.z);
               Vec3 push = out.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
               ex.setDeltaMovement(push.x * 0.6, 0.1, push.z * 0.6);
               ex.hurtMarked = true;
            }
         }

         if (level.getGameTime() % 10L == 0L) {
            for (BlockPos b : points) {
               for (int y = 0; y < 4; y++) {
                  level.sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, b.getY() + y, b.getZ() + 0.5, 1, 0.05, 0.3, 0.05, 0.0);
               }
            }

            double x0 = box.minX;
            double x1 = box.maxX;
            double z0 = box.minZ;
            double z1 = box.maxZ;
            double y = box.minY + 1.5;

            for (int i = 0; i < 12; i++) {
               double t = level.random.nextDouble();
               switch (level.random.nextInt(4)) {
                  case 0:
                     level.sendParticles(ParticleTypes.WAX_ON, x0 + (x1 - x0) * t, y + level.random.nextDouble() * 2.0, z0, 1, 0.0, 0.0, 0.0, 0.0);
                     break;
                  case 1:
                     level.sendParticles(ParticleTypes.WAX_ON, x0 + (x1 - x0) * t, y + level.random.nextDouble() * 2.0, z1, 1, 0.0, 0.0, 0.0, 0.0);
                     break;
                  case 2:
                     level.sendParticles(ParticleTypes.WAX_ON, x0, y + level.random.nextDouble() * 2.0, z0 + (z1 - z0) * t, 1, 0.0, 0.0, 0.0, 0.0);
                     break;
                  default:
                     level.sendParticles(ParticleTypes.WAX_ON, x1, y + level.random.nextDouble() * 2.0, z0 + (z1 - z0) * t, 1, 0.0, 0.0, 0.0, 0.0);
               }
            }
         }
      }, level);
   }
}
