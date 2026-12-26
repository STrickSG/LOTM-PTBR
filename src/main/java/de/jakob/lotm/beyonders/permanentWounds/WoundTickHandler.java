package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.HealingBlock;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.function.ToIntFunction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class WoundTickHandler {
    private static final ResourceLocation CAPACITY_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "wound_capacity");
    private static final int EFFECT_INTERVAL = 40;
    private static final int EFFECT_DURATION = 60;
    private static final int HEAL_INTERVAL = 100;
    private static final int MAX_AMPLIFIER = 3;
    private static final float BLEED_DAMAGE = 0.5f;
    private static final float REGENERATION_BONUS = 0.5f;
    private static final float REGROWTH_SPEED = 4f;
    public static final List<ToIntFunction<ServerPlayer>> REGENERATION_SOURCES = new ArrayList<>();

    private WoundTickHandler() {
    }

    private static void add(Map<Holder<MobEffect>, Integer> effects, Holder<MobEffect> effect, int amount) {
        effects.merge(effect, amount, Integer::sum);
    }

    private static void collect(WoundData.Injury injury, Map<Holder<MobEffect>, Integer> effects) {
        int level = injury.severity().ordinal() / 2 + 1;
        InjuryType type = injury.kind();
        if (injury.organ() != null) {
            switch (injury.organ()) {
                case BRAIN -> {
                    add(effects, MobEffects.MOVEMENT_SLOWDOWN, level);
                    if (injury.severity().ordinal() >= WoundData.Severity.SEVERE.ordinal()) add(effects, MobEffects.CONFUSION, 1);
                }
                case HEART -> {
                    add(effects, MobEffects.WEAKNESS, level);
                    add(effects, MobEffects.MOVEMENT_SLOWDOWN, level);
                }
                case LUNGS -> {
                    add(effects, MobEffects.MOVEMENT_SLOWDOWN, level);
                    add(effects, MobEffects.DIG_SLOWDOWN, level);
                }
                case LIVER, KIDNEYS -> {
                    add(effects, MobEffects.HUNGER, level);
                    if (injury.severity() == WoundData.Severity.CRITICAL) add(effects, MobEffects.WEAKNESS, 1);
                }
                case STOMACH -> add(effects, MobEffects.HUNGER, level + 1);
            }
            return;
        }
        if (type == null || injury.severity() == WoundData.Severity.MINOR) return;
        boolean arm = injury.part() == WoundData.BodyPart.LEFT_ARM || injury.part() == WoundData.BodyPart.RIGHT_ARM;
        boolean leg = injury.part() == WoundData.BodyPart.LEFT_LEG || injury.part() == WoundData.BodyPart.RIGHT_LEG;
        switch (type) {
            case FRACTURE, SEVERED, SPRAIN, FROSTBITE -> {
                if (arm) add(effects, MobEffects.DIG_SLOWDOWN, level);
                if (arm && type != InjuryType.SPRAIN) add(effects, MobEffects.WEAKNESS, level);
                if (leg) add(effects, MobEffects.MOVEMENT_SLOWDOWN, level);
                if (injury.part() == WoundData.BodyPart.TORSO) add(effects, MobEffects.MOVEMENT_SLOWDOWN, level);
            }
            case BURN -> add(effects, MobEffects.WEAKNESS, level);
            case BRUISE -> {
                if (leg) add(effects, MobEffects.MOVEMENT_SLOWDOWN, 1);
            }
            default -> {
            }
        }
    }

    private static boolean bleeding(WoundData.Injury injury) {
        InjuryType type = injury.kind();
        return type != null && type.bleeds && injury.severity().ordinal() >= WoundData.Severity.SEVERE.ordinal();
    }

    private static int regeneration(ServerPlayer player) {
        if (HealingBlock.blocked(player)) return 0;
        int strength = 0;
        MobEffectInstance effect = player.getEffect(MobEffects.REGENERATION);
        if (effect != null) strength += effect.getAmplifier() + 1;
        for (ToIntFunction<ServerPlayer> source : REGENERATION_SOURCES) strength += source.applyAsInt(player);
        return strength;
    }

    private static void updateCapacity(ServerPlayer player, WoundData data) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        boolean exempt = BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player) <= 2;
        double lost = Wounds.enabled(player.level()) && !exempt ? data.lostCapacity() : 0;
        AttributeModifier existing = maxHealth.getModifier(CAPACITY_ID);
        if (lost <= 0) {
            if (existing != null) maxHealth.removeModifier(CAPACITY_ID);
            return;
        }
        if (existing != null && Math.abs(existing.amount() + lost) < 1.0E-4) return;
        maxHealth.removeModifier(CAPACITY_ID);
        maxHealth.addTransientModifier(new AttributeModifier(CAPACITY_ID, -lost, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        WoundData data = Wounds.get(player);
        updateCapacity(player, data);
        if (!Wounds.enabled(player.level()) || data.injuries().isEmpty()) return;
        if (player.tickCount % EFFECT_INTERVAL == 0) {
            Map<Holder<MobEffect>, Integer> effects = new HashMap<>();
            int bleeds = 0;
            for (WoundData.Injury injury : data.injuries()) {
                collect(injury, effects);
                if (bleeding(injury)) bleeds++;
            }
            for (Map.Entry<Holder<MobEffect>, Integer> entry : effects.entrySet()) {
                player.addEffect(new MobEffectInstance(entry.getKey(), EFFECT_DURATION, Math.min(MAX_AMPLIFIER, entry.getValue() - 1), true, false, true));
            }
            if (bleeds > 0) player.hurt(player.damageSources().magic(), BLEED_DAMAGE * bleeds);
        }
        if (player.tickCount % HEAL_INTERVAL == 0) {
            int regeneration = regeneration(player);
            Wounds.update(player, wounds -> {
                List<WoundData.Injury> healed = new ArrayList<>();
                for (WoundData.Injury injury : wounds.injuries()) {
                    float step = (float) HEAL_INTERVAL / Math.max(1, injury.healTicks());
                    if (injury.kind() == InjuryType.SEVERED) {
                        if (regeneration <= 0) {
                            healed.add(injury);
                            continue;
                        }
                        float progress = injury.healed() + step * regeneration * REGROWTH_SPEED;
                        if (progress < 1f) healed.add(injury.withHealed(progress));
                        continue;
                    }
                    if (!injury.started() && regeneration <= 0) {
                        healed.add(injury);
                        continue;
                    }
                    WoundData.Injury current = injury.started() ? injury : injury.withStarted();
                    float progress = current.healed() + step * (1f + REGENERATION_BONUS * regeneration);
                    if (progress < 1f) healed.add(current.withHealed(progress));
                }
                wounds.injuries().clear();
                wounds.injuries().addAll(healed);
            });
        }
    }
}
