package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.CharmAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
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
    private static final String BROOD = "lotm_demoness_brood";
    private static final int MAX_BROOD = 6;
    private static final double RANGE = 24;

    private MythicalSnakes() {
    }

    private static List<LivingEntity> opponents(ServerLevel level, LivingEntity demoness) {
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, demoness.getBoundingBox().inflate(RANGE),
                living -> living != demoness && living.isAlive() && !living.isSpectator() && !brood(living, demoness))) {
            if (AllyUtil.areAllies(demoness, other)) continue;
            boolean hostile = other instanceof Mob mob && mob.getTarget() == demoness
                    || demoness.getLastHurtByMob() == other && demoness.tickCount - demoness.getLastHurtByMobTimestamp() < 20 * 30
                    || demoness.getLastHurtMob() == other && demoness.tickCount - demoness.getLastHurtMobTimestamp() < 20 * 30;
            if (hostile) found.add(other);
        }
        return found;
    }

    private static boolean brood(LivingEntity entity, LivingEntity demoness) {
        return entity.getPersistentData().hasUUID(BROOD) && entity.getPersistentData().getUUID(BROOD).equals(demoness.getUUID());
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity().tickCount % 40 != 0 || !(event.getEntity() instanceof LivingEntity demoness)) return;
        if (!(demoness.level() instanceof ServerLevel level) || !DemonessUtil.isDemoness(demoness, 2) || !CharmAbility.mythical(demoness)) return;
        List<BeyonderNPCEntity> brood = level.getEntitiesOfClass(BeyonderNPCEntity.class, demoness.getBoundingBox().inflate(48), npc -> brood(npc, demoness));
        List<LivingEntity> opponents = opponents(level, demoness);
        if (opponents.isEmpty()) return;
        int sequence = Math.min(9, BeyonderData.getSequence(demoness) + 5);
        for (int i = 0; i < 2 && brood.size() < MAX_BROOD; i++) {
            BeyonderNPCEntity sister = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, false, "", "demoness", sequence, false, false);
            double angle = level.random.nextDouble() * Math.PI * 2;
            Vec3 spot = demoness.position().add(Math.cos(angle) * 2.5, 0.2, Math.sin(angle) * 2.5);
            sister.moveTo(spot.x, spot.y, spot.z, (float) Math.toDegrees(angle), 0);
            sister.setQuestId("");
            sister.setShouldDrop(false);
            sister.setPuppetWarrior(true);
            sister.setMaxLifetimeIfPuppet(20 * 20);
            sister.getPersistentData().putBoolean("Initialized", true);
            sister.getPersistentData().putUUID(BROOD, demoness.getUUID());
            if (!level.addFreshEntity(sister)) break;
            AllyUtil.makeAllies(demoness, sister, false);
            level.sendParticles(ParticleTypes.SQUID_INK, spot.x, spot.y + 1, spot.z, 10, 0.3, 0.5, 0.3, 0.01);
            brood.add(sister);
        }
        for (int i = 0; i < brood.size(); i++) {
            BeyonderNPCEntity sister = brood.get(i);
            if (sister.getTarget() == null || !sister.getTarget().isAlive()) sister.setTarget(opponents.get(i % opponents.size()));
        }
    }
}
