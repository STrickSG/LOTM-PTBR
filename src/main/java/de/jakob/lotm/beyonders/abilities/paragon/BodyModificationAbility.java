package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationHandler;
import de.jakob.lotm.gui.custom.manufacturing.BodyModificationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class BodyModificationAbility extends SelectableAbility {
    public BodyModificationAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.body_modification.modify",
                "ability.lotmcraft.body_modification.propulsion"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new BodyModificationMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.body_modification.modify")));
            case 1 -> BodyModificationHandler.togglePropulsion(player);
        }
    }
}
