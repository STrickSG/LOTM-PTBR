package de.jakob.lotm.rendering.ascension;

import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;

public abstract class PathwaySignature {

    public enum Wings { NONE, FEATHER, DARK_FEATHER, BONE, MEMBRANE, LIGHTNING, FLAME, BLADES, WORMS }

    public Col primary;
    public final Col secondary;
    public final int points, step;
    public final Wings wings;

    protected PathwaySignature(int secondary, int points, int step, Wings wings) {
        this.secondary = Col.of(secondary);
        this.points = points;
        this.step = step;
        this.wings = wings;
    }

    public void accent(Ascension a, ClientLevel level, RandomSource r) {
    }

    public void channel(Ascension a, ClientLevel level, RandomSource r) {
    }

    // k is overall visibility (0..1)
    public abstract void render(Ascension a, AscensionDraw d, float t, float k);

    public void climax(Ascension a, ClientLevel level, RandomSource r) {
    }

    public SoundEvent ambient() {
        return SoundEvents.BEACON_AMBIENT;
    }

    public boolean replacesPillar() {
        return false;
    }

    public boolean replacesHalo() {
        return false;
    }

    public Col wingColor() {
        return primary;
    }
}
