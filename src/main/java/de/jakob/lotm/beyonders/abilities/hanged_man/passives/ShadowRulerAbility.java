package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.HangedManSummonEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ShadowRulerAbility extends PassiveAbility {

    public ShadowRulerAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    public static boolean isShadowCreature(LivingEntity entity) {
        if (entity instanceof HangedManSummonEntity && !(entity instanceof FleshServantEntity)) return true;
        return entity.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("shadow");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 20 >= 5) return;
        entity.removeEffect(MobEffects.DARKNESS);
        entity.removeEffect(MobEffects.BLINDNESS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(32), m -> m.getTarget() == entity)) {
            if (!isShadowCreature(mob)) continue;
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }
}
