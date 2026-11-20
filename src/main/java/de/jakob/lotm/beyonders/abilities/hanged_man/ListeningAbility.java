package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ListeningAbility extends ToggleAbility {

    public ListeningAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        canBeCopied = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.6f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_SENSOR_STEP, SoundSource.PLAYERS, 0.7f, 0.4f);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.listening.start").withColor(HangedManUtil.SHADOW_COLOR));
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof Player player) || player.tickCount % 200 != 0) return;
        if (!HangedManUtil.isHangedMan(player, 8)) cancel((ServerLevel) level, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.listening.stop").withColor(0x8A7AA8));
        }
    }
}
