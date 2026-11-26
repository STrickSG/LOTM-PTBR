package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class UnshadowedDomainAbility extends Ability {
    public UnshadowedDomainAbility(String id) {
        super(id, 50, "purification", "purification_holy", "light_source", "light_strong", "light_weak");
        optimalDistance = 15.0f;
        interactionRadius = 40;
        interactionCacheTicks = 20 * 30;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 20, 25, 30, 45));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(10000f, 4000f, 2500f, 1700f, 1950f));

        baseDamage = 2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 800;
    }

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(1f, 185 / 255f, 3 / 255f), 10f);

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = entity.position();

        List<BlockPos> blocks = AbilityUtil.getBlocksInSphereRadius((ServerLevel) level, startPos, 40, true, false, false).stream().filter(
                b -> {
                    BlockState state = level.getBlockState(b);
                    return state.isAir() &&
                            (!level.getBlockState(b.below()).isAir() ||
                                    !level.getBlockState(b.above()).isAir() ||
                                    !level.getBlockState(b.north()).isAir() ||
                                    !level.getBlockState(b.south()).isAir() ||
                                    !level.getBlockState(b.east()).isAir() ||
                                    !level.getBlockState(b.west()).isAir());
                }
        ).toList();

        blocks.forEach(b -> level.setBlockAndUpdate(b, Blocks.LIGHT.defaultBlockState()));

        ServerScheduler.scheduleDelayed(2, () -> {
            PacketHandler.sendToNearbyPlayers(
                    new PlayPhotonBlockEffectPacket("unshadowed_domain", BlockPos.containing(startPos), 0, 0, 0, 1, null, -1, true, false, null),
                    (ServerLevel) level,
                    startPos,
                    512
            );
        });

        Runnable cleanup = () -> blocks.forEach(b -> {
            BlockState state = level.getBlockState(b);
            if(state.is(Blocks.LIGHT))
                level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        });
        ActiveDomain active = new ActiveDomain((ServerLevel) level, startPos, cleanup);
        ACTIVE.add(active);
        active.task = ServerScheduler.scheduleForDuration(0, 10, 20 * 30, () -> {
            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) level, entity, 40, startPos, new MobEffectInstance(MobEffects.GLOWING, 20 * 2, 1, false, false, false));
            AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, startPos, 40)
                    .stream()
                    .filter(e -> (AbilityUtil.isUndeadOrEvil(e)) && (e != null))
                    .forEach(e -> e.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, entity),  baseDamage));
            AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, startPos, 40).forEach(e -> {
                CorruptionStatus.weaken(e, 40, CorruptionHealing.maxLevel(entity));
            });
        }, () -> {
            ACTIVE.remove(active);
            cleanup.run();
        }, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new de.jakob.lotm.util.data.Location(entity.position(), level)));
    }

    private static final List<ActiveDomain> ACTIVE = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static final class ActiveDomain {
        private final ServerLevel level;
        private final Vec3 center;
        private final Runnable cleanup;
        private java.util.UUID task;

        private ActiveDomain(ServerLevel level, Vec3 center, Runnable cleanup) {
            this.level = level;
            this.center = center;
            this.cleanup = cleanup;
        }
    }

    public static int dispelIn(ServerLevel level, Vec3 center, double radius) {
        int dispelled = 0;
        for (ActiveDomain domain : ACTIVE) {
            if (domain.level != level || domain.center.distanceTo(center) > radius + 40) continue;
            ACTIVE.remove(domain);
            if (domain.task != null) ServerScheduler.cancel(domain.task);
            domain.cleanup.run();
            dispelled++;
        }
        return dispelled;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 35);
    }
}
