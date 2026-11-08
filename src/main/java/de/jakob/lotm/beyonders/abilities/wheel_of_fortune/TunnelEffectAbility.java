package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class TunnelEffectAbility extends ToggleAbility {
    public TunnelEffectAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        tickRate = 20;
    }

    public static boolean open(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById("tunnel_effect_ability");
        return ability instanceof TunnelEffectAbility tunnel && tunnel.isActiveForEntity(entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2500;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!open(event.getEntity()) || ignore(event.getSource())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (open(event.getEntity())) event.setCanceled(true);
    }

    private static boolean ignore(DamageSource source) {
        return source.is(ModDamageTypes.MIND_BASED)
                || source.is(ModDamageTypes.SOUL_BASED)
                || source.is(ModDamageTypes.LOOSING_CONTROL)
                || source.is(ModDamageTypes.ORDER)
                || source.is(ModDamageTypes.IMAGINATION)
                || source.is(ModDamageTypes.AWE)
                || source.is(ModDamageTypes.UNLUCK)
                || source.is(ModDamageTypes.HORROR);
    }
}
