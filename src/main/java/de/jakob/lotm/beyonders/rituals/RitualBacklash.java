package de.jakob.lotm.beyonders.rituals;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicExpertAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class RitualBacklash {

    private RitualBacklash() {}

    public enum Cause { SEQUENCE_TOO_LOW, FAILURE_CHANCE }

    public static void apply(RitualRecipe ritual, ResourceLocation ritualId, ServerPlayer player, BlockPos tablePos, Cause cause, int extraPower) {
        RitualRecipe.Backlash backlash = ritual.backlashOrDefault();
        int power = Math.clamp(backlash.power() + extraPower, 1, 10);
        ServerLevel level = player.serverLevel();

        Component name = RitualMemory.getDisplayName(ritualId);
        Component reason = cause == Cause.SEQUENCE_TOO_LOW
                ? Component.translatable("ritual.lotmcraft.failed.sequence", name, ritual.conditions().minSequence())
                : Component.translatable("ritual.lotmcraft.failed.chance", name);
        AbilityUtil.sendActionBar(player, reason.copy().withStyle(ChatFormatting.DARK_RED));
        AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft.backlash." + backlash.type())
                .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));

        level.sendParticles(ParticleTypes.LARGE_SMOKE, tablePos.getX() + .5, tablePos.getY() + 1.2, tablePos.getZ() + .5, 40, .4, .3, .4, .02);
        level.playSound(null, tablePos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);

        switch (backlash.type()) {
            case "holy_light" -> {
                burst(level, player, ParticleTypes.END_ROD, 80, .15);
                burst(level, player, dust(1.0f, 0.9f, 0.4f), 60, 0);
                sound(level, player, SoundEvents.BEACON_DEACTIVATE, 1.3F);
                hurt(player, ModDamageTypes.LIGHT, power);
                player.igniteForSeconds(power * 1.5F);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * (2 + power), 0));
            }
            case "lightning" -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(player.position());
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
                burst(level, player, ParticleTypes.ELECTRIC_SPARK, 80, .3);
                hurt(player, ModDamageTypes.LIGHTNING, power);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (2 + power), 3));
            }
            case "flames" -> {
                burst(level, player, ParticleTypes.FLAME, 100, .1);
                sound(level, player, SoundEvents.BLAZE_SHOOT, 0.7F);
                hurt(player, ModDamageTypes.FIRE, power);
                player.igniteForSeconds(power * 2F);
            }
            case "drowning" -> {
                burst(level, player, ParticleTypes.BUBBLE, 80, .1);
                burst(level, player, ParticleTypes.SPLASH, 80, .2);
                sound(level, player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.8F);
                player.setAirSupply(0);
                hurt(player, ModDamageTypes.WATER, power);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (3 + power), 1));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20 * (3 + power), 1));
            }
            case "decay" -> {
                burst(level, player, ParticleTypes.SOUL, 50, .05);
                burst(level, player, dust(0.1f, 0.1f, 0.1f), 60, 0);
                sound(level, player, SoundEvents.WITHER_AMBIENT, 0.6F);
                hurt(player, ModDamageTypes.LIFE_DEPRIVATION, power);
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * (3 + power), Math.min(3, power / 3)));
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 20, 2));
            }
            case "haunting" -> {
                burst(level, player, ParticleTypes.SOUL_FIRE_FLAME, 60, .05);
                sound(level, player, SoundEvents.SOUL_ESCAPE.value(), 0.5F);
                hurt(player, ModDamageTypes.SPIRIT_CALLED, power / 2);
                summonHostiles(level, player, "lotmcraft:spirit_ghost", Math.max(1, power / 2));
                if (power >= 7) summonHostiles(level, player, "lotmcraft:spirit_bane", 1);
            }
            case "madness" -> {
                burst(level, player, dust(0.6f, 0.6f, 0.65f), 100, 0);
                sound(level, player, SoundEvents.AMBIENT_CAVE.value(), 0.5F);
                drainSanity(player, power);
                hurt(player, ModDamageTypes.MIND_BASED, power / 2);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * (5 + power), 0));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * (3 + power), 0));
            }
            case "darkness" -> {
                burst(level, player, ParticleTypes.SQUID_INK, 80, .05);
                sound(level, player, SoundEvents.WARDEN_NEARBY_CLOSER, 0.7F);
                hurt(player, ModDamageTypes.DARKNESS, power);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * (4 + power), 0));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * (6 + power), 0));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (2 + power), Math.min(4, power / 2)));
            }
            case "spatial_rift" -> {
                burst(level, player, ParticleTypes.REVERSE_PORTAL, 120, .2);
                sound(level, player, SoundEvents.ENDERMAN_TELEPORT, 0.6F);
                hurt(player, ModDamageTypes.SPACE_DESTRUCTION, power);
                scatter(player, 8 + power * 6);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 6, 0));
            }
            case "misfortune" -> {
                burst(level, player, dust(0.3f, 0.3f, 0.1f), 80, 0);
                sound(level, player, SoundEvents.GLASS_BREAK, 0.6F);
                player.getData(ModAttachments.LUCK_COMPONENT).addLuck(-20 * power * power);
                player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 20 * 60 * power, Math.min(4, power / 2)));
                hurt(player, ModDamageTypes.UNLUCK, power / 2);
            }
            case "corruption" -> {
                burst(level, player, dust(0.3f, 0.05f, 0.1f), 80, 0);
                burst(level, player, ParticleTypes.SMOKE, 60, .05);
                sound(level, player, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.6F);
                hurt(player, ModDamageTypes.CORRUPTION, power);
                drainSanity(player, power / 2);
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * (3 + power), 1));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 20, 1));
            }
            case "frost" -> {
                burst(level, player, ParticleTypes.SNOWFLAKE, 100, .1);
                sound(level, player, SoundEvents.POWDER_SNOW_STEP, 0.6F);
                hurt(player, ModDamageTypes.BEYONDER_GENERIC, power);
                player.setTicksFrozen(player.getTicksRequiredToFreeze() + 20 * (3 + power));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (3 + power), Math.min(5, power / 2 + 1)));
            }
            case "overgrowth" -> {
                burst(level, player, ParticleTypes.HAPPY_VILLAGER, 60, .1);
                burst(level, player, ParticleTypes.SPORE_BLOSSOM_AIR, 60, .1);
                sound(level, player, SoundEvents.ROOTS_BREAK, 0.6F);
                hurt(player, ModDamageTypes.NATURE_WRATH, power);
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * (3 + power), 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (3 + power), 5));
            }
            case "judgment" -> {
                burst(level, player, dust(0.9f, 0.85f, 0.6f), 80, 0);
                sound(level, player, SoundEvents.ANVIL_LAND, 0.6F);
                hurt(player, ModDamageTypes.ORDER, power);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * (3 + power), 6));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * (5 + power), 2));
            }
            default -> {
                burst(level, player, ParticleTypes.WITCH, 60, .1);
                sound(level, player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6F);
                hurt(player, ModDamageTypes.SPIRITUAL, power);
                BeyonderData.reduceSpirituality(player,
                        BeyonderData.getMaxSpirituality(BeyonderData.getPathway(player), BeyonderData.getSequence(player)) * 0.08f * power * RitualisticMagicExpertAbility.backlashFactor(player));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * (4 + power), 0));
            }
        }
    }

    private static void hurt(ServerPlayer player, ResourceKey<DamageType> type, int power) {
        if (power <= 0) return;
        float damage = Math.max(power * 2f, player.getMaxHealth() * 0.06f * power);
        damage = Math.min(damage, player.getMaxHealth() * 0.7f);
        damage *= RitualisticMagicExpertAbility.backlashFactor(player);
        player.hurt(ModDamageTypes.source(player.level(), type), damage);
    }

    private static void drainSanity(ServerPlayer player, int power) {
        if (power <= 0) return;
        player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSyncIgnoreSequence(-0.04f * power, player);
    }

    private static void summonHostiles(ServerLevel level, ServerPlayer player, String id, int count) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElse(null);
        if (type == null) return;
        for (int i = 0; i < count; i++) {
            Entity entity = type.create(level);
            if (entity == null) continue;
            double angle = level.random.nextDouble() * Math.PI * 2;
            entity.moveTo(player.getX() + Math.cos(angle) * 3, player.getY() + .5, player.getZ() + Math.sin(angle) * 3);
            if (entity instanceof Mob mob) mob.setTarget(player);
            level.addFreshEntity(entity);
        }
    }

    private static void scatter(ServerPlayer player, int range) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = player.getX() + (player.getRandom().nextDouble() - .5) * 2 * range;
            double y = Math.clamp(player.getY() + player.getRandom().nextInt(16) - 8, player.level().getMinBuildHeight(), player.level().getMaxBuildHeight() - 1);
            double z = player.getZ() + (player.getRandom().nextDouble() - .5) * 2 * range;
            if (player.randomTeleport(x, y, z, true)) return;
        }
    }

    private static DustParticleOptions dust(float r, float g, float b) {
        return new DustParticleOptions(new Vector3f(r, g, b), 1.5F);
    }

    private static void burst(ServerLevel level, ServerPlayer player, ParticleOptions particle, int count, double speed) {
        Vec3 c = player.position().add(0, player.getBbHeight() / 2, 0);
        level.sendParticles(particle, c.x, c.y, c.z, count, .5, player.getBbHeight() / 2, .5, speed);
    }

    private static void sound(Level level, ServerPlayer player, SoundEvent sound, float pitch) {
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.2F, pitch);
    }
}
