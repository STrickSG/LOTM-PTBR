package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.UUID;

public class HangedManComponent implements INBTSerializable<CompoundTag> {

    public static final float RESERVE_CAP = 1000f;

    public static final byte FORM_NORMAL = 0;
    public static final byte FORM_PUDDLE = 1;
    public static final byte FORM_HOST = 2;
    public static final byte FORM_RUG = 3;
    public static final byte FORM_REBUILDING = 4;

    public static final StreamCodec<RegistryFriendlyByteBuf, HangedManComponent> STREAM_CODEC = StreamCodec.of(
            (buf, c) -> {
                buf.writeFloat(c.fleshReserve);
                buf.writeByte(c.form);
                buf.writeVarInt(c.hostId);
                buf.writeBoolean(c.cloak);
                buf.writeBoolean(c.lurking);
                buf.writeLong(c.hardenedUntil);
                buf.writeLong(c.extraArmsUntil);
                buf.writeVarInt(c.devouredBy);
                buf.writeVarInt(c.devouring);
                buf.writeLong(c.devourStart);
                buf.writeBoolean(c.blackArmor);
                buf.writeByte(c.armorCharges);
                buf.writeByte(c.shadowCharges);
                buf.writeBoolean(c.trinity);
                buf.writeByte(c.trinityHeads);
                buf.writeBoolean(c.releasedSoul);
                buf.writeVarInt(c.soulColor);
                buf.writeByte(c.mutation);
                buf.writeLong(c.mutationUntil);
                buf.writeBoolean(c.degenerate);
            },
            buf -> {
                HangedManComponent c = new HangedManComponent();
                c.fleshReserve = buf.readFloat();
                c.form = buf.readByte();
                c.hostId = buf.readVarInt();
                c.cloak = buf.readBoolean();
                c.lurking = buf.readBoolean();
                c.hardenedUntil = buf.readLong();
                c.extraArmsUntil = buf.readLong();
                c.devouredBy = buf.readVarInt();
                c.devouring = buf.readVarInt();
                c.devourStart = buf.readLong();
                c.blackArmor = buf.readBoolean();
                c.armorCharges = buf.readByte();
                c.shadowCharges = buf.readByte();
                c.trinity = buf.readBoolean();
                c.trinityHeads = buf.readByte();
                c.releasedSoul = buf.readBoolean();
                c.soulColor = buf.readVarInt();
                c.mutation = buf.readByte();
                c.mutationUntil = buf.readLong();
                c.degenerate = buf.readBoolean();
                return c;
            }
    );

    private float fleshReserve = 60f;
    private byte form = FORM_NORMAL;
    private int hostId = -1;
    private UUID hostUUID = null;
    private boolean cloak = false;
    private boolean lurking = false;
    private long hardenedUntil = 0;
    private long extraArmsUntil = 0;
    private long lastDeathSave = -100000;
    private int devouredBy = -1;
    private int devouring = -1;
    private long devourStart = 0;
    private boolean blackArmor = false;
    private byte armorCharges = 3;
    private byte shadowCharges = 3;
    private boolean trinity = false;
    private byte trinityHeads = 2;
    private boolean releasedSoul = false;
    private int soulColor = 0xA878FF;
    private float depravity = 0f;
    private long lastCullHit = -1000;
    private long depravityTick = 0;
    private byte mutation = 0;
    private long mutationUntil = 0;
    private boolean degenerate = false;
    private UUID seedOwner = null;
    private boolean warded = false;
    private long lastSacrifice = 0;
    private CompoundTag sacrificeReturn = null;

    public int getMutation(long gameTime) {
        return mutationUntil > gameTime ? mutation : 0;
    }

    public void setMutation(int mutation, long until) {
        this.mutation = (byte) mutation;
        this.mutationUntil = until;
    }

    public boolean isDegenerate() {
        return degenerate;
    }

    public void setDegenerate(boolean degenerate) {
        this.degenerate = degenerate;
    }

    public UUID getSeedOwner() {
        return seedOwner;
    }

    public void setSeedOwner(UUID owner) {
        this.seedOwner = owner;
    }

    public boolean isWarded() {
        return warded;
    }

    public void setWarded(boolean warded) {
        this.warded = warded;
    }

    public long getLastSacrifice() {
        return lastSacrifice;
    }

    public void setLastSacrifice(long epochMillis) {
        this.lastSacrifice = epochMillis;
    }

    public CompoundTag getSacrificeReturn() {
        return sacrificeReturn;
    }

    public void setSacrificeReturn(CompoundTag tag) {
        this.sacrificeReturn = tag;
    }

    public int getDevouredBy() {
        return devouredBy;
    }

    public int getDevouring() {
        return devouring;
    }

    public long getDevourStart() {
        return devourStart;
    }

    public void setDevour(int devouredBy, int devouring, long start) {
        this.devouredBy = devouredBy;
        this.devouring = devouring;
        this.devourStart = start;
    }

    public boolean hasBlackArmor() {
        return blackArmor;
    }

    public void setBlackArmor(boolean blackArmor) {
        this.blackArmor = blackArmor;
    }

