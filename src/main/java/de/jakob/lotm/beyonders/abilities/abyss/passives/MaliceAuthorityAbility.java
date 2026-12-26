package de.jakob.lotm.beyonders.abilities.abyss.passives;

import de.jakob.lotm.LOTMCraft;

import net.neoforged.fml.common.EventBusSubscriber;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.HashMap;
import java.util.Map;

// The @SubscribeEvent handlers below were never registered without this, so they never ran
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MaliceAuthorityAbility extends PassiveAbility {
    public MaliceAuthorityAbility(String id) {
        super(id);
        canBeImitated = false;
    }
    @Override
    public Map<String, Integer> getRequirements() {return new HashMap<>(Map.of("abyss", 2));}
    @Override
    public void tick(Level level, LivingEntity entity) {
        //No fear part of their authority is fear itself
        MobEffectInstance Fear = entity.getEffect(ModEffects.FEAR);
        if (Fear != null) {entity.removeEffect(ModEffects.FEAR);}
    }
    @SubscribeEvent
    public static void onEntityDamage(LivingDamageEvent.Pre event) {
        var src = event.getSource();
        if (!(src.is(ModDamageTypes.LOOSING_CONTROL) || src.is(ModDamageTypes.HORROR) || src.is(ModDamageTypes.TORTURE) || src.is(ModDamageTypes.AWE))) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity caster)) return;
        if (caster == entity) return;
        PassiveAbility ability = PassiveAbilityHandler.getById("malice_authority_ability");
        if (ability == null || !ability.shouldApplyTo(entity)) return;
        int casterSeq = BeyonderData.getSequence(caster);
        if (casterSeq >= 3) {
            event.setNewDamage(0);
            return;
        }
        if (casterSeq == 2) {
            event.setNewDamage(event.getNewDamage() * 0.50F);
            return;
        }
        if (casterSeq == 1) {
            event.setNewDamage(event.getNewDamage() * 0.75F);
        }
    }
    public static boolean isActiveFor(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("malice_authority_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

}
