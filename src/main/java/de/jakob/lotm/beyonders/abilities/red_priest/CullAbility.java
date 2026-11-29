package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.hunt.CullMarks;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CullAbility extends ToggleAbility {

    public static final String ID = "cull_ability";

    /** Casters with Cull on; DamageResistanceHandler halves the sequence gap penalty for them. */
    public static final HashSet<UUID> active = new HashSet<>();

    public CullAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(90f, 40f, 30f, 25f, 20f, 12.5f));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 5));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        active.add(entity.getUUID());
        level.playSound(null, entity.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1f, 0.6f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        active.remove(entity.getUUID());
        CullMarks.forget(entity.getUUID());
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
