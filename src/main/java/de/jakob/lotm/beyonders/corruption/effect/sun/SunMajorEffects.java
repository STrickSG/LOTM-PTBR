package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.util.PlayableMythicalCreatures;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.ExtraCharacteristics;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.RingEffectManager;
import de.jakob.lotm.util.playerMap.StoredData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Map;

//every 300 seconds you are hit with purification, slowly lowering your sequence.
public class SunMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "sun_purification";
    private static final int COOLDOWN_TICKS = 20 * 300;
    private static final float DIGESTION_COST = 0.10f;
    private static final int PURIFY_TICKS = 20 * 8;
    private static final float PURIFICATION_DAMAGE = 18f;

    @Override public String getPathway() { return "sun"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        String target = highestOther(player);
        if (target == null) return;
        if (!TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, 1f)) return;
        ServerLevel level = player.serverLevel();
        FxHandler.playOnBody(level, "purification_strike", player);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2f, 1.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 2f, .7f);
        RingEffectManager.createRingForAll(player.getEyePosition().subtract(0, .4, 0), 30, 20 * 20, 252 / 255f, 173 / 255f, 3 / 255f, .85f, 1f, 2f, .24f, true, level);
        SunPurity.drainDigestion(player, DIGESTION_COST);
        SunPurity.purify(player, player, PURIFY_TICKS, 1);
        if (SunPurity.isEvil(player)) {
            player.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, player), PURIFICATION_DAMAGE);
            if (!player.isAlive()) return;
        }
        if (expelLocking(player)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.the_sun_purifies_you_and_a", "The sun purifies you, and a foreign characteristic is cast out.").withColor(0xffad33));
            return;
        }
        Integer sequence = ExtraCharacteristics.pick(player, true);
        if (sequence == null) {
            if (PlayableMythicalCreatures.isMythical(player) && BeyonderData.getSequence(player, false, true) >= 4) return;
            if (deSequence(player, target)) AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.the_sun_purifies_you_and_you", "The sun purifies you, and you fall a Sequence.").withColor(0xffad33));
            return;
        }
        if (expel(player, sequence, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.the_sun_purifies_you_and_the", "The sun purifies you, and the corruption is cast out.").withColor(0xffad33));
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
    private static boolean deSequence(ServerPlayer player, String corruptedPathway) {
        if (BeyonderData.playerMap.get(player).isEmpty()) return false;
        String pathwayBefore = BeyonderData.getPathway(player, true);
        int sequenceBefore = BeyonderData.getSequence(player, false, true);
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathwayBefore, sequenceBefore);
        if (item == null) return false;
        ItemStack stack = new ItemStack(item);
        CorruptedCharacteristics.transferPathway(player, stack, corruptedPathway);
        StoredData regressed = BeyonderData.playerMap.get(player).get().regressSeq();
        BeyonderData.playerMap.put(player, regressed);
        BeyonderData.setBeyonder(player, regressed.pathway(), regressed.sequence(), true, false, true, false);
        BeyonderData.setDigestionProgress(player, 1.0f);
        player.drop(stack, false);
        return true;
    }
    public static void voluntaryPurge(ServerPlayer player) {
        String target = highestOther(player);
        if (target == null) {
            CorruptionTier sun = CorruptionManager.get(player).getPermanent().getOrDefault("sun", CorruptionTier.NONE);
            AbilityUtil.sendActionBar(player, (sun.level() > 0 ? Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.the_sun_does_not_purify_its", "The sun does not purify its own corruption.") : Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.there_is_no_corruption_to_purify", "There is no corruption to purify.")).withColor(0xffad33));
            return;
        }
        if (expelLocking(player)) {
            TriggerTimers.forget(player.getUUID(), TIMER);
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.you_purify_yourself_and_a_foreign", "You purify yourself, and a foreign characteristic is cast out.").withColor(0xffad33));
            return;
        }
        Integer sequence = ExtraCharacteristics.pick(player, true);
        if (sequence == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.you_have_no_spare_characteristic_to", "You have no spare characteristic to cast the corruption into.").withColor(0xffad33));
            return;
        }
        if (!expel(player, sequence, target)) return;
        TriggerTimers.forget(player.getUUID(), TIMER);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sun_major_effects.you_purify_yourself_and_the_corruption", "You purify yourself, and the corruption is cast out.").withColor(0xffad33));
    }
    private static boolean expelLocking(ServerPlayer player) {
        if (!CorruptedCharacteristics.enabled(player.level())) return false;
        CorruptionComponent c = CorruptionManager.get(player);
        return c.hasNonAdj() ? expelNonAdj(player, c) : expelRecord(player, c);
    }
    private static boolean expelNonAdj(ServerPlayer player, CorruptionComponent c) {
        int seq = PathwayConflicts.topNonAdjSeq(c);
        if (seq < 0) return false;
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(c.getNonAdjPathway(), seq);
        if (item == null) return false;
        String carried = null;
        CorruptionTier carriedTier = CorruptionTier.NONE;
        for (String m : new ArrayList<>(c.getNonAdjMajorPathways())) {
            if (m.equals("sun")) continue;
            CorruptionTier t = c.getTier(m);
            if (t.isAbove(carriedTier)) {
                carried = m;
                carriedTier = t;
            }
        }
        ItemStack stack = new ItemStack(item);
        c.removeNonAdj(seq);
        if (!c.nonAdjEmpty()) {
            PathwayConflicts.refreshNonAdjTier(player);
        } else {
            c.clearNonAdj();
            if (carried != null) {
                CorruptedCharacteristics.attach(stack, carried, carriedTier);
                CorruptionManager.removePermanent(player, carried);
            }
            CorruptionManager.sync(player);
        }
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
        player.drop(stack, false);
        return true;
    }
    private static boolean expelRecord(ServerPlayer player, CorruptionComponent c) {
        CorruptionComponent.CharRecord record = c.peekLockingRecord();
        if (record == null) return false;
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(record.pathway(), record.charSeq());
        if (item == null) return false;
        ItemStack stack = new ItemStack(item);
        c.removeRecord(record);
        if (!c.hasLockingRecord(record.pathway())) {
            CorruptionTier tier = c.getTier(record.pathway());
            if (tier != CorruptionTier.NONE) {
                CorruptedCharacteristics.attach(stack, record.pathway(), tier);
                CorruptionManager.removePermanent(player, record.pathway());
            }
        }
        CorruptionManager.sync(player);
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
        player.drop(stack, false);
        return true;
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
    }
}