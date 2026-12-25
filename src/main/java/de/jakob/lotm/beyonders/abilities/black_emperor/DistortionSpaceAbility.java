package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncDistortionHidingPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class DistortionSpaceAbility extends SelectableAbility {
   private static final long TARGET_DURATION = 400L;
   private static final long NO_TIMEOUT = -1L;
   private static final int CHECK_INTERVAL = 10;
   private static final float SANITY_PER_CHECK = 0.01F;
   private static final float SPIRITUALITY_PER_CHECK = 0.01F;
   private static final int ERASE_RADIUS = 7;
   private static final int ERASE_SWEEP = 20;
   private static final float ERASE_DAMAGE = 0.3F;
   private static final float RELEASE_DAMAGE = 0.25F;
   private static final List<DistortionSpaceAbility.Hiding> HIDINGS = new ArrayList<>();

   public static void clearServerState() {
      HIDINGS.clear();
   }

   public DistortionSpaceAbility(String id) {
      super(id, 30.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.hasDynamicCooldown = true;
      this.hasDynamicSpirituality = true;
      this.dynamicCooldown = new LinkedList<>(List.of(5, 45));
      this.dynamicSpirituality = new LinkedList<>(List.of(6000.0F, 18000.0F));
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
      return new String[]{"ability.lotmcraft.distortion_space.individual", "ability.lotmcraft.distortion_space.terrain"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         switch (selectedAbility) {
            case 0:
               this.distortedSpace(serverLevel, player);
               break;
            case 1:
               this.eraseSpace(serverLevel, player);
         }
      }
   }

   private void distortedSpace(ServerLevel level, ServerPlayer player) {
      if (releaseSelfHiding(player)) {
         level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 1.4F);
         player.sendSystemMessage(
            Component.translatable("lotm.black_emperor.distortion_space.that_space_was_never_yours").withStyle(ChatFormatting.DARK_PURPLE)
         );
      } else {
         boolean self = player.isShiftKeyDown();
         LivingEntity target = (LivingEntity)(self ? player : AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 18), 3.0F));
         if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distortion_space.no_one_in_range_to").withColor(16733525));
            AbilityUtil.refund(player, this);
         } else if (!self && AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distortion_space.target_resist_your_distortion").withColor(16733525));
            AbilityUtil.refund(player, this, true, false);
         } else {
            DistortionSpaceAbility.Hiding hiding = hide(player, target, self);
            if (hiding == null) {
               AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distortion_space.the_space_around_them_will").withColor(16733525));
               AbilityUtil.refund(player, this);
            } else {
               Vec3 at = target.position();
               FxHandler.play(level, "space_folded", at, FxHandler.bodyScale(target));
               level.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 0.6F);
               if (self) {
                  AuthoritySupport.bar(player, "lotm.black_emperor.distortion_space.you_fold_the_space_around");
               } else {
                  AuthoritySupport.bar(player, "lotm.black_emperor.distortion_space.you_fold_them_into_a");
                  if (target instanceof ServerPlayer targetPlayer) {
                     AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.distortion_space.space_folds_shut_around_you");
                  }
               }
            }
         }
      }
   }

   private static DistortionSpaceAbility.Hiding hide(ServerPlayer owner, LivingEntity target, boolean selfCast) {
      if (target.level() instanceof ServerLevel level) {
         DistortionSpaceAbility.Hiding existing = hidingOf(target.getUUID());
         if (existing != null) {
            release(existing, false);
         }

         DistortionSpaceAbility.Hiding hiding = new DistortionSpaceAbility.Hiding(
            owner.getUUID(), target.getUUID(), target.getId(), selfCast, level, target.position(), selfCast ? -1L : level.getGameTime() + 400L
         );
         HIDINGS.add(hiding);
         veil(target, hiding);
         sync(level);
         return hiding;
      } else {
         return null;
      }
   }

   private static void veil(LivingEntity target, DistortionSpaceAbility.Hiding hiding) {
      if (target instanceof Mob mob && mob.getTarget() != null) {
         mob.setTarget(null);
      }

      if (hiding.selfCast()) {
         recover(target);
      }
   }

   private static void hold(LivingEntity occupant, Vec3 anchor) {
      occupant.setDeltaMovement(Vec3.ZERO);
      if (!(occupant.position().distanceToSqr(anchor) < 0.01)) {
         occupant.teleportTo(anchor.x, anchor.y, anchor.z);
         occupant.resetFallDistance();
         occupant.hurtMarked = true;
      }
   }

   private static void recover(LivingEntity occupant) {
      if (occupant instanceof ServerPlayer player) {
         BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.01F);
      }

      SanityComponent sanity = (SanityComponent)occupant.getData(ModAttachments.SANITY_COMPONENT.get());
      sanity.increaseSanityAndSync(0.01F, occupant);
   }

   private static boolean releaseSelfHiding(ServerPlayer owner) {
      for (DistortionSpaceAbility.Hiding hiding : HIDINGS) {
         if (hiding.selfCast() && hiding.owner().equals(owner.getUUID())) {
            release(hiding, true);
            return true;
         }
      }

      return false;
   }

   private static DistortionSpaceAbility.Hiding hidingOf(UUID occupant) {
      for (DistortionSpaceAbility.Hiding hiding : HIDINGS) {
         if (hiding.occupant().equals(occupant)) {
            return hiding;
         }
      }

      return null;
   }

   private static boolean hidden(LivingEntity entity) {
      return entity != null && hidingOf(entity.getUUID()) != null;
   }

   public static boolean escape(LivingEntity occupant) {
      DistortionSpaceAbility.Hiding hiding = hidingOf(occupant.getUUID());
      if (hiding == null) {
         return false;
      } else {
         release(hiding, false);
         return true;
      }
   }

   private static void release(DistortionSpaceAbility.Hiding hiding, boolean announce) {
      HIDINGS.remove(hiding);
      LivingEntity occupant = occupantOf(hiding);
      if (occupant != null) {
         if (announce && occupant instanceof ServerPlayer player) {
            AuthoritySupport.bar(player, "lotm.black_emperor.distortion_space.the_distorted_space_around_you");
         }

         if (occupant.level() instanceof ServerLevel level) {
            if (!hiding.selfCast()) {
               released(level, occupant, hiding.owner());
            }

            FxHandler.playAtFeet(level, "space_unfolded", occupant);
            level.playSound(null, occupant.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 0.8F);
         }
      }

      sync(hiding.level());
   }

   private static void released(ServerLevel level, LivingEntity occupant, UUID owner) {
      ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(owner);
      DamageSource source = ownerPlayer != null ? level.damageSources().indirectMagic(occupant, ownerPlayer) : occupant.damageSources().magic();
      occupant.hurt(source, Math.max(8.0F, occupant.getMaxHealth() * 0.25F));
      AuthoritySupport.negationBurst(occupant);
   }

   private static void sync(ServerLevel level) {
      ArrayList<Integer> ids = new ArrayList<>();

      for (DistortionSpaceAbility.Hiding hiding : HIDINGS) {
         if (hiding.level() == level) {
            LivingEntity occupant = occupantOf(hiding);
            if (occupant != null) {
               ids.add(occupant.getId());
            }
         }
      }

      PacketHandler.sendToAllPlayersInSameLevel(new SyncDistortionHidingPacket(ids), level);
   }

   private static void syncLevels() {
      ArrayList<ServerLevel> levels = new ArrayList<>();

      for (DistortionSpaceAbility.Hiding hiding : HIDINGS) {
         if (!levels.contains(hiding.level())) {
            levels.add(hiding.level());
         }
      }

      for (ServerLevel level : levels) {
         sync(level);
      }
   }

   private static LivingEntity occupantOf(DistortionSpaceAbility.Hiding hiding) {
      ServerPlayer online = hiding.level().getServer().getPlayerList().getPlayer(hiding.occupant());
      if (online != null) {
         return online;
      } else {
         return hiding.level().getEntity(hiding.occupantId()) instanceof LivingEntity living && living.isAlive() ? living : null;
      }
   }

   private void eraseSpace(ServerLevel level, ServerPlayer player) {
      if (!BeyonderData.isGriefingEnabled(player)) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.griefing_required").withColor(16733525));
         AbilityUtil.refund(player, this);
      } else {
         Vec3 center = AbilityUtil.getTargetLocation(player, AuthoritySupport.reach(player, 40), 3.0F);
         FxHandler.playWide(level, "space_erased", center, 1.0, 160.0);
         level.playSound(null, BlockPos.containing(center), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.4F, 0.4F);
         player.sendSystemMessage(Component.translatable("lotm.black_emperor.distortion_space.i_take_the_space_itself").withStyle(ChatFormatting.DARK_PURPLE));

         for (LivingEntity victim : AbilityUtil.getNearbyEntities(player, level, center, 7.0, false, true)) {
            if (victim != player) {
               victim.hurt(level.damageSources().magic(), Math.max(6.0F, victim.getMaxHealth() * 0.3F));
               AuthoritySupport.negationBurst(victim);
            }
         }

         erase(level, center);
      }
   }

   private static void erase(ServerLevel level, Vec3 center) {
      BlockPos origin = BlockPos.containing(center);
      int radiusSquared = 49;
      List<BlockPos> removed = new ArrayList<>();

      for (int dx = -7; dx <= 7; dx++) {
         for (int dy = -7; dy <= 7; dy++) {
            int remaining = radiusSquared - dx * dx - dy * dy;
            if (remaining >= 0) {
               int dzLimit = (int)Math.sqrt(remaining);

               for (int dz = -dzLimit; dz <= dzLimit; dz++) {
                  BlockPos pos = origin.offset(dx, dy, dz);
                  BlockState state = level.getBlockState(pos);
                  if (!state.isAir() && !(state.getDestroySpeed(level, pos) < 0.0F)) {
                     removed.add(pos);
                  }
               }
            }
         }
      }

      int batch = Math.max(1, removed.size() / 20);

      for (int start = 0; start < removed.size(); start += batch) {
         int from = start;
         int to = Math.min(removed.size(), from + batch);
         int delay = 1 + from / batch;
         ServerScheduler.scheduleDelayed(delay, () -> {
            for (int i = from; i < to; i++) {
               BlockPos posx = removed.get(i);
               if (!level.getBlockState(posx).isAir()) {
                  level.setBlockAndUpdate(posx, Blocks.AIR.defaultBlockState());
               }
            }
         }, level);
      }
   }

   @SubscribeEvent
   private static void onHidingTick(Post event) {
      if (!HIDINGS.isEmpty()) {
         boolean maintain = event.getServer().getTickCount() % 10 == 0;

         for (DistortionSpaceAbility.Hiding hiding : List.copyOf(HIDINGS)) {
            LivingEntity occupant = occupantOf(hiding);
            if (occupant == null) {
               HIDINGS.remove(hiding);
               sync(hiding.level());
            } else {
               if (maintain) {
                  if (!occupant.isAlive() || hiding.expired(hiding.level().getGameTime())) {
                     release(hiding, true);
                     continue;
                  }

                  veil(occupant, hiding);
               }

               hold(occupant, hiding.anchor());
            }
         }

         if (maintain) {
            syncLevels();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   private static void onHiddenHurt(LivingIncomingDamageEvent event) {
      if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
         return;
      }
      if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return;
      }
      if (hidden(event.getEntity())) {
         event.setCanceled(true);
         event.setAmount(0.0F);
         return;
      }
      if (event.getSource().getEntity() instanceof LivingEntity attacker && hidden(attacker)) {
         event.setCanceled(true);
         event.setAmount(0.0F);
      }
   }

   @SubscribeEvent
   private static void onHiddenAttack(AttackEntityEvent event) {
      if (hidden(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenAbility(AbilityUseEvent event) {
      if (hidden(event.getEntity()) && !event.getAbility().getId().equals("distortion_space_ability")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenRightClick(RightClickBlock event) {
      if (hidden(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenBreak(LeftClickBlock event) {
      if (hidden(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenBlockBreak(BreakEvent event) {
      if (event.getPlayer() != null && hidden(event.getPlayer())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenBlockPlace(EntityPlaceEvent event) {
      if (event.getEntity() instanceof LivingEntity living && hidden(living)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiddenTarget(LivingChangeTargetEvent event) {
      LivingEntity next = event.getNewAboutToBeSetTarget();
      if (next != null && hidden(next)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   private static void onHiderLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         DistortionSpaceAbility.Hiding hiding = hidingOf(player.getUUID());
         if (hiding != null) {
            release(hiding, false);
         }
      }
   }

   private record Hiding(UUID owner, UUID occupant, int occupantId, boolean selfCast, ServerLevel level, Vec3 anchor, long until) {
      boolean expired(long now) {
         return this.until >= 0L && now >= this.until;
      }
   }
}
