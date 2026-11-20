package de.jakob.lotm.beyonders.corruption.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CorruptionEffectHandler {
    private static final float MIN_CAP = 0.1f;
    @SubscribeEvent
    public static void onPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        if (player.isCreative() || player.isSpectator()) return;
        CorruptionComponent component = CorruptionManager.get(player);
        float reduction = 0f;
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) {
            CorruptionEffectProvider provider = CorruptionEffectRegistry.get(entry.getKey());
            if (provider == null) continue;
            provider.tick(player, entry.getValue());
            reduction += provider.sanityCapReduction(player, entry.getValue());
        }
        if (reduction > 0f) {
            float cap = Math.max(MIN_CAP, 1f - reduction);
            SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
            if (sanity.getSanity() > cap) sanity.setSanityAndSync(cap, player);
        }
    }
}