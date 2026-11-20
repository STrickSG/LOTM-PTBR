package de.jakob.lotm.dimension.forsaken_land;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class ForsakenDarkness {

    private ForsakenDarkness() {}

    public static final int GRACE_TICKS = 100;

    public static final int DARKNESS_PATHWAY_GRACE_MULTIPLIER = 3;

    public static final int MIN_BLOCK_LIGHT = 6;

    public static final int SPAWN_DARKNESS = 3;

    public static boolean isLit(LivingEntity entity) {
        Level level = entity.level();
        if (entity.isOnFire()) return true;
        if (de.jakob.lotm.story.engine.StoryLight.protects(entity)) return true;
        if (blockLight(level, entity.blockPosition()) >= MIN_BLOCK_LIGHT) return true;
        if (blockLight(level, BlockPos.containing(entity.getEyePosition())) >= MIN_BLOCK_LIGHT) return true;
        return emitsLight(entity.getMainHandItem()) || emitsLight(entity.getOffhandItem());
    }

    public static int blockLight(Level level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos);
    }

    @SuppressWarnings("deprecation")
    public static boolean emitsLight(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ForsakenLand.LIGHT_SOURCES)) return true;
        return stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock().defaultBlockState().getLightEmission() >= MIN_BLOCK_LIGHT;
    }

    public static boolean isExempt(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    public static int graceTicks(boolean darknessPathway) {
        return darknessPathway ? GRACE_TICKS * DARKNESS_PATHWAY_GRACE_MULTIPLIER : GRACE_TICKS;
    }
}
