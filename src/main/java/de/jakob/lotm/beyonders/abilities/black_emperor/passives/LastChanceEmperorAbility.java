package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

import java.util.Map;

@EventBusSubscriber
public class LastChanceEmperorAbility extends PassiveAbility {
    public LastChanceEmperorAbility(String id) {
        super(id);
    }
    private static final String LAST_TAG = "LAST_CHANCE";
    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 5);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(!(entity instanceof ServerPlayer player)) return;

        double threshold = BeyonderData.getSequence(entity) <= 2 ? 0.20 : 0.10;
        boolean spent = BeyonderData.getSequence(entity) <= 0 && BeyonderData.isBeyonder(entity) && BeyonderData.getSpirituality(entity) <= 0.5f;
        if((entity.getHealth() <= entity.getMaxHealth()*threshold || spent) && !entity.getPersistentData().getBoolean(LAST_TAG)) {
            entity.getPersistentData().putBoolean(LAST_TAG, true);
        } else if(entity.getHealth() >= entity.getMaxHealth()*Math.min(1.0, threshold + 0.2)) {
            entity.getPersistentData().putBoolean(LAST_TAG, false);
        }
    }

    @SubscribeEvent
    public static void onLivingKnockback(LivingKnockBackEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(LAST_TAG)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUsedEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getPersistentData().getBoolean(LAST_TAG) && BeyonderData.getSequence(player) <= 4) {
            Ability a = event.getAbility();
            if(a == null) return;
            AbilityCooldownComponent component = player.getData(ModAttachments.COOLDOWN_COMPONENT.get());
            if(component.isOnCooldown(a.getId())) {
                component.setCooldown(a.getId(), (int) (component.getRemainingCooldown(a.getId())*0.3));
                AbilityCooldownComponent.syncToClient(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingIncomingDamageEvent event) {
        if(!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (player.getPersistentData().getBoolean(LAST_TAG) && BeyonderData.getSequence(player) <= 4) {
            event.setAmount((float) (event.getAmount()*1.5));
        }
    }
}
