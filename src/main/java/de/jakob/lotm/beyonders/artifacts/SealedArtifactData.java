package de.jakob.lotm.beyonders.artifacts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Data component for sealed artifacts containing abilities and negative effects
 */
public record SealedArtifactData(
        String pathway,
        int sequence,
        List<Ability> abilities,
        List<NegativeEffect> negativeEffect,
        String abilityType
) {

    public SealedArtifactData(String pathway, int sequence, List<Ability> abilities, List<NegativeEffect> negativeEffect) {
        this(pathway, sequence, abilities, negativeEffect, inferType(abilities).name());
    }

    private static ArtifactAbilityType inferType(List<Ability> abilities) {
        for (Ability ability : abilities) {
            if (ability != null) return ability.getArtifactType();
        }
        return ArtifactAbilityType.ITEM;
    }

    public ArtifactAbilityType type() {
        return ArtifactAbilityType.parse(abilityType);
    }

    public static final Codec<SealedArtifactData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("pathway").forGetter(SealedArtifactData::pathway),
                    Codec.INT.fieldOf("sequence").forGetter(SealedArtifactData::sequence),
                    Codec.list(Codec.STRING)
                            .xmap(
                                    // String IDs -> Ability objects (with null filtering)
                                    ids -> ids.stream()
                                            .map(id -> {
                                                try {
                                                    return LOTMCraft.abilityHandler.getById(id);
                                                } catch (Exception e) {
                                                    return null;
                                                }
                                            })
                                            .filter(ability -> ability != null)
                                            .collect(Collectors.toList()),
                                    // Ability objects -> String IDs
                                    abilities -> abilities.stream()
                                            .filter(Objects::nonNull)
                                            .map(Ability::getId)
                                            .collect(Collectors.toList())
                            )
                            .fieldOf("abilities")
                            .orElse(Collections.emptyList()) // Fallback to empty list
                            .forGetter(SealedArtifactData::abilities),
                    Codec.list(NegativeEffect.CODEC)
                            .fieldOf("negative_effect")
                            .orElseGet(() -> NegativeEffect.createDefault()) // Fallback to default
                            .forGetter(SealedArtifactData::negativeEffect),
                    Codec.STRING.optionalFieldOf("ability_type", "").forGetter(SealedArtifactData::abilityType)
            ).apply(instance, (pathway, sequence, abilities, negatives, type) -> type.isEmpty()
                    ? new SealedArtifactData(pathway, sequence, abilities, negatives)
                    : new SealedArtifactData(pathway, sequence, abilities, negatives, type))
    );
}