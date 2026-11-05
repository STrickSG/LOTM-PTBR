package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class DistortionAuthorityAbility extends SelectableAbility {

    private static final double FIELD_RADIUS = 14.0;
    private static final int FIELD_DURATION = 20 * 12;
    private static final int FIELD_INTERVAL = 5;

    public DistortionAuthorityAbility(String id) {
        super(id, 30f);

        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;

        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 7));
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
        return new String[]{
                "ability.lotmcraft.distortion_authority.unwritten_space",
                "ability.lotmcraft.distortion_authority.reversed_cause",
                "ability.lotmcraft.distortion_authority.inverted_effects",
                "ability.lotmcraft.distortion_authority.exchanged_places",
                "ability.lotmcraft.distortion_authority.unbalanced"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;

        switch (selectedAbility) {
            case 0 -> unwrittenSpace(serverLevel, player);
            case 1 -> reversedCause(serverLevel, player);
            case 2 -> invertedFortune(serverLevel, player);
            case 3 -> exchangedPlaces(serverLevel, player);
            case 4 -> miswrittenBody(serverLevel, player);
        }
    }

    private void unwrittenSpace(ServerLevel level, ServerPlayer player) {
        EffectManager.playEffect(EffectIds.SPACE_DISTORTION, player.getX(), player.getY(), player.getZ(),
                level, EffectParams.ofDuration(FIELD_DURATION));
        AuthoritySupport.ring(level, player.position(), (float) FIELD_RADIUS, 24);
        level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.2f, 0.5f);
        player.sendSystemMessage(Component.literal("The lines of this place come apart. Nothing here keeps its shape.").withStyle(ChatFormatting.DARK_PURPLE));

        AtomicBoolean stop = new AtomicBoolean(false);
        int[] ticks = {0};

        ServerScheduler.scheduleUntil(level, () -> {
            if (!player.isAlive() || player.hasDisconnected() || player.level() != level) {
                stop.set(true);
                return;
            }

            ticks[0]++;
            AuthoritySupport.groundCircle(level, player.position(), FIELD_RADIUS, 28);

            if (ticks[0] % FIELD_INTERVAL != 0) return;

            for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, player.position(), FIELD_RADIUS)) {
                if (!target.isAlive()) continue;
                if (AuthoritySupport.resists(player, target)) continue;

                DisorderAbility.randomTeleport(target, 7.0);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, true, true));
                level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        target.getX(), target.getY() + 1, target.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
            }

            for (Entity entity : AbilityUtil.getAllNearbyEntities(player, level, player.position(), FIELD_RADIUS)) {
                if (entity instanceof Projectile projectile && projectile.getOwner() != player) {
                    AuthoritySupport.bendProjectile(projectile, player.position());
                }
            }

            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.6f, 0.6f);
        }, 5, null, stop);

        ServerScheduler.scheduleDelayed(FIELD_DURATION, () -> {
            stop.set(true);
            if (player.level() == level) {
                player.sendSystemMessage(Component.literal("Space remembers itself again.").withStyle(ChatFormatting.GRAY));
            }
        }, level);
    }

    private void reversedCause(ServerLevel level, ServerPlayer player) {
        AuthorityHandler.deferNextHit(player, 20 * 10);

        AuthoritySupport.ring(level, player.position(), 4f, 20);
        AuthoritySupport.sphere(level, player.getEyePosition(), 1.4, ModParticles.DARKER_FLAME.get(), 26);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(),
                30, 0.8, 1.0, 0.8, 0.2);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.6f);

        AuthoritySupport.bar(player, "The next wound dealt to you is returned to its cause.");
    }


    private void invertedFortune(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 20, 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("No one in range to be distorted.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("Their fate is written too firmly.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        int inverted = invertBenefits(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 10, 1, false, true, true));

        AuthoritySupport.ring(level, target.position(), 3f, 22);
        AuthoritySupport.pillar(level, target.position(), 3.0, 20);
        level.sendParticles(ModParticles.PURPLE_FLAME.get(), target.getX(), target.getY() + 1, target.getZ(),
                25, 0.6, 0.8, 0.6, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.7f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "Every blessing you carry turns against you.");
        }
        AuthoritySupport.bar(player, inverted > 0
                ? inverted + " blessing(s) crossed out."
                : "Nothing blessed in them. Only their fortune is inverted.");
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
        LivingEntity target = AbilityUtil.getTargetEntity(player, 60, 6f);
        if (target == null || target.level() != level) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("Nothing to exchange places with.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("The distance between you refuses to be rewritten.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        Vec3 playerPos = player.position();
        Vec3 targetPos = target.position();

        EffectManager.playEffect(EffectIds.TELEPORTATION, playerPos.x, playerPos.y, playerPos.z, level);
        EffectManager.playEffect(EffectIds.TELEPORTATION, targetPos.x, targetPos.y, targetPos.z, level);

        player.teleportTo(targetPos.x, targetPos.y, targetPos.z);
        target.teleportTo(playerPos.x, playerPos.y, playerPos.z);
        player.resetFallDistance();
        target.resetFallDistance();

        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 4, 1, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 3, 2, false, true, true));

        level.playSound(null, playerPos.x, playerPos.y, playerPos.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.5f, 0.6f);
        level.sendParticles(ParticleTypes.PORTAL, targetPos.x, targetPos.y + 1, targetPos.z, 40, 0.5, 0.8, 0.5, 0.2);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "You are standing where your enemy stood a breath ago.");
        }
        player.sendSystemMessage(Component.literal( "\"Your place was never yours.\"").withStyle( ChatFormatting.DARK_PURPLE));
    }

    private void miswrittenBody(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 18, 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("No body in range to rewrite.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component
                    .literal("Their shape is not yours to correct.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        boolean gigantic = level.random.nextBoolean();
        double delta = gigantic ? 1.6 : -0.55;
        AuthoritySupport.warpScale(target, delta, 20 * 12);

        if (gigantic) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 12, 2, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 12, 1, false, true, true));
            AuthoritySupport.bar(player, "Their body is stretched far past what it can hold.");
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 12, 2, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20 * 12, 2, false, true, true));
            AuthoritySupport.bar(player, "Their body is folded down into a smaller shape.");
        }

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, gigantic
                    ? "Your body swells beyond its own permission."
                    : "Your body is pressed into a shape too small for it.");
        }

        AuthoritySupport.sphere(level, target.position().add(0, target.getBbHeight() * 0.5, 0), 1.6,
                ModParticles.PURPLE_FLAME.get(), 30);
        AuthoritySupport.ring(level, target.position(), 3f, 20);
        level.playSound(null, target.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.2f, 0.5f);
    }

}
