package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SunCreationAbility extends Ability {

    private static final int MAX_TRUE_SUNS = 3;
    private static final double HEIGHT = 30;
    private final boolean trueSun;

    public SunCreationAbility(String id, boolean trueSun) {
        super(id, trueSun ? 120 : 300, "light_source", "light_strong", "purification");
        this.trueSun = trueSun;
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return trueSun ? 40000 : 20000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (trueSun) {
            List<TrueSunEntity> own = TrueSunEntity.of(serverLevel, entity.getUUID(), true);
            for (TrueSunEntity sun : own) {
                if (sun.position().distanceTo(entity.position()) <= 12) {
                    sun.discard();
                    level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 4f, .5f);
                    AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.true_sun_creation.dismissed").withColor(0xffd04f));
                    return;
                }
            }
            if (own.size() >= MAX_TRUE_SUNS) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.true_sun_creation.max", MAX_TRUE_SUNS).withColor(0xffd04f));
                return;
            }
        }

        Vec3 pos = AbilityUtil.getTargetLocation(entity, 60, 2).add(0, HEIGHT, 0);
        TrueSunEntity sun = TrueSunEntity.create(ModEntities.TRUE_SUN.get(), level, entity, trueSun ? TrueSunEntity.TRUE : TrueSunEntity.CREATED);
        sun.setPos(pos);
        serverLevel.addFreshEntity(sun);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 8f, .5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 3f, .4f);
    }
}
