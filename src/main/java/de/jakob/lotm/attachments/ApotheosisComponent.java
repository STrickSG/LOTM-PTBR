package de.jakob.lotm.attachments;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncApotheosisPacket;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.INBTSerializable;

public class ApotheosisComponent implements INBTSerializable<CompoundTag> {

    public static final int DEFAULT_DURATION = 20 * 60 * 5;
    public static final double HOVER_HEIGHT = 18;

    public static final int STATE_ACTIVE = 0;
    public static final int STATE_COMPLETE = 1;
    public static final int STATE_INTERRUPTED = 2;

    private int apotheosisTicksLeft;
    private int totalTicks = DEFAULT_DURATION;
    private String pathway;
    private Vec3 anchor = Vec3.ZERO;
    private boolean preview;

    public String getPathway() {
        return pathway;
    }

    public void setPathway(String pathway) {
        this.pathway = pathway;
    }

    public int getApotheosisTicksLeft() {
        return apotheosisTicksLeft;
    }

    public int getTotalTicks() {
        return Math.max(1, totalTicks);
    }

    public void setTotalTicks(int totalTicks) {
        this.totalTicks = totalTicks;
    }

    public Vec3 getAnchor() {
        return anchor;
    }

    public void setAnchor(Vec3 anchor) {
        this.anchor = anchor;
    }

    public int getElapsed() {
        return getTotalTicks() - apotheosisTicksLeft;
    }

    public boolean isActive() {
        return apotheosisTicksLeft > 0;
    }

    /** Height above the anchor at a given point of the apotheosis; shared by the server movement and client visuals. */
    public static double hoverOffset(float elapsed, int total) {
        float rise = Mth.clamp(elapsed / (total * 0.1f), 0, 1);
        rise = 1 - (1 - rise) * (1 - rise) * (1 - rise);
        float settle = Mth.clamp((elapsed - total * 0.1f) / 200f, 0, 1);
        return HOVER_HEIGHT * rise + Math.sin(elapsed * 0.045) * 0.35 * settle;
    }

    public boolean isPreview() {
        return preview;
    }

    public void start(ServerPlayer player, String pathway, int duration) {
        start(player, pathway, duration, false);
    }

    public void start(ServerPlayer player, String pathway, int duration, boolean preview) {
        this.preview = preview;
        this.pathway = pathway;
        this.totalTicks = duration;
        this.anchor = player.position();
        this.apotheosisTicksLeft = duration;
        sync(player.serverLevel(), player, STATE_ACTIVE);
    }

    public void interrupt(ServerLevel level, Player player) {
        if (apotheosisTicksLeft <= 0) return;
        apotheosisTicksLeft = 0;
        sync(level, player, STATE_INTERRUPTED);
        if (player != null && player.isAlive()) {
            player.removeEffect(MobEffects.LEVITATION);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0, false, false, true));
            player.resetFallDistance();
        }
    }

    public void complete(ServerLevel level, Player player) {
        apotheosisTicksLeft = 0;
        sync(level, player, STATE_COMPLETE);
    }

    public void tickDown() {
        apotheosisTicksLeft = Math.max(0, apotheosisTicksLeft - 1);
    }

    public void setApotheosisTicksLeftAndSync(int apotheosisTicksLeft, ServerLevel level, Player player) {
        if (apotheosisTicksLeft <= 0) {
            interrupt(level, player);
            return;
        }
        this.apotheosisTicksLeft = apotheosisTicksLeft;
        sync(level, player, STATE_ACTIVE);
    }

    public void sync(ServerLevel level, Player player, int state) {
        if (player == null || pathway == null || level == null) return;
        PacketHandler.sendToAllPlayersInSameLevel(new SyncApotheosisPacket(player.getId(), apotheosisTicksLeft, getTotalTicks(),
                pathway, player.getName().getString(), state, anchor.x, anchor.y, anchor.z), level);
    }

    public void setApotheosisTicksLeft(int apotheosisTicksLeft) {
        this.apotheosisTicksLeft = apotheosisTicksLeft;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();

        tag.putInt("apotheosisTicksLeft", apotheosisTicksLeft);
        tag.putInt("totalTicks", totalTicks);
        tag.putString("pathway", pathway == null ? "" : pathway);
        tag.putDouble("anchorX", anchor.x);
        tag.putDouble("anchorY", anchor.y);
        tag.putDouble("anchorZ", anchor.z);
        tag.putBoolean("preview", preview);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.apotheosisTicksLeft = tag.getInt("apotheosisTicksLeft");
        this.totalTicks = tag.contains("totalTicks") ? tag.getInt("totalTicks") : DEFAULT_DURATION;
        this.pathway = tag.getString("pathway");
        this.anchor = new Vec3(tag.getDouble("anchorX"), tag.getDouble("anchorY"), tag.getDouble("anchorZ"));
        this.preview = tag.getBoolean("preview");
    }
}
