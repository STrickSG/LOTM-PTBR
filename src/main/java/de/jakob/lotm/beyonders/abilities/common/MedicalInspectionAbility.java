package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenWoundInspectionPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MedicalInspectionAbility extends Ability {
    public MedicalInspectionAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 8, "visionary", 7, "moon", 9, "demoness", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 5;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (!Wounds.enabled(level)) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.wounds.disabled"));
            return;
        }
        if (!(AbilityUtil.getTargetEntity(player, 10, 1.5f) instanceof Player target) || target == player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.medical_inspection.no_target"));
            return;
        }
        PacketHandler.sendToPlayer(player, new OpenWoundInspectionPacket(target.getId(), Wounds.get(target).save()));
    }
}
