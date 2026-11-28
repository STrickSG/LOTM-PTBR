package de.jakob.lotm.gui.custom.selection_gui;

import de.jakob.lotm.network.packets.toServer.MotherFormSelectedPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class MotherFormSelectionGui extends ButtonListGui<String> {
    public MotherFormSelectionGui(List<String> forms) {
        super(Component.translatable("ability.lotmcraft.animal_transformation.pick"), forms);
    }

    @Override
    protected Component getItemName(String form) {
        if (form.equals("bear")) return Component.translatable("ability.lotmcraft.animal_transformation.bear");
        int split = form.indexOf(':');
        if (split < 0) return Component.literal(form);
        String kind = form.substring(0, split), rest = form.substring(split + 1);
        if (kind.equals("mythic")) {
            return Component.translatable("ability.lotmcraft.animal_transformation.mythic",
                    Component.translatable("lotm.pathway." + rest));
        }
        ResourceLocation id = ResourceLocation.tryParse(rest);
        Component name = id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                ? BuiltInRegistries.ENTITY_TYPE.get(id).getDescription() : Component.literal(rest);
        return kind.equals("beyonder") ? Component.translatable("ability.lotmcraft.animal_transformation.beyonder", name) : name;
    }

    @Override
    protected void onItemSelected(String form) {
        PacketDistributor.sendToServer(new MotherFormSelectedPacket(form));
        minecraft.setScreen(null);
    }
}
