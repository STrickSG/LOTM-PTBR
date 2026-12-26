package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

//worms of stars protrude from your body and give off a small amount of light. Randomly you become disoriented and teleport 3-10 blocks: 150s cooldown, then a 0.62% chance every tick.
public class DoorNormalEffects implements CorruptionEffectProvider {

    private static final String TIMER = "door_disorient";
    private static final int COOLDOWN_TICKS = 20 * 150;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final int NAUSEA_TICKS = 20 * 8;

    @Override public String getPathway() { return "door"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (player.tickCount % 10 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.35, 0.6, 0.35, 0.01);
        }
        if (DoorTeleportLock.isLocked(player)) return;
        if (!TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) return;
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0, false, false));
        Vec3 spot = DoorSpace.nearbySpot(player.level(), player.position(), player.getRandom(), 3, 10);
        if (spot == null) return;
        player.teleportTo(spot.x, spot.y, spot.z);
        player.fallDistance = 0;
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.7f);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.door_normal_effects.space_folds_around_you", "Space folds around you...").withStyle(ChatFormatting.DARK_PURPLE));
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
    }
}
