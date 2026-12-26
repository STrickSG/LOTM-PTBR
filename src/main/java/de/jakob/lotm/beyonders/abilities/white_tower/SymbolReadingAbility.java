package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPrinciple;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class SymbolReadingAbility extends Ability {
   public static final String ID = "symbol_reading_ability";
   public static final int RANGE = 32;

   public SymbolReadingAbility(String id) {
      super(id, 10.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 120.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F, false, true);
         if (target != null && BeyonderData.isBeyonder(target)) {
            KnowledgeComponent codex = WhiteTowerUtil.codex(player);
            int sequence = BeyonderData.getSequence(player);
            MutableComponent found = Component.empty();
            int count = 0;

            for (ArtPrinciple principle : ArtPrinciple.ofPathway(BeyonderData.getPathway(target))) {
               if (sequence <= principle.unlockSequence && codex.inscribePrinciple(principle.id())) {
                  if (count++ > 0) {
                     found.append(", ");
                  }

                  found.append(Component.translatable(principle.key()));
               }
            }

            WhiteTowerFx.onFor(player, target, 101, 44, WhiteTowerUtil.pathwayColor(BeyonderData.getPathway(target)));
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
            if (count == 0) {
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.symbol_reading.nothing_new").withStyle(ChatFormatting.GRAY));
            } else {
               player.syncData(ModAttachments.KNOWLEDGE);
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.symbol_reading.extracted", new Object[]{found}).withColor(9219583));
            }
         } else {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.symbol_reading.no_symbol").withStyle(ChatFormatting.GRAY));
         }
      }
   }
}
