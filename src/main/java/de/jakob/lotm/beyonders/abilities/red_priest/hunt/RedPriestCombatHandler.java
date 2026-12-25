package de.jakob.lotm.beyonders.abilities.red_priest.hunt;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.red_priest.CullAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.ExplosiveHitsAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.WeaknessInvestigationAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Grades the Red Priest's blows: Weakness Investigation's weak points and Cull's circles are judged once per swing
 * (when the swing starts) and the resulting factor is applied to every damage packet that swing deals in that tick,
 * which also covers the pre-hit impact damage DamageResistanceHandler adds on top of vanilla's hit.
 * Projectiles are judged when they land.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class RedPriestCombatHandler {

    private record Swing(int targetId, long tick, float factor) {
    }

    private record BarrierStrike(BlockPos pos, int hits, long tick) {
    }

    private record Cast(long tick, Set<Integer> struck) {
    }

    private static final Map<UUID, Swing> SWINGS = new ConcurrentHashMap<>();
    private static final Map<UUID, BarrierStrike> BARRIER_STRIKES = new ConcurrentHashMap<>();
    private static final int BARRIER_STREAK = 50;
    private static final Map<UUID, Cast> CASTS = new ConcurrentHashMap<>();
    private static final int CAST_WINDOW = 200;

    private RedPriestCombatHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSwing(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) return;
        if (target instanceof Player shielded && shielded.isBlocking() && WeaknessInvestigationAbility.isActive(player)) {
            shielded.disableShield();
            player.level().playSound(null, shielded.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
        }
        float factor = grade(player, target, player.getEyePosition(), player.getLookAngle(), null);
        SWINGS.put(player.getUUID(), new Swing(target.getId(), player.level().getGameTime(), factor));
        if (target.isAlive()) ExplosiveHitsAbility.detonate(player, target);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)) return;
        Entity sourceEntity = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (!(sourceEntity instanceof LivingEntity attacker) || attacker == target) return;

        if (direct != attacker) {
            if (attacker instanceof ServerPlayer player) {
                if (direct instanceof Projectile projectile && "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(projectile.getType()).getNamespace())) {
                    Vec3 now = projectile.position();
                    Vec3 before = now.subtract(projectile.getDeltaMovement());
                    float factor = grade(player, target, before, projectile.getDeltaMovement(), now);
                    if (factor != 1f) event.setAmount(event.getAmount() * factor);
                } else {
                    abilityHit(event, player, target);
                }
            }
            return;
        }

        if (attacker instanceof Player) {
            Swing swing = SWINGS.get(attacker.getUUID());
            if (swing != null && swing.targetId() == target.getId() && swing.tick() == level.getGameTime()) {
                if (swing.factor() != 1f) event.setAmount(event.getAmount() * swing.factor());
            } else if (attacker instanceof ServerPlayer player && !event.getSource().is(DamageTypes.PLAYER_ATTACK)) {
                abilityHit(event, player, target);
            }
        } else if (attacker instanceof Mob && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)) {
            ExplosiveHitsAbility.detonate(attacker, target);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAbilityCast(AbilityUseEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAbility() instanceof CullAbility) return;
        if (!CullAbility.isActive(player)) return;
        CASTS.put(player.getUUID(), new Cast(player.level().getGameTime(), ConcurrentHashMap.newKeySet()));
    }

    private static void abilityHit(LivingIncomingDamageEvent event, ServerPlayer player, LivingEntity target) {
        Cast cast = CASTS.get(player.getUUID());
        if (cast == null || player.level().getGameTime() - cast.tick() > CAST_WINDOW) return;
        if (!CullAbility.isActive(player) || target.distanceToSqr(player) >= 48 * 48 || ImmaterialForm.inForm(target)) return;
        if (!cast.struck().add(target.getId())) return;
        event.setAmount(event.getAmount() * cull(player, target, BeyonderData.getSequence(player)));
    }

    private static float cull(ServerPlayer player, LivingEntity target, int seq) {
        float closeness = CullMarks.grade(player, target);
        CullMarks.restart(player, target, closeness);
        if (CullTiming.perfect(closeness)) {
            player.level().playSound(null, target.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.1f, 0.6f);
        }
        return CullTiming.multiplier(closeness, seq);
    }

    private static float grade(ServerPlayer player, LivingEntity target, Vec3 from, Vec3 dir, Vec3 segmentEnd) {
        float factor = 1f;
        if (ImmaterialForm.inForm(target)) return factor;
        int seq = BeyonderData.getSequence(player);

        if (WeaknessInvestigationAbility.isActive(player)) {
            WeakSpots.Spot spot = WeakSpots.get(player, target);
            boolean hit = spot != null && (segmentEnd == null
                    ? WeakSpots.rayHits(target, spot, from, dir, player.entityInteractionRange() + 2)
                    : WeakSpots.segmentHits(target, spot, from, segmentEnd));
            if (hit) {
                factor *= WeaknessInvestigationAbility.weakHitMultiplier(seq);
                WeakSpots.struck(player, target);
                player.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 0.7f);
                player.level().playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.35f, 1.6f);
            }
        }

        if (CullAbility.isActive(player) && target.distanceToSqr(player) < 48 * 48) {
            factor *= cull(player, target, seq);
        }
        return factor;
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!WeaknessInvestigationAbility.isActive(player)) return;
        event.setNewSpeed(event.getNewSpeed() * WeaknessInvestigationAbility.breakSpeedMultiplier(BeyonderData.getSequence(player)));
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        if (player.isCreative() || !WeaknessInvestigationAbility.isActive(player)) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos).is(Blocks.BARRIER) || !player.mayBuild() || !level.mayInteract(player, pos)) return;

        long now = level.getGameTime();
        BarrierStrike last = BARRIER_STRIKES.get(player.getUUID());
        if (last != null && now - last.tick() < 5) return;
        int hits = last != null && last.pos().equals(pos) && now - last.tick() <= BARRIER_STREAK ? last.hits() + 1 : 1;
        int seq = BeyonderData.getSequence(player);
        int needed = WeaknessInvestigationAbility.barrierStrikes(seq);
        Direction side = event.getFace() == null ? Direction.UP : event.getFace();
        Vec3 face = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.52));

        if (hits < needed) {
            BARRIER_STRIKES.put(player.getUUID(), new BarrierStrike(pos, hits, now));
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, face.x, face.y, face.z, 6, 0.15, 0.15, 0.15, 0.05);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1f, 0.6f + 0.25f * hits);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.weakness_investigation.barrier", hits, needed).withColor(0xFFd9ae5b));
            return;
        }
        BARRIER_STRIKES.remove(player.getUUID());
        shatterBarrier(level, pos, seq <= 2);
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4f, 0.5f);
        level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 0.6f);
    }

    private static void shatterBarrier(ServerLevel level, BlockPos pos, boolean wide) {
        ItemParticleOption shards = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.GLASS_PANE));
        List<BlockPos> broken = new ArrayList<>(List.of(pos));
        if (wide) {
            for (Direction dir : Direction.values()) {
                if (level.getBlockState(pos.relative(dir)).is(Blocks.BARRIER)) broken.add(pos.relative(dir));
            }
        }
        for (BlockPos at : broken) {
            level.removeBlock(at, false);
            level.sendParticles(shards, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.12);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SWINGS.remove(id);
        BARRIER_STRIKES.remove(id);
        CASTS.remove(id);
        WeakSpots.forget(id);
        CullMarks.forget(id);
    }
}
