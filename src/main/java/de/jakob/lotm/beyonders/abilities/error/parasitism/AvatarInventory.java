package de.jakob.lotm.beyonders.abilities.error.parasitism;

import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class AvatarInventory implements Container {

    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    public static final int SIZE = EQUIPMENT.length + ParasiteHostData.STORAGE_SIZE;

    private final Mob body;
    private final ParasiteHostData data;
    private final UUID owner;
    private final UUID avatarId;
    private final int range;

    public AvatarInventory(Mob body, ParasiteHostData data, UUID owner, int range) {
        this.body = body;
        this.data = data;
        this.owner = owner;
        this.avatarId = data.avatarId;
        this.range = range;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < SIZE; i++) {
            if (!getItem(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        if (slot < EQUIPMENT.length) return body.getItemBySlot(EQUIPMENT[slot]);
        return data.storage.get(slot - EQUIPMENT.length);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        if (slot < EQUIPMENT.length) {
            ItemStack current = body.getItemBySlot(EQUIPMENT[slot]);
            if (current.isEmpty()) return ItemStack.EMPTY;
            ItemStack taken = current.split(amount);
            body.setItemSlot(EQUIPMENT[slot], current.isEmpty() ? ItemStack.EMPTY : current);
            return taken;
        }
        return ContainerHelper.removeItem(data.storage, slot - EQUIPMENT.length, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        if (slot < EQUIPMENT.length) {
            ItemStack current = body.getItemBySlot(EQUIPMENT[slot]);
            body.setItemSlot(EQUIPMENT[slot], ItemStack.EMPTY);
            return current;
        }
        return ContainerHelper.takeItem(data.storage, slot - EQUIPMENT.length);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot < EQUIPMENT.length) {
            body.setItemSlot(EQUIPMENT[slot], stack);
            if (!stack.isEmpty()) body.setGuaranteedDrop(EQUIPMENT[slot]);
            return;
        }
        data.storage.set(slot - EQUIPMENT.length, stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        if (!player.getUUID().equals(owner) || !body.isAlive() || body.isRemoved()) return false;
        ParasiteHostData current = ParasiteApi.hostData(body);
        if (current != data || !current.isDeepAvatar() || !avatarId.equals(current.avatarId)) return false;
        if (range < 0) return true;
        return player.level() == body.level() && player.distanceTo(body) <= range + 8;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < SIZE; i++) setItem(i, ItemStack.EMPTY);
    }
}
