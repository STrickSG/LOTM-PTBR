package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class InstalledArtifacts {
    private InstalledArtifacts() {
    }

    public static List<ItemStack> get(LivingEntity entity) {
        return entity.getData(ModAttachments.INSTALLED_ARTIFACTS);
    }

    public static void add(ServerPlayer player, ItemStack artifact) {
        List<ItemStack> artifacts = new ArrayList<>(get(player));
        artifacts.add(artifact);
        player.setData(ModAttachments.INSTALLED_ARTIFACTS, artifacts);
        refresh(player);
    }

    public static void returnForRemoval(ServerPlayer player, int remainingInstances) {
        List<ItemStack> artifacts = new ArrayList<>(get(player));
        if (artifacts.isEmpty()) return;
        List<ItemStack> returned = new ArrayList<>();
        if (remainingInstances <= 0) {
            returned.addAll(artifacts);
            artifacts.clear();
        }
        else returned.add(artifacts.removeLast());
        player.setData(ModAttachments.INSTALLED_ARTIFACTS, artifacts);
        refresh(player);
        for (ItemStack artifact : returned) {
            if (!player.getInventory().add(artifact)) player.drop(artifact, false);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || get(player).isEmpty()) return;
        if (player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        for (ItemStack artifact : get(player)) {
            event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), artifact.copy()));
        }
        player.setData(ModAttachments.INSTALLED_ARTIFACTS, List.of());
        Set<String> installed = new HashSet<>(BodyModifications.installed(player));
        installed.removeIf(entry -> BodyModifications.baseId(entry).equals("installed_artifact"));
        BodyModifications.setInstalled(player, installed);
        refresh(player);
    }

    public static ItemStack removeAt(ServerPlayer player, int index) {
        List<ItemStack> artifacts = new ArrayList<>(get(player));
        if (index < 0 || index >= artifacts.size()) return ItemStack.EMPTY;
        ItemStack removed = artifacts.remove(index);
        player.setData(ModAttachments.INSTALLED_ARTIFACTS, artifacts);
        refresh(player);
        return removed;
    }

    public static ItemStack removeLast(ServerPlayer player) {
        List<ItemStack> artifacts = new ArrayList<>(get(player));
        if (artifacts.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = artifacts.removeLast();
        player.setData(ModAttachments.INSTALLED_ARTIFACTS, artifacts);
        refresh(player);
        return removed;
    }

    public static void refresh(ServerPlayer player) {
        Set<String> ids = new LinkedHashSet<>();
        if (BodyModifications.has(player, "installed_artifact")) {
            for (ItemStack artifact : get(player)) {
                SealedArtifactData data = artifact.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                if (data == null) continue;
                for (Ability ability : data.abilities()) {
                    if (ability != null) ids.add(ability.getId());
                }
            }
        }
        List<String> granted = new ArrayList<>(ids);
        if (!granted.equals(player.getData(ModAttachments.INSTALLED_ABILITIES))) player.setData(ModAttachments.INSTALLED_ABILITIES, granted);
    }

    public static boolean grants(LivingEntity entity, String abilityId) {
        return entity.hasData(ModAttachments.INSTALLED_ABILITIES) && entity.getData(ModAttachments.INSTALLED_ABILITIES).contains(abilityId);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        ItemStack legacy = player.getData(ModAttachments.INSTALLED_ARTIFACT);
        if (!legacy.isEmpty()) {
            player.setData(ModAttachments.INSTALLED_ARTIFACT, ItemStack.EMPTY);
            ItemStack migrated = legacy.copy();
            migrated.remove(ModDataComponents.INSTALLED_ARTIFACT_OWNER);
            add(player, migrated);
            return;
        }
        refresh(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) refresh(player);
    }
}
