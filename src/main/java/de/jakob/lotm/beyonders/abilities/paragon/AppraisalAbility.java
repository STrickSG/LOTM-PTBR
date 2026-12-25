package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.artifacts.NegativeEffect;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AppraisalAbility extends Ability {
    private static final double RANGE = 8;
    private static final int COLOR = 0xFFF58E40;

    public AppraisalAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        ItemStack stack = lookedAtItem(player);
        if (stack.isEmpty()) stack = player.getItemInHand(InteractionHand.OFF_HAND);
        if (stack.isEmpty()) stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.appraisal.nothing").withColor(COLOR));
            return;
        }
        appraise(player, stack);
        ParagonVfx.hologram(player, stack);
        level.playSound(null, player.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1f, 1.2f);
    }

    private static ItemStack lookedAtItem(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        ItemStack best = ItemStack.EMPTY;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : player.level().getEntities(player, player.getBoundingBox().expandTowards(player.getLookAngle().scale(RANGE)).inflate(1),
                candidate -> candidate instanceof ItemEntity || candidate instanceof ItemFrame)) {
            Optional<Vec3> hit = candidate.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isEmpty()) continue;
            double distance = hit.get().distanceToSqr(eye);
            if (distance >= bestDistance) continue;
            ItemStack stack = candidate instanceof ItemEntity item ? item.getItem() : ((ItemFrame) candidate).getItem();
            if (stack.isEmpty()) continue;
            bestDistance = distance;
            best = stack;
        }
        return best;
    }

    private static Component pathway(String pathway) {
        return Component.translatable("lotm.pathway." + pathway);
    }

    private static Component sequenceName(String pathway, int sequence) {
        return BeyonderData.pathwayInfos.containsKey(pathway)
                ? Component.translatable("lotm.sequence." + BeyonderData.pathwayInfos.get(pathway).getRawSequenceName(sequence))
                : Component.literal(String.valueOf(sequence));
    }

    private static void line(ServerPlayer player, Component text) {
        AbilityUtil.sendChat(player, Component.literal(" - ").withColor(COLOR).append(text.copy().withStyle(ChatFormatting.GRAY)));
    }

    private static void appraise(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof SealedArtifactItem && stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)
                && !player.isCreative() && BeyonderData.getSequence(player, false, true) > stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence()) {
            AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.appraisal.too_strong").withStyle(ChatFormatting.RED));
            boolean corrupted = CorruptedCharacteristics.isCorrupted(stack);
            line(player, Component.translatable(corrupted ? "ability.lotmcraft.appraisal.feels_corrupted" : "ability.lotmcraft.appraisal.feels_clean")
                    .withStyle(corrupted ? ChatFormatting.RED : ChatFormatting.GRAY));
            line(player, Component.translatable(ArtifactInfluenceHandler.isSealed(stack) ? "ability.lotmcraft.appraisal.sealed" : "ability.lotmcraft.appraisal.unsealed"));
            return;
        }

        AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.appraisal.header", stack.getHoverName()).withColor(COLOR));

        if (stack.getItem() instanceof SealedArtifactItem && stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
            SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
            stack.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
            line(player, Component.translatable("ability.lotmcraft.appraisal.artifact", pathway(data.pathway()), data.sequence(), SealedArtifactHandler.getGrade(data.sequence())));
            line(player, Component.translatable(ArtifactInfluenceHandler.isSealed(stack) ? "ability.lotmcraft.appraisal.sealed" : "ability.lotmcraft.appraisal.unsealed"));
            MutableComponent abilities = Component.empty();
            for (int i = 0; i < data.abilities().size(); i++) {
                if (i > 0) abilities.append(", ");
                abilities.append(Component.translatable("lotmcraft." + data.abilities().get(i).getId()));
            }
            line(player, Component.translatable("ability.lotmcraft.appraisal.abilities", data.abilities().isEmpty() ? Component.literal("-") : abilities));
            MutableComponent negatives = Component.empty();
            List<NegativeEffect> effects = data.negativeEffect();
            for (int i = 0; i < effects.size(); i++) {
                if (i > 0) negatives.append(", ");
                negatives.append(effects.get(i).getDisplayName());
            }
            line(player, Component.translatable("ability.lotmcraft.appraisal.negatives", effects.isEmpty() ? Component.literal("-") : negatives));
        }
        else if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic) {
            line(player, Component.translatable("ability.lotmcraft.appraisal.characteristic", sequenceName(characteristic.getPathway(), characteristic.getSequence()), pathway(characteristic.getPathway()), characteristic.getSequence()));
            if (ArtifactInfluenceHandler.isSealed(stack)) line(player, Component.translatable("ability.lotmcraft.appraisal.sealed"));
        }
        else if (stack.getItem() instanceof BeyonderPotion potion) {
            line(player, Component.translatable("ability.lotmcraft.appraisal.potion", sequenceName(potion.getPathway(), potion.getSequence()), pathway(potion.getPathway()), potion.getSequence()));
        }
        else if (stack.getItem() instanceof PotionRecipeItem recipeItem) {
            PotionRecipe recipe = recipeItem.getRecipe();
            if (recipe == null) line(player, Component.translatable("ability.lotmcraft.appraisal.recipe_unknown"));
            else line(player, Component.translatable("ability.lotmcraft.appraisal.recipe", sequenceName(recipe.potion().getPathway(), recipe.potion().getSequence()), pathway(recipe.potion().getPathway()), recipe.potion().getSequence()));
        }

        CorruptedCharacteristics.Corruption corruption = CorruptedCharacteristics.read(stack);
        if (corruption != null) {
            line(player, Component.translatable("ability.lotmcraft.appraisal.corrupted", pathway(corruption.pathway()), corruption.tier().name()).withStyle(ChatFormatting.RED));
        }
        else if (CorruptedCharacteristics.hasStamp(stack)) {
            line(player, Component.translatable("ability.lotmcraft.appraisal.clean"));
        }

        if (stack.isDamageableItem()) {
            line(player, Component.translatable("ability.lotmcraft.appraisal.durability", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
        }
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchantments.isEmpty()) {
            MutableComponent list = Component.empty();
            boolean first = true;
            for (var entry : enchantments.entrySet()) {
                if (!first) list.append(", ");
                first = false;
                Holder<Enchantment> enchantment = entry.getKey();
                list.append(Enchantment.getFullname(enchantment, entry.getIntValue()));
            }
            line(player, Component.translatable("ability.lotmcraft.appraisal.enchantments", list));
        }
    }
}
