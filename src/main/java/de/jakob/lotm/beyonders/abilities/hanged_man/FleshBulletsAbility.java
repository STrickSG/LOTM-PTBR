package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshBulletEntity;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class FleshBulletsAbility extends Ability {

    private static final int BULLETS = 6;

    public FleshBulletsAbility(String id) {
        super(id, 1.5f, "flesh");
        optimalDistance = 10.0f;
        baseDamage = 2.8f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 18;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!HangedManUtil.consumeReserve(entity, 4)) return;
        float damage = baseDamage;
        ServerScheduler.scheduleRepeating(0, 2, BULLETS, () -> {
            if (!entity.isAlive()) return;
            FleshBulletEntity bullet = new FleshBulletEntity(serverLevel, entity, damage);
            bullet.setPos(entity.getEyePosition().add(entity.getLookAngle().scale(0.5)).add(0, -0.25, 0));
            bullet.shootFromRotation(entity, entity.getXRot(), entity.getYRot(), 0f, 2.8f, 2.2f);
            serverLevel.addFreshEntity(bullet);
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.7f, 1.2f + random.nextFloat() * 0.3f);
        }, serverLevel, () -> true);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 30);
    }
}
