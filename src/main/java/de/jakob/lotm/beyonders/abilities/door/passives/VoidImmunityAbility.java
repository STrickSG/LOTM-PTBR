package de.jakob.lotm.beyonders.abilities.door.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class VoidImmunityAbility extends PassiveAbility {
    public static final Set<LivingEntity> IMMUNE_ENTITIES = ConcurrentHashMap.newKeySet();

    public VoidImmunityAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("door", 3));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (entity.tickCount % 20 == 0) {
            IMMUNE_ENTITIES.removeIf(e -> e.isRemoved() || !this.shouldApplyTo(e));
        }
        IMMUNE_ENTITIES.add(entity);
    }

    @SubscribeEvent
    public static void onLivingTakeVoidDamage(LivingIncomingDamageEvent event) {
        if(!IMMUNE_ENTITIES.contains(event.getEntity()))
            return;

        if(event.getEntity().position().y < -1000)
            return;

        // Get the damage source
        var source = event.getSource();

        var damageTypeKey = source.typeHolder().unwrapKey();

        if (damageTypeKey.isPresent() && damageTypeKey.get().equals(ResourceKey.create(Registries.DAMAGE_TYPE, DamageTypes.FELL_OUT_OF_WORLD.location()))) {
            event.setCanceled(true);
        }
    }
}
