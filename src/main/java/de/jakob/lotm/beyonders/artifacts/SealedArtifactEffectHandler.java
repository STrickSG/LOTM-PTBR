package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.death.UndyingSealAbility;
import de.jakob.lotm.beyonders.abilities.error.ParasitationAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Handles the negative effects of sealed artifacts on players
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SealedArtifactEffectHandler {
    private static final int UNSEALED_MIN_SECONDS = 5;
    private static final int UNSEALED_MAX_SECONDS = 10;
    private static final int SEALED_MIN_SECONDS = 30;
    private static final int SEALED_MAX_SECONDS = 60;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();

        // Only process on server side
        if (player.level().isClientSide()) {
            return;
        }

        // Undying Seal — suppress all negative effects while active
        if (UndyingSealAbility.isSealed(player.getUUID(), player.level().getGameTime())) {
            return;
        }

        boolean overexposed = ArtifactInfluenceHandler.isOverexposed(player);
        int amplification = ArtifactInfluenceHandler.amplification(player);
        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!ArtifactInfluenceHandler.isArtifact(stack) || !pulse(player, stack, now)) continue;
            if (LivingArtifacts.blocksNegatives(stack)) continue;

            // Worms of a Trojan Horse living inside the artifact keep most of its backlash away from their host
            if (ParasitationAbility.isArtifactParasitizedBy(stack, player) && player.getRandom().nextInt(4) != 0) continue;
            if (AppraisalPassiveAbility.immuneTo(player, stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence())) continue;

            boolean mainHand = i == inventory.selected;
            boolean inHand = mainHand || i == Inventory.SLOT_OFFHAND;
            boolean inHotbar = inHand || i < Inventory.getSelectionSize();
            applyNegativeEffects(player, stack, mainHand, inHand || overexposed, inHotbar || overexposed, amplification);
        }
    }

    private static boolean pulse(Player player, ItemStack stack, long now) {
        boolean sealed = ArtifactInfluenceHandler.isSealed(stack);
        int min = sealed ? SEALED_MIN_SECONDS : UNSEALED_MIN_SECONDS;
        int max = sealed ? SEALED_MAX_SECONDS : UNSEALED_MAX_SECONDS;
        if (LivingArtifacts.moodLevel(stack) == LivingArtifacts.Mood.LOW) {
            min = Math.max(1, min / 2);
            max = Math.max(min + 1, max / 2);
        }
        long next = now + 20L * (min + player.getRandom().nextInt(max - min + 1));
        Long scheduled = stack.get(ModDataComponents.SEALED_ARTIFACT_NEXT_PULSE);
        if (scheduled != null && now < scheduled && scheduled - now <= 20L * max) return false;
        stack.set(ModDataComponents.SEALED_ARTIFACT_NEXT_PULSE, next);
        return scheduled != null && now >= scheduled;
    }

    private static void applyNegativeEffects(Player player, ItemStack stack, boolean mainHand, boolean handEffects, boolean hotBarEffects, int amplification) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.negativeEffect() == null) {
            return;
        }

        boolean sealed = ArtifactInfluenceHandler.isSealed(stack);
        for (NegativeEffect effect : data.negativeEffect()) {
            NegativeEffect.NegativeEffectType type = effect.getType();
            if (NegativeEffect.useOnlyTick.contains(type)) continue;
            if (NegativeEffect.handOnlyTick.contains(type) && !handEffects) continue;
            if (NegativeEffect.hotBarOnlyTick.contains(type) && !hotBarEffects) continue;
            effect.apply(player, mainHand, List.of(data.pathway()), sealed, amplification);
        }
    }
}
