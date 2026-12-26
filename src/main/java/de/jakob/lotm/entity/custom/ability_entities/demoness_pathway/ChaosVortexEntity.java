package de.jakob.lotm.entity.custom.ability_entities.demoness_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetLocationEvent;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ChaosVortexEntity extends Entity {

    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(ChaosVortexEntity.class, EntityDataSerializers.INT);

    private int strength = 5;
    private int lifetime = 20 * 5;
    private LivingEntity source = null;
    private double damage = 20;
    private boolean griefing = false;

    private Vec3 direction = null;

    List<BlockPos> affectedBlocks = new ArrayList<>();

    private static final HashMap<LivingEntity, ChaosVortexEntity> activeVortices = new HashMap<>();

    public ChaosVortexEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    public ChaosVortexEntity(Level level, Vec3 pos, int strength, int lifetime) {
        super(ModEntities.CHAOS_VORTEX.get(), level);
        this.strength = strength;
        this.lifetime = lifetime;
        this.entityData.set(LIFETIME, lifetime);
        this.setPos(pos);
    }

    public ChaosVortexEntity(Level level, Vec3 pos, int strength, int lifetime, Vec3 direction, LivingEntity source, double damage, boolean griefing) {
        this(level, pos, strength, lifetime);
        this.direction = direction;
        this.source = source;
        this.damage = damage;
        this.griefing = griefing;
        setPos(pos);

        if(direction != null) {
            double dx = direction.x;
            double dy = direction.y;
            double dz = direction.z;

            double horizontalDist = Math.sqrt(dx * dx + dz * dz);

            float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
            float pitch = (float) (Math.toDegrees(-Math.atan2(dy, horizontalDist)));

            setYRot(yaw);
            setXRot(pitch);
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();

        if((level() instanceof ServerLevel)) {
            if (source != null) {
                activeVortices.entrySet().removeIf(entry -> entry.getKey().isRemoved() || entry.getValue().isRemoved());
                activeVortices.put(source, this);
            }

            Vec3 dir = direction != null ? direction : getViewVector(1.0F);
            affectedBlocks = AbilityUtil.getBlocksInCone(level(), position(), dir.normalize().scale(65), 8, 50, false);
        }

    }

    @Override
    public void tick() {
        super.tick();

        if(!(level() instanceof ServerLevel serverLevel)) return;

        if (lifetime > 0 && tickCount > lifetime) {
            this.discard();
            return;
        }

        if(tickCount % 10 == 0) {
             level().playSound(null, BlockPos.containing(position()), SoundEvents.WITHER_HURT, source != null ? source.getSoundSource() : getSoundSource(), 1, 1);
             level().playSound(null, BlockPos.containing(position()), SoundEvents.ENDER_DRAGON_FLAP, source != null ? source.getSoundSource() : getSoundSource(), 1, 1);
        }

        for(Entity entity : AbilityUtil.getAllNearbyEntities(source, serverLevel, position(), 60)) {
            float distance = (float) position().distanceTo(entity.position());
            Vec3 directionToVortex = position().subtract(entity.position()).normalize().scale(strength / distance);
            Vec3 deltaMovement = entity.getDeltaMovement().add(directionToVortex);
            if(deltaMovement.length() > .5) {
                deltaMovement = deltaMovement.normalize().scale(.5);
            }

            if(distance < 1) {
                deltaMovement = deltaMovement.normalize().scale(.1);
            }

            entity.setDeltaMovement(deltaMovement);
            entity.hurtMarked = true;
        }

        AbilityUtil.damageNearbyEntities(serverLevel, source, 17, damage, position(), true, false, false, 10);

        corruptBlocks();
    }

    private void corruptBlocks() {
        if(!griefing) {
            return;
        }

        int[] indices = new int[affectedBlocks.size() / 100];
        for(int i = 0; i < indices.length; i++) {
            indices[i] = (int) (Math.random() * affectedBlocks.size());
        }

        BlockState corruptedState = switch(random.nextInt(3)) {
            case 1 -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case 2 -> ModBlocks.SOLID_VOID.get().defaultBlockState();
            default -> Blocks.OBSIDIAN.defaultBlockState();
        };

        for(int index : indices) {
            if(index >= affectedBlocks.size()) continue;
            BlockPos pos = affectedBlocks.get(index);
            level().setBlockAndUpdate(pos, corruptedState);
            affectedBlocks.remove(pos);
        }

    }

    @SubscribeEvent
    public static void onAbilityTargetLocation(TargetLocationEvent event) {
        for(Map.Entry<LivingEntity, ChaosVortexEntity> entry : activeVortices.entrySet()) {
            LivingEntity vortexOwner = entry.getKey();
            ChaosVortexEntity vortex = entry.getValue();
            LivingEntity source = event.getSourceEntity();

            if (vortex == null || vortex.isRemoved() || vortexOwner == null || vortexOwner.isRemoved()) {
                continue;
            }

            if(!AbilityUtil.mayTarget(source, vortexOwner) || !AbilityUtil.mayTarget(vortexOwner, source)) {
                continue;
            }

            Vec3 previousTarget = event.getTargetLocation();

            if(previousTarget.distanceToSqr(vortex.position()) >= 50 * 50) {
                continue;
            }

            event.setTargetLocation(vortex.position());
        }
    }

    @SubscribeEvent
    public static void onAbilityTargetLocation(TargetEntityEvent event) {
        for(Map.Entry<LivingEntity, ChaosVortexEntity> entry : activeVortices.entrySet()) {
            LivingEntity vortexOwner = entry.getKey();
            ChaosVortexEntity vortex = entry.getValue();
            LivingEntity source = event.getSourceEntity();

            if (vortex == null || vortex.isRemoved() || vortexOwner == null || vortexOwner.isRemoved()) {
                continue;
            }

            if(!AbilityUtil.mayTarget(source, vortexOwner) || !AbilityUtil.mayTarget(vortexOwner, source)) {
                continue;
            }

            LivingEntity target = event.getTargetEntity();
            if(target == null || target.isRemoved()) {
                continue;
            }
            Vec3 previousTarget = event.getTargetEntity().position();

            if(previousTarget.distanceToSqr(vortex.position()) >= 50 * 50) {
                continue;
            }

            event.setTargetEntity(null);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFETIME, 20 * 5);
    }

    public int getLifetime() {
        return entityData.get(LIFETIME);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(20);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {

    }
}