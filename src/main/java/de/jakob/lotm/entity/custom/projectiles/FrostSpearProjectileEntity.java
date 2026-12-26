package de.jakob.lotm.entity.custom.projectiles;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.Frostbite;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FrostSpearProjectileEntity extends AbstractArrow {

    private final Level level;
    private LivingEntity owner;
    private final double damage;
    private final boolean griefing;
    private boolean spikes;

    public FrostSpearProjectileEntity spiked() {
        this.spikes = true;
        return this;
    }
    private boolean isDiscarded = false;

    private int ticks = 0;
    private int petrifiedTicks = 0;

    public FrostSpearProjectileEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
        this.level = level;
        this.owner = null;
        this.damage = 0;
        this.griefing = false;
        init();
    }

    public FrostSpearProjectileEntity(Level level, LivingEntity owner, double damage, boolean griefing) {
        super(ModEntities.FROST_SPEAR.get(), level);
        this.level = level;
        this.owner = owner;
        this.damage = damage;
        this.griefing = griefing;
        this.setOwner(owner);
        init();
    }

    private void init() {
        this.setNoGravity(true);
    }

    @Override
    public void setOwner(@Nullable Entity entity) {
        super.setOwner(entity);
        if (entity instanceof LivingEntity living) {
            this.owner = living;
        }
    }

    @Override
    public void tick() {
        if(isDiscarded) return;
        // Petrification Logic -- run before super.tick() to stop movement completely
        if(getTags().contains("petrified")) {
            petrifiedTicks++;
            if(petrifiedTicks >= 20 * 5) {
                this.remove();
            }
            return;
        }

        super.tick();
        if(level.isClientSide)
            return;

        ticks++;
        if(ticks > 20 * 20) {
            this.onHitBlock(new BlockHitResult(this.position(), this.getDirection(), BlockPos.containing(this.position()), false));
            return;
        }

        if(level.getBlockState(BlockPos.containing(position())).is(Blocks.WATER) || level.getBlockState(BlockPos.containing(position())).is(Blocks.LAVA)) {
            onHitBlock(new BlockHitResult(this.position(), this.getDirection(), BlockPos.containing(this.position()), false));
        }

        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.SNOWFLAKE, position(), random.nextInt(1, 4), .33, .045);
    }

    private void remove() {
        this.isDiscarded = true;
        ServerScheduler.scheduleDelayed(6, this::discard);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if(isDiscarded) return;
        this.remove();
        if(!(result.getEntity() instanceof LivingEntity target))
            return;

        if(owner != null) target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, owner), (float) damage);
        else              target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER), (float) damage);
        if(!level.isClientSide) {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().freeze(), (float) damage * 0.5f);
            Frostbite.add(target, 2);
            blast(result.getLocation(), target);
        }
        if(!level.isClientSide && owner != null)
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, position(), owner, null, new String[]{"freezing"}, 2, 10));
    }

    private void raiseSpike(ServerLevel serverLevel, BlockPos base) {
        List<BlockPos> placed = new java.util.ArrayList<>();
        int height = 2 + serverLevel.random.nextInt(3);
        for(int i = 0; i < height; i++) {
            BlockPos pos = base.above(i);
            if(!serverLevel.getBlockState(pos).canBeReplaced()) break;
            serverLevel.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
            placed.add(pos);
        }
        for(LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(base).inflate(0.6, height, 0.6), living -> living != owner)) {
            victim.hurt(serverLevel.damageSources().freeze(), (float) damage * 0.5f);
            Frostbite.add(victim, 1);
        }
        ServerScheduler.scheduleDelayed(20 * 30, () -> {
            for(BlockPos pos : placed) {
                if(serverLevel.getBlockState(pos).is(Blocks.PACKED_ICE)) serverLevel.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        });
    }

    private void blast(Vec3 center, LivingEntity direct) {
        if(!(level instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 40, 1.2, 0.6, 1.2, 0.05);
        serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.7f);
        List<LivingEntity> victims = owner != null
                ? AbilityUtil.getNearbyEntities(owner, serverLevel, center, 3)
                : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(3));
        for(LivingEntity victim : victims) {
            if(victim == direct) continue;
            victim.invulnerableTime = 0;
            victim.hurt(serverLevel.damageSources().freeze(), (float) damage * 0.4f);
            Frostbite.add(victim, 1);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if(isDiscarded) return;
        this.remove();

        if(griefing)
            this.level.setBlockAndUpdate(result.getBlockPos(), Blocks.PACKED_ICE.defaultBlockState());
        if(!level.isClientSide)
            blast(result.getLocation(), null);
        if(spikes && level instanceof ServerLevel serverLevel)
            raiseSpike(serverLevel, result.getBlockPos().relative(result.getDirection()));
        if(!level.isClientSide && owner != null)
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, result.getLocation(), owner, null, new String[]{"freezing"}, 2, 10));
    }



    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.FOOL_Card.get());
    }

    @Override
    protected boolean tryPickup(Player player) {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
