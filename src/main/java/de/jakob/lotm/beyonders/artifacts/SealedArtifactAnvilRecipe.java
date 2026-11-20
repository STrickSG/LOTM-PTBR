package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import java.util.Random;

/**
 * Handles anvil recipes for creating sealed artifacts
 */
@EventBusSubscriber
public class SealedArtifactAnvilRecipe {
    private static final float BASE_FAIL_CHANCE = 0.7f;
    private static final float FAIL_CHANCE_PER_SEQUENCE = 0.12f;
    private static final float MIN_FAIL_CHANCE = 0.05f;
    private static final float MAX_FAIL_CHANCE = 0.9f;

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        if (!(right.getItem() instanceof BeyonderCharacteristicItem characteristic)) {
            return;
        }

        if (right.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("VoidSummonTime")) {
            return;
        }

        boolean typedBase = SealedArtifactHandler.isTypedBaseItem(left.getItem());
        if (!typedBase && !SealedArtifactHandler.isValidBaseItem(left.getItem())) {
            return;
        }

        if (!typedBase && !SealedArtifactHandler.isBaseForGrade(SealedArtifactHandler.getBaseTypeName(left.getItem()), SealedArtifactHandler.getGrade(characteristic.getSequence()))) {
            return;
        }

        ItemStack result = switch (SealedArtifactHandler.getBaseTypeName(left.getItem())) {
            case "gem" -> new ItemStack(ModItems.SEALED_ARTIFACT_GEM);
            case "star" -> new ItemStack(ModItems.SEALED_ARTIFACT_STAR);
            case "bell" -> new ItemStack(ModItems.SEALED_ARTIFACT_BELL);
            case "chain" -> new ItemStack(ModItems.SEALED_ARTIFACT_CHAIN);
            default -> new ItemStack(ModItems.SEALED_ARTIFACT);
        };

        if (left.getCount() > 1) {
            event.setCanceled(true);
            return;
        }

        // Store the base type for display
        String baseType = SealedArtifactHandler.getBaseTypeName(left.getItem());
        result.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, baseType);

        // Generate sealed artifact data
        //SealedArtifactData data = SealedArtifactHandler.createSealedArtifactData(characteristic, baseType);
        //result.set(ModDataComponents.SEALED_ARTIFACT_DATA, data);

        // Initialize selected ability index
        result.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        result.set(ModDataComponents.SEALED_ARTIFACT_BONDED, BuiltInRegistries.ITEM.getKey(left.getItem()).toString());
        result.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(left.getItem(), new Random(event.getPlayer().getRandom().nextLong())));

        result.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, baseType);

        result.set(ModDataComponents.SEALED_ARTIFACT_GENERATED_SEQ, characteristic.getSequence());
        result.set(ModDataComponents.SEALED_ARTIFACT_GENERATED_PATH, characteristic.getPathway());

        result.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, false);
        CorruptedCharacteristics.copy(right, result);

        var level = event.getPlayer().level();
        if(!level.isClientSide)
            result.set(ModDataComponents.SEALED_ARTIFACT_GENERATED_FAILED,
                isFailed((ServerLevel) level, characteristic.getSequence(), event.getPlayer()));

        // A Cryptologist with active Decryption already sees what the artifact will become before forging it
        if(!level.isClientSide
                && !result.getOrDefault(ModDataComponents.SEALED_ARTIFACT_GENERATED_FAILED, false)
                && AppraisalPassiveAbility.foresees(event.getPlayer(), characteristic.getSequence())) {
            result.set(ModDataComponents.SEALED_ARTIFACT_DATA,
                    SealedArtifactHandler.createForStack(characteristic.getPathway(), characteristic.getSequence(), result, CorruptedCharacteristics.isCorrupted(right) ? 1 : 0));
            result.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
            result.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
        }

        event.setOutput(result);

        int sequence = characteristic.getSequence();
        int cost = (sequence <= 1) ? 65 :
                   (sequence == 2) ? 50 :
                   (sequence <= 4) ? 30 :
                   (sequence <= 7) ? 20 : 10;

        event.setCost(cost);

        event.setMaterialCost(1);
    }

    public static boolean isFailed(ServerLevel level, int seq, Player crafter){
        if (crafter == null || !BeyonderData.isBeyonder(crafter)) return level.random.nextFloat() < MAX_FAIL_CHANCE;
        int gap = BeyonderData.getSequence(crafter, false, true) - seq;
        float chance = Math.clamp(Math.clamp(BASE_FAIL_CHANCE + gap * FAIL_CHANCE_PER_SEQUENCE, MIN_FAIL_CHANCE, MAX_FAIL_CHANCE) + KnowledgeModifications.failOffset(), 0f, 1f);
        return level.random.nextFloat() < chance;
    }

}