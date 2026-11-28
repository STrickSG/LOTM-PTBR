package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class FinalDeath {
    private FinalDeath() {}

    private static final Map<UUID, Long> MARKED = new HashMap<>();

    public static void mark(LivingEntity entity, int ticks) {
        if (BeyonderData.isBeyonder(entity) && "black_emperor".equals(BeyonderData.getPathway(entity))) return;
        MARKED.put(entity.getUUID(), entity.level().getGameTime() + ticks);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        Long until = MARKED.remove(event.getEntity().getUUID());
        if (until == null || until < event.getEntity().level().getGameTime()) return;
        if (event.isCanceled()) event.setCanceled(false);
    }
}
