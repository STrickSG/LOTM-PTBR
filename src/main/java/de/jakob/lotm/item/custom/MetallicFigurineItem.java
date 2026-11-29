package de.jakob.lotm.item.custom;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MetallicFigurineItem extends Item {

    private static final String TAG = "lotm_infusion";

    public record Infusion(String pathway, int sequence) {
    }

    public MetallicFigurineItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static Infusion infusion(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(TAG)) return null;
        CompoundTag tag = data.copyTag().getCompound(TAG);
        return new Infusion(tag.getString("pathway"), tag.getInt("sequence"));
    }

    public static ItemStack infused(ItemStack figurine, String pathway, int sequence) {
        ItemStack out = figurine.copyWithCount(1);
        CompoundTag tag = new CompoundTag();
        tag.putString("pathway", pathway);
        tag.putInt("sequence", sequence);
        CustomData.update(DataComponents.CUSTOM_DATA, out, root -> root.put(TAG, tag));
        out.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
        return out;
    }

    private static Component sequenceName(Infusion infusion) {
        PathwayInfos infos = BeyonderData.pathwayInfos.get(infusion.pathway());
        String raw = infos == null ? "" : infos.getRawSequenceName(infusion.sequence());
        return raw.isEmpty() ? Component.literal(infusion.pathway()) : Component.translatable("lotm.sequence." + raw);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        Infusion infusion = infusion(stack);
        if (infusion == null) return super.getName(stack);
        return Component.translatable("item.lotmcraft.metallic_figurine.infused", sequenceName(infusion));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return infusion(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        Infusion infusion = infusion(stack);
        if (infusion == null) {
            tooltip.add(Component.translatable("item.lotmcraft.metallic_figurine.tooltip").withStyle(ChatFormatting.GRAY));
            return;
        }
        PathwayInfos infos = BeyonderData.pathwayInfos.get(infusion.pathway());
        int color = infos == null ? 0xAAAAAA : infos.color() & 0xFFFFFF;
        tooltip.add(Component.translatable("item.lotmcraft.metallic_figurine.infused_tooltip", sequenceName(infusion), infusion.sequence())
                .withColor(color));
    }
}
