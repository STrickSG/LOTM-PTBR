package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.OptionalInt;

public record AbilityCorruptionSource(float baseAmount, CorruptionTarget targetMode, @Nullable String specificPathway, @Nullable String sourcePathway, OptionalInt sourceSequence) implements CorruptionSource {
    @Override public float getBaseAmount() { return baseAmount; }
    @Override public CorruptionTarget getTargetMode() { return targetMode; }
    @Override @Nullable public String getSpecificPathway() { return specificPathway; }
    @Override @Nullable public String getSourcePathway() { return sourcePathway; }
    @Override public OptionalInt getSourceSequence() { return sourceSequence; }

    //helpers

    public static void currentPathway(LivingEntity caster, LivingEntity target, float baseAmount) {inflict(caster, target, baseAmount, CorruptionTarget.CURRENT_PATHWAY, null);}
    public static void specificPathway(LivingEntity caster, LivingEntity target, float baseAmount, String pathway) {inflict(caster, target, baseAmount, CorruptionTarget.SPECIFIC_PATHWAY, pathway);}
    public static void allPathways(LivingEntity caster, LivingEntity target, float baseAmount) {inflict(caster, target, baseAmount, CorruptionTarget.ALL_PATHWAYS, null);}
    public static void inflict(LivingEntity caster, LivingEntity target, float baseAmount, CorruptionTarget mode, @Nullable String specificPathway) {
        if (caster.level().isClientSide()) return;
        OptionalInt casterSeq = BeyonderData.isBeyonder(caster) ? OptionalInt.of(BeyonderData.getSequence(caster, false, true)) : OptionalInt.empty();
        CorruptionManager.applyCorruption(target, new AbilityCorruptionSource(baseAmount, mode, specificPathway, BeyonderData.getPathway(caster, true), casterSeq),true);
    }
    public static void environmental(LivingEntity target, float baseAmount, String sourcePathway, int sourceSequence) {
        if (target.level().isClientSide()) return;
        CorruptionManager.applyCorruption(target, new AbilityCorruptionSource(baseAmount, CorruptionTarget.ALL_PATHWAYS, null, sourcePathway, OptionalInt.of(sourceSequence)), true);
    }
}