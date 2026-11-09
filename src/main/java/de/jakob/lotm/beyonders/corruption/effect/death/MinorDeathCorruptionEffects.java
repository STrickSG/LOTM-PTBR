package de.jakob.lotm.beyonders.corruption.effect.death;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

//Cotard's delusion: food restores half as much (CorruptionFoodHandler) and all healing is halved.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MinorDeathCorruptionEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "death"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!CorruptionEffects.has(event.getEntity(), "death")) return;
        event.setAmount(event.getAmount() * 0.5f);
    }
}