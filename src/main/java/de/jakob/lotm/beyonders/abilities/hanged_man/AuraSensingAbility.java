package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.HangedManSensePayload;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuraSensingAbility extends Ability {

    private static final int RANGE = 48;
    private static final int DURATION = 20 * 12;

    public AuraSensingAbility(String id) {
        super(id, 15f);
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 20;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;

        FxHandler.play(serverLevel, "aura_sense_pulse", player.position(), 1);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 0.8f, 0.5f);

        int ownSeq = BeyonderData.getSequence(player);
        List<HangedManSensePayload.Mark> marks = new ArrayList<>();
        int strongest = 10;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), RANGE)) {
            if (!BeyonderData.isBeyonder(other)) continue;
            int seq = BeyonderData.getSequence(other);
            if (other.hasEffect(ModEffects.CONCEALMENT) && seq <= ownSeq) continue;
            marks.add(new HangedManSensePayload.Mark(other.getId(), HangedManSensePayload.KIND_AURA, seq));
            strongest = Math.min(strongest, seq);
        }
        PacketHandler.sendToPlayer(player, new HangedManSensePayload(marks, DURATION));

        if (marks.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.aura_sensing.none").withColor(HangedManUtil.SHADOW_COLOR));
        } else if (strongest <= 4) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.aura_sensing.overwhelming").withColor(0xFF4050));
        } else {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.aura_sensing.found", marks.size()).withColor(HangedManUtil.SHADOW_COLOR));
        }
    }
}
