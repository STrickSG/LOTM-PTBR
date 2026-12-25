package de.jakob.lotm.item.custom;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.life.MoonLifeBody;
import de.jakob.lotm.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;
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

    public static ItemStack sealed(Player owner, int part, UUID limb) {
        ItemStack stack = create(owner.getUUID(), owner.getGameProfile(), part);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = data == null ? new CompoundTag() : data.copyTag();
        CompoundTag tag = root.getCompound(TAG);
        tag.putUUID("moon_seal", limb);
        root.put(TAG, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.lotmcraft.severed_limb.sealed")
                .withStyle(st -> st.withItalic(false).withColor(0xC41E32)))));
        return stack;
    }

    public static UUID seal(ItemStack stack) {
        CompoundTag tag = data(stack);
        return tag.hasUUID("moon_seal") ? tag.getUUID("moon_seal") : null;
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        UUID limb = seal(entity.getItem());
        if (limb == null || !(entity.level() instanceof ServerLevel level)) return;
        UUID owner = data(entity.getItem()).getUUID("owner");
        if (MoonLifeBody.destroyLimb(level.getServer(), owner, limb)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
            if (player != null) MoonUtil.msg(player, 0xC41E32, "lotm.moon.life.limb_destroyed");
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 40 != 0) return;
        UUID limb = seal(stack);
        if (limb == null) return;
        UUID owner = data(stack).getUUID("owner");
        if (!MoonLifeBody.limbAlive(level.getServer(), owner, limb)) stack.setCount(0);
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = data(stack);
        Component part = Component.translatable("item.lotmcraft.severed_limb.part" + tag.getInt("part"));
        if (!tag.contains("name")) return part;
        return Component.translatable("item.lotmcraft.severed_limb.of", part, tag.getString("name"));
    }
}
