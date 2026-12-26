package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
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
        canBeImitated = false;
        tickRate = 20;
    }

    private  static int LUCK_USE = 1000;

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
        LivingEntity entity = event.getEntity();
        int luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (!open(entity) || ignore(event.getSource()) || luck <= 0) return;
        AbilityUtil.addTargetLuck(entity, entity, -LUCK_USE);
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
                || source.is(ModDamageTypes.HORROR)
                || source.is(ModDamageTypes.DEGENERATION)
                || source.is(ModDamageTypes.EVIL_BASED);
    }
}
