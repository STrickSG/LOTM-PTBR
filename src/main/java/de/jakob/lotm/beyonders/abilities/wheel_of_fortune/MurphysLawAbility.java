package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MurphysLawAbility extends ToggleAbility {

    private static MurphysLawAbility instance;

    public MurphysLawAbility(String id) {
        super(id);
        instance = this;
        tickRate = 20;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 550;
    }

    public static boolean applies(LivingEntity entity) {
        return instance != null && entity != null && instance.isActiveForEntity(entity);
    }

    public static double failureChance(LivingEntity target, double chance) {
        return chance > 0 && applies(target) ? 1.0 : chance;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }
}
