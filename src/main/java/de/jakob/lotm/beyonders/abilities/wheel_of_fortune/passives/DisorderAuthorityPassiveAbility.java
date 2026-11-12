package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.FateAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DisorderAuthorityPassiveAbility extends PassiveAbility {
    public DisorderAuthorityPassiveAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    public static boolean immune(LivingEntity entity) {
        return immune(null, entity);
    }

    public static boolean immune(LivingEntity caster, LivingEntity entity) {
        if (!applies(entity)) return false;
        if (caster == null || caster == entity || !BeyonderData.isBeyonder(caster)) return true;
        return BeyonderData.getSequence(caster) >= BeyonderData.getSequence(entity);
    }

    public static boolean skipsAoe(LivingEntity entity) {
        return skipsAoe(null, entity);
    }

    private static final ThreadLocal<Boolean> SKIP = ThreadLocal.withInitial(() -> false);

    public static void skipAoe(Runnable work) {
        boolean previous = SKIP.get();
        SKIP.set(true);
        try {
            work.run();
        } finally {
            SKIP.set(previous);
        }
    }

    public static boolean skipsAoe(LivingEntity caster, LivingEntity entity) {
        if (entity == null || !applies(entity)) return false;
        if (SKIP.get() || caster == null || caster == entity || !BeyonderData.isBeyonder(caster)) return true;
        if ("tyrant".equals(BeyonderData.getPathway(caster)) && BeyonderData.getSequence(caster) == 0) return false;
        return BeyonderData.getSequence(caster) >= BeyonderData.getSequence(entity);
    }

    public static boolean rejectsCue(UUID casterId, LivingEntity target) {
        return cueWindow(casterId, target) < -1;
    }

    public static int cueWindow(UUID casterId, LivingEntity target) {
        if (target == null || !immune(target)) return -1;
        if (casterId == null) return -2;
        Integer casterSeq = null;
        boolean visionary = false;
        if (target.level() instanceof ServerLevel level) {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null) {
                casterSeq = BeyonderData.getSequence(caster);
                visionary = "visionary".equals(BeyonderData.getPathway(caster));
            }
        }
        if (!visionary) {
            var stored = BeyonderData.playerMap.get(casterId);
            if (stored.isPresent() && "visionary".equals(stored.get().pathway())) {
                visionary = true;
                if (casterSeq == null) casterSeq = stored.get().sequence() == null ? 9 : stored.get().sequence();
            }
        }
        if (casterSeq != null && casterSeq <= 0 && FateAbility.commandsFate(casterId, target.level())) return 0;
        if (!visionary || casterSeq == null) return -2;
        int advantage = BeyonderData.getSequence(target) - casterSeq;
        if (advantage >= 2) return 0;
        if (advantage == 1) return 5;
        if (advantage < 0) return -2;
        return 8;
    }

    private static boolean applies(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("disorder_authority_passive_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
