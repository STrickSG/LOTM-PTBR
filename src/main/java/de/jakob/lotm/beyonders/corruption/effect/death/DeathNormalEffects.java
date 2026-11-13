package de.jakob.lotm.beyonders.corruption.effect.death;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DeathNormalEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "death"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!CorruptionEffects.hasAtLeast(player, "death", CorruptionTier.NORMAL)) return;
        if (!BeyonderData.isBeyonder(player) || player.getMaxHealth() <= 0) return;
        float fraction = Math.min(1f, event.getNewDamage() / player.getMaxHealth());
        float drain = fraction * BeyonderData.getMaxSpirituality(player);
        BeyonderData.setSpirituality(player, Math.max(0f, BeyonderData.getSpirituality(player) - drain));
    }
}
