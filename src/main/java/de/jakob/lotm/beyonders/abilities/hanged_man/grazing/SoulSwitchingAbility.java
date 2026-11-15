package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenFlockPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class SoulSwitchingAbility extends Ability {

    public SoulSwitchingAbility(String id) {
        super(id, 0.5f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int mode = player.isShiftKeyDown() ? OpenFlockPayload.MODE_MANAGE : OpenFlockPayload.MODE_WHEEL;
        PacketHandler.sendToPlayer(player, new OpenFlockPayload(mode, Optional.empty()));
    }
}
