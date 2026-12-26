package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees;
import de.jakob.lotm.beyonders.abilities.twilight_giant.TwilightSwordAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.events.ProhibitionHandler;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class MoonPaperFigurineAbility extends Ability {
   private static final String TAG = "lotm_moon_substitute";

   public MoonPaperFigurineAbility(String id) {
      super(id, 3.0F);
      this.hasOptimalDistance = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 200.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server && entity instanceof Player player) {
         if (MoonUtil.moonPowersSealed(player)) {
            MoonUtil.fail(player, this, "lotm.moon.sealed");
         } else {
            this.make(server, player);
         }
      }
   }

   private void make(ServerLevel level, Player player) {
      int seq = AbilityUtil.getSeqWithArt(player, this);
      ItemStack stack = create(player, seq);
      if (!player.getInventory().add(stack)) {
         player.drop(stack, false);
      }

      level.sendParticles(MoonUtil.SILVER_DUST, player.getX(), player.getY(0.6), player.getZ(), 16, 0.3, 0.4, 0.3, 0.01);
      level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, 0.7F);
   }

   public static BeyonderNPCEntity spawnClone(ServerLevel level, Player of, Vec3 at, int ticks) {
      int seq = BeyonderData.getSequence(of);
      BeyonderNPCEntity clone = new BeyonderNPCEntity(
         (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, false, "", "moon", seq, false, false
      );
      clone.setTargetPlayerUUID(of.getUUID());
      clone.setCustomName(of.getName());
      clone.setCustomNameVisible(false);
      clone.setQuestId("");
      clone.setShouldDrop(false);
      clone.getPersistentData().putBoolean("Initialized", true);
      clone.getPersistentData().putBoolean("lotm_moon_nodrop", true);
      clone.getPersistentData().putBoolean("lotm_moon_life_substitute", true);
      if (ticks > 0) {
         clone.getPersistentData().putLong("lotm_moon_expires", level.getGameTime() + ticks);
      }

      clone.moveTo(at.x, at.y, at.z, of.getYRot(), 0.0F);
      level.addFreshEntity(clone);
      level.sendParticles(MoonUtil.SILVER_DUST, at.x, at.y + 1.0, at.z, 30, 0.3, 0.7, 0.3, 0.02);
      level.playSound(null, BlockPos.containing(at), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, 0.5F);
      return clone;
   }

   public static ItemStack create(LivingEntity owner, int seq) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.PAPER_FIGURINE_SUBSTITUTE.get());
      CompoundTag tag = new CompoundTag();
      tag.putUUID("owner", owner.getUUID());
      tag.putInt("seq", seq);
      CompoundTag root = new CompoundTag();
      root.put("lotm_moon_substitute", tag);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
      stack.set(DataComponents.ITEM_NAME, Component.translatable("item.lotmcraft.moon_paper_substitute"));
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.translatable("item.lotmcraft.moon_paper_substitute.owner", new Object[]{owner.getName()})
                  .withStyle(s -> s.withItalic(false).withColor(-2562817))
            )
         )
      );
      return stack;
   }

   public static boolean isSubstitute(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.contains("lotm_moon_substitute");
   }

   @Nullable
   public static UUID owner(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data != null && data.contains("lotm_moon_substitute")) {
         CompoundTag tag = data.copyTag().getCompound("lotm_moon_substitute");
         return tag.hasUUID("owner") ? tag.getUUID("owner") : null;
      } else {
         return null;
      }
   }

   public static int ownSlot(Player player) {
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (isSubstitute(stack) && player.getUUID().equals(owner(stack))) {
            return i;
         }
      }

      return -1;
   }

   private static int anySlot(Player player) {
      int own = ownSlot(player);
      if (own >= 0) {
         return own;
      } else {
         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isSubstitute(player.getInventory().getItem(i))) {
               return i;
            }
         }

         return -1;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void takeDamage(Pre event) {
      if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
         return;
      }
      if (event.getNewDamage() <= 0.0F || SubstitutionHelper.bypassed(player)) {
         return;
      }
      if (event.getSource().is(ModDamageTypes.LOOSING_CONTROL)) {
         return;
      }
      if (event.getSource().getEntity() instanceof LivingEntity attacker
         && TwilightSwordAbility.holds(attacker)
         && !MoonSymbolism.substitutesEmpowered(player)) {
         return;
      }
      if (SwordOfDarknessAbility.strikes(event.getSource()) && !MoonSymbolism.substitutesEmpowered(player)) {
         return;
      }

      ServerLevel level = (ServerLevel)player.level();
      if (ProhibitionHandler.isInStandInsZone(player.position(), level, BeyonderData.getSequence(player))) {
         return;
      }
      if (AbsoluteDeathAbility.isEffectedByAbsoluteDeath(player)) {
         return;
      }
      if (Decrees.substitutesForbidden(player)) {
         return;
      }
      if (!(event.getNewDamage() / player.getMaxHealth() >= 0.1) && !(player.getHealth() - event.getOriginalDamage() <= 0.0F)) {
         return;
      }

      int slot = anySlot(player);
      if (slot < 0) {
         return;
      }

      UUID owner = owner(player.getInventory().getItem(slot));
      LivingEntity maker = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
      if (maker != null && MoonUtil.moonPowersSealed(maker)) {
         return;
      }

      player.getInventory().removeItem(slot, 1);
      event.setNewDamage(0.0F);
      Vec3 pos = player.position();
      Vec3 dest = pos;

      for (int i = 0; i < 65; i++) {
         Vec3 candidate = pos.add(
            level.random.nextDouble() * 14.0 - 7.0,
            level.random.nextDouble() * 4.0 - 1.0,
            level.random.nextDouble() * 14.0 - 7.0
         );
         if (level.getBlockState(BlockPos.containing(candidate)).isAir()
            && level.getBlockState(BlockPos.containing(candidate).above()).isAir()) {
            dest = candidate;
            break;
         }
      }

      player.teleportTo(dest.x, dest.y, dest.z);
      SubstitutionHelper.playSubstitution(level, player, "paper_substitute", pos, player.position());
      MoonFx.send(level, MoonFx.Kind.FLASH, pos.add(0.0, 1.0, 0.0), 1.2F, 14214399, 10);
      level.sendParticles(MoonUtil.SILVER_DUST, pos.x, pos.y + 1.0, pos.z, 30, 0.3, 0.7, 0.3, 0.03);
      level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 2.0F, 0.6F);
      level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
   }
}
