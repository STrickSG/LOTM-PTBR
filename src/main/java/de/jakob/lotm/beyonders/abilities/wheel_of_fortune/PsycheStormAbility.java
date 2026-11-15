package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class PsycheStormAbility extends Ability {
    public PsycheStormAbility(String id) {
        super(id, 7);
        optimalDistance = 6.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 5, 8, 10, 12, 14, 20));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8500f, 5500f, 5000f, 3250f, 3000f, 1100f, 1000f));
        canBeShared = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeCopied = false;
        baseDamage = 4f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 80;
    }

    private static final DustParticleOptions dust = new DustParticleOptions(
            new Vector3f(192 / 255f, 246 / 255f, 252 / 255f),
            3.5f
    );

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) return;

        float multiplier = multiplier(entity);
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        double radius = (seq <= 4 ? 28 : seq <= 5 ? 18 : 10) * Math.max(multiplier, 1);
        float damage = baseDamage;

        if (seq > 4) {
            AbilityUtil.damageNearbyEntities(serverLevel, entity, radius, ModDamageTypes.SPIRITUAL, damage, entity.getEyePosition(), true, false);
        } else {
            AbilityUtil.damageNearbyEntities(serverLevel, entity, radius, ModDamageTypes.SPIRITUAL, damage / 2, entity.getEyePosition(), true, false);
            AbilityUtil.damageNearbyEntities(serverLevel, entity, radius, ModDamageTypes.AWE, damage / 2, entity.getEyePosition(), true, false);
        }

        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.getEyePosition(), radius)) {
            if (target == entity) continue;
            afflict(serverLevel, target);
            if (seq <= 4 && !VisionaryHandler.shouldFailAndTrigger(seq, entity, target, this, false)) {
                VisionaryLoosingControlHandler.applyEffect(entity, target, this);
            }
            if (seq <= 5) followDisaster(serverLevel, entity, target, seq);
        }

        Location loc = new Location(entity.position(), serverLevel);
        ParticleUtil.createExpandingParticleSpirals(dust, loc, 3, 4 * Math.max(multiplier / 2, 1), 2, .5, 4, 90, 7, 2);
        ParticleUtil.createExpandingParticleSpirals(dust, loc, 5, 6 * Math.max(multiplier / 2, 1), 2, .5, 4, 90, 7, 2);
        ParticleUtil.createExpandingParticleSpirals(dust, loc, 7, 8 * Math.max(multiplier / 2, 1), 2, .5, 4, 90, 7, 2);
        ParticleUtil.createExpandingParticleSpirals(dust, loc, 9, 10 * Math.max(multiplier / 2, 1), 2, .5, 4, 90, 7, 2);
        ParticleUtil.spawnParticles(serverLevel, ParticleTypes.END_ROD, entity.getEyePosition(), 150, 7, 3, 7, 0);
        serverLevel.playSound(null, BlockPos.containing(loc.getPosition()), SoundEvents.BREEZE_DEATH, SoundSource.BLOCKS);
    }

    private void afflict(ServerLevel level, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, true, true));
        float yaw = level.getRandom().nextFloat() * 360f;
        float pitch = level.getRandom().nextFloat() * 50f - 25f;
        target.setYRot(yaw);
        target.setXRot(pitch);
        target.setYHeadRot(yaw);
        if (target instanceof ServerPlayer player) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        }
        ServerScheduler.scheduleForDuration(0, 1, 40, () -> {
            if (!target.isAlive()) return;
            Vec3 move = target.getDeltaMovement();
            target.setDeltaMovement(0, Math.min(0, move.y), 0);
            target.hurtMarked = true;
        }, null, level);
    }

    private void followDisaster(ServerLevel level, LivingEntity caster, LivingEntity target, int seq) {
        int delay = 200 + level.getRandom().nextInt(401);
        AbilityUtil.sendActionBar(caster, Component.translatable(
                "ability.lotmcraft.psyche_storm.disaster",
                target.getName().getString(),
                delay / 20
        ).withColor(0xFFc0f6fc));
        ServerScheduler.scheduleDelayed(delay, () -> {
            if (!(target.level() instanceof ServerLevel live) || !target.isAlive()) return;
            CalamityAttractionAbility.spawnAt(live, target.position(), seq, BeyonderData.isGriefingEnabled(caster), null);
        }, level);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 12);
    }
}
