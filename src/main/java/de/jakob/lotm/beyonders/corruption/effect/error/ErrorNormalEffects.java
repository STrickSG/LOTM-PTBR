package de.jakob.lotm.beyonders.corruption.effect.error;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class ErrorNormalEffects implements CorruptionEffectProvider {
    private static final int LOSS_TICKS = 20 * 300;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final String SEAL_ID = "corruption_error_loss";
    private record Lost(Component name, long restoreAt) {}
    private static final Map<UUID, Lost> lost = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "error"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        long now = player.level().getGameTime();
        Lost current = lost.get(player.getUUID());
        if (current != null) {
            if (now >= current.restoreAt()) {
                lost.remove(player.getUUID());
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.error_normal_effects.you_remember", "You remember ").append(current.name()).withStyle(ChatFormatting.DARK_PURPLE));
            }
            return;
        }
        if (!TriggerTimers.roll(player, "error_loss", LOSS_TICKS, CHANCE_PER_TICK)) return;
        List<Ability> pool = LOTMCraft.abilityHandler.getAllAbilitiesForEntity(player).stream().distinct().filter(a -> !a.getShouldBeHidden() && !a.canAlwaysBeUsed).toList();
        if (pool.isEmpty()) return;
        Ability picked = pool.get(player.getRandom().nextInt(pool.size()));
        AbilityUtil.sealSpecificTargetAbility(player, player, picked.getId(), SEAL_ID, LOSS_TICKS);
        lost.put(player.getUUID(), new Lost(picked.getName(), now + LOSS_TICKS));
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.error_normal_effects.you_can_no_longer_recall", "You can no longer recall ").append(picked.getName()).withStyle(ChatFormatting.DARK_PURPLE));
    }
}