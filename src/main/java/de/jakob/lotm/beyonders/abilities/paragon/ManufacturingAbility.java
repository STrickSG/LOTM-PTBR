package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactManufacturingMenu;
import de.jakob.lotm.gui.custom.manufacturing.MythicalManufacturingMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ManufacturingAbility extends SelectableAbility {
    public ManufacturingAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.manufacturing.sealed_artifacts",
                "ability.lotmcraft.manufacturing.mythical_items"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (abilityIndex == 0) {
            player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactManufacturingMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing.sealed_artifacts")));
        }
        else {
            player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new MythicalManufacturingMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing.mythical_items")));
        }
    }
}
