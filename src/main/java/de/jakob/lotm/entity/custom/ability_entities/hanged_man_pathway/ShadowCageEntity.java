package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ShadowCageEntity extends Entity {

    public static final double RADIUS = 15;
    private static final int FORM = 20;
    private static final int LIFETIME = FORM + 200;

    private UUID ownerUUID;
    private final Map<UUID, Boolean> sides = new HashMap<>();

    public ShadowCageEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public ShadowCageEntity(EntityType<?> type, Level level, LivingEntity owner) {
        this(type, level);
        ownerUUID = owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount == 1) FxHandler.play(level, "shadow_cage", position(), 1);
        if (tickCount >= LIFETIME) {
            FxHandler.play(level, "shadow_cage_end", position(), 1);
            level.playSound(null, blockPosition(), SoundEvents.SCULK_CATALYST_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
            discard();
            return;
        }
        if (tickCount < FORM) return;
        Vec3 center = position();
        AABB area = new AABB(center, center).inflate(RADIUS + 3);
        for (Entity entity : level.getEntities(this, area, e -> e instanceof LivingEntity || e instanceof Projectile)) {
            if (entity.getUUID().equals(ownerUUID)) continue;
            if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            Vec3 offset = entity.position().add(0, entity.getBbHeight() / 2, 0).subtract(center);
            double dist = offset.length();
            if (dist < 1.0E-3) continue;
            Vec3 normal = offset.scale(1 / dist);
            boolean inside = sides.computeIfAbsent(entity.getUUID(), id -> dist < RADIUS);
            if (inside && dist > RADIUS - 1.2) {
                pushBack(entity, normal.scale(-1));
            } else if (!inside && dist < RADIUS + 1.2) {
                pushBack(entity, normal);
            }
        }
    }

    private static void pushBack(Entity entity, Vec3 direction) {
        Vec3 motion = entity.getDeltaMovement();
        double toward = motion.dot(direction.scale(-1));
        if (toward > 0) motion = motion.add(direction.scale(toward));
        entity.setDeltaMovement(motion.add(direction.scale(0.25)));
        entity.hurtMarked = true;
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
