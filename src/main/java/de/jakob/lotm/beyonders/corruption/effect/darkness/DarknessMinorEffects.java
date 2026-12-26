package de.jakob.lotm.beyonders.corruption.effect.darkness;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//You randomly fall asleep and are unable to wake up until the time passes, seq4+ darkness beyonders are immune
public class DarknessMinorEffects implements CorruptionEffectProvider {

    private static final int SLEEP_TICKS = 80;
    private static final int IMMUNE_FROM_SEQUENCE = 4;
    private static final String PATHWAY = "darkness";

    private static final Map<UUID, UUID> SLEEP_TASKS = new ConcurrentHashMap<>();

    @Override public String getPathway() { return PATHWAY; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (isImmune(player)) return;
        if (player.getRandom().nextInt(120) != 0) return;
        if (player.hasEffect(ModEffects.ASLEEP)) return;

        player.addEffect(new MobEffectInstance(ModEffects.ASLEEP, SLEEP_TICKS, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, SLEEP_TICKS, 5, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SLEEP_TICKS, 4, false, false, false));
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.darkness_minor_effects.you_nod_off", "You nod off...").withStyle(ChatFormatting.DARK_GRAY));

        UUID[] id = new UUID[1];
        id[0] = ServerScheduler.scheduleForDuration(0, 3, SLEEP_TICKS, () -> {
            if (player.isDeadOrDying() || !player.isAlive()) {
                ServerScheduler.cancel(id[0]);
                SLEEP_TASKS.remove(player.getUUID(), id[0]);
                return;
            }
            player.setOnGround(true);
            Vec3 pos = player.position();
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.teleportTo(pos.x, pos.y, pos.z);
            player.hurtMarked = true;
        });
        SLEEP_TASKS.put(player.getUUID(), id[0]);
    }

    private static boolean isImmune(ServerPlayer player) {
        return BeyonderData.isBeyonder(player) && PATHWAY.equals(BeyonderData.getPathway(player)) && BeyonderData.getSequence(player) <= IMMUNE_FROM_SEQUENCE;
    }
    @Override
    public void reset(ServerPlayer player) {
        UUID task = SLEEP_TASKS.remove(player.getUUID());
        if (task != null) ServerScheduler.cancel(task);
        player.removeEffect(ModEffects.ASLEEP);
        player.removeEffect(MobEffects.DARKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
    }
}
