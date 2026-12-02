package de.jakob.lotm.beyonders.abilities.error.parasitism;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ParasiteHostData implements INBTSerializable<CompoundTag> {

    public static final int STORAGE_SIZE = 30;

    @Nullable public UUID owner;
    @Nullable public UUID avatarId;
    public ParasiteStage stage = ParasiteStage.INITIAL;
    public int transformTicks;
    public int parasiteSeq = 9;

    public String charPathway = ParasiteState.NONE;
    public int charSeq = ParasiteState.NO_SEQ;
    public String hostPathway = ParasiteState.NONE;
    public int hostSeq = ParasiteState.NO_SEQ;

    public final NonNullList<ItemStack> storage = NonNullList.withSize(STORAGE_SIZE, ItemStack.EMPTY);

    public boolean goalsInstalled;
    public ParasiteStage.Movement movement = ParasiteStage.Movement.FOLLOW;
    public ParasiteStage.Stance stance = ParasiteStage.Stance.DEFENSIVE;
    @Nullable public net.minecraft.core.BlockPos anchor;

    public boolean isActive() {
        return owner != null;
    }

    public boolean isMainBody() {
        return owner != null && avatarId == null;
    }

    public boolean isAvatar() {
        return owner != null && avatarId != null;
    }

    public boolean isDeepAvatar() {
        return isAvatar() && stage == ParasiteStage.DEEP;
    }

    public void clear() {
        owner = null;
        avatarId = null;
        stage = ParasiteStage.INITIAL;
        transformTicks = 0;
        parasiteSeq = 9;
        charPathway = ParasiteState.NONE;
        charSeq = ParasiteState.NO_SEQ;
        hostPathway = ParasiteState.NONE;
        hostSeq = ParasiteState.NO_SEQ;
        storage.replaceAll(stack -> ItemStack.EMPTY);
        goalsInstalled = false;
        movement = ParasiteStage.Movement.FOLLOW;
        stance = ParasiteStage.Stance.DEFENSIVE;
        anchor = null;
    }

    public void copyFrom(ParasiteHostData other) {
        owner = other.owner;
        avatarId = other.avatarId;
        stage = other.stage;
        transformTicks = other.transformTicks;
        parasiteSeq = other.parasiteSeq;
        charPathway = other.charPathway;
        charSeq = other.charSeq;
        hostPathway = other.hostPathway;
        hostSeq = other.hostSeq;
        for (int i = 0; i < STORAGE_SIZE; i++) storage.set(i, other.storage.get(i).copy());
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        if (owner == null) return tag;
        tag.putUUID("owner", owner);
        if (avatarId != null) tag.putUUID("avatar", avatarId);
        tag.putString("stage", stage.name());
        tag.putInt("transform", transformTicks);
        tag.putInt("parasiteSeq", parasiteSeq);
        tag.putString("charPathway", charPathway);
        tag.putInt("charSeq", charSeq);
        tag.putString("hostPathway", hostPathway);
        tag.putInt("hostSeq", hostSeq);
        ContainerHelper.saveAllItems(tag, storage, provider);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        clear();
        if (!tag.hasUUID("owner")) return;
        owner = tag.getUUID("owner");
        avatarId = tag.hasUUID("avatar") ? tag.getUUID("avatar") : null;
        stage = ParasiteStage.byName(tag.getString("stage"));
        transformTicks = tag.getInt("transform");
        parasiteSeq = tag.contains("parasiteSeq") ? tag.getInt("parasiteSeq") : 9;
        charPathway = tag.contains("charPathway") ? tag.getString("charPathway") : ParasiteState.NONE;
        charSeq = tag.contains("charSeq") ? tag.getInt("charSeq") : ParasiteState.NO_SEQ;
        hostPathway = tag.contains("hostPathway") ? tag.getString("hostPathway") : ParasiteState.NONE;
        hostSeq = tag.contains("hostSeq") ? tag.getInt("hostSeq") : ParasiteState.NO_SEQ;
        ContainerHelper.loadAllItems(tag, storage, provider);
    }
}
