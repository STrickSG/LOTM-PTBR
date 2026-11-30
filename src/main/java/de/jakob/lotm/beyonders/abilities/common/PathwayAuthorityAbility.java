package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPathwayAuthorityScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class PathwayAuthorityAbility extends Ability {
    public PathwayAuthorityAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> requirements = new HashMap<>();
        for (String pathway : BeyonderData.implementedPathways) requirements.put(pathway, 0);
        return requirements;
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        PacketHandler.sendToPlayer(player, PathwayAuthority.packet());
        PacketHandler.sendToPlayer(player, new OpenPathwayAuthorityScreenPacket(BeyonderData.getPathway(player, true)));
    }
}
