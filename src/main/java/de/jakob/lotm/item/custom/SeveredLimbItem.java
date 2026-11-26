package de.jakob.lotm.item.custom;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import de.jakob.lotm.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;

public class SeveredLimbItem extends Item {
    private static final String TAG = "lotmcraft_severed_limb";

    public SeveredLimbItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(UUID owner, GameProfile profile, int part) {
        ItemStack stack = new ItemStack(ModItems.SEVERED_LIMB.get());
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", owner);
        tag.putInt("part", part);
        if (profile != null) {
            tag.putString("name", profile.getName());
            Property textures = profile.getProperties().get("textures").stream().findFirst().orElse(null);
            if (textures != null) {
                tag.putString("textures", textures.value());
                if (textures.signature() != null) tag.putString("signature", textures.signature());
            }
        }
        CompoundTag root = new CompoundTag();
        root.put(TAG, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return stack;
    }

    public static CompoundTag data(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag().getCompound(TAG);
    }

    public static int part(ItemStack stack) {
        return data(stack).getInt("part");
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = data(stack);
        Component part = Component.translatable("item.lotmcraft.severed_limb.part" + tag.getInt("part"));
        if (!tag.contains("name")) return part;
        return Component.translatable("item.lotmcraft.severed_limb.of", part, tag.getString("name"));
    }
}
