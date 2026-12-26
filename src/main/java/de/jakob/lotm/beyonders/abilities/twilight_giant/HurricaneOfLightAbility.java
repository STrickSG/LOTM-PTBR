package de.jakob.lotm.beyonders.abilities.twilight_giant;

import de.jakob.lotm.beyonders.corruption.ability.CorruptionDamageBonus;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AnimationUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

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
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class HurricaneOfLightAbility extends ToggleAbility {

    private static final int RADIUS = 8;
    private static final int EVIL_MULTIPLIER = 2;
    private static final int TWILIGHT_RADIUS = 16;
    private static final int STILL_RADIUS = 20;
    private static final int STILL_TWILIGHT_RADIUS = 45;
    private static final double CHASE_SPEED = 0.75;
    private static final double TWILIGHT_CHASE_SPEED = 1.25;
    private static final double WANDER_SPEED = 0.45;
    private static final double TARGET_RANGE = 64;
    private static final float TWILIGHT_YEARS = 120f;
    private static final int LOCK_TICKS = 20 * 5;
    private static final ResourceLocation ROOT_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hurricane_of_light_root");
    private static final DustParticleOptions DAWN_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.92f, 0.7f), 1.4f);
    private static final DustParticleOptions TWILIGHT_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.45f, 0.12f), 1.4f);
    private final Map<UUID, Integer> visuals = new HashMap<>();
    private final Map<UUID, Long> lockedUntil = new HashMap<>();
    private final Map<UUID, UUID> swordGlow = new HashMap<>();
    private final Set<UUID> still = new HashSet<>();

    public HurricaneOfLightAbility(String id) {
        super(id, "purification");
        optimalDistance = 10.0f;
        interactionRadius = RADIUS;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(80f, 60f, 50f, 40f, 30f, 25f, 20f));
        baseDamage = 13;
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
        if (entity.isShiftKeyDown()) still.add(entity.getUUID());
        else still.remove(entity.getUUID());
        lockedUntil.put(entity.getUUID(), level.getGameTime() + LOCK_TICKS);
        setRooted(entity, true);
        level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), entity.getSoundSource(), 2f, 1.2f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1.5f, 1.3f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 2f, 0.6f);
        if (level instanceof ServerLevel serverLevel) {
            ensureVisual(serverLevel, entity, radiusOf(entity));
            boolean twilight = BeyonderData.getSequence(entity) <= 2;
            plantSword(serverLevel, entity, twilight);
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
        double radius = radiusOf(entity);
        HurricaneOfLightEntity hurricane = ensureVisual(serverLevel, entity, (float) radius);
        if (hurricane == null) return;

        if (!still(entity)) {
            LivingEntity enemy = findEnemy(serverLevel, entity, hurricane);
            if (enemy != null) {
                hurricane.drift(enemy.position(), twilight ? TWILIGHT_CHASE_SPEED : CHASE_SPEED);
            } else {
                Vec3 forward = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z);
                if (forward.lengthSqr() < 1.0E-4) forward = new Vec3(0, 0, 1);
                Vec3 anchor = entity.position().add(forward.normalize().scale(10));
                double t = level.getGameTime() * 0.025;
                Vec3 wander = anchor.add(Math.cos(t) * 4.5, 0, Math.sin(t * 1.3) * 3.5);
                hurricane.drift(wander, WANDER_SPEED);
            }
        }
        Vec3 eye = hurricane.position();

        if (entity.tickCount % 24 == 0) {
            level.playSound(null, hurricane.blockPosition(), SoundEvents.BREEZE_WHIRL, entity.getSoundSource(), 2.5f, 0.55f);
        }
        if (entity.tickCount % 60 == 0) {
            level.playSound(null, hurricane.blockPosition(), SoundEvents.BEACON_AMBIENT, entity.getSoundSource(), 1.5f, 1.4f);
        }

        float damage = baseDamage;
        DamageSource source = ModDamageTypes.source(serverLevel, ModDamageTypes.PURIFICATION, entity);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, eye.add(0, 1, 0), radius + 1.5)) {
            if (target.getY() > eye.y + HurricaneOfLightEntity.HEIGHT * radius / HurricaneOfLightEntity.AUTHORED_RADIUS) continue;
            if (!AbilityUtil.mayDamage(entity, target)) continue;
            Vec3 pull = eye.subtract(target.position()).multiply(1, 0, 1);
            if (pull.lengthSqr() > 1.0E-4) {
                Vec3 swirl = new Vec3(-pull.z, 0, pull.x).normalize().scale(0.18);
                target.setDeltaMovement(target.getDeltaMovement().scale(0.6).add(pull.normalize().scale(0.12)).add(swirl).add(0, 0.06, 0));
                target.hurtMarked = true;
            }
            if (BeyonderData.getSequence(entity) == 6 && !ArsenalOfDawnAbility.isEvil(target)) continue;
            float amount = (ArsenalOfDawnAbility.isEvil(target) ? damage * EVIL_MULTIPLIER : damage)* CorruptionDamageBonus.multiplier(target);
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

    private static LivingEntity findEnemy(ServerLevel level, LivingEntity caster, HurricaneOfLightEntity hurricane) {
        LivingEntity aimed = AbilityUtil.getTargetEntity(caster, (int) TARGET_RANGE, 2.5f);
        if (valid(caster, aimed)) return aimed;
        if (caster instanceof net.minecraft.world.entity.Mob mob && valid(caster, mob.getTarget())) return mob.getTarget();
        int now = caster.tickCount;
        if (valid(caster, caster.getLastHurtMob()) && now - caster.getLastHurtMobTimestamp() < 20 * 15) return caster.getLastHurtMob();
        if (valid(caster, caster.getLastHurtByMob()) && now - caster.getLastHurtByMobTimestamp() < 20 * 15) return caster.getLastHurtByMob();
        return null;
    }

    private static boolean valid(LivingEntity caster, LivingEntity target) {
        return target != null && target != caster && target.isAlive() && target.level() == caster.level()
                && target.distanceToSqr(caster) < TARGET_RANGE * TARGET_RANGE && AbilityUtil.mayDamage(caster, target);
    }

    private void plantSword(ServerLevel level, LivingEntity entity, boolean twilight) {
        Vec3 forward = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z);
        if (forward.lengthSqr() < 1.0E-4) forward = new Vec3(0, 0, 1);
        Vec3 tip = entity.position().add(forward.normalize().scale(0.75)).add(0, 0.02, 0);
        String suffix = twilight ? "_twilight" : "";
        ServerScheduler.scheduleDelayed(11, () -> {
            if (!isActiveForEntity(entity)) return;
            FxHandler.play(level, "dawn_sword_plant" + suffix, tip, 1.0);
            level.playSound(null, BlockPos.containing(tip), SoundEvents.MACE_SMASH_GROUND_HEAVY, entity.getSoundSource(), 1.6f, 0.8f);
            level.playSound(null, BlockPos.containing(tip), SoundEvents.ANVIL_LAND, entity.getSoundSource(), 0.7f, 0.6f);
            UUID old = swordGlow.put(entity.getUUID(), FxHandler.playCancellable(level, "dawn_sword_glow" + suffix, tip, 1.0));
            FxHandler.cancel(level, old);
        }, level);
        if (entity instanceof Player player) AnimationUtil.playAnimation(player, "plant_sword");
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        still.remove(entity.getUUID());
        if (!level.isClientSide()) lockedUntil.remove(entity.getUUID());
        if (level instanceof ServerLevel serverLevel) {
            FxHandler.cancel(serverLevel, swordGlow.remove(entity.getUUID()));
            if (entity instanceof Player player) AnimationUtil.playAnimation(player, "release_sword");
        }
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

    private HurricaneOfLightEntity ensureVisual(ServerLevel level, LivingEntity entity, float radius) {
        Integer id = visuals.get(entity.getUUID());
        Entity existing = id == null ? null : level.getEntity(id);
        boolean twilight = BeyonderData.getSequence(entity) <= 2;
        if (existing instanceof HurricaneOfLightEntity hurricane && !hurricane.isRemoved() && !hurricane.releasing()) {
            if (hurricane.radius() != radius) hurricane.setRadius(radius);
            if (hurricane.twilight() != twilight) hurricane.setTwilight(twilight);
            return hurricane;
        }
        Vec3 spawn = entity.position();
        if (!still(entity)) {
            Vec3 forward = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z);
            if (forward.lengthSqr() < 1.0E-4) forward = new Vec3(0, 0, 1);
            spawn = spawn.add(forward.normalize().scale(4));
        }
        HurricaneOfLightEntity hurricane = new HurricaneOfLightEntity(ModEntities.HURRICANE_OF_LIGHT.get(), level);
        hurricane.setPos(spawn.x, entity.getY(), spawn.z);
        hurricane.setOwner(entity);
        hurricane.setRadius(radius);
        hurricane.setTwilight(twilight);
        level.addFreshEntity(hurricane);
        visuals.put(entity.getUUID(), hurricane.getId());
        return hurricane;
    }

    private boolean still(LivingEntity entity) {
        return still.contains(entity.getUUID());
    }

    private float radiusOf(LivingEntity entity) {
        boolean twilight = BeyonderData.getSequence(entity) <= 2;
        if (still(entity)) return twilight ? STILL_TWILIGHT_RADIUS : STILL_RADIUS;
        return twilight ? TWILIGHT_RADIUS : RADIUS;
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

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 25);
    }
}
