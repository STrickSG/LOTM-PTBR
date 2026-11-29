package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.CurseOfMisfortuneAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.death.SpiritWorldTraversalAbility;
import de.jakob.lotm.beyonders.abilities.door.PlayerTeleportationAbility;
import de.jakob.lotm.beyonders.abilities.door.TeleportationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.door.TravelersDoorAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.FogOfWarZonePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FogOfWarAbility extends ToggleAbility {

    public static final String ID = "fog_of_war_ability";
    private static final double BASE_RADIUS = 20;
    private static final Set<String> PREMONITION = Set.of("danger_premonition_ability", "danger_premonition_divination_ability");

    private record Zone(LivingEntity caster, double radius) {
        boolean holds(Entity entity) {
            return caster.isAlive() && caster.level() == entity.level() && entity.distanceToSqr(caster.getEyePosition()) <= radius * radius;
        }
    }

    private static final Map<UUID, Zone> ZONES = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<UUID>> WEAKENED = new HashMap<>();

    public FogOfWarAbility(String id) {
        super(id, "fog");
        hasOptimalDistance = false;
        interactionRadius = BASE_RADIUS;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(150f, 85f, 55f, 35f));
    }

    @Override
    protected float getSpiritualityCost() {
        return 80;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 3));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ZONES.put(entity.getUUID(), new Zone(entity, BASE_RADIUS * multiplier(entity)));
        level.playSound(null, entity.blockPosition(), SoundEvents.AMBIENT_BASALT_DELTAS_MOOD.value(), SoundSource.PLAYERS, 1.5f, 0.6f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        double radius = BASE_RADIUS * multiplier(entity);
        Zone zone = new Zone(entity, radius);
        ZONES.put(entity.getUUID(), zone);

        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean lightNearby = InteractionHandler.isInteractionPossible(new Location(entity.getEyePosition(), level), "light_source", seq);

        Set<UUID> weakened = WEAKENED.computeIfAbsent(entity.getUUID(), k -> new HashSet<>());
        Set<UUID> inside = new HashSet<>();
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.getEyePosition(), radius)) {
            if (AllyUtil.isAlly(entity, e.getUUID())) continue;
            if (!lightNearby) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, lightNearby ? 0 : 2, false, false, true));
            BeyonderData.addModifier(e, "fog_of_war", lightNearby ? .85 : .7);
            inside.add(e.getUUID());
            silencePremonition(serverLevel, e);
        }
        for (UUID left : weakened) {
            if (!inside.contains(left) && serverLevel.getEntity(left) instanceof LivingEntity gone) BeyonderData.removeModifier(gone, "fog_of_war");
        }
        weakened.clear();
        weakened.addAll(inside);

        for (ServerPlayer viewer : serverLevel.players()) {
            if (viewer.distanceToSqr(entity) > (radius + 96) * (radius + 96)) continue;
            boolean friendly = viewer == entity || AllyUtil.areAllies(entity, viewer);
            PacketHandler.sendToPlayer(viewer, new FogOfWarZonePacket(entity.getId(), (float) radius, friendly, tickRate * 3));
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        ZONES.remove(entity.getUUID());
        Set<UUID> weakened = WEAKENED.remove(entity.getUUID());
        if (weakened != null) {
            for (UUID id : weakened) {
                if (serverLevel.getEntity(id) instanceof LivingEntity e) BeyonderData.removeModifier(e, "fog_of_war");
            }
        }
        for (ServerPlayer viewer : serverLevel.players()) {
            PacketHandler.sendToPlayer(viewer, new FogOfWarZonePacket(entity.getId(), 0, false, 0));
        }
    }

    public static boolean isInsideFog(Entity entity) {
        if (ZONES.isEmpty() || entity == null || entity.level().isClientSide) return false;
        for (Zone zone : ZONES.values()) {
            if (zone.holds(entity)) return true;
        }
        return false;
    }

    private static void silencePremonition(ServerLevel level, LivingEntity entity) {
        for (ToggleAbility toggle : ToggleAbility.getActiveAbilitiesForEntity(entity)) {
            if (PREMONITION.contains(toggle.getId())) toggle.forceCancel(level, entity);
        }
    }

    private static boolean isSpiritWorldTeleport(Ability ability) {
        return ability instanceof SpiritWorldTraversalAbility || ability instanceof TravelersDoorAbility
                || ability instanceof PlayerTeleportationAbility || ability instanceof TeleportationAuthorityAbility;
    }

    private static boolean isCurse(Ability ability) {
        if (ability instanceof CurseOfMisfortuneAbility) return true;
        for (String flag : ability.getInteractionFlags()) {
            if ("curse".equals(flag)) return true;
        }
        return false;
    }

    private static void deny(LivingEntity entity, String key) {
        AbilityUtil.sendActionBar(entity, Component.translatable(key).withColor(0xFF9a8a8a));
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity caster = event.getEntity();
        if (ZONES.isEmpty() || caster == null || caster.level().isClientSide) return;
        Ability ability = event.getAbility();

        if (isSpiritWorldTeleport(ability) && isInsideFog(caster)) {
            deny(caster, "ability.lotmcraft.fog_of_war.teleport_blocked");
            event.setCanceled(true);
            return;
        }
        if (PREMONITION.contains(ability.getId()) && isInsideFog(caster)) {
            deny(caster, "ability.lotmcraft.fog_of_war.premonition_blocked");
            event.setCanceled(true);
            return;
        }
        if (isCurse(ability)) {
            LivingEntity target = AbilityUtil.getTargetEntity(caster, 64, 2);
            if (isInsideFog(caster) || (target != null && isInsideFog(target))) {
                deny(caster, "ability.lotmcraft.fog_of_war.curse_blocked");
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (ZONES.isEmpty() || !event.getDimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) return;
        if (!isInsideFog(event.getEntity())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof LivingEntity living) deny(living, "ability.lotmcraft.fog_of_war.teleport_blocked");
    }

    @SubscribeEvent
    public static void onCurseDamage(LivingIncomingDamageEvent event) {
        if (ZONES.isEmpty() || !event.getSource().is(ModDamageTypes.CURSE)) return;
        if (isInsideFog(event.getEntity())) event.setCanceled(true);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 20);
    }
}
