package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.ExtraCharacteristics;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Major Sun (Purification): every 100 seconds the player is purified. Sun corruption cannot be purified, so only the
 * OTHER corruptions are affected. Purification normally drops a Sequence or expels an excess characteristic; here it
 * expels one excess characteristic and the player's highest non-Sun corruption goes with it, attached to the dropped
 * characteristic (a corrupted characteristic, see CorruptedCharacteristics). Costs 10% digestion.
 *
 * BUILT: the expulsion path (needs an excess characteristic, and the doCorruptChar gamerule on).
 * NOT BUILT: the fallback "no excess characteristic -> drop one Sequence" (deSequence below). The regression code used
 * on death was not in what I have seen, so I did not guess at it.
 * Only fires when there is another corruption to purify.
 */
public class SunMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 100;
    private static final float DIGESTION_COST = 0.10f;

    @Override public String getPathway() { return "sun"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        String target = highestOther(player);
        if (target == null) return;
        if (!TriggerTimers.interval(player, "sun_purification", COOLDOWN_TICKS)) return;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, player.getSoundSource(), 3.0f, 1.0f);
        RingEffectManager.createRingForAll(player.getEyePosition().subtract(0, .4, 0), 30, 20 * 20, 252 / 255f, 173 / 255f, 3 / 255f, .85f, 1f, 2f, .24f, true, level);
        Integer sequence = ExtraCharacteristics.pick(player);
        if (sequence == null) {
            deSequence(player);
            return;
        }
        if (expel(player, sequence, target)) {
            float cost = Math.min(DIGESTION_COST, BeyonderData.getDigestionProgress((Player) player));
            if (cost > 0f) BeyonderData.digest(player, -cost, false);
            AbilityUtil.sendActionBar(player, Component.literal("The sun purifies you, and the corruption is cast out.").withColor(0xffad33));
        }
    }
    private static String highestOther(ServerPlayer player) {
        String best = null;
        int bestLevel = 0;
        for (Map.Entry<String, CorruptionTier> entry : CorruptionManager.get(player).getPermanent().entrySet()) {
            if (entry.getKey().equals("sun")) continue;
            if (entry.getValue().level() > bestLevel) {
                bestLevel = entry.getValue().level();
                best = entry.getKey();
            }
        }
        return best;
    }
    private static boolean expel(ServerPlayer player, int sequence, String corruptedPathway) {
        String[] history = BeyonderData.getPathwayHistory(player);
        String characteristicPathway = history[sequence] != null && !history[sequence].isEmpty() ? history[sequence] : BeyonderData.getPathway(player, true);
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(characteristicPathway, sequence);
        if (item == null) return false;
        ItemStack stack = new ItemStack(item);
        if (!CorruptedCharacteristics.transferPathway(player, stack, corruptedPathway)) return false;   // gamerule off: nothing happens
        ExtraCharacteristics.consume(player, sequence);
        player.drop(stack, false);
        return true;
    }

    private static void deSequence(ServerPlayer player) {
        if (BeyonderData.playerMap.get(player).isEmpty()) return;
        String pathwayBeforeRegress = BeyonderData.getPathway(player);
        int sequenceBeforeRegress = BeyonderData.getSequence(player);
        String corruptedPathway = highestOther(player);
        BeyonderCharacteristicItem charItem = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathwayBeforeRegress, sequenceBeforeRegress);
        var regressed = BeyonderData.playerMap.get(player).get().regressSeq();
        BeyonderData.playerMap.put(player, regressed);
        BeyonderData.setBeyonder(
                player,
                regressed.pathway(),
                regressed.sequence(),
                true,
                false,
                true,
                false
        );
        BeyonderData.setDigestionProgress(player, 1.0f);
        BeyonderData.recalculateCharStackModifiers(player);
        if (charItem != null) {
            ItemStack stack = new ItemStack(charItem);
            if (corruptedPathway != null && CorruptedCharacteristics.transferPathway(player, stack, corruptedPathway)) {
                player.drop(stack, false);
            }
        }
        AbilityUtil.sendActionBar(player, Component.literal("The sun purifies you, and your Sequence regresses.").withColor(0xffad33));
    }
}