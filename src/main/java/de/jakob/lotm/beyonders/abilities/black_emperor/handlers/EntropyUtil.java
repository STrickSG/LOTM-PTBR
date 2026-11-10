package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityId;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class EntropyUtil {

    private static final List<Holder<MobEffect>> POTION_HARMFUL_EFFECTS = List.of(
            MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.DIG_SLOWDOWN,
            MobEffects.CONFUSION,
            MobEffects.BLINDNESS,
            MobEffects.HUNGER,
            MobEffects.WEAKNESS,
            MobEffects.POISON,
            MobEffects.WITHER,
            MobEffects.UNLUCK,
            MobEffects.DARKNESS,
            MobEffects.WEAVING,
            MobEffects.WIND_CHARGED
    );

    private EntropyUtil() {
    }

    // Stretches every cooldown the target
     public static void strainCooldowns(LivingEntity target, float factor) {
        if (!(target instanceof ServerPlayer player) || factor <= 1.0f) return;

        AbilityCooldownComponent component = player.getData(ModAttachments.COOLDOWN_COMPONENT);
        Map<String, Integer> current = component.getCooldowns();
        if (current.isEmpty()) return;

        Map<String, Integer> strained = new HashMap<>();
        for (Map.Entry<String, Integer> entry : current.entrySet()) {
            strained.put(entry.getKey(), Math.max(1, Math.round(entry.getValue() * factor)));
        }

        component.setCooldowns(strained);
        AbilityCooldownComponent.syncToClient(player);
    }

    // Burns away a fraction of the target's current spirituality.
    public static void drainSpirituality(LivingEntity target, float fraction) {
        float current = BeyonderData.getSpirituality(target);
        if (current <= 0f || fraction <= 0f) return;

        BeyonderData.reduceSpirituality(target, current * Math.min(1.0f, fraction));
    }

    public static void applyLosingControl(LivingEntity target, int amplifier, int durationTicks) {
        int level = Math.max(0, Math.min(9, amplifier));
        target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, Math.max(1, durationTicks),
                level, false, false, false));
    }

    // Applies every potion-obtainable harmful effect at level II.
    public static void applyAllHarmfulEffects(LivingEntity target, int durationTicks) {
        for (Holder<MobEffect> effect : POTION_HARMFUL_EFFECTS) {
            target.addEffect(new MobEffectInstance(effect, durationTicks, 1, false, true, true));
        }
    }

    // Randomizes the mode of the ability currently selected on the target's wheel.
    public static void randomizeSelectedMode(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) return;

        AbilityWheelComponent wheel = player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT);
        int selected = wheel.getSelectedAbility();
        if (selected < 0 || selected >= wheel.getAbilities().size()) return;

        var ability = AbilityId.parse(wheel.getAbilities().get(selected)).resolve();
        if (!(ability instanceof SelectableAbility selectable)) return;

        int modes = selectable.getSequenceDependantAbilityNames(BeyonderData.getSequence(player)).length;
        if (modes < 2) return;

        selectable.setSelectedAbility(player, player.getRandom().nextInt(modes));
    }

    // Shuffles the order of the abilities on the target's wheel.
    public static void shuffleWheel(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) return;

        AbilityWheelComponent wheel = player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT);
        ArrayList<String> abilities = new ArrayList<>(wheel.getAbilities());
        if (abilities.size() < 2) return;

        Collections.shuffle(abilities, new Random(player.getRandom().nextLong()));
        AbilityWheelHelper.setAbilities(player, abilities);
    }
}