package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.combat.ReflectableShot;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LifeExtractionAbility extends SelectableAbility {
    private static final double SPEED = 1.5;
    private static final int LIFETIME = 25;
    private static final double HIT_RADIUS = 0.9;
    private static final double AREA_RADIUS = 8;
    private static final float ABSORB_FRACTION = 1f;
    private static final float DAMAGE_PER_GEM = 3f;
    private static final DustParticleOptions LIFE = new DustParticleOptions(new Vector3f(0.3f, 0.95f, 0.45f), 1.1f);

    public LifeExtractionAbility(String id) {
        super(id, 2f);
        baseDamage = 7.6f;
        canBeUsedInArtifact = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.life_extraction.absorb",
                "ability.lotmcraft.life_extraction.craft_gem",
                "ability.lotmcraft.life_extraction.absorb_area",
                "ability.lotmcraft.life_extraction.craft_gem_area"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] names = getAllAbilityNames();
        return sequence <= 3 ? names : Arrays.copyOf(names, 2);
    }

    private static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS) || state.is(BlockTags.WOODEN_STAIRS)
                || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.FENCE_GATES);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        boolean absorb = abilityIndex % 2 == 0;
        if (abilityIndex >= 2) {
            if (BeyonderData.getSequence(entity) > 3 && !(entity instanceof Player player && player.isCreative())) return;
            castArea(serverLevel, entity, absorb);
            return;
        }
        float damage = baseDamage;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        Vec3 direction = entity.getLookAngle().normalize();
        Vec3[] position = {entity.getEyePosition().add(direction.scale(0.8))};
        boolean[] done = {false};
        ReflectableShot shot = new ReflectableShot(entity, direction);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1f, 1.4f);
        if (absorb) ParagonVfx.absorb(serverLevel, entity, 40);

        ServerScheduler.scheduleForDuration(0, 1, LIFETIME, () -> {
            if (done[0]) return;
            for (double travelled = 0; travelled < SPEED; travelled += 0.5) {
                Vec3 point = position[0].add(shot.direction().scale(travelled));
                if (shot.tryReflect(serverLevel, point, HIT_RADIUS)) {
                    position[0] = point;
                    return;
                }
                if (!absorb) serverLevel.sendParticles(LIFE, point.x, point.y, point.z, 2, 0.05, 0.05, 0.05, 0);
                BlockPos pos = BlockPos.containing(point);
                BlockState state = serverLevel.getBlockState(pos);
                if (isWood(state)) {
                    if (griefing) serverLevel.destroyBlock(pos, false);
                    else {
                        done[0] = true;
                        return;
                    }
                }
                else if (!state.getCollisionShape(serverLevel, pos).isEmpty()) {
                    done[0] = true;
                    return;
                }
                List<LivingEntity> hits = serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(HIT_RADIUS),
                        other -> other != shot.holder() && other.isAlive() && other.getBoundingBox().inflate(HIT_RADIUS / 2).contains(point)
                                && !(other instanceof Player player && (player.isCreative() || player.isSpectator())) && AbilityUtil.mayTarget(shot.holder(), other));
                if (hits.isEmpty()) continue;
                if (!absorb) ParagonVfx.absorbLife(serverLevel, shot.holder(), List.of(hits.getFirst()));
                drain(serverLevel, shot.holder(), List.of(hits.getFirst()), damage, absorb);
                done[0] = true;
                return;
            }
            position[0] = position[0].add(shot.direction().scale(SPEED));
        }, serverLevel);
    }

    private void castArea(ServerLevel level, LivingEntity entity, boolean absorb) {
        level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 1f, 1.6f);
        List<LivingEntity> targets = AbilityUtil.getNearbyEntities(entity, level, entity.position(), AREA_RADIUS);
        if (absorb) ParagonVfx.absorbLife(level, entity, targets);
        else ParagonVfx.crystalLife(level, entity);
        drain(level, entity, targets, baseDamage, absorb);
    }

    private static void drain(ServerLevel level, LivingEntity entity, List<LivingEntity> targets, float damage, boolean absorb) {
        float total = 0;
        float harvested = 0;
        for (LivingEntity target : targets) {
            float before = target.getHealth();
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.SPIRITUAL, entity), damage);
            float dealt = Math.max(0, before - target.getHealth());
            total += dealt;
            if (target.isDeadOrDying() && (BeyonderData.isBeyonder(target) || SpiritHandler.isSpirit(target))) harvested += Math.max(dealt, target.getMaxHealth());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 10, 0.3, 0.3, 0.3, 0);
        }
        if (absorb) entity.heal(total * ABSORB_FRACTION);
        else if (entity instanceof Player player && harvested > 0) {
            ItemStack gems = new ItemStack(ModItems.SPIRITUALITY_GEM.get(), Math.max(1, Math.round(harvested / DAMAGE_PER_GEM)));
            if (!player.getInventory().add(gems)) player.drop(gems, false);
        }
    }
}
