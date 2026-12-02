package de.jakob.lotm.entity.custom;

import de.jakob.lotm.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class ParasiteAvatarEntity extends PathfinderMob {

    private static final EntityDataAccessor<Optional<UUID>> SKIN_ID =
            SynchedEntityData.defineId(ParasiteAvatarEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> SKIN_NAME =
            SynchedEntityData.defineId(ParasiteAvatarEntity.class, EntityDataSerializers.STRING);

    public ParasiteAvatarEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static ParasiteAvatarEntity imitate(ServerLevel level, Player host) {
        ParasiteAvatarEntity avatar = new ParasiteAvatarEntity(ModEntities.PARASITE_AVATAR.get(), level);
        avatar.entityData.set(SKIN_ID, Optional.of(host.getUUID()));
        String name = host.getGameProfile().getName();
        avatar.entityData.set(SKIN_NAME, name);
        avatar.moveTo(host.getX(), host.getY(), host.getZ(), host.getYRot(), host.getXRot());
        avatar.yHeadRot = host.yHeadRot;
        avatar.yBodyRot = host.yBodyRot;

        AttributeInstance health = avatar.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.max(20.0, host.getMaxHealth()));
        AttributeInstance damage = avatar.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance hostDamage = host.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null && hostDamage != null) damage.setBaseValue(Math.max(3.0, hostDamage.getValue()));
        avatar.setHealth(avatar.getMaxHealth());

        avatar.setCustomName(Component.literal(name));
        avatar.setCustomNameVisible(true);
        return avatar;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN_ID, Optional.empty());
        builder.define(SKIN_NAME, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 0.0);
    }

    @Nullable
    public UUID skinId() {
        return this.entityData.get(SKIN_ID).orElse(null);
    }

    public String skinName() {
        return this.entityData.get(SKIN_NAME);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID id = skinId();
        if (id != null) tag.putUUID("SkinId", id);
        tag.putString("SkinName", skinName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(SKIN_ID, tag.hasUUID("SkinId") ? Optional.of(tag.getUUID("SkinId")) : Optional.empty());
        this.entityData.set(SKIN_NAME, tag.getString("SkinName"));
    }
}
