package de.jakob.lotm.beyonders.abilities.twilight_giant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.HurricaneOfLightEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HurricaneOfLightAbility extends ToggleAbility {

    private static final int RADIUS = 20;
    private static final int EVIL_MULTIPLIER = 2;
    private static final int TWILIGHT_RADIUS = 45;
    private static final float TWILIGHT_YEARS = 120f;
    private static final int LOCK_TICKS = 20 * 5;
    private static final ResourceLocation ROOT_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hurricane_of_light_root");
    private static final DustParticleOptions DAWN_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.92f, 0.7f), 1.4f);
    private static final DustParticleOptions TWILIGHT_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.45f, 0.12f), 1.4f);
    private final Map<UUID, Integer> visuals = new HashMap<>();
    private final Map<UUID, Long> lockedUntil = new HashMap<>();

    public HurricaneOfLightAbility(String id) {
        super(id, "purification");
        interactionRadius = RADIUS;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(80f, 60f, 50f, 40f, 30f, 25f, 20f));
        baseDamage = 6;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("twilight_giant", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 20;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            Long until = lockedUntil.get(entity.getUUID());
            if (until != null && level.getGameTime() < until) return;
        }
        if (!level.isClientSide() && !isActiveForEntity(entity)) {
            lockedUntil.remove(entity.getUUID());
            if (!holdsSword(entity)) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.twiligh_giant_dawn.no_sword").withColor(0xFFFFF3D6));
                return;
            }
        }
        super.onAbilityUse(level, entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        lockedUntil.put(entity.getUUID(), level.getGameTime() + LOCK_TICKS);
        setRooted(entity, true);
        level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), entity.getSoundSource(), 2f, 1.2f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1.5f, 1.3f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 2f, 0.6f);
        if (level instanceof ServerLevel serverLevel) {
            ensureVisual(serverLevel, entity, radius(entity));
            boolean twilight = BeyonderData.getSequence(entity) <= 2;
            serverLevel.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1, entity.getZ(), 60, 0.3, 0.6, 0.3, 0.6);
            serverLevel.sendParticles(twilight ? TWILIGHT_DUST : DAWN_DUST, entity.getX(), entity.getY() + 0.2, entity.getZ(), 80, 4, 0.1, 4, 0);
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!holdsSword(entity)) {
            cancel(serverLevel, entity);
            lockedUntil.put(entity.getUUID(), level.getGameTime() + LOCK_TICKS);
            return;
        }

        if (entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            boolean changed = player.getAbilities().flying || player.getAbilities().mayfly || player.isFallFlying();
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = false;
            if (player.isFallFlying()) player.stopFallFlying();
            if (changed) player.onUpdateAbilities();
        }
        entity.setDeltaMovement(0, Math.min(entity.getDeltaMovement().y, 0), 0);
        entity.hurtMarked = true;
        boolean twilight = BeyonderData.getSequence(entity) <= 2;
        double radius = twilight ? TWILIGHT_RADIUS : RADIUS;
        ensureVisual(serverLevel, entity, (float) radius);

        if (entity.tickCount % 24 == 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_WHIRL, entity.getSoundSource(), 2.0f, 0.55f);
        }
        if (entity.tickCount % 60 == 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_AMBIENT, entity.getSoundSource(), 1.5f, 1.4f);
        }

        float damage = baseDamage;
        DamageSource source = ModDamageTypes.source(serverLevel, ModDamageTypes.PURIFICATION, entity);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), radius)) {
            if (!AbilityUtil.mayDamage(entity, target)) continue;
            if (BeyonderData.getSequence(entity) == 6 && !ArsenalOfDawnAbility.isEvil(target)) continue;
            float amount = ArsenalOfDawnAbility.isEvil(target) ? damage * EVIL_MULTIPLIER : damage;
            if (!twilight) {
                if (target.hurt(source, amount)) sear(serverLevel, target, false);
                continue;
            }
            if (target.getHealth() <= amount) {
                TwilightAging.fade(serverLevel, target, entity);
                continue;
            }
            if (target.hurt(source, amount)) sear(serverLevel, target, true);
            TwilightAging.age(serverLevel, target, entity, TWILIGHT_YEARS * Math.max(1, 2 - BeyonderData.getSequence(entity)), true);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!level.isClientSide()) lockedUntil.remove(entity.getUUID());
        setRooted(entity, false);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, entity.getSoundSource(), 1.5f, 1.4f);
        Integer id = visuals.remove(entity.getUUID());
        if (level instanceof ServerLevel serverLevel && id != null && serverLevel.getEntity(id) instanceof HurricaneOfLightEntity hurricane) {
            hurricane.release();
        }
    }

    private static void sear(ServerLevel level, LivingEntity target, boolean twilight) {
        double y = target.getY() + target.getBbHeight() * 0.5;
        level.sendParticles(ParticleTypes.END_ROD, target.getX(), y, target.getZ(), 6, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.08);
        level.sendParticles(twilight ? TWILIGHT_DUST : DAWN_DUST, target.getX(), y, target.getZ(), 8, target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0);
    }

    private void ensureVisual(ServerLevel level, LivingEntity entity, float radius) {
        Integer id = visuals.get(entity.getUUID());
        Entity existing = id == null ? null : level.getEntity(id);
        boolean twilight = BeyonderData.getSequence(entity) <= 2;
        if (existing instanceof HurricaneOfLightEntity hurricane && !hurricane.isRemoved() && !hurricane.releasing()) {
            hurricane.setRadius(radius);
            hurricane.setTwilight(twilight);
            return;
        }
        HurricaneOfLightEntity hurricane = new HurricaneOfLightEntity(ModEntities.HURRICANE_OF_LIGHT.get(), level);
        hurricane.setPos(entity.getX(), entity.getY(), entity.getZ());
        hurricane.setOwner(entity);
        hurricane.setRadius(radius);
        hurricane.setTwilight(twilight);
        level.addFreshEntity(hurricane);
        visuals.put(entity.getUUID(), hurricane.getId());
    }

    private static float radius(LivingEntity entity) {
        return BeyonderData.getSequence(entity) <= 2 ? TWILIGHT_RADIUS : RADIUS;
    }

    private static boolean holdsSword(LivingEntity entity) {
        return ArsenalOfDawnAbility.is(entity.getMainHandItem(), ArsenalOfDawnAbility.SWORDS);
    }

    private static void setRooted(LivingEntity entity, boolean rooted) {
        setModifier(entity, Attributes.MOVEMENT_SPEED, rooted);
        setModifier(entity, Attributes.JUMP_STRENGTH, rooted);
    }

    private static void setModifier(LivingEntity entity, Holder<Attribute> attribute, boolean rooted) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(ROOT_ID);
        if (rooted) instance.addTransientModifier(new AttributeModifier(ROOT_ID, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}
