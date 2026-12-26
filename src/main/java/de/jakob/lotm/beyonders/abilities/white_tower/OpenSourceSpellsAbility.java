package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtComponent;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.GrimoireHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.SpellParchmentItem;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class OpenSourceSpellsAbility extends Ability {
   public static final String ID = "open_source_spells_ability";

   public OpenSourceSpellsAbility(String id) {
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
      return new HashMap<>(Map.of("white_tower", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 500.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         ItemStack paper = player.getOffhandItem();
         if (!paper.is(Items.PAPER)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.open_source_spells.no_paper").withStyle(ChatFormatting.GRAY));
         } else {
            List<MysticArt> arts = GrimoireHandler.equippedArts(player);
            int index = LOTMCraft.abilityHandler.getById("mystic_arts_ability") instanceof MysticArtsAbility mystic
               ? mystic.getSelectedAbilityIndex(player.getUUID())
               : -1;
            if (index >= 0 && index < arts.size()) {
               MysticArt art = arts.get(index);
               if (art.getComponent() != ArtComponent.IMITATE && !art.getComponent().unique()) {
                  if (!player.hasInfiniteMaterials()) {
                     paper.shrink(1);
                  }

                  ItemStack scroll = SpellParchmentItem.write(new ItemStack((ItemLike)ModItems.SPELL_PARCHMENT.get()), art.copy());
                  if (!player.getInventory().add(scroll)) {
                     player.drop(scroll, false);
                  }

                  WhiteTowerFx.on(player, 107, 36);
                  serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
                  AbilityUtil.sendActionBar(
                     player, Component.translatable("ability.lotmcraft.open_source_spells.written", new Object[]{art.getName()}).withColor(9219583)
                  );
               } else {
                  AbilityUtil.sendActionBar(
                     player,
                     Component.translatable("ability.lotmcraft.open_source_spells.forbidden", new Object[]{art.getName()}).withStyle(ChatFormatting.GRAY)
                  );
               }
            } else {
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.open_source_spells.no_art").withStyle(ChatFormatting.GRAY));
            }
         }
      }
   }
}
