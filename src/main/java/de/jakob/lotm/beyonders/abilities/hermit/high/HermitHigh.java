package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.hermit.HermitControl;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.events.HonorificNamesEventHandler;
import de.jakob.lotm.item.custom.hermit.CardOfBlasphemyItem;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class HermitHigh {
   private static final Map<HermitHigh.State, Map<UUID, Long>> STATES = new EnumMap<>(HermitHigh.State.class);
   private static final Random RANDOM = new Random();
   public static final Map<UUID, UUID> HIDDEN;
   public static final Map<UUID, Entity> DECOYS;
   private static final Map<UUID, Long> BLESSED;
   public static final Map<UUID, UUID> LAST_PRAYER;
   private static final Map<UUID, Integer> TORN;
   private static final Map<UUID, Float> TEAR_DAMAGE;
   private static final Map<UUID, Long> ASSIMILATED;
   private static final Map<UUID, List<String>> TORN_ABILITIES;
   private static final Map<UUID, Vec3> LAST_POS;
   public static final Map<UUID, Long> INFORMATIZED;
   private static final Map<UUID, Long> GIFTED;

   private HermitHigh() {
   }

   public static void set(LivingEntity e, HermitHigh.State state, int ticks) {
      STATES.get(state).put(e.getUUID(), e.level().getGameTime() + ticks);
   }

   public static void clear(LivingEntity e, HermitHigh.State state) {
      STATES.get(state).remove(e.getUUID());
   }

   public static boolean has(LivingEntity e, HermitHigh.State state) {
      if (e == null) {
         return false;
      } else {
         Long until = STATES.get(state).get(e.getUUID());
         if (until == null) {
            return false;
         } else if (e.level().getGameTime() >= until) {
            STATES.get(state).remove(e.getUUID());
            return false;
         } else {
            return true;
         }
      }
   }

   public static long day(Level level) {
      return level.getDayTime() / 24000L;
   }

   public static float reenactmentPower(LivingEntity caster, Reenactment r) {
      float power = 1.0F;
      if (HermitUtil.isHermit(caster)) {
         int seq = HermitUtil.sequence(caster);
         power += Math.min(HermitUtil.data(caster).knowledge(), HermitUtil.knowledgeCap(seq)) / 1000.0F;
         if (seq <= 3) {
            power *= 1.25F;
         }
      }

      if (caster.level() instanceof ServerLevel level) {
         power *= HermitWorldData.get(level.getServer()).exclusivity(r.id);
      }

      if (inKingdom(caster)) {
         power *= 2.0F;
      }

      return power;
   }

   public static List<HermitFieldEntity> fields(Level level, int kind) {
      List<HermitFieldEntity> out = new ArrayList<>();

      for (HermitFieldEntity f : HermitFieldEntity.LIVE) {
         if (f.kind() == kind && f.level() == level && f.isAlive()) {
            out.add(f);
         }
      }

      return out;
   }

   public static HermitFieldEntity fieldAt(Level level, int kind, Vec3 pos) {
      for (HermitFieldEntity f : HermitFieldEntity.LIVE) {
         if (f.kind() == kind && f.level() == level && f.isAlive() && f.inside(pos)) {
            return f;
         }
      }

      return null;
   }

   public static boolean inKingdom(LivingEntity e) {
      HermitFieldEntity k = fieldAt(e.level(), 14, e.position());
      return k != null && k.ownerId() == e.getId();
   }

   private static boolean pillarLocked(LivingEntity e, Vec3 pos) {
      for (HermitFieldEntity f : HermitFieldEntity.LIVE) {
         if (f.kind() == 24 && f.level() == e.level() && f.isAlive()) {
            double dx = pos.x - f.getX();
            double dz = pos.z - f.getZ();
            if (dx * dx + dz * dz <= f.radius() * f.radius() && pos.y >= f.getY() - 2.0 && pos.y <= f.getY() + 20.0) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean peachSplits(Level level, Vec3 a, Vec3 b) {
      for (HermitFieldEntity f : HermitFieldEntity.LIVE) {
         if (f.kind() == 1 && f.level() == level && f.isAlive() && f.inside(a) != f.inside(b)) {
            return true;
         }
      }

      return false;
   }

   public static boolean undivinable(LivingEntity seeker, LivingEntity target) {
      if (target == null) {
         return false;
      } else if (!has(target, HermitHigh.State.SNOW_WHITE)
         && !has(target, HermitHigh.State.AVATAR)
         && !has(target, HermitHigh.State.FALSE_SELF)
         && !has(target, HermitHigh.State.VANISHED)) {
         if (HIDDEN.containsKey(target.getUUID())) {
            UUID by = HIDDEN.get(target.getUUID());
            return seeker == null || !seeker.getUUID().equals(by);
         } else {
            return target instanceof Player p && CardOfBlasphemyItem.carriesCard(p)
               ? true
               : HidingAbility.areaHidden(target) && (seeker == null || !HidingAbility.areaHidden(seeker));
         }
      } else {
         return true;
      }
   }

   public static boolean hiddenFromSight(LivingEntity viewer, LivingEntity target) {
      if (target == null) {
         return false;
      } else if (!HIDDEN.containsKey(target.getUUID()) || viewer != null && viewer.getUUID().equals(HIDDEN.get(target.getUUID()))) {
         if (has(target, HermitHigh.State.AVATAR) || has(target, HermitHigh.State.VANISHED)) {
            return true;
         } else if (!HidingAbility.areaHidden(target) || viewer != null && HidingAbility.areaHidden(viewer)) {
            return !has(target, HermitHigh.State.HADES) ? false : viewer == null || BeyonderData.getSequence(viewer) > 4 || !HermitUtil.isHermit(viewer);
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static int divinationBonus(LivingEntity seeker) {
      return has(seeker, HermitHigh.State.SNOW_WHITE) ? 1 : 0;
   }

   public static boolean spiritWorldLibrary(LivingEntity seeker, LivingEntity target) {
      return HermitUtil.atLeast(seeker, 1) && (target == null || BeyonderData.getSequence(target) > 1);
   }

   public static int contestSequence(LivingEntity e) {
      int seq = BeyonderData.getSequence(e);
      return has(e, HermitHigh.State.RAISED) && BeyonderData.isBeyonder(e) ? seq - 1 : seq;
   }

   public static boolean blessed(LivingEntity caster) {
      Long until = BLESSED.get(caster.getUUID());
      return until != null && caster.level().getGameTime() < until;
   }

   public static boolean informatized(LivingEntity e) {
      return e != null && INFORMATIZED.containsKey(e.getUUID());
   }

   public static void stun(LivingEntity caster, LivingEntity target, int ticks, int nauseaTicks) {
      HermitControl.hold(caster, target, HermitControl.Kind.PARALYSIS, ticks, 0.0F);
      AbilityUtil.sealAllTargetAbilities(caster, target, "knowledge_flood", ticks);
      target.addEffect(new MobEffectInstance(ModEffects.KNOWLEDGE_FLOOD, ticks, 0, false, true, true));
      if (nauseaTicks > 0) {
         target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, nauseaTicks, 0, false, false, true));
      }

      if (target.level() instanceof ServerLevel level) {
         FxHandler.playOnBody(level, "hermit_knowledge_flood", target);
      }
   }

   public static void retaliate(LivingEntity caster, Reenactment r) {
      if (caster instanceof ServerPlayer player) {
         CorruptionManager.applyCorruption(player, new HermitPryingSource("hermit", Math.max(0, HermitUtil.sequence(player) - 2), 8.0F), false);
         ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.12F, player);
         if (r == Reenactment.FEAST_OF_BETRAYAL) {
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
         }

         player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
         player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.5F);
         player.displayClientMessage(
            Component.translatable("lotm.hermit.retaliation", new Object[]{Component.translatable(r.key())})
               .withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC}),
            false
         );
      }
   }

   private static void tear(LivingEntity victim) {
      List<Ability> abilities = new ArrayList<>(LOTMCraft.abilityHandler.getAllAbilitiesForEntity(victim));
      abilities.removeIf(a -> a instanceof InformatizationAbility);
      if (!abilities.isEmpty()) {
         Ability lost = abilities.get(RANDOM.nextInt(abilities.size()));
         TORN_ABILITIES.computeIfAbsent(victim.getUUID(), k -> new ArrayList<>()).add(lost.getId());
         HermitUtil.warn(victim, "lotm.hermit.torn", lost.getName());
      }
   }

   public static void reform(LivingEntity e) {
      INFORMATIZED.remove(e.getUUID());
      TORN.remove(e.getUUID());
      TEAR_DAMAGE.remove(e.getUUID());
      List<String> torn = TORN_ABILITIES.remove(e.getUUID());
      if (torn != null) {
         for (String id : torn) {
            AbilityUtil.sealSpecificTargetAbility(e, e, id, "torn_information", 1200);
         }
      }
   }

   public static void informatize(LivingEntity e) {
      INFORMATIZED.put(e.getUUID(), e.level().getGameTime());
      TORN.put(e.getUUID(), 0);
      TEAR_DAMAGE.put(e.getUUID(), 0.0F);
   }

   private static boolean piercesInformation(DamageSource source) {
      if (source.is(ModDamageTypes.INFORMATION_DESTRUCTION)) {
         return true;
      } else if (!source.is(DamageTypes.FELL_OUT_OF_WORLD) && !source.is(DamageTypes.GENERIC_KILL)) {
         if (source.getEntity() instanceof LivingEntity living && BeyonderData.isBeyonder(living)) {
            String pathway = BeyonderData.getPathway(living);
            if ("tyrant".equals(pathway) && source.is(ModDamageTypes.LIGHTNING) && BeyonderData.getSequence(living) <= 2) {
               return true;
            }

            if ("error".equals(pathway) && BeyonderData.getSequence(living) <= 3) {
               return true;
            }

            if ("paragon".equals(pathway) && BeyonderData.getSequence(living) <= 1) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (target.level().isClientSide) {
         return;
      }

      DamageSource source = event.getSource();
      Entity attacker = source.getEntity();
      if (ClairvoyanceAbility.dodges(target, source)) {
         event.setCanceled(true);
         return;
      }

      if (attacker instanceof LivingEntity a) {
         if (has(a, HermitHigh.State.MERMAID)) {
            Reenactments.endMermaid(a);
         }

         if (peachSplits(target.level(), a.position(), target.position())) {
            event.setCanceled(true);
            return;
         }

         if (has(a, HermitHigh.State.AMBUSH)) {
            clear(a, HermitHigh.State.AMBUSH);
            event.setAmount(event.getAmount() * 1.5F);
            if (a.level() instanceof ServerLevel level) {
               FxHandler.playOnBody(level, "hermit_focus", target);
            }
         }

         if (a instanceof Player p) {
            String card = CardOfBlasphemyItem.heldPathway(p);
            if (card != null && card.equals(BeyonderData.getPathway(p))) {
               event.setAmount(event.getAmount() * 1.2F);
            }
         }

         if (BeyonderData.isBeyonder(a) && "error".equals(BeyonderData.getPathway(a)) && HermitUtil.isHermit(target)) {
            int stacks = HermitUtil.data(target).entropy();
            if (stacks > 0) {
               event.setAmount(event.getAmount() * (1.0F + 0.1F * stacks));
            }
         }
      }

      if (has(target, HermitHigh.State.VANISHED) || has(target, HermitHigh.State.AVATAR)) {
         event.setCanceled(true);
         return;
      }

      if (has(target, HermitHigh.State.GHOST)) {
         clear(target, HermitHigh.State.GHOST);
         event.setCanceled(true);
         if (target.level() instanceof ServerLevel level) {
            FxHandler.playOnBody(level, "hermit_fade", target);
         }

         HermitUtil.message(target, "lotm.hermit.reenactment.ghost_passed");
         return;
      }

      if (has(target, HermitHigh.State.LUCK) && RANDOM.nextFloat() < 0.75F) {
         event.setCanceled(true);
         if (target.level() instanceof ServerLevel level) {
            FxHandler.playOnBody(level, "hermit_sigil_green", target);
         }

         if (attacker instanceof LivingEntity a && target.level() instanceof ServerLevel level && RANDOM.nextFloat() < 0.35F) {
            for (LivingEntity other : AbilityUtil.getNearbyEntities(target, level, target.position(), 8.0)) {
               if (other != a && AbilityUtil.mayDamage(target, other)) {
                  other.hurt(target.damageSources().magic(), event.getAmount() * 0.5F);
                  break;
               }
            }
         }
         return;
      }

      if (has(target, HermitHigh.State.CINDERELLA)) {
         Reenactments.endCinderella(target);
      }

      if (informatized(target) && !piercesInformation(source)) {
         UUID id = target.getUUID();
         boolean ability = source.getDirectEntity() instanceof Projectile
            || attacker != null && source.getDirectEntity() != attacker
            || !source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK);
         long now = target.level().getGameTime();
         if (ability && now - ASSIMILATED.getOrDefault(id, -10000L) >= 600L) {
            ASSIMILATED.put(id, now);
            event.setCanceled(true);
            HermitUtil.addKnowledge(target, 20);
            BeyonderData.incrementSpirituality(
               target, BeyonderData.getMaxSpirituality(BeyonderData.getPathway(target), BeyonderData.getSequence(target)) * 0.1F
            );
            if (target.level() instanceof ServerLevel level) {
               FxHandler.playOnBody(level, "hermit_knowledge_settle", target);
            }

            HermitUtil.message(target, "lotm.hermit.assimilated");
         } else {
            float acc = TEAR_DAMAGE.merge(id, event.getAmount(), Float::sum);
            int pieces = (int)(acc / 20.0F);
            int before = TORN.getOrDefault(id, 0);

            for (int i = before; i < pieces; i++) {
               tear(target);
            }

            TORN.put(id, pieces);
            if (pieces > 5) {
               event.setAmount(target.getHealth() + target.getAbsorptionAmount() + 1000.0F);
            } else {
               event.setCanceled(true);
            }
         }
         return;
      }

      if (has(target, HermitHigh.State.PASSAGE)) {
         return;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (dead.level() instanceof ServerLevel level) {
         if (HermitUtil.atLeast(dead, 2) && hiddenRevival(level, dead)) {
            event.setCanceled(true);
         } else if (HermitUtil.atLeast(dead, 0) && dead instanceof ServerPlayer player && BackupAbility.revive(level, player, event.getSource())) {
            event.setCanceled(true);
         } else {
            if (informatized(dead)) {
               reform(dead);
            }

            if (dead instanceof ServerPlayer player && BeyonderData.isBeyonder(player)) {
               int seq = BeyonderData.getSequence(player);
               if (HermitUtil.atLeast(player, 0)) {
                  IndoctrinationAbility.deathScream(level, player);
               }

               if (seq <= 2) {
                  for (ServerPlayer emperor : level.getServer().getPlayerList().getPlayers()) {
                     if (emperor != player && HermitUtil.atLeast(emperor, 1)) {
                        emperor.displayClientMessage(
                           Component.translatable(
                                 "lotm.hermit.death_sense", new Object[]{Component.translatable("lotm.pathway." + BeyonderData.getPathway(player)), seq}
                              )
                              .withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC}),
                           false
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean hiddenRevival(ServerLevel level, LivingEntity dead) {
      HermitComponent data = HermitUtil.data(dead);
      if (!data.knows(Reenactment.HIDDEN_REVIVAL.id)) {
         return false;
      } else {
         long day = day(level);
         if (data.hiddenRevivalDay() == day + 1L) {
            return false;
         } else {
            data.setHiddenRevivalDay(day + 1L);
            HermitUtil.sync(dead);
            dead.setHealth(Math.max(1.0F, dead.getMaxHealth() * 0.5F));
            dead.removeAllEffects();
            set(dead, HermitHigh.State.VANISHED, 100);
            dead.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false));
            PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, dead.getId(), 100));
            FxHandler.play(level, "hermit_fade", dead.position(), 1.5);
            level.playSound(null, dead.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.5F, 0.5F);
            HermitUtil.message(dead, "lotm.hermit.hidden_revival");
            ServerScheduler.scheduleDelayed(100, () -> {
               if (dead.isAlive()) {
                  Vec3 spot = hiddenSpot(level, dead.position(), 32);
                  dead.teleportTo(spot.x, spot.y, spot.z);
                  FxHandler.play(level, "hermit_summon", spot, 1.0);
               }
            }, level);
            HermitUtil.act(dead, "use_reenactment");
            return true;
         }
      }
   }

   public static Vec3 hiddenSpot(ServerLevel level, Vec3 around, int radius) {
      Vec3 best = around;

      for (int attempt = 0; attempt < 24; attempt++) {
         int x = (int)around.x + RANDOM.nextInt(radius * 2 + 1) - radius;
         int z = (int)around.z + RANDOM.nextInt(radius * 2 + 1) - radius;

         for (int dy = 6; dy >= -10; dy--) {
            BlockPos pos = BlockPos.containing(x, around.y + dy, z);
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isSolid()) {
               Vec3 v = Vec3.atBottomCenterOf(pos);
               if (!level.canSeeSky(pos)) {
                  return v;
               }

               best = v;
               break;
            }
         }
      }

      return best;
   }

   @SubscribeEvent
   public static void onTeleport(EntityTeleportEvent event) {
      if (!(event.getEntity() instanceof LivingEntity e) || e.level().isClientSide) {
         return;
      }

      Vec3 from = e.position();
      Vec3 to = new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ());
      if (pillarLocked(e, from) && !pillarLocked(e, to)) {
         event.setCanceled(true);
         HermitUtil.warn(e, "lotm.hermit.pillar_lock");
         return;
      }

      if (peachSplits(e.level(), from, to) && !has(e, HermitHigh.State.PASSAGE)) {
         event.setCanceled(true);
         HermitUtil.warn(e, "lotm.hermit.peach_blocked");
      }
   }

   @SubscribeEvent
   public static void onEntityTick(Post event) {
      if (event.getEntity() instanceof LivingEntity e && !e.level().isClientSide) {
         boolean near = false;

         for (HermitFieldEntity f : HermitFieldEntity.LIVE) {
            int k = f.kind();
            if ((k == 24 || k == 1) && f.level() == e.level() && f.distanceToSqr(e) < (f.radius() + 24.0F) * (f.radius() + 24.0F)) {
               near = true;
               break;
            }
         }

         if (!near) {
            LAST_POS.remove(e.getUUID());
         } else {
            Vec3 last = LAST_POS.get(e.getUUID());
            Vec3 now = e.position();
            if (last != null && !has(e, HermitHigh.State.PASSAGE)) {
               boolean jumped = last.distanceToSqr(now) > 9.0;
               boolean crossedPeach = peachSplits(e.level(), last, now);
               boolean leftPillar = jumped && pillarLocked(e, last) && !pillarLocked(e, now);
               if (crossedPeach || leftPillar) {
                  e.teleportTo(last.x, last.y, last.z);
                  Vec3 push = last.subtract(now);
                  if (push.lengthSqr() > 1.0E-4 && !jumped) {
                     e.setDeltaMovement(push.normalize().scale(0.4));
                  }

                  e.hurtMarked = true;
                  return;
               }
            }

            LAST_POS.put(e.getUUID(), now);
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity user = event.getEntity();
      if (user != null && !user.level().isClientSide) {
         HermitFieldEntity zero = fieldAt(user.level(), 23, user.position());
         if (zero != null && zero.ownerId() != user.getId()) {
            event.setCanceled(true);
            HermitUtil.warn(user, "lotm.hermit.numerology.chaos_failed");
         } else if (HermitControl.isHeld(user, HermitControl.Kind.PARALYSIS) && user.hasEffect(ModEffects.KNOWLEDGE_FLOOD)) {
            event.setCanceled(true);
         } else {
            HermitFieldEntity chess = fieldAt(user.level(), 0, user.position());
            if (chess != null && chess.ownerId() != user.getId()) {
               Ability ability = event.getAbility();
               ServerScheduler.scheduleDelayed(1, () -> {
                  AbilityCooldownComponent cd = (AbilityCooldownComponent)user.getData(ModAttachments.COOLDOWN_COMPONENT);
                  int left = cd.getRemainingCooldown(ability.getId());
                  if (left > 0) {
                     cd.setCooldown(ability.getId(), left * 2);
                     AbilityCooldownComponent.syncToClient(user);
                  }
               }, (ServerLevel)user.level());
            }

            if (has(user, HermitHigh.State.MERMAID)) {
               Reenactments.endMermaid(user);
            }

            if (!has(user, HermitHigh.State.AMBUSH)) {
               ClairvoyanceAbility.counterProphecy(user, event.getAbility());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChangeTarget(LivingChangeTargetEvent event) {
      LivingEntity next = event.getNewAboutToBeSetTarget();
      if (next != null && !event.getEntity().level().isClientSide) {
         if (has(next, HermitHigh.State.HADES)
            || has(next, HermitHigh.State.AVATAR)
            || has(next, HermitHigh.State.VANISHED)
            || has(next, HermitHigh.State.FALSE_SELF)
            || HIDDEN.containsKey(next.getUUID())) {
            Entity decoy = DECOYS.get(next.getUUID());
            event.setNewAboutToBeSetTarget(decoy instanceof LivingEntity d && d.isAlive() ? d : null);
         }

         ForgedThreadsAbility.onRetarget(event);
      }
   }

   @SubscribeEvent
   public static void onEffectApplicable(Applicable event) {
      LivingEntity e = event.getEntity();
      if (e.level().isClientSide || event.getEffectInstance() == null) {
         return;
      }
      if (((MobEffect)event.getEffectInstance().getEffect().value()).getCategory() != MobEffectCategory.HARMFUL) {
         return;
      }
      if (has(e, HermitHigh.State.LUCK) && RANDOM.nextFloat() < 0.75F) {
         event.setResult(Result.DO_NOT_APPLY);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onChat(ServerChatEvent event) {
      ServerPlayer sender = event.getPlayer();
      UUID targetId = HonorificNamesEventHandler.isInTransferring.get(sender.getUUID());
      if (targetId != null) {
         ServerPlayer target = sender.server.getPlayerList().getPlayer(targetId);
         if (target != null) {
            LAST_PRAYER.put(targetId, sender.getUUID());
            if (BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) <= 1) {
               BLESSED.put(sender.getUUID(), sender.level().getGameTime() + 36000L);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
         return;
      }
      if (!HermitUtil.atLeast(player, 4)) {
         return;
      }

      ClairvoyanceAbility.foresightTick(player);
      HermitComponent data = HermitUtil.data(player);
      int seq = HermitUtil.sequence(player);
      boolean changed = false;

      for (Reenactment r : Reenactment.values()) {
         if (r.source != Reenactment.Source.FAIRY && seq <= r.minSequence && !data.knows(r.id) && data.knowledge() >= r.knowledge) {
            learn(player, r);
            changed = true;
         }
      }

      long now = player.level().getGameTime();
      if (data.entropy() > 0 && System.currentTimeMillis() >= data.entropyDecay()) {
         data.setEntropy(data.entropy() - 1);
         data.setEntropyDecay(System.currentTimeMillis() + 86400000L);
         BackupAbility.applyEntropy(player);
         changed = true;
      }

      if (changed) {
         HermitUtil.sync(player);
      }

      CosmosSight.tick(player, now);
   }

   public static boolean learn(ServerPlayer player, Reenactment r) {
      HermitComponent data = HermitUtil.data(player);
      if (!data.reenactments().add(r.id)) {
         return false;
      } else {
         HermitWorldData.get(player.server).addKnower(r.id, player.getUUID());
         HermitUtil.sync(player);
         HermitUtil.act(player, "learn_reenactment");
         player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
         player.displayClientMessage(
            Component.translatable("lotm.hermit.reenactment.learned", new Object[]{Component.translatable(r.key())}).withColor(16770984), false
         );
         return true;
      }
   }

   public static void forget(UUID id) {
      for (Map<UUID, Long> m : STATES.values()) {
         m.remove(id);
      }

      LAST_POS.remove(id);
      INFORMATIZED.remove(id);
      TORN.remove(id);
      TEAR_DAMAGE.remove(id);
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      forget(event.getEntity().getUUID());
   }

   static List<ItemStack> gear(LivingEntity e) {
      List<ItemStack> out = new ArrayList<>();

      for (EquipmentSlot slot : EquipmentSlot.values()) {
         ItemStack s = e.getItemBySlot(slot);
         if (!s.isEmpty()) {
            out.add(s);
         }
      }

      return out;
   }

   static boolean isMob(LivingEntity e) {
      return e instanceof Mob && !(e instanceof Player);
   }

   static {
      for (HermitHigh.State s : HermitHigh.State.values()) {
         STATES.put(s, new ConcurrentHashMap<>());
      }

      HIDDEN = new ConcurrentHashMap<>();
      DECOYS = new ConcurrentHashMap<>();
      BLESSED = new ConcurrentHashMap<>();
      LAST_PRAYER = new ConcurrentHashMap<>();
      TORN = new ConcurrentHashMap<>();
      TEAR_DAMAGE = new ConcurrentHashMap<>();
      ASSIMILATED = new ConcurrentHashMap<>();
      TORN_ABILITIES = new ConcurrentHashMap<>();
      LAST_POS = new ConcurrentHashMap<>();
      INFORMATIZED = new ConcurrentHashMap<>();
      GIFTED = new ConcurrentHashMap<>();
   }

   public static enum State {
      GHOST,
      LUCK,
      SNOW_WHITE,
      MERMAID,
      HADES,
      AMBUSH,
      SAFE_FORM,
      CINDERELLA,
      VANISHED,
      RAISED,
      AVATAR,
      PASSAGE,
      FALSE_SELF,
      FORGED,
      PINNED;
   }
}
