package de.jakob.lotm.beyonders.abilities.sun.holy_water;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HolyWaterEffects {
    public static final int HOLY_WATER_SEQUENCE = 4;
    private static final int PURIFY_TICKS = 60;

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide) return;
        if (entity.tickCount % 10 != 0 || entity.isSpectator()) return;
        if (!entity.isInFluidType(ModHolyWater.TYPE.get())) return;
        SunPurity.purifyAtSequence(entity, HOLY_WATER_SEQUENCE, PURIFY_TICKS);
    }
}
