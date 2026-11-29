package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class IceSkatingAbility extends PassiveAbility {
    public static final String ID = "ice_skating_ability";

    public IceSkatingAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        BlockPos below = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
        if (!level.getBlockState(below).is(BlockTags.ICE) && !level.getBlockState(below.below()).is(BlockTags.ICE)) return;
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, false, false, false));
    }
}
