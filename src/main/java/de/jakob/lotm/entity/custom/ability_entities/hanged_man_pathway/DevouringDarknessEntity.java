package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.dimension.forsaken_land.ForsakenDarkness;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class DevouringDarknessEntity extends Entity {

    public static final double MAX_RADIUS = 64;
    private static final int GROWTH = 100;
    private static final int LIFETIME = 20 * 40;
    private static final float DEPRAVITY_PER_SECOND = 8f;

    @Nullable
    private UUID ownerUUID;

    public DevouringDarknessEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public DevouringDarknessEntity(EntityType<?> type, Level level, LivingEntity owner) {
        this(type, level);
        ownerUUID = owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Nullable
    private LivingEntity owner(ServerLevel level) {
        return ownerUUID != null && level.getEntity(ownerUUID) instanceof LivingEntity living ? living : null;
    }

    public double radius() {
        return MAX_RADIUS * Math.min(1.0, tickCount / (double) GROWTH);
    }

    private boolean protectedFrom(LivingEntity owner, LivingEntity entity) {
        if (entity == owner || ForsakenDarkness.isLit(entity)) return true;
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) return true;
        if (HangedManUtil.PATHWAY.equals(BeyonderData.getPathway(entity)) || (BeyonderData.isBeyonder(entity) && BeyonderData.getSequence(entity) == 0)) return true;
        return owner != null && (HangedManUtil.isFollower(owner, entity) || !AbilityUtil.mayTarget(owner, entity));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount == 1) {
            FxHandler.play(level, "devouring_darkness", position(), 1);
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 4f, 0.4f);
            level.playSound(null, blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 4f, 0.5f);
        }
        if (tickCount > LIFETIME) {
            discard();
            return;
        }
        if (tickCount % 20 != 0) return;
        LivingEntity owner = owner(level);
        double radius = radius();
        AABB area = new AABB(position(), position()).inflate(radius, 16, radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            double dx = victim.getX() - getX(), dz = victim.getZ() - getZ();
            if (dx * dx + dz * dz > radius * radius || protectedFrom(owner, victim)) continue;
            HangedManUtil.addDepravity(level, victim, DEPRAVITY_PER_SECOND);
            if (victim instanceof Player) {
                victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            } else if (victim instanceof Mob mob && HangedManUtil.depravity(mob) >= 100f && HangedManUtil.canDegenerate(mob)) {
                HangedManUtil.degenerateInto(level, mob, owner);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
