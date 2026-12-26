package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.LongConsumer;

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
    private long lastCombat = -1;
    private UUID opponent;
    private int bandCap;
    private boolean healed;
    private int luckyLeft;
    private float luckyMult = 1f;
    private boolean stealReady;
    private long speedUntil = -1;
    private long lastCleanse = -1;
    private boolean doubleFall;
    private boolean groundedKnown;
    private boolean wasGrounded;
    private long stunnedUntil = -1;
    private long sinkUntil = -1;
    private long doubleUntil;
    private boolean nextMisfire;
    private boolean sealNext;
    private long lastDebuff = -1;
    private long lastMisfireFlag = -1;
    private long lastSealFlag = -1;
    private long lastFullSeal = -1;
    private long lastFateCalamity = -1;
    private long lastReflect = -1;
    private long lastTrip = -1;
    private long lastHitGaze = -1;
    private boolean handling;
    private boolean foodSaved;
    private int savedFood;
    private float savedSat;
    private boolean fatesIre;

    private int scaleGain(int amount) {
        if (!fatesIre || amount == 0) return amount;
        return amount > 0 ? Math.round(amount * 0.1f) : Math.round(amount * 2f);
    }

    public int getLuck() {
        return luck;
    }

    public void setLuck(int luck) {
        this.luck = luck;
        clampHard();
    }

    public void addLuck(int amount) {
        amount = scaleGain(amount);
        this.luck += amount;
        clampHard();
    }

    public void setFatesIre(boolean on) { fatesIre = on; }

    public void calm() {
        luck = 0;
        fatesIre = false;
        nextMisfire = false;
        sealNext = false;
        doubleFall = false;
        stunnedUntil = -1;
        sinkUntil = -1;
        doubleUntil = 0;
        dodges.clear();
        luckyLeft = 0;
        luckyMult = 1f;
    }

    public void addLuckWithMax(int amount, int max) {
        amount = scaleGain(amount);
        if (amount >= 0 && this.luck + amount > max) {
            this.luck = max;
        } else {
            this.luck += amount;
        }
        clampHard();
    }

    public void addLuckWithMin(int amount, int min) {
        amount = scaleGain(amount);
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

    public boolean tryHandle() {
        if (handling) return false;
        handling = true;
        return true;
    }

    public void endHandle() {
        handling = false;
    }

    public boolean takeDoubleFall() {
        if (!doubleFall) return false;
        doubleFall = false;
        return true;
    }

    public void armDoubleFall() {
        doubleFall = true;
    }

    public boolean readyHitGaze(long now, int interval) {
        return stamp(lastHitGaze, now, interval, true, value -> lastHitGaze = value);
    }

    public boolean takeSeal() {
        if (!sealNext) return false;
        sealNext = false;
        return true;
    }

    public boolean takeMisfire() {
        if (!nextMisfire) return false;
        nextMisfire = false;
        return true;
    }

    public void armSteal() {
        stealReady = true;
    }

    public void rememberFood(int food, float saturation) {
        foodSaved = true;
        savedFood = food;
        savedSat = saturation;
    }

    public void forgetFood() {
        foodSaved = false;
    }

    public boolean hasFood() {
        return foodSaved;
    }

    public int foodLevel() {
        return savedFood;
    }

    public float saturation() {
        return savedSat;
    }

    public void tickStun(long now) {
        if (stunnedUntil < 0) return;
        if (now >= stunnedUntil) stunnedUntil = -1;
    }

    public boolean stunned(long now) {
        return stunnedUntil >= 0 && now < stunnedUntil;
    }

    public void stunFor(long until) {
        stunnedUntil = until;
    }

    public void tickSink(long now) {
        if (sinkUntil < 0) return;
        if (now >= sinkUntil) sinkUntil = -1;
    }

    public boolean sinking(long now) {
        return sinkUntil >= 0 && now < sinkUntil;
    }

    public boolean sinkPending() {
        return sinkUntil >= 0;
    }

    public void sinkFor(long until) {
        sinkUntil = until;
    }

    public boolean speedOn(long now) {
        return speedUntil >= 0 && now < speedUntil;
    }

    public void tickSpeed(long now) {
        if (speedUntil >= 0 && now >= speedUntil) speedUntil = -1;
    }

    public boolean speedExpired(long now) {
        return speedUntil >= 0 && now >= speedUntil;
    }

    public void speedFor(long until) {
        speedUntil = until;
    }

    public void clearSpeed() {
        speedUntil = -1;
    }

    public boolean combatOver(long now, long combat) {
        return lastCombat >= 0 && now - lastCombat > combat;
    }

    public void clearCombat() {
        lastCombat = -1;
        opponent = null;
        bandCap = 0;
        healed = false;
        luckyLeft = 0;
        luckyMult = 1f;
    }

    public boolean combatFresh(long now, long combat) {
        return lastCombat < 0 || now - lastCombat > combat;
    }

    public void touchCombat(UUID other, long now) {
        lastCombat = now;
        opponent = other;
    }

    public boolean inCombat(long now, long combat) {
        return lastCombat >= 0 && now - lastCombat <= combat;
    }

    public UUID opponent() {
        return opponent;
    }

    public void clearBand() {
        bandCap = 0;
        healed = false;
    }

    public boolean healed() {
        return healed;
    }

    public void markHealed() {
        healed = true;
    }

    public void capBand(int cap) {
        bandCap = cap;
    }

    public int bandCap() {
        return bandCap;
    }

    public boolean capped() {
        return bandCap > 0;
    }

    public int luckyLeft() {
        return luckyLeft;
    }

    public void setLuckyLeft(int left) {
        luckyLeft = left;
    }

    public void clearLucky() {
        luckyLeft = 0;
        luckyMult = 1f;
    }

    public float luckyMult() {
        return luckyMult;
    }

    public void setLuckyMult(float mult) {
        luckyMult = mult;
    }

    public boolean takeSteal() {
        if (!stealReady) return false;
        stealReady = false;
        return true;
    }

    public void setLuckyHits(int left, float mult) {
        luckyLeft = left;
        luckyMult = mult;
    }

    public boolean cooledReflect(long now, long interval) {
        return stamp(lastReflect, now, interval, false, value -> lastReflect = value);
    }

    public boolean readyCleanse(long now, int interval) {
        return stamp(lastCleanse, now, interval, true, value -> lastCleanse = value);
    }

    public Boolean noteGround(boolean grounded) {
        Boolean previous = groundedKnown ? wasGrounded : null;
        groundedKnown = true;
        wasGrounded = grounded;
        return previous;
    }

    public boolean readyTrip(long now, int interval) {
        return stamp(lastTrip, now, interval, true, value -> lastTrip = value);
    }

    public boolean readyDebuff(long now, int interval) {
        return stamp(lastDebuff, now, interval, true, value -> lastDebuff = value);
    }

    public boolean misfireArmed() {
        return nextMisfire;
    }

    public boolean readyMisfireFlag(long now, int interval) {
        return stamp(lastMisfireFlag, now, interval, true, value -> lastMisfireFlag = value);
    }

    public void armMisfire() {
        nextMisfire = true;
    }

    public boolean sealArmed() {
        return sealNext;
    }

    public boolean readySealFlag(long now, int interval) {
        return stamp(lastSealFlag, now, interval, true, value -> lastSealFlag = value);
    }

    public void armSeal() {
        sealNext = true;
    }

    public boolean readyFullSeal(long now, int interval) {
        return stamp(lastFullSeal, now, interval, true, value -> lastFullSeal = value);
    }

    public boolean readyFateCalamity(long now, int interval) {
        return stamp(lastFateCalamity, now, interval, true, value -> lastFateCalamity = value);
    }

    public boolean doubleForced(long now) {
        return now < doubleUntil;
    }

    public void forceDouble(long until) {
        doubleUntil = until;
    }

    private boolean stamp(long last, long now, long interval, boolean firstWaits, LongConsumer save) {
        if (last < 0) {
            save.accept(now);
            return !firstWaits;
        }
        if (now - last < interval) return false;
        save.accept(now);
        return true;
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
        writeTimer(tag, "lastCombat", lastCombat);
        if (opponent != null) tag.putUUID("opponent", opponent);
        if (bandCap > 0) tag.putInt("bandCap", bandCap);
        if (healed) tag.putBoolean("healed", true);
        if (luckyLeft > 0) {
            tag.putInt("luckyLeft", luckyLeft);
            tag.putFloat("luckyMult", luckyMult);
        }
        if (stealReady) tag.putBoolean("stealReady", true);
        writeTimer(tag, "speedUntil", speedUntil);
        writeTimer(tag, "lastCleanse", lastCleanse);
        if (doubleFall) tag.putBoolean("doubleFall", true);
        if (groundedKnown) {
            tag.putBoolean("groundedKnown", true);
            tag.putBoolean("wasGrounded", wasGrounded);
        }
        writeTimer(tag, "stunnedUntil", stunnedUntil);
        writeTimer(tag, "sinkUntil", sinkUntil);
        if (doubleUntil > 0) tag.putLong("doubleUntil", doubleUntil);
        if (nextMisfire) tag.putBoolean("nextMisfire", true);
        if (sealNext) tag.putBoolean("sealNext", true);
        writeTimer(tag, "lastDebuff", lastDebuff);
        writeTimer(tag, "lastMisfireFlag", lastMisfireFlag);
        writeTimer(tag, "lastSealFlag", lastSealFlag);
        writeTimer(tag, "lastFullSeal", lastFullSeal);
        writeTimer(tag, "lastFateCalamity", lastFateCalamity);
        writeTimer(tag, "lastReflect", lastReflect);
        writeTimer(tag, "lastTrip", lastTrip);
        writeTimer(tag, "lastHitGaze", lastHitGaze);
        if (foodSaved) {
            tag.putBoolean("foodSaved", true);
            tag.putInt("savedFood", savedFood);
            tag.putFloat("savedSat", savedSat);
        }
        return tag;
    }

    private static void writeTimer(CompoundTag tag, String key, long value) {
        if (value >= 0) tag.putLong(key, value);
    }

    private static long readTimer(CompoundTag tag, String key) {
        return tag.contains(key) ? tag.getLong(key) : -1L;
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
        lastCombat = readTimer(compoundTag, "lastCombat");
        opponent = compoundTag.hasUUID("opponent") ? compoundTag.getUUID("opponent") : null;
        bandCap = compoundTag.getInt("bandCap");
        healed = compoundTag.getBoolean("healed");
        luckyLeft = compoundTag.getInt("luckyLeft");
        luckyMult = compoundTag.contains("luckyMult") ? compoundTag.getFloat("luckyMult") : 1f;
        stealReady = compoundTag.getBoolean("stealReady");
        speedUntil = readTimer(compoundTag, "speedUntil");
        lastCleanse = readTimer(compoundTag, "lastCleanse");
        doubleFall = compoundTag.getBoolean("doubleFall");
        groundedKnown = compoundTag.getBoolean("groundedKnown");
        wasGrounded = compoundTag.getBoolean("wasGrounded");
        stunnedUntil = readTimer(compoundTag, "stunnedUntil");
        sinkUntil = readTimer(compoundTag, "sinkUntil");
        doubleUntil = compoundTag.getLong("doubleUntil");
        nextMisfire = compoundTag.getBoolean("nextMisfire");
        sealNext = compoundTag.getBoolean("sealNext");
        lastDebuff = readTimer(compoundTag, "lastDebuff");
        lastMisfireFlag = readTimer(compoundTag, "lastMisfireFlag");
        lastSealFlag = readTimer(compoundTag, "lastSealFlag");
        lastFullSeal = readTimer(compoundTag, "lastFullSeal");
        lastFateCalamity = readTimer(compoundTag, "lastFateCalamity");
        lastReflect = readTimer(compoundTag, "lastReflect");
        lastTrip = readTimer(compoundTag, "lastTrip");
        lastHitGaze = readTimer(compoundTag, "lastHitGaze");
        foodSaved = compoundTag.getBoolean("foodSaved");
        savedFood = compoundTag.getInt("savedFood");
        savedSat = compoundTag.getFloat("savedSat");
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
