package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.FalseLawHeaven;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class EntropyAbility extends SelectableAbility {
   private static final int MAX = 300;
   private static final double RADIUS = 48.0;
   private static final int LOCK_TICKS = 800;
   private static final float SPIRITUALITY_PER_SECOND = 350.0F;
   private static final int LOOP_TICKS = 10;
   private static final int PRESENCE = 9;
   private static final int DECAY = 3;
   private static final int NOTICE_TICKS = 15;
   private static final Map<UUID, ServerLevel> FIELDS = new ConcurrentHashMap<>();
   private static final Map<UUID, EntropyAbility.Progress> PROGRESS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_NOTICE = new ConcurrentHashMap<>();
   private static EntropyAbility instance;

   public static void clearServerState() {
      FIELDS.clear();
      PROGRESS.clear();
      LAST_NOTICE.clear();
   }

   public EntropyAbility(String id) {
      super(id, 6.0F);
      instance = this;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.canBeUsedByNPC = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 2);
   }

   @Override
   protected float getSpiritualityCost() {
      return 6000.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.entropy.annihilation"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (selectedAbility != 0) {
         return;
      }
      if (entity instanceof ServerPlayer player) {
         toggle(player);
      }
   }

   private static void toggle(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      if (FIELDS.remove(player.getUUID()) != null) {
         if (instance != null) {
            AbilityUtil.refund(player, instance, false, true);
         }

         FxHandler.playAtFeet(level, "entropy_end", player, 1.0);
         player.sendSystemMessage(Component.translatable("lotm.black_emperor.entropy.annihilation_ends_what_was_done").withStyle(ChatFormatting.DARK_PURPLE));
         level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2F, 0.7F);
      } else {
         FIELDS.put(player.getUUID(), level);
         FxHandler.playAtFeet(level, "entropy_rise", player, 1.0);
         level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4F, 0.5F);
         long now = level.getGameTime();

         for (LivingEntity target : AbilityUtil.getNearbyEntities(player, level, player.position(), 48.0)) {
            if (canAffect(player, target)) {
               EntropyAbility.Progress progress = scales(target);
               if (progress != null) {
                  for (EntropyAbility.Action action : EntropyAbility.Action.values()) {
                     push(progress, action, 60, now);
                  }

                  FxHandler.playAtFeet(level, "entropy_mark", target);
               }
            }
         }

         player.sendSystemMessage(
            Component.translatable("lotm.black_emperor.entropy.toggle_note", new Object[]{Math.round(350.0F)}).withStyle(ChatFormatting.DARK_PURPLE)
         );
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      ServerLevel overworld = event.getServer().overworld();
      if (overworld != null) {
         long now = overworld.getGameTime();
         if (now % 10L == 0L) {
            decay(now);

            for (ServerLevel level : event.getServer().getAllLevels()) {
               for (Entry<UUID, ServerLevel> entry : Map.copyOf(FIELDS).entrySet()) {
                  if (entry.getValue() == level) {
                     sustain(level, entry.getKey(), now);
                  }
               }
            }
         }
      }
   }

   private static void sustain(ServerLevel level, UUID ownerId, long now) {
      ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
      if (owner != null && owner.level() == level) {
         float cost = 175.0F;
         if (BeyonderData.getSpirituality(owner) < cost) {
            FIELDS.remove(ownerId);
            FxHandler.playAtFeet(level, "entropy_end", owner, 1.0);
            level.playSound(null, owner.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2F, 0.6F);
            AbilityUtil.sendActionBar(owner, Component.translatable("lotm.black_emperor.entropy.the_field_collapses_nothing_is").withColor(16733525));
         } else {
            BeyonderData.reduceSpirituality(owner, cost);
            Vec3 center = owner.position();
            boolean showTick = now % 40L == 0L;
            if (showTick) {
               FxHandler.playAtFeet(level, "entropy_hold", owner, 1.0);
            }

            boolean rotTick = now % 20L == 0L;

            for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, center, 48.0)) {
               if (canAffect(owner, target)) {
                  EntropyAbility.Progress progress = scales(target);
                  if (progress != null) {
                     for (EntropyAbility.Action action : EntropyAbility.Action.values()) {
                        push(progress, action, 9, now);
                     }

                     float rot = rot(progress);
                     if (!(rot <= 0.0F)) {
                        int stage = stage(rot);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, Math.max(0, stage - 1), false, false, true));
                        if (stage > 1) {
                           target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, stage - 2, false, false, true));
                           target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, stage - 2, false, false, true));
                        }

                        if (showTick) {
                           FxHandler.playAtFeet(level, "entropy_mark", target);
                        }

                        if (rotTick) {
                           target.invulnerableTime = 0;
                           target.hurt(level.damageSources().magic(), 1.5F + 4.0F * rot);
                        }

                        if (stage >= 4 && !progress.spent) {
                           progress.spent = true;
                           notice(target, "lotm.black_emperor.entropy.notice_annihilation", now);
                        }
                     }
                  }
               }
            }
         }
      } else {
         FIELDS.remove(ownerId);
      }
   }

   private static void decay(long now) {
      LAST_NOTICE.entrySet().removeIf(entry -> now - entry.getValue() > 200L);
      PROGRESS.entrySet().removeIf(entry -> {
         EntropyAbility.Progress progress = entry.getValue();
         if (now - progress.seen < 20L) {
            return false;
         } else {
            boolean empty = true;

            for (EntropyAbility.Action action : EntropyAbility.Action.values()) {
               int index = action.ordinal();
               if (progress.lockedUntil[index] > now) {
                  empty = false;
               } else {
                  if (progress.lockedUntil[index] != 0L) {
                     progress.lockedUntil[index] = 0L;
                     progress.buildup[index] = 260;
                  } else {
                     if (progress.buildup[index] >= 300) {
                        progress.lockedUntil[index] = now + 800L;
                        empty = false;
                        continue;
                     }

                     progress.buildup[index] = Math.max(0, progress.buildup[index] - 3);
                  }

                  if (progress.buildup[index] != 0) {
                     empty = false;
                  }
               }
            }

            if (progress.spent && rot(progress) < 1.0F) {
               progress.spent = false;
            }

            return empty;
         }
      });
   }

   private static boolean canAffect(ServerPlayer owner, LivingEntity target) {
      return target == owner ? false : !AllyUtil.areAllies(owner, target);
   }

   private static UUID fieldAt(ServerLevel level, Vec3 pos) {
      for (Entry<UUID, ServerLevel> entry : Map.copyOf(FIELDS).entrySet()) {
         if (entry.getValue() == level) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (owner != null && !(owner.position().distanceToSqr(pos) > 2304.0)) {
               return entry.getKey();
            }
         }
      }

      return null;
   }

   private static EntropyAbility.Progress scales(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         UUID ownerId = fieldAt(level, entity.position());
         if (ownerId == null) {
            ownerId = FalseLawHeaven.ownerAt(level, entity.position());
         }

         if (ownerId != null && !ownerId.equals(entity.getUUID())) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner == null) {
               return null;
            } else if (AllyUtil.areAllies(owner, entity)) {
               return null;
            } else {
               EntropyAbility.Progress progress = PROGRESS.computeIfAbsent(entity.getUUID(), id -> new EntropyAbility.Progress());
               progress.seen = level.getGameTime();
               return progress;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static void push(LivingEntity entity, EntropyAbility.Action action, int amount, long now) {
      EntropyAbility.Progress progress = scales(entity);
      if (progress != null) {
         push(progress, action, amount, now);
      }
   }

   private static void push(EntropyAbility.Progress progress, EntropyAbility.Action action, int amount, long now) {
      int index = action.ordinal();
      if (progress.lockedUntil[index] <= now) {
         progress.buildup[index] = Math.min(300, progress.buildup[index] + amount);
      }
   }

   private static float fraction(EntropyAbility.Progress progress, EntropyAbility.Action action) {
      return progress.buildup[action.ordinal()] / 300.0F;
   }

   private static float rot(EntropyAbility.Progress progress) {
      int total = 0;

      for (EntropyAbility.Action action : EntropyAbility.Action.values()) {
         total += progress.buildup[action.ordinal()];
      }

      return (float)total / (300 * EntropyAbility.Action.values().length);
   }

   private static int stage(float rot) {
      return rot >= 1.0F ? 4 : (int)(rot * 5.0F);
   }

   private static boolean locked(EntropyAbility.Progress progress, EntropyAbility.Action action, long now) {
      int index = action.ordinal();
      return progress.buildup[index] >= 300 || progress.lockedUntil[index] > now;
   }

   private static void unravel(LivingEntity entity, String text, long now) {
      Long last = LAST_NOTICE.get(entity.getUUID());
      if (last == null || now - last >= 15L) {
         if (entity.level() instanceof ServerLevel level) {
            FxHandler.playOnBody(level, "entropy_unravel", entity);
         }

         notice(entity, text, now);
      }
   }

   private static void notice(LivingEntity entity, String text, long now) {
      Long last = LAST_NOTICE.get(entity.getUUID());
      if (last == null || now - last >= 15L) {
         LAST_NOTICE.put(entity.getUUID(), now);
         AbilityUtil.sendActionBar(entity, AuthoritySupport.message(text).withColor(11163135));
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (!entity.level().isClientSide()) {
         long now = entity.level().getGameTime();
         EntropyAbility.Progress progress = scales(entity);
         if (progress != null) {
            float chance = fraction(progress, EntropyAbility.Action.SPELL);
            boolean locked = locked(progress, EntropyAbility.Action.SPELL, now);
            push(progress, EntropyAbility.Action.SPELL, 150, now);
            if (locked || !(entity.getRandom().nextFloat() >= chance)) {
               event.setCanceled(true);
               unravel(entity, "lotm.black_emperor.entropy.notice_cast", now);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onJump(LivingJumpEvent event) {
      LivingEntity entity = event.getEntity();
      if (!entity.level().isClientSide()) {
         long now = entity.level().getGameTime();
         EntropyAbility.Progress progress = scales(entity);
         if (progress != null) {
            float chance = fraction(progress, EntropyAbility.Action.JUMP);
            boolean locked = locked(progress, EntropyAbility.Action.JUMP, now);
            push(progress, EntropyAbility.Action.JUMP, 80, now);
            float keep = locked ? 0.1F : Math.max(0.1F, 1.0F - 0.9F * chance);
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, motion.y * keep, motion.z);
            if (locked) {
               unravel(entity, "lotm.black_emperor.entropy.notice_jump", now);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onUseItem(RightClickItem event) {
      if (event.getLevel().isClientSide()) {
         return;
      }
      if (event.getItemStack().has(DataComponents.FOOD)) {
         LivingEntity entity = event.getEntity();
         long now = event.getLevel().getGameTime();
         EntropyAbility.Progress progress = scales(entity);
         if (progress != null) {
            boolean locked = locked(progress, EntropyAbility.Action.EAT, now);
            push(progress, EntropyAbility.Action.EAT, 160, now);
            if (locked) {
               event.setCanceled(true);
               unravel(entity, "lotm.black_emperor.entropy.notice_food", now);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (event.getItem().has(DataComponents.FOOD)) {
         LivingEntity entity = event.getEntity();
         long now = entity.level().getGameTime();
         if (scales(entity) != null) {
            push(entity, EntropyAbility.Action.EAT, 60, now);
         }
      }
   }

   @SubscribeEvent
   public static void onInteract(RightClickBlock event) {
      if (!event.getLevel().isClientSide()) {
         LivingEntity entity = event.getEntity();
         long now = event.getLevel().getGameTime();
         EntropyAbility.Progress progress = scales(entity);
         if (progress != null) {
            float chance = fraction(progress, EntropyAbility.Action.BLOCK);
            boolean locked = locked(progress, EntropyAbility.Action.BLOCK, now);
            push(progress, EntropyAbility.Action.BLOCK, 120, now);
            if (locked || !(entity.getRandom().nextFloat() >= chance)) {
               event.setCanceled(true);
               unravel(entity, "lotm.black_emperor.entropy.notice_hands", now);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
         return;
      }
      if (!attacker.level().isClientSide()) {
         long now = attacker.level().getGameTime();
         EntropyAbility.Progress progress = scales(attacker);
         if (progress != null) {
            EntropyAbility.Action action = event.getSource().getDirectEntity() == attacker ? EntropyAbility.Action.MELEE : EntropyAbility.Action.RANGED;
            float chance = fraction(progress, action);
            boolean locked = locked(progress, action, now);
            push(progress, action, 110, now);
            if (locked) {
               event.setAmount(0.0F);
               unravel(attacker, "lotm.black_emperor.entropy.notice_strike", now);
            } else {
               event.setAmount(event.getAmount() * Math.max(0.05F, 1.0F - chance));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTeleport(EntityTeleportEvent event) {
      if (!(event.getEntity() instanceof LivingEntity entity)) {
         return;
      }
      if (!entity.level().isClientSide()) {
         long now = entity.level().getGameTime();
         EntropyAbility.Progress progress = scales(entity);
         if (progress != null) {
            float chance = fraction(progress, EntropyAbility.Action.TELEPORT);
            boolean locked = locked(progress, EntropyAbility.Action.TELEPORT, now);
            push(progress, EntropyAbility.Action.TELEPORT, 150, now);
            if (locked || !(entity.getRandom().nextFloat() >= chance)) {
               event.setCanceled(true);
               unravel(entity, "lotm.black_emperor.entropy.notice_step", now);
            }
         }
      }
   }

   public static enum Action {
      SPELL,
      JUMP,
      EAT,
      BLOCK,
      RANGED,
      MELEE,
      TELEPORT,
      SPRINT;
   }

   private static final class Progress {
      private final int[] buildup = new int[EntropyAbility.Action.values().length];
      private final long[] lockedUntil = new long[EntropyAbility.Action.values().length];
      private long seen;
      private boolean spent;
   }
}
