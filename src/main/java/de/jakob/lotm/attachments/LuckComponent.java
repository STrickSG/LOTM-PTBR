package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

import java.util.ArrayList;
import java.util.List;

public class LuckComponent implements INBTSerializable<CompoundTag> {

    public static final int HARD_MAX = 1000000;
    public static final int HARD_MIN = -10000;

    private int luck = 0;
    private long regenPausedUntil;
    private long nextFortune;
    private long nextDodge;
    private long nextGain;
    private long nextLoss;
    private boolean dodgeEnabled = true;
    private boolean disastersEnabled = true;
    private final List<DodgeStock> dodges = new ArrayList<>();

    public int getLuck() {
        return luck;
    }

    public void setLuck(int luck) {
        this.luck = luck;
        clampHard();
    }

    public void addLuck(int amount) {
        this.luck += amount;
        clampHard();
    }

    public void addLuckWithMax(int amount, int max) {
        if (amount >= 0 && this.luck + amount > max) {
            this.luck = max;
        } else {
            this.luck += amount;
        }
        clampHard();
    }

    public void addLuckWithMin(int amount, int min) {
        if (amount < 0 && this.luck + amount < min) {
            this.luck = min;
        } else {
            this.luck += amount;
        }
        clampHard();
    }

    public long getRegenPausedUntil() {
        return regenPausedUntil;
    }

    public void setRegenPausedUntil(long regenPausedUntil) {
        this.regenPausedUntil = regenPausedUntil;
    }

    public long getNextFortune() {
        return nextFortune;
    }

    public void setNextFortune(long nextFortune) {
        this.nextFortune = nextFortune;
    }

    public long getNextDodge() {
        return nextDodge;
    }

    public void setNextDodge(long nextDodge) {
        this.nextDodge = nextDodge;
    }

    public long getNextGain() {
        return nextGain;
    }

    public void setNextGain(long nextGain) {
        this.nextGain = nextGain;
    }

    public long getNextLoss() {
        return nextLoss;
    }

    public void setNextLoss(long nextLoss) {
        this.nextLoss = nextLoss;
    }

    public boolean isDodgeEnabled() {
        return dodgeEnabled;
    }

    public void setDodgeEnabled(boolean dodgeEnabled) {
        this.dodgeEnabled = dodgeEnabled;
    }

    public boolean isDisastersEnabled() {
        return disastersEnabled;
    }

    public void setDisastersEnabled(boolean disastersEnabled) {
        this.disastersEnabled = disastersEnabled;
    }

    public List<DodgeStock> getDodges() {
        return dodges;
    }

    public void addDodge(DodgeStock stock) {
        dodges.add(stock);
    }

    public int countDodges(int sequence) {
        int count = 0;
        for (DodgeStock stock : dodges) {
            if (stock.sequence == sequence) count++;
        }
        return count;
    }

    public void purgeDodges(long gameTime) {
        dodges.removeIf(stock -> stock.hitsLeft <= 0 || (stock.expiresAt > 0 && gameTime >= stock.expiresAt));
    }

    private void clampHard() {
        if (this.luck > HARD_MAX) this.luck = HARD_MAX;
        if (this.luck < HARD_MIN) this.luck = HARD_MIN;
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("luck", luck);
        tag.putLong("regenPause", regenPausedUntil);
        tag.putLong("nextFortune", nextFortune);
        tag.putLong("nextDodge", nextDodge);
        tag.putLong("nextGain", nextGain);
        tag.putLong("nextLoss", nextLoss);
        tag.putBoolean("dodgeOn", dodgeEnabled);
        tag.putBoolean("disastersOn", disastersEnabled);
        tag.putBoolean("disastersSet", true);
        ListTag list = new ListTag();
        for (DodgeStock stock : dodges) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("seq", stock.sequence);
            entry.putBoolean("nullify", stock.nullify);
            entry.putInt("hits", stock.hitsLeft);
            entry.putLong("until", stock.expiresAt);
            entry.putInt("percent", stock.reducePercent);
            entry.putInt("cost", stock.useCost);
            list.add(entry);
        }
        tag.put("dodges", list);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag compoundTag) {
        dodges.clear();
        if (compoundTag.contains("luck")) {
            this.luck = compoundTag.getInt("luck");
        }
        this.regenPausedUntil = compoundTag.getLong("regenPause");
        this.nextFortune = compoundTag.getLong("nextFortune");
        this.nextDodge = compoundTag.getLong("nextDodge");
        this.nextGain = compoundTag.getLong("nextGain");
        this.nextLoss = compoundTag.getLong("nextLoss");
        this.dodgeEnabled = !compoundTag.contains("dodgeOn") || compoundTag.getBoolean("dodgeOn");
        this.disastersEnabled = !compoundTag.contains("disastersSet") || compoundTag.getBoolean("disastersOn");
        ListTag list = compoundTag.getList("dodges", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            DodgeStock stock = new DodgeStock();
            stock.sequence = entry.getInt("seq");
            stock.nullify = entry.getBoolean("nullify");
            stock.hitsLeft = entry.getInt("hits");
            stock.expiresAt = entry.getLong("until");
            stock.reducePercent = entry.getInt("percent");
            stock.useCost = entry.getInt("cost");
            dodges.add(stock);
        }
        clampHard();
    }

    public static final class DodgeStock {
        public int sequence;
        public boolean nullify;
        public int hitsLeft;
        public long expiresAt;
        public int reducePercent;
        public int useCost;
    }
}
