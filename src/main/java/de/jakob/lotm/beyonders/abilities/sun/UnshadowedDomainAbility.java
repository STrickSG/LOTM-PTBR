package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@net.neoforged.fml.common.EventBusSubscriber(modid = de.jakob.lotm.LOTMCraft.MOD_ID)
public class UnshadowedDomainAbility extends Ability {
    public UnshadowedDomainAbility(String id) {
        super(id, 50, "purification", "purification_holy", "light_source", "light_strong", "light_weak");
        optimalDistance = 15.0f;
        interactionRadius = 40;
        interactionCacheTicks = 20 * 30;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 20, 25, 30, 45));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2400f, 1500f, 1000f, 1100f));

        baseDamage = 3f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 500;
    }

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(1f, 185 / 255f, 3 / 255f), 10f);

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = entity.position();
        // The end effect is anchored to this block, so it never becomes a light block (an anchor block that changes
        // destroys a Photon block effect)
        BlockPos anchor = BlockPos.containing(startPos);

        List<BlockPos> blocks = AbilityUtil.getBlocksInSphereRadius((ServerLevel) level, startPos, 40, true, false, false).stream().filter(
                b -> {
                    if (b.equals(anchor)) return false;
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

        TrueSunEntity sun = TrueSunEntity.create(ModEntities.TRUE_SUN.get(), level, entity, TrueSunEntity.DOMAIN);
        sun.setLife(DURATION);
        sun.setPos(startPos);
        level.addFreshEntity(sun);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3f, 0.8f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 3f, 0.6f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.5f, 0.5f);

        int seq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage * (seq <= 3 ? 1.5f : 1f);
        Domain domain = new Domain(entity.getUUID(), level.dimension(), startPos, seq, level.getGameTime() + DURATION);
        DOMAINS.add(domain);

        ServerScheduler.scheduleForDuration(0, 10, DURATION, () -> {
            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) level, entity, RADIUS, startPos, new MobEffectInstance(MobEffects.GLOWING, 20 * 2, 1, false, false, false));
            for (LivingEntity e : AbilityUtil.getNearbyEntities(null, (ServerLevel) level, startPos, RADIUS, false, true)) {
                SunPurity.purify(e, entity, 40);
                if (e != entity && AbilityUtil.isUndeadOrEvil(e) && !de.jakob.lotm.util.helper.AllyUtil.areAllies(entity, e)) {
                    e.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, entity), damage);
                }
            }
        }, () -> blocks.forEach(b -> {
            BlockState state = level.getBlockState(b);
            if(state.is(Blocks.LIGHT))
                level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }), (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new de.jakob.lotm.util.data.Location(entity.position(), level)));
    }

    public static final double RADIUS = 40;
    private static final int DURATION = 20 * 30;
    private record Domain(java.util.UUID owner, net.minecraft.resources.ResourceKey<Level> dimension, Vec3 center, int sequence, long until) {}
    private static final List<Domain> DOMAINS = new java.util.concurrent.CopyOnWriteArrayList<>();

    @net.neoforged.bus.api.SubscribeEvent
    public static void onDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (DOMAINS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        LivingEntity victim = event.getEntity();
        long now = victim.level().getGameTime();
        DOMAINS.removeIf(d -> d.until < now);
        if (!SunPurity.isEvil(attacker)) return;
        int attackerSeq = de.jakob.lotm.util.BeyonderData.getSequence(attacker);
        for (Domain d : DOMAINS) {
            if (d.dimension != victim.level().dimension() || d.owner.equals(attacker.getUUID())) continue;
            boolean inside = victim.position().distanceTo(d.center) <= RADIUS || attacker.position().distanceTo(d.center) <= RADIUS;
            if (inside && attackerSeq >= d.sequence - 1) {
                event.setAmount(event.getAmount() * 0.6f);
                return;
            }
        }
    }


    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 35);
    }
}
