package de.jakob.lotm.beyonders.abilities.mother.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FarmingProficiencyAbility extends PassiveAbility {
    private static FarmingProficiencyAbility instance;
    private static final int GROWTH_RADIUS = 7;

    public FarmingProficiencyAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 9));
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (entity instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) mend(stack);
            for (ItemStack stack : player.getInventory().offhand) mend(stack);
        }

        var random = serverLevel.getRandom();
        BlockPos origin = entity.blockPosition();
        for (int i = 0; i < 10; i++) {
            BlockPos pos = origin.offset(random.nextInt(GROWTH_RADIUS * 2 + 1) - GROWTH_RADIUS, random.nextInt(5) - 2,
                    random.nextInt(GROWTH_RADIUS * 2 + 1) - GROWTH_RADIUS);
            BlockState state = serverLevel.getBlockState(pos);
            if (!state.isRandomlyTicking() || !isGrowable(state)) continue;
            state.randomTick(serverLevel, pos, random);
            if (random.nextInt(3) == 0)
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.25, 0.2, 0.25, 0);
        }
    }

    private static void mend(ItemStack stack) {
        if (stack.getItem() instanceof HoeItem && stack.isDamaged()) stack.setDamageValue(0);
    }

    private static boolean isGrowable(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS)
                || state.is(Blocks.MELON_STEM) || state.is(Blocks.PUMPKIN_STEM) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.COCOA) || state.is(Blocks.NETHER_WART) || state.is(Blocks.BAMBOO) || state.is(Blocks.KELP);
    }

    private static boolean isHarvest(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        if (state.getBlock() instanceof NetherWartBlock) return state.getValue(NetherWartBlock.AGE) >= 3;
        if (state.getBlock() instanceof CocoaBlock) return state.getValue(CocoaBlock.AGE) >= 2;
        return state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN);
    }

    @SubscribeEvent
    public static void onHarvest(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof LivingEntity breaker) || !has(breaker) || !isHarvest(event.getState())) return;
        ServerLevel level = event.getLevel();
        List<ItemEntity> bonus = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            int extra = Math.max(1, stack.getCount() / 2);
            bonus.add(new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), stack.copyWithCount(extra)));
        }
        if (event.getState().getBlock() instanceof CropBlock && level.getRandom().nextFloat() < 0.4f) {
            ItemStack seed = event.getState().getBlock().getCloneItemStack(level, event.getPos(), event.getState());
            if (!seed.isEmpty()) {
                BlockPos pos = event.getPos();
                bonus.add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, seed.copyWithCount(1)));
            }
        }
        bonus.forEach(ItemEntity::setDefaultPickUpDelay);
        event.getDrops().addAll(bonus);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0);
    }
}
