package de.jakob.lotm.beyonders.abilities.error;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarNetwork;
import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarRegistry;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteRules;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteStage;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class AvatarNetworkAbility extends SelectableAbility {

    public AvatarNetworkAbility(String id) {
        super(id, 0.5f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
        canAlwaysBeUsed = true;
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
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.avatar_network.open",
                "ability.lotmcraft.avatar_network.return",
                "ability.lotmcraft.avatar_network.all_follow",
                "ability.lotmcraft.avatar_network.all_stay"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (abilityIndex == 1) {
            AvatarManager.returnToBody(player);
            return;
        }
        if (!BeyonderData.isBeyonder(player)
                || !ParasiteRules.avatarsUnlocked(player, ControllingUtils.borrowedSequence(player, this, BeyonderData.getSequence(player)))) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.not_digested", ParasiteManager.WARN_COLOR);
            return;
        }
        switch (abilityIndex) {
            case 0 -> AvatarNetwork.open(player);
            case 2, 3 -> {
                ParasiteStage.Movement movement = abilityIndex == 2 ? ParasiteStage.Movement.FOLLOW : ParasiteStage.Movement.STAY;
                int ordered = 0;
                for (AvatarRegistry.Record record : AvatarRegistry.get(player.server).of(player.getUUID())) {
                    if (record.stage != ParasiteStage.DEEP) continue;
                    AvatarManager.setMovement(player, record.id, movement, null);
                    ordered++;
                }
                ParasiteManager.bar(player, "ability.lotmcraft.avatar_network.ordered", ParasiteManager.COLOR, ordered);
            }
            default -> {
            }
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
