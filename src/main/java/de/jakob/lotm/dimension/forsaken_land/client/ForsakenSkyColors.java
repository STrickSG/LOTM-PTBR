package de.jakob.lotm.dimension.forsaken_land.client;

import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ForsakenSkyColors {

    private ForsakenSkyColors() {}

    private static final Vec3 ZENITH   = new Vec3(0.006, 0.006, 0.012);
    private static final Vec3 HORIZON  = new Vec3(0.028, 0.031, 0.043);
    private static final Vec3 FLASH    = new Vec3(0.30, 0.31, 0.42);
    private static final Vec3 FOG_WALL = new Vec3(0.36, 0.36, 0.38);

    public static Vec3 zenith(float flash, float barrier) {
        return ZENITH.add(FLASH.scale(0.3 * flash)).lerp(FOG_WALL.scale(0.85), barrier);
    }

    public static Vec3 horizon(float flash, float barrier) {
        return HORIZON.add(FLASH.scale(flash)).lerp(FOG_WALL, barrier);
    }
}
