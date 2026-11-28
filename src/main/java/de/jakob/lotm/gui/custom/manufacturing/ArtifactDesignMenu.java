package de.jakob.lotm.gui.custom.manufacturing;

import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.beyonders.abilities.paragon.DivineManufacturingAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ArtifactDesigns;
import de.jakob.lotm.beyonders.artifacts.NegativeEffect;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ArtifactDesignMenu extends ManufacturingMenu {
    private static final int[] ABILITY_LIMIT = {3, 2, 2, 1};
    private static final int[] REQUIRED_NEGATIVES = {3, 2, 1, 1};
    private static final float DIVINE_COST_PER_SEQUENCE = 200f;

    private final List<String> pending = new ArrayList<>();
    private final Set<NegativeEffect.NegativeEffectType> pickedNegatives = new LinkedHashSet<>();
    private final Set<String> pickedAbilities = new LinkedHashSet<>();
    private String pathway = null;
    private int sequence = -1;
    private boolean negativesConfirmed = false;
    private boolean initialized = false;
    private final boolean divine;

    public ArtifactDesignMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, false);
    }

    public ArtifactDesignMenu(int containerId, Inventory inventory, boolean divine) {
        super(divine ? ModMenuTypes.DIVINE_MANUFACTURING_MENU.get() : ModMenuTypes.ARTIFACT_DESIGN_MENU.get(), containerId, inventory, false);
        this.divine = divine;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!initialized && player instanceof ServerPlayer) {
            initialized = true;
            refreshOptions();
        }
    }

    private int ownSequence() {
        if (player.isCreative()) return 0;
        return BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player, false, true) : 9;
    }

    private int grade() {
        return SealedArtifactHandler.getGrade(sequence);
    }

    private List<Ability> abilityPool() {
        List<Ability> pool = new ArrayList<>();
        for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence)) {
            if (ability.canBeUsedInArtifact && !KnowledgeModifications.abilityBlocked(ability.getId())) pool.add(ability);
        }
        pool.sort(Comparator.comparingInt((Ability ability) -> ability.getRequirements().get(pathway)).thenComparing(Ability::getId));
        return pool;
    }

    private void add(List<String> options, List<Float> costs, String option, String action) {
        options.add(option);
        pending.add(action);
        costs.add(0f);
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        List<ItemStack> designs = ArtifactDesigns.get(player);
        if (pathway == null && divine) {
            for (String candidate : BeyonderData.implementedPathways) {
                if (BeyonderData.pathwayInfos.containsKey(candidate)) add(options, costs, "P:" + candidate, "pathway:" + candidate);
            }
            return;
        }
        if (pathway == null) {
            add(options, costs, "I:designs:" + designs.size() + ":" + ArtifactDesigns.MAX_DESIGNS, "");
            for (int i = 0; i < designs.size(); i++) {
                String name = designs.get(i).getOrDefault(ModDataComponents.SEALED_ARTIFACT_NAME, "?");
                add(options, costs, "D:" + name + ";S:design_actions", "rename:" + i);
            }
            if (designs.size() >= ArtifactDesigns.MAX_DESIGNS) return;
            for (String candidate : BeyonderData.implementedPathways) {
                if (BeyonderData.pathwayInfos.containsKey(candidate)) add(options, costs, "P:" + candidate, "pathway:" + candidate);
            }
            return;
        }
        if (sequence < 0) {
            int highest = Math.max(ownSequence(), BeyonderData.getHighestImplementedSequence(pathway));
            if (divine) highest = Math.max(highest, DivineManufacturingAbility.MAX_DIVINE_SEQUENCE);
            for (int candidate = 9; candidate >= highest; candidate--) add(options, costs, "Q:" + candidate, "sequence:" + candidate);
            return;
        }
        if (!negativesConfirmed) {
            int required = REQUIRED_NEGATIVES[grade()];
            add(options, costs, "I:pick_backlash:" + pickedNegatives.size() + ":" + required, "");
            for (NegativeEffect.NegativeEffectType type : NegativeEffect.availableEffects(pathway, sequence)) {
                add(options, costs, "N:" + type.name().toLowerCase() + (pickedNegatives.contains(type) ? ";*" : ""), "N:" + type.name());
            }
            if (pickedNegatives.size() == required) add(options, costs, "S:confirm_backlash", "confirm_backlash");
            return;
        }
        int limit = ABILITY_LIMIT[grade()];
        add(options, costs, "I:pick_powers:" + pickedAbilities.size() + ":" + limit, "");
        for (Ability ability : abilityPool()) {
            add(options, costs, "A:" + ability.getId() + (pickedAbilities.contains(ability.getId()) ? ";*" : ""), "A:" + ability.getId());
        }
        if (!pickedAbilities.isEmpty() && divine) {
            options.add("S:create_artifact");
            pending.add("create");
            costs.add(DIVINE_COST_PER_SEQUENCE * (10 - sequence));
        }
        else if (!pickedAbilities.isEmpty()) add(options, costs, "S:save_design", "save");
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        String action = pending.get(option);
        if (action.startsWith("delete:")) ArtifactDesigns.remove(player, Integer.parseInt(action.substring(7)));
        else if (action.startsWith("rename:")) ArtifactDesigns.requestName(player, Integer.parseInt(action.substring(7)));
        else if (action.startsWith("pathway:")) pathway = action.substring(8);
        else if (action.startsWith("sequence:")) sequence = Integer.parseInt(action.substring(9));
        else if (action.startsWith("N:")) {
            NegativeEffect.NegativeEffectType type = NegativeEffect.NegativeEffectType.valueOf(action.substring(2));
            if (!pickedNegatives.remove(type) && pickedNegatives.size() < REQUIRED_NEGATIVES[grade()]) pickedNegatives.add(type);
        }
        else if (action.startsWith("A:")) {
            String id = action.substring(2);
            if (!pickedAbilities.remove(id) && pickedAbilities.size() < ABILITY_LIMIT[grade()]) pickedAbilities.add(id);
        }
        else if (action.equals("confirm_backlash")) negativesConfirmed = true;
        else if (action.equals("save")) save(player);
        else if (action.equals("create") && !ArtifactForging.active(player)) ArtifactForging.forge(player, create(), ItemStack.EMPTY);
        return ItemStack.EMPTY;
    }

    @Override
    protected ItemStack craftSecondary(ServerPlayer player, int option) {
        if (option >= pending.size() || !pending.get(option).startsWith("rename:")) return ItemStack.EMPTY;
        ArtifactDesigns.remove(player, Integer.parseInt(pending.get(option).substring(7)));
        return ItemStack.EMPTY;
    }

    private ItemStack create() {
        ItemStack artifact = ArtifactDesigns.build(new SealedArtifactData(pathway, sequence, chosenAbilities(), chosenNegatives()));
        CustomData.update(DataComponents.CUSTOM_DATA, artifact, tag -> tag.putBoolean("DivineManufactured", true));
        pathway = null;
        sequence = -1;
        negativesConfirmed = false;
        pickedNegatives.clear();
        pickedAbilities.clear();
        return artifact;
    }

    private List<Ability> chosenAbilities() {
        List<Ability> abilities = new ArrayList<>();
        for (String id : pickedAbilities) {
            Ability ability = LOTMCraft.abilityHandler.getById(id);
            if (ability != null) abilities.add(ability);
        }
        return abilities;
    }

    private List<NegativeEffect> chosenNegatives() {
        List<NegativeEffect> negatives = new ArrayList<>();
        for (NegativeEffect.NegativeEffectType type : pickedNegatives) negatives.add(new NegativeEffect(type, sequence, null, sequence));
        return negatives;
    }

    private void save(ServerPlayer player) {
        List<Ability> abilities = new ArrayList<>();
        for (String id : pickedAbilities) {
            Ability ability = LOTMCraft.abilityHandler.getById(id);
            if (ability != null) abilities.add(ability);
        }
        List<NegativeEffect> negatives = new ArrayList<>();
        for (NegativeEffect.NegativeEffectType type : pickedNegatives) negatives.add(new NegativeEffect(type, sequence, null, sequence));
        ItemStack design = ArtifactDesigns.build(new SealedArtifactData(pathway, sequence, abilities, negatives));
        if (!ArtifactDesigns.add(player, design)) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.manufacturing.designs_full").withStyle(ChatFormatting.RED));
            return;
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.manufacturing.design_saved").withStyle(ChatFormatting.GOLD));
        pathway = null;
        sequence = -1;
        negativesConfirmed = false;
        pickedNegatives.clear();
        pickedAbilities.clear();
        ArtifactDesigns.requestName(player, ArtifactDesigns.get(player).size() - 1);
    }
}
