package de.jakob.lotm.util.mixin;

import de.jakob.lotm.dimension.forsaken_land.isle.IsleBiomeHost;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultiNoiseBiomeSource.class, priority = 500)
public abstract class MultiNoiseBiomeSourceMixin implements IsleBiomeHost {

    @Unique
    private IsleBiomeHost.BiomeOverride lotm$override;

    @Override
    public IsleBiomeHost.BiomeOverride lotm$biomeOverride() {
        return lotm$override;
    }

    @Override
    public void lotm$setBiomeOverride(IsleBiomeHost.BiomeOverride override) {
        lotm$override = override;
    }

    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"), cancellable = true)
    private void lotm$forsakenIsle(int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
        IsleBiomeHost.BiomeOverride override = lotm$override;
        if (override == null) return;
        Holder<Biome> biome = override.at(x, z);
        if (biome != null) cir.setReturnValue(biome);
    }
}
