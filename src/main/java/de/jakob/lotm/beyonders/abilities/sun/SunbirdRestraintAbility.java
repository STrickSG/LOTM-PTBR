package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class SunbirdRestraintAbility extends ToggleAbility {

    private static SunbirdRestraintAbility instance;

    public SunbirdRestraintAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        hasOptimalDistance = false;
        instance = this;
        canBeImitated = false;
    }

    public static boolean isRestrained(LivingEntity entity) {
        return instance != null && instance.isActiveForEntity(entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override public void tick(Level level, LivingEntity entity) {}
    @Override public void start(Level level, LivingEntity entity) {}
    @Override public void stop(Level level, LivingEntity entity) {}
}
