package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CorruptionFoodHandler {
    private record Snapshot(int foodLevel, float saturation) {}
    private static final Map<UUID, Snapshot> before = new ConcurrentHashMap<>();
    @SubscribeEvent
    public static void onStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().getFoodProperties(player) == null) return;
        if (multiplier(player) >= 1f) return;
        FoodData food = player.getFoodData();
        before.put(player.getUUID(), new Snapshot(food.getFoodLevel(), food.getSaturationLevel()));
    }
    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Snapshot snapshot = before.remove(player.getUUID());
        if (snapshot == null) return;
        float multiplier = multiplier(player);
        FoodData food = player.getFoodData();
        int foodGain = food.getFoodLevel() - snapshot.foodLevel();
        float saturationGain = food.getSaturationLevel() - snapshot.saturation();
        if (foodGain <= 0 && saturationGain <= 0) return;
        food.setFoodLevel(snapshot.foodLevel() + Math.round(Math.max(0, foodGain) * multiplier));
        food.setSaturation(snapshot.saturation() + Math.max(0f, saturationGain) * multiplier);
    }
    private static float multiplier(ServerPlayer player) {
        float m = 1f;
        if (CorruptionEffects.has(player, "abyss")) m *= 0.5f;
        if (CorruptionEffects.has(player, "death")) m *= 0.5f;
        return m;
    }
}