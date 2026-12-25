package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateIndex;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Comparator;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SubordinateEventHandler {

    private static final TicketType<ChunkPos> SUBORDINATE_TICKET =
            TicketType.create("lotmcraft_subordinate", Comparator.comparingLong(ChunkPos::toLong), 100);
    private static final TicketType<ChunkPos> WAKE_TICKET =
            TicketType.create("lotmcraft_subordinate_wake", Comparator.comparingLong(ChunkPos::toLong), 400);
    // Radius 3 keeps the 3x3 chunks around the subordinate entity-ticking
    private static final int TICKET_RADIUS = 3;

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living) || living instanceof Player) return;
        if (!living.hasData(ModAttachments.SUBORDINATE_COMPONENT.get())) return;
        MinecraftServer server = living.getServer();
        if (server == null) return;

        SubordinateComponent component = living.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        SubordinateIndex index = SubordinateIndex.get(server);
        if (!component.isSubordinate()) {
            index.remove(living.getUUID());
            return;
        }
        if (index.consumePendingRelease(living.getUUID())) {
            SubordinateUtils.release(living);
            return;
        }
        if (living instanceof Mob mob) SubordinateUtils.applyGoals(mob);
        index.update(living, component);
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) return;
        Entity.RemovalReason reason = living.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return;
        if (!living.hasData(ModAttachments.SUBORDINATE_COMPONENT.get())) return;
        MinecraftServer server = living.getServer();
        if (server != null) SubordinateIndex.get(server).remove(living.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide() || living instanceof Player) return;
        if (!living.hasData(ModAttachments.SUBORDINATE_COMPONENT.get())) return;
        UUID controllerId = SubordinateUtils.getControllerUUID(living);
        MinecraftServer server = living.getServer();
        if (controllerId == null || server == null) return;

        SubordinateIndex.get(server).remove(living.getUUID());
        ServerPlayer controller = server.getPlayerList().getPlayer(controllerId);
        if (controller != null) {
            AbilityUtil.sendActionBar(controller, Component.translatable("gui.lotm.subordinates.fallen", living.getDisplayName())
                    .withColor(0xC9604F));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living instanceof Player) return;
        if (!(living.level() instanceof ServerLevel level)) return;
        if (living.tickCount % 10 != 0) return;
        if (!living.hasData(ModAttachments.SUBORDINATE_COMPONENT.get())) return;
        SubordinateComponent component = living.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!component.isSubordinate() || !living.isAlive()) return;

        ChunkPos chunk = living.chunkPosition();
        level.getChunkSource().addRegionTicket(SUBORDINATE_TICKET, chunk, TICKET_RADIUS, chunk);

        if (living.tickCount % 100 == 0) {
            SubordinateIndex.get(level.getServer()).update(living, component);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity entity = event.getEntity();
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget == null || entity.level().isClientSide()) return;
        if (!entity.hasData(ModAttachments.SUBORDINATE_COMPONENT.get())) return;
        UUID controllerId = SubordinateUtils.getControllerUUID(entity);
        if (controllerId == null) return;
        LivingEntity controller = entity.level().getPlayerByUUID(controllerId);
        if (SubordinateUtils.isFriendly(controllerId, controller, newTarget)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        for (Map.Entry<UUID, SubordinateIndex.Entry> e : SubordinateIndex.get(server).all().entrySet()) {
            ResourceLocation dim = ResourceLocation.tryParse(e.getValue().dimension);
            if (dim == null) continue;
            for (ServerLevel level : server.getAllLevels()) {
                if (!level.dimension().location().equals(dim)) continue;
                ChunkPos chunk = new ChunkPos(e.getValue().pos);
                level.getChunkSource().addRegionTicket(WAKE_TICKET, chunk, TICKET_RADIUS, chunk);
            }
        }
    }
}
