package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class FateKeeperPassiveAbility extends PassiveAbility {
    private static final int RANGE = 64;
    private static final int NOTICE = 100;
    private static final Map<String, Long> told = new HashMap<>();

    public FateKeeperPassiveAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    public static boolean applies(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("fate_keeper_passive_ability");
        return ability != null && entity != null && ability.shouldApplyTo(entity);
    }

    public static boolean resists(LivingEntity target, String kind) {
        if (!applies(target)) return false;
        notice(target, kind);
        return true;
    }

    public static void notice(LivingEntity subject, String kind) {
        if (!(subject.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        for (ServerPlayer keeper : level.players()) {
            if (!applies(keeper) || keeper.distanceTo(subject) > RANGE) continue;
            String key = keeper.getUUID() + "/" + subject.getUUID() + "/" + kind;
            if (now < told.getOrDefault(key, 0L)) continue;
            told.put(key, now + NOTICE);
            AbilityUtil.sendActionBar(keeper, Component.translatable("ability.lotmcraft.fate_keeper.sensed", subject.getName(), kind).withColor(0xFFc0f6fc));
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
