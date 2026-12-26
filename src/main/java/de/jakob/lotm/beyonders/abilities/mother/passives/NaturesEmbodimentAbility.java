package de.jakob.lotm.beyonders.abilities.mother.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.events.custom.AbilitySealedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class NaturesEmbodimentAbility extends PassiveAbility {
    private static NaturesEmbodimentAbility instance;

    public NaturesEmbodimentAbility(String id) {
        super(id);
        instance = this;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && !entity.level().isClientSide && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onHeal(LivingHealEvent event) {
        if (event.isCanceled() && has(event.getEntity())) event.setCanceled(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegenerationRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect().is(MobEffects.REGENERATION) && has(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSealed(AbilitySealedEvent event) {
        if (event.getTargetEntity() != null && has(event.getTargetEntity())) event.setDuration(Math.max(1, event.getDuration() / 2));
    }
}
