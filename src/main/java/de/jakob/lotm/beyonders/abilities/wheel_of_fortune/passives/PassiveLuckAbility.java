package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.corruption.characteristic.ForeignCharacteristics;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PassiveLuckAbility extends PassiveAbility {
    public static final int FORTUNE_AUTO = -1;
    public static final int FORTUNE_OFF = -2;

    private static final Map<UUID, Integer> fortunePick = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Boolean> luckSuppressed = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Integer> dodgePick = EntityCleanup.track(new HashMap<>());


    public PassiveLuckAbility(String id) {
        super(id);
    }

    public static int fortuneChoice(LivingEntity entity) {
        if (entity == null) return FORTUNE_AUTO;
        return fortunePick.getOrDefault(entity.getUUID(), FORTUNE_AUTO);
    }

    public static void setFortune(LivingEntity entity, int choice) {
        if (entity == null) return;
        int sequence = BeyonderData.getSequence(entity);
        boolean allowed = choice == FORTUNE_AUTO || choice == FORTUNE_OFF || (choice >= 3 && choice <= 7 && choice >= sequence);
        if (!allowed) return;
        fortunePick.put(entity.getUUID(), choice);
    }

    public static boolean luckOff(LivingEntity entity) {
        return entity != null && Boolean.TRUE.equals(luckSuppressed.get(entity.getUUID()));
    }

    public static void setLuckOff(LivingEntity entity, boolean off) {
        if (entity == null) return;
        luckSuppressed.put(entity.getUUID(), off);
    }

    public static int dodgeOrder(LivingEntity entity) {
        if (entity == null) return 0;
        return dodgePick.getOrDefault(entity.getUUID(), 0);
    }

    public static void setDodgeOrder(LivingEntity entity, int order) {
        if (entity == null || order < 0 || order > 2) return;
        dodgePick.put(entity.getUUID(), order);
    }

    public static void payDisaster(LivingEntity entity) {
        if (!luckOff(entity)) return;
        int sequence = Math.max(0, BeyonderData.getSequence(entity));
        int gain = 500 + Math.max(0, 7 - sequence) * 150;
        AbilityUtil.addTargetLuck(entity, entity, gain);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_luck.disaster", gain).withColor(0xFFc0f6fc));
    }

    public static int getNormalLuckForEntity(LivingEntity livingEntity) {
        if (!(PassiveAbilityHandler.getById("passive_luck_ability") instanceof PassiveLuckAbility instance)) {
            return 0;
        }

        int sequence;
        if (instance.shouldApplyTo(livingEntity)) {
            sequence = BeyonderData.getSequence(livingEntity);
        } else {
            sequence = ForeignCharacteristics.strongestSequence(livingEntity, "wheel_of_fortune", 1, 7);
            if (sequence < 0) return 0;
        }
        if (sequence < 0 || sequence > 9) return 0;

        int cap = LuckHandler.capForSequence(sequence);
        return cap <= 0 ? 0 : cap;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "wheel_of_fortune", 7
        ));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
