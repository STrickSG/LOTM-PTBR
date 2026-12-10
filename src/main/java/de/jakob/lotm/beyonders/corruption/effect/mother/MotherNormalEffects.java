package de.jakob.lotm.beyonders.corruption.effect.mother;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

//every 120s, with a 0.62% chance per tick after the cooldown, you gain the mutation effect for 6 seconds.
public class MotherNormalEffects implements CorruptionEffectProvider {
    private static final String TIMER = "mother_mutation";
    private static final int COOLDOWN_TICKS = 20 * 120;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final int MUTATION_TICKS = 20 * 6;
    private static final int MUTATION_AMPLIFIER = 2;

    @Override public String getPathway() { return "mother"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) applyMutation(player);
    }

    private static void applyMutation(ServerPlayer player) {
        if (player.hasEffect(ModEffects.MUTATED)) return;
        player.addEffect(new MobEffectInstance(ModEffects.MUTATED, MUTATION_TICKS, MUTATION_AMPLIFIER));
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.mother_normal_effects.your_body_twists", "Your body twists...").withColor(0x8abd93));
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        player.removeEffect(ModEffects.MUTATED);
    }
}