package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.*;

/**
 * Handles the creation and logic for sealed artifacts
 */
public class SealedArtifactHandler {

    private static final Set<Item> VALID_BASE_ITEMS = new HashSet<>(Arrays.asList(
            Items.BELL,
            Items.CHAIN,
            Items.NETHERITE_SWORD,
            Items.HEART_OF_THE_SEA,
            Items.NETHER_STAR
    ));

    private static final Random RANDOM = new Random();

    public static final int NAME_ADJECTIVES = 58;
    public static final int NAME_EPITHETS = 66;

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
        if (item == Items.NETHERITE_SWORD) return "sword";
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
        // Get 1-3 random abilities
        List<Ability> abilities = selectRandomAbilities(pathway, sequence, random);

        // Create negative effect
        List<NegativeEffect> negativeEffect = NegativeEffect.createRandom(pathway, sequence, random, baseItem, extraNegatives);

        return new SealedArtifactData(pathway, sequence, abilities, negativeEffect);
    }

    public static SealedArtifactData createNaturalArtifactData(List<String> pathways, List<Integer> sequences, int abilityCount) {
        int primary = 0;
        for (int i = 1; i < sequences.size(); i++) {
            if (sequences.get(i) < sequences.get(primary)) primary = i;
        }
        List<Ability> abilities = new ArrayList<>();
        for (int i = 0; i < abilityCount; i++) {
            int source = RANDOM.nextInt(pathways.size());
            Ability ability = getPathwayAbilities(pathways.get(source), sequences.get(source), false, abilities);
            if (ability != null && !abilities.contains(ability)) abilities.add(ability);
        }
        int sequence = sequences.get(primary);
        List<String> involved = new ArrayList<>(pathways);
        List<NegativeEffect> negativeEffects = NegativeEffect.createMixed(involved, sequence, RANDOM, abilities.size() + 3);
        return new SealedArtifactData(pathways.get(primary), sequence, abilities, negativeEffects);
    }

    /**
     * Selects 1-2 random abilities from the pathway at or above the sequence
     */
    private static List<Ability> selectRandomAbilities(String pathway, int sequence, Random random) {
        List<Ability> pathwayAbilities = new ArrayList<>();

        // always add one ability from the same sequence
        addAbility(pathwayAbilities, getPathwayAbilities(pathway, sequence, true, pathwayAbilities, random));

        int extra = switch (getGrade(sequence)) {
            case 0 -> 2;
            case 1 -> 1;
            case 2 -> random.nextBoolean() ? 1 : 0;
            default -> 0;
        };
        for (int i = 0; i < extra; i++) {
            addAbility(pathwayAbilities, getPathwayAbilities(pathway, sequence, false, pathwayAbilities, random));
        }

        return pathwayAbilities;
    }

    /**
     * Gets all abilities for a pathway at or above a sequence (higher sequence number = lower rank)
     */
    private static void addAbility(List<Ability> abilities, Ability ability) {
        if (ability != null && !abilities.contains(ability)) abilities.add(ability);
    }

    private static Ability getPathwayAbilities(String pathway, int targetSequence, boolean exact, List<Ability> excluded) {
        return getPathwayAbilities(pathway, targetSequence, exact, excluded, RANDOM);
    }

    private static Ability getPathwayAbilities(String pathway, int targetSequence, boolean exact, List<Ability> excluded, Random random) {
        Ability validAbility;
        if (exact){
            validAbility = LOTMCraft.abilityHandler.getRandomAbility(pathway, targetSequence, random, exact, excluded);
        } else {
            validAbility = LOTMCraft.abilityHandler.getRandomAbility(pathway, targetSequence, random, exact, excluded);
        }

        // if it loops to seq10, return a default ability
        if (targetSequence > 9) {
            return LOTMCraft.abilityHandler.getById("ally_ability");
        }

        // If no ability found at target sequence, try higher sequences
        if ((validAbility == null) || !validAbility.canBeUsedInArtifact || KnowledgeModifications.abilityBlocked(validAbility.getId())) {
            return getPathwayAbilities(pathway, targetSequence + 1, exact, excluded, random);
        }

        return validAbility;
    }
}