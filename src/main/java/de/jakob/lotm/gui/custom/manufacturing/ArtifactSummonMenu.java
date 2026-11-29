package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ArtifactDesigns;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ArtifactSummonMenu extends ManufacturingMenu {
    private static final float COST_PER_SEQUENCE = 150f;

    private boolean initialized = false;

    public ArtifactSummonMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.ARTIFACT_SUMMON_MENU.get(), containerId, inventory, false);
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
        for (ItemStack design : ArtifactDesigns.get(player)) {
            options.add("D:" + design.getOrDefault(ModDataComponents.SEALED_ARTIFACT_NAME, "?"));
            var data = design.get(ModDataComponents.SEALED_ARTIFACT_DATA);
            costs.add(data == null ? 0f : COST_PER_SEQUENCE * (10 - data.sequence()));
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        List<ItemStack> designs = ArtifactDesigns.get(player);
        if (option < 0 || option >= designs.size() || ArtifactForging.active(player)) return ItemStack.EMPTY;
        ArtifactForging.forge(player, ArtifactDesigns.manufacture(player.serverLevel(), designs.get(option)), ItemStack.EMPTY);
        return ItemStack.EMPTY;
    }
}
