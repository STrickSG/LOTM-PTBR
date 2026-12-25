package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.item.custom.hermit.CardOfBlasphemyItem;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CardOfBlasphemyAbility extends SelectableAbility {
   public static final int SYMBOLS = 500;
   public static final int KNOWLEDGE = 1000;
   private static final String NONE = "ability.lotmcraft.card_of_blasphemy.none";

   public CardOfBlasphemyAbility(String id) {
      super(id, 30.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.doesNotIncreaseDigestion = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1500.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.card_of_blasphemy.none"};
   }

   private static List<String> complete(LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      List<String> out = new ArrayList<>();
      data.symbols().entrySet().stream().filter(e -> e.getValue() >= 500).map(Entry::getKey).sorted().forEach(out::add);
      return out;
   }

   @Override
   public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
      List<String> list = complete(entity);
      return list.isEmpty() ? new String[]{"ability.lotmcraft.card_of_blasphemy.none"} : list.stream().map(p -> "lotm.pathway." + p).toArray(String[]::new);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         List list = complete(entity);
         if (index >= 0 && index < list.size()) {
            String pathway = (String)list.get(index);
            HermitComponent data = HermitUtil.data(entity);
            HermitWorldData world = HermitWorldData.get(serverLevel.getServer());
            if (world.cardExists(pathway)) {
               HermitUtil.warn(entity, "lotm.hermit.card.exists", Component.translatable("lotm.pathway." + pathway));
               this.refund(entity);
            } else if (CardOfBlasphemyItem.carriesCard(player)) {
               HermitUtil.warn(entity, "lotm.hermit.card.holding");
               this.refund(entity);
            } else if (data.knowledge() < 1000) {
               HermitUtil.warn(entity, "lotm.hermit.card.knowledge", 1000);
               this.refund(entity);
            } else {
               data.setKnowledge(data.knowledge() - 1000);
               HermitUtil.sync(entity);
               world.markCard(pathway);
               int color = CardOfBlasphemyItem.color(pathway) & 16777215;
               HermitFieldEntity card = HermitFieldEntity.spawn(serverLevel, 27, entity.getEyePosition().add(entity.getLookAngle().scale(1.2)), 1.0F, 50)
                  .owner(entity)
                  .data(color);
               card.setDest(entity.getLookAngle());
               serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.2F, 0.5F);
               serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.7F);
               ServerScheduler.scheduleDelayed(45, () -> {
                  ItemStack stack = CardOfBlasphemyItem.of(pathway);
                  if (!player.getInventory().add(stack)) {
                     player.drop(stack, false);
                  }

                  FxHandler.play(serverLevel, "hermit_knowledge_settle", card.position(), 0.8);
                  serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.5F);
               }, serverLevel);
               HermitUtil.message(entity, "lotm.hermit.card.created", Component.translatable("lotm.pathway." + pathway));
               HermitUtil.act(entity, "create_card");
            }
         } else {
            HermitUtil.warn(entity, "lotm.hermit.card.no_pathway", 500);
            this.refund(entity);
         }
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }
}
