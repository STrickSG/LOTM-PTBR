package de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.implementations;

import de.jakob.lotm.beyonders.abilities.visionary.prophecy.actions.ActionBase;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.actions.ActionsEnum;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerBase;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerEnum;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.context.TriggerContextBase;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.context.TriggerContextEnum;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.context.implementations.TriggerPlayerContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.UUID;

public class AttackTrigger extends TriggerBase {
    private long armedAt = -1;

    public AttackTrigger(ActionBase action, TriggerContextBase context) {
        super(action, context);
    }

    @Override
    public TriggerEnum getType() {
        return TriggerEnum.ATTACK;
    }

    @Override
    public int getRequiredSeq() {
        return 6;
    }

    @Override
    public int checkTrigger(Level level, LivingEntity entity, UUID casterId) {
        if (!(context instanceof TriggerPlayerContext players)) return -1;
        if (!(level instanceof ServerLevel server)) return 0;
        if (armedAt < 0) armedAt = server.getGameTime();
        if (!PlayerBlow.matches(server, entity, players, armedAt, false)) return 0;
        action.action(level, entity, casterId);
        return 1;
    }

    public static AttackTrigger load(CompoundTag tag, ActionsEnum actionType, TriggerContextEnum contextType, HolderLookup.Provider provider) {
        return new AttackTrigger(ActionBase.load(actionType, tag, provider), TriggerContextBase.load(contextType, tag, provider));
    }
}
