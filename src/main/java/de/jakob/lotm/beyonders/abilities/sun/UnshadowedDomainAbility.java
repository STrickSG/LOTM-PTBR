package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.BlockExpiryData;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import java.util.ArrayList;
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
        dynamicCooldown = new LinkedList<>(List.of(32, 35, 38, 40, 45));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2400f, 1500f, 890f, 690f));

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

        ServerLevel serverLevel = (ServerLevel) level;
        List<List<BlockPos>> lit = new ArrayList<>();
        int[] step = {0};
        ServerScheduler.scheduleRepeating(0, 1, 41, () -> lit.add(lightSlice(serverLevel, startPos, anchor, step[0]++)), serverLevel, () -> true);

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
        }, () -> ServerScheduler.scheduleRepeating(0, 1, -1, () -> darken(serverLevel, lit.removeFirst()), serverLevel, () -> !lit.isEmpty()), (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new de.jakob.lotm.util.data.Location(entity.position(), level)));
    }

    public static final double RADIUS = 40;
    private static final int DURATION = 20 * 30;
    private record Domain(java.util.UUID owner, net.minecraft.resources.ResourceKey<Level> dimension, Vec3 center, int sequence, long until) {}
    private static final List<Domain> DOMAINS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static List<BlockPos> lightSlice(ServerLevel level, Vec3 center, BlockPos anchor, int step) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int reach = 40;
        for (int side = step == 0 ? 1 : -1; side <= 1; side += 2) {
            int x = anchor.getX() + side * step;
            for (int y = anchor.getY() - reach; y <= anchor.getY() + reach; y++) {
                for (int z = anchor.getZ() - reach; z <= anchor.getZ() + reach; z++) {
                    pos.set(x, y, z);
                    if (pos.distToCenterSqr(center) > RADIUS * RADIUS || pos.equals(anchor)) continue;
                    if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir() || !touchesSurface(level, pos)) continue;
                    blocks.add(pos.immutable());
                }
            }
        }
        blocks.forEach(b -> level.setBlockAndUpdate(b, Blocks.LIGHT.defaultBlockState()));
        BlockExpiryData.get(level).scheduleAll(level, blocks, DURATION);
        return blocks;
    }

    private static boolean touchesSurface(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(direction));
            if (!state.isAir() && !state.is(Blocks.LIGHT)) return true;
        }
        return false;
    }

    private static void darken(ServerLevel level, List<BlockPos> blocks) {
        for (BlockPos b : blocks) {
            if (level.isLoaded(b) && level.getBlockState(b).is(Blocks.LIGHT))
                level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }
    }

    public static boolean isInDomain(Level level, Vec3 pos) {
        long now = level.getGameTime();
        for (Domain d : DOMAINS) {
            if (d.until >= now && d.dimension == level.dimension() && pos.distanceTo(d.center) <= RADIUS) return true;
        }
        return false;
    }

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
