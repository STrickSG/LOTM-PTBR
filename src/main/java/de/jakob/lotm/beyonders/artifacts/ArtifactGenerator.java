package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class ArtifactGenerator {
    public enum Method {ANVIL, TIME, LOSING_CONTROL, CORRUPTION, PARAGON}

    public record Source(String pathway, int sequence) {}

    public record GeneratedArtifact(SealedArtifactData data, boolean bonded) {}

    private static final int[] ABILITY_POINTS = {20, 16, 13, 11, 9, 7, 6, 4, 3, 2};
    private static final int[] NEGATIVE_POINTS = {24, 24, 19, 16, 13, 11, 9, 7, 6, 5};
    private static final float SAME_PATHWAY_BONUS = 0.15f;
    private static final float NEIGHBOR_BONUS = 0.10f;
    private static final float UNBONDED_NEGATIVE_MULTIPLIER = 1.2f;
    private static final float LOSING_CONTROL_NEGATIVE_MULTIPLIER = 1.15f;
    private static final float CORRUPTION_NEGATIVE_MULTIPLIER = 1.35f;
    private static final float CORRUPTED_NEGATIVE_MULTIPLIER = 1.25f;
    private static final float PARAGON_ABILITY_MULTIPLIER = 1.15f;
    private static final int HEAVY_GRADE = 1;
    private static final int HEAVY_COST = 6;

    private ArtifactGenerator() {
    }

    public static boolean absorbable(Source base, Source other) {
        return other.pathway().equals(base.pathway()) || PathwayConflicts.adjacent(base.pathway(), other.pathway());
    }

    public static GeneratedArtifact generate(Source base, List<Source> additional, Method method, ArtifactAbilityType bondedType, boolean corrupted, Random random) {
        int sequence = Math.max(0, Math.min(9, base.sequence()));
        List<String> pathways = new ArrayList<>();
        pathways.add(base.pathway());
        float bonus = 1f;
        for (Source source : additional) {
            if (!absorbable(base, source)) continue;
            boolean same = source.pathway().equals(base.pathway());
            bonus *= 1f + (same ? SAME_PATHWAY_BONUS : NEIGHBOR_BONUS);
            if (!pathways.contains(source.pathway())) pathways.add(source.pathway());
        }
        List<PricedAbility> pool = abilityPool(pathways, sequence);
        boolean anyAbility = bondedType == ArtifactAbilityType.BLOCK;
        boolean bonded = bondedType != null && (anyAbility || pool.stream().anyMatch(priced -> priced.ability().getArtifactType() == bondedType));
        float abilityMultiplier = bonus * (method == Method.PARAGON ? PARAGON_ABILITY_MULTIPLIER : 1f);
        float negativeMultiplier = bonus;
        if (!bonded) negativeMultiplier *= UNBONDED_NEGATIVE_MULTIPLIER;
        if (method == Method.LOSING_CONTROL) negativeMultiplier *= LOSING_CONTROL_NEGATIVE_MULTIPLIER;
        if (method == Method.CORRUPTION) negativeMultiplier *= CORRUPTION_NEGATIVE_MULTIPLIER;
        if (corrupted) negativeMultiplier *= CORRUPTED_NEGATIVE_MULTIPLIER;

        int abilityPoints = Math.round(ABILITY_POINTS[sequence] * abilityMultiplier);
        int negativePoints = Math.round(NEGATIVE_POINTS[sequence] * negativeMultiplier);
        List<Ability> abilities = pickAbilities(pool, bonded && !anyAbility ? bondedType : null, abilityPoints, random);
        List<NegativeEffect> negatives = pickNegatives(pathways, sequence, negativePoints, corrupted || method == Method.CORRUPTION, random);
        ArtifactAbilityType type = anyAbility || abilities.isEmpty() ? (bonded ? bondedType : ArtifactAbilityType.ITEM) : abilities.getFirst().getArtifactType();
        return new GeneratedArtifact(new SealedArtifactData(base.pathway(), sequence, abilities, negatives, type.name()), bonded);
    }

    private record PricedAbility(Ability ability, int cost) {}

    private static List<PricedAbility> abilityPool(List<String> pathways, int sequence) {
        List<PricedAbility> pool = new ArrayList<>();
        for (String pathway : pathways) {
            for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence)) {
                if (!ability.canBeUsedInArtifact || KnowledgeModifications.abilityBlocked(ability.getId())) continue;
                if (pool.stream().anyMatch(priced -> priced.ability() == ability)) continue;
                Integer requirement = ability.getRequirements().get(pathway);
                if (requirement == null) continue;
                pool.add(new PricedAbility(ability, Math.max(1, 10 - requirement)));
            }
        }
        pool.sort(Comparator.comparing(priced -> priced.ability().getId()));
        return pool;
    }

    private static List<Ability> pickAbilities(List<PricedAbility> pool, ArtifactAbilityType bondedType, int points, Random random) {
        List<Ability> chosen = new ArrayList<>();
        ArtifactAbilityType[] type = {bondedType};
        int remaining = points;
        while (true) {
            int budget = remaining;
            List<PricedAbility> affordable = pool.stream()
                    .filter(priced -> priced.cost() <= budget && !chosen.contains(priced.ability()))
                    .filter(priced -> type[0] == null || priced.ability().getArtifactType() == type[0])
                    .toList();
            if (affordable.isEmpty()) break;
            PricedAbility picked = affordable.get(random.nextInt(affordable.size()));
            chosen.add(picked.ability());
            if (type[0] == null) type[0] = picked.ability().getArtifactType();
            remaining -= picked.cost();
        }
        if (chosen.isEmpty()) {
            pool.stream().filter(priced -> type[0] == null || priced.ability().getArtifactType() == type[0])
                    .min(Comparator.comparingInt(PricedAbility::cost)).ifPresent(priced -> chosen.add(priced.ability()));
        }
        return chosen;
    }

    private static List<NegativeEffect> pickNegatives(List<String> pathways, int sequence, int points, boolean severe, Random random) {
        List<NegativeEffect.NegativeEffectType> pool = NegativeEffect.artifactPool(pathways, sequence);
        List<NegativeEffect.NegativeEffectType> chosen = new ArrayList<>();
        int remaining = points;
        if (SealedArtifactHandler.getGrade(sequence) <= HEAVY_GRADE) {
            List<NegativeEffect.NegativeEffectType> heavy = pool.stream().filter(type -> NegativeEffect.pointCost(type) >= HEAVY_COST).toList();
            if (!heavy.isEmpty()) {
                NegativeEffect.NegativeEffectType picked = heavy.get(random.nextInt(heavy.size()));
                chosen.add(picked);
                remaining -= NegativeEffect.pointCost(picked);
            }
        }
        while (true) {
            int budget = remaining;
            List<NegativeEffect.NegativeEffectType> affordable = pool.stream()
                    .filter(type -> NegativeEffect.pointCost(type) <= budget && !chosen.contains(type)).toList();
            if (affordable.isEmpty()) break;
            NegativeEffect.NegativeEffectType picked = affordable.get(random.nextInt(affordable.size()));
            if (severe) {
                NegativeEffect.NegativeEffectType other = affordable.get(random.nextInt(affordable.size()));
                if (NegativeEffect.pointCost(other) > NegativeEffect.pointCost(picked)) picked = other;
            }
            chosen.add(picked);
            remaining -= NegativeEffect.pointCost(picked);
        }
        if (chosen.isEmpty() && !pool.isEmpty()) {
            chosen.add(pool.stream().min(Comparator.comparingInt(NegativeEffect::pointCost)).get());
        }
        List<NegativeEffect> effects = new ArrayList<>();
        for (NegativeEffect.NegativeEffectType type : chosen) effects.add(new NegativeEffect(type, sequence, null, sequence));
        return effects;
    }
}
