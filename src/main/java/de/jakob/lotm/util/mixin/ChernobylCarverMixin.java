package de.jakob.lotm.util.mixin;

import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.StructureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ChernobylCarverMixin {

    @Inject(method = "applyCarvers", at = @At("HEAD"), cancellable = true)
    private void lotm$noCavesInTheHill(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                                       StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step,
                                       CallbackInfo ci) {
        if (!ChernobylSites.isFor(random)) return;
        int x = chunk.getPos().getMiddleBlockX(), z = chunk.getPos().getMiddleBlockZ();
        if (ChernobylSites.near(x, z) != null) ci.cancel();
    }
}
