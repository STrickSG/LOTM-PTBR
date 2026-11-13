package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.HotbarJump;
import de.jakob.lotm.network.packets.toServer.HoldAbilityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class FoolNormalEffects implements CorruptionEffectProvider {
    private static final Map<UUID, Long> nextYank = new ConcurrentHashMap<>();
    @Override public String getPathway() { return "fool"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        long now = player.level().getGameTime();
        Long next = nextYank.get(player.getUUID());
        if (next == null) {
            nextYank.put(player.getUUID(), now + interval(player));
            return;
        }
        if (now < next) return;
        nextYank.put(player.getUUID(), now + interval(player));
        yank(player);
    }
    private static long interval(ServerPlayer player) {
        return (180L + player.getRandom().nextInt(121)) * 20L;
    }
    private static void yank(ServerPlayer player) {
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        player.setDeltaMovement(new Vec3(Math.cos(angle) * 0.7, 0.25, Math.sin(angle) * 0.7));
        player.hurtMarked = true;
        HotbarJump.jump(player);
        HoldAbilityPacket.resetCharge(player.getUUID());
    }
}