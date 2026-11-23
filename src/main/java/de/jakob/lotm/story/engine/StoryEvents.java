package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.story.command.StoryCommand;
import de.jakob.lotm.story.data.StoryLoader;
import de.jakob.lotm.story.objective.StoryEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryEvents {

    private StoryEvents() {}

    @SubscribeEvent
    public static void onReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new StoryLoader());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        // Player == null means "/reload finished": refresh everybody with the new story data.
        if (event.getPlayer() == null) StoryManager.refresh(event.getPlayerList().getServer());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        StoryCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        StoryManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        StoryManager.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent event) {
        switch (event.getSpawnType()) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT, JOCKEY, EVENT -> {}
            default -> { return; }
        }
        if (!(event.getLevel().getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (StoryAreas.blocksSpawn(level, event.getX(), event.getZ())) event.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void onEntityJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !event.loadedFromDisk()) return;
        if (event.getEntity() instanceof de.jakob.lotm.story.npc.StoryNpcEntity npc) StoryLocations.syncName(npc);
    }

    @SubscribeEvent
    public static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        StoryManager.onServerStopping(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        StoryManager.onServerStopped();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) StoryManager.onLogin(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) StoryManager.onLogout(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        net.minecraft.world.entity.LivingEntity victim = event.getEntity();
        ServerPlayer credited = null;
        net.minecraft.world.entity.Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer killer) {
            credited = killer;
        } else if (source instanceof net.minecraft.world.entity.LivingEntity living) {
            java.util.UUID controller = de.jakob.lotm.util.helper.subordinates.SubordinateUtils.getControllerUUID(living);
            if (controller != null) credited = level.getServer().getPlayerList().getPlayer(controller);
        }
        if (credited == null && !victim.getTags().isEmpty() && !(victim instanceof ServerPlayer)) {
            // A tagged story enemy died to lava, a fall, another mob...: credit the nearest player so quests can't get stuck.
            if (level.getNearestPlayer(victim, 128) instanceof ServerPlayer near) credited = near;
        }
        if (credited != null) StoryManager.fireEvent(new StoryEvent.Kill(credited, victim));
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (StoryManager.onInteract(player, event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onInteractBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (StoryManager.onInteractBlock(player, event.getPos(), event.getLevel().getBlockState(event.getPos()))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryManager.fireEvent(new StoryEvent.Craft(player, event.getCrafting()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getPlayer() instanceof ServerPlayer player) {
            StoryManager.fireEvent(new StoryEvent.Mine(player, event.getState()));
        }
    }

    @SubscribeEvent
    public static void onUseItem(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryManager.fireEvent(new StoryEvent.UseItem(player, event.getItem()));
        }
    }

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryManager.fireEvent(new StoryEvent.Advancement(player, event.getAdvancement().id()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAbility(AbilityUseEvent event) {
        if (event.isCanceled() || event.getAbility() == null) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryManager.fireEvent(new StoryEvent.UseAbility(player, event.getAbility().getId()));
        }
    }
}
