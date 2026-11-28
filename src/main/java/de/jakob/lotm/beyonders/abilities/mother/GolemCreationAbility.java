package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.mother.MotherGolemEntity;
import de.jakob.lotm.entity.custom.mother.MotherGolemEntity.Variant;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.*;
import java.util.function.Predicate;

public class GolemCreationAbility extends Ability {
    private static final String KIND = "golem";
    private static final int STRONG_GOLEMS = 3;

    private static final Map<Variant, Predicate<ItemStack>> MATERIALS = new EnumMap<>(Variant.class);
    private static final Map<Variant, Predicate<BlockState>> BLOCKS = new EnumMap<>(Variant.class);
    private static final Map<Variant, BlockPattern> PATTERNS = new EnumMap<>(Variant.class);

    static {
        MATERIALS.put(Variant.COBBLESTONE, s -> s.is(Items.COBBLESTONE) || s.is(Items.COBBLED_DEEPSLATE) || s.is(Items.MOSSY_COBBLESTONE));
        MATERIALS.put(Variant.MUD, s -> s.is(Items.DIRT) || s.is(Items.COARSE_DIRT) || s.is(Items.ROOTED_DIRT) || s.is(Items.MUD) || s.is(Items.PACKED_MUD));
        MATERIALS.put(Variant.STEEL, s -> s.is(Items.IRON_INGOT) || s.is(Items.IRON_BLOCK));
        MATERIALS.put(Variant.MAGMA, s -> s.is(Items.MAGMA_BLOCK));
        MATERIALS.put(Variant.ORE, s -> s.is(Tags.Items.ORES));
        MATERIALS.put(Variant.VERDANT, s -> s.is(ItemTags.LOGS) || s.is(ItemTags.LEAVES) || s.is(Items.MOSS_BLOCK));

        BLOCKS.put(Variant.COBBLESTONE, s -> s.is(Blocks.COBBLESTONE) || s.is(Blocks.COBBLED_DEEPSLATE) || s.is(Blocks.MOSSY_COBBLESTONE));
        BLOCKS.put(Variant.MUD, s -> s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.MUD) || s.is(Blocks.PACKED_MUD));
        BLOCKS.put(Variant.STEEL, s -> s.is(Blocks.IRON_BLOCK));
        BLOCKS.put(Variant.MAGMA, s -> s.is(Blocks.MAGMA_BLOCK));
        BLOCKS.put(Variant.ORE, s -> s.is(Tags.Blocks.ORES));
        BLOCKS.put(Variant.VERDANT, s -> s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.MOSS_BLOCK));

        Predicate<BlockState> head = s -> s.is(Blocks.CARVED_PUMPKIN) || s.is(Blocks.JACK_O_LANTERN) || s.is(Blocks.PUMPKIN);
        for (Variant v : Variant.values()) {
            Predicate<BlockState> body = BLOCKS.get(v);
            PATTERNS.put(v, BlockPatternBuilder.start()
                    .aisle("~^~", "###", "~#~")
                    .where('^', BlockInWorld.hasState(head::test))
                    .where('#', BlockInWorld.hasState(body::test))
                    .where('~', b -> b.getState().isAir() || b.getState().canBeReplaced())
                    .build());
        }
    }

    public GolemCreationAbility(String id) {
        super(id, 10);
        hasOptimalDistance = false;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2600f, 1800f, 1400f, 1100f, 800f, 550f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    public float getSpiritualityCost() {
        return 550;
    }

    private static int limit(int seq) {
        return seq <= 2 ? 9 : seq == 3 ? 6 : seq == 4 ? 4 : 3;
    }

    private static List<Variant> allowed(int seq) {
        List<Variant> variants = new ArrayList<>(List.of(Variant.COBBLESTONE));
        if (seq <= 4) variants.addAll(List.of(Variant.MUD, Variant.STEEL));
        if (seq <= 2) variants.addAll(List.of(Variant.VERDANT, Variant.MAGMA, Variant.ORE));
        return variants;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);

        List<LivingEntity> golems = MotherUtil.servants(entity, KIND);
        if (golems.size() >= limit(seq)) {
            MotherUtil.warn(entity, "ability.lotmcraft.golem_creation_ability.limit", limit(seq));
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }

        Variant variant = null;
        Vec3 spawn = null;

        BlockPos looked = AbilityUtil.getTargetBlock(entity, 6);
        if (looked != null) {
            for (Variant v : allowed(seq)) {
                BlockPattern.BlockPatternMatch match = findPattern(serverLevel, looked, PATTERNS.get(v));
                if (match == null) continue;
                BlockPos base = match.getBlock(1, 2, 0).getPos();
                CarvedPumpkinBlock.clearPatternBlocks(serverLevel, match);
                variant = v;
                spawn = Vec3.atBottomCenterOf(base);
                break;
            }
        }

        if (variant == null) {
            variant = takeFromInventory(entity, seq);
            if (variant == null) {
                MotherUtil.warn(entity, "ability.lotmcraft.golem_creation_ability.no_material");
                if (entity instanceof Player player) AbilityUtil.refund(player, this);
                return;
            }
            Vec3 ahead = entity.position().add(entity.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
            BlockPos ground = BlockPos.containing(ahead);
            for (int i = 0; i < 4 && serverLevel.getBlockState(ground.below()).getCollisionShape(serverLevel, ground.below()).isEmpty(); i++)
                ground = ground.below();
            spawn = Vec3.atBottomCenterOf(ground);
        }

        int strongTier = seq <= 2 ? 2 : seq == 3 ? 1 : 0;
        long strong = golems.stream().filter(g -> g instanceof MotherGolemEntity golem && golem.getTier() >= Math.max(1, strongTier)).count();
        int tier = strongTier > 0 && strong < STRONG_GOLEMS ? strongTier : 0;

        MotherGolemEntity golem = MotherGolemEntity.create(serverLevel, variant, tier, seq <= 4);
        golem.moveTo(spawn.x, spawn.y, spawn.z, entity.getYRot() + 180, 0);
        serverLevel.addFreshEntity(golem);
        MotherUtil.makeServant(golem, entity, KIND);

        FxHandler.play(serverLevel, "golem_awaken", spawn.add(0, 0.05, 0), golem.getScale());
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, variant.boulder()), spawn.x, spawn.y + 1.4, spawn.z, 60, 0.5, 1.0, 0.5, 0.1);
        serverLevel.playSound(null, golem.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.4f, 0.6f);
        serverLevel.playSound(null, golem.blockPosition(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1.4f, 0.6f);
        MotherUtil.msg(entity, tier > 0 ? "ability.lotmcraft.golem_creation_ability.created_strong" : "ability.lotmcraft.golem_creation_ability.created",
                golems.size() + 1, limit(seq));
    }

    private static BlockPattern.BlockPatternMatch findPattern(ServerLevel level, BlockPos around, BlockPattern pattern) {
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-2, -2, -2), around.offset(2, 2, 2))) {
            BlockPattern.BlockPatternMatch match = pattern.find(level, pos);
            if (match != null) return match;
        }
        return null;
    }

    private static Variant takeFromInventory(LivingEntity entity, int seq) {
        if (!(entity instanceof Player player)) return Variant.COBBLESTONE;
        if (player.getAbilities().instabuild) {
            for (Variant v : allowed(seq)) if (MATERIALS.get(v).test(player.getMainHandItem())) return v;
            return Variant.COBBLESTONE;
        }
        Inventory inventory = player.getInventory();
        if (count(inventory, s -> s.is(Items.PUMPKIN) || s.is(Items.CARVED_PUMPKIN) || s.is(Items.JACK_O_LANTERN)) < 1) return null;

        List<Variant> order = new ArrayList<>(allowed(seq));
        for (Variant v : allowed(seq)) {
            if (MATERIALS.get(v).test(player.getMainHandItem())) {
                order.remove(v);
                order.add(0, v);
            }
        }
        for (Variant v : order) {
            if (count(inventory, MATERIALS.get(v)) < 4) continue;
            take(inventory, MATERIALS.get(v), 4);
            take(inventory, s -> s.is(Items.PUMPKIN) || s.is(Items.CARVED_PUMPKIN) || s.is(Items.JACK_O_LANTERN), 1);
            return v;
        }
        return null;
    }

    private static int count(Inventory inventory, Predicate<ItemStack> filter) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (filter.test(stack)) total += stack.getCount();
        }
        return total;
    }

    private static void take(Inventory inventory, Predicate<ItemStack> filter, int amount) {
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!filter.test(stack)) continue;
            int used = Math.min(amount, stack.getCount());
            stack.shrink(used);
            amount -= used;
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && MotherUtil.countServants(entity, KIND) < 2;
    }
}
