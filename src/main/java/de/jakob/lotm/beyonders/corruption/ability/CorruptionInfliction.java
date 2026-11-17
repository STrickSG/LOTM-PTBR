package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.world.entity.LivingEntity;

import java.util.OptionalInt;


public final class CorruptionInfliction {
    private record Hit(String pathway, int sequence, float amount) implements CorruptionSource {
        @Override public float getBaseAmount() { return amount; }
        @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.SPECIFIC_PATHWAY; }
        @Override public String getSpecificPathway() { return pathway; }
        @Override public String getSourcePathway() { return pathway; }
        @Override public OptionalInt getSourceSequence() { return OptionalInt.of(sequence); }
    }
    private CorruptionInfliction() {}
    public static void hit(LivingEntity caster, LivingEntity target, float amount) {  hitPathway(caster, target, BeyonderData.getPathway(caster, true), amount);}
    public static void hitPathway(LivingEntity caster, LivingEntity target, String pathway, float amount) {
        if (caster == target || AllyUtil.areAllies(caster, target)) return;
        CorruptionManager.applyCorruption(target, new Hit(pathway, BeyonderData.getSequence(caster, false, true), amount), true);
    }
}