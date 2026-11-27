package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayPriorityResolver;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CorruptionAbilityStrength {

    public static final String MODIFIER_ID = "corruption_ability_strength";
    public static final float PER_TIER = 0.05f;

    private CorruptionAbilityStrength() {}

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!BeyonderData.isBeyonder(player)) return;

        BeyonderData.removeModifier(player, MODIFIER_ID);
        if (player.isCreative() || player.isSpectator()) return;

        CorruptionComponent component = CorruptionManager.get(player);
        String pathway = PathwayPriorityResolver.getBeneficialPathway(player, component);
        if (pathway == null) return;

        CorruptionTier tier = component.getTier(pathway);
        if (tier != CorruptionTier.NONE) BeyonderData.addModifier(player, MODIFIER_ID, 1.0 + PER_TIER * tier.level());
    }
}