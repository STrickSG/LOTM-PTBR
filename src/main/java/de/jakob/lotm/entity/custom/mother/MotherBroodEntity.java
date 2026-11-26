package de.jakob.lotm.entity.custom.mother;

import de.jakob.lotm.entity.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class MotherBroodEntity extends Silverfish {
    private static final int LIFETIME = 20 * 60;
    @Nullable
    private UUID host;

    public MotherBroodEntity(EntityType<? extends Silverfish> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static MotherBroodEntity hatch(ServerLevel level, LivingEntity host, float health, float damage) {
        MotherBroodEntity brood = new MotherBroodEntity(ModEntities.MOTHER_BROOD.get(), level);
        brood.host = host.getUUID();
        setBase(brood, Attributes.MAX_HEALTH, health);
        setBase(brood, Attributes.ATTACK_DAMAGE, damage);
        brood.setHealth(health);
        brood.moveTo(host.getX(), host.getY() + 0.3, host.getZ(), host.getYRot(), 0);
        brood.setTarget(host);
        return brood;
    }

    private static void setBase(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.SCALE, 2.6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        LivingEntity hostEntity = host != null && level.getEntity(host) instanceof LivingEntity living ? living : null;
        if (tickCount > LIFETIME || hostEntity == null || !hostEntity.isAlive()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), getX(), getY() + 0.4, getZ(), 30, 0.5, 0.3, 0.5, 0.1);
            discard();
            return;
        }
        if (getTarget() == null || !getTarget().isAlive()) setTarget(hostEntity);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (host != null) tag.putUUID("BroodHost", host);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("BroodHost")) host = tag.getUUID("BroodHost");
    }
}
