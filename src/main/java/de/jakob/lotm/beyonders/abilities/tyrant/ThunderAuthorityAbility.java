package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ThunderAuthorityAbility extends SelectableAbility {
    private static final int STORM_TICKS = 20 * 15;
    private static final double STORM_RADIUS = 48;
    private static final int THUNDERSTORM_TICKS = 20 * 10;
    private static final double THUNDERSTORM_SPREAD = 35;
    private static final DustParticleOptions MAGNETIC = new DustParticleOptions(new Vector3f(0.35f, 0.6f, 1f), 1.6f);
    private static final Set<Integer> NON_PHYSICAL = Set.of(
            TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex(),
            TransformationComponent.TransformationType.ENERGY.getIndex(),
            TransformationComponent.TransformationType.FOG_OF_HISTORY.getIndex());

    public ThunderAuthorityAbility(String id) {
        super(id, 25, "explosion", "purification");
        optimalDistance = 20.0f;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(20000f));

        baseDamage = 12f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 20000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.thunder_authority.electromagnetic_storm",
                "ability.lotmcraft.thunder_authority.thunderstorm"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> electromagneticStorm(serverLevel, entity);
            case 1 -> thunderstorm(serverLevel, entity);
        }
    }

    public static boolean isNonPhysical(LivingEntity entity) {
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return transformation.isTransformed() && NON_PHYSICAL.contains(transformation.getTransformationIndex());
    }

    private void electromagneticStorm(ServerLevel level, LivingEntity entity) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, 50, 2);
        float damage = baseDamage;
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.WEATHER, 6f, 0.5f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6f, 0.7f);
        int[] tick = {0};

        ServerScheduler.scheduleForDuration(0, 1, STORM_TICKS, () -> {
            tick[0]++;
            double angle = tick[0] * 0.2;
            for (int arm = 0; arm < 6; arm++) {
                for (double r = 2; r < STORM_RADIUS; r += 4) {
                    double a = angle + arm * Math.PI / 3 + r * 0.08;
                    double height = (r * 0.4) % 18;
                    level.sendParticles(MAGNETIC, center.x + Math.cos(a) * r, center.y + height, center.z + Math.sin(a) * r, 1, 0.2, 0.2, 0.2, 0);
                }
            }
            if (tick[0] % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 6, center.z, 30, STORM_RADIUS * 0.3, 5, STORM_RADIUS * 0.3, 0.3);
            if (tick[0] % 30 == 0) level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_AMBIENT, SoundSource.WEATHER, 4f, 0.5f);

            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, STORM_RADIUS)) {
                if (AllyUtil.areAllies(entity, target) || !isNonPhysical(target)) continue;
                Vec3 inward = center.subtract(target.position());
                double distance = inward.length();
                if (distance > 2) {
                    target.setDeltaMovement(inward.normalize().scale(Math.min(1.6, 0.3 + distance * 0.05)));
                    target.hurtMarked = true;
                }
                if (distance > 6) continue;
                TransformationComponent transformation = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
                transformation.setTransformedAndSync(false, target);
                target.invulnerableTime = 0;
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, entity), damage / 2);
                target.invulnerableTime = 0;
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, entity), damage / 2);
                level.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1, target.getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 3f, 0.8f);
            }
        }, level);
    }

    private void thunderstorm(ServerLevel level, LivingEntity entity) {
        level.setWeatherParameters(0, 20 * 30, true, true);
        Vec3 target = AbilityUtil.getTargetLocation(entity, 60, 2);
        Vec3 ground = new Vec3(target.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(target.x), (int) Math.floor(target.z)), target.z);
        float damage = baseDamage;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("torrential_downpour", BlockPos.containing(ground.add(0, 26, 0)), 0, 0, 0, 2.2, null, -1, false, true, null),
                level, ground, 200
        );

        ServerScheduler.scheduleForDuration(0, 8, THUNDERSTORM_TICKS, () -> {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, ground.x, ground.y + 26, ground.z, 30, THUNDERSTORM_SPREAD * 0.5, 1.5, THUNDERSTORM_SPREAD * 0.5, 0.01);
            for (int i = 0; i < 1 + random.nextInt(2); i++) {
                double x = ground.x + random.nextDouble(-THUNDERSTORM_SPREAD, THUNDERSTORM_SPREAD);
                double z = ground.z + random.nextDouble(-THUNDERSTORM_SPREAD, THUNDERSTORM_SPREAD);
                Vec3 strike = new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)), z);
                GiantLightningEntity lightning = new GiantLightningEntity(level, entity, strike, 50, 6, damage, griefing, 0, 120, 0x6522a8);
                lightning.setPiercing(true);
                level.addFreshEntity(lightning);
            }
        }, level);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 50)) return -1;
        if (NPCAI.hasTarget(entity) && entity instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != null && isNonPhysical(mob.getTarget())) return 0;
        return npcHasSub(entity, 1) ? 1 : -1;
    }
}
