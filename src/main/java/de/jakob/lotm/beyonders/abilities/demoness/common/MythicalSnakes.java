package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.CharmAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.DemonessSnakeEntity;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MythicalSnakes {
    private static final int MAX_SNAKES = 6;
    private static final double RANGE = 24;

    private MythicalSnakes() {
    }

    private static List<LivingEntity> opponents(ServerLevel level, LivingEntity demoness) {
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, demoness.getBoundingBox().inflate(RANGE),
                living -> living != demoness && living.isAlive() && !(living instanceof DemonessSnakeEntity) && !living.isSpectator())) {
            if (AllyUtil.areAllies(demoness, other)) continue;
            boolean hostile = other instanceof Mob mob && mob.getTarget() == demoness
                    || demoness.getLastHurtByMob() == other && demoness.tickCount - demoness.getLastHurtByMobTimestamp() < 20 * 30
                    || demoness.getLastHurtMob() == other && demoness.tickCount - demoness.getLastHurtMobTimestamp() < 20 * 30;
            if (hostile) found.add(other);
        }
        return found;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity().tickCount % 40 != 0 || !(event.getEntity() instanceof LivingEntity demoness)) return;
        if (!(demoness.level() instanceof ServerLevel level) || !DemonessUtil.isDemoness(demoness, 2) || !CharmAbility.mythical(demoness)) return;
        List<DemonessSnakeEntity> snakes = level.getEntitiesOfClass(DemonessSnakeEntity.class, demoness.getBoundingBox().inflate(48),
                snake -> demoness.getUUID().equals(snake.getOwnerId()));
        List<LivingEntity> opponents = opponents(level, demoness);
        if (opponents.isEmpty()) return;
        for (int i = 0; i < 3 && snakes.size() < MAX_SNAKES; i++) {
            DemonessSnakeEntity snake = new DemonessSnakeEntity(ModEntities.DEMONESS_SNAKE.get(), level);
            double angle = level.random.nextDouble() * Math.PI * 2;
            Vec3 spot = demoness.position().add(Math.cos(angle) * 2.5, 0.2, Math.sin(angle) * 2.5);
            snake.moveTo(spot.x, spot.y, spot.z, (float) Math.toDegrees(angle), 0);
            snake.setOwner(demoness);
            if (!level.addFreshEntity(snake)) break;
            BeyonderData.setBeyonder(snake, "demoness", BeyonderData.getSequence(demoness) + 2);
            AllyUtil.makeAllies(demoness, snake, false);
            level.sendParticles(ParticleTypes.SQUID_INK, spot.x, spot.y + 0.2, spot.z, 4, 0.2, 0.1, 0.2, 0.01);
            snakes.add(snake);
        }
        for (int i = 0; i < snakes.size(); i++) {
            DemonessSnakeEntity snake = snakes.get(i);
            if (snake.getTarget() == null || !snake.getTarget().isAlive()) snake.setTarget(opponents.get(i % opponents.size()));
        }
    }
}
