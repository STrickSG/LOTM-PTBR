package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.error.handler.DeceitHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncDangerArrowsOverlayPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class PassivePerceptionAbility extends PassiveAbility {

    private static final float[] DODGE = {
            0.325f, 0.30f, 0.275f, 0.25f, 0.20f, 0.15f, 0.125f, 0.10f, 0.075f, 0.05f
    };

    private final Map<UUID, Long> nextWarning = new HashMap<>();
    private final Map<UUID, UUID> gazed = new HashMap<>();
    private final Map<UUID, UUID> sensedCastle = new HashMap<>();

    public PassivePerceptionAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 9));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        int sequence = BeyonderData.getSequence(player);
        if (sequence < 0 || sequence > 9) return;

        warn(player, server, sequence);
        senseCastle(player, server, sequence);
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        nextWarning.remove(entity.getUUID());
        gazed.remove(entity.getUUID());
        sensedCastle.remove(entity.getUUID());
    }

    private void warn(ServerPlayer player, ServerLevel level, int sequence) {
        long now = level.getGameTime();
        boolean constant = sequence <= 2;
        if (!constant && now < nextWarning.getOrDefault(player.getUUID(), 0L)) return;

        LivingEntity threat = nearestThreat(player, level, sequence);
        if (threat == null) return;

        if (!constant) {
            nextWarning.put(player.getUUID(), now + warningCooldown(sequence));
            if (sequence > 4 && level.getRandom().nextFloat() >= 0.5f) return;
        }

        double dx = threat.getX() - player.getX();
        double dz = threat.getZ() - player.getZ();
        String direction = direction(dx, dz, player.getYRot());
        PacketHandler.sendToPlayer(player, new SyncDangerArrowsOverlayPacket(direction, constant ? 40 : 80));
        if (constant) return;

        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_perception.threat", direction).withColor(getColorForPathway("wheel_of_fortune")));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), player.getSoundSource(), 0.6f, 1.6f);
    }

    private void senseCastle(ServerPlayer player, ServerLevel level, int sequence) {
        if (!spiritVision(player)) {
            gazed.remove(player.getUUID());
            sensedCastle.remove(player.getUUID());
            return;
        }

        ServerPlayer castle = nearestCastle(player, level, range(sequence));
        if (castle == null) {
            gazed.remove(player.getUUID());
            sensedCastle.remove(player.getUUID());
            return;
        }
        if (!castle.getUUID().equals(sensedCastle.get(player.getUUID()))) {
            sensedCastle.put(player.getUUID(), castle.getUUID());
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_perception.sefirah").withColor(getColorForPathway("wheel_of_fortune")));
        }

        LivingEntity looked = AbilityUtil.getTargetEntity(player, range(sequence), 1.2f, true, true);
        if (looked == castle) {
            if (!castle.getUUID().equals(gazed.get(player.getUUID()))) {
                gazed.put(player.getUUID(), castle.getUUID());
                drainSanity(player, BeyonderData.getSequence(castle));
            }
            return;
        }
        gazed.remove(player.getUUID());
    }

    private static void drainSanity(ServerPlayer player, int castleSequence) {
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT.get());
        sanity.setSanityAndSync(sanity.getSanity() * 0.15f, player);
        VisionaryLoosingControlHandler.forceApplyEffect(player, castleSequence, 2);
    }

    private LivingEntity nearestThreat(ServerPlayer player, ServerLevel level, int sequence) {
        LivingEntity nearest = null;
        double best = range(sequence) * (double) range(sequence);
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, player.position(), range(sequence))) {
            if (!isThreat(player, other, sequence)) continue;
            double dist = other.distanceToSqr(player);
            if (dist < best) {
                best = dist;
                nearest = other;
            }
        }
        return nearest;
    }

    private static boolean isThreat(ServerPlayer player, LivingEntity other, int sequence) {
        if (tooStrong(sequence, other)) return false;
        if (DeceitHandler.isHiddenFromIntuition(player, other)) return false;
        if (other instanceof Player) return !AllyUtil.areAllies(player, other);
        return other instanceof Monster;
    }

    private static ServerPlayer nearestCastle(ServerPlayer player, ServerLevel level, int radius) {
        ServerPlayer nearest = null;
        double best = radius * (double) radius;
        for (ServerPlayer other : level.players()) {
            if (other == player) continue;
            if (!"sefirah_castle".equalsIgnoreCase(SefirahHandler.getClaimedSefirot(other))) continue;
            double dist = other.distanceToSqr(player);
            if (dist <= best) {
                best = dist;
                nearest = other;
            }
        }
        return nearest;
    }

    private static boolean spiritVision(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("spirit_vision_ability") instanceof SpiritVisionAbility vision
                && vision.isActiveForEntity(entity);
    }

    private static boolean tooStrong(int sequence, LivingEntity other) {
        return BeyonderData.isBeyonder(other) && sequence - BeyonderData.getSequence(other) >= 3;
    }

    private static long warningCooldown(int sequence) {
        return 200L + sequence * 250L;
    }

    private static int range(int sequence) {
        return 24 + (9 - sequence);
    }

    private static float dodgeChance(int sequence) {
        if (sequence < 0 || sequence > 9) return 0f;
        return DODGE[sequence];
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        PassivePerceptionAbility ability = (PassivePerceptionAbility) PassiveAbilityHandler.getById("passive_perception_ability");
        if (ability == null) return;

        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim && ability.shouldApplyTo(attacker)) {
            int sequence = BeyonderData.getSequence(attacker);
            if (!tooStrong(sequence, victim) && attacker.level().getRandom().nextFloat() < dodgeChance(sequence) / 2f) {
                event.setAmount(event.getAmount() * 2f);
            }
        }

        if (!ability.shouldApplyTo(victim)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        int sequence = BeyonderData.getSequence(victim);
        if (tooStrong(sequence, attacker)) return;
        if (victim.level().getRandom().nextFloat() >= dodgeChance(sequence)) return;

        event.setCanceled(true);
        victim.playSound(SoundEvents.ARMOR_STAND_BREAK, 1, 1);
        AbilityUtil.sendActionBar(victim, Component.translatable("lotm.dodged_attack").withColor(getColorForPathway("wheel_of_fortune")));
    }

    private static String direction(double dx, double dz, float playerYaw) {
        double relativeYaw = (Math.toDegrees(Math.atan2(dz, dx)) - 90.0 - playerYaw) % 360;
        relativeYaw = (relativeYaw + 360) % 360;
        String[] directions = {
                "North", "North-East", "East", "South-East",
                "South", "South-West", "West", "North-West", "North"
        };
        return directions[(int) Math.floor((relativeYaw + 22.5) / 45)];
    }
}
