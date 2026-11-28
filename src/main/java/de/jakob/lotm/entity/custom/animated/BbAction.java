package de.jakob.lotm.entity.custom.animated;

import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public final class BbAction {

    final String animation;
    int duration = -1;
    int impactTick = 10;
    int cooldown = 100;
    double minRange = 0;
    double maxRange = 16;
    int chance = 20;
    boolean melee;
    boolean needsTarget = true;
    boolean rooted = true;
    BiPredicate<BbAnimatedMonster, LivingEntity> condition = (m, t) -> true;
    BiConsumer<BbAnimatedMonster, LivingEntity> onImpact = (m, t) -> {};

    private BbAction(String animation) {
        this.animation = animation;
    }

    public static BbAction of(String animation) {
        return new BbAction(animation);
    }

    public static BbAction melee(String animation, int impactTick) {
        BbAction a = new BbAction(animation);
        a.melee = true;
        a.impactTick = impactTick;
        a.cooldown = 0;
        a.onImpact = BbAnimatedMonster::meleeHit;
        return a;
    }

    public BbAction duration(int ticks) { this.duration = ticks; return this; }
    public BbAction impact(int tick) { this.impactTick = tick; return this; }
    public BbAction cooldown(int ticks) { this.cooldown = ticks; return this; }
    public BbAction range(double min, double max) { this.minRange = min; this.maxRange = max; return this; }
    public BbAction chance(int ticks) { this.chance = Math.max(1, ticks); return this; }
    public BbAction noTarget() { this.needsTarget = false; return this; }
    public BbAction mobile() { this.rooted = false; return this; }
    public BbAction when(BiPredicate<BbAnimatedMonster, LivingEntity> condition) { this.condition = condition; return this; }
    public BbAction then(BiConsumer<BbAnimatedMonster, LivingEntity> onImpact) { this.onImpact = onImpact; return this; }

    public String animation() { return animation; }
}
