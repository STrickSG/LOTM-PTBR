package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ReshapingEnvironmentAbility extends Ability {
    private static final int PULSE = 4;
    private final Map<UUID, Double> reached = new ConcurrentHashMap<>();
    private final Map<UUID, Vec3> centers = new ConcurrentHashMap<>();

    public ReshapingEnvironmentAbility(String id) {
        super(id, 6);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeShared = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(220f, 320f));

        isHoldable(100000);
        hideHoldBar();
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 320;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
    }

    private double maxRadius(LivingEntity entity) {
        return Math.min(22, 12 * Math.max(1, multiplier(entity) / 2));
    }

    @Nullable
    private static BlockState material(ItemStack held) {
        if (held.is(Items.WATER_BUCKET)) return Blocks.WATER.defaultBlockState();
        if (held.is(Items.LAVA_BUCKET)) return Blocks.LAVA.defaultBlockState();
        if (held.is(Items.POWDER_SNOW_BUCKET)) return Blocks.POWDER_SNOW.defaultBlockState();
        if (held.getItem() instanceof BlockItem item) {
            BlockState state = item.getBlock().defaultBlockState();
            if (state.hasBlockEntity() || state.isAir()) return null;
            return state;
        }
        return null;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        UUID id = entity.getUUID();
        if (!reached.containsKey(id)) {
            if (!BeyonderData.isGriefingEnabled(entity)) {
                if (ticks % 20 == 1) MotherUtil.warn(entity, "ability.lotmcraft.mother.needs_griefing");
                return;
            }
            if (material(entity.getMainHandItem()) == null) {
                if (ticks % 20 == 1) MotherUtil.warn(entity, "ability.lotmcraft.reshaping_environment_ability.no_block");
                return;
            }
            reached.put(id, 0.0);
            centers.put(id, entity.position());
            FxHandler.play(level, "reshape_begin", entity.position().add(0, 0.05, 0), 1);
            level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.PLAYERS, 1.4f, 0.7f);
        }
        if (ticks % PULSE != 0) return;

        BlockState material = material(entity.getMainHandItem());
        if (material == null) return;

        double from = reached.get(id);
        double max = maxRadius(entity);
        if (from >= max) return;
        double to = Math.min(max, from + 0.75);

        if (entity instanceof Player player && !player.isCreative()) {
            int seq = AbilityUtil.getSeqWithArt(entity, this);
            float cost = spiritualityCost(seq) * 0.08f;
            if (BeyonderData.getSpirituality(player) < cost) {
                MotherUtil.warn(entity, "ability.lotmcraft.mother.no_spirituality");
                return;
            }
            BeyonderData.reduceSpirituality(player, cost);
        }

        reached.put(id, to);
        reshapeShell(level, entity, centers.get(id), from, to, material);
        FxHandler.play(level, "reshape_wave", centers.get(id).add(0, 0.05, 0), Math.max(0.5, to / 6));
        if (ticks % (PULSE * 3) == 0)
            level.playSound(null, entity.blockPosition(), material.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.6f, 0.6f);
    }

    private static void reshapeShell(ServerLevel level, LivingEntity entity, Vec3 center, double from, double to, BlockState material) {
        BlockPos origin = BlockPos.containing(center);
        int r = (int) Math.ceil(to);
        int feetY = origin.getY();
        boolean fluid = !material.getFluidState().isEmpty();
        Random random = new Random();
        int particles = 0;

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist <= from || dist > to) continue;
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.isLoaded(pos)) continue;
                    if (Math.abs(dx) <= (fluid ? 2 : 1) && Math.abs(dz) <= (fluid ? 2 : 1) && dy >= (fluid ? -1 : 0) && dy <= 2) continue;

                    BlockState current = level.getBlockState(pos);
                    boolean floor = dy == -1 && current.isAir();
                    if (current.isAir() && !floor) continue;
                    if (!current.isAir() && (current.getDestroySpeed(level, pos) < 0 || current.hasBlockEntity())) continue;
                    if (current == material) continue;

                    level.setBlock(pos, material, Block.UPDATE_CLIENTS);
                    if (particles < 24 && random.nextInt(12) == 0) {
                        particles++;
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, material), pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.02);
                    }
                }
            }
        }
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        Double done = reached.remove(entity.getUUID());
        centers.remove(entity.getUUID());
        if (done != null && done > 0) {
            entity.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), getCooldown(AbilityUtil.getSeqWithArt(entity, this)));
            de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(entity);
            level.playSound(null, entity.blockPosition(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1.2f, 0.5f);
        }
    }
}
