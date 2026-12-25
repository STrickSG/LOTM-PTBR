package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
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
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class ReturnToEarthAbility extends Ability {
    private static final int BURIAL_TICKS = 20 * 3;
    private static final double AREA_RADIUS = 20;
    private static final float BURY_MAX_HEALTH = 150;

    public ReturnToEarthAbility(String id) {
        super(id, 12);
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 8, 10, 15));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1980f, 1250f, 620f));

        baseDamage = 10;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("mother", 3);
    }

    @Override
    protected float getSpiritualityCost() {
        return 330;
    }

    public static boolean belongsToTheEarth(LivingEntity entity) {
        return entity.getType().is(EntityTypeTags.UNDEAD) || "death".equals(BeyonderData.getPathway(entity));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity aimed = AbilityUtil.getTargetEntity(entity, 25, 2);
        Set<LivingEntity> targets = new HashSet<>();
        if (aimed != null && belongsToTheEarth(aimed)) {
            targets.add(aimed);
        } else {
            for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), AREA_RADIUS)) {
                if (belongsToTheEarth(e)) targets.add(e);
            }
        }
        if (targets.isEmpty()) {
            MotherUtil.warn(entity, "ability.lotmcraft.return_to_earth.no_dead");
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }

        float damage = baseDamage;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.PLAYERS, 1.6f, 0.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 0.5f);
        for (LivingEntity target : targets) bury(serverLevel, entity, target, damage);
    }

    private void bury(ServerLevel level, LivingEntity caster, LivingEntity target, float damage) {
        Vec3 grave = target.position();
        FxHandler.play(level, "return_to_earth", grave.add(0, 0.05, 0), Math.max(1, target.getBbWidth() / 0.6));
        level.playSound(null, target.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.6f, 0.5f);

        List<TendrilEntity> roots = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 2 / 5 + random.nextDouble(-.3, .3);
            Vec3 root = grave.add(Math.cos(angle) * 1.1, 0, Math.sin(angle) * 1.1);
            roots.add(TendrilEntity.spawn(level, TendrilEntity.Kind.VINE, root, target, root, random.nextInt(6, 10),
                    BURIAL_TICKS + 14, 10, (float) random.nextDouble(1.4, 2.0), (float) random.nextDouble(.05, .07)));
        }

        boolean deathBeyonder = BeyonderData.isBeyonder(target);
        boolean buryForGood = !deathBeyonder && target.getMaxHealth() <= BURY_MAX_HEALTH;
        int[] tick = {0};
        TargetLock.hold(caster, target, ServerScheduler.scheduleForDuration(0, 1, BURIAL_TICKS, () -> {
            tick[0]++;
            if (!target.isAlive()) return;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false, false), caster);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 4, false, false, false), caster);
            if (target instanceof Mob mob) mob.getNavigation().stop();
            if (tick[0] % 3 == 0 && sinkable(level, target)) target.teleportTo(target.getX(), target.getY() - 0.06, target.getZ());
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            target.hurtMarked = true;
            if (tick[0] % 10 == 0) {
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.RETURN_TO_EARTH, caster), damage);
                BlockState soil = level.getBlockState(BlockPos.containing(grave).below());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil.isAir() ? Blocks.DIRT.defaultBlockState() : soil),
                        target.getX(), target.getY() + 0.2, target.getZ(), 10, 0.35, 0.1, 0.35, 0.05);
                level.playSound(null, target.blockPosition(), SoundEvents.ROOTED_DIRT_STEP, SoundSource.HOSTILE, 1.2f, 0.6f);
            }
        }, () -> {
            roots.forEach(TendrilEntity::release);
            if (!target.isAlive()) return;
            FxHandler.play(level, "return_to_earth_end", target.position().add(0, 0.05, 0), Math.max(1, target.getBbWidth() / 0.6));
            if (buryForGood) {
                level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.6f, 0.6f);
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.RETURN_TO_EARTH, caster), Float.MAX_VALUE);
            } else {
                target.teleportTo(grave.x, grave.y, grave.z);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 8, 1), caster);
                BeyonderData.addModifierWithTimeLimit(target, "return_to_earth", .8, 20 * 8 * 50);
            }
        }, level, () -> AbilityUtil.getTimeInArea(caster, new Location(grave, level))), () -> {
            roots.forEach(TendrilEntity::release);
            target.teleportTo(target.getX(), Math.max(target.getY(), grave.y), target.getZ());
        });
    }

    private static boolean sinkable(ServerLevel level, LivingEntity target) {
        BlockPos feet = BlockPos.containing(target.getX(), target.getY() - 0.1, target.getZ());
        BlockState below = level.getBlockState(feet);
        return below.isAir() || MotherUtil.isSoil(below) || below.canBeReplaced();
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && entity instanceof Mob mob && mob.getTarget() != null && belongsToTheEarth(mob.getTarget());
    }
}
