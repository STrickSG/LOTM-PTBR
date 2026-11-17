package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.MythicalWeaponHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.BeyonderBloodItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MythicalManufacturingMenu extends ManufacturingMenu {
    private static final float WEAPON_COST = 300f;
    private static final float CHARM_COST_PER_SEQUENCE = 50f;
    public static final long WEAPON_DURATION = 20L * 60 * 20;
    public static final long CHARM_DURATION = 20L * 60 * 60;

    private final List<String> pending = new ArrayList<>();

    public MythicalManufacturingMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.MYTHICAL_MANUFACTURING_MENU.get(), containerId, inventory);
    }

    private boolean charmInputs() {
        return main().is(ModItems.BLANK_CHARM.get()) && ingredient().getItem() instanceof BeyonderBloodItem
                && ingredient().has(ModDataComponents.BLOOD_PATHWAY) && ingredient().has(ModDataComponents.BLOOD_SEQUENCE);
    }

    private boolean weaponInputs() {
        return MythicalWeaponHandler.isWeapon(main()) && !main().has(ModDataComponents.MYTHICAL_WEAPON);
    }

    private static boolean charmable(Ability ability) {
        return ability.canBeUsedInArtifact && ability.canBeUsedInCharm && !(ability instanceof ToggleAbility) && !KnowledgeModifications.abilityBlocked(ability.getId());
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        if (weaponInputs()) {
            for (String effect : MythicalWeaponHandler.EFFECTS) {
                pending.add(effect);
                options.add("W:" + effect);
                costs.add(WEAPON_COST);
            }
            return;
        }
        if (!charmInputs()) return;
        String pathway = ingredient().get(ModDataComponents.BLOOD_PATHWAY);
        int sequence = ingredient().get(ModDataComponents.BLOOD_SEQUENCE);
        List<Ability> pool = new ArrayList<>();
        for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence)) {
            if (charmable(ability)) pool.add(ability);
        }
        pool.sort(Comparator.comparingInt((Ability ability) -> ability.getRequirements().get(pathway)).thenComparing(Ability::getId));
        for (Ability ability : pool) {
            float cost = CHARM_COST_PER_SEQUENCE * (10 - ability.getRequirements().get(pathway));
            if (ability instanceof SelectableAbility selectable) {
                String[] subs = selectable.getSequenceDependantAbilityNames(sequence);
                for (int sub = 0; sub < subs.length; sub++) {
                    pending.add(ability.getId() + "#" + sub);
                    options.add("C:" + ability.getId() + "#" + sub + "#" + subs[sub]);
                    costs.add(cost);
                }
            }
            else {
                pending.add(ability.getId());
                options.add("C:" + ability.getId());
                costs.add(cost);
            }
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        long now = player.level().getGameTime();
        if (weaponInputs()) {
            ItemStack weapon = main().copyWithCount(1);
            MythicalWeaponHandler.imbue(weapon, pending.get(option), now + WEAPON_DURATION);
            main().shrink(1);
            return weapon;
        }
        if (!charmInputs()) return ItemStack.EMPTY;
        ItemStack charm = new ItemStack(ModItems.CHARM.get());
        String[] choice = pending.get(option).split("#");
        charm.set(ModDataComponents.CHARM_ABILITY, choice[0]);
        if (choice.length > 1) charm.set(ModDataComponents.CHARM_SUB, Integer.parseInt(choice[1]));
        charm.set(ModDataComponents.BLOOD_PATHWAY, ingredient().get(ModDataComponents.BLOOD_PATHWAY));
        charm.set(ModDataComponents.BLOOD_SEQUENCE, ingredient().get(ModDataComponents.BLOOD_SEQUENCE));
        charm.set(ModDataComponents.MYTHICAL_EXPIRES, now + CHARM_DURATION);
        main().shrink(1);
        ingredient().shrink(1);
        return charm;
    }
}
