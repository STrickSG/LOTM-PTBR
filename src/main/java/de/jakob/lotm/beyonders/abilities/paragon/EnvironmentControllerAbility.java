package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.paragon.passives.LearningAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.beyonders.abilities.error.handler.ObservationHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncDecryptionLookedAtEntitiesAbilityPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class EnvironmentControllerAbility extends ToggleAbility {
    private static final int RANGE = 16;
    private static final float INSTANT = 1000000f;

    public EnvironmentControllerAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        autoClear = false;
        doesNotIncreaseDigestion = true;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return .25f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) {
            ErrorClientFlags.decryptionActive = true;
            ErrorClientFlags.controllerActive = true;
            entity.playSound(SoundEvents.BEACON_ACTIVATE, 1, 1.4f);
            return;
        }
        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncDecryptionLookedAtEntitiesAbilityPacket(true, -1));
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        LivingEntity lookedAt = AbilityUtil.getTargetEntity(entity, RANGE, 1.2f, true, true, true, false);
        if (lookedAt != null && VisionaryHandler.shouldStayInvisible(seq, lookedAt)) lookedAt = null;
        PacketHandler.sendToPlayer(player, new SyncDecryptionLookedAtEntitiesAbilityPacket(true, lookedAt == null ? -1 : lookedAt.getId()));
        if (lookedAt == null) return;
        float progress = ObservationHandler.advanceDecryption(player, lookedAt, seq, LearningAbility.has(player) ? INSTANT : tickRate);
        int decryptionLevel = ObservationHandler.getDecryptionLevel(progress);
        float[] thresholds = ObservationHandler.DECRYPTION_THRESHOLDS;
        float previous = decryptionLevel == 0 ? 0 : thresholds[decryptionLevel - 1];
        float next = decryptionLevel >= thresholds.length ? previous : thresholds[decryptionLevel];
        float fraction = next <= previous ? 1f : (progress - previous) / (next - previous);
        CompoundTag data = new CompoundTag();
        data.putInt("id", lookedAt.getId());
        data.putInt("level", decryptionLevel);
        data.putFloat("fraction", Math.max(0, Math.min(1, fraction)));
        ListTag lines = new ListTag();
        for (String line : ObservationHandler.buildDecryptionLines(serverLevel, lookedAt, decryptionLevel)) {
            lines.add(StringTag.valueOf(line));
        }
        data.put("lines", lines);
        ErrorUtil.send(player, "decryption_info", data);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) {
            ErrorClientFlags.decryptionActive = false;
            ErrorClientFlags.controllerActive = false;
            return;
        }
        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncDecryptionLookedAtEntitiesAbilityPacket(false, -1));
        }
        clearArtifactScaling(entity);
    }
}
