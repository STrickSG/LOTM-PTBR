package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ReconstructionTracker;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DeductionCardPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class DeductionAbility extends Ability {
   public static final int RANGE = 24;
   public static final float KNOWLEDGE_NEEDED = 20.0F;
   private static final Set<String> DECEIVERS = Set.of("fool", "error");
   private static final Map<UUID, Integer> SCANNED = new ConcurrentHashMap<>();

   public DeductionAbility(String id) {
      super(id, 3.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
      this.isHoldable(30, new int[0]);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 8));
   }

   @Override
   protected float getSpiritualityCost() {
      return 6.0F;
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (entity instanceof ServerPlayer player) {
         LivingEntity target = ReconstructionAbility.aimed(player) != null ? null : AbilityUtil.getTargetEntity(player, 24, 1.5F);
         int id = target == null ? -1 : target.getId();
         Integer last = SCANNED.put(player.getUUID(), id);
         if (last == null || last != id || ticks <= 1) {
            WhiteTowerFx.endHold(player);
            if (target != null) {
               WhiteTowerFx.holdOn(player, target, ticks, holdTime, 91);
            }
         }
      }
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      SCANNED.remove(entity.getUUID());
      WhiteTowerFx.endHold(entity);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      SCANNED.remove(entity.getUUID());
      WhiteTowerFx.endHold(entity);
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         ReconstructionAbility.Aim aim = ReconstructionAbility.aimed(player);
         if (aim != null) {
            ReconstructionTracker.State state = ReconstructionTracker.state(aim.ghost(), aim.time());
            if (state == null) {
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_record").withStyle(ChatFormatting.GRAY));
            } else {
               revealPast(serverLevel, player, aim.ghost(), state, aim.time());
            }
         } else {
            LivingEntity target = AbilityUtil.getTargetEntity(player, 24, 1.5F);
            if (target == null) {
               AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
            } else {
               reveal(serverLevel, player, target, false);
               WhiteTowerFx.flare(serverLevel, WhiteTowerFx.chest(target), 0.5F, 0);
            }
         }
      }
   }

   public static void reveal(ServerLevel serverLevel, ServerPlayer player, LivingEntity target, boolean cognize) {
      boolean resists = cognize
         && BeyonderData.isBeyonder(target)
         && BeyonderData.getSequence(target) <= 2
         && BeyonderData.getSequence(target) < BeyonderData.getSequence(player);
      boolean full = cognize && !resists;
      boolean hidden = !full && ConcealmentAbility.shrouded(target);
      DeductionAbility.Line line = hidden
         ? new DeductionAbility.Line(Component.translatable("gui.lotmcraft.deduction.hidden").withStyle(ChatFormatting.DARK_GRAY), 9219583)
         : pathway(player, target.getUUID(), BeyonderData.isBeyonder(target) ? BeyonderData.getPathway(target) : null, BeyonderData.getSequence(target), full);
      List<Component> effects = new ArrayList<>();
      if (hidden) {
         effects.add(Component.translatable("gui.lotmcraft.deduction.hidden").withStyle(ChatFormatting.DARK_GRAY));
      } else {
         for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.isVisible() || effect.showIcon()) {
               effects.add(effectLine(serverLevel, effect, effect.getDuration()));
            }
         }
      }

      List<Component> cooldowns = (List<Component>)(!hidden && BeyonderData.getSequence(player) <= 6
         ? cooldownLines(serverLevel, ((AbilityCooldownComponent)target.getData(ModAttachments.COOLDOWN_COMPONENT)).getCooldowns())
         : new ArrayList<>());
      List<ItemStack> equipment = new ArrayList<>();
      List<ItemStack> hands = new ArrayList<>();
      List<ItemStack> items = new ArrayList<>();
      if (!hidden) {
         for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            equipment.add(target.getItemBySlot(slot).copy());
         }

         hands.add(target.getMainHandItem().copy());
         hands.add(target.getOffhandItem().copy());
         if (target instanceof Player owner) {
            owner.getInventory().items.forEach(stack -> items.add(stack.copy()));
         } else if (target instanceof InventoryCarrier carrier) {
            carrier.getInventory().getItems().forEach(stack -> items.add(stack.copy()));
         }
      }

      PacketHandler.sendToPlayer(
         player,
         new DeductionCardPacket(
            target.getDisplayName(),
            target.getHealth(),
            target.getMaxHealth(),
            target.getArmorValue(),
            equipment,
            hands,
            items,
            line.text(),
            effects,
            line.color(),
            cooldowns
         )
      );
      serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.5F, 1.4F);
   }

   public static void revealPast(ServerLevel serverLevel, ServerPlayer player, UUID uuid, ReconstructionTracker.State state, long time) {
      int elapsed = (int)Math.max(0L, time - state.time());
      DeductionAbility.Line line = pathway(player, uuid, state.pathway(), state.sequence(), false);
      List<Component> effects = new ArrayList<>();

      for (MobEffectInstance effect : state.effects()) {
         if (effect.isInfiniteDuration() || effect.getDuration() > elapsed) {
            effects.add(effectLine(serverLevel, effect, effect.getDuration() - elapsed));
         }
      }

      List<Component> cooldowns = new ArrayList<>();
      if (BeyonderData.getSequence(player) <= 6) {
         Map<String, Integer> remaining = new HashMap<>();
         state.cooldowns().forEach((id, ticks) -> {
            if (ticks - elapsed > 0) {
               remaining.put(id, ticks - elapsed);
            }
         });
         cooldowns = cooldownLines(serverLevel, remaining);
      }

      PacketHandler.sendToPlayer(
         player,
         new DeductionCardPacket(
            state.name(),
            state.health(),
            state.maxHealth(),
            state.armor(),
            new ArrayList<>(state.equipment()),
            new ArrayList<>(state.hands()),
            new ArrayList<>(state.items()),
            line.text(),
            effects,
            line.color(),
            cooldowns
         )
      );
      serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.5F, 1.4F);
   }

   private static DeductionAbility.Line pathway(ServerPlayer player, UUID uuid, String real, int sequence, boolean full) {
      if (real == null) {
         return new DeductionAbility.Line(Component.translatable("gui.lotmcraft.deduction.mundane"), 9219583);
      } else {
         int color = 9219583;
         Component text;
         if (!full && WhiteTowerUtil.codex(player).getKnowledge(real) < 20.0F) {
            text = Component.translatable("gui.lotmcraft.deduction.unknown");
         } else {
            String shown = !full && deceives(player, sequence, real) ? fake(uuid, real) : real;
            text = WhiteTowerUtil.pathwayName(shown);
            color = WhiteTowerUtil.pathwayColor(shown);
         }

         if (BeyonderData.getSequence(player) <= 4) {
            text = text.copy().append(Component.translatable("gui.lotmcraft.deduction.sequence", new Object[]{sequence}));
         }

         return new DeductionAbility.Line(text, color);
      }
   }

   private static Component effectLine(ServerLevel level, MobEffectInstance effect, int duration) {
      MutableComponent line = ((MobEffect)effect.getEffect().value()).getDisplayName().copy();
      if (effect.getAmplifier() > 0) {
         line.append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
      }

      if (!effect.isInfiniteDuration()) {
         line.append(" (" + StringUtil.formatTickDuration(duration, level.tickRateManager().tickrate()) + ")");
      }

      return line;
   }

   private static List<Component> cooldownLines(ServerLevel level, Map<String, Integer> cooldowns) {
      List<Entry<String, Integer>> active = new ArrayList<>(cooldowns.entrySet());
      active.removeIf(entry -> entry.getValue() <= 0);
      active.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
      List<Component> lines = new ArrayList<>();

      for (Entry<String, Integer> entry : active) {
         lines.add(
            Component.translatable("lotmcraft." + entry.getKey())
               .append(" (" + StringUtil.formatTickDuration(entry.getValue(), level.tickRateManager().tickrate()) + ")")
         );
      }

      return lines;
   }

   private static boolean deceives(LivingEntity caster, int sequence, String pathway) {
      return DECEIVERS.contains(pathway) && sequence <= BeyonderData.getSequence(caster);
   }

   private static String fake(UUID uuid, String real) {
      List<String> options = new ArrayList<>(BeyonderData.implementedPathways);
      options.remove(real);
      return options.get(Math.floorMod(uuid.hashCode(), options.size()));
   }

   private record Line(Component text, int color) {
   }
}
