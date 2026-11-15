package de.jakob.lotm.beyonders.abilities.tyrant;

import net.minecraft.world.effect.MobEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.WindBladeEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class WindManipulationAbility extends SelectableAbility {
    private static final int LEGION_TICKS = 10;
    private static final int LEGION_PER_TICK = 4;
    private static final double LEGION_SPREAD = 1.6;
    private static final float LEGION_SPEED = 4.2f;
    private static final float LEGION_DAMAGE = 0.45f;
    private static final double SLOW_FLIGHT = 0.4;
    private static final double FAST_FLIGHT = 0.6;
    private static final double CATACLYSM_FLIGHT = 3.3;
    private final HashSet<UUID> isFlying = new HashSet<>();

    private WindManipulationFlightAbility flightSkill;

    public WindManipulationAbility(String id) {
        super(id, 1.5f);
        optimalDistance = 12.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1250f, 900f, 400f, 400f, 250f, 200f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2));

        baseDamage = 6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 30;
    }

    @Override
    public String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.wind_manipulation.wind_blade",
                "ability.lotmcraft.wind_manipulation.binding",
                "ability.lotmcraft.wind_manipulation.boost",
                "ability.lotmcraft.wind_manipulation.flight",
                "ability.lotmcraft.wind_manipulation.windblade_legion"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 4 ? all : Arrays.copyOf(all, 4);
    }

    private void windbladeLegion(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        float damage = baseDamage * LEGION_DAMAGE;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 2.0f, 0.6f);
        ServerScheduler.scheduleForDuration(0, 1, LEGION_TICKS, () -> {
            Vec3 look = entity.getLookAngle().normalize();
            for (int i = 0; i < LEGION_PER_TICK; i++) {
                Vec3 start = VectorUtil.getRelativePosition(entity.getEyePosition().add(look), look, 0, random.nextDouble(-LEGION_SPREAD, LEGION_SPREAD), random.nextDouble(-0.6, 0.9));
                Vec3 direction = look.add(random.nextGaussian() * 0.03, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03).normalize();
                WindBladeEntity blade = new WindBladeEntity(level, entity, damage, false);
                blade.setQuiet(true);
                blade.setPos(start.x, start.y, start.z);
                blade.shoot(direction.x, direction.y, direction.z, LEGION_SPEED, 0);
                level.addFreshEntity(blade);
            }
        }, serverLevel);
    }

    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(entity instanceof Player) && abilityIndex == 2) {
            abilityIndex = 0;
        }
        if (abilityIndex == 4) {
            windbladeLegion(level, entity);
            return;
        }

        switch (abilityIndex) {
            case 0 -> windBlade(level, entity);
            case 1 -> binding(level, entity);
            case 2 -> boost(level, entity);
            case 3 -> flight(level, entity);
        }
    }

    private void flight(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(!(entity instanceof Player player))
            return;

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        double flightSpeed = entitySeq <= 4 ? CATACLYSM_FLIGHT : entitySeq <= 5 ? FAST_FLIGHT : SLOW_FLIGHT;

        if(isFlying.contains(player.getUUID())) {
            isFlying.remove(player.getUUID());
            return;
        }

        isFlying.add(player.getUUID());

        Location supplier = new Location(entity.position(), entity.level());

        List<AtomicBoolean> canceled = ParticleUtil.createParticleSpirals(ParticleTypes.EFFECT, supplier, .25, 1.35, entity.getEyeHeight(), .75, 8, 20 * 60 * 12, 18, 2);
        AtomicBoolean shouldStop = new AtomicBoolean(false);
        ServerScheduler.scheduleForDuration(0, 1, 20 * 60 * 12, () -> {
            if(shouldStop.get()) {
                return;
            }

            if(!isFlying.contains(player.getUUID())) {
                canceled.forEach(b -> b.set(true));
                shouldStop.set(true);
                return;
            }

            if(BeyonderData.getSpirituality(player) < 3) {
                isFlying.remove(player.getUUID());
                return;
            }

            BeyonderData.reduceSpirituality(player, 3);

            if(player.isShiftKeyDown())
                player.setDeltaMovement(new Vec3(0, 0, 0));
            else
                player.setDeltaMovement(player.getLookAngle().normalize().scale(flightSpeed));
            player.resetFallDistance();
            player.hurtMarked = true;

            if(!player.level().isClientSide) {
                supplier.setPosition(player.position());
                supplier.setLevel(player.level());
            }

        }, (ServerLevel) level);
    }

    private void binding(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, 25, 1.5f, true);
        ParticleUtil.createParticleSpirals((ServerLevel) level, ParticleTypes.EFFECT, targetPos, 2, 2, 2.5, .5, 8, 20 * 13, 15, 10);

        Location loc = new Location(targetPos, level);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        ServerScheduler.scheduleForDuration(0, 1, (int) 20 * 5, () -> {
            for(LivingEntity e : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, targetPos, 2.5)) {
                // Blink Escape - only the bound entity can free itself
                if(InteractionHandler.isInteractionPossibleForEntity(loc, "blink_escape", entitySeq, e)) {
                    continue;
                }

                e.setDeltaMovement(new Vec3(0, 0, 0));
                e.hurtMarked = true;
            }

            loc.setLevel(level);
            loc.setPosition(targetPos);
        }, (ServerLevel) level);
    }

    private void boost(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(AbilityUtil.distanceToGround(level, entity) > 3.5) {
            return;
        }

        level.playSound(null, entity.position().x, entity.position().y, entity.position().z, SoundEvents.BREEZE_WIND_CHARGE_BURST, entity.getSoundSource(), 1.0f, .1f);

        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.CLOUD, entity.position(), 45, .5, .25);

        Vec3 dir = entity.getLookAngle().normalize();
        dir = dir.multiply(2* multiplier(entity), 3* multiplier(entity), 2* multiplier(entity));
        entity.setDeltaMovement(dir);

        entity.hurtMarked = true;


    }

    private void windBlade(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BREEZE_WIND_CHARGE_BURST, entity.getSoundSource(), 1.0f, 1.0f);

        float damage = baseDamage;

        WindBladeEntity blade = new WindBladeEntity(level, entity, damage, BeyonderData.isGriefingEnabled(entity));
        blade.setPos(startPos.x, startPos.y, startPos.z); // Set initial position
        blade.shoot(direction.x, direction.y, direction.z, 2.4f* multiplier(entity), 0);
        level.addFreshEntity(blade);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.distance(entity) > 15 && NPCAI.canSee(entity) && NPCAI.chance(entity, 0.3f) && npcHasSub(entity, 2)) return 2;
        if (!NPCAI.attack(entity, 25)) return -1;
        return NPCAI.targetHas(entity, MobEffects.MOVEMENT_SLOWDOWN) ? npcFirst(entity, 0) : npcPick(entity, 0, 1);
    }
}
