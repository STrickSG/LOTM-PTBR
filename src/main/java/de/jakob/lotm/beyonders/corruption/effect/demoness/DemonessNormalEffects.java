package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DemonessNormalEffects implements CorruptionEffectProvider {
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final int PLAGUE_TICKS = 20 * 20;
    private static final int WITHER_AMPLIFIER = 0;
    private static final Set<UUID> sick = ConcurrentHashMap.newKeySet();

    @Override public String getPathway() { return "demoness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float sanityDamageBonus(ServerPlayer player, CorruptionTier tier) { return 0.10f; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {if (TriggerTimers.roll(player, "demoness_plague", COOLDOWN_TICKS, CHANCE_PER_TICK)) catchPlague(player);}
    private static void catchPlague(ServerPlayer player) {
        if (!sick.add(player.getUUID())) return;
        ServerLevel level = player.serverLevel();
        AbilityUtil.sendActionBar(player, Component.literal("You have caught a plague.").withColor(0xc014c9));
        int[] seconds = {0};
        ServerScheduler.scheduleForDuration(0, 20, PLAGUE_TICKS, () -> {
            if (!player.isAlive()) return;
            Location location = new Location(player.position(), level);
            int sequence = BeyonderData.getSequence(player, false, true);
            if (InteractionHandler.isInteractionPossible(location, "purification", sequence) || InteractionHandler.isInteractionPossible(location, "cleansing", sequence)) {
                return;
            }
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, WITHER_AMPLIFIER, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            if (seconds[0]++ % 4 == 0) player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false, false));
            ParticleUtil.spawnParticles(level, ModParticles.DISEASE.get(), player.position().add(0, 1, 0), 30, 1.0, 0.02);
        }, () -> sick.remove(player.getUUID()), level);
    }
}
