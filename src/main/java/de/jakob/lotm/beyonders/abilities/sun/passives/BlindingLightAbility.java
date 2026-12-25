package de.jakob.lotm.beyonders.abilities.sun.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.sun.SpearOfLightAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BlindingLightAbility extends PassiveAbility {

    private static final double RADIUS = 100;
    private static final int GLARE_TICKS = 20 * 60;
    private static final Map<UUID, Long> GLARING = EntityCleanup.track(new HashMap<>());
    private static final ThreadLocal<Boolean> REDIRECTING = ThreadLocal.withInitial(() -> false);
    private static BlindingLightAbility instance;

    public BlindingLightAbility(String id) {
        super(id);
        instance = this;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 0));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {}

    private static float chance(int seq) {
        return switch (seq) {
            case 0 -> 0.10f;
            case 1 -> 0.15f;
            case 2 -> 0.20f;
            case 3 -> 0.25f;
            case 4 -> 0.30f;
            default -> 0.50f;
        };
    }

    @SubscribeEvent
    public static void onSunAbility(AbilityUsedEvent event) {
        LivingEntity user = event.getEntity();
        Ability ability = event.getAbility();
        if (instance == null || user == null || ability == null || user.level().isClientSide) return;
        if (!ability.getRequirements().containsKey("sun") || !instance.shouldApplyTo(user)) return;
        GLARING.put(user.getUUID(), user.level().getGameTime() + GLARE_TICKS);
    }

    private static boolean dazzled(LivingEntity user) {
        if (GLARING.isEmpty() || !(user.level() instanceof ServerLevel level)) return false;
        long now = level.getGameTime();
        for (ServerPlayer sun : level.players()) {
            Long until = GLARING.get(sun.getUUID());
            if (until == null || until < now || sun == user || sun.distanceTo(user) > RADIUS || AllyUtil.areAllies(sun, user)) continue;
            return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || user.level().isClientSide || REDIRECTING.get() || !BeyonderData.isBeyonder(user) || !dazzled(user)) return;
        float p = chance(BeyonderData.getSequence(user));
        if (user.getRandom().nextFloat() < p) {
            SpearOfLightAbility.misfire(user, event.getAbility());
            event.setCanceled(true);
            return;
        }
        if (user.getRandom().nextFloat() < p && user.level() instanceof ServerLevel level) {
            List<Ability> others = new ArrayList<>(LOTMCraft.abilityHandler.getAllAbilitiesForEntity(user));
            others.removeIf(a -> a == event.getAbility() || !a.canUse(user));
            if (others.isEmpty()) return;
            event.setCanceled(true);
            REDIRECTING.set(true);
            try {
                others.get(user.getRandom().nextInt(others.size())).useAbility(level, user);
            } finally {
                REDIRECTING.set(false);
            }
        }
    }
}
