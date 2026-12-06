package de.jakob.lotm.beyonders.potions;

import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.corruption.characteristic.ForeignCharacteristics;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class BeyonderCharacteristicItem extends Item {

    private final String pathway;
    private final int sequence;

    public BeyonderCharacteristicItem(Properties properties, String pathway, int sequence) {
        super(properties);

        this.pathway = pathway;
        this.sequence = sequence;
    }

    public String getPathway() {
        return pathway;
    }

    public int getSequence() {
        return sequence;
    }

    @Override
    public @NotNull Component getName(ItemStack stack) {
        // One translatable format keeps the word order right in every language ("Seer Beyonder Characteristic")
        String sequenceName = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace("_characteristic", "");
        return Component.translatable("lotm.beyonder_characteristic.named", Component.translatable("lotm.sequence." + sequenceName)).append(
                Component.literal(" (").append(Component.translatable("lotm.sequence")).append(Component.literal(" " + getSequence() + ")")));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.getAge() >= stack.getEntityLifespan(entity.level()) - 1) return false;
        entity.setInvulnerable(true);
        entity.setUnlimitedLifetime();
        return false;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(level.isClientSide) return InteractionResultHolder.success(stack);
        var item = stack.getItem();
        if(!(item instanceof BeyonderCharacteristicItem beChar)) return InteractionResultHolder.fail(stack);
        if(ControllingUtils.isControlling(player))return InteractionResultHolder.fail(stack);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.fail(stack);
        if (ForeignCharacteristics.isBorrowingSequence(serverPlayer)) return InteractionResultHolder.fail(stack);
        if (!ForeignCharacteristics.isFullyDigested(serverPlayer)) return InteractionResultHolder.fail(stack);
        int seq = beChar.getSequence();
        String path = beChar.getPathway();

        // um Anjo (Seq 1) consome a de Sequência 1 de um caminho vizinho: não muda de caminho,
        // só ganha as habilidades e passivas dessa Sequência do vizinho (e o peso dela na corrupção)
        if (seq == 1 && player instanceof net.minecraft.server.level.ServerPlayer sp
                && de.jakob.lotm.addons.characteristics.NeighborCharacteristics.canAbsorb(sp, path)
                && BeyonderData.getDigestionProgress(player) == 1.0) {
            de.jakob.lotm.addons.characteristics.NeighborCharacteristics.add(sp, path);
            BeyonderData.setDigestionProgress(player, 0);
            player.setItemInHand(hand, ItemStack.EMPTY);
            return InteractionResultHolder.success(ItemStack.EMPTY);
        }

        boolean withinRank = seq >= BeyonderData.getSequence(player) && seq >= 1;
        if (withinRank && PathwayConflicts.matchesHistory(serverPlayer, path, seq)) {
            var stacks = BeyonderData.getCharStacks(player);
            BeyonderData.setCharStack(player, (stacks[seq] + 1), seq, true);
            BeyonderData.setDigestionProgress(player, 0);
            CorruptedCharacteristics.absorb(serverPlayer, stack);
            player.setItemInHand(hand, ItemStack.EMPTY);
            return InteractionResultHolder.success(ItemStack.EMPTY);
        }
        if (path.equals(BeyonderData.getPathway(player))) {
            if (!withinRank) return InteractionResultHolder.fail(stack);
            PathwayConflicts.onOwnCharacteristic(serverPlayer, path, seq);
            BeyonderData.setDigestionProgress(player, 0);
            CorruptedCharacteristics.absorb(serverPlayer, stack);
            player.setItemInHand(hand, ItemStack.EMPTY);
            return InteractionResultHolder.success(ItemStack.EMPTY);
        }

        ItemStack consumedCharacteristic = stack.copyWithCount(1);
        player.setItemInHand(hand, ItemStack.EMPTY);
        if (ForeignCharacteristics.tryEat(serverPlayer, consumedCharacteristic, path, seq) == ForeignCharacteristics.Result.EATEN) {
            return InteractionResultHolder.success(ItemStack.EMPTY);
        }
        if (player.isAlive()) player.setItemInHand(hand, stack);
        return InteractionResultHolder.fail(stack);
    }
}