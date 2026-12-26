package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class NatureSpellsAbility extends SelectableAbility {
    private static final double SWAMP_RADIUS = 20;
    private static final int WRATH_TICKS = 20 * 5;
    private final HashSet<UUID> castingSwamp = new HashSet<>();
    private final HashSet<UUID> affectedByNatureWrath = new HashSet<>();

    public NatureSpellsAbility(String id) {
        super(id, 3);
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3500f, 1330f, 670f, 330f, 260f, 130f));

        baseDamage = 9.1f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 130;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.nature_spells.swamp",
                "ability.lotmcraft.nature_spells.child_of_oak",
                "ability.lotmcraft.nature_spells.natures_wrath"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> swamp(serverLevel, entity);
            case 1 -> {
                ChildOfOakAbility oak = ChildOfOakAbility.get();
                if (oak != null) oak.toggle(serverLevel, entity);
            }
            case 2 -> naturesWrath(serverLevel, entity);
        }
    }

    private void swamp(ServerLevel level, LivingEntity entity) {
        UUID uuid = entity.getUUID();
        if (castingSwamp.contains(uuid)) return;
        castingSwamp.add(uuid);

        Vec3 center = entity.position();
        int duration = 20 * 5;
        FxHandler.play(level, "nature_swamp", center.add(0, 0.06, 0), SWAMP_RADIUS / 10);
        level.playSound(null, entity.blockPosition(), SoundEvents.MUD_BREAK, SoundSource.PLAYERS, 2f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 1.6f, 0.5f);

        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 5, duration, () -> {
            tick[0]++;
            if (tick[0] % 4 == 0) level.playSound(null, BlockPos.containing(center), SoundEvents.MUD_STEP, SoundSource.PLAYERS, 1.4f, 0.5f);
            for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, level, center, SWAMP_RADIUS)) {
                BlockState state = level.getBlockState(BlockPos.containing(e.getX(), e.getY() + 0.75, e.getZ()));
                if (state.isAir()) e.setDeltaMovement(e.getDeltaMovement().x * 0.5, -0.1, e.getDeltaMovement().z * 0.5);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 250, false, false, false));
                e.hurtMarked = true;
            }
        }, () -> castingSwamp.remove(uuid), level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));
    }

    private void naturesWrath(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        if (target == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.nature_spells.natures_wrath.no_target");
            return;
        }
        if (!affectedByNatureWrath.add(target.getUUID())) {
            MotherUtil.warn(entity, "ability.lotmcraft.nature_spells.natures_wrath.already_affected");
            return;
        }

        float damage = baseDamage;
        UUID wrathFx = FxHandler.playAtFeet(level, "natures_wrath", target, Math.max(1, target.getBbWidth() / 0.6));
        level.playSound(null, target.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.8f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1.6f, 0.6f);

        List<TendrilEntity> vines = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + random.nextDouble(-.4, .4);
            Vec3 root = groundBelow(level, target.position().add(Math.cos(angle) * 1.6, 1, Math.sin(angle) * 1.6));
            vines.add(TendrilEntity.spawn(level, TendrilEntity.Kind.VINE, root, target, root, random.nextInt(8, 14), WRATH_TICKS + 10, 10,
                    (float) random.nextDouble(1.0, 1.6), (float) random.nextDouble(.06, .085)));
        }

        int[] tick = {0};
        TargetLock.hold(entity, target, ServerScheduler.scheduleForDuration(0, 2, WRATH_TICKS, () -> {
            tick[0]++;
            if (!target.isAlive()) return;
            if (random.nextInt(8) == 0) {
                BlockPos pos = BlockPos.containing(target.position().add(0, .75, 0));
                if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                    target.teleportTo(target.getX(), target.getY() - .25, target.getZ());
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false, false), entity);
            }
            if (tick[0] % 6 == 0) lash(level, entity, target, damage);
        }, () -> {
            affectedByNatureWrath.remove(target.getUUID());
            FxHandler.cancelOnEntity(level, wrathFx);
            vines.forEach(TendrilEntity::release);
        }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(target.position(), level))));
    }

    private void lash(ServerLevel level, LivingEntity caster, LivingEntity target, float damage) {
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = random.nextDouble(2, 3.5);
        Vec3 root = groundBelow(level, target.position().add(Math.cos(angle) * distance, 1, Math.sin(angle) * distance));
        Vec3 hit = target.position().add(0, target.getBbHeight() * .6, 0);
        int reach = 4;
        TendrilEntity.spawn(level, TendrilEntity.Kind.VINE, root, null, hit, reach, reach + 10, 6, 0, .1f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(root).below())),
                root.x, root.y + .1, root.z, 8, .25, .05, .25, .05);
        TargetLock.drop(caster, target, ServerScheduler.scheduleDelayed(reach, () -> {
            if (!target.isAlive()) return;
            FxHandler.play(level, "plant_lash", hit, 1);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1f, .6f);
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.NATURE_WRATH, caster), damage);
        }, level, () -> AbilityUtil.getTimeInArea(caster, new Location(hit, level))));
    }

    private static Vec3 groundBelow(Level level, Vec3 pos) {
        BlockPos.MutableBlockPos cursor = BlockPos.containing(pos).mutable();
        for (int i = 0; i < 6; i++) {
            BlockPos below = cursor.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty())
                return new Vec3(pos.x, cursor.getY(), pos.z);
            cursor.move(0, -1, 0);
        }
        return pos.subtract(0, 1.5, 0);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 16)) return -1;
        ChildOfOakAbility oak = ChildOfOakAbility.get();
        if (oak != null && !oak.isActiveForEntity(entity)) return npcPick(entity, 0, 1, 2);
        return npcPick(entity, 0, 2);
    }
}
