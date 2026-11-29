package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactToggleTracker {
    private record Entry(ToggleAbility ability, Predicate<ServerPlayer> present) {
    }

    private static final Map<UUID, List<Entry>> ACTIVE = new ConcurrentHashMap<>();

    private ArtifactToggleTracker() {
    }

    public static Predicate<ServerPlayer> carried(SealedArtifactData data) {
        return player -> {
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty() && Objects.equals(stack.get(ModDataComponents.SEALED_ARTIFACT_DATA), data)) return true;
            }
            return false;
        };
    }

    public static void onActivated(ServerPlayer player, ToggleAbility ability, Predicate<ServerPlayer> present) {
        List<Entry> entries = ACTIVE.computeIfAbsent(player.getUUID(), key -> new CopyOnWriteArrayList<>());
        entries.removeIf(entry -> entry.ability() == ability);
        if (ability.isActiveForEntity(player)) entries.add(new Entry(ability, present));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        List<Entry> entries = ACTIVE.get(player.getUUID());
        if (entries == null || entries.isEmpty()) return;
        for (Entry entry : entries) {
            if (!entry.ability().isActiveForEntity(player)) {
                entries.remove(entry);
                continue;
            }
            if (entry.present().test(player)) continue;
            entries.remove(entry);
            entry.ability().forceCancel(player.serverLevel(), player);
            entry.ability().clearArtifactScaling(player);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.toggle_lost").withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
