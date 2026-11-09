package de.jakob.lotm.beyonders.corruption.effect.darkness;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class MinorDarknessCorruptionEffects implements CorruptionEffectProvider {

    private static final int SLEEP_TICKS = 80;

    @Override public String getPathway() { return "darkness"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (player.getRandom().nextInt(120) != 0) return;
        if (player.hasEffect(ModEffects.ASLEEP)) return;   // already asleep
        player.addEffect(new MobEffectInstance(ModEffects.ASLEEP, SLEEP_TICKS, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, SLEEP_TICKS, 5, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SLEEP_TICKS, 4, false, false, false));
        player.displayClientMessage(Component.literal("You nod off...").withStyle(ChatFormatting.DARK_GRAY), true);
        UUID[] schedulerId = new UUID[1];
        schedulerId[0] = ServerScheduler.scheduleForDuration(0, 3, SLEEP_TICKS, () -> {
            if (player.isDeadOrDying() || !player.isAlive()) {
                ServerScheduler.cancel(schedulerId[0]);
                return;
            }
            player.setOnGround(true);
            Vec3 pos = player.position();
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.teleportTo(pos.x, pos.y, pos.z);
            player.hurtMarked = true;
        });
    }
}