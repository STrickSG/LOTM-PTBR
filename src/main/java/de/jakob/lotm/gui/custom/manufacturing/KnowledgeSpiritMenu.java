package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeSpiritHandler;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class KnowledgeSpiritMenu extends ManufacturingMenu {
    private final List<String> pending = new ArrayList<>();
    private boolean initialized = false;

    public KnowledgeSpiritMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.KNOWLEDGE_SPIRIT_MENU.get(), containerId, inventory, false);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!initialized && player instanceof ServerPlayer) {
            initialized = true;
            refreshOptions();
        }
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        for (String pathway : BeyonderData.implementedPathways) {
            if (!BeyonderData.pathwayInfos.containsKey(pathway)) continue;
            options.add("P:" + pathway);
            pending.add(pathway);
            costs.add(0f);
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        ItemStack book = player.getMainHandItem();
        if (!KnowledgeSpiritHandler.isTome(book)) return ItemStack.EMPTY;
        KnowledgeSpiritHandler.plantTome(player, book, pending.get(option));
        player.closeContainer();
        return ItemStack.EMPTY;
    }
}
