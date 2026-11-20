package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * Handles the creation and logic for sealed artifacts
 */
public class SealedArtifactHandler {

    private static final Set<Item> VALID_BASE_ITEMS = new HashSet<>(Arrays.asList(
            Items.BELL,
            Items.CHAIN,
            Items.NETHERITE_INGOT,
            Items.HEART_OF_THE_SEA,
            Items.NETHER_STAR
    ));

    private static final Random RANDOM = new Random();

    public static final int NAME_ADJECTIVES = 58;
    public static final String ARTIFACT_NAME_PREFIX = "artifact|";
    public static final int NAME_EPITHETS = 66;
    public static final int NAME_TITLES = 64;

    public static String randomName() {
        return RANDOM.nextInt(NAME_ADJECTIVES) + ":" + RANDOM.nextInt(NAME_EPITHETS);
    }

    public static int getGrade(int sequence) {
        if (sequence >= 7) return 3;
        if (sequence >= 5) return 2;
        if (sequence >= 3) return 1;
        return 0;
    }

    public static int getSafeCarrySeconds(int grade) {
        return switch (grade) {
            case 0 -> 30;
            case 1 -> 60 * 3;
            case 2 -> 60 * 10;
            default -> Integer.MAX_VALUE;
        };
    }

    public static boolean isBaseForGrade(String baseType, int grade) {
        return switch (grade) {
            case 0 -> baseType.equals("star");
            case 1 -> baseType.equals("gem");
            case 2 -> baseType.equals("sword");
            default -> baseType.equals("bell") || baseType.equals("chain");
        };
    }

    /**
     * Checks if an item can be used as a base for sealed artifacts
     */
    public static boolean isValidBaseItem(Item item) {
        return VALID_BASE_ITEMS.contains(item);
    }

    /**
     * Gets the base type name for display purposes
     */
    public static String getBaseTypeName(Item item) {
        if (item == Items.BELL) return "bell";
        if (item == Items.CHAIN) return "chain";
        if (item == Items.NETHERITE_INGOT) return "sword";
        if (item == Items.HEART_OF_THE_SEA) return "gem";
        if (item == Items.NETHER_STAR) return "star";
        return "item";
    }

    /**
     * Creates sealed artifact data from a characteristic
     */
    public static SealedArtifactData createSealedArtifactData(BeyonderCharacteristicItem characteristic, String baseItem) {
        String pathway = characteristic.getPathway();
        int sequence = characteristic.getSequence();

        return createSealedArtifactData(pathway, sequence, baseItem);
    }

    public static SealedArtifactData createSealedArtifactData(String pathway, Integer sequence, String baseItem) {
        return createSealedArtifactData(pathway, sequence, baseItem, 0);
    }

    public static SealedArtifactData createSealedArtifactData(String pathway, Integer sequence, String baseItem, int extraNegatives) {
        return createSealedArtifactData(pathway, sequence, baseItem, extraNegatives, RANDOM);
    }

    public static SealedArtifactData createSealedArtifactData(String pathway, Integer sequence, String baseItem, int extraNegatives, Random random) {
        return createSealedArtifactData(pathway, sequence, baseItem, extraNegatives, ArtifactGenerator.Method.ANVIL, random);
    }

    public static SealedArtifactData createSealedArtifactData(String pathway, Integer sequence, String baseItem, int extraNegatives, ArtifactGenerator.Method method, Random random) {
        return createSealedArtifactData(pathway, sequence, ArtifactAbilityType.ofBaseType(baseItem), extraNegatives, method, random);
    }

    public static SealedArtifactData createSealedArtifactData(String pathway, Integer sequence, ArtifactAbilityType bondedType, int extraNegatives, ArtifactGenerator.Method method, Random random) {
        return ArtifactGenerator.generate(new ArtifactGenerator.Source(pathway, sequence), List.of(), method, bondedType, extraNegatives > 0, random).data();
    }

    public static boolean isTypedBaseItem(Item item) {
        ArtifactAbilityType type = ArtifactAbilityType.ofItem(item);
        return type == ArtifactAbilityType.WEAPON || type == ArtifactAbilityType.ARMOR;
    }

    public static SealedArtifactData createForStack(String pathway, int sequence, ItemStack artifact, int extraNegatives) {
        String bonded = artifact.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        Item bondedItem = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        ArtifactAbilityType type = isTypedBaseItem(bondedItem) ? ArtifactAbilityType.ofItem(bondedItem)
                : ArtifactAbilityType.ofBaseType(artifact.getOrDefault(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, "item"));
        return createSealedArtifactData(pathway, sequence, type, extraNegatives, ArtifactGenerator.Method.ANVIL, RANDOM);
    }

    public static String artifactName(Item bonded, Random random) {
        String item = bonded == null || bonded == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(bonded).toString();
        return ARTIFACT_NAME_PREFIX + random.nextInt(NAME_ADJECTIVES) + "|" + item + "|" + random.nextInt(NAME_TITLES);
    }

    public static String artifactName(ItemStack artifact) {
        String bonded = artifact.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        Item item = id != null ? BuiltInRegistries.ITEM.get(id) : switch (artifact.getOrDefault(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, "item")) {
            case "bell" -> Items.BELL;
            case "chain" -> Items.CHAIN;
            case "sword" -> Items.NETHERITE_INGOT;
            case "gem" -> Items.HEART_OF_THE_SEA;
            case "star" -> Items.NETHER_STAR;
            default -> null;
        };
        return artifactName(item, new Random(RANDOM.nextLong()));
    }

    public static MutableComponent nameComponent(String name, String baseType, SealedArtifactData data) {
        if (name == null || name.isBlank()) return null;
        if (name.startsWith(ARTIFACT_NAME_PREFIX)) {
            String[] parts = name.split("\\|", 4);
            Component adjective = Component.translatable("lotm.artifact_name.adjective." + (parts.length > 1 ? parts[1] : "0"));
            String itemId = parts.length > 2 ? parts[2] : "";
            ResourceLocation id = itemId.isEmpty() ? null : ResourceLocation.tryParse(itemId);
            Component item = id == null ? Component.translatable("lotm.sealed_artifact.unbonded") : BuiltInRegistries.ITEM.get(id).getDescription();
            PathwayInfos info = data == null ? null : BeyonderData.pathwayInfos.get(data.pathway());
            Component title = parts.length > 3 ? Component.translatable("lotm.artifact_name.title." + parts[3]) : null;
            if (info == null || data.sequence() < 0 || data.sequence() >= info.sequenceNames().length) {
                return title == null ? Component.translatable("lotm.sealed_artifact.artifact_name_short", adjective, item)
                        : Component.translatable("lotm.sealed_artifact.artifact_name_short_titled", title, adjective, item);
            }
            Component sequence = Component.translatable("lotm.sequence." + info.sequenceNames()[data.sequence()]);
            return title == null ? Component.translatable("lotm.sealed_artifact.artifact_name", adjective, item, sequence)
                    : Component.translatable("lotm.sealed_artifact.artifact_name_titled", adjective, item, title, sequence);
        }
        if (name.matches("\\d+:\\d+")) {
            String[] parts = name.split(":");
            return Component.translatable("lotm.sealed_artifact.random_name",
                    Component.translatable("lotm.artifact_name.adjective." + parts[0]),
                    Component.translatable("lotm.sealed_artifact.type." + (baseType == null ? "item" : baseType)),
                    Component.translatable("lotm.artifact_name.epithet." + parts[1]));
        }
        return Component.literal(name);
    }
}