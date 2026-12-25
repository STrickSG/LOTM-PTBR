package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WarAuthorityAbility extends Ability {

    private static final double RADIUS = 48;
    private static final int DURATION = 20 * 30;
    private static final float SANITY_PENALTY = 0.3f;

    private record Duty(UUID caster, int casterSeq, UUID area, Vec3 center, double radius, UUID target, long deadline) {
    }

    private static final Map<UUID, Duty> DUTIES = new ConcurrentHashMap<>();

    public WarAuthorityAbility(String id) {
        super(id, 90, "morale_boost");
        canBeShared = false;
        optimalDistance = 20f;
        hasDynamicSpirituality = true;
        canBeImitated = false;
        dynamicSpirituality = new LinkedList<>(List.of(20000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 20000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 center = entity.position();
        double radius = RADIUS * Math.max(1, multiplier(entity));
        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        UUID area = UUID.randomUUID();
        long deadline = serverLevel.getGameTime() + DURATION;

        EffectManager.playEffect(EffectIds.WAR_AUTHORITY, center.x, center.y, center.z, serverLevel, EffectParams.ofParams((float) radius));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 8f, 0.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3f, 0.5f);

        for (LivingEntity e : fighters(serverLevel, entity, center, radius)) {
            if (e instanceof ServerPlayer player) assignDuty(serverLevel, entity, player, casterSeq, area, center, radius, deadline);
        }

        ServerScheduler.scheduleForDuration(0, 20, DURATION, () -> incite(serverLevel, entity, center, radius),
                () -> endWar(serverLevel, area), serverLevel);
    }

    private static List<LivingEntity> fighters(ServerLevel level, LivingEntity caster, Vec3 center, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, center, radius)) {
            if (AllyUtil.areAllies(caster, e) || SubordinateUtils.isSubordinateOf(e, caster.getUUID())) continue;
            if (e instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            out.add(e);
        }
        return out;
    }

    private static void incite(ServerLevel level, LivingEntity caster, Vec3 center, double radius) {
        List<LivingEntity> fighters = fighters(level, caster, center, radius);
        for (LivingEntity e : fighters) {
            if (!(e instanceof Mob mob) || mob.getAttribute(Attributes.ATTACK_DAMAGE) == null) continue;
            LivingEntity current = mob.getTarget();
            if (current != null && current.isAlive() && current != caster && fighters.contains(current)) continue;
            fighters.stream()
                    .filter(other -> other != e && other.isAlive())
                    .min(Comparator.comparingDouble(other -> other.distanceToSqr(e)))
                    .ifPresent(mob::setTarget);
        }
    }

    private static void assignDuty(ServerLevel level, LivingEntity caster, ServerPlayer player, int casterSeq, UUID area,
                                   Vec3 center, double radius, long deadline) {
        List<LivingEntity> candidates = fighters(level, caster, center, radius);
        candidates.remove(player);
        if (candidates.isEmpty()) return;
        candidates.sort(Comparator.<LivingEntity, Boolean>comparing(e -> e instanceof Player).thenComparingDouble(e -> e.distanceToSqr(player)));
        LivingEntity target = candidates.get(Math.min(candidates.size() - 1, player.getRandom().nextInt(Math.min(3, candidates.size()))));

        DUTIES.put(player.getUUID(), new Duty(caster.getUUID(), casterSeq, area, center, radius, target.getUUID(), deadline));
        int ticks = (int) Math.max(20, deadline - level.getGameTime());
        PacketHandler.sendToPlayer(player, new RedPriestMarkPacket(RedPriestMarkPacket.WAR_TARGET, target.getId(), 0, 0, ticks, 0L));
        SubordinateUtils.highlightFor(target, player, ticks);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.war_authority.duty", target.getDisplayName(), ticks / 20).withColor(0xFFc0392b));
    }

    private static void endWar(ServerLevel level, UUID area) {
        DUTIES.entrySet().removeIf(entry -> {
            Duty duty = entry.getValue();
            if (!duty.area().equals(area)) return false;
            if (level.getServer().getPlayerList().getPlayer(entry.getKey()) instanceof ServerPlayer player) {
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(SANITY_PENALTY, player,
                        duty.casterSeq(), BeyonderData.getSequence(player));
                PacketHandler.sendToPlayer(player, new RedPriestMarkPacket(RedPriestMarkPacket.WAR_TARGET, -1, 0, 0, 0, 0L));
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.war_authority.failed").withColor(0xFF8e1b1b));
            }
            return true;
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (DUTIES.isEmpty() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity dead = event.getEntity();
        Entity killer = event.getSource().getEntity();

        DUTIES.remove(dead.getUUID());
        for (Map.Entry<UUID, Duty> entry : new ArrayList<>(DUTIES.entrySet())) {
            Duty duty = entry.getValue();
            if (!duty.target().equals(dead.getUUID())) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                DUTIES.remove(entry.getKey());
                continue;
            }
            if (killer != null && killer.getUUID().equals(player.getUUID())) {
                DUTIES.remove(entry.getKey());
                PacketHandler.sendToPlayer(player, new RedPriestMarkPacket(RedPriestMarkPacket.WAR_TARGET, -1, 0, 0, 0, 0L));
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.war_authority.done").withColor(0xFFd9ae5b));
            } else {
                LivingEntity caster = level.getEntity(duty.caster()) instanceof LivingEntity living ? living : null;
                if (caster == null || duty.deadline() <= level.getGameTime()) continue;
                assignDuty(level, caster, player, duty.casterSeq(), duty.area(), duty.center(), duty.radius(), duty.deadline());
            }
        }
    }

    @Nullable
    public static UUID dutyTarget(Player player) {
        Duty duty = DUTIES.get(player.getUUID());
        return duty == null ? null : duty.target();
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return de.jakob.lotm.entity.goals.NPCAI.worthy(entity, 40);
    }
}
