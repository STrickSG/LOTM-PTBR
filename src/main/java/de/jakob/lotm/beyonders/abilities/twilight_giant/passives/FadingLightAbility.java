package de.jakob.lotm.beyonders.abilities.twilight_giant.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.darkness.bloodline.DarknessBloodline;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FadingLightAbility extends PassiveAbility {
    private static final String UNTIL = "lotm_fading_light_until";

    public FadingLightAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("twilight_giant", 2));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    public static void grant(LivingEntity entity, int ticks) {
        long until = entity.level().getGameTime() + ticks;
        if (entity.getPersistentData().getLong(UNTIL) < until) entity.getPersistentData().putLong(UNTIL, until);
    }

    public static boolean has(LivingEntity entity) {
        if (entity.getPersistentData().getLong(UNTIL) > entity.level().getGameTime()) return true;
        if (DarknessBloodline.has(entity, "twilight_giant")) return true;
        PassiveAbility ability = PassiveAbilityHandler.getById("fading_light_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

    public static boolean isSunAttack(DamageSource source) {
        if (source.is(ModDamageTypes.HOLY) || source.is(ModDamageTypes.HOLY_BASED) || source.is(ModDamageTypes.PURIFICATION) || source.is(ModDamageTypes.LIGHT)) return true;
        return source.getEntity() instanceof LivingEntity attacker && BeyonderData.isBeyonder(attacker) && "sun".equals(BeyonderData.getPathway(attacker));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || !isSunAttack(event.getSource()) || !has(event.getEntity())) return;
        event.setAmount(event.getAmount() * 0.7f);
    }
}
