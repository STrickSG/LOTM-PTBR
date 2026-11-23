package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class EarthquakeAbility extends Ability {
    private static final Earthquake EARTHQUAKE = new Earthquake();
    private static final int CHARGE_TICKS = 100;
    private static final int MIN_RADIUS = 20;
    private static final int EXTRA_RADIUS = 45;
    private static final int MIN_DURATION = 20 * 5;
    private static final int EXTRA_DURATION = 20 * 15;
    private static final int RIFT_LENGTH = 22;
    private static final int RIFT_DEPTH = 4;

    public EarthquakeAbility(String id) {
        super(id, 16, "explosion");
        optimalDistance = 10.0f;
        interactionRadius = 70;
        interactionCacheTicks = 20 * 25;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8500f, 3400f, 2000f, 1300f, 1000f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(8, 10, 12, 14, 16));

        baseDamage = 2.5f;
        isHoldable(CHARGE_TICKS);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 400;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (ticks % 10 == 0 && ticks < holdTime) {
            level.playSound(null, entity.blockPosition(), SoundEvents.ANCIENT_DEBRIS_BREAK, entity.getSoundSource(), 1.5f, 0.4f + ticks / (float) holdTime * 0.4f);
        }
        if (ticks % 4 == 0) {
            double radius = 1.5 + ticks / (double) holdTime * 4;
            for (int i = 0; i < 6; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                level.sendParticles(ModParticles.EARTHQUAKE.get(), entity.getX() + Math.cos(angle) * radius, entity.getY() + 0.1, entity.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
            }
        }
        if (ticks == holdTime) level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, entity.getSoundSource(), 2f, 0.7f);
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float cost = dynamicSpirituality.get(Math.max(0, Math.min(sequence, dynamicSpirituality.size() - 1)));
        if (entity instanceof Player player && !player.isCreative()) {
            if (BeyonderData.getSpirituality(entity) < cost) return;
            BeyonderData.reduceSpirituality(entity, cost);
        }
        AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.setCooldown(getId(), getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(entity);

        float charge = Math.min(ticks, holdTime) / (float) Math.max(1, holdTime);
        double multiplier = multiplier(entity);
        int radius = (int) ((MIN_RADIUS + EXTRA_RADIUS * charge) * multiplier);
        float damage = baseDamage * (float) multiplier * (0.6f + 1.4f * charge);
        int duration = (int) (MIN_DURATION + EXTRA_DURATION * charge);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        EARTHQUAKE.spawnCalamity(level, entity.position(), griefing, radius, damage, entity, false, duration);

        if (charge >= 1f) peak(level, entity, griefing, damage);
    }

    private void peak(ServerLevel level, LivingEntity entity, boolean griefing, float damage) {
        Vec3 center = entity.position();
        FxHandler.play(level, "explosion", center, 3.0);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), 6f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, entity.getSoundSource(), 3f, 0.4f);
        AbilityUtil.damageNearbyEntities(level, entity, 8, ModDamageTypes.IMPACT, damage * 4, center, true, true);
        if (griefing) rift(level, entity);
    }

    private void rift(ServerLevel level, LivingEntity entity) {
        Vec3 direction = entity.getLookAngle().multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < 0.01) direction = new Vec3(1, 0, 0);
        Vec3 side = new Vec3(-direction.z, 0, direction.x);
        int baseY = entity.blockPosition().getY() - 1;
        for (int step = 2; step <= RIFT_LENGTH; step++) {
            int width = step < 5 || step > RIFT_LENGTH - 3 ? 0 : 1;
            for (int offset = -width; offset <= width; offset++) {
                Vec3 at = entity.position().add(direction.scale(step)).add(side.scale(offset));
                for (int depth = 0; depth <= RIFT_DEPTH; depth++) {
                    BlockPos pos = BlockPos.containing(at.x, baseY - depth, at.z);
                    BlockState state = level.getBlockState(pos);
                    if (state.getDestroySpeed(level, pos) < 0) continue;
                    level.setBlockAndUpdate(pos, depth == RIFT_DEPTH ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                for (int up = 1; up <= 3; up++) {
                    BlockPos above = BlockPos.containing(at.x, baseY + up, at.z);
                    BlockState state = level.getBlockState(above);
                    if (!state.isAir() && state.getDestroySpeed(level, above) >= 0) level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
                }
            }
        }
        FxHandler.play(level, "eruption", entity.position().add(direction.scale(RIFT_LENGTH / 2.0)), 0.6);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide || entity instanceof Player)
            return;

        Vec3 startPos = entity.position();
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        double multiplier = multiplier(entity);
        float damage = baseDamage;

        EARTHQUAKE.spawnCalamity((ServerLevel) level,
                startPos,
                griefing,
                (int) (65* multiplier), damage,
                entity, false);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 30);
    }
}
