package de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WheelOfFortuneMajorEffects implements CorruptionEffectProvider {

    private static final float CRIT_CHANCE = 0.25f;
    private static final float CRIT_MULTIPLIER = 1.5f;

    @Override public String getPathway() { return "wheel_of_fortune"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    public static int penalty(LivingEntity entity) {return -(4 + Math.max(0, 4 - BeyonderData.getSequence(entity)));}
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!CorruptionEffects.hasAtLeast(player, "wheel_of_fortune", CorruptionTier.MAJOR)) return;
        if (player.getRandom().nextFloat() < CRIT_CHANCE) event.setAmount(event.getAmount() * CRIT_MULTIPLIER);
    }
}