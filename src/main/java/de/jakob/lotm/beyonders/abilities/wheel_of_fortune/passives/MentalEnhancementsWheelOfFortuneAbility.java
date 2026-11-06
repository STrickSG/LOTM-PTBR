package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MentalEnhancementsWheelOfFortuneAbility extends PassiveAbility {

    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mental_enhancements_wheel_of_fortune");
    private static final double SPEED = 0.05;
    private static final float SANITY = 1f / 1.05f;

    public MentalEnhancementsWheelOfFortuneAbility(String id) {
        super(id);
    }

    public static float sanityDrain(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("mental_enhancements_wheel_of_fortune_ability");
        if (ability == null || !ability.shouldApplyTo(entity)) return 1f;
        return SANITY;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 8));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier existing = speed.getModifier(SPEED_ID);
        if (existing != null && existing.amount() == SPEED) return;
        speed.removeModifier(SPEED_ID);
        speed.addTransientModifier(new AttributeModifier(SPEED_ID, SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
    }
}
