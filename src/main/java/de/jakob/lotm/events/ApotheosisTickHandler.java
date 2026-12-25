package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ApotheosisComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.UniquenessComponent;
import de.jakob.lotm.beyonders.abilities.common.MythicalCreatureFormAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.AscensionVisualPacket;
import de.jakob.lotm.network.packets.toClient.ChangePlayerPerspectivePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ApotheosisTickHandler {

    private static final int SYNC_INTERVAL = 20;
    public static final int CRESCENDO_TICKS = 20 * 20;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !(player instanceof ServerPlayer serverPlayer)) return;

        ApotheosisComponent component = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (!component.isActive()) return;

        ServerLevel level = serverPlayer.serverLevel();
        String pathway = component.getPathway();
        if (level.dimension() != Level.OVERWORLD || pathway == null || !BeyonderData.pathwayInfos.containsKey(pathway)
                || (!component.isPreview() && !pathway.equalsIgnoreCase(BeyonderData.getPathway(player)))) {
            interrupt(serverPlayer, component);
            return;
        }

        int total = component.getTotalTicks();
        int elapsed = component.getElapsed();

        // worlds saved by older versions have no anchor yet
        if (component.getAnchor().equals(Vec3.ZERO)) {
            component.setAnchor(player.position().subtract(0, ApotheosisComponent.hoverOffset(elapsed, total), 0));
        }

        hover(serverPlayer, component, elapsed, total);
        player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).disableAbilityUsageForTime("apotheosis", 20, player);

        if (elapsed == 0 || component.getApotheosisTicksLeft() == CRESCENDO_TICKS) {
            PacketHandler.sendToPlayer(serverPlayer, new ChangePlayerPerspectivePacket(player.getId(),
                    ChangePlayerPerspectivePacket.PERSPECTIVE.THIRD.getValue()));
        }

        component.tickDown();
        if (component.getApotheosisTicksLeft() <= 0) {
            complete(serverPlayer, component);
            return;
        }

        if (elapsed % SYNC_INTERVAL == 0) {
            component.sync(level, player, ApotheosisComponent.STATE_ACTIVE);
        }
    }

    private static void hover(ServerPlayer player, ApotheosisComponent component, int elapsed, int total) {
        Vec3 anchor = component.getAnchor();
        double targetY = Math.min(anchor.y + ApotheosisComponent.hoverOffset(elapsed, total), player.level().getMaxBuildHeight() - 3);
        Vec3 target = new Vec3(anchor.x, targetY, anchor.z);
        Vec3 diff = target.subtract(player.position());

        if (diff.lengthSqr() > 36) {
            player.teleportTo(target.x, target.y, target.z);
        } else {
            Vec3 velocity = diff.scale(0.3);
            if (velocity.length() > 0.8) velocity = velocity.normalize().scale(0.8);
            player.setDeltaMovement(velocity);
            player.hurtMarked = true;
        }
        player.resetFallDistance();

        // a weak, hidden levitation replaces gravity between the server's corrections and keeps the
        // "flying is not enabled" check from kicking the player during the long hover
        if (elapsed % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0, false, false, false));
        }
    }

    private static void complete(ServerPlayer player, ApotheosisComponent component) {
        ServerLevel level = player.serverLevel();
        String pathway = component.getPathway();
        boolean preview = component.isPreview();
        component.complete(level, player);

        if (!preview) {
            BeyonderData.setBeyonder(player, pathway, 0);
            ((MythicalCreatureFormAbility) LOTMCraft.abilityHandler.getById("mythical_creature_form_ability")).useAbility(level, player);

            UniquenessComponent comp = player.getData(ModAttachments.UNIQUENESS_COMPONENT);
            comp.setHasUniqueness(false);
            comp.setUniquenessPathway("");
            comp.resetKillCount();
            BeyonderData.playerMap.setUniqueness(player, "none");
            PacketHandler.syncUniquenessToPlayer(player);
        }

        PacketHandler.sendToAllPlayersInSameLevel(new AscensionVisualPacket(player.getId(), pathway, 0, 20, AscensionVisualPacket.SUCCESS), level);

        land(player);
        strikeCrown(level, component.getAnchor());

        ServerScheduler.scheduleDelayed(20 * 12, () -> {
            if (!player.isRemoved()) {
                PacketHandler.sendToPlayer(player, new ChangePlayerPerspectivePacket(player.getId(),
                        ChangePlayerPerspectivePacket.PERSPECTIVE.FIRST.getValue()));
            }
        });

        if (preview) return;

        int color = BeyonderData.pathwayInfos.get(pathway).color();
        // translated on each client: a dedicated server has no language files
        Component message = Component.translatable("lotm.apotheosis.complete", player.getName(),
                Component.translatable("lotm.sequence." + BeyonderData.pathwayInfos.get(pathway).getRawSequenceName(0))).withColor(color);
        level.players().forEach(p -> AbilityUtil.sendActionBar(p, message));
    }

    private static void strikeCrown(ServerLevel level, Vec3 anchor) {
        for (int i = 0; i < 8; i++) {
            double angle = Mth.TWO_PI * i / 8;
            double x = anchor.x + Math.cos(angle) * 9, z = anchor.z + Math.sin(angle) * 9;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt == null) continue;
            bolt.setVisualOnly(true);
            bolt.moveTo(x, y, z);
            int delay = i * 2;
            ServerScheduler.scheduleDelayed(delay, () -> level.addFreshEntity(bolt));
        }
    }

    private static void land(ServerPlayer player) {
        player.removeEffect(MobEffects.LEVITATION);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 25, 0, false, false, true));
        player.resetFallDistance();
    }

    private static void interrupt(ServerPlayer player, ApotheosisComponent component) {
        component.interrupt(player.serverLevel(), player);
        PacketHandler.sendToPlayer(player, new ChangePlayerPerspectivePacket(player.getId(),
                ChangePlayerPerspectivePacket.PERSPECTIVE.FIRST.getValue()));
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ApotheosisComponent component = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (component.isActive()) component.interrupt(player.serverLevel(), player);
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ApotheosisComponent component = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (component.isActive()) component.interrupt(player.serverLevel(), player);
    }

    @SubscribeEvent
    public static void onPlayerJoinLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer joined) syncRunningTo(joined);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer joined) syncRunningTo(joined);
    }

    private static void syncRunningTo(ServerPlayer joined) {
        for (ServerPlayer other : joined.serverLevel().players()) {
            ApotheosisComponent c = other.getData(ModAttachments.APOTHEOSIS_COMPONENT);
            if (!c.isActive() || c.getPathway() == null) continue;
            Vec3 a = c.getAnchor();
            PacketHandler.sendToPlayer(joined, new de.jakob.lotm.network.packets.toClient.SyncApotheosisPacket(other.getId(),
                    c.getApotheosisTicksLeft(), c.getTotalTicks(), c.getPathway(), other.getName().getString(),
                    ApotheosisComponent.STATE_ACTIVE, a.x, a.y, a.z));
        }
    }
}
