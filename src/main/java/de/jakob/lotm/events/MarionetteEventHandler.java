package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.goals.*;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.entity.goals.EntityLoadChunksGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.Comparator;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MarionetteEventHandler {

    private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_marionette", Comparator.comparingLong(ChunkPos::toLong), 100);

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) {
            return;
        }

        Entity.RemovalReason reason = mob.getRemovalReason();
        if (reason != null && (reason.shouldDestroy() || reason == Entity.RemovalReason.CHANGED_DIMENSION)) {
            EntityLoadChunksGoal.release(mob);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        EntityLoadChunksGoal.reset();
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinLevelEvent event) {
        // marionetes que viraram colonos (Cidade das Marionetes) não lutam nem seguem: vivem e trabalham na colônia
        if (event.getEntity() instanceof Mob mob && !event.getLevel().isClientSide && !(mob instanceof com.minecolonies.api.entity.citizen.AbstractEntityCitizen)) {
            MarionetteComponent component = mob.getData(ModAttachments.MARIONETTE_COMPONENT.get());
            
            // Re-add marionette goals if this entity is a marionette
            if (component.isMarionette()) {
                mob.targetSelector.removeAllGoals(goal ->
                        goal instanceof StrollThroughVillageGoal ||
                        goal instanceof BreedGoal ||
                        goal instanceof MoveToBlockGoal ||
                        goal instanceof PanicGoal ||
                        goal instanceof RandomStrollGoal ||
                        goal instanceof TargetGoal
                );

                mob.goalSelector.addGoal(0, new MarionetteMovementGoal(mob));
                mob.goalSelector.addGoal(0, new EntityLoadChunksGoal(mob));
                mob.goalSelector.addGoal(1, new MarionetteMovementGoal(mob));
                mob.goalSelector.addGoal(1, new NonBeyonderMarionetteUseAbilityGoal(mob));
                mob.targetSelector.addGoal(0, new MarionetteTargetGoal(mob));
                mob.goalSelector.addGoal(10, new MarionetteMaxDistanceGoal(mob));
                mob.setTarget(null);

                if(!(event.getLevel() instanceof ServerLevel serverLevel)) {
                    return;
                }

                loadChunksBriefly(serverLevel, mob.chunkPosition());
            }
        }
    }

    private static void loadChunksBriefly(ServerLevel level, ChunkPos center) {
        level.getChunkSource().addRegionTicket(TICKET, center, 3, center);
    }

    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if(!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || !(mob.level() instanceof ServerLevel level)) {
            return;
        }

        MarionetteComponent component = mob.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if(!component.isMarionette()) {
            return;
        }

        loadChunksBriefly(level, new ChunkPos(BlockPos.containing(event.getTarget())));
    }
}