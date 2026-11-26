package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

public final class ContractText {
    private ContractText() {}

    public static Component sentence(ContractAction action, Component a, Component b,
                                     @Nullable Component itemA, @Nullable Component itemB, @Nullable BlockPos pos,
                                     long seconds, ContractPenalty penalty, boolean unless,
                                     ChatFormatting nameFmt, ChatFormatting itemFmt, ChatFormatting timeFmt) {
        Component A = quote(a, nameFmt), B = quote(b, nameFmt);
        Component T = Component.literal(ContractRules.formatDuration(seconds)).withStyle(timeFmt);
        MutableComponent body = switch (action) {
            case EXCHANGE -> Component.translatable("contractnotary.sentence.exchange", A, item(itemA, itemFmt), B, item(itemB, itemFmt), T);
            case NOT_GO_NEAR -> Component.translatable("contractnotary.sentence.not_go_near", A,
                    pos == null ? Component.literal("?").withStyle(itemFmt)
                            : Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(itemFmt), B, T);
            default -> Component.translatable("contractnotary.sentence." + action.key(), A, B, T);
        };
        body.append(" ").append(Component.translatable("contractnotary.sentence.penalty", penalty.displayName()));
        if (unless) body.append(" ").append(Component.translatable("contractnotary.sentence.unless"));
        return body;
    }

    private static Component item(@Nullable Component item, ChatFormatting f) {
        return item == null ? Component.translatable("contractnotary.sentence.any_item").withStyle(f) : quote(item, f);
    }

    private static Component quote(Component c, ChatFormatting f) {
        return Component.literal("“").append(c).append("”").withStyle(f);
    }
}
