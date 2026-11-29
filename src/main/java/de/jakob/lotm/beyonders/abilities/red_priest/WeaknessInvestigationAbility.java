package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.hunt.WeakSpots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class WeaknessInvestigationAbility extends ToggleAbility {

    public static final String ID = "weakness_investigation_ability";

    public WeaknessInvestigationAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(60f, 28f, 20f, 15f, 11f, 7f));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 5));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        level.playSound(null, entity.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) WeakSpots.refresh(player);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (entity instanceof ServerPlayer player) WeakSpots.clear(player);
        else WeakSpots.forget(entity.getUUID());
    }

    public static float weakHitMultiplier(int sequence) {
        return switch (Math.max(0, Math.min(5, sequence))) {
            case 5 -> 1.4f;
            case 4 -> 1.5f;
            case 3 -> 1.6f;
            case 2 -> 1.65f;
            case 1 -> 1.7f;
            default -> 1.8f;
        };
    }

    public static float breakSpeedMultiplier(int sequence) {
        return 1.6f + 0.3f * (5 - Math.max(0, Math.min(5, sequence)));
    }

    public static int barrierStrikes(int sequence) {
        return 1 + Math.max(0, Math.min(5, sequence));
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
