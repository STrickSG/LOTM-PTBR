package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.BlockExpiryData;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class NaturesDomainAbility extends Ability {
    private static final int BASE_RADIUS = 20, MAX_RADIUS = 120;
    private static final float GROWTH_PER_TICK = 0.55f;
    private static final int DURATION = 20 * 60;
    private static final int REGROW_TICKS = 20 * 4;
    private static final int CHECKS_PER_PASS = 4000;
    private static final float BASE_COST = 7000;

    private final Map<UUID, Integer> heldRadius = new ConcurrentHashMap<>();

    public NaturesDomainAbility(String id) {
        super(id, 75);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;
        canBeUsedByNPC = false;

        isHoldable(100000);
        hideHoldBar();
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return BASE_COST;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
    }

    private static float cost(int radius) {
        return BASE_COST * (0.6f + 0.4f * radius / BASE_RADIUS);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        int radius = Math.min(MAX_RADIUS, BASE_RADIUS + (int) (ticks * GROWTH_PER_TICK));
        heldRadius.put(entity.getUUID(), radius);
        if (ticks % 8 == 1) {
            FxHandler.play(level, "natures_domain_preview", entity.position().add(0, 0.08, 0), radius / 10.0);
            level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 0.8f, 0.6f + radius / 240f);
        }
        if (ticks % 4 == 1)
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.natures_domain.growing", radius).withColor(MotherUtil.COLOR));
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        int radius = heldRadius.getOrDefault(entity.getUUID(), BASE_RADIUS);
        heldRadius.remove(entity.getUUID());

        if (entity instanceof Player player && !player.isCreative()) {
            while (radius > BASE_RADIUS && BeyonderData.getSpirituality(player) < cost(radius)) radius -= 5;
            if (BeyonderData.getSpirituality(player) < cost(radius)) {
                MotherUtil.warn(entity, "ability.lotmcraft.mother.no_spirituality");
                return;
            }
            BeyonderData.reduceSpirituality(player, cost(radius));
        }
        entity.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), getCooldown(AbilityUtil.getSeqWithArt(entity, this)));
        AbilityCooldownComponent.syncToClient(entity);
        raise(level, entity, radius);
    }

    private void raise(ServerLevel level, LivingEntity entity, int radius) {
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        BlockPos center = entity.blockPosition();
        Random random = new Random();

        Map<Integer, List<BlockPos>> layers = new TreeMap<>();
        Map<BlockPos, BlockState> shell = new HashMap<>();
        double inner = (radius - 0.5) * (radius - 0.5), outer = (radius + 0.5) * (radius + 0.5);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double flat = dx * dx + dz * dz;
                if (flat > outer) continue;
                for (int dy = -1; dy <= radius; dy++) {
                    double d = flat + dy * dy;
                    if (d < inner || d > outer) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.isLoaded(pos)) continue;
                    BlockState here = level.getBlockState(pos);
                    if (!here.isAir() && !(griefing && here.canBeReplaced())) continue;
                    shell.put(pos, pick(dy, radius, random));
                    layers.computeIfAbsent(dy, k -> new ArrayList<>()).add(pos);
                }
            }
        }

        Vec3 base = Vec3.atBottomCenterOf(center);
        FxHandler.play(level, "natures_domain", base, Math.min(3.0, radius / 6.5));
        level.playSound(null, center, SoundEvents.AZALEA_PLACE, SoundSource.PLAYERS, 3f, 0.5f);
        level.playSound(null, center, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 3f, 0.4f);
        int bursts = Math.min(48, 12 + radius / 3);
        for (int i = 0; i < bursts; i++) {
            double a = i * Math.PI * 2 / bursts;
            FxHandler.play(level, "natures_domain_rim", base.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), 1);
        }

        long expireAt = level.getGameTime() + DURATION;
        int delay = 0;
        for (List<BlockPos> layer : layers.values()) {
            List<BlockPos> grow = layer;
            ServerScheduler.scheduleDelayed(delay, () -> {
                for (BlockPos pos : grow) place(level, pos, shell.get(pos), expireAt, false);
                level.playSound(null, grow.get(0), SoundEvents.CAVE_VINES_PLACE, SoundSource.BLOCKS, 1.5f, 0.6f);
            }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(Vec3.atCenterOf(center), level)));
            delay += radius > 60 ? 1 : 2;
        }

        watch(level, entity, center, radius, shell, expireAt);
        MotherUtil.msg(entity, "ability.lotmcraft.natures_domain.raised", DURATION / 20);
    }

    private static BlockState pick(int dy, int radius, Random random) {
        float h = (dy + 1) / (float) (radius + 1);
        float roll = random.nextFloat();
        if (roll < 0.18f) return List.of(ModBlocks.NATURES_DOMAIN_WHEAT, ModBlocks.NATURES_DOMAIN_MUSHROOM, ModBlocks.NATURES_DOMAIN_LEAVES)
                .get(random.nextInt(3)).get().defaultBlockState();
        if (h < 0.3f) return ModBlocks.NATURES_DOMAIN_WHEAT.get().defaultBlockState();
        if (h < 0.65f) return ModBlocks.NATURES_DOMAIN_MUSHROOM.get().defaultBlockState();
        return ModBlocks.NATURES_DOMAIN_LEAVES.get().defaultBlockState();
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState block, long expireAt, boolean regrow) {
        if (!level.isLoaded(pos)) return;
        BlockState here = level.getBlockState(pos);
        if (!here.isAir() && !here.canBeReplaced()) return;
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) return;
        level.setBlock(pos, block, Block.UPDATE_ALL);
        long remaining = expireAt - level.getGameTime();
        if (remaining > 0) BlockExpiryData.get(level).schedule(level, pos, remaining);
        if (regrow) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
    }

    private static void watch(ServerLevel level, LivingEntity caster, BlockPos center, int radius, Map<BlockPos, BlockState> shell, long expireAt) {
        List<Map.Entry<BlockPos, BlockState>> entries = new ArrayList<>(shell.entrySet());
        Map<BlockPos, Long> brokenSince = new HashMap<>();
        int[] cursor = {0};
        ServerScheduler.scheduleUntil(level, () -> {
            long now = level.getGameTime();
            int checks = Math.min(CHECKS_PER_PASS, entries.size());
            for (int k = 0; k < checks; k++) {
                Map.Entry<BlockPos, BlockState> entry = entries.get(cursor[0]);
                cursor[0] = (cursor[0] + 1) % entries.size();
                BlockPos pos = entry.getKey();
                if (!level.isLoaded(pos) || level.getBlockState(pos).is(entry.getValue().getBlock())) {
                    brokenSince.remove(pos);
                    continue;
                }
                if (!level.getBlockState(pos).isAir()) continue;
                long since = brokenSince.computeIfAbsent(pos, p -> now);
                if (now - since >= REGROW_TICKS) {
                    place(level, pos, entry.getValue(), expireAt, true);
                    brokenSince.remove(pos);
                    if (level.random.nextInt(4) == 0) level.playSound(null, pos, SoundEvents.CAVE_VINES_PLACE, SoundSource.BLOCKS, 1f, 1.1f);
                }
            }
        }, 5, () -> FxHandler.play(level, "natures_domain_wither", Vec3.atBottomCenterOf(center), Math.min(3.0, radius / 6.5)),
                () -> entries.isEmpty() || level.getGameTime() >= expireAt - 2,
                () -> AbilityUtil.getTimeInArea(caster, new Location(Vec3.atCenterOf(center), level)));
    }
}
