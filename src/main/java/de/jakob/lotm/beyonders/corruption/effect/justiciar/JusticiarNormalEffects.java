package de.jakob.lotm.beyonders.corruption.effect.justiciar;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// your body is like brass, skin tinted brassy, you sink in water, any time you hurt a peaceful or neutral mob you lose sanity, and lightning will come to you like a lightning rod.
//sinking: every tick in water you are pulled down and cannot swim up
//lightning rod: in a thunderstorm, while you can see the sky, a real lightning bolt strikes you
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class JusticiarNormalEffects implements CorruptionEffectProvider {
    private static final float SANITY_COST = 0.05f;
    private static final String ROD_TIMER = "justiciar_lightning_rod";
    private static final int ROD_COOLDOWN_TICKS = 20 * 30;
    private static final float ROD_CHANCE_PER_TICK = 0.004f;

    private static final Map<UUID, Long> lastCharge = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "justiciar"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        // sink like brass
        if (!player.isCreative() && !player.isSpectator() && !player.getAbilities().flying && player.isInWater()) {
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(m.x * 0.95, Math.min(m.y, 0.0) - 0.06, m.z * 0.95);
            player.hurtMarked = true;
        }
        // lightning rod
        ServerLevel level = player.serverLevel();
        if (level.isThundering() && level.canSeeSky(player.blockPosition())
                && TriggerTimers.rollReady(player, ROD_TIMER, ROD_COOLDOWN_TICKS, ROD_CHANCE_PER_TICK)) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(player.blockPosition()));
                level.addFreshEntity(bolt);
            }
        }
    }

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

    @Override
    public void reset(ServerPlayer player) {
        lastCharge.remove(player.getUUID());
        TriggerTimers.forget(player.getUUID(), ROD_TIMER);
    }
}