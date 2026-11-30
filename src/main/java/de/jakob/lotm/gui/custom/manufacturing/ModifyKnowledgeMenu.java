package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.CivilizationRecipes;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.beyonders.artifacts.NegativeEffect;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ModifyKnowledgeMenu extends ManufacturingMenu {
    public enum Page {ROOT, NEGATIVE_SEQUENCES, NEGATIVES, ABILITY_PATHWAYS, ABILITIES, RECIPES}

    private final List<String> pending = new ArrayList<>();
    private Page page = Page.ROOT;
    private int sequence = 9;
    private String pathway = "";
    private boolean initialized = false;

    public ModifyKnowledgeMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.MODIFY_KNOWLEDGE_MENU.get(), containerId, inventory, false);
    }

    public ModifyKnowledgeMenu(int containerId, Inventory inventory, Page page) {
        this(containerId, inventory);
        this.page = page;
    }

    @Override
    public boolean searchable() {
        return true;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!initialized && player instanceof ServerPlayer) {
            initialized = true;
            refreshOptions();
        }
    }

    private void add(List<String> options, List<Float> costs, String option, String action) {
        options.add(option);
        pending.add(action);
        costs.add(0f);
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        if (page != Page.ROOT) add(options, costs, "S:back", "back");
        switch (page) {
            case ROOT -> {
                add(options, costs, "S:modify_negatives", "page:NEGATIVE_SEQUENCES");
                add(options, costs, "S:modify_abilities", "page:ABILITY_PATHWAYS");
                add(options, costs, "S:modify_recipes", "page:RECIPES");
                add(options, costs, "I:fail_offset:" + Math.round(KnowledgeModifications.failOffset() * 100) + ":0", "");
                add(options, costs, "S:fail_up", "fail:1");
                add(options, costs, "S:fail_down", "fail:-1");
            }
            case NEGATIVE_SEQUENCES -> {
                for (int candidate = 9; candidate >= 0; candidate--) add(options, costs, "Q:" + candidate, "sequence:" + candidate);
            }
            case NEGATIVES -> {
                for (NegativeEffect.NegativeEffectType type : NegativeEffect.NegativeEffectType.values()) {
                    boolean allowed = KnowledgeModifications.negativeAllowed(sequence, type.name());
                    add(options, costs, "N:" + type.name().toLowerCase() + (allowed ? ";*" : ""), "negative:" + type.name());
                }
            }
            case RECIPES -> {
                if (player instanceof ServerPlayer serverPlayer) {
                    for (CivilizationRecipes.Entry entry : CivilizationRecipes.entries(serverPlayer.server)) {
                        add(options, costs, "Z:" + entry.id() + "|" + entry.result() + (entry.active() ? ";*" : ""), "recipe:" + entry.id());
                    }
                }
            }
            case ABILITY_PATHWAYS -> {
                for (String candidate : BeyonderData.implementedPathways) {
                    if (BeyonderData.pathwayInfos.containsKey(candidate)) add(options, costs, "P:" + candidate, "pathway:" + candidate);
                }
            }
            case ABILITIES -> {
                List<Ability> pool = new ArrayList<>();
                for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, 0)) {
                    if (ability.canBeUsedInArtifact && ability.getRequirements().containsKey(pathway)) pool.add(ability);
                }
                pool.sort(Comparator.comparingInt((Ability ability) -> -ability.getRequirements().get(pathway)).thenComparing(Ability::getId));
                for (Ability ability : pool) {
                    add(options, costs, "A:" + ability.getId() + (KnowledgeModifications.abilityBlocked(ability.getId()) ? "" : ";*"), "ability:" + ability.getId());
                }
            }
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        String action = pending.get(option);
        if (action.equals("back")) {
            page = switch (page) {
                case NEGATIVES -> Page.NEGATIVE_SEQUENCES;
                case ABILITIES -> Page.ABILITY_PATHWAYS;
                default -> Page.ROOT;
            };
        }
        else if (action.startsWith("page:")) page = Page.valueOf(action.substring(5));
        else if (action.startsWith("sequence:")) {
            sequence = Integer.parseInt(action.substring(9));
            page = Page.NEGATIVES;
        }
        else if (action.startsWith("pathway:")) {
            pathway = action.substring(8);
            page = Page.ABILITIES;
        }
        else if (action.startsWith("negative:")) KnowledgeModifications.toggleNegative(sequence, action.substring(9));
        else if (action.startsWith("ability:")) KnowledgeModifications.toggleAbility(action.substring(8));
        else if (action.startsWith("recipe:")) CivilizationRecipes.toggle(player.server, action.substring(7));
        else if (action.startsWith("fail:")) KnowledgeModifications.adjustFailOffset(Integer.parseInt(action.substring(5)) * KnowledgeModifications.FAIL_STEP);
        return ItemStack.EMPTY;
    }
}
