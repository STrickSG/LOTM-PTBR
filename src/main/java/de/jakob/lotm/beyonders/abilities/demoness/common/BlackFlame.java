package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class BlackFlame {

    private static final int PULSE = 10;

    private static final class Burn {
        final LivingEntity target;
        UUID caster;
        float damagePerSecond;
        int sequence;
        long until;

        Burn(LivingEntity target, UUID caster, float damagePerSecond, int sequence, long until) {
            this.target = target;
            this.caster = caster;
            this.damagePerSecond = damagePerSecond;
            this.sequence = sequence;
            this.until = until;
        }
    }

    private static final Map<UUID, Burn> BURNS = new ConcurrentHashMap<>();

    private BlackFlame() {
    }

    public static boolean ignite(LivingEntity target, @Nullable LivingEntity caster, int ticks, float damagePerSecond, int casterSeq) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) return false;
        if (caster != null && (caster == target || !AbilityUtil.mayDamage(caster, target))) return false;
        if (DemonessUtil.isDemoness(target, casterSeq) && BeyonderData.getSequence(target) <= casterSeq) return false;

        double resistance = AbilityUtil.getSequenceResistanceFactor(casterSeq, DemonessUtil.sequenceOf(target));
        int duration = (int) Math.max(20, ticks * (1 - resistance));
        long now = level.getGameTime();
        Burn burn = BURNS.get(target.getUUID());
        if (burn != null && burn.until > now) {
            burn.until = Math.max(burn.until, now + duration);
            if (damagePerSecond >= burn.damagePerSecond) {
                burn.damagePerSecond = damagePerSecond;
                burn.sequence = casterSeq;
                if (caster != null) burn.caster = caster.getUUID();
            }
        } else {
            burn = new Burn(target, caster == null ? null : caster.getUUID(), damagePerSecond, casterSeq, now + duration);
            BURNS.put(target.getUUID(), burn);
            level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 0.9f, 0.5f);
        }
        target.clearFire();
        int remaining = (int) (burn.until - now);
        target.addEffect(new MobEffectInstance(ModEffects.BLACK_FLAME, remaining, 0, false, false, true));
        DemonessStatus.set(target, DemonessStatus.Kind.BLACK_FLAME, remaining, 0);
        return true;
    }

    public static boolean isBurning(LivingEntity target) {
        Burn burn = BURNS.get(target.getUUID());
        return burn != null && burn.until > target.level().getGameTime();
    }

    public static boolean isBurningFrom(LivingEntity target, UUID caster) {
        Burn burn = BURNS.get(target.getUUID());
        return burn != null && caster.equals(burn.caster) && burn.until > target.level().getGameTime();
    }

    public static List<LivingEntity> burningFrom(ServerLevel level, UUID caster) {
        List<LivingEntity> out = new ArrayList<>();
        long now = level.getGameTime();
        for (Burn burn : BURNS.values()) {
            if (caster.equals(burn.caster) && burn.until > now && burn.target.level() == level && burn.target.isAlive()) out.add(burn.target);
        }
        return out;
    }

    public static float remainingSeconds(LivingEntity target) {
        Burn burn = BURNS.get(target.getUUID());
        return burn == null ? 0 : Math.max(0, (burn.until - target.level().getGameTime()) / 20f);
    }

    public static void extinguish(LivingEntity target) {
        if (BURNS.remove(target.getUUID()) == null) return;
        target.removeEffect(ModEffects.BLACK_FLAME);
        DemonessStatus.clear(target, DemonessStatus.Kind.BLACK_FLAME);
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.3, 0.4, 0.3, 0.01);
            level.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.6f, 0.6f);
        }
    }

    private static float drainPerSecond(int sequence) {
        return switch (sequence) {
            case 7 -> 12;
            case 6 -> 18;
            case 5 -> 28;
            case 4 -> 55;
            case 3 -> 90;
            case 2 -> 160;
            case 1 -> 260;
            default -> 400;
        };
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BURNS.isEmpty()) return;
        Iterator<Burn> iterator = BURNS.values().iterator();
        while (iterator.hasNext()) {
            Burn burn = iterator.next();
            LivingEntity target = burn.target;
            if (!(target.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            long now = level.getGameTime();
            if (!target.isAlive() || target.isRemoved() || now >= burn.until) {
                iterator.remove();
                target.removeEffect(ModEffects.BLACK_FLAME);
                DemonessStatus.clear(target, DemonessStatus.Kind.BLACK_FLAME);
                continue;
            }

            if (target.tickCount % 3 == 0) {
                double h = target.getBbHeight();
                level.sendParticles(ModParticles.BLACK_FLAME.get(), target.getX(), target.getY() + h * 0.4, target.getZ(),
                        2, target.getBbWidth() * 0.35, h * 0.3, target.getBbWidth() * 0.35, 0.01);
                if (target.isInWater()) {
                    level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, target.getX(), target.getY() + h * 0.5, target.getZ(),
                            3, 0.3, 0.4, 0.3, 0.05);
                }
            }

            if (target.tickCount % PULSE != 0) continue;
            if (InteractionHandler.isInteractionPossible(new Location(target.position(), level), "purification", burn.sequence)) {
                iterator.remove();
                extinguishVisual(target, level);
                continue;
            }

            Entity caster = burn.caster == null ? null : level.getEntity(burn.caster);
            float damage = burn.damagePerSecond * PULSE / 20f;
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, caster), damage);
            if (BeyonderData.isBeyonder(target)) {
                BeyonderData.reduceSpirituality(target, drainPerSecond(burn.sequence) * PULSE / 20f);
            }
            if (target.tickCount % 40 == 0) {
                level.playSound(null, target.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 0.7f, 0.45f);
            }
        }
    }

    private static void extinguishVisual(LivingEntity target, ServerLevel level) {
        target.removeEffect(ModEffects.BLACK_FLAME);
        DemonessStatus.clear(target, DemonessStatus.Kind.BLACK_FLAME);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                10, 0.3, 0.4, 0.3, 0.02);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        BURNS.remove(event.getEntity().getUUID());
    }

    public static void spreadFire(ServerLevel level, Vec3 center, double radius, int maxBlocks, boolean griefing) {
        if (!griefing) return;
        BlockState fire = ModBlocks.BLACK_FIRE.get().defaultBlockState();
        int placed = 0;
        for (BlockPos pos : AbilityUtil.getBlocksInCircle(level, center, radius)) {
            if (placed >= maxBlocks) break;
            if (level.random.nextFloat() > 0.45f) continue;
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos at = pos.offset(0, dy, 0);
                if (level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty() && fire.canSurvive(level, at)) {
                    level.setBlockAndUpdate(at, fire);
                    placed++;
                    break;
                }
            }
        }
    }
}
