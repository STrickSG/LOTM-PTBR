package de.jakob.lotm.beyonders.corruption.effect.justiciar;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class JusticiarNormalEffects implements CorruptionEffectProvider {
    private static final float SANITY_COST = 0.05f;
    private static final Map<UUID, Long> lastCharge = new ConcurrentHashMap<>();
    @Override public String getPathway() { return "justiciar"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) { return 0.10f; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        if (!CorruptionEffects.hasAtLeast(attacker, "justiciar", CorruptionTier.NORMAL)) return;
        LivingEntity target = event.getEntity();
        if (!(target instanceof Animal || target instanceof AbstractVillager || target instanceof NeutralMob)) return;
        long now = attacker.level().getGameTime();
        Long last = lastCharge.get(attacker.getUUID());
        if (last != null && now - last < 20) return;
        lastCharge.put(attacker.getUUID(), now);
        attacker.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSyncIgnoreSequence(-SANITY_COST, attacker);
    }
}