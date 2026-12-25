package de.jakob.lotm.beyonders.abilities.sun.notarization.decree;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class Decrees {
    private Decrees() {}

    public static final String SEAL_CAUSE = "god_says";
    public static final int WINDOW_TICKS = 15 * 20;
    private static final int ABILITY_DAMAGE_WINDOW = 60;
    private static final int DISPEL_MIN_SEAL = 5 * 20;

    public static final Set<String> TELEPORT = Set.of("blink_ability", "blink_afterimage_ability", "position_travel_ability",
            "position_flicker_ability", "player_teleportation_ability", "envision_position_ability", "position_summon_ability",
            "door_opening_ability", "underground_travel_ability", "travelers_door_ability", "teleportation_authority_ability");
    public static final Set<String> REALMS = Set.of("mirror_world_traversal_ability", "spirit_world_traversal_ability",
            "dream_traversal_ability", "door_to_the_underworld_ability", "door_to_the_abyss_ability", "pocket_dimension_ability",
            "shadow_world_step_ability", "world_creation_ability", "wandering_ability", "internal_underworld_ability");
    public static final Set<String> SPACE = Set.of("space_tearing_ability", "space_distortion_ability", "space_fragmentation_ability",
            "space_time_labyrinth_ability", "space_time_storm_ability", "position_cage_ability", "position_seal_ability",
            "position_tear_ability", "position_fragmentation_ability", "space_concealment_ability", "door_authority_ability",
            "teleportation_authority_ability");
    public static final Set<String> HIDING = Set.of("invisibility_ability", "psychological_invisibility_ability",
            "lesser_concealment_ability", "concealment_ability", "shadow_concealment_ability", "light_concealment_ability",
            "mind_concealment_ability", "identity_concealment_ability", "historical_void_hiding_ability");
    public static final Set<String> SPEAKING = Set.of("language_of_foulness_ability", "profane_language_ability",
            "divine_profane_language_ability", "justice_language_ability", "corrupting_voice_ability", "word_of_spirit_ability",
            "words_of_misfortune_ability", "notarization_ability", "notary_buff_ability", "notary_debuff_ability",
            "holy_contract_ability", "siren_song_ability", "war_song_ability");
    public static final Set<String> FLIGHT = Set.of("angel_authority_flight", "flight_ability", "wings_of_light_ability");
    public static final Set<String> THEFT = Set.of("theft_ability", "ability_theft_ability", "mundane_conceptual_theft_ability",
            "conceptual_theft_ability", "pickpocket_ability", "steal_yourself_ability", "steal_fate_ability",
            "steal_characteristic_ability", "steal_connection_ability", "steal_authority_ability", "steal_uniqueness_ability");

    private record Empower(float mult, long until, boolean single, int casterSeq) {}
    private record Nullify(boolean cancel, float cooldownFactor, long until, int casterSeq) {}
    private record Window(float mult, long until) {}

    private static final Map<UUID, Empower> EMPOWERED = new HashMap<>();
    private static final Map<UUID, Nullify> NULLIFIED = new HashMap<>();
    private static final Map<UUID, Window> WINDOWS = new HashMap<>();
    private static final Map<UUID, Long> SILENCED = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Long> MIND_WARD = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Long> NO_HEALING = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Long> DOUBLE_HEALING = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Long> NO_SUBSTITUTES = EntityCleanup.track(new HashMap<>());

    public static float empowerMultiplier(int casterSeq, int targetSeq, boolean demigod) {
        int diff = targetSeq - casterSeq;
        if (diff < -1) return 0f;
        if (diff == -1) return 1.5f;
        if (demigod && diff > 1) return 0f;
        return 2f + 0.5f * diff;
    }

    public static boolean inReach(int casterSeq, int targetSeq, boolean demigod) {
        int diff = targetSeq - casterSeq;
        return diff >= -1 && (!demigod || diff <= 1);
    }

    public static void empower(LivingEntity target, int casterSeq, boolean demigod, int durationTicks) {
        float mult = empowerMultiplier(casterSeq, BeyonderData.getSequence(target), demigod);
        if (mult <= 0f) return;
        EMPOWERED.put(target.getUUID(), new Empower(mult, now(target) + durationTicks, !demigod, casterSeq));
    }

    public static void nullify(LivingEntity target, int casterSeq, boolean demigod) {
        int targetSeq = BeyonderData.getSequence(target);
        if (!inReach(casterSeq, targetSeq, demigod)) return;
        int diff = targetSeq - casterSeq;
        boolean cancel = diff >= 0;
        NULLIFIED.put(target.getUUID(), new Nullify(cancel, 1f + 0.5f * Math.max(0, diff), now(target) + WINDOW_TICKS, casterSeq));
    }

    public static boolean isEmpowered(LivingEntity e) {
        Empower em = EMPOWERED.get(e.getUUID());
        return em != null && em.until >= now(e);
    }

    public static void dispel(LivingEntity target, Ability ability, float cooldownFactor) {
        if (target.level() instanceof ServerLevel level && ability instanceof ToggleAbility toggle) toggle.forceCancel(level, target);
        int cooldown = Math.round(ability.getCooldown(Math.max(0, BeyonderData.getSequence(target))) * cooldownFactor);
        if (cooldown < DISPEL_MIN_SEAL) {
            seal(target, Set.of(ability.getId()), DISPEL_MIN_SEAL);
            return;
        }
        AbilityCooldownComponent cd = target.getData(ModAttachments.COOLDOWN_COMPONENT);
        cd.setCooldown(ability.getId(), cooldown);
        AbilityCooldownComponent.syncToClient(target);
    }

    public static void seal(LivingEntity target, Set<String> ids, int ticks) {
        var disabled = target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        for (String id : ids) {
            Ability ability = LOTMCraft.abilityHandler.getById(id);
            if (ability == null) continue;
            if (ability instanceof ToggleAbility toggle && target.level() instanceof ServerLevel level) toggle.forceCancel(level, target);
            disabled.disableSpecificAbilityForTime(id, SEAL_CAUSE, ticks);
        }
    }

    public static void silence(LivingEntity target, int ticks) {
        SILENCED.put(target.getUUID(), now(target) + ticks);
        seal(target, SPEAKING, ticks);
    }

    public static boolean isSilenced(LivingEntity e) { return active(SILENCED, e); }
    public static void wardMind(LivingEntity e, int ticks) { MIND_WARD.put(e.getUUID(), now(e) + ticks); }
    public static boolean isMindWarded(LivingEntity e) { return active(MIND_WARD, e); }
    public static void forbidHealing(LivingEntity e, int ticks) { NO_HEALING.put(e.getUUID(), now(e) + ticks); }
    public static void doubleHealing(LivingEntity e, int ticks) { DOUBLE_HEALING.put(e.getUUID(), now(e) + ticks); }
    public static void forbidSubstitutes(LivingEntity e, int ticks) { NO_SUBSTITUTES.put(e.getUUID(), now(e) + ticks); }
    public static boolean substitutesForbidden(LivingEntity e) { return active(NO_SUBSTITUTES, e); }

    private static boolean active(Map<UUID, Long> map, LivingEntity e) {
        Long until = map.get(e.getUUID());
        return until != null && until >= now(e);
    }

    private static long now(LivingEntity e) { return e.level().getGameTime(); }

    public static List<LivingEntity> cone(LivingEntity caster, double range) {
        if (!(caster.level() instanceof ServerLevel level)) return List.of();
        double halo = de.jakob.lotm.beyonders.abilities.sun.justice.JusticeEnforcement.haloRadius(caster.getUUID());
        if (halo > 0 && BeyonderData.getSequence(caster) == 0) {
            return AbilityUtil.getNearbyEntities(caster, level, caster.position(), halo, false, true);
        }
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle().normalize();
        double cos = Math.cos(Math.toRadians(35));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, eye, range, false, true)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.lengthSqr() < 4 || to.normalize().dot(look) >= cos) out.add(e);
        }
        return out;
    }

    public static boolean isAlly(LivingEntity caster, LivingEntity other) {
        return caster == other || AllyUtil.areAllies(caster, other);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || user.level().isClientSide) return;
        long now = now(user);
        Ability ability = event.getAbility();

        if (java.util.Arrays.asList(ability.getInteractionFlags()).contains("darkness")
                && de.jakob.lotm.entity.custom.ability_entities.sun_pathway.SunKingdomEntity.sealsDarkness(user)) {
            event.setCanceled(true);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.divine_kingdom.darkness_sealed").withColor(0xffd04f));
            return;
        }

        if (isSilenced(user) && SPEAKING.contains(ability.getId())) {
            event.setCanceled(true);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.god_says.silenced").withColor(0xffd04f));
            return;
        }

        Nullify n = NULLIFIED.remove(user.getUUID());
        if (n != null && n.until >= now) {
            if (n.cancel) {
                event.setCanceled(true);
                dispel(user, ability, n.cooldownFactor);
                AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.god_says.nullified").withColor(0xffd04f));
                if (user.level() instanceof ServerLevel level) de.jakob.lotm.util.helper.FxHandler.playOnBody(level, "notary_nullified", user);
                return;
            }
            WINDOWS.put(user.getUUID(), new Window(0.5f, now + ABILITY_DAMAGE_WINDOW));
            return;
        }

        Empower em = EMPOWERED.get(user.getUUID());
        if (em != null && em.until >= now) {
            WINDOWS.put(user.getUUID(), new Window(em.mult, now + ABILITY_DAMAGE_WINDOW));
        }
    }

    private static boolean isMelee(DamageSource source, LivingEntity attacker) {
        return source.getDirectEntity() == attacker
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK));
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide) return;
        Window w = WINDOWS.get(attacker.getUUID());
        if (w == null || w.until < now(attacker) || isMelee(event.getSource(), attacker)) return;
        event.setAmount(event.getAmount() * w.mult);
        Empower em = EMPOWERED.get(attacker.getUUID());
        if (w.mult > 1f && em != null && em.single) EMPOWERED.remove(attacker.getUUID());
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity e = event.getEntity();
        if (active(NO_HEALING, e)) event.setCanceled(true);
        else if (active(DOUBLE_HEALING, e)) event.setAmount(event.getAmount() * 2f);
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (isSilenced(event.getPlayer())) {
            event.setCanceled(true);
            AbilityUtil.sendActionBar(event.getPlayer(), Component.translatable("ability.lotmcraft.god_says.silenced").withColor(0xffd04f));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 200 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        EMPOWERED.values().removeIf(e -> e.until < now);
        NULLIFIED.values().removeIf(e -> e.until < now);
        WINDOWS.values().removeIf(w -> w.until < now);
        for (Map<UUID, Long> map : List.of(SILENCED, MIND_WARD, NO_HEALING, DOUBLE_HEALING, NO_SUBSTITUTES)) map.values().removeIf(t -> t < now);
    }

}
