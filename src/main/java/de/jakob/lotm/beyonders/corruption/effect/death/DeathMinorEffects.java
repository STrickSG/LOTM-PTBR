package de.jakob.lotm.beyonders.corruption.effect.death;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.Vec3;

//you are considered undead. Iron golems attack on sight, villagers run away and every 300s players near you get the message "something smells rotten".
public class DeathMinorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "death_rotten";
    private static final double GOLEM_RANGE = 24;
    private static final double VILLAGER_RANGE = 12;
    private static final double MESSAGE_RANGE = 16;
    private static final int MESSAGE_COOLDOWN_TICKS = 20 * 300;

    @Override public String getPathway() { return "death"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        ServerLevel level = player.serverLevel();

        if (player.tickCount % 10 == 0) {
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(GOLEM_RANGE))) {
                if (AllyUtil.isAlly(golem, player.getUUID())) continue;
                if (golem.getTarget() != player && golem.hasLineOfSight(player)) golem.setTarget(player);
            }
            for (Villager villager : level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(VILLAGER_RANGE))) {
                if (villager.getNavigation().isInProgress()) continue;
                Vec3 away = DefaultRandomPos.getPosAway(villager, 12, 6, player.position());
                if (away != null) villager.getNavigation().moveTo(away.x, away.y, away.z, 0.8);
            }
        }
        if (TriggerTimers.roll(player, TIMER, MESSAGE_COOLDOWN_TICKS, 1f)) {
            for (ServerPlayer other : level.players()) {
                if (other == player || other.distanceToSqr(player) > MESSAGE_RANGE * MESSAGE_RANGE) continue;
                AbilityUtil.sendActionBar(other, Component.translatableWithFallback("lotmcraft.msg.death_minor_effects.something_smells_rotten", "Something smells rotten...")
                        .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC));
            }
        }
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        if (player.level() instanceof ServerLevel level) {
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(GOLEM_RANGE * 2))) {
                if (golem.getTarget() == player) golem.setTarget(null);
            }
        }
    }
}
