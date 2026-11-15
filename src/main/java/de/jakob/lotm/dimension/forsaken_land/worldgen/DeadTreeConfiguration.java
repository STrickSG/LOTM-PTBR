package de.jakob.lotm.dimension.forsaken_land.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A leafless, long dead tree. {@code log} should be a block with an {@code axis} property.
 */
public record DeadTreeConfiguration(BlockState log, int minHeight, int maxHeight, float branchChance,
                                    float brokenChance) implements FeatureConfiguration {

    public static final Codec<DeadTreeConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockState.CODEC.fieldOf("log").forGetter(DeadTreeConfiguration::log),
            Codec.intRange(1, 32).fieldOf("min_height").forGetter(DeadTreeConfiguration::minHeight),
            Codec.intRange(1, 32).fieldOf("max_height").forGetter(DeadTreeConfiguration::maxHeight),
            Codec.floatRange(0f, 1f).fieldOf("branch_chance").forGetter(DeadTreeConfiguration::branchChance),
            Codec.floatRange(0f, 1f).fieldOf("broken_chance").forGetter(DeadTreeConfiguration::brokenChance)
    ).apply(instance, DeadTreeConfiguration::new));
}
