package de.jakob.lotm.beyonders.abilities.hermit.spells;

import de.jakob.lotm.beyonders.abilities.hermit.HermitControl;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class HermitSpells {

    private static final Random RANDOM = new Random();
    private static final String[] PLANT_WORDS = {"treant", "plant", "vine", "thorn", "root", "seed", "flower", "bramble", "sprout"};

    private HermitSpells() {
    }

    /** @return false if the spell found nothing to act on; the caller then refunds it. */
    public static boolean cast(HermitSpell spell, ServerLevel level, LivingEntity caster, float power) {
        int seq = BeyonderData.getSequence(caster);
        return switch (spell) {
            case HAND_OF_FORCE -> handOfForce(level, caster, power);
            case WIND -> wind(level, caster, power);
            case FLAMES -> HermitUtil.atLeast(caster, 5) ? colorlessFlame(level, caster, power) : flames(level, caster, power);
            case WEED_REMOVAL -> weedRemoval(level, caster, power);
            case INVISIBILITY -> invisibility(level, caster, power);
            case SCENE_DEPICTION -> SceneMemory.depict(level, caster, AbilityUtil.getTargetLocation(caster, 32, 1.5f));
            case SOUL_SUMMONING -> soulSummoning(level, caster, power);
            case PURIFICATION -> purification(level, caster, power);
            case LIGHTNING -> lightning(level, caster, power);
            case PLANT_SNARE -> plantSnare(level, caster, power);
            case SEA_WAVE -> seaWave(level, caster, power);
            case ILLUSORY_ROPES -> illusoryRopes(level, caster, power);
            case BLOOD_RETRIEVAL -> retrieval(level, caster);
            case MYOPIA -> myopia(level, caster);
            case SECRET_VOICE -> SecretVoice.link(level, caster);
            case FREEZING -> freezing(level, caster, power);
            case STORM -> storm(level, caster, power);
            case NUMB -> numb(level, caster, power);
            case BURNING -> burning(level, caster, power);
            case HASTE_WIND -> hasteWind(level, caster, power);
            case HEALING -> healing(level, caster, power);
            case SUN -> sun(level, caster, power);
        };
    }

    // ================================================================================================================
    // helpers
    // ================================================================================================================

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static boolean hurt(ServerLevel level, LivingEntity caster, LivingEntity target, ResourceKey<DamageType> type, float amount) {
        if (!AbilityUtil.mayDamage(caster, target)) return false;
        return target.hurt(ModDamageTypes.source(level, type, caster), amount);
    }

    private static LivingEntity target(LivingEntity caster, int range) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, range, 1.6f);
        return target != null && AbilityUtil.mayTarget(caster, target) ? target : null;
    }

    private static boolean isPlantLike(Entity entity) {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        for (String word : PLANT_WORDS) if (path.contains(word)) return true;
        return false;
    }

    private static boolean isSpirit(LivingEntity entity) {
        return AbilityUtil.isUndead(entity) || entity.getClass().getPackageName().endsWith(".spirits");
    }

    private static Vec3 hand(LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
        return caster.getEyePosition().add(look.scale(0.6)).add(side.scale(-0.35)).add(0, -0.35, 0);
    }

    private static void throwPowder(ServerLevel level, LivingEntity caster, String fx, String impactFx, double speed,
                                    java.util.function.BiConsumer<LivingEntity, Vec3> onHit, java.util.function.Consumer<Vec3> onMiss) {
        Vec3 start = hand(caster);
        Vec3 aim = AbilityUtil.getTargetLocation(caster, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(start).normalize();
        FxProjectileEntity projectile = new FxProjectileEntity(level, caster, start, aim.scale(speed), fx, 1f);
        projectile.impact(impactFx, 1).maxAge(40);
        projectile.onEntityHit(pos -> {
            List<LivingEntity> hit = AbilityUtil.getNearbyEntities(caster, level, pos, 1.1);
            for (LivingEntity e : hit) {
                if (!AbilityUtil.mayTarget(caster, e)) continue;
                onHit.accept(e, pos);
                return true;
            }
            return false;
        });
        projectile.onBlockHit(hit -> onMiss.accept(hit.getLocation()));
        level.addFreshEntity(projectile);
    }

    // ================================================================================================================
    // Warlock spells
    // ================================================================================================================

    private static boolean handOfForce(ServerLevel level, LivingEntity caster, float power) {
        LivingEntity target = target(caster, 20);
        if (target == null) return false;
        FxHandler.playOnBody(level, "hermit_force_grip", target);
        sound(level, target.position(), SoundEvents.IRON_GOLEM_ATTACK, 1f, 0.6f);
        if (caster.isShiftKeyDown()) {
            Vec3 to = caster.position().add(caster.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
            Vec3 pull = to.subtract(target.position());
            target.setDeltaMovement(pull.scale(0.28).add(0, 0.35, 0));
            target.hurtMarked = true;
            hurt(level, caster, target, ModDamageTypes.IMPACT, 3f * power);
            return true;
        }
        target.setDeltaMovement(0, 0.9, 0);
        target.hurtMarked = true;
        ServerScheduler.scheduleDelayed(9, () -> {
            if (!target.isAlive()) return;
            target.setDeltaMovement(0, -2.4, 0);
            target.hurtMarked = true;
            ServerScheduler.scheduleDelayed(3, () -> {
                if (!target.isAlive()) return;
                FxHandler.play(level, "hermit_force_slam", target.position(), 1);
                sound(level, target.position(), SoundEvents.ANVIL_LAND, 0.8f, 0.5f);
                hurt(level, caster, target, ModDamageTypes.IMPACT, 7f * power);
                target.fallDistance = 0;
            }, level);
        }, level);
        return true;
    }

    private static boolean wind(ServerLevel level, LivingEntity caster, float power) {
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 origin = caster.getEyePosition();
        FxHandler.play(level, "hermit_wind_gust", origin.add(look.scale(0.8)).add(0, -0.3, 0), 1, FxHandler.facing(caster, 0));
        sound(level, origin, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.2f, 0.9f);
        double range = 8 + 2 * power;
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, origin, range, false, true)) {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            if (to.normalize().dot(look) < 0.6) continue;
            if (AllyUtil.areAllies(caster, e)) {
                e.removeEffect(MobEffects.POISON);
                e.removeEffect(MobEffects.WITHER);
                continue;
            }
            double falloff = 1 - Math.min(1, to.length() / range) * 0.5;
            e.setDeltaMovement(e.getDeltaMovement().add(look.scale(1.7 * falloff * Math.sqrt(power))).add(0, 0.4, 0));
            e.hurtMarked = true;
            hurt(level, caster, e, ModDamageTypes.WIND, 3f * power);
        }
        caster.removeEffect(MobEffects.POISON);
        AABB cone = new AABB(origin, origin).inflate(range);
        for (AreaEffectCloud cloud : level.getEntitiesOfClass(AreaEffectCloud.class, cone)) {
            if (cloud.position().subtract(origin).normalize().dot(look) > 0.5) cloud.discard();
        }
        return true;
    }

    private static boolean flames(ServerLevel level, LivingEntity caster, float power) {
        throwPowder(level, caster, "hermit_powder_scarlet", "hermit_scarlet_burst", 1.6, (target, at) -> {
            hurt(level, caster, target, ModDamageTypes.FIRE, 6f * power);
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 120));
        }, at -> {
        });
        sound(level, caster.getEyePosition(), SoundEvents.SAND_STEP, 0.6f, 1.6f);
        return true;
    }

    private static boolean colorlessFlame(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = AbilityUtil.getTargetLocation(caster, 24, 1.5f);
        FxHandler.play(level, "hermit_colorless_flame", at, 1);
        sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 1f, 1.4f);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, at, 3.5)) {
            if (!AbilityUtil.mayDamage(caster, e)) continue;
            hurt(level, caster, e, ModDamageTypes.FIRE, 7f * power);
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 80));
        }
        if (BeyonderData.isGriefingEnabled(caster)) clearPlants(level, at, 3.5);
        return true;
    }

    private static int clearPlants(ServerLevel level, Vec3 center, double radius) {
        int cleared = 0;
        BlockPos c = BlockPos.containing(center);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (pos.distToCenterSqr(center) > radius * radius) continue;
            BlockState state = level.getBlockState(pos);
            if (isWeed(state)) {
                level.destroyBlock(pos, false);
                cleared++;
            }
        }
        return cleared;
    }

    private static boolean isWeed(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)
                || state.is(Blocks.WEEPING_VINES) || state.is(Blocks.WEEPING_VINES_PLANT) || state.is(Blocks.TWISTING_VINES)
                || state.is(Blocks.TWISTING_VINES_PLANT) || state.is(Blocks.GLOW_LICHEN) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.HANGING_ROOTS)
                || state.is(Blocks.COBWEB);
    }

    private static boolean weedRemoval(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = AbilityUtil.getTargetLocation(caster, 16, 1.5f);
        FxHandler.play(level, "hermit_pearl_sweep", at, 1);
        sound(level, at, SoundEvents.GRASS_BREAK, 1.2f, 0.8f);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, at, 6)) {
            if (isPlantLike(e)) hurt(level, caster, e, ModDamageTypes.NATURE_BASED, 8f * power);
            if (e.hasEffect(ModEffects.OVERGROWN)) e.removeEffect(ModEffects.OVERGROWN);
        }
        if (BeyonderData.isGriefingEnabled(caster)) clearPlants(level, at, 6);
        return true;
    }

    private static boolean invisibility(ServerLevel level, LivingEntity caster, float power) {
        FxHandler.playOnBody(level, "hermit_fade", caster);
        sound(level, caster.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.8f, 1.4f);
        int duration = (int) (20 * (10 + 4 * power));
        ServerScheduler.scheduleDelayed(16, () -> {
            if (!caster.isAlive()) return;
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, duration, 0, false, false, true));
            caster.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, duration, 0, false, false, true));
        }, level);
        return true;
    }

    private static boolean soulSummoning(ServerLevel level, LivingEntity caster, float power) {
        LivingEntity target = target(caster, 20);
        if (target == null) return false;
        FxHandler.playOnBody(level, "hermit_soul_pull", target);
        sound(level, target.position(), SoundEvents.SOUL_ESCAPE.value(), 1.4f, 0.7f);
        boolean spirit = isSpirit(target);
        hurt(level, caster, target, ModDamageTypes.SPIRITUAL, (spirit ? 10f : 5f) * power);
        HermitControl.hold(caster, target, HermitControl.Kind.PARALYSIS, spirit ? 45 : 30, 0);
        if (spirit) {
            target.removeEffect(MobEffects.INVISIBILITY);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
        }
        return true;
    }

    private static boolean purification(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = caster.isShiftKeyDown() ? caster.position() : AbilityUtil.getTargetLocation(caster, 16, 1.5f);
        FxHandler.play(level, "hermit_purify", at, 1);
        sound(level, at, SoundEvents.BEACON_ACTIVATE, 1f, 1.6f);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(null, level, at, 5, false, true)) {
            if (e == caster || AllyUtil.areAllies(caster, e)) {
                cleanse(e);
                continue;
            }
            if (AbilityUtil.isUndeadOrEvil(e)) hurt(level, caster, e, ModDamageTypes.PURIFICATION, 10f * power);
        }
        return true;
    }

    private static void cleanse(LivingEntity e) {
        for (MobEffectInstance effect : new ArrayList<>(e.getActiveEffects())) {
            if (!effect.getEffect().value().isBeneficial() && !effect.is(ModEffects.CONCEALMENT)) e.removeEffect(effect.getEffect());
        }
    }

    private static boolean lightning(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = AbilityUtil.getTargetLocation(caster, 32, 1.5f);
        strike(level, caster, at, 9f * power, 25);
        return true;
    }

    static void strike(ServerLevel level, LivingEntity caster, Vec3 at, float damage, int stun) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        FxHandler.play(level, "hermit_thunder_strike", at, 1);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, at, 2.5)) {
            if (!hurt(level, caster, e, ModDamageTypes.LIGHTNING, damage)) continue;
            if (stun > 0) HermitControl.hold(caster, e, HermitControl.Kind.PARALYSIS, stun, 0);
        }
    }

    private static boolean plantSnare(ServerLevel level, LivingEntity caster, float power) {
        LivingEntity target = target(caster, 20);
        if (target == null) return false;
        FxHandler.playAtFeet(level, "plant_ensnare", target);
        sound(level, target.position(), SoundEvents.AZALEA_LEAVES_PLACE, 1.4f, 0.7f);
        hurt(level, caster, target, ModDamageTypes.NATURE_BASED, 2f * power);
        HermitControl.hold(caster, target, HermitControl.Kind.ROOT, (int) (60 + 20 * power), 10f * power);
        return true;
    }

    private static boolean seaWave(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = caster.position();
        FxHandler.play(level, "hermit_sea_wave", at, 1);
        sound(level, at, SoundEvents.GENERIC_SPLASH, 1.5f, 0.7f);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(null, level, at, 8, false, true)) {
            e.clearFire();
            if (e == caster || !AbilityUtil.mayDamage(caster, e)) continue;
            Vec3 out = e.position().subtract(at).multiply(1, 0, 1).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(out.scale(1.3)).add(0, 0.3, 0));
            e.hurtMarked = true;
            hurt(level, caster, e, ModDamageTypes.WATER, 4f * power);
        }
        BlockPos c = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-8, -3, -8), c.offset(8, 3, 8))) {
            if (pos.distSqr(c) > 64) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE)) level.removeBlock(pos, false);
        }
        return true;
    }

    // ================================================================================================================
    // Constellations Master gestures
    // ================================================================================================================

    private static boolean illusoryRopes(ServerLevel level, LivingEntity caster, float power) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        List<LivingEntity> targets = new ArrayList<>(AbilityUtil.getNearbyEntities(caster, level, eye, 12).stream()
                .filter(e -> AbilityUtil.mayTarget(caster, e))
                .filter(e -> e.getEyePosition().subtract(eye).normalize().dot(look) > 0.75)
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(caster)))
                .limit(2).toList());
        if (targets.isEmpty()) return false;
        sound(level, eye, SoundEvents.NOTE_BLOCK_FLUTE.value(), 1f, 1.9f);
        for (LivingEntity e : targets) {
            FxHandler.playOnBody(level, "hermit_ropes", e);
            sound(level, e.position(), SoundEvents.CHAIN_PLACE, 1f, 1.3f);
            HermitControl.hold(caster, e, HermitControl.Kind.PARALYSIS, (int) (40 + 10 * power), 14f * power);
        }
        return true;
    }

    private static boolean retrieval(ServerLevel level, LivingEntity caster) {
        AABB box = caster.getBoundingBox().inflate(16);
        List<Entity> things = new ArrayList<>();
        things.addAll(level.getEntitiesOfClass(ItemEntity.class, box));
        things.addAll(level.getEntitiesOfClass(ExperienceOrb.class, box));
        if (things.isEmpty()) return false;
        FxHandler.playOnBody(level, "hermit_retrieve", caster);
        sound(level, caster.position(), SoundEvents.ALLAY_ITEM_TAKEN, 1f, 1.2f);
        for (Entity thing : things) {
            Vec3 to = caster.position().add(0, 1, 0).subtract(thing.position());
            thing.setDeltaMovement(to.scale(0.12).add(0, 0.25, 0));
            thing.hurtMarked = true;
            if (thing instanceof ItemEntity item) item.setNoPickUpDelay();
        }
        return true;
    }

    private static boolean myopia(ServerLevel level, LivingEntity caster) {
        HermitUtil.data(caster).setMyopiaUntil(level.getGameTime() + 20 * 60 * 5);
        HermitUtil.sync(caster);
        FxHandler.playAtHead(level, "hermit_myopia", caster);
        sound(level, caster.getEyePosition(), SoundEvents.FIRECHARGE_USE, 0.6f, 0.6f);
        HermitUtil.message(caster, "lotm.hermit.myopia");
        return true;
    }

    // ================================================================================================================
    // Scroll-only spells
    // ================================================================================================================

    private static boolean freezing(ServerLevel level, LivingEntity caster, float power) {
        throwPowder(level, caster, "hermit_freeze_bolt", "hermit_freeze_burst", 1.9, (target, at) -> {
            hurt(level, caster, target, ModDamageTypes.WATER, 6f * power);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 300));
            HermitControl.hold(caster, target, HermitControl.Kind.PARALYSIS, 60, 12f * power);
            FxHandler.playOnBody(level, "spells_freeze", target);
        }, at -> {
        });
        sound(level, caster.getEyePosition(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
        return true;
    }

    private static boolean storm(ServerLevel level, LivingEntity caster, float power) {
        Vec3 at = AbilityUtil.getTargetLocation(caster, 32, 1.5f);
        FxHandler.play(level, "hermit_storm", at, 1);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.7f);
        ServerScheduler.scheduleForDuration(10, 5, 200, () -> {
            List<LivingEntity> inside = AbilityUtil.getNearbyEntities(caster, level, at, 10).stream()
                    .filter(e -> AbilityUtil.mayDamage(caster, e)).toList();
            for (LivingEntity e : inside) {
                Vec3 r = e.position().subtract(at).multiply(1, 0, 1);
                Vec3 swirl = new Vec3(-r.z, 0, r.x).normalize().scale(0.25).add(r.normalize().scale(-0.08));
                e.setDeltaMovement(e.getDeltaMovement().add(swirl));
                e.hurtMarked = true;
            }
            if (!inside.isEmpty() && RANDOM.nextInt(5) == 0) {
                LivingEntity victim = inside.get(RANDOM.nextInt(inside.size()));
                strike(level, caster, victim.position(), 7f * power, 10);
            }
        }, null, level);
        return true;
    }

    private static boolean numb(ServerLevel level, LivingEntity caster, float power) {
        throwPowder(level, caster, "hermit_numb_bolt", "hermit_numb_burst", 1.7, (target, at) -> {
            hurt(level, caster, target, ModDamageTypes.SPIRITUAL, 2f * power);
            HermitControl.hold(caster, target, HermitControl.Kind.PARALYSIS, 60, 15f * power);
        }, at -> {
        });
        sound(level, caster.getEyePosition(), SoundEvents.SLIME_ATTACK, 0.8f, 1.5f);
        return true;
    }

    private static boolean burning(ServerLevel level, LivingEntity caster, float power) {
        FxHandler.play(level, "flame_wave_red", caster.position(), 1);
        sound(level, caster.position(), SoundEvents.BLAZE_SHOOT, 1.4f, 0.7f);
        AbilityUtil.damageNearbyEntities(level, caster, 5, ModDamageTypes.FIRE, 8f * power, caster.position(), true, true, 100);
        return true;
    }

    private static boolean hasteWind(ServerLevel level, LivingEntity caster, float power) {
        LivingEntity ally = AbilityUtil.getTargetEntity(caster, 16, 1.6f, false, true);
        LivingEntity target = ally != null && AllyUtil.areAllies(caster, ally) ? ally : caster;
        FxHandler.playAtFeet(level, "wind_boost", target);
        sound(level, target.position(), SoundEvents.BREEZE_IDLE_AIR, 1.4f, 1.3f);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, 400, 0, false, false, true));
        return true;
    }

    private static boolean healing(ServerLevel level, LivingEntity caster, float power) {
        FxHandler.play(level, "healing", caster.position(), 1.4);
        sound(level, caster.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 1.3f);
        float total = 10f * power / 1.45f;
        ServerScheduler.scheduleForDuration(0, 10, 60, () -> {
            for (LivingEntity e : AbilityUtil.getNearbyEntities(null, level, caster.position(), 4, false, true)) {
                if (e == caster || AllyUtil.areAllies(caster, e)) e.heal(total / 6f);
            }
        }, null, level);
        return true;
    }

    private static boolean sun(ServerLevel level, LivingEntity caster, float power) {
        FxHandler.play(level, "purification_halo", caster.position(), 1.3);
        sound(level, caster.position(), SoundEvents.BEACON_POWER_SELECT, 1.4f, 1.4f);
        ServerScheduler.scheduleForDuration(0, 10, 120, () -> {
            for (LivingEntity e : AbilityUtil.getNearbyEntities(null, level, caster.position(), 6, false, true)) {
                if (e == caster || AllyUtil.areAllies(caster, e)) {
                    e.removeEffect(MobEffects.WITHER);
                    e.removeEffect(MobEffects.POISON);
                    e.removeEffect(MobEffects.DARKNESS);
                    e.removeEffect(MobEffects.BLINDNESS);
                } else if (AbilityUtil.isUndeadOrEvil(e)) {
                    hurt(level, caster, e, ModDamageTypes.PURIFICATION, 2f * power);
                }
            }
        }, null, level);
        return true;
    }

    public static Player asPlayer(LivingEntity entity) {
        return entity instanceof Player p ? p : null;
    }
}
