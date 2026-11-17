package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignMenu;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DivineManufacturingAbility extends Ability {
    public static final int MAX_DIVINE_SEQUENCE = 4;

    public DivineManufacturingAbility(String id) {
        super(id, 1f);
        canBeCopied = false;
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    public static boolean divine(Player player) {
        return player.isCreative() || ("paragon".equals(BeyonderData.getPathway(player)) && BeyonderData.getSequence(player) <= 0);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactDesignMenu(containerId, inventory, true),
                Component.translatable("lotmcraft.divine_manufacturing_ability")));
    }
}
