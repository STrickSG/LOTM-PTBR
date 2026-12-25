package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ArtifactDesigns;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicHandler;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignMenu;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactSummonMenu;
import de.jakob.lotm.gui.custom.manufacturing.IngredientSummonMenu;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ManufacturingAuthorityAbility extends SelectableAbility {
    public ManufacturingAuthorityAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.manufacturing_authority.ingredients",
                "ability.lotmcraft.manufacturing_authority.design",
                "ability.lotmcraft.manufacturing_authority.manufacture",
                "ability.lotmcraft.manufacturing_authority.schematic"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new IngredientSummonMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing_authority.ingredients")));
            case 1 -> player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactDesignMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing_authority.design")));
            case 2 -> {
                if (ArtifactDesigns.get(player).isEmpty()) {
                    AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.no_designs").withStyle(ChatFormatting.RED));
                    return;
                }
                player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactSummonMenu(containerId, inventory),
                        Component.translatable("ability.lotmcraft.manufacturing_authority.manufacture")));
            }
            case 3 -> SchematicHandler.select(player);
        }
    }
}
