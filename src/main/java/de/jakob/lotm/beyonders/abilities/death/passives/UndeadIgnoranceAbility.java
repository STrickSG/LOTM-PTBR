package de.jakob.lotm.beyonders.abilities.death.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class UndeadIgnoranceAbility extends PassiveAbility {

    public static final Set<LivingEntity> ignoredByUndead = ConcurrentHashMap.newKeySet();

    public UndeadIgnoranceAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("death", 9));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (entity.tickCount % 20 == 0) {
            ignoredByUndead.removeIf(e -> e.isRemoved() || !this.shouldApplyTo(e));
        }
        ignoredByUndead.add(entity);
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null) return;
        if (!ignoredByUndead.contains(target)) return;

        LivingEntity attacker = event.getEntity();
        if (attacker.getType().is(EntityTypeTags.UNDEAD)) {
            event.setCanceled(true);
        }
    }
}
