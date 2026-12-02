package de.jakob.lotm.beyonders.abilities.error.parasitism;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ParasiteState implements INBTSerializable<CompoundTag> {

    public static final StreamCodec<RegistryFriendlyByteBuf, ParasiteState> STREAM_CODEC = StreamCodec.of(
            (buf, state) -> ByteBufCodecs.COMPOUND_TAG.encode(buf, state.write()),
            buf -> {
                ParasiteState state = new ParasiteState();
                state.read(ByteBufCodecs.COMPOUND_TAG.decode(buf));
                return state;
            });

    public static final String NONE = "none";
    public static final int NO_SEQ = 10;

    @Nullable public UUID hostId;
    @Nullable public ParasiteStage stage;
    public int transformTicks;
    public boolean hostIsAnimal;
    public int savedGameMode = -1;
    public double lastX, lastY, lastZ;
    public String lastDim = "";

    public boolean vessel;
    public String vesselShape = "";
    public String vesselName = "";
    public String vesselPathway = NONE;
    public int vesselSeq = NO_SEQ;
    public float lifespan;
    public boolean vesselAnimal;

    @Nullable public UUID spectating;
    @Nullable public UUID bodyDoubleId;
    public double retX, retY, retZ;
    public float retYaw, retPitch;
    public String retDim = "";
    public int retGameMode = -1;

    @Nullable public UUID controlling;
    public String ctrlCharPathway = NONE;
    public int ctrlCharSeq = NO_SEQ;
    public String ctrlHostPathway = NONE;
    public int ctrlHostSeq = NO_SEQ;

    public int wormCharSeq = -1;
    public long parasitizeReadyAt;
    public long siphonReadyAt;

    public int lostHostTicks;
    public int spectateSearchTicks;
    public boolean controlAfterSpectate;
    public boolean vesselShapeApplied;

    public boolean isHidden() {
        return stage != null && hostId != null;
    }

    public boolean isSpectating() {
        return spectating != null;
    }

    public boolean isControlling() {
        return controlling != null;
    }

    public void clearHidden() {
        hostId = null;
        stage = null;
        transformTicks = 0;
        hostIsAnimal = false;
        savedGameMode = -1;
        lostHostTicks = 0;
    }

    public void clearVessel() {
        vessel = false;
        vesselShape = "";
        vesselName = "";
        vesselPathway = NONE;
        vesselSeq = NO_SEQ;
        lifespan = 0;
        vesselAnimal = false;
        vesselShapeApplied = false;
    }

    public void clearSpectate() {
        spectating = null;
        bodyDoubleId = null;
        retDim = "";
        retGameMode = -1;
        spectateSearchTicks = 0;
        controlAfterSpectate = false;
    }

    public void clearControl() {
        controlling = null;
        ctrlCharPathway = NONE;
        ctrlCharSeq = NO_SEQ;
        ctrlHostPathway = NONE;
        ctrlHostSeq = NO_SEQ;
    }

    public void copySettingsFrom(ParasiteState other) {
        wormCharSeq = other.wormCharSeq;
        parasitizeReadyAt = other.parasitizeReadyAt;
        siphonReadyAt = other.siphonReadyAt;
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        if (hostId != null) tag.putUUID("host", hostId);
        if (stage != null) tag.putString("stage", stage.name());
        tag.putInt("transform", transformTicks);
        tag.putBoolean("hostAnimal", hostIsAnimal);
        tag.putInt("savedMode", savedGameMode);
        tag.putDouble("lastX", lastX);
        tag.putDouble("lastY", lastY);
        tag.putDouble("lastZ", lastZ);
        tag.putString("lastDim", lastDim);

        tag.putBoolean("vessel", vessel);
        tag.putString("vesselShape", vesselShape);
        tag.putString("vesselName", vesselName);
        tag.putString("vesselPathway", vesselPathway);
        tag.putInt("vesselSeq", vesselSeq);
        tag.putFloat("lifespan", lifespan);
        tag.putBoolean("vesselAnimal", vesselAnimal);

        if (spectating != null) tag.putUUID("spectating", spectating);
        if (bodyDoubleId != null) tag.putUUID("bodyDouble", bodyDoubleId);
        tag.putDouble("retX", retX);
        tag.putDouble("retY", retY);
        tag.putDouble("retZ", retZ);
        tag.putFloat("retYaw", retYaw);
        tag.putFloat("retPitch", retPitch);
        tag.putString("retDim", retDim);
        tag.putInt("retMode", retGameMode);

        if (controlling != null) tag.putUUID("controlling", controlling);
        tag.putString("ctrlCharPathway", ctrlCharPathway);
        tag.putInt("ctrlCharSeq", ctrlCharSeq);
        tag.putString("ctrlHostPathway", ctrlHostPathway);
        tag.putInt("ctrlHostSeq", ctrlHostSeq);

        tag.putInt("wormChar", wormCharSeq);
        tag.putLong("parasitizeReady", parasitizeReadyAt);
        tag.putLong("siphonReady", siphonReadyAt);
        return tag;
    }

    public void read(CompoundTag tag) {
        hostId = tag.hasUUID("host") ? tag.getUUID("host") : null;
        stage = tag.contains("stage") ? ParasiteStage.byName(tag.getString("stage")) : null;
        transformTicks = tag.getInt("transform");
        hostIsAnimal = tag.getBoolean("hostAnimal");
        savedGameMode = tag.contains("savedMode") ? tag.getInt("savedMode") : -1;
        lastX = tag.getDouble("lastX");
        lastY = tag.getDouble("lastY");
        lastZ = tag.getDouble("lastZ");
        lastDim = tag.getString("lastDim");

        vessel = tag.getBoolean("vessel");
        vesselShape = tag.getString("vesselShape");
        vesselName = tag.getString("vesselName");
        vesselPathway = tag.contains("vesselPathway") ? tag.getString("vesselPathway") : NONE;
        vesselSeq = tag.contains("vesselSeq") ? tag.getInt("vesselSeq") : NO_SEQ;
        lifespan = tag.getFloat("lifespan");
        vesselAnimal = tag.getBoolean("vesselAnimal");

        spectating = tag.hasUUID("spectating") ? tag.getUUID("spectating") : null;
        bodyDoubleId = tag.hasUUID("bodyDouble") ? tag.getUUID("bodyDouble") : null;
        retX = tag.getDouble("retX");
        retY = tag.getDouble("retY");
        retZ = tag.getDouble("retZ");
        retYaw = tag.getFloat("retYaw");
        retPitch = tag.getFloat("retPitch");
        retDim = tag.getString("retDim");
        retGameMode = tag.contains("retMode") ? tag.getInt("retMode") : -1;

        controlling = tag.hasUUID("controlling") ? tag.getUUID("controlling") : null;
        ctrlCharPathway = tag.contains("ctrlCharPathway") ? tag.getString("ctrlCharPathway") : NONE;
        ctrlCharSeq = tag.contains("ctrlCharSeq") ? tag.getInt("ctrlCharSeq") : NO_SEQ;
        ctrlHostPathway = tag.contains("ctrlHostPathway") ? tag.getString("ctrlHostPathway") : NONE;
        ctrlHostSeq = tag.contains("ctrlHostSeq") ? tag.getInt("ctrlHostSeq") : NO_SEQ;

        wormCharSeq = tag.contains("wormChar") ? tag.getInt("wormChar") : -1;
        parasitizeReadyAt = tag.getLong("parasitizeReady");
        siphonReadyAt = tag.getLong("siphonReady");
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        return write();
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        read(tag);
    }
}
