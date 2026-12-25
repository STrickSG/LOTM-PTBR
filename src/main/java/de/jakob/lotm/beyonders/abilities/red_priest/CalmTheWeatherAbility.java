package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.red_priest.weather.WeatherControl;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class CalmTheWeatherAbility extends Ability {

    private static final double RADIUS = 128;

    public CalmTheWeatherAbility(String id) {
        super(id, 20);
        canBeShared = false;
        hasOptimalDistance = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1800f, 1200f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1200;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        double radius = RADIUS * Math.max(1, multiplier(entity));
        WeatherControl.Result result = WeatherControl.calm(entity, serverLevel, radius);

        EffectManager.playEffect(EffectIds.CALM_SKY, entity.getX(), entity.getY(), entity.getZ(), serverLevel, EffectParams.ofParams((float) radius));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.WEATHER, 2f, 0.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.WEATHER, 1.5f, 0.5f);

        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.calm_the_weather.result",
                result.own() + result.foreign(), result.resisted()).withColor(0xFFd9e6f2));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return entity.level().isThundering() && de.jakob.lotm.entity.goals.NPCAI.chance(entity, 0.05f);
    }
}
