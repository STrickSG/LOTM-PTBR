package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.network.packets.toServer.HoldAbilityPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//sometimes your skin turns into worms that squirm, cancelling hold casting Any ability that changes your form (MCF, shapeshifting) cancels this effect.
public class FoolNormalEffects implements CorruptionEffectProvider {

    private static final int WORM_TICKS = 20 * 45;   // not in the sheet, tune freely

    private static final Map<UUID, Long> nextWorms = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> wormsUntil = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "fool"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        long now = player.level().getGameTime();
        UUID id = player.getUUID();

        Long until = wormsUntil.get(id);
        if (until != null) {
            if (now >= until) cancelWorms(player);
            return;
        }
        Long next = nextWorms.get(id);
        if (next == null) { nextWorms.put(id, now + interval(player)); return; }
        if (now < next) return;
        startWorms(player, now);
    }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (wormsUntil.containsKey(player.getUUID())) HoldAbilityPacket.resetCharge(player.getUUID());
    }
    private static void startWorms(ServerPlayer player, long now) {
        wormsUntil.put(player.getUUID(), now + WORM_TICKS);
        HoldAbilityPacket.resetCharge(player.getUUID());
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.fool_normal_effects.your_skin_crawls", "Your skin crawls...").withStyle(ChatFormatting.DARK_GREEN));
        // sync "worms on" when we have the model
    }
    public static void cancelWorms(ServerPlayer player) {
        if (wormsUntil.remove(player.getUUID()) == null) return;
        nextWorms.put(player.getUUID(), player.level().getGameTime() + interval(player));
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.fool_normal_effects.the_worms_crawl_back_beneath_your", "The worms crawl back beneath your skin.").withStyle(ChatFormatting.GRAY));
        // sync "worms off" when we have the model
    }
    public static boolean hasWorms(UUID id) { return wormsUntil.containsKey(id); }
    private static long interval(ServerPlayer player) {
        return (180L + player.getRandom().nextInt(121)) * 20L;   // 3-5 minutes, as before
    }
    @Override
    public void reset(ServerPlayer player) {
        boolean had = wormsUntil.remove(player.getUUID()) != null;
        nextWorms.remove(player.getUUID());
        HoldAbilityPacket.resetCharge(player.getUUID());
        // sync "worms off" when we have the model
    }
}
