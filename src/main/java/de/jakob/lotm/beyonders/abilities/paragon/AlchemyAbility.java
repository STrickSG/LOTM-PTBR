package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.item.custom.SpiritualityGemItem;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class AlchemyAbility extends Ability {
    private static final int COLOR = 0xFFF58E40;

    public AlchemyAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    private static Item transmuted(ItemStack stack) {
        if (stack.is(Items.COPPER_INGOT)) return Items.IRON_INGOT;
        if (stack.is(Items.IRON_INGOT)) return Items.GOLD_INGOT;
        return null;
    }

    private static boolean consumeGem(ServerPlayer player) {
        if (player.isCreative()) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof SpiritualityGemItem && i != Inventory.SLOT_OFFHAND) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        Item result = transmuted(offhand);
        if (result == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.alchemy.no_metal").withColor(COLOR));
            return;
        }
        if (!consumeGem(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.alchemy.no_gem").withColor(COLOR));
            return;
        }
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(result, offhand.getCount()));
        ((ServerLevel) level).sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1, player.getZ(), 20, 0.4, 0.4, 0.4, 0.1);
        level.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1f, 1.2f);
        ActingHandler.onActingEvent(player, "transmute_metal");
    }
}
