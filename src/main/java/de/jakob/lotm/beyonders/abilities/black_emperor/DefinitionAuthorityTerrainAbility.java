package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionRules;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DarknessEffectPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AuthorityPhasing;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class DefinitionAuthorityTerrainAbility extends SelectableAbility {
   private static final double DOMAIN_RADIUS = 15.0;
   private static final int DOMAIN_DURATION = 300;
   private static final Set<UUID> PHASED = new HashSet<>();

   public DefinitionAuthorityTerrainAbility(String id) {
      super(id, 40.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.hasDynamicCooldown = true;
      this.hasDynamicSpirituality = true;
      this.dynamicCooldown = new LinkedList<>(List.of(10, 15));
      this.dynamicSpirituality = new LinkedList<>(List.of(9000.0F, 4500.0F));
   }

   public static void clearServerState() {
      PHASED.clear();
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 1);
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.definition_terrain.phase", "ability.lotmcraft.definition_terrain.inversion", "ability.lotmcraft.definition_terrain.darkness"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         switch (selectedAbility) {
            case 0:
               this.phase(serverLevel, player);
               break;
            case 1:
               this.inversion(serverLevel, player);
               break;
            case 2:
               this.darkness(serverLevel, player);
         }
      }
   }

   private void phase(ServerLevel level, ServerPlayer player) {
      Vec3 anchor = player.position();
      Map<LivingEntity, boolean[]> phased = new HashMap<>();
      AtomicBoolean stop = new AtomicBoolean(false);
      showDomain(level, anchor, "terrain_phase_hold", () -> !stop.get());
      level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.1F, 0.5F);
      AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_terrain.solid_is_void_walk_into");
      ServerScheduler.scheduleUntil(level, () -> {
         if (player.isAlive() && !player.hasDisconnected() && player.level() == level) {
            Set<UUID> inside = new HashSet<>();
            hold(level, player, phased);
            inside.add(player.getUUID());
            if (player.isShiftKeyDown()) {
               for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, anchor, 15.0)) {
                  if (target.isAlive() && target != player && !(target instanceof ServerPlayer victim && (victim.isCreative() || victim.isSpectator()))) {
                     inside.add(target.getUUID());
                     hold(level, target, phased);
                  }
               }
            }

            phased.keySet().removeIf(targetx -> {
               if (inside.contains(targetx.getUUID())) {
                  return false;
               } else {
                  release(targetx, phased.get(targetx));
                  return true;
               }
            });
         } else {
            stop.set(true);
         }
      }, 1, () -> {
         for (Entry<LivingEntity, boolean[]> entry : phased.entrySet()) {
            LivingEntity target = entry.getKey();
            release(target, entry.getValue());
            if (target.level() == level) {
               settle(level, target);
            }
         }

         phased.clear();
      }, stop);
      ServerScheduler.scheduleDelayed(300, () -> stop.set(true), level);
   }

   private static void hold(ServerLevel level, LivingEntity target, Map<LivingEntity, boolean[]> phased) {
      phased.putIfAbsent(target, new boolean[]{target.noPhysics, target.isNoGravity()});
      PHASED.add(target.getUUID());
      if (target instanceof ServerPlayer serverPlayer) {
         serverPlayer.setData(ModAttachments.AUTHORITY_PHASE.get(), 1);
         serverPlayer.noPhysics = true;
         serverPlayer.resetFallDistance();
         return;
      }
      if (!AuthorityPhasing.blockedAheadOrAbove(target) && !AuthorityPhasing.insideSolid(target)) {
         target.noPhysics = phased.get(target)[0];
         target.setNoGravity(phased.get(target)[1]);
      } else {
         target.noPhysics = true;
         target.setNoGravity(true);
         Vec3 motion = target.getDeltaMovement();
         target.setDeltaMovement(motion.x, 0.0, motion.z);
         target.resetFallDistance();
      }
   }

   private static void release(LivingEntity target, boolean[] original) {
      target.noPhysics = original != null && original[0];
      target.setNoGravity(original != null && original[1]);
      target.resetFallDistance();
      if (target instanceof ServerPlayer serverPlayer) {
         serverPlayer.setData(ModAttachments.AUTHORITY_PHASE.get(), 0);
      }

      PHASED.remove(target.getUUID());
   }

   private static void settle(ServerLevel level, LivingEntity entity) {
      if (entity.level() != level || !entity.isAlive()) {
         return;
      }
      if (!level.noCollision(entity, entity.getBoundingBox())) {
         BlockPos at = entity.blockPosition();
         int surface = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
         entity.teleportTo(at.getX() + 0.5, Math.max(surface, level.getMinBuildHeight() + 2), at.getZ() + 0.5);
         entity.setDeltaMovement(Vec3.ZERO);
         entity.resetFallDistance();
      }
   }

   @SubscribeEvent
   private static void onPhasedIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (!PHASED.contains(entity.getUUID())) {
         return;
      }
      if (event.getSource().is(DamageTypes.IN_WALL)) {
         event.setAmount(0.0F);
      }
   }

   private void inversion(ServerLevel level, ServerPlayer player) {
      Vec3 anchor = player.position();
      DefinitionRules.openInversionDomain(player, level, anchor, 300);
      showDomain(level, anchor, "terrain_inversion_hold", () -> true);
      level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F);
      AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_terrain.healing_is_harm_within_this");
   }

   private void darkness(ServerLevel level, ServerPlayer player) {
      player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 360, 0, false, false, true));
      Vec3 anchor = player.position();
      Map<UUID, List<BlockPos>> blackedOut = new HashMap<>();
      AtomicBoolean stop = new AtomicBoolean(false);
      int[] ticks = new int[]{0};
      showDomain(level, anchor, "terrain_darkness_hold", () -> !stop.get());
      level.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.AMBIENT_CAVE.value(), SoundSource.PLAYERS, 1.4F, 0.5F);
      AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_terrain.light_is_dark_nothing_here");
      List<BlockPos> domain = AbilityUtil.getBlocksInEllipsoid(level, anchor, 15.0, 9.0, true, true, false);
      if (!domain.isEmpty()) {
         for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, anchor, 15.0)) {
            if (target instanceof ServerPlayer victim && !victim.isSpectator()) {
               PacketHandler.sendToPlayer(victim, new DarknessEffectPacket(domain, false, 0));
               blackedOut.put(victim.getUUID(), domain);
            }
         }
      }

      ServerScheduler.scheduleUntil(level, () -> {
         if (player.isAlive() && !player.hasDisconnected() && player.level() == level) {
            boolean refresh = ++ticks[0] % 20 == 0;
            if (refresh && !player.hasEffect(MobEffects.NIGHT_VISION)) {
               player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, true));
            }

            for (LivingEntity targetx : AuthoritySupport.enemiesNear(player, level, anchor, 15.0)) {
               if (targetx.isAlive()) {
                  if (refresh) {
                     targetx.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 1, false, true, true));
                     targetx.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, true, true));
                     if (targetx instanceof ServerPlayer victimx && !victimx.isSpectator() && !blackedOut.containsKey(victimx.getUUID())) {
                        PacketHandler.sendToPlayer(victimx, new DarknessEffectPacket(domain, false, 0));
                        blackedOut.put(victimx.getUUID(), domain);
                     }
                  }

                  if (targetx instanceof Mob mob && mob.getTarget() != null) {
                     mob.setTarget(null);
                  }
               }
            }
         } else {
            stop.set(true);
         }
      }, 1, () -> restoreDarkness(level, blackedOut), stop);
      ServerScheduler.scheduleDelayed(300, () -> stop.set(true), level);
   }

   private static void restoreDarkness(ServerLevel level, Map<UUID, List<BlockPos>> blackedOut) {
      for (Entry<UUID, List<BlockPos>> entry : blackedOut.entrySet()) {
         ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
         if (player != null) {
            PacketHandler.sendToPlayer(player, new DarknessEffectPacket(entry.getValue(), true, 0));
         }
      }

      for (List<BlockPos> blocks : new HashSet<>(blackedOut.values())) {
         for (BlockPos pos : blocks) {
            BlockState state = level.getBlockState(pos);
            level.sendBlockUpdated(pos, state, state, 3);
         }
      }

      blackedOut.clear();
   }

   private static void showDomain(ServerLevel level, Vec3 anchor, String hold, BooleanSupplier active) {
      FxHandler.playWide(level, "terrain_rise", anchor, 1.0, 160.0);
      FxHandler.holdWide(level, hold, anchor, 1.0, 160.0, 30, 300, active);
   }
}
