package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import de.jakob.lotm.beyonders.abilities.demoness.InstigativeNatureAbility;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonContracts;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonServants;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ProxyAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ServantsAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.HorrorBonds;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncAllyDataPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class AllyUtil {

    private static final String PENDING_NAME = "lotm_pending_ally_removals";

    public static void makeAllies(LivingEntity entity1, LivingEntity entity2) {
        makeAllies(entity1, entity2, true);
    }

    public static void makeAllies(LivingEntity entity1, LivingEntity entity2, boolean sendMessage) {
        if (entity1 == null || entity2 == null) return;
        if (entity1.getUUID().equals(entity2.getUUID())) return;

        // Add each other as allies
        AllyComponent comp1 = entity1.getData(ModAttachments.ALLY_COMPONENT.get());
        entity1.setData(ModAttachments.ALLY_COMPONENT.get(), comp1.addAlly(entity2.getUUID(), entity2.getDisplayName().getString(), entity2 instanceof Player));

        AllyComponent comp2 = entity2.getData(ModAttachments.ALLY_COMPONENT.get());
        entity2.setData(ModAttachments.ALLY_COMPONENT.get(), comp2.addAlly(entity1.getUUID(), entity1.getDisplayName().getString(), entity1 instanceof Player));

        // Sync to clients if they're players
        if (entity1 instanceof ServerPlayer player1) {
            syncAllyData(player1);
            if (sendMessage)
                AbilityUtil.sendActionBar(player1, Component.translatable("lotm.ally.added", entity2.getName()).withColor(0x4CAF50));
        }
        if (entity2 instanceof ServerPlayer player2) {
            syncAllyData(player2);
            if (sendMessage)
                AbilityUtil.sendActionBar(player2, Component.translatable("lotm.ally.added", entity1.getName()).withColor(0x4CAF50));
        }
    }

    public static void removeAllies(LivingEntity entity1, LivingEntity entity2) {
        removeAllies(entity1, entity2, true);
    }

    public static void removeAllies(LivingEntity entity1, LivingEntity entity2, boolean sendMessage) {
        if (entity1 == null || entity2 == null) return;
        if (forced(entity1.getUUID(), entity2.getUUID())) return;

        MoonContracts.onAllyRemoved(entity1.getUUID(), entity2.getUUID());

        if (!ServantsAbility.serves(entity1.getUUID(), entity2.getUUID())) {
            AllyComponent comp1 = entity1.getData(ModAttachments.ALLY_COMPONENT.get());
            entity1.setData(ModAttachments.ALLY_COMPONENT.get(), comp1.removeAlly(entity2.getUUID()));
        }

        if (!ServantsAbility.serves(entity2.getUUID(), entity1.getUUID())) {
            AllyComponent comp2 = entity2.getData(ModAttachments.ALLY_COMPONENT.get());
            entity2.setData(ModAttachments.ALLY_COMPONENT.get(), comp2.removeAlly(entity1.getUUID()));
        }

        // Sync to clients if they're players
        if (entity1 instanceof ServerPlayer player1) {
            syncAllyData(player1);
            if(sendMessage)
                AbilityUtil.sendActionBar(player1, Component.translatable("lotm.ally.removed", entity2.getName()).withColor(0xFF9800));
        }
        if (entity2 instanceof ServerPlayer player2) {
            syncAllyData(player2);
            if(sendMessage)
                AbilityUtil.sendActionBar(player2, Component.translatable("lotm.ally.removed", entity1.getName()).withColor(0xFF9800));
        }
    }

    public static void declineAllyRequest(LivingEntity entity, UUID allyUUID) {
        if (entity == null || allyUUID == null) return;

        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        entity.setData(ModAttachments.ALLY_COMPONENT.get(), comp.removeRequest(allyUUID));

        if (entity instanceof ServerPlayer player) {
            syncAllyData(player);
        }
    }

    public static void acceptAllyRequest(LivingEntity entity, UUID allyUUID) {
        if (entity == null || allyUUID == null) return;

        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        entity.setData(ModAttachments.ALLY_COMPONENT.get(), comp.removeRequest(allyUUID));

        LivingEntity allyEntity = null;
        if (entity instanceof ServerPlayer player) {
            allyEntity = player.getServer().getPlayerList().getPlayer(allyUUID);
        }

        if (allyEntity != null) {
            makeAllies(entity, allyEntity);
        }

        if (entity instanceof ServerPlayer player) {
            syncAllyData(player);
        }
    }

    public static void sendAllyRequest(LivingEntity entity, LivingEntity target) {
        if (entity == null || target == null) return;

        AllyComponent comp = target.getData(ModAttachments.ALLY_COMPONENT.get());
        target.setData(ModAttachments.ALLY_COMPONENT.get(), comp.addRequest(entity.getUUID(), entity.getDisplayName().getString(), entity instanceof Player));

        if (target instanceof ServerPlayer player) {
            syncAllyData(player);
            player.sendSystemMessage(Component.translatable("lotm.ally.request.received", entity.getName()).withColor(0x2196F3));
        }
    }

    public static boolean areAllies(LivingEntity entity1, LivingEntity entity2) {
        if (entity1 == null || entity2 == null) return false;
        if (entity1.getUUID().equals(entity2.getUUID())) return true;
        Boolean courtOverride = MonarchOfTheSinfulAbility.allyOverride(entity1.getUUID(), entity2.getUUID());   // add
        if (courtOverride != null) return courtOverride;

        if(AbilityUtil.ignoreAllies.containsKey(entity1.getUUID())) return false;
        if(InstigativeNatureAbility.severed(entity1.getUUID(), entity2.getUUID())) return false;

        AllyComponent comp1 = entity1.getData(ModAttachments.ALLY_COMPONENT.get());
        return comp1.isAlly(entity2.getUUID());
    }

    public static Set<AllyComponent.AllyInfo> getAllAllies(LivingEntity entity) {
        var comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        return comp.allies();
    }

    public static boolean isAlly(LivingEntity entity, UUID allyUUID) {
        if (entity == null || allyUUID == null) return false;
        if (entity.getUUID().equals(allyUUID)) return true;
        Boolean courtOverride = MonarchOfTheSinfulAbility.allyOverride(entity.getUUID(), allyUUID);             // add
        if (courtOverride != null) return courtOverride;

        if(AbilityUtil.ignoreAllies.containsKey(entity.getUUID())) return false;
        if(InstigativeNatureAbility.severed(entity.getUUID(), allyUUID)) return false;

        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        return comp.isAlly(allyUUID);
    }

    public static int getAllyCount(LivingEntity entity) {
        if (entity == null) return 0;
        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        return comp.allies().size();
    }

    public static boolean hasAllies(LivingEntity entity) {
        if (entity == null) return false;
        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        return comp.hasAllies();
    }

    public static boolean canBeAllied(LivingEntity entity) {
        if (entity == null) return false;

        if(entity.getType().getCategory() == MobCategory.MONSTER) return false;

        return !BeyonderData.isBeyonder(entity);
    }

    public static void syncAllyData(ServerPlayer player) {
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        SyncAllyDataPacket packet = new SyncAllyDataPacket(comp.allies(), comp.requests());
        PacketHandler.sendToPlayer(player, packet);
    }

    private static boolean forced(UUID first, UUID second) {
        return ProxyAbility.bound(first, second) || MoonServants.boundAlly(first, second) || HorrorBonds.bound(first, second);
    }

    public static void addAllyOneWay(LivingEntity entity, LivingEntity ally) {
        if (entity == null || ally == null) return;

        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        entity.setData(ModAttachments.ALLY_COMPONENT.get(), comp.addAlly(ally.getUUID(), ally.getDisplayName().getString(), ally instanceof Player));

        if (entity instanceof ServerPlayer player) {
            syncAllyData(player);
        }
    }

    public static void removeAllyOneWay(LivingEntity entity, UUID allyUUID) {
        if (entity == null || allyUUID == null) return;
        if (forced(entity.getUUID(), allyUUID) || ServantsAbility.serves(entity.getUUID(), allyUUID)) return;

        MoonContracts.onAllyRemoved(entity.getUUID(), allyUUID);
        AllyComponent comp = entity.getData(ModAttachments.ALLY_COMPONENT.get());
        entity.setData(ModAttachments.ALLY_COMPONENT.get(), comp.removeAlly(allyUUID));

        if (entity instanceof ServerPlayer player) {
            syncAllyData(player);
        }
    }

    public static void removeAllies(MinecraftServer server, LivingEntity entity, UUID otherId) {
        if (server == null || entity == null || otherId == null) return;

        LivingEntity other = loaded(server, otherId);
        if (other != null) {
            removeAllies(entity, other, false);
            return;
        }
        if (forced(entity.getUUID(), otherId)) return;

        removeAllyOneWay(entity, otherId);
        removeAllyOneWay(server, otherId, entity.getUUID());
    }

    public static void removeAllyOneWay(MinecraftServer server, UUID entityId, UUID allyUUID) {
        if (server == null || entityId == null || allyUUID == null) return;

        LivingEntity entity = loaded(server, entityId);
        if (entity != null) {
            removeAllyOneWay(entity, allyUUID);
            return;
        }

        PendingRemovals pending = PendingRemovals.get(server);
        pending.removals.computeIfAbsent(entityId, id -> new HashSet<>()).add(allyUUID);
        pending.setDirty();
    }

    private static LivingEntity loaded(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) return living;
        }
        return null;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity entity)) return;
        MinecraftServer server = entity.getServer();
        if (server == null) return;

        PendingRemovals pending = PendingRemovals.get(server);
        if (pending.removals.isEmpty()) return;
        Set<UUID> allies = pending.removals.remove(entity.getUUID());
        if (allies == null) return;
        pending.setDirty();
        for (UUID ally : allies) {
            removeAllyOneWay(entity, ally);
        }
    }

    private static final class PendingRemovals extends SavedData {
        private final Map<UUID, Set<UUID>> removals = new HashMap<>();

        private static PendingRemovals get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(PendingRemovals::new, PendingRemovals::load), PENDING_NAME);
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag all = new CompoundTag();
            for (Map.Entry<UUID, Set<UUID>> entry : removals.entrySet()) {
                ListTag list = new ListTag();
                for (UUID ally : entry.getValue()) {
                    list.add(NbtUtils.createUUID(ally));
                }
                all.put(entry.getKey().toString(), list);
            }
            tag.put("removals", all);
            return tag;
        }

        private static PendingRemovals load(CompoundTag tag, HolderLookup.Provider registries) {
            PendingRemovals data = new PendingRemovals();
            CompoundTag all = tag.getCompound("removals");
            for (String key : all.getAllKeys()) {
                Set<UUID> allies = new HashSet<>();
                for (Tag ally : all.getList(key, Tag.TAG_INT_ARRAY)) {
                    allies.add(NbtUtils.loadUUID(ally));
                }
                try {
                    data.removals.put(UUID.fromString(key), allies);
                } catch (IllegalArgumentException ignored) {
                }
            }
            return data;
        }
    }
}