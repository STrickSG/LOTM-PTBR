package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;


import java.util.Map;
import java.util.WeakHashMap;

public class MentalResistanceEmperor extends PassiveAbility {
    public MentalResistanceEmperor(String id) {
        super(id);
    }
    private static final String ECHO_TAG = "MENTAL_ECHO_UNTIL";
    private static final Map<LivingEntity, Float> LAST_SANITY = new WeakHashMap<>();
    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 8);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(level.isClientSide()) return;
        SanityComponent sanity = entity.getData(ModAttachments.SANITY_COMPONENT.get());
        float currentSanity = sanity.getSanity();
        float lastSanity = LAST_SANITY.getOrDefault(entity, currentSanity);
        if(currentSanity < lastSanity) {
            float difference = lastSanity - currentSanity;
            float resistance = difference*0.3f;
            sanity.increaseSanityAndSyncIgnoreSequence(resistance, entity);
            entity.setData(ModAttachments.SANITY_COMPONENT.get(), sanity);
            echo(entity, difference);
        }
        LAST_SANITY.put(entity, entity.getData(ModAttachments.SANITY_COMPONENT.get()).getSanity());
    }

    private static void echo(LivingEntity entity, float difference) {
        if(difference < 0.02f) return;
        int sequence = BeyonderData.getSequence(entity);
        if(sequence > 4) return;
        long now = entity.level().getGameTime();
        if(entity.getPersistentData().getLong(ECHO_TAG) > now) return;
        LivingEntity mind = mindBehind(entity);
        if(mind == null) return;
        entity.getPersistentData().putLong(ECHO_TAG, now + 100);
        mind.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
        if(sequence <= 1) {
            mind.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
        }
    }

    private static LivingEntity mindBehind(LivingEntity entity) {
        LivingEntity attacker = entity.getLastHurtByMob();
        if(attacker != null && attacker.isAlive() && attacker != entity && !AllyUtil.areAllies(entity, attacker)) {
            return attacker;
        }
        LivingEntity nearest = null;
        double best = 256.0;
        for(LivingEntity other : entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(16))) {
            if(other == entity || !other.isAlive() || !BeyonderData.isBeyonder(other) || AllyUtil.areAllies(entity, other)) continue;
            double distance = other.distanceToSqr(entity);
            if(distance >= best) continue;
            best = distance;
            nearest = other;
        }
        return nearest;
    }


}
