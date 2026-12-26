package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.beyonders.abilities.paragon.DivineManufacturingAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.artifacts.NegativeEffect;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import de.jakob.lotm.beyonders.artifacts.ArtifactGenerator;
import de.jakob.lotm.beyonders.artifacts.ArtifactAbilityType;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class ArtifactManufacturingMenu extends ManufacturingMenu {
    private static final int OPTION_COUNT = 3;
    private static final float COST_PER_SEQUENCE = 100f;
    private static final int[] NEGATIVES_PER_GRADE = {4, 3, 2, 1};
    private static final int[] ABILITY_LIMIT = {3, 2, 2, 1};
    private static final String SEED_KEY = "lotm_manufacturing_seed";
    private static final long OPTION_SALT = 0x9E3779B97F4A7C15L;
    private static final long STAGE_SALT = 0x5DEECE66DL;

    private final List<List<NegativeEffect>> pendingNegatives = new ArrayList<>();
    private final List<List<Ability>> pendingAbilities = new ArrayList<>();
    private List<NegativeEffect> chosenNegatives = null;
    private ItemStack chosenFor = ItemStack.EMPTY;

    private final List<String> pendingActions = new ArrayList<>();
    private final Set<NegativeEffect.NegativeEffectType> pickedNegatives = new LinkedHashSet<>();
    private final Set<String> pickedAbilities = new LinkedHashSet<>();
    private boolean negativesConfirmed = false;

    public ArtifactManufacturingMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.ARTIFACT_MANUFACTURING_MENU.get(), containerId, inventory);
    }

    private ArtifactAbilityType bondedType() {
        return SealedArtifactHandler.isTypedBaseItem(main().getItem()) ? ArtifactAbilityType.ofItem(main().getItem()) : ArtifactAbilityType.ITEM;
    }

    private boolean validInputs() {
        ItemStack base = main();
        ItemStack characteristic = ingredient();
        if (base.isEmpty() || !(characteristic.getItem() instanceof BeyonderCharacteristicItem item)) return false;
        if (SealedArtifactHandler.isTypedBaseItem(base.getItem())) return true;
        return SealedArtifactHandler.isValidBaseItem(base.getItem())
                && SealedArtifactHandler.isBaseForGrade(SealedArtifactHandler.getBaseTypeName(base.getItem()), SealedArtifactHandler.getGrade(item.getSequence()));
    }

    private void resetChoice() {
        chosenNegatives = null;
        chosenFor = ItemStack.EMPTY;
        pickedNegatives.clear();
        pickedAbilities.clear();
        negativesConfirmed = false;
    }

    private boolean tooStrong(BeyonderCharacteristicItem characteristic) {
        if (player.isCreative()) return false;
        int sequence = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player, false, true) : 10;
        return sequence - characteristic.getSequence() >= 2;
    }

    private boolean choosesFreely(BeyonderCharacteristicItem characteristic) {
        return player.isCreative() || (BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player, false, true) <= characteristic.getSequence());
    }

    private int requiredNegatives(int sequence, boolean corrupted) {
        int grade = SealedArtifactHandler.getGrade(sequence);
        return NEGATIVES_PER_GRADE[grade] + (corrupted ? 1 : 0);
    }

    private boolean incompatibleInputs() {
        ItemStack base = main();
        ItemStack characteristicStack = ingredient();

        if (base.isEmpty() || characteristicStack.isEmpty()) return false;
        if (!(characteristicStack.getItem() instanceof BeyonderCharacteristicItem characteristic)) return false;

        if (base.getItem() instanceof ShieldItem) return abilityPool(characteristic).isEmpty();

        // Weapons and armor are allowed regardless of grade
        if (SealedArtifactHandler.isTypedBaseItem(base.getItem())) return false;

        // Check whether the base item is valid
        if (!SealedArtifactHandler.isValidBaseItem(base.getItem())) return true;

        // Check whether the base item matches the characteristic's grade
        return !SealedArtifactHandler.isBaseForGrade(
                SealedArtifactHandler.getBaseTypeName(base.getItem()),
                SealedArtifactHandler.getGrade(characteristic.getSequence())
        );
    }

    private List<Ability> abilityPool(BeyonderCharacteristicItem characteristic) {
        List<Ability> pool = new ArrayList<>();
        for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(characteristic.getPathway(), characteristic.getSequence())) {
            if (ability.canBeUsedInArtifact && !KnowledgeModifications.abilityBlocked(ability.getId())) pool.add(ability);
        }
        ArtifactAbilityType bondedType = bondedType();
        List<Ability> typed = pool.stream().filter(ability -> ability.getArtifactType() == bondedType).toList();
        if (!typed.isEmpty() || main().getItem() instanceof ShieldItem) pool = new ArrayList<>(typed);
        pool.sort(Comparator.comparingInt((Ability ability) -> ability.getRequirements().get(characteristic.getPathway())).thenComparing(Ability::getId));
        return pool;
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pendingNegatives.clear();
        pendingAbilities.clear();
        pendingActions.clear();
        if (incompatibleInputs()) {
            resetChoice();
            options.add("I:not_compatible:0:0");
            pendingActions.add("");
            costs.add(0f);
            return;
        }

        if (!validInputs()) {
            resetChoice();
            return;
        }
        if (!chosenFor.isEmpty() && !ItemStack.isSameItemSameComponents(chosenFor, ingredient())) resetChoice();
        chosenFor = ingredient().copy();
        BeyonderCharacteristicItem characteristic = (BeyonderCharacteristicItem) ingredient().getItem();
        float cost = COST_PER_SEQUENCE * (10 - characteristic.getSequence());
        if (tooStrong(characteristic)) {
            options.add("I:too_strong:0:0");
            pendingActions.add("");
            costs.add(0f);
            return;
        }
        if (choosesFreely(characteristic)) computeChoiceOptions(characteristic, options, costs, cost);
        else computeRandomOptions(characteristic, options, costs, cost);
    }

    private void computeChoiceOptions(BeyonderCharacteristicItem characteristic, List<String> options, List<Float> costs, float cost) {
        boolean corrupted = CorruptedCharacteristics.isCorrupted(ingredient());
        if (!negativesConfirmed && !DivineManufacturingAbility.divine(player)) {
            int required = requiredNegatives(characteristic.getSequence(), corrupted);
            options.add("I:pick_backlash:" + pickedNegatives.size() + ":" + required);
            pendingActions.add("");
            costs.add(0f);
            for (NegativeEffect.NegativeEffectType type : NegativeEffect.availableEffects(characteristic.getPathway(), characteristic.getSequence())) {
                options.add("N:" + type.name().toLowerCase(Locale.ROOT) + (pickedNegatives.contains(type) ? ";*" : ""));
                pendingActions.add("N:" + type.name());
                costs.add(0f);
            }
            if (pickedNegatives.size() == required) {
                options.add("S:confirm_backlash");
                pendingActions.add("confirm_backlash");
                costs.add(0f);
            }
            return;
        }
        int limit = ABILITY_LIMIT[SealedArtifactHandler.getGrade(characteristic.getSequence())];
        options.add("I:pick_powers:" + pickedAbilities.size() + ":" + limit);
        pendingActions.add("");
        costs.add(0f);
        for (Ability ability : abilityPool(characteristic)) {
            options.add("A:" + ability.getId() + (pickedAbilities.contains(ability.getId()) ? ";*" : ""));
            pendingActions.add("A:" + ability.getId());
            costs.add(0f);
        }
        if (!pickedAbilities.isEmpty()) {
            options.add("S:confirm_powers");
            pendingActions.add("confirm_powers");
            costs.add(cost);
        }
    }

    private void computeRandomOptions(BeyonderCharacteristicItem characteristic, List<String> options, List<Float> costs, float cost) {
        String baseType = SealedArtifactHandler.getBaseTypeName(main().getItem());
        int extra = CorruptedCharacteristics.isCorrupted(ingredient()) ? 1 : 0;
        long seed = manufacturingSeed() ^ ((long) BuiltInRegistries.ITEM.getKey(characteristic).hashCode() << 16) ^ (chosenNegatives == null ? 0L : STAGE_SALT);
        for (int i = 0; i < OPTION_COUNT; i++) {
            SealedArtifactData generated = SealedArtifactHandler.createSealedArtifactData(characteristic.getPathway(), characteristic.getSequence(),
                    bondedType(), extra, ArtifactGenerator.Method.PARAGON, new Random(seed + i * OPTION_SALT));
            StringBuilder option = new StringBuilder();
            if (chosenNegatives == null) {
                List<NegativeEffect> negatives = fitNegatives(generated.negativeEffect(), characteristic,
                        requiredNegatives(characteristic.getSequence(), extra > 0), new Random(seed + i * OPTION_SALT + 1));
                pendingNegatives.add(negatives);
                option.append("S:backlash_design");
                for (NegativeEffect negative : negatives) option.append(";N:").append(negative.getType().name().toLowerCase(Locale.ROOT));
                costs.add(0f);
            }
            else {
                pendingAbilities.add(generated.abilities());
                option.append("S:power_design");
                for (Ability ability : generated.abilities()) option.append(";A:").append(ability.getId());
                costs.add(cost);
            }
            options.add(option.toString());
        }
    }

    private static List<NegativeEffect> fitNegatives(List<NegativeEffect> generated, BeyonderCharacteristicItem characteristic, int count, Random random) {
        List<NegativeEffect> negatives = new ArrayList<>();
        Set<NegativeEffect.NegativeEffectType> types = new LinkedHashSet<>();
        for (NegativeEffect negative : generated) {
            if (negatives.size() >= count) break;
            if (types.add(negative.getType())) negatives.add(negative);
        }
        List<NegativeEffect.NegativeEffectType> available = new ArrayList<>(NegativeEffect.availableEffects(characteristic.getPathway(), characteristic.getSequence()));
        available.removeAll(types);
        while (negatives.size() < count && !available.isEmpty()) {
            NegativeEffect.NegativeEffectType type = available.remove(random.nextInt(available.size()));
            negatives.add(new NegativeEffect(type, characteristic.getSequence(), null, characteristic.getSequence()));
        }
        return negatives;
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (!validInputs()) return ItemStack.EMPTY;
        BeyonderCharacteristicItem characteristic = (BeyonderCharacteristicItem) ingredient().getItem();
        if (tooStrong(characteristic)) return ItemStack.EMPTY;
        if (choosesFreely(characteristic)) return craftChoice(characteristic, option);
        if (chosenNegatives == null) {
            if (option >= pendingNegatives.size()) return ItemStack.EMPTY;
            chosenNegatives = pendingNegatives.get(option);
            return ItemStack.EMPTY;
        }
        if (option >= pendingAbilities.size()) return ItemStack.EMPTY;
        return finish(characteristic, pendingAbilities.get(option), chosenNegatives);
    }

    private ItemStack craftChoice(BeyonderCharacteristicItem characteristic, int option) {
        if (option >= pendingActions.size()) return ItemStack.EMPTY;
        String action = pendingActions.get(option);
        boolean corrupted = CorruptedCharacteristics.isCorrupted(ingredient());
        if (action.startsWith("N:")) {
            NegativeEffect.NegativeEffectType type = NegativeEffect.NegativeEffectType.valueOf(action.substring(2));
            if (!pickedNegatives.remove(type) && pickedNegatives.size() < requiredNegatives(characteristic.getSequence(), corrupted)) pickedNegatives.add(type);
        }
        else if (action.startsWith("A:")) {
            String id = action.substring(2);
            int limit = ABILITY_LIMIT[SealedArtifactHandler.getGrade(characteristic.getSequence())];
            if (!pickedAbilities.remove(id) && pickedAbilities.size() < limit) pickedAbilities.add(id);
        }
        else if (action.equals("confirm_backlash")) {
            negativesConfirmed = true;
        }
        else if (action.equals("confirm_powers")) {
            List<Ability> abilities = new ArrayList<>();
            for (String id : pickedAbilities) {
                Ability ability = LOTMCraft.abilityHandler.getById(id);
                if (ability != null) abilities.add(ability);
            }
            List<NegativeEffect> negatives = new ArrayList<>();
            for (NegativeEffect.NegativeEffectType type : pickedNegatives) {
                negatives.add(new NegativeEffect(type, characteristic.getSequence(), null, characteristic.getSequence()));
            }
            return finish(characteristic, abilities, negatives);
        }
        return ItemStack.EMPTY;
    }

    private long manufacturingSeed() {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(SEED_KEY)) data.putLong(SEED_KEY, player.getRandom().nextLong());
        return data.getLong(SEED_KEY);
    }

    private ItemStack finish(BeyonderCharacteristicItem characteristic, List<Ability> abilities, List<NegativeEffect> negatives) {
        if (!(player instanceof ServerPlayer crafter) || ArtifactForging.active(crafter)) return ItemStack.EMPTY;
        if (DivineManufacturingAbility.divine(player)) negatives = List.of();
        SealedArtifactData data = new SealedArtifactData(characteristic.getPathway(), characteristic.getSequence(), abilities, negatives);
        resetChoice();
        player.getPersistentData().putLong(SEED_KEY, player.getRandom().nextLong());
        String baseType = SealedArtifactHandler.getBaseTypeName(main().getItem());
        ItemStack artifact = new ItemStack(switch (baseType) {
            case "gem" -> ModItems.SEALED_ARTIFACT_GEM.get();
            case "star" -> ModItems.SEALED_ARTIFACT_STAR.get();
            case "bell" -> ModItems.SEALED_ARTIFACT_BELL.get();
            case "chain" -> ModItems.SEALED_ARTIFACT_CHAIN.get();
            default -> ModItems.SEALED_ARTIFACT.get();
        });
        artifact.set(ModDataComponents.SEALED_ARTIFACT_DATA, data);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, baseType);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_BONDED, BuiltInRegistries.ITEM.getKey(main().getItem()).toString());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(main().getItem(), new Random(player.getRandom().nextLong())));
        if (ArtifactInfluenceHandler.isSealed(ingredient())) {
            artifact.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
            Long until = ingredient().get(ModDataComponents.SEALED_UNTIL);
            if (until != null) artifact.set(ModDataComponents.SEALED_UNTIL, until);
        }
        CorruptedCharacteristics.copy(ingredient(), artifact);
        ItemStack refund = ingredient().copyWithCount(1);
        main().shrink(1);
        ingredient().shrink(1);
        ArtifactForging.forge(crafter, artifact, refund);
        return ItemStack.EMPTY;
    }
}
