package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class HeightenedSensesAbility extends ToggleAbility {

    public static final String ID = "heightened_senses_ability";

    public HeightenedSensesAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(40f, 20f, 14f, 10f, 8f, 6f, 5f, 4f, 3f, 2f));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 9));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        level.playSound(null, entity.blockPosition(), SoundEvents.FOX_SNIFF, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }

    public static int trailTicks(int sequence) {
        return 20 * (8 + 2 * (9 - Math.max(0, Math.min(9, sequence))));
    }

    public static double trailRange(int sequence) {
        return 32 + 4 * (9 - Math.max(0, Math.min(9, sequence)));
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
