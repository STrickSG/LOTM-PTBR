package de.jakob.lotm.beyonders.abilities.death;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.dimension.spirit_world.SpiritPassage;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class SpiritWorldTraversalAbility extends Ability {

    public SpiritWorldTraversalAbility(String id) {
        super(id, 2.0f);
        this.canBeUsedByNPC = false;
        this.canBeCopied = false;
        this.cannotBeStolen = true;
        this.canBeReplicated = false;
        this.canBeUsedInArtifact = false;
        this.doesNotIncreaseDigestion = true;
    }

    protected float getSpiritualityCost() {
        return 500.0f;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!(entity instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;
        if (de.jakob.lotm.dimension.forsaken_land.ForsakenLand.isIn(player.level())) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.forsaken_land.spirit_world_sealed").withColor(0x8a8f9c));
            return;
        }
        SpiritPassage.crossByAbility(player, false);
    }

    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("death", 4));
    }

    @Override
    public void onHold(Level level, LivingEntity entity) {
    }
}
