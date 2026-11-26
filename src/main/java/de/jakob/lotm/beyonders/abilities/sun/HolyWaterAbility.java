package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.sun.holy_water.ModHolyWater;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class HolyWaterAbility extends SelectableAbility {

    private static final int BLESS = 0, SANCTIFY = 1;
    private static final int SANCTIFY_SEQUENCE = 4;
    private static final double REACH = 24;

    public HolyWaterAbility(String id) {
        super(id, 0.2f);
        canBeUsedByNPC = false;
        baseDamage = 1f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 7);
    }

    @Override
    protected float getSpiritualityCost() {
        return 80;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.holy_water.bless", "ability.lotmcraft.holy_water.sanctify"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= SANCTIFY_SEQUENCE ? all : new String[]{all[BLESS]};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        if (selectedAbility == SANCTIFY) sanctify(serverLevel, player);
        else bless(serverLevel, player);
    }

    private void bless(ServerLevel level, ServerPlayer player) {
        InteractionHand hand = isPotion(player.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : isPotion(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (hand == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.holy_water_ability.no_item_in_hand").withColor(getColorForPathway("sun")));
            return;
        }
        level.playSound(null, BlockPos.containing(player.position()), SoundEvents.BEACON_ACTIVATE, player.getSoundSource(), .5f, .5f);
        ItemStack held = player.getItemInHand(hand);
        ItemStack holy = new ItemStack(held.is(Items.POTION) ? Items.POTION : Items.SPLASH_POTION);
        int sunColor = getColorForPathway("sun");
        holy.set(DataComponents.CUSTOM_NAME, Component.translatable("lotmcraft.holy_water_ability.item").withColor(sunColor));
        holy.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.of(Potions.AWKWARD), Optional.of(sunColor),
                List.of(new MobEffectInstance(ModEffects.PURIFICATION, 60, (int) baseDamage))));
        player.setItemInHand(hand, holy);
    }

    private static boolean isPotion(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION);
    }

    private int maxBlocks(ServerPlayer player) {
        int seq = AbilityUtil.getSeqWithArt(player, this);
        return 128 << Math.max(0, SANCTIFY_SEQUENCE - seq);
    }

    private void sanctify(ServerLevel level, ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(Items.WATER_BUCKET)) {
                player.setItemInHand(hand, new ItemStack(ModHolyWater.BUCKET.get()));
                level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1f, 1.4f);
                FxHandler.playOnBody(level, "holy_water_sanctify_bucket", player);
                return;
            }
        }

        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() != HitResult.Type.BLOCK || !isWaterSource(level.getFluidState(hit.getBlockPos()))) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.holy_water.no_water").withColor(getColorForPathway("sun")));
            return;
        }

        List<BlockPos> converted = floodSanctify(level, hit.getBlockPos(), maxBlocks(player));
        if (!player.hasInfiniteMaterials()) BeyonderData.reduceSpirituality(player, converted.size() * 0.5f);

        Vec3 center = Vec3.atCenterOf(hit.getBlockPos()).add(0, .45, 0);
        FxHandler.play(level, "holy_water_sanctify", center, Math.min(3, 1 + converted.size() / 128.0));
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.6f, 1.3f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, .8f);
    }

    private static boolean isWaterSource(FluidState state) {
        return state.isSource() && state.is(FluidTags.WATER) && state.getType() != ModHolyWater.SOURCE.get();
    }

    private static List<BlockPos> floodSanctify(ServerLevel level, BlockPos start, int max) {
        List<BlockPos> done = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && done.size() < max) {
            BlockPos pos = queue.poll();
            if (!level.getBlockState(pos).is(Blocks.WATER) || !isWaterSource(level.getFluidState(pos))) continue;
            level.setBlock(pos, ModHolyWater.BLOCK.get().defaultBlockState(), 2);
            done.add(pos);
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (seen.add(next) && next.distSqr(start) < 64 * 64) queue.add(next);
            }
        }
        return done;
    }
}
