package de.jakob.lotm.entity.custom.treant;

import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.animated.BbAction;
import de.jakob.lotm.entity.custom.animated.BbAnimatedMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class TreantEntity extends BbAnimatedMonster {

    public enum Kind {
        BASE("treant_base", 70, 9, 6, 0.22),
        PRIEST("treant_priest", 90, 9, 8, 0.22),
        MIST("treant_mist", 90, 10, 6, 0.24),
        FLAME("treant_flame_red", 100, 11, 6, 0.23),
        DARK("treant_dark", 120, 12, 8, 0.23),
        HIGH_PRIEST("treant_high_priest", 150, 12, 10, 0.22),
        ELDER("treant_elder", 200, 14, 12, 0.2),
        KING("treant_king", 260, 16, 14, 0.22);

        public final String modelId;
        final double health, damage, armor, speed;

        Kind(String modelId, double health, double damage, double armor, double speed) {
            this.modelId = modelId;
            this.health = health;
            this.damage = damage;
            this.armor = armor;
            this.speed = speed;
        }

        public AttributeSupplier.Builder attributes() {
            return Monster.createMonsterAttributes()
                    .add(Attributes.MAX_HEALTH, health)
                    .add(Attributes.ATTACK_DAMAGE, damage)
                    .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                    .add(Attributes.ARMOR, armor)
                    .add(Attributes.ARMOR_TOUGHNESS, 2.0)
                    .add(Attributes.MOVEMENT_SPEED, speed)
                    .add(Attributes.FOLLOW_RANGE, 32.0)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                    .add(Attributes.STEP_HEIGHT, 1.5);
        }
    }

    private static final String SUMMON_TAG = "lotmcraft_treant_summon";

    private final Kind kind;

    public TreantEntity(EntityType<? extends Monster> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 20 + (int) (kind.health / 6);
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public String modelId() {
        return kind.modelId;
    }

    @Override
    public String idleAnimation() {
        return "Idle";
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        addActionGoals(1, 1.0);
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, TreantEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isFriend(LivingEntity other) {
        return other == this || other instanceof TreantEntity || other.getTags().contains(SUMMON_TAG);
    }

    @Override
    protected List<BbAction> createActions() {
        List<BbAction> list = new ArrayList<>();
        list.add(BbAction.melee("attack", 11));
        switch (kind) {
            case BASE -> list.add(BbAction.of("Use_beyonder_power").impact(12).cooldown(160).range(2, 14)
                    .then(TreantEntity::rootSnare));
            case PRIEST -> list.add(BbAction.of("Use_beyonder_power").impact(12).cooldown(240).noTarget().chance(10)
                    .when((m, t) -> ((TreantEntity) m).woundedAllies(12, 0.75f) > 0)
                    .then((m, t) -> ((TreantEntity) m).blessing(12, 0.2f, 0)));
            case HIGH_PRIEST -> {
                list.add(BbAction.of("Use_beyonder_power").impact(12).cooldown(200).range(0, 7)
                        .then(TreantEntity::thornSermon));
            }
            case FLAME -> list.add(BbAction.of("Use_beyonder_power").impact(12).cooldown(180).range(0, 7)
                    .then(TreantEntity::emberBurst));
            case MIST -> {
                list.add(BbAction.of("Use_beyonder_power").impact(10).cooldown(240).range(0, 10)
                        .then(TreantEntity::mistVeil));
                list.add(BbAction.of("teleport").impact(6).cooldown(200).range(7, 28).chance(10)
                        .then(TreantEntity::mistStep));
            }
            case DARK -> {
                list.add(BbAction.of("summon").impact(14).cooldown(500).range(0, 20)
                        .when((m, t) -> ((TreantEntity) m).summonCount() < 2)
                        .then(TreantEntity::summonDead));
                list.add(BbAction.of("Life_deprivation").impact(12).cooldown(200).range(2, 12)
                        .then(TreantEntity::lifeDeprivation));
            }
            case ELDER -> {
                list.add(BbAction.of("Prophecy").impact(10).cooldown(400).range(0, 24).chance(40)
                        .then(TreantEntity::prophecy));
                list.add(BbAction.of("Calamity_attraction").impact(12).cooldown(220).range(3, 24)
                        .then(TreantEntity::calamity));
                list.add(BbAction.of("Curse_of_misfortune").impact(12).cooldown(300).range(2, 16)
                        .then(TreantEntity::misfortune));
            }
            case KING -> {
                list.add(BbAction.of("Mental_Plague").impact(12).cooldown(300).range(0, 14)
                        .then(TreantEntity::mentalPlague));
                list.add(BbAction.of("Manipulation").impact(10).cooldown(220).range(4, 16)
                        .then(TreantEntity::manipulation));
                list.add(BbAction.of("Dream_weave").impact(12).cooldown(360).range(2, 14)
                        .then(TreantEntity::dreamWeave));
            }
        }
        return list;
    }

    @Override
    protected void onMeleeHit(LivingEntity target) {
        if (kind == Kind.FLAME) target.igniteForSeconds(4);
        if (kind == Kind.DARK) target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), this);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 14, 0.3, 0.3, 0.3, 0.1);
        }
    }

    private static void rootSnare(BbAnimatedMonster m, LivingEntity t) {
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4), m);
        t.setDeltaMovement(0, Math.min(0, t.getDeltaMovement().y), 0);
        t.hurtMarked = true;
        t.hurt(m.damageSources().mobAttack(m), 4f);
        m.particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                t.position().add(0, 0.2, 0), 30, 0.5, 0.15);
        m.playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.5f, 0.6f);
    }

    private int woundedAllies(double radius, float below) {
        int n = 0;
        for (TreantEntity t : level().getEntitiesOfClass(TreantEntity.class, getBoundingBox().inflate(radius))) {
            if (t.getHealth() < t.getMaxHealth() * below) n++;
        }
        return n;
    }

    private void blessing(double radius, float fraction, int regenAmplifier) {
        for (TreantEntity t : level().getEntitiesOfClass(TreantEntity.class, getBoundingBox().inflate(radius))) {
            t.heal(t.getMaxHealth() * fraction);
            t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, regenAmplifier), this);
            particles(ParticleTypes.HAPPY_VILLAGER, t.position().add(0, t.getBbHeight() * 0.6, 0), 12, 0.6, 0.02);
        }
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 0.6f);
    }

    private static void thornSermon(BbAnimatedMonster m, LivingEntity t) {
        TreantEntity self = (TreantEntity) m;
        for (LivingEntity e : m.enemiesNear(m.position(), 6)) {
            e.hurt(m.damageSources().thorns(m), 8f);
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), m);
            m.particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SWEET_BERRY_BUSH.defaultBlockState()),
                    e.position().add(0, 0.3, 0), 16, 0.4, 0.1);
        }
        self.blessing(12, 0.1f, 1);
        m.playSound(SoundEvents.SWEET_BERRY_BUSH_BREAK, 2f, 0.5f);
    }

    private static void emberBurst(BbAnimatedMonster m, LivingEntity t) {
        for (LivingEntity e : m.enemiesNear(m.position(), 5.5)) {
            e.hurt(m.damageSources().mobAttack(m), 7f);
            e.igniteForSeconds(6);
            Vec3 away = e.position().subtract(m.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1.0E-4) {
                away = away.normalize().scale(0.8);
                e.push(away.x, 0.35, away.z);
                e.hurtMarked = true;
            }
        }
        if (m.level() instanceof ServerLevel server) {
            for (int i = 0; i < 24; i++) {
                double a = i / 24.0 * Mth.TWO_PI;
                server.sendParticles(ParticleTypes.FLAME, m.getX() + Math.cos(a) * 2.5, m.getY() + 0.3,
                        m.getZ() + Math.sin(a) * 2.5, 2, 0.1, 0.1, 0.1, 0.03);
            }
        }
        m.playSound(SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
    }

    private static void mistVeil(BbAnimatedMonster m, LivingEntity t) {
        for (LivingEntity e : m.enemiesNear(m.position(), 9)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), m);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), m);
        }
        m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
        m.particles(ParticleTypes.CLOUD, m.position().add(0, 2, 0), 60, 2.5, 0.01);
        m.playSound(SoundEvents.BREEZE_IDLE_GROUND, 2f, 0.5f);
    }

    private static void mistStep(BbAnimatedMonster m, LivingEntity t) {
        Vec3 behind = t.position().subtract(t.getLookAngle().multiply(3, 0, 3));
        Vec3 from = m.position();
        for (int i = 0; i < 8; i++) {
            double x = behind.x + (i == 0 ? 0 : m.getRandom().nextGaussian() * 2);
            double z = behind.z + (i == 0 ? 0 : m.getRandom().nextGaussian() * 2);
            if (m.randomTeleport(x, behind.y + 1, z, false)) {
                m.particles(ParticleTypes.CLOUD, from.add(0, 2, 0), 40, 1.2, 0.02);
                m.particles(ParticleTypes.CLOUD, m.position().add(0, 2, 0), 40, 1.2, 0.02);
                m.level().playSound(null, from.x, from.y, from.z, SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, 1.5f, 0.6f);
                m.lookAt(t, 180f, 90f);
                return;
            }
        }
    }

    private int summonCount() {
        return level().getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(32),
                z -> z.getTags().contains(SUMMON_TAG)).size();
    }

    private static void summonDead(BbAnimatedMonster m, LivingEntity t) {
        if (!(m.level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 2; i++) {
            double a = m.getRandom().nextDouble() * Mth.TWO_PI;
            BlockPos pos = BlockPos.containing(m.getX() + Math.cos(a) * 3, m.getY(), m.getZ() + Math.sin(a) * 3);
            Zombie zombie = EntityType.ZOMBIE.create(server);
            if (zombie == null) continue;
            zombie.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, m.getRandom().nextFloat() * 360f, 0);
            zombie.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
            zombie.addTag(SUMMON_TAG);
            if (t != null) zombie.setTarget(t);
            server.addFreshEntityWithPassengers(zombie);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PODZOL.defaultBlockState()),
                    zombie.getX(), zombie.getY() + 0.2, zombie.getZ(), 30, 0.4, 0.1, 0.4, 0.1);
            server.sendParticles(ParticleTypes.SOUL, zombie.getX(), zombie.getY() + 1, zombie.getZ(), 6, 0.3, 0.5, 0.3, 0.02);
        }
    }

    private static void lifeDeprivation(BbAnimatedMonster m, LivingEntity t) {
        float before = t.getHealth();
        t.hurt(m.damageSources().indirectMagic(m, m), 8f);
        t.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1), m);
        m.heal(Math.max(4f, before - t.getHealth()));
        if (m.level() instanceof ServerLevel server) {
            Vec3 a = t.getEyePosition(), b = m.position().add(0, m.getBbHeight() * 0.6, 0);
            for (int i = 0; i <= 10; i++) {
                Vec3 p = a.lerp(b, i / 10.0);
                server.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
    }

    private static void prophecy(BbAnimatedMonster m, LivingEntity t) {
        m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
        if (t != null) t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0), m);
        m.particles(ParticleTypes.ENCHANT, m.position().add(0, m.getBbHeight() * 0.8, 0), 40, 0.8, 0.5);
        m.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 2f, 0.5f);
    }

    private static void calamity(BbAnimatedMonster m, LivingEntity t) {
        if (!(m.level() instanceof ServerLevel server)) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(server);
        if (bolt == null) return;
        bolt.moveTo(t.getX(), t.getY(), t.getZ());
        bolt.setVisualOnly(true);
        server.addFreshEntity(bolt);
        t.hurt(m.damageSources().lightningBolt(), 10f);
        t.igniteForSeconds(3);
    }

    private static void misfortune(BbAnimatedMonster m, LivingEntity t) {
        t.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 1200, 1), m);
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), m);
        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1), m);
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0), m);
        m.particles(new DustParticleOptions(new Vector3f(0.35f, 0.25f, 0.45f), 1.2f), t.getEyePosition(), 30, 0.4, 0.0);
        m.playSound(SoundEvents.WITCH_CELEBRATE, 1.5f, 0.6f);
    }

    private static void mentalPlague(BbAnimatedMonster m, LivingEntity t) {
        for (LivingEntity e : m.enemiesNear(m.position(), 12)) {
            e.addEffect(new MobEffectInstance(ModEffects.MENTAL_PLAGUE, 400, 1), m);
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0), m);
            m.particles(new DustParticleOptions(new Vector3f(250 / 255f, 201 / 255f, 102 / 255f), 1f),
                    e.getEyePosition(), 25, 0.4, 0.0);
        }
    }

    private static void manipulation(BbAnimatedMonster m, LivingEntity t) {
        t.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 100, 0), m);
        Vec3 pull = m.position().subtract(t.position()).multiply(1, 0, 1);
        if (pull.lengthSqr() > 1.0E-4) {
            pull = pull.normalize().scale(Math.min(1.6, pull.length() * 0.18));
            t.setDeltaMovement(pull.x, 0.3, pull.z);
            t.hurtMarked = true;
        }
        m.particles(new DustParticleOptions(new Vector3f(0.55f, 0.35f, 0.75f), 1f), t.getEyePosition(), 20, 0.3, 0.0);
    }

    private static void dreamWeave(BbAnimatedMonster m, LivingEntity t) {
        t.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 60, 0), m);
        t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0), m);
        m.particles(ParticleTypes.ENCHANTED_HIT, t.getEyePosition(), 25, 0.4, 0.05);
    }

    @Override
    public boolean fireImmune() {
        return kind == Kind.FLAME || super.fireImmune();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 1.3f, 0.5f);
    }

    @Override
    public float getVoicePitch() {
        return 0.75f + random.nextFloat() * 0.15f;
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    public static boolean checkTreantSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
                                                MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION) {
            return Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
        }
        if (level.getLevel().dimension() == de.jakob.lotm.dimension.forsaken_land.ForsakenLand.DIMENSION) {
            return random.nextInt(2) == 0 && Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
        }
        BlockState below = level.getBlockState(pos.below());
        boolean ground = below.is(BlockTags.DIRT) || below.is(BlockTags.NYLIUM) || below.is(Blocks.MUD)
                || below.is(Blocks.SOUL_SOIL) || below.is(Blocks.MOSS_BLOCK);
        return ground && random.nextInt(4) == 0 && Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
    }
}
