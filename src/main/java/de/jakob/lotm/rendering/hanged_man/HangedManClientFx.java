package de.jakob.lotm.rendering.hanged_man;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public final class HangedManClientFx {

    private HangedManClientFx() {
    }

    public static boolean attachAtFeet(Entity entity, String name, double scale) {
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name));
        if (fx == null) return false;
        EntityEffectExecutor executor = new EntityEffectExecutor(fx, entity.level(), entity, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        executor.setOffset(0, -entity.getEyeHeight(), 0);
        executor.setScale(new org.joml.Vector3f((float) scale, (float) scale, (float) scale));
        try {
            executor.start();
        } catch (java.util.ConcurrentModificationException ignored) {
            return false;
        }
        return true;
    }
}
