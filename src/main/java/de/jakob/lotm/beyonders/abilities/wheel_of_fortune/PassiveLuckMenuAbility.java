package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPassiveLuckMenuPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class PassiveLuckMenuAbility extends Ability {
    public PassiveLuckMenuAbility(String id) {
        super(id, 0);
        canBeUsedByNPC = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 5));
    }

    @Override
    public float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return false;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int sequence = BeyonderData.getSequence(player);
        LuckComponent component = player.getData(ModAttachments.LUCK_COMPONENT.get());
        component.purgeDodges(level.getGameTime());
        PacketHandler.sendToPlayer(player, new OpenPassiveLuckMenuPacket(
                component.isDodgeEnabled(),
                component.isDisastersEnabled(),
                PassiveLuckAbility.fortuneChoice(player),
                PassiveLuckAbility.luckOff(player),
                PassiveLuckAbility.dodgeOrder(player),
                sequence,
                component.getDodges().size()
        ));

    }
}
