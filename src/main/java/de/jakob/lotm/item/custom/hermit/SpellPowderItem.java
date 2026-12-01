package de.jakob.lotm.item.custom.hermit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class SpellPowderItem extends Item {

    private final String spell;

    public SpellPowderItem(Properties properties, String spell) {
        super(properties);
        this.spell = spell;
    }

    public String spell() {
        return spell;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.lotmcraft.spell_powder.material",
                Component.translatable("ability.lotmcraft.hermit_spell." + spell)).withStyle(ChatFormatting.DARK_PURPLE));
    }
}
