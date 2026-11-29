package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ThreadNetwork {
    private static final Map<UUID, List<Strand>> STRANDS = new ConcurrentHashMap<>();

    private static final class Strand {
        final ServerLevel level;
        final Vec3 a;
        final Vec3 b;
        final TendrilEntity tendril;
        final long expires;
        final boolean soft;
        final int sequence;
        int wear;

        Strand(ServerLevel level, Vec3 a, Vec3 b, TendrilEntity tendril, long expires, boolean soft, int sequence) {
            this.soft = soft;
            this.sequence = sequence;
            this.level = level;
            this.a = a;
            this.b = b;
            this.tendril = tendril;
            this.expires = expires;
        }

        Vec3 middle() {
            return a.add(b).scale(0.5);
        }
    }

    private ThreadNetwork() {
    }

    public record Used(int total, int soft) {
    }

    public static void place(LivingEntity owner, ServerLevel level, Vec3 a, Vec3 b, TendrilEntity tendril, int life, boolean soft, int sequence) {
        STRANDS.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>()).add(new Strand(level, a, b, tendril, level.getGameTime() + life, soft, sequence));
    }

    public static Used consumeDetailed(LivingEntity owner, int max, double range) {
        List<Strand> strands = STRANDS.get(owner.getUUID());
        if (strands == null || max <= 0) return new Used(0, 0);
        List<Strand> near = new ArrayList<>();
        for (Strand strand : strands) {
            if (strand.level == owner.level() && strand.middle().distanceTo(owner.position()) <= range) near.add(strand);
        }
        near.sort(Comparator.comparingDouble(strand -> strand.middle().distanceToSqr(owner.position())));
        int used = 0;
        int soft = 0;
        for (Strand strand : near) {
            if (used >= max) break;
            strands.remove(strand);
            strand.tendril.release();
            if (strand.soft) soft++;
            used++;
        }
        return new Used(used, soft);
    }

    public static int available(LivingEntity owner, double range) {
        List<Strand> strands = STRANDS.get(owner.getUUID());
        if (strands == null) return 0;
        int count = 0;
        for (Strand strand : strands) {
            if (strand.level == owner.level() && strand.middle().distanceTo(owner.position()) <= range) count++;
        }
        return count;
    }

    public static int consume(LivingEntity owner, int max, double range) {
        List<Strand> strands = STRANDS.get(owner.getUUID());
        if (strands == null || max <= 0) return 0;
        List<Strand> near = new ArrayList<>();
        for (Strand strand : strands) {
            if (strand.level == owner.level() && strand.middle().distanceTo(owner.position()) <= range) near.add(strand);
        }
        near.sort(Comparator.comparingDouble(strand -> strand.middle().distanceToSqr(owner.position())));
        int used = 0;
        for (Strand strand : near) {
            if (used >= max) break;
            strands.remove(strand);
            strand.tendril.release();
            strand.level.sendParticles(ParticleTypes.WHITE_ASH, strand.middle().x, strand.middle().y, strand.middle().z, 6, 0.3, 0.3, 0.3, 0.01);
            used++;
        }
        return used;
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1.0E-6) return p.distanceTo(a);
        double t = Math.max(0, Math.min(1, p.subtract(a).dot(ab) / lengthSqr));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private static boolean burning(Strand strand) {
        if (InteractionHandler.isInteractionPossible(new Location(strand.middle(), strand.level), "burning")) return true;
        for (Vec3 end : new Vec3[]{strand.a, strand.b, strand.middle()}) {
            BlockPos pos = BlockPos.containing(end);
            if (strand.level.getBlockState(pos).is(BlockTags.FIRE) || strand.level.getBlockState(pos).is(Blocks.LAVA)) return true;
        }
        return false;
    }

    private static void snap(Strand strand, boolean burned) {
        strand.tendril.release();
        Vec3 middle = strand.middle();
        strand.level.sendParticles(burned ? ParticleTypes.SMALL_FLAME : ParticleTypes.WHITE_ASH, middle.x, middle.y, middle.z, 8, 0.4, 0.2, 0.4, 0.01);
        strand.level.playSound(null, BlockPos.containing(middle), burned ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (STRANDS.isEmpty() || event.getServer().getTickCount() % 2 != 0) return;
        for (Map.Entry<UUID, List<Strand>> entry : STRANDS.entrySet()) {
            UUID ownerId = entry.getKey();
            List<Strand> strands = entry.getValue();
            strands.removeIf(strand -> {
                if (strand.tendril.isRemoved() || strand.level.getGameTime() >= strand.expires) {
                    strand.tendril.release();
                    return true;
                }
                if (burning(strand)) {
                    snap(strand, true);
                    return true;
                }
                AABB box = new AABB(strand.a, strand.b).inflate(1.5);
                LivingEntity owner = strand.level.getEntity(ownerId) instanceof LivingEntity living ? living : null;
                for (LivingEntity victim : strand.level.getEntitiesOfClass(LivingEntity.class, box, living -> !living.getUUID().equals(ownerId) && living.isAlive() && !living.isSpectator())) {
                    if (owner != null && AllyUtil.areAllies(owner, victim)) continue;
                    Vec3 body = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
                    if (distanceToSegment(body, strand.a, strand.b) > victim.getBbWidth() * 0.5 + victim.getBbHeight() * 0.35) continue;
                    if (strand.soft) {
                        if (owner != null && strand.level.getGameTime() % 40 == 0) CharmStacks.charm(owner, victim, strand.sequence, false, false);
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 1, false, false, false));
                    } else {
                        victim.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), new Vec3(0.25, 0.05, 0.25));
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 5, false, false, false));
                    }
                    if (strand.wear == 0 && owner instanceof ServerPlayer player) {
                        DemonessUtil.msg(player, "ability.lotmcraft.threads.touched", victim.getName(), victim.getBlockX(), victim.getBlockY(), victim.getBlockZ());
                        player.playNotifySound(SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 0.8f, 1.6f);
                    }
                    if (++strand.wear >= 20) {
                        snap(strand, false);
                        return true;
                    }
                }
                return false;
            });
            if (strands.isEmpty()) STRANDS.remove(ownerId);
        }
    }
}
