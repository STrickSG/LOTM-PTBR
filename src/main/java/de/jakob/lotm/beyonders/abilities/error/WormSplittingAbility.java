package de.jakob.lotm.beyonders.abilities.error;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteRules;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class WormSplittingAbility extends Ability {

    public WormSplittingAbility(String id) {
        super(id, 3f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("error", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int seq = ControllingUtils.borrowedSequence(player, this, BeyonderData.getSequence(player));
        if (!BeyonderData.isBeyonder(player) || !ParasiteRules.avatarsUnlocked(player, seq)) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.not_digested", ParasiteManager.WARN_COLOR);
            return;
        }
        ParasiteState state = ParasiteApi.state(player);
        if (state.isHidden() || state.isSpectating()) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.return_first", ParasiteManager.WARN_COLOR);
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(player, ParasiteRules.wormRange(seq), 1.5f);
        if (target == null) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_target", ParasiteManager.WARN_COLOR);
            return;
        }

        float cost = ParasiteRules.WORM_SPIRITUALITY * BeyonderData.getSpiritualityCostMultiplier();
        if (!player.hasInfiniteMaterials() && BeyonderData.getSpirituality(player) < cost) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_spirituality", ParasiteManager.WARN_COLOR);
            return;
        }
        if (AvatarManager.splitWorm(player, target, seq) && !player.hasInfiniteMaterials()) {
            BeyonderData.reduceSpirituality(player, cost);
        }
    }
}
