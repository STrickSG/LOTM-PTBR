package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

public final class ChernobylTerrainAccess {

    private ChernobylTerrainAccess() {}

    public static void install(ServerLevel level, RandomState random, DensityFunction vanillaFinal, DensityFunction continents,
                               @Nullable CourtFrame court) {
        ChernobylLayout.load(level.getStructureManager());
        ChernobylSites.install(random, level.getSeed(), vanillaFinal, continents, random.router().ridges(), court);
    }

    public static DensityFunction wrap(DensityFunction terrain, SimplexNoise rough) {
        return new ChernobylTerrain(terrain, rough);
    }

    public static DensityFunction unwrap(DensityFunction terrain) {
        return terrain instanceof ChernobylTerrain t ? t.vanilla() : terrain;
    }
}
