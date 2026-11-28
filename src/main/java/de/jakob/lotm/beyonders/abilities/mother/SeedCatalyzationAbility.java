package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class SeedCatalyzationAbility extends SelectableAbility {
    private static final int GROWTH = 0, BURST = 1, RETURN = 2;

    public SeedCatalyzationAbility(String id) {
        super(id, 1.5f);
        hasOptimalDistance = false;
        canBeShared = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 1, 1, 2));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(400f, 300f, 220f, 160f, 110f, 80f, 50f, 25f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.seed_catalyzation.growth", "ability.lotmcraft.seed_catalyzation.burst_of_plants",
                "ability.lotmcraft.seed_catalyzation.return_to_ground"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case GROWTH -> growth(serverLevel, entity);
            case BURST -> burst(serverLevel, entity);
            case RETURN -> returnToGround(serverLevel, entity);
        }
    }

    private void growth(ServerLevel level, LivingEntity entity) {
        double radius = 4.5 * multiplier(entity);
        RandomSource random = level.getRandom();
        FxHandler.play(level, "seed_growth", entity.position().add(0, 0.15, 0), radius / 4.5);
        level.playSound(null, entity.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.5f, 0.9f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.2f, 1.1f);

        for (int dy = -1; dy <= 1; dy++) {
            for (BlockPos pos : AbilityUtil.getBlocksInCircle(level, entity.position().add(0, dy, 0), radius, 25)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(Blocks.SUGAR_CANE)) {
                    growColumn(level, pos, Blocks.SUGAR_CANE.defaultBlockState(), random);
                } else if (state.getBlock() instanceof BonemealableBlock plant) {
                    for (int i = 0; i < 2; i++) {
                        state = level.getBlockState(pos);
                        if (state.getBlock() instanceof BonemealableBlock again && again.isValidBonemealTarget(level, pos, state)
                                && again.isBonemealSuccess(level, random, pos, state))
                            again.performBonemeal(level, random, pos, state);
                    }
                } else continue;
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0);
            }
        }
    }

    private static void growColumn(ServerLevel level, BlockPos pos, BlockState plant, RandomSource random) {
        int height = random.nextInt(3) > 0 ? 1 : 2;
        for (int i = 1; i <= height && level.isEmptyBlock(pos.above(i)); i++) level.setBlockAndUpdate(pos.above(i), plant);
    }

    private void burst(ServerLevel level, LivingEntity entity) {
        ItemStack held = entity.getMainHandItem();
        List<ItemStack> harvest = new ArrayList<>(harvestOf(level, entity, held));
        if (harvest.isEmpty()) {
            MotherUtil.warn(entity, "ability.lotmcraft.seed_catalyzation.no_seed");
            return;
        }
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        int rolls = 4 + Math.max(0, 7 - seq) * 3;
        for (int i = 1; i < rolls; i++) harvest.addAll(harvestOf(level, entity, held));
        harvest = merge(harvest);
        if (!(entity instanceof Player player) || !player.getAbilities().instabuild) held.shrink(1);

        Vec3 hand = entity.getEyePosition().add(entity.getLookAngle().scale(0.7)).subtract(0, 0.35, 0);
        FxHandler.play(level, "burst_of_plants", hand, 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 1.2f, 0.8f);
        level.playSound(null, entity.blockPosition(), SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.PLAYERS, 1.2f, 1.0f);

        for (ItemStack stack : harvest) {
            if (entity instanceof Player player) {
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            } else if (entity instanceof Mob mob) {
                mob.spawnAtLocation(stack);
            }
        }
    }

    private static List<ItemStack> merge(List<ItemStack> stacks) {
        List<ItemStack> merged = new ArrayList<>();
        outer:
        for (ItemStack stack : stacks) {
            for (ItemStack existing : merged) {
                if (ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                    int move = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                    existing.grow(move);
                    stack.shrink(move);
                    if (stack.isEmpty()) continue outer;
                }
            }
            merged.add(stack.copy());
        }
        return merged;
    }

    private static List<ItemStack> harvestOf(ServerLevel level, LivingEntity entity, ItemStack seed) {
        if (seed.isEmpty()) return List.of();
        Item item = seed.getItem();
        BlockPos pos = entity.blockPosition();
        RandomSource random = level.getRandom();

        if (item == Items.MELON_SEEDS) return Block.getDrops(Blocks.MELON.defaultBlockState(), level, pos, null);
        if (item == Items.PUMPKIN_SEEDS) return List.of(new ItemStack(Items.PUMPKIN));
        if (item == Items.SWEET_BERRIES) return List.of(new ItemStack(Items.SWEET_BERRIES, 2 + random.nextInt(3)));
        if (item == Items.GLOW_BERRIES) return List.of(new ItemStack(Items.GLOW_BERRIES, 2 + random.nextInt(3)));
        if (item == Items.COCOA_BEANS) return Block.getDrops(Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2), level, pos, null);
        if (item == Items.NETHER_WART) return Block.getDrops(Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3), level, pos, null);
        if (item == Items.SUGAR_CANE || item == Items.CACTUS || item == Items.BAMBOO || item == Items.KELP)
            return List.of(new ItemStack(item, 3 + random.nextInt(3)));

        if (item instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            if (block instanceof CropBlock crop) return Block.getDrops(crop.getStateForAge(crop.getMaxAge()), level, pos, null);
            if (block instanceof SaplingBlock) {
                List<ItemStack> wood = new ArrayList<>();
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                Item log = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath().replace("_sapling", "_log")));
                wood.add(new ItemStack(log == Items.AIR ? Items.OAK_LOG : log, 4 + random.nextInt(4)));
                wood.add(new ItemStack(Items.STICK, 1 + random.nextInt(3)));
                wood.add(new ItemStack(item, 1 + random.nextInt(2)));
                if ((item == Items.OAK_SAPLING || item == Items.DARK_OAK_SAPLING) && random.nextFloat() < 0.5f) wood.add(new ItemStack(Items.APPLE));
                return wood;
            }
        }
        return List.of();
    }

    private void returnToGround(ServerLevel level, LivingEntity entity) {
        if (!BeyonderData.isGriefingEnabled(entity)) {
            MotherUtil.warn(entity, "ability.lotmcraft.mother.needs_griefing");
            return;
        }
        double radius = Math.min(14, 8 * multiplier(entity));
        Vec3 center = entity.position();
        List<BlockPos> plants = new ArrayList<>(AbilityUtil.getBlocksInSphereRadius(level, center, radius, true, false, false));
        plants.removeIf(pos -> !MotherUtil.isPlant(level.getBlockState(pos)));
        if (plants.isEmpty()) {
            MotherUtil.msg(entity, "ability.lotmcraft.seed_catalyzation.no_plants");
            return;
        }
        plants.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(center)));
        if (plants.size() > 1600) plants = plants.subList(0, 1600);

        FxHandler.play(level, "return_to_ground", center.add(0, 0.05, 0), radius / 8);
        level.playSound(null, entity.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.6f, 0.7f);

        int waves = 14;
        List<BlockPos> ordered = plants;
        int perWave = Math.max(1, (int) Math.ceil(ordered.size() / (double) waves));
        for (int w = 0; w < waves; w++) {
            int from = w * perWave, to = Math.min(ordered.size(), from + perWave);
            if (from >= to) break;
            List<BlockPos> wave = ordered.subList(from, to);
            ServerScheduler.scheduleDelayed(w, () -> {
                for (BlockPos pos : wave) {
                    if (MotherUtil.isPlant(level.getBlockState(pos))) level.destroyBlock(pos, true, entity);
                }
                if (!wave.isEmpty()) {
                    BlockPos p = wave.get(0);
                    level.playSound(null, p, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
                }
            }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
