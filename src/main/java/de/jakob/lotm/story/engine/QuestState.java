package de.jakob.lotm.story.engine;

import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;

public final class QuestState {

    private int[] progress;
    private final long startTick;
    /** Bit i set = objective i's on_complete actions already ran. */
    private int fired;

    public QuestState(int objectiveCount, long startTick) {
        this.progress = new int[objectiveCount];
        this.startTick = startTick;
    }

    public long startTick() {
        return startTick;
    }

    public int get(int objective) {
        return objective < progress.length ? progress[objective] : 0;
    }

    public void set(int objective, int value) {
        ensureSize(objective + 1);
        progress[objective] = value;
    }

    public void ensureSize(int size) {
        if (progress.length < size) progress = Arrays.copyOf(progress, size);
    }

    public boolean fire(int objective) {
        if (objective >= 31 || (fired & (1 << objective)) != 0) return false;
        fired |= 1 << objective;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Progress", progress);
        tag.putInt("Fired", fired);
        tag.putLong("Start", startTick);
        return tag;
    }

    public static QuestState load(CompoundTag tag) {
        QuestState state = new QuestState(0, tag.getLong("Start"));
        state.progress = tag.getIntArray("Progress");
        state.fired = tag.getInt("Fired");
        return state;
    }
}
