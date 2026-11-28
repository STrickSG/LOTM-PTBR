package de.jakob.lotm.dimension;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class MirrorWorldDimensionEffects {

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mirror_world"),
                new MirrorWorldEffects()
        );
    }
    
    public static class MirrorWorldEffects extends DimensionSpecialEffects {
        public MirrorWorldEffects() {
            super(
                    Float.NaN,
                    true,
                    SkyType.NONE,
                    false,
                    false
            );
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return new Vec3(0.035, 0.02, 0.055);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return true;
        }
    }
}