    public int getArmorCharges() {
        return armorCharges;
    }

    public void setArmorCharges(int charges) {
        armorCharges = (byte) Mth.clamp(charges, 0, 3);
    }

    public int getShadowCharges() {
        return shadowCharges;
    }

    public void setShadowCharges(int charges) {
        shadowCharges = (byte) Mth.clamp(charges, 0, 3);
    }

    public boolean hasTrinity() {
        return trinity;
    }

    public void setTrinity(boolean trinity) {
        this.trinity = trinity;
    }

    public int getTrinityHeads() {
        return trinityHeads;
    }

    public void setTrinityHeads(int heads) {
        trinityHeads = (byte) Mth.clamp(heads, 0, 2);
    }

    public boolean isReleasedSoul() {
        return releasedSoul;
    }

    public int getSoulColor() {
        return soulColor;
    }

    public void setReleasedSoul(boolean released, int color) {
        this.releasedSoul = released;
        this.soulColor = color;
    }

    public float getDepravity(long now) {
        float decayed = depravity - Math.max(0, now - depravityTick) / 40f;
        return Math.max(0f, decayed);
    }

    public void setDepravity(float depravity, long now) {
        this.depravity = Mth.clamp(depravity, 0f, 100f);
        this.depravityTick = now;
    }

    public long getLastCullHit() {
        return lastCullHit;
    }

    public void setLastCullHit(long tick) {
        lastCullHit = tick;
    }

    public void setForm(byte form) {
        this.form = form;
        if (form != FORM_HOST) {
            hostId = -1;
            hostUUID = null;
        }
    }

    public float getFleshReserve() {
        return fleshReserve;
    }

    public void setFleshReserve(float value) {
        fleshReserve = Mth.clamp(value, 0, RESERVE_CAP);
    }

    public void addFleshReserve(float amount) {
        setFleshReserve(fleshReserve + amount);
    }

    public boolean consumeFleshReserve(float amount) {
        if (fleshReserve < amount) return false;
        fleshReserve -= amount;
        return true;
    }

    public byte getForm() {
        return form;
    }

    public boolean isPuddle() {
        return form == FORM_PUDDLE;
    }

    public boolean isInHost() {
        return form == FORM_HOST;
    }

    public void setPuddle() {
        form = FORM_PUDDLE;
        hostId = -1;
        hostUUID = null;
    }

    public void setHost(Entity host) {
        form = FORM_HOST;
        hostId = host.getId();
        hostUUID = host.getUUID();
    }

    public void clearForm() {
        form = FORM_NORMAL;
        hostId = -1;
        hostUUID = null;
    }

    public int getHostId() {
        return hostId;
    }

    public UUID getHostUUID() {
        return hostUUID;
    }

    public boolean hasCloak() {
        return cloak;
    }

    public void setCloak(boolean cloak) {
        this.cloak = cloak;
    }

    public boolean isLurking() {
        return lurking;
    }

    public void setLurking(boolean lurking) {
        this.lurking = lurking;
    }

    public boolean isHardened(long gameTime) {
        return hardenedUntil > gameTime;
    }

    public void setHardenedUntil(long tick) {
        hardenedUntil = tick;
    }

    public boolean hasExtraArms(long gameTime) {
        return extraArmsUntil > gameTime;
    }

    public void setExtraArmsUntil(long tick) {
        extraArmsUntil = tick;
    }

    public long getLastDeathSave() {
        return lastDeathSave;
    }

    public void setLastDeathSave(long tick) {
        lastDeathSave = tick;
    }

    public void sync(LivingEntity entity) {
        if (!entity.level().isClientSide) entity.syncData(ModAttachments.HANGED_MAN_COMPONENT);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("reserve", fleshReserve);
        tag.putLong("lastDeathSave", lastDeathSave);
        tag.putByte("shadowCharges", shadowCharges);
        tag.putByte("trinityHeads", trinityHeads);
        tag.putFloat("depravity", depravity);
        tag.putBoolean("degenerate", degenerate);
        if (seedOwner != null) tag.putUUID("seedOwner", seedOwner);
        tag.putBoolean("warded", warded);
        tag.putLong("lastSacrifice", lastSacrifice);
        if (sacrificeReturn != null) tag.put("sacrificeReturn", sacrificeReturn);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        fleshReserve = tag.contains("reserve") ? tag.getFloat("reserve") : 60f;
        lastDeathSave = tag.getLong("lastDeathSave");
        shadowCharges = tag.contains("shadowCharges") ? tag.getByte("shadowCharges") : 3;
        trinityHeads = tag.contains("trinityHeads") ? tag.getByte("trinityHeads") : 2;
        depravity = tag.getFloat("depravity");
        degenerate = tag.getBoolean("degenerate");
        seedOwner = tag.hasUUID("seedOwner") ? tag.getUUID("seedOwner") : null;
        warded = tag.getBoolean("warded");
        lastSacrifice = tag.getLong("lastSacrifice");
        sacrificeReturn = tag.contains("sacrificeReturn") ? tag.getCompound("sacrificeReturn") : null;
    }
}
