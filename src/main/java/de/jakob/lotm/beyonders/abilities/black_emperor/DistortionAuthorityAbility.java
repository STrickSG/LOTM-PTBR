package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.WaypointComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.Definitions;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.toClient.OpenSubAbilityWheelPacket;
import de.jakob.lotm.network.packets.toClient.OpenSubstituteExchangePacket;
import de.jakob.lotm.network.packets.toClient.OpenWaypointSelectionScreenPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DistortionAuthorityAbility extends SelectableAbility {

    private static final double FIELD_RADIUS = 14.0;
    private static final int FIELD_DURATION = 20 * 12;
    private static final int FIELD_INTERVAL = 5;

    private static final int SPLIT_TICKS = 20 * 15;
    private static final int DEATH_TICKS = 20 * 20;
    private static final int LATE_TICKS = 20 * 15;
    private static final int LATE_DELAY = 40;
    private static final int LATE_HITS = 3;
    private static final int TARGET_TICKS = 20 * 20;
    private static final int TARGET_HITS = 3;
    private static final double CASTER_SHARE = 0.3;
    private static final double TARGET_RADIUS = 12.0;

    private static final double PUSH_RADIUS = 12.0;
    private static final double PULL_RADIUS = 32.0;
    private static final double PUSH_STRENGTH = 1.8;
    private static final double PULL_STRENGTH = 1.4;
    private static final double COLLAPSE_RADIUS = 20.0;
    private static final double COLLAPSE_GAP = 1.2;
    private static final double FLIGHT_RADIUS = 30.0;
    private static final int FLIGHT_TICKS = 120;
    private static final double BURIAL_PUSH = 1.4;

    private static final String SELECT = "ability.lotmcraft.distortion_authority.select";

    private static final String[] ACTIONS = {
            "ability.lotmcraft.distortion_authority.unwritten_space",
            "ability.lotmcraft.distortion_authority.reversed_cause",
            "ability.lotmcraft.distortion_authority.inverted_effects",
            "ability.lotmcraft.distortion_authority.exchanged_places",
            "ability.lotmcraft.distortion_authority.split_wound",
            "ability.lotmcraft.distortion_authority.one_death",
            "ability.lotmcraft.distortion_authority.late_blow",
            "ability.lotmcraft.distortion_authority.distort_distance",
            "ability.lotmcraft.distortion_authority.collapse_enemies",
            "ability.lotmcraft.distortion_authority.distort_flight",
            "ability.lotmcraft.distortion_authority.distort_targeting"
    };

    private record Distorted(UUID caster, long until, int hits) {}

    private record LateBlow(long until, int hits) {}

    private static final Map<UUID, Long> SPLIT_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DEATH_HELD = new ConcurrentHashMap<>();
    private static final Map<UUID, LateBlow> LATE = new ConcurrentHashMap<>();
    private static final Map<UUID, Distorted> DISTORTED = new ConcurrentHashMap<>();
    private static final Set<Integer> SPLITTING = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Boolean> REPLAYING = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Boolean> DISTORTING = ThreadLocal.withInitial(() -> false);
    private static final Random RANDOM = new Random();

    public static void clearServerState() {
        SPLIT_UNTIL.clear();
        DEATH_HELD.clear();
        LATE.clear();
        DISTORTED.clear();
        SPLITTING.clear();
    }

    public DistortionAuthorityAbility(String id) {
        super(id, 30f);

        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5));
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 3200f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 1);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{SELECT, ACTIONS[0]};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        String[] names = getAllAbilityNames();
        names[1] = ACTIONS[picked(entity)];
        return names;
    }

    @Override
    public String[] getWheelOptions() {
        return ACTIONS;
    }

    private int picked(LivingEntity entity) {
        return Math.max(0, Math.min(ACTIONS.length - 1, getPickedSubAbility(entity)));
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        return getSelectedAbilityIndex(entity.getUUID()) == 0 ? 0 : super.getInflatedSpiritualityCost(entity, level, seq);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;

        if (selectedAbility == 0) {
            PacketHandler.sendToPlayer(player, new OpenSubAbilityWheelPacket(getId(), getPickedSubAbility(player)));
            AbilityCooldownComponent cooldown = player.getData(ModAttachments.COOLDOWN_COMPONENT);
            cooldown.setCooldown(getId(), 0);
            AbilityCooldownComponent.syncToClient(player);
            return;
        }

        switch (picked(player)) {
            case 0 -> unwrittenSpace(serverLevel, player);
            case 1 -> reversedCause(serverLevel, player);
            case 2 -> invertedFortune(serverLevel, player);
            case 3 -> exchangedPlaces(serverLevel, player);
            case 4 -> splitWound(serverLevel, player);
            case 5 -> oneDeath(serverLevel, player);
            case 6 -> lateBlow(serverLevel, player);
            case 7 -> distortDistance(serverLevel, player);
            case 8 -> collapseEnemies(serverLevel, player);
            case 9 -> distortFlight(serverLevel, player);
            case 10 -> distortTargeting(serverLevel, player);
        }
    }

    private void unwrittenSpace(ServerLevel level, ServerPlayer player) {
        FxHandler.playAtFeet(level, "distortion_field_rise", player, 1.0);
        level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.2f, 0.5f);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_lines_of_this_place_come", "The lines of this place come apart. Nothing here keeps its shape.").withStyle(ChatFormatting.DARK_PURPLE));

        AtomicBoolean stop = new AtomicBoolean(false);
        int[] ticks = {0};

        ServerScheduler.scheduleUntil(level, () -> {
            if (!player.isAlive() || player.hasDisconnected() || player.level() != level) {
                stop.set(true);
                return;
            }

            ticks[0]++;

            if (ticks[0] % FIELD_INTERVAL != 0) return;

            for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, player.position(), FIELD_RADIUS)) {
                if (!target.isAlive()) continue;
                if (AuthoritySupport.resists(player, target)) continue;

                DisorderAbility.randomTeleport(target, 7.0);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, true, true));
                FxHandler.playAtFeet(level, "space_unfolded", target);
            }

            for (Entity entity : AbilityUtil.getAllNearbyEntities(player, level, player.position(), FIELD_RADIUS)) {
                if (entity instanceof Projectile projectile && projectile.getOwner() != player) {
                    AuthoritySupport.bendProjectile(projectile, player.position());
                }
            }

            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.6f, 0.6f);
        }, 5, null, stop);

        FxHandler.holdAtFeet(level, "distortion_field_hold", player, 1.0, 30, FIELD_DURATION, () -> !stop.get());

        ServerScheduler.scheduleDelayed(FIELD_DURATION, () -> {
            stop.set(true);
            if (player.level() == level) {
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.space_remembers_itself_again", "Space remembers itself again.").withStyle(ChatFormatting.GRAY));
            }
        }, level);
    }

    private void reversedCause(ServerLevel level, ServerPlayer player) {
        AuthorityHandler.deferNextHit(player, 20 * 10);

        FxHandler.playAtFeet(level, "reversed_cause", player);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.6f);

        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_next_wound_dealt_to_you", "The next wound dealt to you is returned to its cause."));
    }


    private void invertedFortune(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 20), 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.no_one_in_range_to_be", "No one in range to be distorted.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.their_fate_is_written_too_firmly", "Their fate is written too firmly.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        int inverted = invertBenefits(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 10, 1, false, true, true));

        FxHandler.playAtFeet(level, "inverted_fortune", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.7f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.every_blessing_you_carry_turns_against", "Every blessing you carry turns against you."));
        }
        if (inverted > 0) {
            AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.s_blessing_s_crossed_out", "%s blessing(s) crossed out.", inverted));
        } else {
            AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.nothing_blessed_in_them_only_their", "Nothing blessed in them. Only their fortune is inverted."));
        }

        if (AuthoritySupport.targets(player, 1) > 1) {
            int extra = 0;
            for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, target.position(), 12.0)) {
                if (extra >= 2) break;
                if (other == player || other == target) continue;
                if (!AbilityUtil.mayTarget(player, other) || AuthoritySupport.resists(player, other)) continue;

                invertBenefits(other);
                FxHandler.playAtFeet(level, "inverted_fortune", other);
                other.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0, false, true, true));
                extra++;
            }
        }
    }

    // Turns each beneficial effect into its harmful mirror image.
    private int invertBenefits(LivingEntity target) {
        var beneficial = AuthoritySupport.effectsOf(target, MobEffectCategory.BENEFICIAL);
        for (MobEffectInstance instance : beneficial) {
            int duration = Math.max(instance.getDuration(), 20 * 8);
            int amplifier = instance.getAmplifier();
            var effect = instance.getEffect().value();

            var mirror = mirrorOf(effect);
            if (mirror != null) {
                target.addEffect(new MobEffectInstance(mirror, duration, amplifier, false, true, true));
            }
            target.removeEffect(instance.getEffect());
        }
        return beneficial.size();
    }

    private Holder<MobEffect> mirrorOf(MobEffect effect) {
        if (effect == MobEffects.REGENERATION.value()) return MobEffects.POISON;
        if (effect == MobEffects.MOVEMENT_SPEED.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.DAMAGE_BOOST.value()) return MobEffects.WEAKNESS;
        if (effect == MobEffects.DIG_SPEED.value()) return MobEffects.DIG_SLOWDOWN;
        if (effect == MobEffects.ABSORPTION.value()) return MobEffects.WITHER;
        if (effect == MobEffects.HEALTH_BOOST.value()) return MobEffects.WITHER;
        if (effect == MobEffects.NIGHT_VISION.value()) return MobEffects.BLINDNESS;
        if (effect == MobEffects.JUMP.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.DAMAGE_RESISTANCE.value()) return MobEffects.WEAKNESS;
        if (effect == MobEffects.FIRE_RESISTANCE.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.WATER_BREATHING.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        return null;
    }

    private void exchangedPlaces(ServerLevel level, ServerPlayer player) {
        if (player.isShiftKeyDown() && openSubstituteList(level, player)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 60), 2f);
        if (target == null || target.level() != level) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.nothing_to_exchange_places_with", "Nothing to exchange places with.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_distance_between_you_refuses_to", "The distance between you refuses to be rewritten.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        Vec3 playerPos = player.position();
        Vec3 targetPos = target.position();

        FxHandler.play(level, "places_exchanged", playerPos, 1.0);
        FxHandler.play(level, "places_exchanged", targetPos, 1.0);

        player.teleportTo(targetPos.x, targetPos.y, targetPos.z);
        target.teleportTo(playerPos.x, playerPos.y, playerPos.z);
        player.resetFallDistance();
        target.resetFallDistance();

        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 4, 1, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 3, 2, false, true, true));

        level.playSound(null, playerPos.x, playerPos.y, playerPos.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.5f, 0.6f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.you_are_standing_where_your_enemy", "You are standing where your enemy stood a breath ago."));
        }
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.your_place_was_never_yours", "\"Your place was never yours.\"").withStyle(ChatFormatting.DARK_PURPLE));
    }

    private void splitWound(ServerLevel level, ServerPlayer player) {
        SPLIT_UNTIL.put(player.getUUID(), level.getGameTime() + SPLIT_TICKS);
        FxHandler.playAtFeet(level, "split_wound", player);
        level.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.7f);
        AuthoritySupport.bar(player, substitutesOf(player).isEmpty()
                ? "lotm.black_emperor.distortion_authority.split_wound_solo"
                : "lotm.black_emperor.distortion_authority.split_wound_group");
    }

    @SubscribeEvent
    public static void onSplitIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.isCanceled() || event.getAmount() <= 0) return;

        Long until = SPLIT_UNTIL.get(victim.getUUID());
        if (until == null) return;
        if (victim.level().getGameTime() >= until) {
            SPLIT_UNTIL.remove(victim.getUUID());
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (!SPLITTING.add(victim.getId())) return;

        float share = event.getAmount() * 0.5f;
        event.setAmount(event.getAmount() - share);

        List<LivingEntity> subs = substitutesOf(victim);
        if (subs.isEmpty()) subs = List.of(attacker);

        float each = share / subs.size();
        for (LivingEntity sub : subs) {
            if (!SPLITTING.add(sub.getId())) continue;
            try {
                sub.invulnerableTime = 0;
                sub.hurt(level.damageSources().magic(), each);
            } finally {
                SPLITTING.remove(sub.getId());
            }
        }
        SPLITTING.remove(victim.getId());
    }

    private static List<LivingEntity> substitutesOf(LivingEntity wound) {
        List<LivingEntity> found = new ArrayList<>();
        if (!(wound instanceof ServerPlayer player)) return found;

        for (LivingEntity sub : SubordinateUtils.getLoadedSubordinates(player)) {
            if (sub != wound && sub.isAlive() && !found.contains(sub)) found.add(sub);
        }
        if (wound.level() instanceof ServerLevel level) {
            for (UUID id : Definitions.substitutesOf(player)) {
                LivingEntity sub = Definitions.findLiving(level, id);
                if (sub != null && sub != wound && sub.isAlive() && !found.contains(sub)) found.add(sub);
            }
        }
        return found;
    }

    private void oneDeath(ServerLevel level, ServerPlayer player) {
        DEATH_HELD.put(player.getUUID(), level.getGameTime() + DEATH_TICKS);
        FxHandler.playAtFeet(level, "one_death_ward", player);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7f, 0.8f);
        AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.for_twenty_seconds_your_death");
    }

    @SubscribeEvent
    public static void onDeathRedirect(LivingDeathEvent event) {
        LivingEntity emperor = event.getEntity();
        if (emperor.level().isClientSide() || event.isCanceled()) return;

        Long until = DEATH_HELD.get(emperor.getUUID());
        if (until == null) return;
        if (emperor.level().getGameTime() >= until) {
            DEATH_HELD.remove(emperor.getUUID());
            return;
        }

        LivingEntity substitute = firstSubstitute(emperor);
        if (substitute == null) {
            DEATH_HELD.remove(emperor.getUUID());
            return;
        }

        DEATH_HELD.remove(emperor.getUUID());
        event.setCanceled(true);
        emperor.setHealth(Math.max(1f, emperor.getMaxHealth() * 0.4f));

        substitute.setInvulnerable(false);
        substitute.invulnerableTime = 0;
        substitute.setHealth(0);
        substitute.die(substitute.damageSources().genericKill());

        if (emperor.level() instanceof ServerLevel level) {
            AuthoritySupport.negationBurst(substitute);
            FxHandler.playAtFeet(level, "one_death_redirect", emperor);
        }
        if (substitute instanceof ServerPlayer subPlayer) {
            AuthoritySupport.bar(subPlayer, "lotm.black_emperor.distortion_authority.you_are_defined_as_the");
        }
        AuthoritySupport.bar(emperor, "lotm.black_emperor.distortion_authority.substitute_dies", substitute.getName().getString());
    }

    private static LivingEntity firstSubstitute(LivingEntity emperor) {
        if (!(emperor.level() instanceof ServerLevel level)) return null;
        if (!(emperor instanceof ServerPlayer player)) return null;

        for (LivingEntity sub : SubordinateUtils.getLoadedSubordinates(player)) {
            if (sub != emperor && sub.isAlive()) return sub;
        }
        for (UUID id : Definitions.substitutesOf(player)) {
            LivingEntity sub = Definitions.findLiving(level, id);
            if (sub != null && sub.isAlive()) return sub;
        }
        return null;
    }

    private void lateBlow(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 20), 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.no_one_in_range_to_be", "No one in range to be distorted.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component
                    .translatable("lotm.black_emperor.distortion_authority.their_hands_move_too_surely").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        LATE.put(target.getUUID(), new LateBlow(level.getGameTime() + LATE_TICKS, LATE_HITS));
        FxHandler.playAtFeet(level, "late_blow", target);
        level.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.7f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.distortion_authority.your_next_three_blows_will");
        }
        AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.for_fifteen_seconds_their_next");
    }

    @SubscribeEvent
    public static void onLateIncoming(LivingIncomingDamageEvent event) {
        if (REPLAYING.get()) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;

        LateBlow late = LATE.get(attacker.getUUID());
        if (late == null) return;
        if (attacker.level().getGameTime() >= late.until() || late.hits() <= 0) {
            LATE.remove(attacker.getUUID());
            return;
        }
        if (!(attacker.level() instanceof ServerLevel level)) return;

        LATE.put(attacker.getUUID(), new LateBlow(late.until(), late.hits() - 1));

        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        float amount = event.getAmount();
        event.setCanceled(true);

        ServerScheduler.scheduleDelayed(LATE_DELAY, () -> {
            if (!victim.isAlive()) return;
            if (victim.level() instanceof ServerLevel at) {
                FxHandler.playAtFeet(at, "late_blow_land", victim);
            }
            REPLAYING.set(true);
            try {
                victim.invulnerableTime = 0;
                victim.hurt(source, amount);
            } finally {
                REPLAYING.set(false);
            }
        }, level);
    }

    private void distortTargeting(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 20), 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.no_one_in_range_to_be", "No one in range to be distorted.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component
                    .translatable("lotm.black_emperor.distortion_authority.their_aim_is_written_too").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        DISTORTED.put(target.getUUID(), new Distorted(player.getUUID(), level.getGameTime() + TARGET_TICKS, TARGET_HITS));
        FxHandler.playAtFeet(level, "aim_distorted", target);
        level.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.7f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.distortion_authority.your_aim_is_distorted_your");
        }
        AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.for_twenty_seconds_their_next");
    }

    @SubscribeEvent
    public static void onDistortedBlow(LivingIncomingDamageEvent event) {
        if (DISTORTING.get()) return;
        if (event.isCanceled() || event.getAmount() <= 0) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;

        Distorted state = DISTORTED.get(attacker.getUUID());
        if (state == null) return;
        if (attacker.level().getGameTime() >= state.until() || state.hits() <= 0) {
            DISTORTED.remove(attacker.getUUID());
            return;
        }
        if (!(attacker.level() instanceof ServerLevel level)) return;

        LivingEntity other = distortedBody(level, attacker, event.getEntity(), state.caster());
        if (other == null) return;

        if (state.hits() > 1) {
            DISTORTED.put(attacker.getUUID(), new Distorted(state.caster(), state.until(), state.hits() - 1));
        } else {
            DISTORTED.remove(attacker.getUUID());
        }

        float amount = event.getAmount();
        event.setCanceled(true);
        DISTORTING.set(true);
        try {
            other.invulnerableTime = 0;
            other.hurt(level.damageSources().mobAttack(attacker), amount);
        } finally {
            DISTORTING.set(false);
        }

        FxHandler.playOnBody(level, "aim_bent", other);
        if (other instanceof ServerPlayer otherPlayer) {
            AuthoritySupport.bar(otherPlayer, "lotm.black_emperor.distortion_authority.a_blow_meant_for_another");
        }
        if (attacker instanceof ServerPlayer attackerPlayer) {
            AuthoritySupport.bar(attackerPlayer, "lotm.black_emperor.distortion_authority.your_aim_was_distorted_the");
        }
    }

    private static LivingEntity distortedBody(ServerLevel level, LivingEntity attacker, LivingEntity victim, UUID casterId) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        boolean casterReady = caster != null && caster.isAlive() && caster.level() == level
                && caster != attacker && caster != victim;
        if (casterReady && RANDOM.nextDouble() < CASTER_SHARE) return caster;

        List<LivingEntity> bodies = new ArrayList<>();
        for (LivingEntity body : AbilityUtil.getNearbyEntities(attacker, level, attacker.position(), TARGET_RADIUS, true, true)) {
            if (body == attacker || body == victim || !body.isAlive() || body.level() != level) continue;
            bodies.add(body);
        }
        if (bodies.isEmpty()) return casterReady ? caster : null;
        return bodies.get(RANDOM.nextInt(bodies.size()));
    }

    private void distortDistance(ServerLevel level, ServerPlayer player) {
        if (player.isShiftKeyDown() && openDefinedAreas(player)) return;

        boolean pulling = player.isShiftKeyDown();
        double radius = pulling ? PULL_RADIUS : PUSH_RADIUS;
        Vec3 center = player.position();

        FxHandler.playWide(level, pulling ? "distance_pull" : "distance_push", center, 1.0, 160.0);
        level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.0f, pulling ? 0.6f : 1.2f);

        int moved = 0;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(player, level, center, radius, false, true)) {
            if (target == player || !target.isAlive()) continue;

            Vec3 away = target.position().subtract(center);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(0, 0, 1);
            double falloff = 1.0 - Math.min(away.length() / radius, 1.0) * 0.6;

            Vec3 wind = away.normalize();
            wind = pulling
                    ? wind.scale(-PULL_STRENGTH * falloff).add(0, 0.3, 0)
                    : wind.scale(PUSH_STRENGTH * falloff).add(0, 0.5, 0);
            target.setDeltaMovement(target.getDeltaMovement().add(wind));
            target.hurtMarked = true;
            target.resetFallDistance();
            moved++;
        }

        if (moved == 0) {
            AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.air_stands_still");
        } else if (pulling) {
            AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.bodies_pulled", moved);
        } else {
            AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.bodies_thrown", moved);
        }
    }

    private boolean openDefinedAreas(ServerPlayer player) {
        List<WaypointComponent.ClientWaypoint> areas = player.getData(ModAttachments.WAYPOINT_COMPONENT)
                .getWaypoints().stream()
                .map(WaypointComponent.ClientWaypoint::fromWaypoint)
                .toList();
        if (areas.isEmpty()) return false;

        PendingSelectionRequests.arm(player, "waypoint_teleport", 20 * 120);
        PacketHandler.sendToPlayer(player, new OpenWaypointSelectionScreenPacket(areas, "teleport"));
        return true;
    }

    private void collapseEnemies(ServerLevel level, ServerPlayer player) {
        List<LivingEntity> enemies = AbilityUtil.getNearbyEntities(player, level, player.position(), COLLAPSE_RADIUS, false, false);
        if (enemies.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component
                    .translatable("lotm.black_emperor.distortion_authority.no_enemy_stands_close_enough").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        Vec3 center = groupPoint(player);
        FxHandler.play(level, "enemies_collapsed", center, 1.0);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.4f, 0.5f);

        int moved = 0;
        for (LivingEntity enemy : enemies) {
            double angle = moved * 2.399963;
            double spread = COLLAPSE_GAP * Math.sqrt(moved + 1);
            double x = center.x + Math.cos(angle) * spread;
            double z = center.z + Math.sin(angle) * spread;
            enemy.teleportTo(x, center.y, z);
            enemy.resetFallDistance();
            enemy.hurtMarked = true;
            moved++;
        }

        AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.bodies_folded", moved);
    }

    private void distortFlight(ServerLevel level, ServerPlayer player) {
        FxHandler.playWide(level, "flight_crushed", player.position(), 1.0, 160.0);
        level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.4f, 0.4f);
        AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.the_sky_is_closed_for");

        AtomicBoolean stop = new AtomicBoolean(false);
        int[] ticks = {FLIGHT_TICKS};
        ServerScheduler.scheduleUntil(level, () -> {
            if (--ticks[0] <= 0 || !player.isAlive() || player.level() != level) {
                stop.set(true);
                return;
            }
            buryFlyers(level, player, ticks[0] % 10 == 0);
        }, 1, null, stop);
    }

    private static void buryFlyers(ServerLevel level, ServerPlayer player, boolean show) {
        AABB sky = new AABB(player.getX() - FLIGHT_RADIUS, level.getMinBuildHeight(), player.getZ() - FLIGHT_RADIUS,
                player.getX() + FLIGHT_RADIUS, level.getMaxBuildHeight(), player.getZ() + FLIGHT_RADIUS);

        for (LivingEntity flyer : level.getEntitiesOfClass(LivingEntity.class, sky)) {
            if (flyer == player || !airborne(flyer)) continue;

            if (flyer instanceof ServerPlayer flyerPlayer) {
                flyerPlayer.getAbilities().flying = false;
                if (flyerPlayer.isFallFlying()) flyerPlayer.stopFallFlying();
                flyerPlayer.onUpdateAbilities();
            }

            Vec3 motion = flyer.getDeltaMovement();
            flyer.setDeltaMovement(motion.x * 0.2, -BURIAL_PUSH, motion.z * 0.2);
            flyer.hurtMarked = true;

            if (show) FxHandler.playOnBody(level, "flight_buried", flyer);
            if (flyer instanceof ServerPlayer flyerPlayer) {
                AuthoritySupport.bar(flyerPlayer, "lotm.black_emperor.distortion_authority.the_air_let_you_go");
            }
        }
    }

    private static boolean airborne(LivingEntity entity) {
        if (entity.isFallFlying()) return true;
        return entity instanceof ServerPlayer player && player.getAbilities().flying;
    }

    private static Vec3 groupPoint(ServerPlayer player) {
        Vec3 center = AbilityUtil.getTargetLocation(player, 16, 2f, true);
        if (center.distanceTo(player.position()) >= 5.0) return center;

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 0.01) flat = new Vec3(0, 0, 1);
        return player.position().add(flat.normalize().scale(8.0));
    }

    private static CompoundTag substituteEntry(LivingEntity sub) {
        CompoundTag entry = new CompoundTag();
        entry.putString("id", sub.getUUID().toString());
        entry.putString("name", sub.getDisplayName().getString());
        entry.putInt("x", sub.getBlockX());
        entry.putInt("y", sub.getBlockY());
        entry.putInt("z", sub.getBlockZ());
        return entry;
    }

    private boolean openSubstituteList(ServerLevel level, ServerPlayer player) {
        ListTag subs = new ListTag();
        for (LivingEntity sub : SubordinateUtils.getLoadedSubordinates(player)) {
            subs.add(substituteEntry(sub));
        }
        for (UUID id : Definitions.substitutesOf(player)) {
            LivingEntity sub = Definitions.findLiving(level, id);
            if (sub != null && sub.isAlive()) subs.add(substituteEntry(sub));
        }

        if (subs.isEmpty()) {
            AuthoritySupport.bar(player, "lotm.black_emperor.distortion_authority.no_claimed_body_answers_to");
            return true;
        }

        List<String> choices = new ArrayList<>();
        for (int i = 0; i < subs.size(); i++) {
            choices.add(subs.getCompound(i).getString("id"));
        }
        Definitions.armExchange(player, choices);

        CompoundTag data = new CompoundTag();
        data.put("subs", subs);
        PacketHandler.sendToPlayer(player, new OpenSubstituteExchangePacket(data));
        return true;
    }
}
