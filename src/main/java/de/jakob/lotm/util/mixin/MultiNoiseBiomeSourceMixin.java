package de.jakob.lotm.util.mixin;

import de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle;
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
    private boolean lotm$isleHost;

    @Override
    public boolean lotm$isIsleHost() {
        return lotm$isleHost;
    }

    @Override
    public void lotm$setIsleHost(boolean host) {
        lotm$isleHost = host;
    }

    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"), cancellable = true)
    private void lotm$forsakenIsle(int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
        if (!lotm$isleHost) return;
        Holder<Biome> biome = ForsakenIsle.biomeAt(x, z);
        if (biome != null) cir.setReturnValue(biome);
    }
}
