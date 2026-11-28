package de.jakob.lotm.beyonders.abilities.mother.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class InsectCommandingAbility extends PassiveAbility {
    private static InsectCommandingAbility instance;
    private static final int PROVOKED_TICKS = 20 * 10;

    public InsectCommandingAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 7));
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    private static boolean isInsect(LivingEntity entity) {
        return entity.getType().is(EntityTypeTags.ARTHROPOD);
    }

    private static boolean provoked(Mob insect, LivingEntity priest) {
        return insect.getLastHurtByMob() == priest && insect.tickCount - insect.getLastHurtByMobTimestamp() < PROVOKED_TICKS;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || entity.tickCount % 20 != 0) return;
        for (Mob insect : serverLevel.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(24), m -> isInsect(m) && m.getTarget() == entity)) {
            if (!provoked(insect, entity)) insect.setTarget(null);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob insect) || !isInsect(insect)) return;
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || target.level().isClientSide || !has(target) || provoked(insect, target)) return;
        event.setCanceled(true);
    }
}
