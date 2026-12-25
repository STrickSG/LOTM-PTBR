package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravel;
import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravelToggle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public class BecomeOneWithNatureAbility extends EarthTravelToggle {

    public BecomeOneWithNatureAbility(String id) {
        super(id, EarthTravel.Mode.NATURE);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected boolean canBegin(Player player) {
        if (!isNatureRealm(player.level())) {
            MotherUtil.warn(player, "ability.lotmcraft.become_one_with_nature_ability.wrong_world");
            return false;
        }
        if (!EarthTravel.nearLand(player.level(), player.getBoundingBox(), EarthTravel.NATURE_HOVER)) {
            MotherUtil.warn(player, "ability.lotmcraft.become_one_with_nature_ability.no_ground");
            return false;
        }
        return true;
    }

    public static boolean isNatureRealm(net.minecraft.world.level.Level level) {
        var id = level.dimension().location();
        return level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                || (id.getNamespace().equals(de.jakob.lotm.LOTMCraft.MOD_ID) && id.getPath().equals("nature"));
    }

    @Override
    protected void onBegin(ServerLevel level, LivingEntity entity) {
        entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
    }

    @Override
    protected void onEnd(ServerLevel level, LivingEntity entity) {
        MobEffectInstance vision = entity.getEffect(MobEffects.NIGHT_VISION);
        if (vision != null && vision.isInfiniteDuration()) entity.removeEffect(MobEffects.NIGHT_VISION);
    }

    @Override
    public void tick(net.minecraft.world.level.Level level, LivingEntity entity) {
        super.tick(level, entity);
        if (!level.isClientSide && !entity.hasEffect(MobEffects.NIGHT_VISION))
            entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
    }

    @Override
    protected float emergeDamage(LivingEntity entity) {
        return 30f * multiplier(entity);
    }
}
