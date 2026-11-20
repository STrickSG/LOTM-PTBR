package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignMenu;
import de.jakob.lotm.network.packets.toServer.RenameArtifactDesignPacket;
import de.jakob.lotm.network.packets.toClient.OpenArtifactDesignNamePacket;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactDesigns {
    public static final int MAX_DESIGNS = 5;
    private static final long MANUFACTURED_DURATION = 20L * 60 * 5;

    private ArtifactDesigns() {
    }

    public static List<ItemStack> get(Player player) {
        return player.getData(ModAttachments.ARTIFACT_DESIGNS);
    }

    public static boolean add(Player player, ItemStack design) {
        List<ItemStack> designs = new ArrayList<>(get(player));
        if (designs.size() >= MAX_DESIGNS) return false;
        designs.add(design);
        player.setData(ModAttachments.ARTIFACT_DESIGNS, designs);
        return true;
    }

    public static void remove(Player player, int index) {
        List<ItemStack> designs = new ArrayList<>(get(player));
        if (index < 0 || index >= designs.size()) return;
        designs.remove(index);
        player.setData(ModAttachments.ARTIFACT_DESIGNS, designs);
    }

    public static void requestName(ServerPlayer player, int index) {
        List<ItemStack> designs = get(player);
        if (index < 0 || index >= designs.size()) return;
        player.closeContainer();
        String current = designs.get(index).getOrDefault(ModDataComponents.SEALED_ARTIFACT_NAME, "");
        PacketHandler.sendToPlayer(player, new OpenArtifactDesignNamePacket(index, current.contains(":") ? "" : current));
    }

    public static void rename(ServerPlayer player, int index, String name) {
        List<ItemStack> designs = new ArrayList<>(get(player));
        if (index < 0 || index >= designs.size() || name == null) return;
        String cleaned = name.replace(";", "").replace(":", "").replace("\u00a7", "").trim();
        if (cleaned.length() > RenameArtifactDesignPacket.MAX_LENGTH) cleaned = cleaned.substring(0, RenameArtifactDesignPacket.MAX_LENGTH);
        if (!cleaned.isEmpty()) {
            ItemStack renamed = designs.get(index).copy();
            renamed.set(ModDataComponents.SEALED_ARTIFACT_NAME, cleaned);
            designs.set(index, renamed);
            player.setData(ModAttachments.ARTIFACT_DESIGNS, designs);
        }
        player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactDesignMenu(containerId, inventory),
                Component.translatable("ability.lotmcraft.manufacturing_authority.design")));
    }

    public static ItemStack build(SealedArtifactData data) {
        int grade = SealedArtifactHandler.getGrade(data.sequence());
        String baseType = switch (grade) {
            case 0 -> "star";
            case 1 -> "gem";
            case 2 -> "sword";
            default -> "bell";
        };
        Item item = switch (baseType) {
            case "star" -> ModItems.SEALED_ARTIFACT_STAR.get();
            case "gem" -> ModItems.SEALED_ARTIFACT_GEM.get();
            case "bell" -> ModItems.SEALED_ARTIFACT_BELL.get();
            default -> ModItems.SEALED_ARTIFACT.get();
        };
        ItemStack artifact = new ItemStack(item);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_DATA, data);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, baseType);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(artifact));
        return artifact;
    }

    public static ItemStack manufacture(ServerLevel level, ItemStack design) {
        ItemStack copy = design.copy();
        copy.set(ModDataComponents.MANUFACTURED_EXPIRES, level.getGameTime() + MANUFACTURED_DURATION);
        copy.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
        return copy;
    }

    private static boolean expired(ItemStack stack, long now) {
        Long expires = stack.get(ModDataComponents.MANUFACTURED_EXPIRES);
        return expires != null && now > expires;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || event.getEntity().tickCount % 20 != 0) return;
        Inventory inventory = event.getEntity().getInventory();
        long now = level.getGameTime();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (expired(inventory.getItem(i), now)) inventory.setItem(i, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ItemEntity item && item.level() instanceof ServerLevel level && item.tickCount % 20 == 0 && expired(item.getItem(), level.getGameTime())) {
            item.discard();
        }
    }
}
