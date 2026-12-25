package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtCaster;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtComponent;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtFx;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtModifier;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.GrimoireHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenGrimoirePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class MysticArtsAbility extends SelectableAbility {
   public static final String ID = "mystic_arts_ability";
   public static final String INCANTATION_FX = "mystic_art_incantation";
   public static final int INCANTATION_TICKS = 40;
   public static final int PULSE_TICKS = 10;
   public static final float PULSE_COST = 0.5F;
   private final Map<UUID, MysticArtsAbility.Channel> channels = new HashMap<>();
   private final Map<UUID, UUID> incantations = new HashMap<>();

   public MysticArtsAbility(String id) {
      super(id, 0.5F);
      this.isHoldable(40, new int[0]);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.optimalDistance = 12.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.mystic_arts.open_grimoire"};
   }

   @Override
   public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
      List<MysticArt> arts = GrimoireHandler.equippedArts(entity);
      return arts.isEmpty() ? this.getAllAbilityNames() : arts.stream().map(MysticArt::getName).toArray(String[]::new);
   }

   private static MysticArt art(LivingEntity entity, int index) {
      List<MysticArt> arts = GrimoireHandler.equippedArts(entity);
      return index >= 0 && index < arts.size() ? arts.get(index) : null;
   }

   private static int incantation(MysticArt art) {
      return art.has(ArtModifier.INCANTATION) ? 40 : 0;
   }

   private static int channelTicks(MysticArt art) {
      return Math.max(10, Math.round(art.value("channeled", "duration") * 20.0F));
   }

   @Override
   public int getHoldTime(LivingEntity entity, int subIndex) {
      if (entity.isShiftKeyDown()) {
         return 0;
      } else {
         MysticArt art = art(entity, subIndex >= 0 ? subIndex : this.getSelectedAbilityIndex(entity.getUUID()));
         return art == null ? 0 : incantation(art) + (art.has(ArtModifier.CHANNELED) ? channelTicks(art) : 0);
      }
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      MysticArt art = art(entity, subIndex);
      if (art == null) {
         return;
      }

      int incantation = incantation(art);
      if (art.has(ArtModifier.CHANNELED) && entity instanceof ServerPlayer player) {
         this.channel(level, player, subIndex, ticks, holdTime, incantation);
      }

      if (ticks > incantation) {
         return;
      }

      if (ticks == 1) {
         ArtFx.stopAura(level, this.incantations.put(entity.getUUID(), ArtFx.aura(level, art, "mystic_art_incantation", entity)));
         level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
      }
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      ArtFx.stopAura(level, this.incantations.remove(entity.getUUID()));
      MysticArtsAbility.Channel channel = this.channels.remove(entity.getUUID());
      if (channel != null && channel.active && entity instanceof ServerPlayer player) {
         this.finish(player, channel);
      }
   }

   private void channel(ServerLevel level, ServerPlayer player, int index, int ticks, int holdTime, int incantation) {
      UUID id = player.getUUID();
      MysticArtsAbility.Channel channel = this.channels.get(id);
      if (channel != null && ticks < channel.ticks) {
         this.channels.remove(id);
         ArtFx.stopAura(level, channel.fx);
         channel = null;
      }

      if (ticks < Math.max(1, incantation)) {
         return;
      }

      if (channel == null) {
         this.channels.put(id, new MysticArtsAbility.Channel(index, ticks));
         this.addSubAbilityOverride(player, index);
         this.useAbility(level, player);
         this.castedSubAbility.remove(id);
         return;
      }

      channel.ticks = ticks;
      if (!channel.active) {
         return;
      }

      MysticArt art = art(player, channel.index);
      long now = level.getGameTime();
      if (art == null || !art.has(ArtModifier.CHANNELED) || ticks >= holdTime || now - channel.start >= channelTicks(art)) {
         this.finish(player, channel);
         return;
      }

      if (now - channel.last >= 10L) {
         this.pulse(level, player, art, channel, now);
      }
   }

   private void pulse(ServerLevel level, ServerPlayer player, MysticArt art, MysticArtsAbility.Channel channel, long now) {
      channel.last = now;
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      float complexity = GrimoireHandler.complexity(codex, art);
      float cost = MysticArt.cost(complexity) * BeyonderData.getSpiritualityCostMultiplier() * 0.5F;
      Component error = this.check(player, art, complexity, cost);
      if (error != null) {
         AbilityUtil.sendActionBar(player, error.copy().withStyle(ChatFormatting.GRAY));
         this.finish(player, channel);
         return;
      }

      if (ArtCaster.cast(level, player, art, GrimoireHandler.depth(codex, art), this.multiplier(player), art.has(ArtModifier.INCANTATION))
         && !player.hasInfiniteMaterials()) {
         BeyonderData.reduceSpirituality(player, cost);
      }
   }

   private void finish(ServerPlayer player, MysticArtsAbility.Channel channel) {
      channel.active = false;
      ArtFx.stopAura(player.serverLevel(), channel.fx);
      MysticArt art = art(player, channel.index);
      if (art != null) {
         AbilityCooldownComponent cooldowns = (AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT);
         cooldowns.setCooldown(this.getId(), MysticArt.cooldown(GrimoireHandler.complexity(WhiteTowerUtil.codex(player), art)));
         AbilityCooldownComponent.syncToClient(player);
         GrimoireHandler.attune(player, art);
      }
   }

   private Component check(ServerPlayer player, MysticArt art, float complexity, float cost) {
      if (complexity > MysticArt.complexityCap(BeyonderData.getSequence(player)) + 0.001F) {
         return Component.translatable("ability.lotmcraft.mystic_arts.too_complex", new Object[]{art.getName()});
      } else if (art.getComponent() == ArtComponent.IMITATE && !ImitationHandler.learned(player, art.getImitate())) {
         return Component.translatable("gui.lotmcraft.grimoire.error.imitate");
      } else {
         boolean free = player.hasInfiniteMaterials();
         if (art.has(ArtModifier.INCANTATION) && !free && !material(player, art.getMaterial())) {
            return Component.translatable(
               "ability.lotmcraft.mystic_arts.no_material", new Object[]{Component.translatable("gui.lotmcraft.grimoire.material." + art.getMaterial())}
            );
         } else {
            return !free && BeyonderData.getSpirituality(player) < cost
               ? Component.translatable("ability.lotmcraft.mystic_arts.no_spirituality", new Object[]{Math.round(cost)})
               : null;
         }
      }
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         KnowledgeComponent codex = WhiteTowerUtil.codex(player);
         MysticArt art = art(player, index);
         if (art != null && !player.isShiftKeyDown()) {
            boolean channeled = art.has(ArtModifier.CHANNELED);
            MysticArtsAbility.Channel channel = this.channels.get(player.getUUID());
            if (!channeled || channel != null && !channel.active) {
               float complexity = GrimoireHandler.complexity(codex, art);
               float cost = MysticArt.cost(complexity) * BeyonderData.getSpiritualityCostMultiplier() * (channeled ? 0.5F : 1.0F);
               Component error = this.check(player, art, complexity, cost);
               if (error != null) {
                  this.fail(player, error);
               } else {
                  boolean delivered = ArtCaster.cast(
                     serverLevel, player, art, GrimoireHandler.depth(codex, art), this.multiplier(player), art.has(ArtModifier.INCANTATION)
                  );
                  if (!delivered && !channeled) {
                     this.fail(player, Component.translatable("ability.lotmcraft.mystic_arts.no_target"));
                  } else {
                     if (delivered && !player.hasInfiniteMaterials()) {
                        BeyonderData.reduceSpirituality(player, cost);
                     }

                     if (channeled) {
                        channel.active = true;
                        channel.start = serverLevel.getGameTime();
                        channel.last = channel.start;
                        channel.fx = ArtFx.aura(serverLevel, art, "mystic_art_channel", player);
                        this.reset(player);
                     } else {
                        AbilityCooldownComponent cooldowns = (AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT);
                        cooldowns.setCooldown(this.getId(), MysticArt.cooldown(complexity));
                        AbilityCooldownComponent.syncToClient(player);
                        GrimoireHandler.attune(player, art);
                     }
                  }
               }
            } else {
               this.reset(player);
            }
         } else {
            this.reset(player);
            PacketHandler.sendToPlayer(player, new OpenGrimoirePacket(art == null ? -1 : codex.getArts().indexOf(art)));
         }
      }
   }

   private void fail(ServerPlayer player, Component message) {
      this.reset(player);
      AbilityUtil.sendActionBar(player, message.copy().withStyle(ChatFormatting.GRAY));
   }

   private void reset(ServerPlayer player) {
      ((AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT)).setCooldown(this.getId(), 0);
      AbilityCooldownComponent.syncToClient(player);
   }

   public static boolean material(Player player, String material) {
      ItemStack stack = player.getOffhandItem();

      return switch (material) {
         case "gold" -> stack.is(Items.GOLD_INGOT) || stack.is(Items.GOLD_NUGGET) || stack.is(Items.GOLD_BLOCK);
         case "silver" -> stack.is((Item)ModItems.MYSTERIOUS_SILVER_PLATE.get());
         default -> stack.is((Item)ModItems.MIRROR.get());
      };
   }

   private static final class Channel {
      private final int index;
      private int ticks;
      private boolean active;
      private long start;
      private long last;
      private UUID fx;

      private Channel(int index, int ticks) {
         this.index = index;
         this.ticks = ticks;
      }
   }
}
