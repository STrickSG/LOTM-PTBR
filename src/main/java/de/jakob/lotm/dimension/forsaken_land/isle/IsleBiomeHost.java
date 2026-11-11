package de.jakob.lotm.dimension.forsaken_land.isle;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

public interface IsleBiomeHost {

    @FunctionalInterface
    interface BiomeOverride {
        @Nullable
        Holder<Biome> at(int quartX, int quartZ);
    }

    @Nullable
    BiomeOverride lotm$biomeOverride();

    void lotm$setBiomeOverride(@Nullable BiomeOverride override);
}
