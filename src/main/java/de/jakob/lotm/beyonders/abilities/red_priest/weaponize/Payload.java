package de.jakob.lotm.beyonders.abilities.red_priest.weaponize;

import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.state.BlockState;

public enum Payload {
    TNT, LAVA, FIRE_CHARGE, ARROW, DENSE, LIGHT;

    public static Payload of(ItemStack stack) {
        if (stack.is(Items.TNT)) return TNT;
        if (stack.is(Items.LAVA_BUCKET)) return LAVA;
        if (stack.is(Items.FIRE_CHARGE)) return FIRE_CHARGE;
        if (stack.getItem() instanceof ArrowItem) return ARROW;
        return density(stack) >= 1.5f ? DENSE : LIGHT;
    }

    private static float density(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem) {
            BlockState state = blockItem.getBlock().defaultBlockState();
            return state.getBlock().defaultDestroyTime();
        }
        if (stack.getItem() instanceof TieredItem || stack.getItem() instanceof TridentItem) return 3f;
        if (stack.is(Items.IRON_INGOT) || stack.is(Items.GOLD_INGOT) || stack.is(Items.NETHERITE_INGOT) || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.ANVIL) || stack.is(Items.DIAMOND) || stack.is(Items.EMERALD)) return 3f;
        return 0.5f;
    }

    public static float weight(ItemStack stack) {
        Payload payload = of(stack);
        return switch (payload) {
            case TNT, LAVA -> 1.2f;
            case FIRE_CHARGE -> 1.0f;
            case ARROW -> 1.4f;
            case DENSE -> Math.min(2.4f, 1.1f + Math.min(density(stack), 50f) / 12f);
            case LIGHT -> 0.75f;
        };
    }

    public double gravity() {
        return switch (this) {
            case ARROW -> 0.03;
            case LIGHT, FIRE_CHARGE -> 0.04;
            default -> 0.05;
        };
    }
}
