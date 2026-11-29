package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.InvisibilityAbility;
import de.jakob.lotm.beyonders.abilities.demoness.ShadowConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.visionary.PsychologicalInvisibilityAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DemonessConcealment {
    private static final Map<UUID, Integer> HITS = new ConcurrentHashMap<>();

    private DemonessConcealment() {
    }

    public static boolean concealed(LivingEntity entity) {
        return ShadowConcealmentAbility.invisiblePlayers.contains(entity.getUUID()) || InvisibilityAbility.invisiblePlayers.contains(entity.getUUID());
    }

    public static boolean leavesNoTrace(LivingEntity entity) {
        return concealed(entity) && DemonessUtil.isDemoness(entity, 6);
    }

    public static void enter(LivingEntity entity) {
        HITS.put(entity.getUUID(), 0);
        if (DemonessUtil.isDemoness(entity, 6)) entity.setSilent(true);
    }

    public static void leave(LivingEntity entity) {
        if (concealed(entity)) return;
        HITS.remove(entity.getUUID());
        entity.setSilent(false);
    }

    public static boolean seesThrough(LivingEntity viewer, LivingEntity concealed) {
        if (!DemonessUtil.isDemoness(concealed, 6)) return true;
        return BeyonderData.isBeyonder(viewer) && BeyonderData.getSequence(viewer) < BeyonderData.getSequence(concealed);
    }

    private static void reveal(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        for (String id : new String[]{"shadow_concealment_ability", "invisibility_ability"}) {
            if (LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle) toggle.forceCancel(level, entity);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (concealed(victim)) {
            int hits = HITS.merge(victim.getUUID(), 1, Integer::sum);
            if (hits >= PsychologicalInvisibilityAbility.getHitsBySeq(BeyonderData.getSequence(victim))) reveal(victim);
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim && concealed(attacker)
                && !event.getSource().is(ModDamageTypes.MIND)) {
            reveal(attacker);
        }
    }
}
