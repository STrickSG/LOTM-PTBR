package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CopiedAbilityComponent;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtComponent;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtModifier;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPresets;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPrinciple;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class GrimoireHandler {
   public static final int SAVE = 0;
   public static final int DELETE = 1;
   public static final int EQUIP = 2;
   public static final int INSCRIBE = 3;
   public static final int SCHOOL = 4;
   public static final String GENERALIST = "generalist";
   public static final String SPECIALIST = "specialist";
   public static final float INSCRIBE_COST = 60.0F;
   public static final float EXTRACT_KNOWLEDGE = 40.0F;
   public static final float AFFINITY_GAIN = 0.005F;

   private GrimoireHandler() {
   }

   public static boolean magister(LivingEntity entity) {
      return WhiteTowerUtil.isWhiteTower(entity, 5);
   }

   public static boolean shielded(KnowledgeComponent codex, ArtPrinciple principle) {
      return "generalist".equals(codex.getSchool()) || "specialist".equals(codex.getSchool()) && ArtPrinciple.tagged(codex.getSpecialty(), principle);
   }

   public static float floor(KnowledgeComponent codex, ArtPrinciple principle) {
      if ("generalist".equals(codex.getSchool())) {
         return 0.25F;
      } else {
         return "specialist".equals(codex.getSchool()) && ArtPrinciple.tagged(codex.getSpecialty(), principle) ? 0.5F : 0.0F;
      }
   }

   public static float depth(KnowledgeComponent codex, ArtPrinciple principle) {
      return Math.min(1.0F, Math.max(floor(codex, principle), codex.getDepth(principle.id())));
   }

   public static ArtPrinciple principle(KnowledgeComponent codex, MysticArt art) {
      ArtPrinciple best = null;

      for (ArtPrinciple principle : art.getComponent().principles) {
         if (best == null) {
            best = principle;
         } else {
            boolean known = codex.hasPrinciple(principle.id());
            boolean bestKnown = codex.hasPrinciple(best.id());
            if (known && !bestKnown || known == bestKnown && depth(codex, principle) > depth(codex, best)) {
               best = principle;
            }
         }
      }

      return best;
   }

   public static float depth(KnowledgeComponent codex, MysticArt art) {
      ArtPrinciple principle = principle(codex, art);
      return principle == null ? 0.0F : depth(codex, principle);
   }

   public static float complexity(KnowledgeComponent codex, MysticArt art) {
      return art.complexity(depth(codex, art));
   }

   public static boolean known(KnowledgeComponent codex, ArtComponent component) {
      if (component.principles.isEmpty()) {
         return true;
      } else {
         for (ArtPrinciple principle : component.principles) {
            if (codex.hasPrinciple(principle.id())) {
               return true;
            }
         }

         return false;
      }
   }

   public static int equipped(KnowledgeComponent codex) {
      return (int)codex.getArts().stream().filter(MysticArt::isEquipped).count();
   }

   public static List<MysticArt> equippedArts(LivingEntity entity) {
      return WhiteTowerUtil.codex(entity).getArts().stream().filter(MysticArt::isEquipped).toList();
   }

   public static GrimoireHandler.Source source(LivingEntity entity, ArtPrinciple principle) {
      if (BeyonderData.getSequence(entity) > principle.unlockSequence) {
         return GrimoireHandler.Source.NONE;
      } else {
         KnowledgeComponent codex = WhiteTowerUtil.codex(entity);

         for (Entry<String, Float> entry : codex.getAnalysis().entrySet()) {
            if (!(entry.getValue() < 100.0F)) {
               Ability ability = LOTMCraft.abilityHandler.getById(entry.getKey());
               if (ability != null && ArtPrinciple.of(ability).contains(principle)) {
                  return GrimoireHandler.Source.ANALYSIS;
               }
            }
         }

         for (Entry<String, Float> entryx : codex.getKnowledge().entrySet()) {
            if (entryx.getValue() >= 40.0F && BeyonderData.implementedPathways.contains(entryx.getKey()) && ArtPrinciple.tagged(entryx.getKey(), principle)) {
               return GrimoireHandler.Source.KNOWLEDGE;
            }
         }

         for (CopiedAbilityComponent.CopiedAbilityData data : ((CopiedAbilityComponent)entity.getData(ModAttachments.COPIED_ABILITY_COMPONENT)).getAbilities()) {
            if ("imitation".equals(data.copyType())) {
               Ability ability = LOTMCraft.abilityHandler.getById(data.abilityId());
               if (ability != null && ArtPrinciple.of(ability).contains(principle)) {
                  return GrimoireHandler.Source.IMITATION;
               }
            }
         }

         return GrimoireHandler.Source.NONE;
      }
   }

   public static String validate(LivingEntity entity, MysticArt art, MysticArt previous) {
      int sequence = BeyonderData.getSequence(entity);
      KnowledgeComponent codex = WhiteTowerUtil.codex(entity);
      if (art.getName().isBlank()) {
         return "gui.lotmcraft.grimoire.error.name";
      } else if (!art.getComponent().fits(art.getShape())) {
         return "gui.lotmcraft.grimoire.error.shape";
      } else {
         for (ArtModifier modifier : art.getModifiers()) {
            if (!art.fits(modifier)) {
               return "gui.lotmcraft.grimoire.error.modifier";
            }
         }

         if (art.getModifiers().size() > MysticArt.modifierSlots(sequence)) {
            return "gui.lotmcraft.grimoire.error.slots";
         } else if (known(codex, art.getComponent()) && sequence <= art.getComponent().unlockSequence()
            || previous != null && previous.getComponent() == art.getComponent()) {
            if (art.getComponent() != ArtComponent.IMITATE || !art.getImitate().isEmpty() && ImitationHandler.learned(entity, art.getImitate())) {
               return complexity(codex, art) > MysticArt.complexityCap(sequence) + 0.001F ? "gui.lotmcraft.grimoire.error.complexity" : null;
            } else {
               return "gui.lotmcraft.grimoire.error.imitate";
            }
         } else {
            return "gui.lotmcraft.grimoire.error.principle";
         }
      }
   }

   public static void handle(ServerPlayer player, int action, int index, String text, CompoundTag tag) {
      if (magister(player)) {
         if (action != 4 && WhiteTowerUtil.codex(player).getSchool().isEmpty()) {
            fail(player, Component.translatable("gui.lotmcraft.grimoire.error.school"));
         } else {
            switch (action) {
               case 0:
                  save(player, index, tag);
                  break;
               case 1:
                  delete(player, index);
                  break;
               case 2:
                  equip(player, index);
                  break;
               case 3:
                  ArtPrinciple principle = ArtPrinciple.byId(text);
                  if (principle != null) {
                     inscribe(player, principle);
                  }
                  break;
               case 4:
                  chooseSchool(player, text);
            }
         }
      }
   }

   private static void save(ServerPlayer player, int index, CompoundTag tag) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      List<MysticArt> arts = codex.getArts();
      MysticArt previous = index >= 0 && index < arts.size() ? arts.get(index) : null;
      MysticArt art = MysticArt.load(tag);
      String error = validate(player, art, previous);
      if (error != null) {
         fail(player, Component.translatable(error));
      } else {
         boolean retune = previous != null && art.sameStructure(previous) && art.withinInscription(previous);
         if (retune) {
            art.keepInscription(previous);
         } else {
            if (!player.hasInfiniteMaterials()) {
               int paper = slot(player, Items.PAPER);
               int ink = slot(player, Items.INK_SAC);
               if (paper < 0 || ink < 0) {
                  fail(player, Component.translatable("gui.lotmcraft.grimoire.error.materials"));
                  return;
               }

               player.getInventory().getItem(paper).shrink(1);
               player.getInventory().getItem(ink).shrink(1);
            }

            art.inscribe();
         }

         art.setEquipped(previous != null ? previous.isEquipped() : equipped(codex) < MysticArt.equipLimit(BeyonderData.getSequence(player)));
         if (previous != null) {
            arts.set(index, art);
         } else {
            arts.add(art);
         }

         player.syncData(ModAttachments.KNOWLEDGE);
         player.level()
            .playSound(
               null, player.blockPosition(), retune ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8F, 1.1F
            );
         succeed(player, Component.translatable(retune ? "gui.lotmcraft.grimoire.retuned" : "gui.lotmcraft.grimoire.saved", new Object[]{art.getName()}));
      }
   }

   private static void delete(ServerPlayer player, int index) {
      List<MysticArt> arts = WhiteTowerUtil.codex(player).getArts();
      if (index >= 0 && index < arts.size()) {
         MysticArt removed = arts.remove(index);
         player.syncData(ModAttachments.KNOWLEDGE);
         succeed(player, Component.translatable("gui.lotmcraft.grimoire.deleted", new Object[]{removed.getName()}));
      }
   }

   private static void equip(ServerPlayer player, int index) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      List<MysticArt> arts = codex.getArts();
      if (index >= 0 && index < arts.size()) {
         MysticArt art = arts.get(index);
         if (!art.isEquipped() && equipped(codex) >= MysticArt.equipLimit(BeyonderData.getSequence(player))) {
            fail(player, Component.translatable("gui.lotmcraft.grimoire.error.equip_limit"));
         } else {
            art.setEquipped(!art.isEquipped());
            player.syncData(ModAttachments.KNOWLEDGE);
         }
      }
   }

   private static void inscribe(ServerPlayer player, ArtPrinciple principle) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      if (!codex.hasPrinciple(principle.id())) {
         if (source(player, principle) == GrimoireHandler.Source.NONE) {
            fail(player, Component.translatable("gui.lotmcraft.grimoire.error.extract"));
         } else {
            if (!player.hasInfiniteMaterials()) {
               int slot = ingredientSlot(player, principle);
               if (slot < 0) {
                  fail(player, Component.translatable("gui.lotmcraft.grimoire.error.ingredient"));
                  return;
               }

               if (BeyonderData.getSpirituality(player) < 60.0F) {
                  fail(player, Component.translatable("gui.lotmcraft.grimoire.error.spirituality"));
                  return;
               }

               player.getInventory().getItem(slot).shrink(1);
               BeyonderData.reduceSpirituality(player, 60.0F);
            }

            codex.inscribePrinciple(principle.id());
            player.syncData(ModAttachments.KNOWLEDGE);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
            succeed(player, Component.translatable("gui.lotmcraft.grimoire.inscribed", new Object[]{Component.translatable(principle.key())}));
         }
      }
   }

   private static void chooseSchool(ServerPlayer player, String choice) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      if (codex.getSchool().isEmpty()) {
         if ("generalist".equals(choice)) {
            codex.setSchool("generalist", "");
         } else {
            if (ArtPrinciple.ofPathway(choice).isEmpty()) {
               return;
            }

            codex.setSchool("specialist", choice);
         }

         player.syncData(ModAttachments.KNOWLEDGE);
         player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
         succeed(
            player,
            "generalist".equals(choice)
               ? Component.translatable("gui.lotmcraft.grimoire.school.chosen_generalist")
               : Component.translatable("gui.lotmcraft.grimoire.school.chosen_specialist", new Object[]{WhiteTowerUtil.pathwayName(choice)})
         );
      }
   }

   public static void attune(ServerPlayer player, MysticArt art) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      ArtPrinciple principle = principle(codex, art);
      if (principle != null) {
         codex.setDepth(principle.id(), Math.min(1.0F, depth(codex, principle) + 0.005F));
         ArtPrinciple opposite = principle.opposite();
         if (opposite != null && !shielded(codex, opposite)) {
            codex.setDepth(opposite.id(), Math.max(0.0F, codex.getDepth(opposite.id()) - 0.005F));
         }

         player.syncData(ModAttachments.KNOWLEDGE);
      }
   }

   public static int ingredientSlot(Player player, ArtPrinciple principle) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).getItem() instanceof PotionIngredient ingredient
            && WhiteTowerUtil.pathways(ingredient).stream().anyMatch(pathway -> ArtPrinciple.tagged(pathway, principle))) {
            return i;
         }
      }

      return -1;
   }

   private static int slot(Player player, Item item) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).is(item)) {
            return i;
         }
      }

      return -1;
   }

   private static void fail(ServerPlayer player, Component message) {
      AbilityUtil.sendActionBar(player, message.copy().withStyle(ChatFormatting.RED));
   }

   private static void succeed(ServerPlayer player, Component message) {
      AbilityUtil.sendActionBar(player, message.copy().withColor(9219583));
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 40 == 0 && magister(player)) {
         KnowledgeComponent codex = WhiteTowerUtil.codex(player);
         if (codex.hasPresets() && !codex.hasProphetPresets() && WhiteTowerUtil.isWhiteTower(player, 4) && !codex.getSchool().isEmpty()) {
            int count = ArtPresets.grantProphet(player, codex);
            codex.setProphetPresets(true);
            player.syncData(ModAttachments.KNOWLEDGE);
            player.sendSystemMessage(Component.translatable("gui.lotmcraft.grimoire.prophet_presets", new Object[]{count}).withColor(9219583));
         } else if (!codex.hasPresets()) {
            int count = ArtPresets.grant(player, codex);
            codex.setPresets(true);
            player.syncData(ModAttachments.KNOWLEDGE);
            player.sendSystemMessage(Component.translatable("gui.lotmcraft.grimoire.presets", new Object[]{count}).withColor(9219583));
         }
      }
   }

   public static enum Source {
      NONE,
      ANALYSIS,
      KNOWLEDGE,
      IMITATION;
   }
}
