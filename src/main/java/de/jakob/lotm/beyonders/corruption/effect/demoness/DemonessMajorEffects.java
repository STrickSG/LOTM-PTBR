package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// whenever you pass by a mirror/glass you have a 0.62% chance (per tick) to spawn a hostile mirror self
public class DemonessMajorEffects implements CorruptionEffectProvider {

    private static final int RADIUS = 3;
    private static final String TIMER = "demoness_mirror_self";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final int DELAY_TICKS = 20 * 5;
    private static final int LIFETIME_TICKS = 20 * 300;
    private static final String MALICE_IDENTITY_KEY = "lotm_malice_identity";
    private static final String MALICE_SEEDS_KEY = "lotm_malice_seeds";

    private static final Map<UUID, Long> SPAWN_AT = new ConcurrentHashMap<>();
    private static final Map<UUID, List<UUID>> SELVES = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "demoness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        Long at = SPAWN_AT.get(player.getUUID());
        if (at != null) {
            if (now >= at) {
                SPAWN_AT.remove(player.getUUID());
                if (player.isAlive()) spawnMirrorSelf(level, player);
            }
            return;
        }
        if (!TriggerTimers.ready(player, TIMER)) return;
        boolean inRealm = MirrorKingdomEntity.covers(level, player.blockPosition());
        if (!inRealm && !nearMirror(player)) return;
        if (!TriggerTimers.rollReady(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) return;
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.demoness_major_effects.your_reflection_stirs", "Your reflection stirs...").withColor(0xc014c9));
        SPAWN_AT.put(player.getUUID(), now + DELAY_TICKS);
    }

    private static boolean nearMirror(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
            if (DemonessUtil.isMirrorBlock(player.level().getBlockState(pos))) return true;
        }
        return false;
    }

    private static void spawnMirrorSelf(ServerLevel level, ServerPlayer player) {
        String pathway = BeyonderData.getPathway(player, true);
        int sequence = BeyonderData.getSequence(player, false, true);
        boolean friendly = "demoness".equals(pathway);
        BeyonderNPCEntity self = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, !friendly, "", pathway, sequence, false, false);
        self.setTargetPlayerUUID(player.getUUID());
        self.setQuestId("");
        self.getPersistentData().putBoolean("Initialized", true);
        self.getPersistentData().putUUID(MALICE_IDENTITY_KEY, self.getUUID());
        self.getPersistentData().remove(MALICE_SEEDS_KEY);
        self.setShouldDrop(false);   // no drop when the mirror self dies
        double angle = level.random.nextDouble() * Math.PI * 2;
        Vec3 spot = player.position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
        self.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        if (!level.noCollision(self)) self.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        self.setPersistenceRequired();
        level.addFreshEntity(self);
        self.setHealth(self.getMaxHealth());
        if (friendly) AllyUtil.makeAllies(self, player, false);
        else self.setTarget(player);
        List<UUID> selves = SELVES.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
        selves.add(self.getUUID());
        ServerScheduler.scheduleDelayed(LIFETIME_TICKS, () -> {
            if (self.isAlive()) self.discard();
        }, level);
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        SPAWN_AT.remove(player.getUUID());
        List<UUID> selves = SELVES.remove(player.getUUID());
        if (selves == null) return;
        for (ServerLevel l : player.server.getAllLevels()) {
            for (UUID id : selves) {
                Entity e = l.getEntity(id);
                if (e != null) e.discard();
            }
        }
    }
}