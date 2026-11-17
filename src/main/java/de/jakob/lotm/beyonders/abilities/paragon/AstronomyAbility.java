package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.MeteorEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.BlackHoleEntity;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public class AstronomyAbility extends SelectableAbility {
    private static final int RANGE = 40;
    private static final double SOLAR_RADIUS = 8;
    private static final double BLESSING_RADIUS = 12;
    private static final double BLACK_HOLE_RADIUS = 14;
    private static final int BLACK_HOLE_TICKS = 20 * 8;
    private static final float BLACK_HOLE_MODEL_RADIUS = 1.4f;
    private static final float NIGHT_BONUS = 1.5f;
    private static final float DAY_BONUS = 1.5f;
    private static final float CURSE_SANITY = 0.2f;
    private static final DustParticleOptions STARLIGHT = new DustParticleOptions(new Vector3f(0.55f, 0.6f, 1f), 1.2f);
    private static final DustParticleOptions CURSE = new DustParticleOptions(new Vector3f(0.5f, 0.1f, 0.6f), 1.3f);

    public AstronomyAbility(String id) {
        super(id, 6f, "explosion");
        canBeCopied = true;
        baseDamage = 6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 400;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.astronomy.meteor_shower",
                "ability.lotmcraft.astronomy.solar_storm",
                "ability.lotmcraft.astronomy.star_of_curses",
                "ability.lotmcraft.astronomy.blessing_of_the_stars",
                "ability.lotmcraft.astronomy.black_hole"
        };
    }

    private static boolean night(Level level) {
        return !level.isDay();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> meteorShower(serverLevel, entity);
            case 1 -> solarStorm(serverLevel, entity);
            case 2 -> starOfCurses(serverLevel, entity);
            case 3 -> blessingOfTheStars(serverLevel, entity);
            case 4 -> blackHole(serverLevel, entity);
        }
    }

    private void meteorShower(ServerLevel level, LivingEntity entity) {
        Vec3 target = AbilityUtil.getTargetLocation(entity, RANGE + 20, 3);
        float damage = baseDamage * 4 * (night(level) ? NIGHT_BONUS : 1f);
        MeteorEntity meteor = new MeteorEntity(level, 2.5f, damage, 3, entity, BeyonderData.isGriefingEnabled(entity), 8, 10);
        meteor.setPosition(target);
        level.addFreshEntity(meteor);
    }

    private void solarStorm(ServerLevel level, LivingEntity entity) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, RANGE, 3);
        float damage = baseDamage * 1.5f * (night(level) ? 1f : DAY_BONUS);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 1, center.z, 2, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1, center.z, 120, SOLAR_RADIUS * 0.5, 2, SOLAR_RADIUS * 0.5, 0.4);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 2, center.z, 60, SOLAR_RADIUS * 0.5, 1.5, SOLAR_RADIUS * 0.5, 0.05);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 3f, 1.6f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2f, 1.4f);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, SOLAR_RADIUS)) {
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, entity), damage);
        }
    }

    private void starOfCurses(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, RANGE, 2);
        if (target == null) {
            if (entity instanceof Player) AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.astronomy.no_target").withColor(0xFFF58E40));
            return;
        }
        Vec3 from = entity.getEyePosition();
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        Vec3 step = to.subtract(from).normalize().scale(0.5);
        Vec3 point = from;
        for (double travelled = 0; travelled < from.distanceTo(to); travelled += 0.5) {
            level.sendParticles(CURSE, point.x, point.y, point.z, 1, 0.02, 0.02, 0.02, 0);
            point = point.add(step);
        }
        level.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 20, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, 0.5f);
        target.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(CURSE_SANITY, target);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2));
        if (night(level)) target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 80, 0));
    }

    private void blessingOfTheStars(ServerLevel level, LivingEntity entity) {
        boolean night = night(level);
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(BLESSING_RADIUS),
                other -> other == entity || AllyUtil.areAllies(entity, other))) {
            ally.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 30, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 30, 1));
            if (night) ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 30, 1));
            level.sendParticles(STARLIGHT, ally.getX(), ally.getY() + 1, ally.getZ(), 25, 0.4, 0.8, 0.4, 0);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2f, 1.4f);
    }

    private void blackHole(ServerLevel level, LivingEntity entity) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, RANGE, 3).add(0, 3, 0);
        boolean night = night(level);
        float damage = night ? baseDamage * 0.25f : 0f;
        BlackHoleEntity blackHole = new BlackHoleEntity(ModEntities.BLACK_HOLE.get(), level, center.x, center.y, center.z,
                BLACK_HOLE_MODEL_RADIUS, damage, false, entity);
        level.addFreshEntity(blackHole);
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 1, BLACK_HOLE_TICKS, () -> {
            tick[0]++;
            if (tick[0] % 20 != 0) return;
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, BLACK_HOLE_RADIUS)) {
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            }
        }, blackHole::discard, level);
    }
}
