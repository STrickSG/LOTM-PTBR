package de.jakob.lotm.beyonders.corruption.effect.twilight_giant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//your height increases by +0.25, food fills you up less and gives less saturation, your arm reach stays the same, and you are slower.
//height: +0.25 on the SCALE attribute
//slower: -10% movement speed
//food: any food/saturation GAIN is cut to 60% (food) and 60% (saturation)
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class TwilightGiantMinorEffects implements CorruptionEffectProvider {

    public static final String PATHWAY = "twilight_giant";
    private static final ResourceLocation SCALE_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_giant_scale");
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_giant_slow");
    private static final double HEIGHT_BONUS = 0.25;
    private static final double SPEED_PENALTY = -0.10;
    private static final float FOOD_FACTOR = 0.6f;
    private static final float SATURATION_FACTOR = 0.6f;

    private static final Map<UUID, float[]> LAST_FOOD = new ConcurrentHashMap<>();

    @Override public String getPathway() { return PATHWAY; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getModifier(SCALE_ID) == null) {
            scale.addOrUpdateTransientModifier(new AttributeModifier(SCALE_ID, HEIGHT_BONUS, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        if (!CorruptionEffects.has(player, PATHWAY)) { LAST_FOOD.remove(id); return; }
        FoodData food = player.getFoodData();
        int level = food.getFoodLevel();
        float saturation = food.getSaturationLevel();
        float[] last = LAST_FOOD.get(id);
        if (last != null) {
            int gain = level - (int) last[0];
            if (gain > 0) {
                level = (int) last[0] + Math.round(gain * FOOD_FACTOR);
                food.setFoodLevel(level);
            }
            float saturationGain = saturation - last[1];
            if (saturationGain > 0f) {
                saturation = Math.min(level, last[1] + saturationGain * SATURATION_FACTOR);
                food.setSaturation(saturation);
            }
        }
        LAST_FOOD.put(id, new float[]{level, saturation});
    }
    @Override
    public void reset(ServerPlayer player) {
        LAST_FOOD.remove(player.getUUID());
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null) scale.removeModifier(SCALE_ID);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
    }
}