package de.jakob.lotm.beyonders.abilities.abyss.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WordImmunityAbility extends PassiveAbility {

    public static final Set<LivingEntity> IMMUNE_ENTITIES = ConcurrentHashMap.newKeySet();

    public WordImmunityAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 3));
    }

    public static boolean immuneToVoice(LivingEntity caster, LivingEntity target) {
        if (!IMMUNE_ENTITIES.contains(target)) return false;
        WordImmunityAbility ability = (WordImmunityAbility) PassiveAbilityHandler.getById("word_immunity_abyss_ability");
        if (ability == null || !ability.shouldApplyTo(target)) return false;
        return BeyonderData.getSequence(caster) >= BeyonderData.getSequence(target);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (entity.tickCount % 20 == 0) {
            IMMUNE_ENTITIES.removeIf(e -> e.isRemoved() || !this.shouldApplyTo(e));
        }
        IMMUNE_ENTITIES.add(entity);
        if (entity.hasEffect(MobEffects.CONFUSION)) {
            entity.removeEffect(MobEffects.CONFUSION);
        }
        if (entity.hasEffect(MobEffects.BLINDNESS)) {
            entity.removeEffect(MobEffects.BLINDNESS);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!IMMUNE_ENTITIES.contains(event.getEntity())) {
            return;
        }
        WordImmunityAbility ability = (WordImmunityAbility) PassiveAbilityHandler.getById("word_immunity_abyss_ability");
        if (!ability.shouldApplyTo(event.getEntity())) {
            IMMUNE_ENTITIES.remove(event.getEntity());
            return;
        }
        var effectHolder = event.getEffectInstance().getEffect();
        if (effectHolder == MobEffects.CONFUSION || effectHolder == MobEffects.BLINDNESS) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}