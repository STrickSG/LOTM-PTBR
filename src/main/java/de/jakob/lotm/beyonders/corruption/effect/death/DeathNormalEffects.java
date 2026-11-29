package de.jakob.lotm.beyonders.corruption.effect.death;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

//pale white feathers grow from your body; all damage done to you also damages your spirituality.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DeathNormalEffects implements CorruptionEffectProvider {
    private static final float SPIRITUALITY_PER_DAMAGE = 20.0f;
    @Override public String getPathway() { return "death"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (player.tickCount % 10 != 0) return;
        player.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.3, 0.5, 0.3, 0.01);
    }
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() <= 0f) return;
        if (!CorruptionEffects.hasAtLeast(player, "death", CorruptionTier.NORMAL)) return;
        if (!BeyonderData.isBeyonder(player)) return;
        float drain = event.getNewDamage() * SPIRITUALITY_PER_DAMAGE;
        BeyonderData.setSpirituality(player, Math.max(0f, BeyonderData.getSpirituality(player) - drain));
    }
}
