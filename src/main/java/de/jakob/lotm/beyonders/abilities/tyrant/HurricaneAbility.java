package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class HurricaneAbility extends SelectableAbility {
    private static final int RISE_TICKS = 60;
    private static final float RAIN_BONUS = 1.2f;
    private static final float THUNDER_BONUS = 1.5f;

    public HurricaneAbility(String id) {
        super(id, 10f, "explosion");
        optimalDistance = 15.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f, 4000f, 2250f, 1500f, 1200f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(6, 7, 8, 9, 10));

        baseDamage = 3f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 600;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.hurricane.control",
                "ability.lotmcraft.hurricane.uncontrollable"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(level.isClientSide()) return;
        boolean control = abilityIndex == 0 && entity instanceof Player;

        LivingEntity target = control ? null : AbilityUtil.getTargetEntity(entity, baseDistance, 3);
        Vec3 pos = AbilityUtil.getTargetLocation(entity, baseDistance, 2);

        float weather = level.isThundering() ? THUNDER_BONUS : level.isRaining() ? RAIN_BONUS : 1f;
        TornadoEntity tornado =
                new TornadoEntity(ModEntities.TORNADO.get(), level,
                        .15f, baseDamage * weather, entity, target, 1.5f);

        tornado.setPos(pos);
        tornado.setRise(RISE_TICKS);
        tornado.setFollowCursor(control);
        tornado.setSevering(true);
        level.addFreshEntity(tornado);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 3f, 0.4f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, NPCAI.castRange(entity)) ? 1 : -1;
    }
}
