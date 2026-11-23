package de.jakob.lotm.dimension;

import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.fx.FXRuntime;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class RiverOfFateClient {

    private static List<Sky> skies;

    private RiverOfFateClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            stop();
            return;
        }
        if (!mc.level.dimension().equals(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY)) {
            stop();
            return;
        }
        for (Sky sky : skies()) ensure(mc.level, sky);
    }

    private static List<Sky> skies() {
        if (skies != null) return skies;
        List<Sky> built = new ArrayList<>();
        int n = 0;
        for (int x = -90; x <= 90; x += 15) {
            double z = Math.sin(x * 0.08) * 3.0;
            built.add(new Sky(n % 2 == 0 ? "fate_wheels_reverse" : "fate_wheels", x + 0.5, 78, z + 0.5));
            n++;
        }
        built.add(new Sky("fate_ouroboros", 0.5, 108, 0.5));
        skies = built;
        return built;
    }

    private static void ensure(ClientLevel level, Sky sky) {
        FXRuntime runtime = sky.executor == null ? null : sky.executor.getRuntime();
        if (runtime != null && runtime.isAlive()) return;
        if (!level.isLoaded(sky.pos)) return;
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, sky.fx));
        if (fx == null) return;
        if (runtime != null) runtime.destroy(true);
        BlockEffectExecutor executor = new BlockEffectExecutor(fx, level, sky.pos);
        executor.setOffset(sky.ox, sky.oy, sky.oz);
        executor.setScale(1.0, 1.0, 1.0);
        executor.setCheckState(false);
        executor.setAllowMulti(true);
        executor.start();
        sky.executor = executor;
    }

    private static void stop() {
        if (skies == null) return;
        for (Sky sky : skies) {
            if (sky.executor == null) continue;
            FXRuntime runtime = sky.executor.getRuntime();
            if (runtime != null) runtime.destroy(true);
            sky.executor = null;
        }
    }

    private static final class Sky {
        final String fx;
        final BlockPos pos;
        final double ox;
        final double oy;
        final double oz;
        BlockEffectExecutor executor;

        Sky(String fx, double x, double y, double z) {
            BlockPos pos = BlockPos.containing(x, y, z);
            this.fx = fx;
            this.pos = pos;
            this.ox = x - pos.getX() - 0.5;
            this.oy = y - pos.getY() - 0.5;
            this.oz = z - pos.getZ() - 0.5;
        }
    }
}
