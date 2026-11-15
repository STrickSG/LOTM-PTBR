package de.jakob.lotm.dimension.forsaken_land.worldgen;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceRules.ConditionSource;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;

import static net.minecraft.world.level.levelgen.SurfaceRules.*;

/**
 * Surface blocks of the Forsaken Land: a sunless, withered continent of dead grass, coarse soil, gravel and bare rock.
 */
public final class ForsakenLandSurfaceRules {

    private ForsakenLandSurfaceRules() {}

    public static RuleSource build() {
        ConditionSource aboveWater = waterBlockCheck(-1, 0);
        ConditionSource shallowWater = waterStartCheck(-6, -1);
        ConditionSource shore = not(yBlockCheck(VerticalAnchor.absolute(64), 0));
        ConditionSource gravelBand = noiseCondition(Noises.GRAVEL, -0.06, 0.06);
        ConditionSource calciteBand = noiseCondition(Noises.CALCITE, -0.0125, 0.0125);

        RuleSource plainsTop = sequence(
                ifTrue(shore, block(Blocks.GRAVEL)),
                ifTrue(surfaceAbove(1.2), block(Blocks.COARSE_DIRT)),
                ifTrue(not(surfaceAbove(-2.0)), block(Blocks.ROOTED_DIRT)),
                block(Blocks.GRASS_BLOCK));

        RuleSource forestTop = sequence(
                ifTrue(shore, block(Blocks.GRAVEL)),
                ifTrue(surfaceAbove(0.5), block(Blocks.PODZOL)),
                ifTrue(not(surfaceAbove(-1.2)), block(Blocks.COARSE_DIRT)),
                block(Blocks.GRASS_BLOCK));

        RuleSource highlandsTop = sequence(
                ifTrue(steep(), block(Blocks.STONE)),
                ifTrue(calciteBand, block(Blocks.CALCITE)),
                ifTrue(gravelBand, block(Blocks.GRAVEL)),
                ifTrue(surfaceAbove(0.3), block(Blocks.STONE)),
                ifTrue(surfaceAbove(-0.9), block(Blocks.COARSE_DIRT)),
                block(Blocks.TUFF));

        RuleSource mireTop = sequence(
                ifTrue(surfaceAbove(0.3), block(Blocks.MUD)),
                ifTrue(not(surfaceAbove(-1.5)), block(Blocks.MOSS_BLOCK)),
                block(Blocks.GRASS_BLOCK));

        RuleSource barrensTop = sequence(
                ifTrue(shore, block(Blocks.GRAVEL)),
                ifTrue(noiseCondition(Noises.GRAVEL, -0.1, 0.1), block(Blocks.GRAVEL)),
                ifTrue(surfaceAbove(1.4), block(Blocks.BLACKSTONE)),
                ifTrue(not(surfaceAbove(-1.4)), block(Blocks.BASALT)),
                ifTrue(surfaceAbove(0.3), block(Blocks.TUFF)),
                block(Blocks.COARSE_DIRT));

        RuleSource riverFloor = sequence(
                ifTrue(surfaceAbove(1.0), block(Blocks.MUD)),
                block(Blocks.GRAVEL));

        RuleSource seaFloor = sequence(
                ifTrue(surfaceAbove(1.2), block(Blocks.TUFF)),
                ifTrue(not(surfaceAbove(-1.5)), block(Blocks.CLAY)),
                block(Blocks.GRAVEL));

        RuleSource top = sequence(
                ifTrue(isBiome(ForsakenLand.FORSAKEN_PLAINS), plainsTop),
                ifTrue(isBiome(ForsakenLand.WITHERED_FOREST), forestTop),
                ifTrue(isBiome(ForsakenLand.SHADOWED_HIGHLANDS), highlandsTop),
                ifTrue(isBiome(ForsakenLand.DEGENERATE_MIRE), mireTop),
                ifTrue(isBiome(ForsakenLand.ASHEN_BARRENS), barrensTop),
                ifTrue(isBiome(ForsakenLand.BLACKWATER_RIVER), riverFloor),
                ifTrue(isBiome(ForsakenLand.SEA_OF_RUINS), seaFloor),
                block(Blocks.GRASS_BLOCK));

        RuleSource under = sequence(
                ifTrue(isBiome(ForsakenLand.SHADOWED_HIGHLANDS), block(Blocks.STONE)),
                ifTrue(isBiome(ForsakenLand.DEGENERATE_MIRE), block(Blocks.MUD)),
                ifTrue(isBiome(ForsakenLand.ASHEN_BARRENS),
                        sequence(ifTrue(surfaceAbove(1.4), block(Blocks.BLACKSTONE)), block(Blocks.TUFF))),
                ifTrue(isBiome(ForsakenLand.BLACKWATER_RIVER, ForsakenLand.SEA_OF_RUINS), block(Blocks.GRAVEL)),
                block(Blocks.DIRT));

        RuleSource underwaterFloor = sequence(
                ifTrue(isBiome(ForsakenLand.DEGENERATE_MIRE), block(Blocks.MUD)),
                ifTrue(isBiome(ForsakenLand.SEA_OF_RUINS), seaFloor),
                ifTrue(isBiome(ForsakenLand.BLACKWATER_RIVER), riverFloor),
                block(Blocks.GRAVEL));

        RuleSource mirePuddles = ifTrue(isBiome(ForsakenLand.DEGENERATE_MIRE),
                ifTrue(yBlockCheck(VerticalAnchor.absolute(62), 0),
                        ifTrue(not(yBlockCheck(VerticalAnchor.absolute(63), 0)),
                                ifTrue(noiseCondition(Noises.SWAMP, 0.0), block(Blocks.WATER)))));

        RuleSource surface = sequence(
                ifTrue(ON_FLOOR, sequence(mirePuddles, ifTrue(aboveWater, top))),
                ifTrue(shallowWater, ifTrue(UNDER_FLOOR, under)),
                ifTrue(ON_FLOOR, underwaterFloor));

        return sequence(
                ifTrue(verticalGradient("bedrock_floor", VerticalAnchor.bottom(), VerticalAnchor.aboveBottom(5)),
                        block(Blocks.BEDROCK)),
                ifTrue(abovePreliminarySurface(), surface),
                ifTrue(verticalGradient("deepslate", VerticalAnchor.absolute(0), VerticalAnchor.absolute(8)),
                        block(Blocks.DEEPSLATE)));
    }

    private static ConditionSource surfaceAbove(double value) {
        return noiseCondition(Noises.SURFACE, value / 8.25, Double.MAX_VALUE);
    }

    private static RuleSource block(Block block) {
        return SurfaceRules.state(block.defaultBlockState());
    }
}
