package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ArtifactSealingAbility extends Ability {
    public ArtifactSealingAbility(String id) {
        super(id, 5.0f);
        this.canBeUsedByNPC = false;
        this.canBeCopied = false;
        this.cannotBeStolen = true;
        this.canBeReplicated = false;
        this.canBeUsedInArtifact = false;
        this.canBeShared = false;
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("death", 4, "door", 2, "darkness", 4, "visionary", 2, "error", 2, "paragon",4));
    }

    public static boolean canSeal(String pathway, int casterSequence, int artifactSequence) {
        return switch (pathway) {
            case "death","darkness","error","visionary","paragon" -> artifactSequence > casterSequence;
            case "door" -> artifactSequence >= casterSequence - 1;
            default -> false;
        };
    }

    public static int sealSeconds(int casterSequence) {
        return 60 * Math.max(1, 10 - casterSequence);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;

        ItemStack stack = ItemStack.EMPTY;
        int sequence = 0;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof SealedArtifactItem && held.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                stack = held;
                sequence = held.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence();
                break;
            }
            if (held.getItem() instanceof BeyonderCharacteristicItem characteristic) {
                stack = held;
                sequence = characteristic.getSequence();
                break;
            }
        }
        if (stack.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.artifact_sealing.no_artifact").withColor(0xBFA7FF));
            return;
        }

        if (!player.isCreative() && !canSeal(BeyonderData.getPathway(player, true), BeyonderData.getSequence(player, false, true), sequence)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.artifact_sealing.too_strong").withColor(0xBFA7FF));
            return;
        }

        boolean sealed = ArtifactInfluenceHandler.isSealed(stack);
        int seconds = sealSeconds(BeyonderData.getSequence(player, false, true));
        if (sealed) ArtifactInfluenceHandler.breakTimedSeal(stack);
        else {
            stack.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
            stack.set(ModDataComponents.SEALED_UNTIL, level.getGameTime() + seconds * 20L);
        }

        AbilityUtil.sendActionBar(player, (sealed ? Component.translatable("ability.lotmcraft.artifact_sealing.unsealed") : Component.translatable("ability.lotmcraft.artifact_sealing.sealed", seconds)).withColor(0xBFA7FF));
        ParticleUtil.spawnParticles((ServerLevel) level, sealed ? ParticleTypes.SOUL : ParticleTypes.ENCHANT, player.position().add(0, 1, 0), 60, 0.6, 0.05);
        level.playSound(null, player.blockPosition(), sealed ? SoundEvents.CHAIN_BREAK : SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0f, 0.7f);
    }
}
