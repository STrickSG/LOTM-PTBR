package de.jakob.lotm.entity.custom.seven_lights;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.animated.BbAction;
import de.jakob.lotm.entity.custom.animated.BbAnimatedMonster;
import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The Seven Lights: Angel-level natives of the Spirit World, found in the Sanctum of the Seven Lights.
 * They count as Sequence 2 for everything that reads a sequence (resistances, sanity, spirit world rules),
 * but their blows land as a Sequence 3 Beyonder's would: every hit they deal goes through {@link #hurtAs}
 * or {@link #doHurtTarget}, which put Sequence 3 into the attacker buffer the damage handler reads.
 * They are benevolent: the boss definition (BossRegistry) makes them fight only players who struck them.
 */
public class SevenLightEntity extends BbAnimatedMonster {

    public static final int SEQUENCE = 2;
    public static final int DAMAGE_SEQUENCE = 3;

    private static final String POWER = "Use_beyonder_power";
    private static final String SUMMON_TAG = "lotmcraft_light_summon";
    private static final String SUMMON_OWNER = "lotmcraft_light_owner";
    private static final String SUMMON_UNTIL = "lotmcraft_light_until";

    public enum Light {
        AIUR_MORIA("aiur_moria", 0xE53935, BossEvent.BossBarColor.RED),
        HILARION("hilarion", 0xF39A1E, BossEvent.BossBarColor.YELLOW),
        VENITHAN("venithan", 0xE8E33A, BossEvent.BossBarColor.YELLOW),
        SERAPIS("serapis", 0x3ED64A, BossEvent.BossBarColor.GREEN),
        KUTHUMI("kuthumi", 0x3B5BF0, BossEvent.BossBarColor.BLUE),
        IESUS("iesus", 0x5A2BE0, BossEvent.BossBarColor.BLUE),
        SAINT_GERMAIN("saint_germain", 0xA43BE6, BossEvent.BossBarColor.PURPLE);

        public final String id;
        public final int color;
        public final BossEvent.BossBarColor bar;

        Light(String id, int color, BossEvent.BossBarColor bar) {
            this.id = id;
            this.color = color;
            this.bar = bar;
        }

        public Vector3f rgb() {
            return new Vector3f(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
        }
    }

    private record Strike(Vec3 pos, int due, double radius, float damage, ResourceKey<DamageType> type, boolean ritual) {}

    private final Light light;
    private final List<Strike> strikes = new ArrayList<>();
    @Nullable private BlockPos home;
    private int awayTicks;
    private boolean surpassed;

    @Nullable private ResourceKey<DamageType> adaptKey, adaptedTo;
    private int adaptHits;
    private long adaptLast, adaptedUntil;

    public SevenLightEntity(EntityType<? extends Monster> type, Level level, Light light) {
        super(type, level);
        this.light = light;
        this.xpReward = 300;
        this.setPersistenceRequired();
    }

    public Light light() {
        return light;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 720.0)
                .add(Attributes.ATTACK_DAMAGE, 18.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SCALE, 1.25);
    }

    @Override
    public String modelId() {
        return light.id;
    }

    @Override
    public String idleAnimation() {
        return "Idle";
    }

    @Override
    public String walkAnimation() {
        return "Walk";
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        addActionGoals(1, 1.15);
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 14f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected List<BbAction> createActions() {
        List<BbAction> list = new ArrayList<>();
        list.add(BbAction.melee("Attack", 10));
        switch (light) {
            case AIUR_MORIA -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(160).range(0, 8).chance(8)
                        .then(SevenLightEntity::sovereignWill));
                list.add(BbAction.of(POWER).impact(12).cooldown(420).range(0, 24).chance(14)
                        .when((m, t) -> ((SevenLightEntity) m).summonCount() < 2)
                        .then(SevenLightEntity::callOfCreatures));
            }
            case HILARION -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(140).range(2, 18).chance(8)
                        .then(SevenLightEntity::philosophersFlame));
                list.add(BbAction.of(POWER).impact(12).cooldown(300).range(0, 12).chance(12)
                        .then(SevenLightEntity::transmutation));
                list.add(BbAction.of(POWER).impact(12).cooldown(500).noTarget().chance(10)
                        .when((m, t) -> m.getHealth() < m.getMaxHealth() * 0.6f)
                        .then(SevenLightEntity::elixir));
            }
            case VENITHAN -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(120).range(3, 26).chance(8)
                        .then(SevenLightEntity::starfall));
                list.add(BbAction.of(POWER).impact(12).cooldown(380).range(0, 22).chance(14)
                        .then(SevenLightEntity::astralAlignment));
            }
            case SERAPIS -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(160).range(0, 10).chance(8)
                        .then(SevenLightEntity::enchantingMelody));
                list.add(BbAction.of(POWER).impact(12).cooldown(400).range(0, 12).chance(14)
                        .then(SevenLightEntity::captivate));
                list.add(BbAction.of(POWER).impact(12).cooldown(360).noTarget().chance(10)
                        .when((m, t) -> ((SevenLightEntity) m).woundedLights(16, 0.7f) > 0)
                        .then(SevenLightEntity::harmony));
            }
            case KUTHUMI -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(120).range(2, 22).chance(8)
                        .then(SevenLightEntity::piercingThought));
                list.add(BbAction.of(POWER).impact(12).cooldown(320).range(0, 10).chance(12)
                        .then(SevenLightEntity::serenity));
            }
            case IESUS -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(140).range(2, 22).chance(8)
                        .then(SevenLightEntity::judgment));
                list.add(BbAction.of(POWER).impact(12).cooldown(260).range(0, 8).chance(10)
                        .then(SevenLightEntity::litany));
                list.add(BbAction.of(POWER).impact(12).cooldown(480).noTarget().chance(10)
                        .when((m, t) -> m.getHealth() < m.getMaxHealth() * 0.55f)
                        .then(SevenLightEntity::answeredPrayer));
            }
            case SAINT_GERMAIN -> {
                list.add(BbAction.of(POWER).impact(12).cooldown(160).range(2, 20).chance(8)
                        .then(SevenLightEntity::ritualCircle));
                list.add(BbAction.of(POWER).impact(12).cooldown(300).range(0, 14).chance(12)
                        .then(SevenLightEntity::bindingRite));
            }
        }
        return list;
    }

    // ------------------------------------------------------------------ damage at Sequence 3

    public boolean hurtAs(LivingEntity target, float amount, ResourceKey<DamageType> type) {
        AuthorityResistanceManager.addToBuffer(this, DAMAGE_SEQUENCE);
        try {
            return target.hurt(ModDamageTypes.source(level(), type, this), amount);
        } finally {
            AuthorityResistanceManager.removeFromBuffer(this);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        AuthorityResistanceManager.addToBuffer(this, DAMAGE_SEQUENCE);
        try {
            return super.doHurtTarget(target);
        } finally {
            AuthorityResistanceManager.removeFromBuffer(this);
        }
    }

    @Override
    protected void onMeleeHit(LivingEntity target) {
        particles(dust(1.1f), target.getEyePosition().add(0, -0.4, 0), 14, 0.35, 0.0);
    }

    @Override
    public boolean isFriend(LivingEntity other) {
        return other == this || other instanceof SevenLightEntity || other.getTags().contains(SUMMON_TAG);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (light == Light.VENITHAN && !level().isClientSide) amount = adapt(source, amount);
        boolean hurt = super.hurt(source, amount);
        if (hurt && light == Light.SAINT_GERMAIN && !surpassed && isAlive() && getHealth() < getMaxHealth() * 0.35f) {
            surpass();
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        tickStrikes();
        if (tickCount % 20 == 0) {
            tendHome();
            if (getTarget() == null && getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.01f);
            if (light == Light.AIUR_MORIA) expireSummons(false);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 6 == 0) {
            level().addParticle(dust(0.7f), getRandomX(0.9), getY() + getBbHeight() * (0.35 + random.nextDouble() * 0.7),
                    getRandomZ(0.9), 0, 0.015, 0);
        }
    }

    private void tendHome() {
        if (home == null) {
            home = blockPosition();
            return;
        }
        Vec3 h = Vec3.atBottomCenterOf(home);
        double d2 = position().distanceToSqr(h);
        if (getY() < home.getY() - 16) {
            returnHome();
            return;
        }
        if (getTarget() != null) {
            awayTicks = 0;
            if (d2 > 48 * 48) setTarget(null);
            return;
        }
        if (d2 > 9) {
            awayTicks += 20;
            if (awayTicks > 240) returnHome();
        } else {
            awayTicks = 0;
        }
    }

    private void returnHome() {
        if (home == null) return;
        particles(dust(1.4f), position().add(0, getBbHeight() * 0.5, 0), 40, 0.6, 0.0);
        teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        awayTicks = 0;
        particles(dust(1.4f), position().add(0, getBbHeight() * 0.5, 0), 40, 0.6, 0.0);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.4f);
    }

    private void tickStrikes() {
        if (strikes.isEmpty() || !(level() instanceof ServerLevel server)) return;
        Iterator<Strike> it = strikes.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            int left = s.due() - tickCount;
            if (left > 0) {
                if (left % 4 == 0) drawCircle(server, s.pos(), s.radius(), s.ritual());
                if (!s.ritual() && left <= 8) {
                    double h = left * 1.2;
                    server.sendParticles(ParticleTypes.END_ROD, s.pos().x, s.pos().y + h, s.pos().z, 3, 0.15, 0.3, 0.15, 0.0);
                }
                continue;
            }
            it.remove();
            for (LivingEntity e : enemiesNear(s.pos(), s.radius())) {
                if (hurtAs(e, s.damage(), s.type()) && s.ritual()) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), this);
                }
            }
            if (s.ritual()) {
                server.sendParticles(ParticleTypes.WITCH, s.pos().x, s.pos().y + 0.4, s.pos().z, 50, s.radius() * 0.4, 0.4, s.radius() * 0.4, 0.05);
                server.sendParticles(dust(1.6f), s.pos().x, s.pos().y + 0.6, s.pos().z, 40, s.radius() * 0.4, 0.6, s.radius() * 0.4, 0.0);
                server.playSound(null, s.pos().x, s.pos().y, s.pos().z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.6f, 0.6f);
            } else {
                server.sendParticles(ParticleTypes.FIREWORK, s.pos().x, s.pos().y + 0.3, s.pos().z, 30, 0.3, 0.2, 0.3, 0.12);
                server.sendParticles(dust(1.5f), s.pos().x, s.pos().y + 0.3, s.pos().z, 30, s.radius() * 0.4, 0.3, s.radius() * 0.4, 0.0);
                server.playSound(null, s.pos().x, s.pos().y, s.pos().z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 2f, 0.6f);
                server.playSound(null, s.pos().x, s.pos().y, s.pos().z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.5f, 0.7f);
            }
        }
    }

    private void drawCircle(ServerLevel server, Vec3 c, double r, boolean ritual) {
        ParticleOptions p = dust(0.9f);
        int n = (int) (r * 10);
        for (int i = 0; i < n; i++) {
            double a = i / (double) n * Mth.TWO_PI;
            server.sendParticles(p, c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        if (!ritual) return;
        for (int k = 0; k < 7; k++) {
            double a0 = k * Mth.TWO_PI / 7, a1 = ((k + 3) % 7) * Mth.TWO_PI / 7;
            Vec3 from = c.add(Math.cos(a0) * r, 0.1, Math.sin(a0) * r), to = c.add(Math.cos(a1) * r, 0.1, Math.sin(a1) * r);
            for (int i = 1; i < 8; i++) {
                Vec3 q = from.lerp(to, i / 8.0);
                server.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private DustParticleOptions dust(float size) {
        return new DustParticleOptions(light.rgb(), size);
    }

    private void ring(Vec3 c, double r, int n) {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < n; i++) {
            double a = i / (double) n * Mth.TWO_PI;
            server.sendParticles(dust(1.2f), c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0);
        }
    }

    private void line(Vec3 a, Vec3 b, ParticleOptions p, int n) {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i <= n; i++) {
            Vec3 q = a.lerp(b, i / (double) n);
            server.sendParticles(p, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    private Vec3 chest() {
        return position().add(0, getBbHeight() * 0.65, 0);
    }

    // ------------------------------------------------------------------ Aiur Moria: creatures, authority and will

    private static void sovereignWill(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (LivingEntity e : m.enemiesNear(m.position(), 7.5)) {
            self.hurtAs(e, 22f, ModDamageTypes.AWE);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3), m);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), m);
            m.particles(self.dust(1.2f), e.position().add(0, 0.2, 0), 12, 0.4, 0.0);
        }
        for (int r = 2; r <= 7; r += 2) self.ring(m.position(), r, r * 9);
        m.playSound(SoundEvents.RAVAGER_ROAR, 1.4f, 0.6f);
    }

    private int summonCount() {
        return level().getEntitiesOfClass(Wolf.class, getBoundingBox().inflate(40),
                w -> w.getTags().contains(SUMMON_TAG) && getUUID().equals(owner(w))).size();
    }

    @Nullable
    private static java.util.UUID owner(Entity e) {
        CompoundTag d = e.getPersistentData();
        return d.hasUUID(SUMMON_OWNER) ? d.getUUID(SUMMON_OWNER) : null;
    }

    private static void callOfCreatures(BbAnimatedMonster m, LivingEntity t) {
        if (!(m.level() instanceof ServerLevel server) || t == null) return;
        SevenLightEntity self = (SevenLightEntity) m;
        for (int i = 0; i < 3; i++) {
            double a = (i / 3.0 + m.getRandom().nextDouble() * 0.2) * Mth.TWO_PI;
            BlockPos pos = BlockPos.containing(m.getX() + Math.cos(a) * 2.5, m.getY(), m.getZ() + Math.sin(a) * 2.5);
            Wolf wolf = EntityType.WOLF.create(server);
            if (wolf == null) continue;
            wolf.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, m.getRandom().nextFloat() * 360f, 0);
            wolf.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
            wolf.addTag(SUMMON_TAG);
            wolf.getPersistentData().putUUID(SUMMON_OWNER, m.getUUID());
            wolf.getPersistentData().putLong(SUMMON_UNTIL, server.getGameTime() + 600);
            wolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
            wolf.setPersistentAngerTarget(t.getUUID());
            wolf.setRemainingPersistentAngerTime(600);
            wolf.setTarget(t);
            server.addFreshEntity(wolf);
            server.sendParticles(self.dust(1.3f), wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 25, 0.4, 0.4, 0.4, 0.0);
        }
        m.playSound(SoundEvents.WOLF_HOWL, 2f, 0.8f);
    }

    private void expireSummons(boolean all) {
        if (!(level() instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        for (Wolf w : server.getEntitiesOfClass(Wolf.class, getBoundingBox().inflate(64),
                w -> w.getTags().contains(SUMMON_TAG) && getUUID().equals(owner(w)))) {
            if (all || w.getPersistentData().getLong(SUMMON_UNTIL) <= now) {
                server.sendParticles(dust(1.2f), w.getX(), w.getY() + 0.5, w.getZ(), 15, 0.3, 0.3, 0.3, 0.0);
                w.discard();
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (light == Light.AIUR_MORIA && !level().isClientSide) expireSummons(true);
    }

    // ------------------------------------------------------------------ Hilarion: alchemy, knowledge and science

    private static void philosophersFlame(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        Vec3 at = t.position();
        for (LivingEntity e : m.enemiesNear(at, 2.8)) {
            self.hurtAs(e, 24f, ModDamageTypes.FIRE);
            e.igniteForSeconds(5);
        }
        self.line(self.chest(), t.position().add(0, 1, 0), ParticleTypes.SMALL_FLAME, 14);
        m.particles(ParticleTypes.FLAME, at.add(0, 0.5, 0), 40, 0.9, 0.04);
        m.particles(self.dust(1.4f), at.add(0, 0.6, 0), 25, 1.0, 0.0);
        m.playSound(SoundEvents.FIRECHARGE_USE, 1.6f, 0.7f);
    }

    private static void transmutation(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        self.hurtAs(t, 14f, ModDamageTypes.CORROSION);
        t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), m);
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 0), m);
        t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 140, 1), m);
        m.particles(ParticleTypes.WITCH, t.getEyePosition(), 25, 0.4, 0.05);
        m.particles(self.dust(1.1f), t.getEyePosition(), 20, 0.5, 0.0);
        m.playSound(SoundEvents.BREWING_STAND_BREW, 2f, 0.6f);
    }

    private static void elixir(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        m.heal(m.getMaxHealth() * 0.15f);
        m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0));
        m.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        m.particles(self.dust(1.2f), self.chest(), 30, 0.5, 0.0);
        m.particles(ParticleTypes.HAPPY_VILLAGER, self.chest(), 10, 0.5, 0.02);
        m.playSound(SoundEvents.GENERIC_DRINK, 1.5f, 0.8f);
    }

    // ------------------------------------------------------------------ Venithan: astromancy, reason and adaptation

    private static void starfall(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        self.strikes.add(new Strike(t.position(), m.tickCount + 20, 3.0, 30f, ModDamageTypes.LIGHT, false));
        m.particles(ParticleTypes.END_ROD, self.chest().add(0, 1, 0), 12, 0.4, 0.05);
        m.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 0.6f);
    }

    private static void astralAlignment(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (int i = 0; i < 5; i++) {
            double a = m.getRandom().nextDouble() * Mth.TWO_PI, r = i == 0 ? 0 : 1.5 + m.getRandom().nextDouble() * 3;
            Vec3 at = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            self.strikes.add(new Strike(at, m.tickCount + 14 + i * 8, 2.0, 14f, ModDamageTypes.LIGHT, false));
        }
        m.particles(ParticleTypes.END_ROD, self.chest().add(0, 1, 0), 24, 0.6, 0.06);
        m.playSound(SoundEvents.BEACON_POWER_SELECT, 1.6f, 1.3f);
    }

    private float adapt(DamageSource source, float amount) {
        ResourceKey<DamageType> key = source.typeHolder().unwrapKey().orElse(null);
        if (key == null) return amount;
        long now = level().getGameTime();
        if (key.equals(adaptedTo) && now < adaptedUntil) {
            particles(dust(0.9f), chest(), 6, 0.4, 0.0);
            return amount * 0.5f;
        }
        if (key.equals(adaptKey) && now - adaptLast < 200) adaptHits++;
        else {
            adaptKey = key;
            adaptHits = 1;
        }
        adaptLast = now;
        if (adaptHits >= 3) {
            adaptedTo = key;
            adaptedUntil = now + 240;
            adaptHits = 0;
            ring(position(), 1.6, 24);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 0.8f);
        }
        return amount;
    }

    // ------------------------------------------------------------------ Serapis: arts, beauty and harmony

    private static void enchantingMelody(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (LivingEntity e : m.enemiesNear(m.position(), 9)) {
            self.hurtAs(e, 20f, ModDamageTypes.IMAGINATION);
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), m);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), m);
        }
        if (m.level() instanceof ServerLevel server) {
            for (int i = 0; i < 18; i++) {
                double a = i / 18.0 * Mth.TWO_PI, r = 1.5 + m.getRandom().nextDouble() * 6;
                server.sendParticles(ParticleTypes.NOTE, m.getX() + Math.cos(a) * r, m.getY() + 1 + m.getRandom().nextDouble() * 2,
                        m.getZ() + Math.sin(a) * r, 0, m.getRandom().nextInt(25) / 24.0, 0, 0, 1);
            }
        }
        for (float pitch : new float[]{0.6f, 0.8f, 1.0f}) {
            m.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 1.6f, pitch);
        }
    }

    private static void captivate(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 6), m);
        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 2), m);
        t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0), m);
        if (t instanceof Mob mob) mob.setTarget(null);
        for (int i = 0; i < 20; i++) {
            double a = i / 20.0 * Mth.TWO_PI * 2;
            m.particles(self.dust(1.0f), t.position().add(Math.cos(a) * 0.9, i * 0.1, Math.sin(a) * 0.9), 1, 0.0, 0.0);
        }
        m.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 1.2f);
    }

    private int woundedLights(double radius, float below) {
        int n = 0;
        for (SevenLightEntity l : level().getEntitiesOfClass(SevenLightEntity.class, getBoundingBox().inflate(radius))) {
            if (l.getHealth() < l.getMaxHealth() * below) n++;
        }
        return n;
    }

    private static void harmony(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (SevenLightEntity l : m.level().getEntitiesOfClass(SevenLightEntity.class, m.getBoundingBox().inflate(16))) {
            l.heal(l.getMaxHealth() * 0.12f);
            l.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            m.particles(self.dust(1.1f), l.chest(), 16, 0.5, 0.0);
            m.particles(ParticleTypes.HAPPY_VILLAGER, l.chest(), 8, 0.5, 0.02);
        }
        m.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 0.7f);
    }

    // ------------------------------------------------------------------ Kuthumi: cogitation, love and wisdom

    private static void piercingThought(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        self.hurtAs(t, 26f, ModDamageTypes.MIND_BASED);
        t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), m);
        if (t instanceof Player) {
            SanityComponent sanity = t.getData(ModAttachments.SANITY_COMPONENT);
            sanity.decreaseSanityWithSequenceDifference(0.05f, t, DAMAGE_SEQUENCE, BeyonderData.getSequence(t));
        }
        m.particles(ParticleTypes.ENCHANT, t.getEyePosition(), 30, 0.5, 0.4);
        m.particles(self.dust(1.0f), t.getEyePosition(), 16, 0.3, 0.0);
        m.playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.6f, 0.8f);
    }

    private static void serenity(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (LivingEntity e : m.enemiesNear(m.position(), 9)) {
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1), m);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0), m);
            if (e instanceof Mob mob) mob.setTarget(null);
            m.particles(ParticleTypes.HEART, e.getEyePosition().add(0, 0.4, 0), 3, 0.3, 0.0);
        }
        m.heal(m.getMaxHealth() * 0.06f);
        self.ring(m.position(), 3, 30);
        m.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 1.1f);
    }

    // ------------------------------------------------------------------ Iesus: prayers, ideals and dedication

    private static void judgment(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        self.hurtAs(t, 26f, ModDamageTypes.FAITH);
        t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0), m);
        if (m.level() instanceof ServerLevel server) {
            for (int i = 0; i < 5; i++) {
                server.sendParticles(ParticleTypes.END_ROD, t.getX(), t.getY() + 1 + i * 0.7, t.getZ(), 2, 0.12, 0.2, 0.12, 0.0);
            }
        }
        m.particles(self.dust(1.3f), t.position().add(0, 1, 0), 20, 0.4, 0.0);
        m.playSound(SoundEvents.BELL_BLOCK, 2f, 0.6f);
    }

    private static void litany(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        for (LivingEntity e : m.enemiesNear(m.position(), 7)) {
            self.hurtAs(e, 18f, ModDamageTypes.FAITH);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), m);
        }
        self.ring(m.position(), 3.5, 32);
        self.ring(m.position(), 6.5, 52);
        m.playSound(SoundEvents.BELL_RESONATE, 1.6f, 0.9f);
    }

    private static void answeredPrayer(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        m.heal(m.getMaxHealth() * 0.18f);
        m.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3));
        m.particles(ParticleTypes.END_ROD, self.chest().add(0, 1, 0), 20, 0.5, 0.05);
        m.particles(self.dust(1.2f), self.chest(), 24, 0.6, 0.0);
        m.playSound(SoundEvents.BEACON_ACTIVATE, 1.5f, 1.2f);
    }

    // ------------------------------------------------------------------ Saint Germain: ritual magic, attending and surpassing

    private static void ritualCircle(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        self.strikes.add(new Strike(t.position(), m.tickCount + 30, 3.5, 32f, ModDamageTypes.SPIRITUAL, true));
        m.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.6f, 0.7f);
    }

    private static void bindingRite(BbAnimatedMonster m, LivingEntity t) {
        SevenLightEntity self = (SevenLightEntity) m;
        float before = t.getHealth();
        self.hurtAs(t, 12f, ModDamageTypes.SPIRITUAL);
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 6), m);
        t.setDeltaMovement(0, Math.min(0, t.getDeltaMovement().y), 0);
        t.hurtMarked = true;
        m.heal(Math.max(6f, before - t.getHealth()));
        self.line(self.chest(), t.getEyePosition().add(0, -0.5, 0), self.dust(1.0f), 16);
        self.ring(t.position(), 1.2, 16);
        m.playSound(SoundEvents.CHAIN_PLACE, 2f, 0.5f);
    }

    private void surpass() {
        surpassed = true;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
        if (level() instanceof ServerLevel server) drawCircle(server, position(), 2.5, true);
        particles(ParticleTypes.WITCH, chest(), 40, 0.8, 0.05);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 2f, 0.6f);
    }

    // ------------------------------------------------------------------ persistence, sounds

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("LightHome", NbtUtils.writeBlockPos(home));
        tag.putBoolean("LightSurpassed", surpassed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag, "LightHome").orElse(null);
        surpassed = tag.getBoolean("LightSurpassed");
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    public float getVoicePitch() {
        return 0.8f + random.nextFloat() * 0.1f;
    }
}
