package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.beyonders.abilities.paragon.handler.GolemHandler;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class GolemCreationMenu extends ManufacturingMenu {
    private final List<GolemHandler.Tier> pending = new ArrayList<>();
    private boolean initialized = false;

    public GolemCreationMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.GOLEM_CREATION_MENU.get(), containerId, inventory, false);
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
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        for (GolemHandler.Tier tier : GolemHandler.tiers()) {
            if (!GolemHandler.available(serverPlayer, tier)) continue;
            StringBuilder option = new StringBuilder("G:").append(tier.id());
            for (BodyModifications.Requirement requirement : tier.requirements()) option.append(";R:").append(requirement.encode());
            options.add(option.toString());
            pending.add(tier);
            costs.add(0f);
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        GolemHandler.Tier tier = pending.get(option);
        if (!BodyModifications.meets(player, tier.requirements())) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.missing").withStyle(ChatFormatting.RED));
            return ItemStack.EMPTY;
        }
        ItemStack characteristic = BodyModifications.consume(player, tier.requirements());
        GolemHandler.create(player, tier, characteristic);
        player.closeContainer();
        return ItemStack.EMPTY;
    }
}
