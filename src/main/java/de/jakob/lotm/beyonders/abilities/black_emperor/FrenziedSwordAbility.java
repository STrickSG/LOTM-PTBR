package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.FrenziedSwordItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FrenziedSwordAbility extends Ability {
   public static final int SUMMON_COST = 20;
   public static final int UPKEEP_COST = 1;
   public static final int UPKEEP_TICKS = 20;
   public static final int SLASH_COST = 10;
   public static final int SLASH_COOLDOWN_TICKS = 40;
   private static final double PROJECTILE_SPEED = 1.5;
   private static final int PROJECTILE_MAX_TICKS = 34;
   private static final double PROJECTILE_HIT_RADIUS = 2.0;
   private static final double ARC_TILT = Math.toRadians(34.0);
   private static final String PIERCE_TAG = "FRENZIED_PIERCE_UNTIL";
   private static final String TOKEN_TAG = "FRENZIED_SWORD_TOKEN";
   private static final String OWNER_KEY = "FrenziedOwner";
   private static final String TOKEN_KEY = "FrenziedToken";
   private static FrenziedSwordAbility instance;

   public FrenziedSwordAbility(String id) {
      super(id, 0.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      instance = this;
      this.canBeImitated = false;
      this.baseDamage = 24.9F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 3);
   }

   @Override
   public float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof Player player) {
         if (hasSword(player)) {
            removeSwords(player);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.dismissed").withColor(9071320));
         } else {
            int stacks = StrataAbility.getStacks(player);
            if (stacks < 20) {
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.no_pressure").withColor(9071320));
            } else {
               int slot = emptyHotbarSlot(player);
               if (slot < 0) {
                  AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.no_slot").withColor(9071320));
               } else {
                  StrataAbility.setStacks(player, stacks - 20);
                  ItemStack sword = new ItemStack((ItemLike)ModItems.FRENZIED_SWORD.get());
                  sword.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
                  UUID token = UUID.randomUUID();
                  player.getPersistentData().putUUID("FRENZIED_SWORD_TOKEN", token);
                  CustomData.update(DataComponents.CUSTOM_DATA, sword, tag -> {
                     tag.putUUID("FrenziedOwner", player.getUUID());
                     tag.putUUID("FrenziedToken", token);
                  });
                  player.getInventory().setItem(slot, sword);
                  FxHandler.playOnBody(serverLevel, "frenzied_sword_summon", player);
                  serverLevel.playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.5F, 0.6F);
                  serverLevel.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.5F);
                  AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.summoned").withColor(9071320));
                  AtomicBoolean stop = new AtomicBoolean(false);
                  ServerScheduler.scheduleUntil(serverLevel, () -> {
                     if (!hasSword(player)) {
                        stop.set(true);
                     } else if (BeyonderData.getSequence(player) > 1) {
                        if (StrataAbility.getStacks(player) < 1) {
                           removeSwords(player);
                           AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.unpaid").withColor(9071320));
                           stop.set(true);
                        } else {
                           StrataAbility.setStacks(player, StrataAbility.getStacks(player) - 1);
                        }
                     }
                  }, 20, null, stop);
               }
            }
         }
      }
   }

   public static boolean pierces(LivingEntity entity) {
      return entity != null && entity.getPersistentData().getLong("FRENZIED_PIERCE_UNTIL") > entity.level().getGameTime();
   }

   public static boolean owns(Player player, ItemStack stack) {
      if (instance != null && instance.hasAbility(player, false)) {
         CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         if (data == null) {
            return false;
         } else {
            CompoundTag tag = data.copyTag();
            CompoundTag persistent = player.getPersistentData();
            return tag.hasUUID("FrenziedOwner")
               && tag.getUUID("FrenziedOwner").equals(player.getUUID())
               && tag.hasUUID("FrenziedToken")
               && persistent.hasUUID("FRENZIED_SWORD_TOKEN")
               && tag.getUUID("FrenziedToken").equals(persistent.getUUID("FRENZIED_SWORD_TOKEN"));
         }
      } else {
         return false;
      }
   }

   public static boolean hasSword(Player player) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).getItem() instanceof FrenziedSwordItem) {
            return true;
         }
      }

      return false;
   }

   private static void removeSwords(Player player) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).getItem() instanceof FrenziedSwordItem) {
            inventory.setItem(i, ItemStack.EMPTY);
         }
      }
   }

   private static int emptyHotbarSlot(Player player) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < 9; i++) {
         if (inventory.getItem(i).isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   public static boolean slash(ServerLevel level, Player player) {
      if (instance == null) {
         return false;
      } else {
         int stacks = StrataAbility.getStacks(player);
         if (stacks < 10) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.frenzied_sword.no_pressure").withColor(9071320));
            return false;
         } else {
            StrataAbility.setStacks(player, stacks - 10);
            instance.launch(level, player);
            return true;
         }
      }
   }

   private void launch(ServerLevel level, Player owner) {
      Vec3 forward = owner.getLookAngle().normalize();
      Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
      if (right.lengthSqr() < 1.0E-4) {
         right = new Vec3(1.0, 0.0, 0.0);
      }

      right = right.normalize();
      Vec3 up = this.computeUp(forward, right);
      Vec3 sweepAxis = right.scale(Math.cos(ARC_TILT)).add(up.scale(Math.sin(ARC_TILT))).normalize();
      double damage = this.baseDamage * this.multiplier(owner);
      int seq = AbilityUtil.getSeqWithArt(owner, this);
      Vec3[] position = new Vec3[]{owner.getEyePosition().add(0.0, -0.3, 0.0).add(forward.scale(0.8))};
      Set<UUID> alreadyHit = new HashSet<>();
      if (seq <= 2) {
         owner.getPersistentData().putLong("FRENZIED_PIERCE_UNTIL", level.getGameTime() + 100L);
      }

      level.playSound(null, BlockPos.containing(position[0]), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.6F);
      AtomicReference<UUID> taskRef = new AtomicReference<>();
      UUID taskId = ServerScheduler.scheduleForDuration(0, 1, 34, () -> {
         boolean finished = this.projectileTick(level, owner, position, forward, sweepAxis, damage, seq, alreadyHit);
         if (finished && taskRef.get() != null) {
            ServerScheduler.cancel(taskRef.get());
         }
      }, () -> {}, level, () -> AbilityUtil.getTimeInArea(owner, new Location(owner.position(), level)));
      taskRef.set(taskId);
   }

   private boolean projectileTick(ServerLevel level, Player owner, Vec3[] position, Vec3 forward, Vec3 sweepAxis, double damage, int seq, Set<UUID> alreadyHit) {
      Vec3 next = position[0].add(forward.scale(1.5));
      BlockPos nextPos = BlockPos.containing(next);
      if (!level.getBlockState(nextPos).getCollisionShape(level, nextPos).isEmpty()) {
         this.impact(level, position[0]);
         return true;
      } else {
         position[0] = next;
         if (owner.tickCount % 2 == 0) {
            this.drawSlash(level, next, sweepAxis, forward);
         }

         for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, next, 2.0)) {
            if (AbilityUtil.mayDamage(owner, target) && !alreadyHit.contains(target.getUUID())) {
               alreadyHit.add(target.getUUID());
               if (!AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
                  if (seq <= 2 && target.isBlocking()) {
                     target.stopUsingItem();
                  }

                  target.hurt(ModDamageTypes.source(level, ModDamageTypes.DARKNESS, owner), (float)damage);
                  target.setDeltaMovement(target.getDeltaMovement().add(forward.scale(0.8).add(0.0, 0.25, 0.0)));
                  target.hurtMarked = true;
                  FxHandler.playOnBody(level, "frenzied_hit", target);
               }
            }
         }

         return false;
      }
   }

   private void drawSlash(ServerLevel level, Vec3 center, Vec3 sweepAxis, Vec3 forward) {
      Matrix3f cut = new Matrix3f(sweepAxis.toVector3f(), forward.cross(sweepAxis).toVector3f(), forward.toVector3f());
      FxHandler.play(
         level,
         "frenzied_slash_trail",
         center,
         1.0,
         new Quaternionf().setFromNormalized(cut).rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(150.0))
      );
   }

   private void impact(ServerLevel level, Vec3 pos) {
      level.playSound(null, BlockPos.containing(pos), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F);
      FxHandler.play(level, "frenzied_impact", pos, 1.0);
   }

   private Vec3 computeUp(Vec3 forward, Vec3 right) {
      Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
      Vec3 up = worldUp.subtract(forward.scale(forward.dot(worldUp)));
      if (up.lengthSqr() < 1.0E-4) {
         up = right.cross(forward);
      }

      return up.normalize();
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (event.getPlayer().level().isClientSide()) {
         return;
      }
      if (event.getEntity().getItem().getItem() instanceof FrenziedSwordItem) {
         event.getPlayer().getInventory().add(event.getEntity().getItem());
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDeathDrops(LivingDropsEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         event.getDrops().removeIf(drop -> drop.getItem().getItem() instanceof FrenziedSwordItem);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         removeSwords(event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         removeSwords(event.getEntity());
      }
   }
}
