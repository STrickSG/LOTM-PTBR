package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationHandler;
import de.jakob.lotm.gui.custom.manufacturing.BodyModificationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationConsent;
import de.jakob.lotm.util.helper.AbilityUtil;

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
            case 0 -> {
                if (AbilityUtil.getTargetEntity(player, 3, 1.5f, true, true) instanceof ServerPlayer target && target != player) {
                    BodyModificationConsent.request(player, target);
                    return;
                }
                player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new BodyModificationMenu(containerId, inventory),
                        Component.translatable("ability.lotmcraft.body_modification.modify")));
            }
            case 1 -> BodyModificationHandler.togglePropulsion(player);
        }
    }
}
