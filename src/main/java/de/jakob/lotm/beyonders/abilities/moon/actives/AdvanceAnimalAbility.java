package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AdvanceAnimalAbility extends Ability {
   public static final String DECLINE = "lotm_moon_beast_decline";

   public AdvanceAnimalAbility(String id) {
      super(id, 8.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.optimalDistance = 6.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 8));
   }

   @Override
   protected float getSpiritualityCost() {
      return 40.0F;
   }

   static boolean ownedBy(Mob mob, Player player) {
      return mob instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID()) || SubordinateUtils.isSubordinateOf(mob, player.getUUID());
   }

   public static float declineChance(int newSeq) {
      return Math.min(1.0F, 0.1F + 0.15F * (9 - newSeq));
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
         return;
      }
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 8, 1.5F, false, true);
      if (!(target instanceof Mob mob) || !BeastTamingAbility.isBeast(mob) || !ownedBy(mob, player)) {
         MoonUtil.fail(entity, this, "lotm.moon.advance.no_beast");
         return;
      }
      ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
      if (offhand.isEmpty()) {
         this.save(serverLevel, player, mob);
         return;
      }
      if (!(offhand.getItem() instanceof BeyonderPotion potion)) {
         MoonUtil.fail(entity, this, "lotm.moon.advance.no_potion");
         return;
      }
      if (mob.getPersistentData().contains("lotm_moon_beast_decline")) {
         MoonUtil.fail(entity, this, "lotm.moon.advance.declining");
         return;
      }
      if (MoonMobs.hasNativeSequence(mob)) {
         if (!player.getAbilities().instabuild) {
            offhand.shrink(1);
         }

         implode(serverLevel, player, mob);
         return;
      }
      boolean beyonder = BeyonderData.isBeyonder(mob);
      int seq = potion.getSequence();
      String path = potion.getPathway();
      boolean valid = beyonder ? path.equals(BeyonderData.getPathway(mob)) && seq == BeyonderData.getSequence(mob) - 1 : seq == 9;
      if (!valid) {
         MoonUtil.fail(entity, this, beyonder ? "lotm.moon.advance.wrong_potion" : "lotm.moon.advance.needs_nine");
         return;
      }
      CompoundTag before = new CompoundTag();
      before.putBoolean("beyonder", beyonder);
      before.putString("path", beyonder ? BeyonderData.getPathway(mob) : "");
      before.putInt("seq", beyonder ? BeyonderData.getSequence(mob) : 10);
      before.putString("new_path", path);
      before.putInt("new_seq", seq);
      if (!player.getAbilities().instabuild) {
         offhand.shrink(1);
      }

      MoonMobs.makeBeyonder(mob, path, seq, false);
      serverLevel.sendParticles(MoonUtil.CRIMSON_DUST, mob.getX(), mob.getY(0.5), mob.getZ(), 24, 0.4, 0.5, 0.4, 0.02);
      serverLevel.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 1.0F, 0.8F);
      MoonActing.beastMadeBeyonder(player, mob);
      if (serverLevel.random.nextFloat() < declineChance(seq)) {
         mob.getPersistentData().put("lotm_moon_beast_decline", before);
         MoonUtil.msg(entity, -6090721, "lotm.moon.advance.losing_control", mob.getDisplayName());
      } else {
         MoonUtil.msg(entity, -4204801, "lotm.moon.advance.success", mob.getDisplayName(), seq);
      }
   }

   private static void implode(ServerLevel level, Player player, Mob mob) {
      Vec3 c = mob.position().add(0.0, mob.getBbHeight() * 0.5, 0.0);
      MoonFx.send(level, MoonFx.Kind.SPHERE, c, mob.getBbWidth() + 0.8F, 9046554, 8);
      MoonFx.send(level, MoonFx.Kind.FLASH, c, mob.getBbWidth() + 1.2F, 14688314, 12);
      level.sendParticles(MoonUtil.BLOOD_DUST, c.x, c.y, c.z, 60, mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.4, 0.15);
      level.playSound(null, mob.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.NEUTRAL, 1.5F, 0.5F);
      level.playSound(null, mob.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.6F, 1.6F);
      mob.getPersistentData().putBoolean("lotm_moon_nodrop", true);
      mob.invulnerableTime = 0;
      mob.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, player), Float.MAX_VALUE);
      if (mob.isAlive()) {
         mob.kill();
      }

      MoonUtil.msg(player, -6090721, "lotm.moon.advance.imploded", mob.getDisplayName());
   }

   private void save(ServerLevel level, Player player, Mob mob) {
      CompoundTag before = mob.getPersistentData().getCompound("lotm_moon_beast_decline");
      if (before.isEmpty()) {
         MoonUtil.fail(player, this, "lotm.moon.advance.not_declining");
         return;
      }
      if (BeyonderData.getSequence(mob) <= BeyonderData.getSequence(player)) {
         MoonUtil.fail(player, this, "lotm.moon.advance.cannot_save");
         return;
      }
      mob.getPersistentData().remove("lotm_moon_beast_decline");
      if (before.getBoolean("beyonder")) {
         BeyonderData.setBeyonder(mob, before.getString("path"), before.getInt("seq"), true, true, true, false);
      } else {
         BeyonderData.clearBeyonderData(mob);
      }

      BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(
         before.getString("new_path"), before.getInt("new_seq")
      );
      if (item != null) {
         mob.spawnAtLocation(new ItemStack(item));
      }

      mob.setHealth(Math.max(1.0F, mob.getHealth()));
      level.sendParticles(MoonUtil.MOON_DUST, mob.getX(), mob.getY(0.5), mob.getZ(), 20, 0.4, 0.5, 0.4, 0.02);
      level.playSound(null, mob.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.NEUTRAL, 0.7F, 1.2F);
      MoonUtil.msg(player, -4204801, "lotm.moon.advance.saved", mob.getDisplayName());
   }

   public static void tickDecline(Mob mob) {
      if (!mob.getPersistentData().contains("lotm_moon_beast_decline")) {
         return;
      }
      mob.invulnerableTime = 0;
      mob.hurt(mob.damageSources().wither(), Math.max(1.0F, mob.getMaxHealth() * 0.05F));
      if (mob.level() instanceof ServerLevel level) {
         level.sendParticles(MoonUtil.BLOOD_DUST, mob.getX(), mob.getY(0.6), mob.getZ(), 4, 0.3, 0.3, 0.3, 0.01);
      }
   }
}
