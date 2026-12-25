package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.sun.notarization.ability.NotaryAbilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Map;

public class HolyContractAbility extends Ability {
    public HolyContractAbility(String id) {
        super(id, 1);
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 3);
    }

    @Override
    protected float getSpiritualityCost() {
        return 400;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) NotaryAbilities.openContractMenu(player, true);
    }
}
