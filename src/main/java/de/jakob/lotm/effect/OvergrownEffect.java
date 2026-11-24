package de.jakob.lotm.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class OvergrownEffect extends MobEffect {
    private static final Item[] HARVEST = {Items.WHEAT, Items.APPLE, Items.CARROT, Items.POTATO, Items.BEETROOT,
            Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.WHEAT_SEEDS, Items.POISONOUS_POTATO, Items.PUMPKIN};

    public OvergrownEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return true;
        int growEvery = Math.max(6, 16 - amplifier * 4);
        int shedEvery = Math.max(20, 44 - amplifier * 8);

        if (entity instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) return true;
            Inventory inventory = player.getInventory();
            if (entity.tickCount % growEvery == 0) {
                ItemStack harvest = new ItemStack(HARVEST[entity.getRandom().nextInt(HARVEST.length)], 1 + entity.getRandom().nextInt(3));
                if (!inventory.add(harvest)) player.drop(harvest, true, false);
            }
            if (entity.tickCount % shedEvery == 0) {
                List<Integer> filled = new ArrayList<>();
                for (int slot = 0; slot < inventory.items.size(); slot++) {
                    if (!inventory.items.get(slot).isEmpty()) filled.add(slot);
                }
                if (!filled.isEmpty()) {
                    int slot = filled.get(entity.getRandom().nextInt(filled.size()));
                    ItemStack shed = inventory.removeItemNoUpdate(slot);
                    player.drop(shed, true, false);
                    level.playSound(null, player.blockPosition(), SoundEvents.BIG_DRIPLEAF_TILT_DOWN, SoundSource.PLAYERS, 0.8f, 0.7f);
                }
            }
        } else if (entity instanceof Mob mob && entity.tickCount % shedEvery == 0) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack held = mob.getItemBySlot(slot);
                if (held.isEmpty()) continue;
                mob.spawnAtLocation(held.copy());
                mob.setItemSlot(slot, ItemStack.EMPTY);
                break;
            }
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
