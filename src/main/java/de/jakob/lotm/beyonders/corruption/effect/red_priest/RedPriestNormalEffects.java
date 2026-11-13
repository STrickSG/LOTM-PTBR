package de.jakob.lotm.beyonders.corruption.effect.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RedPriestNormalEffects implements CorruptionEffectProvider {

    private static final double RANGE = 40;

    @Override public String getPathway() { return "red_priest"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!CorruptionEffects.hasAtLeast(player, "red_priest", CorruptionTier.NORMAL)) return;
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE), m -> m instanceof Enemy)) mob.setTarget(player);
    }
}
