package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.MirrorSelfAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;


public class DemonessMajorEffects implements CorruptionEffectProvider {

    private static final int RADIUS = 3;
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int DELAY_TICKS = 20 * 5;
    private static final int LIFETIME_TICKS = 20 * 300;
    private static final String MALICE_IDENTITY_KEY = "lotm_malice_identity";
    private static final String MALICE_SEEDS_KEY = "lotm_malice_seeds";

    @Override public String getPathway() { return "demoness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (player.tickCount % 5 != 0 || !nearMirror(player)) return;
        if (!TriggerTimers.trigger(player, "demoness_mirror_self", COOLDOWN_TICKS)) return;

        AbilityUtil.sendActionBar(player, Component.literal("Your reflection stirs...").withColor(0xc014c9));
        ServerLevel level = player.serverLevel();
        ServerScheduler.scheduleDelayed(DELAY_TICKS, () -> {
            if (player.isAlive()) spawnMirrorSelf(level, player);
        }, level);
    }

    private static boolean nearMirror(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
            if (MirrorSelfAbility.isMirrorBlock(player.level().getBlockState(pos))) return true;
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
        self.setShouldDrop(false);
        double angle = level.random.nextDouble() * Math.PI * 2;
        Vec3 spot = player.position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
        self.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        if (!level.noCollision(self)) self.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        self.setPersistenceRequired();
        level.addFreshEntity(self);
        self.setHealth(self.getMaxHealth());
        if (friendly) AllyUtil.makeAllies(self, player, false);
        else self.setTarget(player);
        ServerScheduler.scheduleDelayed(LIFETIME_TICKS, () -> {
            if (self.isAlive()) self.discard();
        }, level);
    }
}