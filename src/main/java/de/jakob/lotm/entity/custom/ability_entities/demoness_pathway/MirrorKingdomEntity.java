package de.jakob.lotm.entity.custom.ability_entities.demoness_pathway;

import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.PetrifyStacks;
import de.jakob.lotm.beyonders.abilities.demoness.passives.CharmAuthorityAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MirrorKingdomEntity extends Entity {

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(MirrorKingdomEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(MirrorKingdomEntity.class, EntityDataSerializers.INT);
    private static final Set<MirrorKingdomEntity> ACTIVE = ConcurrentHashMap.newKeySet();

    private UUID owner;
    private boolean griefing;
    private int nextCatastrophe = 120;
    private final Map<UUID, Long> gazed = new ConcurrentHashMap<>();

    public MirrorKingdomEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public MirrorKingdomEntity(Level level, LivingEntity owner, Vec3 pos, float radius, int lifetime, boolean griefing) {
        this(ModEntities.MIRROR_KINGDOM.get(), level);
        this.owner = owner.getUUID();
        this.griefing = griefing;
        setPos(pos);
        entityData.set(RADIUS, radius);
        entityData.set(LIFETIME, lifetime);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(RADIUS, 48f);
        builder.define(LIFETIME, 20 * 60);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int lifetime() {
        return entityData.get(LIFETIME);
    }

    public static boolean covers(Level level, BlockPos pos) {
        if (ACTIVE.isEmpty()) return false;
        for (MirrorKingdomEntity kingdom : ACTIVE) {
            if (kingdom.level() == level && !kingdom.isRemoved() && kingdom.position().distanceToSqr(Vec3.atCenterOf(pos)) <= kingdom.radius() * kingdom.radius()) return true;
        }
        return false;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) ACTIVE.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        ACTIVE.remove(this);
    }

    @Nullable
    private LivingEntity owner(ServerLevel level) {
        return owner != null && level.getEntity(owner) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount >= lifetime()) {
            level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 4f, 0.4f);
            discard();
            return;
        }
        LivingEntity owner = owner(level);
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        float radius = radius();
        List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius + 4),
                e -> e != owner && e.isAlive() && e.position().distanceTo(position()) <= radius + 4);

        for (LivingEntity creature : inside) {
            double distance = creature.position().distanceTo(position());
            if (distance > radius - 2 && distance <= radius + 4 && CharmStacks.stacks(creature) > 2) {
                Vec3 back = position().subtract(creature.position()).normalize().scale(0.6);
                creature.setDeltaMovement(back.x, 0.15, back.z);
                creature.hurtMarked = true;
                if (tickCount % 20 == 0) DemonessUtil.msg(creature, "ability.lotmcraft.mirror_kingdom.cannot_leave");
            }
            if (distance > radius) continue;
            if (CharmAuthorityAbility.isLookingAt(creature, owner)) {
                Long last = gazed.get(creature.getUUID());
                if (last == null || tickCount - last >= 20) {
                    gazed.put(creature.getUUID(), (long) tickCount);
                    PetrifyStacks.add(owner, creature, 0, 1f);
                }
            }
            if (tickCount % 20 == 0 && !AllyUtil.areAllies(owner, creature) && !DemonessUtil.isFemaleEligible(creature)) {
                creature.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, owner), Math.max(2f, creature.getMaxHealth() * 0.06f));
                creature.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false, false));
            }
        }

        if (--nextCatastrophe <= 0) {
            nextCatastrophe = 160 + random.nextInt(160);
            List<LivingEntity> victims = inside.stream().filter(e -> e.position().distanceTo(position()) <= radius && !AllyUtil.areAllies(owner, e)).toList();
            if (!victims.isEmpty()) {
                Catastrophe.unleash(level, victims.get(random.nextInt(victims.size())), owner, BeyonderData.getSequence(owner), griefing);
            }
        }
        if (tickCount % 40 == 0) level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 2f, 0.5f + random.nextFloat() * 0.2f);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
