package de.jakob.lotm.entity.custom.animated;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

public abstract class BbAnimatedMonster extends Monster {

    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(BbAnimatedMonster.class, EntityDataSerializers.INT);
    private static final int SEQ = 64;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState walkState = new AnimationState();
    private AnimationState[] actionStates;
    private int clientAction = -1;
    private int clientActionStart;
    private float walkBlend, walkBlendO;

    private List<BbAction> actions;
    private int[] cooldowns;
    private int currentAction = -1;
    private int actionTick;
    private int actionSeq;
    @Nullable private LivingEntity actionTarget;

    protected BbAnimatedMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public abstract String modelId();

    protected abstract List<BbAction> createActions();

    public String idleAnimation() { return "idle"; }

    public String walkAnimation() { return "walk"; }

    public final List<BbAction> actions() {
        if (actions == null) {
            actions = createActions();
            cooldowns = new int[actions.size()];
            for (int i = 0; i < actions.size(); i++) cooldowns[i] = actions.get(i).cooldown / 2;
        }
        return actions;
    }

    public BbAnimationInfo animationInfo() {
        return BbAnimationInfo.get(modelId());
    }

    public int actionDuration(int index) {
        BbAction a = actions().get(index);
        if (a.duration > 0) return a.duration;
        BbAnimationInfo.Animation anim = animationInfo().animation(a.animation);
        return anim == null ? 20 : anim.lengthTicks();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
    }

    protected void addActionGoals(int priority, double chaseSpeed) {
        this.goalSelector.addGoal(priority, new ActionGoal(this));
        this.goalSelector.addGoal(priority + 1, new BbMeleeGoal(this, chaseSpeed));
    }

    public boolean isActing() {
        return currentAction >= 0;
    }

    public void startAction(int index, @Nullable LivingEntity target) {
        BbAction a = actions().get(index);
        currentAction = index;
        actionTick = 0;
        actionTarget = target;
        cooldowns[index] = a.cooldown;
        entityData.set(ACTION, ++actionSeq * SEQ + index + 1);
        if (a.rooted) getNavigation().stop();
        playActionSounds(a, 0);
    }

    private void endAction() {
        currentAction = -1;
        actionTarget = null;
        entityData.set(ACTION, ++actionSeq * SEQ);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        List<BbAction> list = actions();
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
        if (currentAction < 0) return;

        BbAction a = list.get(currentAction);
        actionTick++;
        if (actionTarget != null && actionTarget.isAlive()) {
            getLookControl().setLookAt(actionTarget, 30f, 30f);
            if (a.rooted) lookAt(actionTarget, 20f, 20f);
        }
        if (a.rooted) getNavigation().stop();
        playActionSounds(a, actionTick);
        if (actionTick == a.impactTick && isAlive()) {
            boolean targetOk = actionTarget != null && actionTarget.isAlive();
            if (targetOk || !a.needsTarget) a.onImpact.accept(this, targetOk ? actionTarget : null);
        }
        if (actionTick >= actionDuration(currentAction)) endAction();
    }

    private void playActionSounds(BbAction a, int tick) {
        BbAnimationInfo.Animation anim = animationInfo().animation(a.animation);
        if (anim == null) return;
        for (BbAnimationInfo.Sound s : anim.sounds()) {
            if (s.tick() == tick) playSound(s.sound(), getSoundVolume(), getVoicePitch());
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        BbAnimationInfo.Animation idle = animationInfo().animation(idleAnimation());
        return idle == null || idle.sounds().isEmpty() ? null : idle.sounds().get(0).sound();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!ACTION.equals(key) || !level().isClientSide) return;
        int index = entityData.get(ACTION) % SEQ - 1;
        AnimationState[] states = actionStates();
        for (AnimationState s : states) s.stop();
        if (index >= 0 && index < states.length) {
            states[index].start(tickCount);
            clientAction = index;
            clientActionStart = tickCount;
        } else {
            clientAction = -1;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        walkBlendO = walkBlend;
        boolean moving = walkAnimation.speed() > 0.08f;
        walkBlend = Mth.approach(walkBlend, moving ? 1f : 0f, 0.2f);
        if (clientAction >= 0 && tickCount - clientActionStart > actionDuration(clientAction) + 2) clientAction = -1;
    }

    public AnimationState[] actionStates() {
        if (actionStates == null) {
            actionStates = new AnimationState[actions().size()];
            for (int i = 0; i < actionStates.length; i++) actionStates[i] = new AnimationState();
        }
        return actionStates;
    }

    public float walkBlend(float partialTick) {
        return Mth.lerp(partialTick, walkBlendO, walkBlend);
    }

    public int clientAction() {
        return clientAction;
    }

    public float clientActionTime(float partialTick) {
        return tickCount - clientActionStart + partialTick;
    }

    public static void meleeHit(BbAnimatedMonster m, LivingEntity target) {
        if (target == null) return;
        double reach = m.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 2.5;
        if (m.distanceTo(target) <= reach && m.doHurtTarget(target)) m.onMeleeHit(target);
    }

    protected void onMeleeHit(LivingEntity target) {}

    public boolean isFriend(LivingEntity other) {
        return other == this || other.getClass() == getClass();
    }

    public List<LivingEntity> enemiesNear(Vec3 center, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                e -> e.isAlive() && !isFriend(e) && !e.isSpectator()
                        && e.position().distanceToSqr(center) <= radius * radius
                        && !(e instanceof net.minecraft.world.entity.player.Player p && p.isCreative()));
    }

    public void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
        }
    }

    static class ActionGoal extends Goal {
        private final BbAnimatedMonster mob;
        private int chosen = -1;

        ActionGoal(BbAnimatedMonster mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.isActing()) return false;
            LivingEntity target = mob.getTarget();
            boolean hasTarget = target != null && target.isAlive();
            List<BbAction> list = mob.actions();
            int start = mob.getRandom().nextInt(list.size());
            for (int n = 0; n < list.size(); n++) {
                int i = (start + n) % list.size();
                BbAction a = list.get(i);
                if (a.melee || mob.cooldowns[i] > 0) continue;
                if (a.needsTarget && !hasTarget) continue;
                if (hasTarget) {
                    double d = mob.distanceTo(target);
                    if (a.needsTarget && (d < a.minRange || d > a.maxRange)) continue;
                    if (a.needsTarget && !mob.getSensing().hasLineOfSight(target)) continue;
                }
                if (mob.getRandom().nextInt(a.chance) != 0) continue;
                if (!a.condition.test(mob, hasTarget ? target : null)) continue;
                chosen = i;
                return true;
            }
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = mob.getTarget();
            mob.startAction(chosen, target != null && target.isAlive() ? target : null);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.currentAction == chosen;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    static class BbMeleeGoal extends MeleeAttackGoal {
        private final BbAnimatedMonster mob;

        BbMeleeGoal(BbAnimatedMonster mob, double speed) {
            super(mob, speed, true);
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            if (super.canUse()) return true;
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive() && inReach(target);
        }

        @Override
        public void tick() {
            if (mob.isActing()) return;
            super.tick();
        }

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            return super.canPerformAttack(target) ? true : isTimeToAttack() && inReach(target) && mob.getSensing().hasLineOfSight(target);
        }

        private boolean inReach(LivingEntity target) {
            return mob.distanceTo(target) <= mob.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 2.0;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (mob.isActing() || !canPerformAttack(target)) return;
            List<BbAction> list = mob.actions();
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).melee) {
                    resetAttackCooldown();
                    mob.startAction(i, target);
                    return;
                }
            }
        }
    }
}
