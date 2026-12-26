package de.jakob.lotm.entity.custom.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MotherGolemEntity extends IronGolem {

    public enum Variant {
        COBBLESTONE(200, 20, 0, 0.25, Items.COBBLESTONE),
        MUD(225, 18, 2, 0.23, Items.MUD),
        STEEL(410, 26, 10, 0.25, Items.IRON_INGOT),
        MAGMA(375, 26, 4, 0.26, Items.MAGMA_BLOCK),
        ORE(560, 30, 14, 0.22, Items.RAW_IRON),
        VERDANT(375, 22, 4, 0.27, Items.MOSS_BLOCK);

        public final double health, damage, armor, speed;
        public final Item repairItem;

        Variant(double health, double damage, double armor, double speed, Item repairItem) {
            this.health = health;
            this.damage = damage;
            this.armor = armor;
            this.speed = speed;
            this.repairItem = repairItem;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public BlockState boulder() {
            return switch (this) {
                case COBBLESTONE -> Blocks.COBBLESTONE.defaultBlockState();
                case MUD -> Blocks.PACKED_MUD.defaultBlockState();
                case STEEL -> Blocks.IRON_BLOCK.defaultBlockState();
                case MAGMA -> Blocks.MAGMA_BLOCK.defaultBlockState();
                case ORE -> Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState();
                case VERDANT -> Blocks.MOSS_BLOCK.defaultBlockState();
            };
        }

        public static Variant byId(int id) {
            return values()[Math.max(0, Math.min(values().length - 1, id))];
        }
    }

    private static final double[] TIER_HEALTH = {1.0, 1.6, 2.0};
    private static final double[] TIER_DAMAGE = {1.0, 1.5, 1.8};
    private static final double[] TIER_ARMOR = {0, 6, 8};
    private static final double[] TIER_SPEED = {0, 0.03, 0.04};
    private static final double[] TIER_SCALE = {1.0, 1.12, 1.25};

    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(MotherGolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(MotherGolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ADVANCED = SynchedEntityData.defineId(MotherGolemEntity.class, EntityDataSerializers.BOOLEAN);

    private static final ResourceLocation STATS_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_golem_stats");

    public MotherGolemEntity(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static MotherGolemEntity create(ServerLevel level, Variant variant, int tier, boolean advanced) {
        MotherGolemEntity golem = new MotherGolemEntity(ModEntities.MOTHER_GOLEM.get(), level);
        golem.entityData.set(VARIANT, variant.ordinal());
        golem.entityData.set(TIER, Math.max(0, Math.min(2, tier)));
        golem.entityData.set(ADVANCED, advanced);
        golem.applyStats();
        golem.setHealth(golem.getMaxHealth());
        return golem;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes()
                .add(Attributes.ARMOR, 0)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
        builder.define(TIER, 0);
        builder.define(ADVANCED, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(VARIANT));
    }

    public int getTier() {
        return entityData.get(TIER);
    }

    public boolean isAdvanced() {
        return entityData.get(ADVANCED);
    }

    private void applyStats() {
        Variant v = getVariant();
        int tier = getTier();
        setBase(Attributes.MAX_HEALTH, v.health * TIER_HEALTH[tier]);
        setBase(Attributes.ATTACK_DAMAGE, v.damage * TIER_DAMAGE[tier]);
        setBase(Attributes.ARMOR, v.armor + TIER_ARMOR[tier]);
        setBase(Attributes.MOVEMENT_SPEED, v.speed + TIER_SPEED[tier]);
        setBase(Attributes.SCALE, TIER_SCALE[tier]);
        AttributeInstance toughness = getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null) {
            toughness.removeModifier(STATS_ID);
            if (tier > 0) toughness.addPermanentModifier(new AttributeModifier(STATS_ID, 4 * tier, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new GolemPowersGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(3, new MoveTowardsTargetGoal(this, 0.9, 32.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public boolean canAttackType(@NotNull EntityType<?> type) {
        return true;
    }

    @Override
    public boolean fireImmune() {
        return getVariant() == Variant.MAGMA || super.fireImmune();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (getVariant() == Variant.MAGMA && random.nextInt(6) == 0)
                level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
            if (getTier() > 0 && random.nextInt(14) == 0)
                level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.02, 0);
            return;
        }
        if (getVariant() == Variant.VERDANT && tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(2f);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            switch (getVariant()) {
                case MUD -> living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                case MAGMA -> living.igniteForSeconds(4);
                case VERDANT -> {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4), this);
                    living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
                }
                case ORE -> living.setDeltaMovement(living.getDeltaMovement().add(getLookAngle().scale(0.8)).add(0, 0.2, 0));
                default -> {
                }
            }
        }
        return hit;
    }

    @Override
    protected @NotNull InteractionResult mobInteract(Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(getVariant().repairItem) || getHealth() >= getMaxHealth()) return InteractionResult.PASS;
        heal(getMaxHealth() * 0.15f);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        playSound(SoundEvents.IRON_GOLEM_REPAIR, 1f, 0.8f + random.nextFloat() * 0.3f);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return switch (getVariant()) {
            case COBBLESTONE, ORE -> SoundEvents.STONE_BREAK;
            case MUD -> SoundEvents.MUD_BREAK;
            case VERDANT -> SoundEvents.MOSS_BREAK;
            default -> super.getHurtSound(source);
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (getVariant()) {
            case COBBLESTONE, ORE -> SoundEvents.DEEPSLATE_BREAK;
            case MUD -> SoundEvents.PACKED_MUD_BREAK;
            case VERDANT -> SoundEvents.AZALEA_LEAVES_BREAK;
            default -> super.getDeathSound();
        };
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getVariant().boulder()), getX(), getY() + 1.2, getZ(), 60, 0.6, 0.9, 0.6, 0.15);
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MotherVariant", entityData.get(VARIANT));
        tag.putInt("MotherTier", getTier());
        tag.putBoolean("MotherAdvanced", isAdvanced());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("MotherVariant"));
        entityData.set(TIER, tag.getInt("MotherTier"));
        entityData.set(ADVANCED, tag.getBoolean("MotherAdvanced"));
        applyStats();
    }

    @Nullable
    private LivingEntity controller() {
        UUID id = SubordinateUtils.getControllerUUID(this);
        return id != null && level() instanceof ServerLevel level && level.getEntity(id) instanceof LivingEntity living ? living : null;
    }

    public boolean isFoe(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) return false;
        UUID controllerId = SubordinateUtils.getControllerUUID(this);
        return controllerId == null || !SubordinateUtils.isFriendly(controllerId, controller(), entity);
    }

    private float attack() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    void slam() {
        if (!(level() instanceof ServerLevel level)) return;
        level.broadcastEntityEvent(this, (byte) 4);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2f, 0.6f);
        ServerScheduler.scheduleDelayed(7, () -> {
            if (!isAlive()) return;
            Vec3 feet = position();
            FxHandler.play(level, "golem_slam", feet.add(0, 0.05, 0), getScale());
            level.playSound(null, blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.6f, 0.7f);
            BlockState ground = level.getBlockState(blockPosition().below());
            if (!ground.isAir())
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), feet.x, feet.y + 0.2, feet.z, 70, 2.2, 0.15, 2.2, 0.25);
            double radius = 4.5 * getScale();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 2, radius))) {
                if (!isFoe(e) || e.distanceToSqr(this) > radius * radius) continue;
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, this), attack() * 0.7f);
                double resist = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                Vec3 push = e.position().subtract(feet).normalize().scale(0.6 * resist);
                e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.65 * resist, push.z));
                e.hurtMarked = true;
            }
        }, level, () -> AbilityUtil.getTimeInArea(this, new Location(position(), level)));
    }

    void hurlBoulder(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) return;
        level.broadcastEntityEvent(this, (byte) 4);
        Vec3 from = position().add(0, getBbHeight() + 0.4, 0);
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        GolemBoulderEntity boulder = new GolemBoulderEntity(level, this, getVariant().boulder(), attack() * 0.8f);
        boulder.setPos(from);
        boulder.aimAt(to);
        level.addFreshEntity(boulder);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1f, 0.5f);
        level.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.4f, 0.6f);
    }

    void mire(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) return;
        Vec3 center = target.position();
        FxHandler.play(level, "golem_swamp", center.add(0, 0.05, 0), 1);
        level.playSound(null, target.blockPosition(), SoundEvents.MUD_BREAK, SoundSource.HOSTILE, 1.6f, 0.5f);
        BlockParticleOption mud = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
        ServerScheduler.scheduleForDuration(0, 5, 100, () -> {
            level.sendParticles(mud, center.x, center.y + 0.1, center.z, 14, 2.2, 0.05, 2.2, 0.02);
            List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(3.5, 1.5, 3.5));
            for (LivingEntity e : caught) {
                if (!isFoe(e)) continue;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false, true), this);
                e.addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 250, false, false, false), this);
                if (e.onGround()) e.setDeltaMovement(e.getDeltaMovement().multiply(0.3, 1, 0.3));
                e.hurtMarked = true;
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(this, new Location(center, level)));
    }

    static final class GolemPowersGoal extends Goal {
        private final MotherGolemEntity golem;
        private int slamCooldown = 40, throwCooldown = 30, mireCooldown = 120;

        GolemPowersGoal(MotherGolemEntity golem) {
            this.golem = golem;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return golem.isAdvanced() && golem.getTarget() != null && golem.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = golem.getTarget();
            if (target == null) return;
            slamCooldown--;
            throwCooldown--;
            mireCooldown--;
            double dist = golem.distanceTo(target);
            if (slamCooldown <= 0 && dist < 4.0 * golem.getScale()) {
                golem.slam();
                slamCooldown = 120 + golem.random.nextInt(50);
            } else if (throwCooldown <= 0 && dist > 6 && dist < 24 && golem.hasLineOfSight(target)) {
                golem.hurlBoulder(target);
                throwCooldown = 90 + golem.random.nextInt(50);
            } else if (mireCooldown <= 0 && dist < 14 && target.onGround()) {
                golem.mire(target);
                mireCooldown = 300 + golem.random.nextInt(100);
            }
        }
    }
}
