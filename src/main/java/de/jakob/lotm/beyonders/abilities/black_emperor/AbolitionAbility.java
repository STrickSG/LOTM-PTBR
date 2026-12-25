package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionRules;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.RuleContest;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealUtil;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenAbolishSealScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbolitionAbility extends SelectableAbility {
   private static final int ABOLISH_RANGE = 25;
   private static final double SEAL_RADIUS = 20.0;
   private static final float SEAL_COST = 2400.0F;
   private static final int SEAL_SLOWDOWN_AMPLIFIER = 90;

   public AbolitionAbility(String id) {
      super(id, 0.0F);
      this.hasDynamicCooldown = true;
      this.hasDynamicSpirituality = true;
      this.canBeImitated = false;
      this.dynamicSpirituality = new LinkedList<>(List.of(2400.0F, 1200.0F));
      this.dynamicCooldown = new LinkedList<>(List.of(12, 14, 18, 18, 18, 18, 18));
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
      return new String[]{"ability.lotmcraft.abolition.abolish", "ability.lotmcraft.abolition.seal"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (entity instanceof ServerPlayer player && level instanceof ServerLevel serverLevel) {
         switch (selectedAbility) {
            case 0:
               this.abolish(serverLevel, player);
               break;
            case 1:
               this.abolishSeals(serverLevel, player);
         }
      }
   }

   private void abolish(ServerLevel level, ServerPlayer player) {
      LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 25), 3.0F);
      if (target == null || target == player || !AbilityUtil.mayTarget(player, target)) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.no_body_to_abolish").withColor(16733525));
         AbilityUtil.refund(player, this, true, false);
      } else if (!RuleContest.overcomes(player, RuleContest.sequenceOf(target))) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.their_standing_refuses_abolition").withColor(16733525));
         AbilityUtil.refund(player, this, true, false);
      } else {
         DefinitionRules.clearDefinitions(target);
         AuthoritySupport.defineMaxHealth(target, 0.0, 0);
         AuthorityHandler.clearRules(target);

         for (MobEffectInstance instance : new ArrayList<>(target.getActiveEffects())) {
            Holder<MobEffect> effect = instance.getEffect();
            if (((MobEffect)effect.value()).getCategory() == MobEffectCategory.BENEFICIAL) {
               target.removeEffect(effect);
            }
         }

         SealUtil.Seal seal = SealUtil.sealOn(target.getUUID());
         boolean released = seal != null && release(seal, level);
         boolean unwritten = AutocratAuthorityAbility.abolish(target);
         unwritten |= SuperiorAbility.abolishTask(target);
         unwritten |= DistortRuleAbility.abolishDistortion(target);
         if (!released && !unwritten) {
            target.hurt(player.damageSources().magic(), (float)(target.getMaxHealth() * 0.08));
         }

         if (BeyonderData.getSequence(player) <= 0) {
            this.takeOneAuthority(target);
         }

         FxHandler.playAtFeet(level, "abolish", target);
         level.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.what_stood_on_them_is").withColor(16767370));
         if (AuthoritySupport.targets(player, 1) > 1) {
            this.abolishExtras(level, player, target);
         }
      }
   }

   private void takeOneAuthority(LivingEntity target) {
      if (target instanceof ServerPlayer player && BeyonderData.isBeyonder(player)) {
         HashSet<Ability> pool = LOTMCraft.abilityHandler.getByPathwayAndSequence(BeyonderData.getPathway(player, true), BeyonderData.getSequence(player));
         if (pool != null && !pool.isEmpty()) {
            List<Ability> poolList = new ArrayList<>(pool);
            Ability taken = poolList.get(ThreadLocalRandom.current().nextInt(poolList.size()));
            ((DisabledAbilitiesComponent)player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT))
               .disableSpecificAbilityForTime(taken.getId(), "abolition", 400);
         }
      }
   }

   private void abolishExtras(ServerLevel level, ServerPlayer player, LivingEntity primary) {
      int extra = 0;

      for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, primary.position(), 12.0)) {
         if (extra >= 2) {
            break;
         }

         if (other != player && other != primary && AbilityUtil.mayTarget(player, other) && RuleContest.overcomes(player, RuleContest.sequenceOf(other))) {
            DefinitionRules.clearDefinitions(other);
            AuthoritySupport.defineMaxHealth(other, 0.0, 0);
            AuthorityHandler.clearRules(other);

            for (MobEffectInstance instance : AuthoritySupport.effectsOf(other, MobEffectCategory.BENEFICIAL)) {
               other.removeEffect(instance.getEffect());
            }

            FxHandler.playAtFeet(level, "abolish", other);
            extra++;
         }
      }
   }

   private void abolishSeals(ServerLevel level, ServerPlayer player) {
      if (BeyonderData.getSequence(player) <= 0) {
         this.abolishAllSeals(level, player);
      } else {
         Vec3 center = player.position();
         if (SealUtil.activeIn(level, center, 20.0).isEmpty()) {
            AbilityUtil.refund(player, this, true, true);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.there_is_no_seal_here").withColor(16733525));
         } else {
            AbilityUtil.refund(player, this, true, true);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
            FxHandler.playAtFeet(level, "abolish_seals", player, 1.0);
            open(player);
         }
      }
   }

   private void abolishAllSeals(ServerLevel level, ServerPlayer player) {
      Vec3 center = player.position();
      List<SealUtil.Seal> seals = SealUtil.activeIn(level, center, 20.0);
      if (seals.isEmpty()) {
         AbilityUtil.refund(player, this, true, true);
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.there_is_no_seal_here").withColor(16733525));
      } else {
         AbilityUtil.refund(player, this, true, true);
         int abolished = 0;

         for (SealUtil.Seal seal : seals) {
            if (RuleContest.overcomes(player, seal.sealerSequence())) {
               if (BeyonderData.getSpirituality(player) < 2400.0F) {
                  break;
               }

               BeyonderData.reduceSpirituality(player, 2400.0F);
               if (release(seal, level)) {
                  abolished++;
               }
            }
         }

         if (abolished == 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.the_seal_refuses_abolition").withColor(16733525));
         } else {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
            FxHandler.playAtFeet(level, "abolish_seals", player, 1.0);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.the_seal_is_abolished").withColor(16767370));
         }
      }
   }

   public static void open(ServerPlayer player) {
      if (player.level() instanceof ServerLevel level) {
         PacketHandler.sendToPlayer(player, new OpenAbolishSealScreenPacket(view(player, level)));
      }
   }

   private static CompoundTag view(ServerPlayer player, ServerLevel level) {
      CompoundTag data = new CompoundTag();
      data.putString("note", "lotm.black_emperor.abolition.note");
      data.putInt("note_radius", 20);
      data.putInt("note_cost", Math.round(2400.0F));
      ListTag rows = new ListTag();

      for (SealUtil.Seal seal : SealUtil.activeIn(level, player.position(), 20.0)) {
         CompoundTag row = new CompoundTag();
         row.putString("id", seal.target().toString());
         row.putString("target", seal.targetName());
         row.putString("sealer", seal.sealerName());
         row.putString("cause", SealUtil.typeLabel(seal.cause()));
         row.putLong("seconds", Math.max(0L, (seal.until() - level.getGameTime()) / 20L));
         row.putBoolean("outranks", seal.sealerSequence() <= BeyonderData.getSequence(player));
         rows.add(row);
      }

      data.put("rows", rows);
      return data;
   }

   public static void dispelSeal(ServerPlayer player, UUID target) {
      if (player.level() instanceof ServerLevel level) {
         Ability abolition = LOTMCraft.abilityHandler.getById("abolition_ability");
         if (abolition != null && abolition.hasAbility(player, false)) {
            SealUtil.Seal seal = SealUtil.sealOn(target);
            if (seal == null || !seal.dimension().equals(level.dimension()) || seal.until() <= level.getGameTime()) {
               AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.that_seal_is_gone").withColor(16733525));
               open(player);
            } else if (seal.positionIn(level).distanceToSqr(player.position()) > 400.0) {
               AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.that_seal_lies_beyond_your").withColor(16733525));
               open(player);
            } else if (BeyonderData.getSpirituality(player) < 2400.0F) {
               AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.not_enough_spirituality_to_abolish").withColor(16733525));
               open(player);
            } else if (!RuleContest.overcomes(player, seal.sealerSequence())) {
               AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.the_seal_refuses_abolition").withColor(16733525));
               open(player);
            } else {
               BeyonderData.reduceSpirituality(player, 2400.0F);
               if (!release(seal, level)) {
                  AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.the_sealed_body_is_gone").withColor(16733525));
                  open(player);
               } else {
                  level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
                  AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.abolition.the_seal_is_abolished").withColor(16767370));
                  open(player);
               }
            }
         }
      }
   }

   private static boolean release(SealUtil.Seal seal, ServerLevel level) {
      LivingEntity target = seal.resolveTarget(level);
      if (target == null) {
         SealUtil.remove(seal.target());
         return false;
      } else {
         DisabledAbilitiesComponent component = (DisabledAbilitiesComponent)target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
         component.enableAbilityUsage(seal.cause());

         for (MobEffectInstance instance : new ArrayList<>(target.getActiveEffects())) {
            if (instance.getEffect().is(MobEffects.MOVEMENT_SLOWDOWN) && instance.getAmplifier() >= 90) {
               target.removeEffect(instance.getEffect());
            }
         }

         if (seal.cause().equals("requiem") || seal.cause().equals("cogitation")) {
            target.removeEffect(MobEffects.BLINDNESS);
            target.removeEffect(MobEffects.WEAKNESS);
            target.removeEffect(MobEffects.DIG_SLOWDOWN);
         }

         SealUtil.remove(seal.target());
         FxHandler.playAtFeet(level, "abolition_release", target);
         level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
         if (target instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("lotm.black_emperor.abolition.a_seal_on_you_has").withStyle(ChatFormatting.GOLD));
         }

         return true;
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return -1;
   }
}
