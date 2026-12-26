package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;

import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class BlackFlameAbility extends SelectableAbility {
    private static final float FLAME_BASE_DAMAGE = 7f;
    private static final float FLAME_DAMAGE_MULT = 1.35f;

    public BlackFlameAbility(String id) {
        super(id, 1f, "soul_burn", "burning");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        canBeImitated = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 670f, 330f, 260f, 130f, 80f, 52f, 13f, 12f));

        baseDamage = 2.9f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "demoness", 7
        ));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.black_flame.shoot",
                "ability.lotmcraft.black_flame.expel"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return getAllAbilityNames();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch(abilityIndex) {
            case 0 -> shoot(level, entity);
            case 1 -> expel(level, entity);
        }
    }

    DustParticleOptions dust = new DustParticleOptions(new Vector3f(0, 0, 0), 2f);

    private void expel(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;

        Vec3 startPos = entity.position().add(0, 0.6, 0);
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        double maxRadius = 9 + (4 - Math.min(4, sequence)) * 3 * multiplier(entity);
        float damage = baseDamage * 1.4f;
        float flameDamage = FLAME_BASE_DAMAGE * 1.4f * 0.3f * FLAME_DAMAGE_MULT;

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 2.0f, 0.5f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.SOUL_ESCAPE.value(), entity.getSoundSource(), 2.0f, 0.4f);

        AtomicDouble radius = new AtomicDouble(1);
        ServerScheduler.scheduleForDuration(0, 2, 40, () -> {
            double r = radius.get();
            if (r > maxRadius) return;
            AbilityUtil.damageNearbyEntities(serverLevel, entity, r - 1.2, r + 0.6, damage, startPos, true, false, true, 0, 0,
                    ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity));
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, startPos, r + 0.6)) {
                if (target.position().distanceTo(startPos) >= r - 1.2) BlackFlame.ignite(target, entity, 20 * 7, flameDamage , sequence);
            }
            if (griefing) BlackFlame.spreadFire(serverLevel, entity.position(), r, 6, true);
            radius.addAndGet(maxRadius / 18);
        }, null, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

        Vec3 fxPos = startPos.add(0, 0.9, 0);
        FxHandler.play(serverLevel, "black_flame_wave", fxPos, maxRadius / 7.0);
        ServerScheduler.scheduleDelayed(8, () -> FxHandler.play(serverLevel, "black_flame_wave", fxPos, maxRadius / 4.5), serverLevel,
                () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, startPos, entity, this, interactionFlags, maxRadius, 60));
    }

    private void shoot(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(-.65, .65), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 0.6f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.SOUL_ESCAPE.value(), entity.getSoundSource(), 1.0f, 0.5f);

        float damage = baseDamage;
        float flameDamage = FLAME_BASE_DAMAGE * 0.35f * FLAME_DAMAGE_MULT;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        FxProjectileEntity bolt = new FxProjectileEntity(level, entity, startPos, direction.scale(1.2), "black_flame_bolt", 1.0f)
                .impact("black_flame_hit", 1.0)
                .maxAge(20 * 6)
                .onEntityHit(pos -> {
                    if (!AbilityUtil.damageNearbyEntities(serverLevel, entity, 2.5f, damage, pos, true, false, true, 0, 0,
                            ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity)))
                        return false;
                    for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, pos, 2.5)) {
                        BlackFlame.ignite(target, entity, 20 * 6, flameDamage * 0.35f, sequence);
                    }
                    NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, pos, entity, this, interactionFlags, 2.5, 10));
                    return true;
                })
                .onBlockHit(hit -> {
                    Vec3 pos = hit.getLocation();
                    NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, pos, entity, this, interactionFlags, 2.5, 10));
                    BlockPos firePos = hit.getBlockPos().relative(hit.getDirection());
                    BlockState blackFire = ModBlocks.BLACK_FIRE.get().defaultBlockState();
                    if (griefing && level.getBlockState(firePos).canBeReplaced() && blackFire.canSurvive(level, firePos))
                        level.setBlockAndUpdate(firePos, blackFire);
                });
        level.addFreshEntity(bolt);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 8) && npcHasSub(entity, 1)) return 1;
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        return 0;
    }
}
