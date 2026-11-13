package de.jakob.lotm.dimension.abyss.Flith;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class ModFilthClient {
    private static final ResourceLocation[] STILL = variants("block/liquid_filth_still");
    private static final ResourceLocation[] FLOWING = variants("block/liquid_filth_flow");
    private static final ResourceLocation OVERLAY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "block/liquid_filth_still_0");
    private static final int TINT = 0xFFFFFFFF;
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public @NotNull ResourceLocation getStillTexture() { return STILL[0]; }
            @Override public @NotNull ResourceLocation getFlowingTexture() { return FLOWING[0]; }

            @Override
            public @NotNull ResourceLocation getStillTexture(@NotNull FluidState state, @NotNull BlockAndTintGetter getter, @NotNull BlockPos pos) {
                return pick(STILL, pos);
            }
            @Override
            public @NotNull ResourceLocation getFlowingTexture(@NotNull FluidState state, @NotNull BlockAndTintGetter getter, @NotNull BlockPos pos) {
                return pick(FLOWING, pos);
            }

            @Override
            public ResourceLocation getOverlayTexture() {return OVERLAY;}
            @Override
            public int getTintColor() {return TINT;}
        }, ModFilth.LIQUID_FILTH_TYPE.get());
    }
    private static ResourceLocation[] variants(String base) {
        ResourceLocation[] out = new ResourceLocation[4];
        for (int i = 0; i < 4; i++) out[i] = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, base + "_" + i);
        return out;
    }
    private static ResourceLocation pick(ResourceLocation[] arr, BlockPos pos) {return arr[Math.floorMod(Mth.getSeed(pos.getX(), pos.getY(), pos.getZ()), arr.length)];}
}
