package de.jakob.lotm.beyonders.acting;

import de.jakob.lotm.util.PlayableMythicalCreatures;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncActingCapPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.beyonders.permanentWounds.MentalHealth;

public class ActingCapHelper {

    public static final String CAP_REDUCTION_KEY = "lotm_acting_cap_reduction";
    public static final String MISSED_ACTING_KEY = "lotm_missed_acting";

    public static final float BASE_CAP = 0.85f;
    public static final float CAP_PER_SEQUENCE_UP = 1f - BASE_CAP;

    public static boolean skipNextCapApplication = false;

    public static boolean isCapSuppressed(ServerLevel level) {
        return !level.getGameRules().getBoolean(ModGameRules.APPLY_NOT_ACTING_PENALTY);
    }

    public static float getCapReduction(Player player) {
        return 0f;
    }

    public static float getEffectiveCap(Player player) {
        if (PlayableMythicalCreatures.sanityRestricted(player) && !player.isCreative()) return Math.min(PlayableMythicalCreatures.sanityCap(player), baseCap(player));
        return baseCap(player);
    }

    private static float baseCap(Player player) {
        if (BeyonderData.getSequence(player) == 0) return 1f;
        if (player.isCreative()) return 1f;
        if (player.level() instanceof ServerLevel serverLevel && isCapSuppressed(serverLevel)) return 1f;
        return Math.max(0f, 1f - getCapReduction(player) - BodyModifications.capReduction(player) - MentalHealth.capReduction(player));
    }

    public static float getEffectiveCap(LivingEntity entity) {
        if (entity instanceof Player player) return getEffectiveCap(player);
        return 1f;
    }

    public static CompoundTag getMissedActing(Player player) {
        return new CompoundTag();
    }

    public static void clearCap(Player player) {
        player.getPersistentData().remove(CAP_REDUCTION_KEY);
        player.getPersistentData().remove(MISSED_ACTING_KEY);
        syncToClient(player);
    }

    public static void onSequenceUp(LivingEntity entity, String oldPathway, int oldSeq) {
        if (!(entity instanceof Player player)) return;
        skipNextCapApplication = false;
        syncToClient(player);
    }

    public static void onActingUnlocked(Player player, String pathway, int sequence, String taskId) {
    }

    public static boolean tryCompleteMissedActing(Player player, String taskId) {
        return false;
    }

    public static void reinstateCapForCurrentSequence(Player player) {
        player.getPersistentData().remove(MISSED_ACTING_KEY);
        syncToClient(player);
    }

    public static void syncToClient(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            float capReduction = getCapReduction(player);
            CompoundTag flags = new CompoundTag();
            flags.putBoolean("suppressed", player.level() instanceof ServerLevel serverLevel && isCapSuppressed(serverLevel));
            PacketHandler.sendToPlayer(serverPlayer, new SyncActingCapPacket(capReduction, flags));
        }
    }
}
