package de.jakob.lotm.entity.custom.spirits;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.animated.BbAction;
import de.jakob.lotm.entity.custom.animated.BbAnimatedMonster;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

public class ThousandEyedEvilEntity extends BbAnimatedMonster {

    private static final ResourceKey<Level> SPIRIT_WORLD = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "spirit_world"));

    public ThousandEyedEvilEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SCALE, 3.0);
    }

    @Override
    public String modelId() {
        return "thousand_eyed_evil";
    }

    @Override
    protected List<BbAction> createActions() {
        return List.of(
                BbAction.melee("Attack", 9),
                BbAction.of("Put_asleep").impact(10).cooldown(260).range(2, 12).chance(15)
                        .when((m, t) -> !t.hasEffect(ModEffects.ASLEEP))
                        .then(ThousandEyedEvilEntity::putAsleep),
                BbAction.of("Put_asleep").impact(10).cooldown(300).range(0, 16).chance(10)
                        .then(ThousandEyedEvilEntity::thousandGazes));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        addActionGoals(1, 1.1);
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private static void putAsleep(BbAnimatedMonster m, LivingEntity t) {
        t.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 70, 0), m);
        t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0), m);
        m.particles(new DustParticleOptions(new Vector3f(0.18f, 0.18f, 0.36f), 1.2f), t.getEyePosition(), 30, 0.4, 0.0);
        m.playSound(SoundEvents.ENDER_EYE_DEATH, 1.5f, 0.5f);
    }

    private static void thousandGazes(BbAnimatedMonster m, LivingEntity t) {
        for (LivingEntity e : m.enemiesNear(m.position(), 16)) {
            if (m.hasLineOfSight(e)) {
                e.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(0.08f, e, 5, BeyonderData.getSequence(e));
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), m);
                m.particles(new DustParticleOptions(new Vector3f(0.55f, 0.1f, 0.2f), 1.2f), e.getEyePosition(), 25, 0.4, 0.0);
            }
        }
        m.playSound(SoundEvents.WARDEN_HEARTBEAT, 2.0f, 0.6f);
    }

    @Override
    protected void onMeleeHit(LivingEntity target) {
        particles(ParticleTypes.CRIT, target.getEyePosition(), 8, 0.3, 0.1);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.SCULK_CLICKING;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    public static boolean checkEyeSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() == SPIRIT_WORLD) {
            return Monster.checkAnyLightMonsterSpawnRules(type, level, spawnType, pos, random);
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }
}
