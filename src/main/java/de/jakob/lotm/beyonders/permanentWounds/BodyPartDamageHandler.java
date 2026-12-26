package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

import java.util.*;
import java.util.function.BiPredicate;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class BodyPartDamageHandler {
    public static final List<BiPredicate<LivingEntity, WoundData.BodyPart>> VITAL_PROTECTIONS = new ArrayList<>();
    private static final double HEAD_HEIGHT = 0.3;
    private static final double MELEE_REACH = 6;
    private static final double BEHIND_DOT = -0.3;
    private static final double LEG_FRACTION = 0.45;
    private static final float ARM_TORSO_THRESHOLD = 0.5f;
    private static final float SEVER_CHANCE = 0.05f;
    private static final ThreadLocal<Targeted> TARGETED = new ThreadLocal<>();
    private static final List<List<WoundData.BodyPart>> MOB_HIT_GROUPS = List.of(
            List.of(WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG),
            List.of(WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.TORSO),
            List.of(WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.TORSO),
            List.of(WoundData.BodyPart.TORSO, WoundData.BodyPart.LEFT_LEG),
            List.of(WoundData.BodyPart.TORSO, WoundData.BodyPart.RIGHT_LEG),
            List.of(WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.LEFT_LEG),
            List.of(WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.RIGHT_LEG));

    private static final List<WoundData.BodyPart> BODY_WITHOUT_HEAD = List.of(WoundData.BodyPart.TORSO,
            WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG);

    private record Targeted(List<WoundData.BodyPart> parts, boolean destroys) {
    }

    private BodyPartDamageHandler() {
    }

    public static boolean hurtPart(LivingEntity target, DamageSource source, float amount, WoundData.BodyPart part, boolean destroys) {
        return hurtTargeted(target, source, amount, new Targeted(List.of(part), destroys));
    }
    private static boolean isPhysical(DamageSource source) {
        return !(source.is(ModDamageTypes.SOUL) || source.is(ModDamageTypes.MIND));
    }

    public static boolean hurtSpread(LivingEntity target, DamageSource source, float amount) {
        return hurtTargeted(target, source, amount, new Targeted(BODY_WITHOUT_HEAD, false));
    }

    private static boolean hurtTargeted(LivingEntity target, DamageSource source, float amount, Targeted targeted) {
        TARGETED.set(targeted);
        try {
            return target.hurt(source, amount);
        }
        finally {
            TARGETED.remove();
        }
    }

    private static boolean advancedProtection(LivingEntity entity) {
        if (!BeyonderData.isBeyonder(entity)) return false;
        int sequence = BeyonderData.getSequence(entity);
        String pathway = BeyonderData.getPathway(entity);
        if (sequence <= 2) return true;
        return sequence <= 4 && ("fool".equals(pathway) || "door".equals(pathway) || "error".equals(pathway));
    }

    private static Vec3 forward(LivingEntity entity) {
        float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    private static Vec3 hitPoint(LivingEntity target, DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile) return direct.position();
        Entity attacker = source.getEntity();
        if (attacker != null && attacker != target) {
            Vec3 eye = attacker.getEyePosition();
            Optional<Vec3> clip = target.getBoundingBox().clip(eye, eye.add(attacker.getLookAngle().scale(MELEE_REACH)));
            if (clip.isPresent()) return clip.get();
            AABB box = target.getBoundingBox();
            return new Vec3(attacker.getX(), Mth.clamp(eye.y, box.minY, box.maxY), attacker.getZ());
        }
        return source.getSourcePosition();
    }

    private static List<WoundData.BodyPart> limbs() {
        return List.of(WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG);
    }

    private static List<WoundData.BodyPart> route(LivingEntity target, DamageSource source, WoundData data) {
        if (source.is(DamageTypeTags.IS_FALL)) return List.of(WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG);
        if (source.is(DamageTypeTags.IS_EXPLOSION) && source.getEntity() instanceof Creeper) return BODY_WITHOUT_HEAD;
        if (source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof Player)) {
            if (target.getRandom().nextFloat() < 0.3f) {
                List<WoundData.BodyPart> limbs = limbs();
                return List.of(limbs.get(target.getRandom().nextInt(limbs.size())));
            }
            if (target.getRandom().nextFloat() < 0.02f) return List.of(WoundData.BodyPart.HEAD, WoundData.BodyPart.TORSO);
            return MOB_HIT_GROUPS.get(target.getRandom().nextInt(MOB_HIT_GROUPS.size()));
        }
        Vec3 hit = hitPoint(target, source);
        if (hit == null || (source.getEntity() == null && source.getDirectEntity() == null && !source.is(DamageTypeTags.IS_EXPLOSION))) return limbs();
        AABB box = target.getBoundingBox();
        Vec3 relative = new Vec3(hit.x - target.getX(), 0, hit.z - target.getZ());
        Vec3 flat = relative.lengthSqr() < 1.0E-4 ? forward(target) : relative.normalize();
        Vec3 forward = forward(target);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        boolean rightSide = flat.dot(right) > 0;
        boolean headshot = !source.is(DamageTypeTags.IS_EXPLOSION) && hit.y >= target.getEyeY() - HEAD_HEIGHT;
        if (headshot) return List.of(WoundData.BodyPart.HEAD);
        double height = (hit.y - box.minY) / Math.max(0.1, box.getYsize());
        if (height < LEG_FRACTION) return List.of(rightSide ? WoundData.BodyPart.RIGHT_LEG : WoundData.BodyPart.LEFT_LEG);
        boolean behind = flat.dot(forward) < BEHIND_DOT;
        WoundData.BodyPart arm = rightSide ? WoundData.BodyPart.RIGHT_ARM : WoundData.BodyPart.LEFT_ARM;
        if (behind || data.health(arm) <= ARM_TORSO_THRESHOLD) return List.of(WoundData.BodyPart.TORSO);
        return List.of(arm);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) return;
        if (!Wounds.enabled(player.level()) || event.getNewDamage() <= 0) return;
        if (!isPhysical(event.getSource())) return;
        Targeted targeted = TARGETED.get();
        WoundData data = Wounds.get(player);
        List<WoundData.BodyPart> parts = ImmaterialForm.escapes(player) ? List.of(WoundData.BodyPart.values()) : (targeted != null ? targeted.parts() : route(player, event.getSource(), data));
        float perPart = event.getNewDamage() / parts.size();
        float maxHealth = player.getMaxHealth();
        boolean torsoHit = parts.contains(WoundData.BodyPart.TORSO);
        float torsoBefore = data.health(WoundData.BodyPart.TORSO);
        Map<WoundData.BodyPart, Float> before = new EnumMap<>(WoundData.BodyPart.class);
        for (WoundData.BodyPart part : parts) before.put(part, data.health(part));
        List<WoundData.Injury> rolled = new ArrayList<>();
        for (WoundData.BodyPart part : parts) {
            if (data.severed(part)) continue;
            WoundData.Injury injury = InjuryGenerator.roll(player, event.getSource(), part, perPart);
            if (injury != null) rolled.add(injury);
        }
        Wounds.update(player, wounds -> {
            for (WoundData.BodyPart part : parts) {
                wounds.setHealth(part, wounds.health(part) - perPart / (maxHealth * part.share));
            }
            for (WoundData.Injury injury : rolled) addInjury(wounds, injury);
            wounds.clampHealth();
        });
        boolean force = targeted != null && targeted.destroys();
        WoundData after = Wounds.get(player);
        for (WoundData.BodyPart part : parts) {
            if (part == WoundData.BodyPart.TORSO) continue;
            boolean justDestroyed = before.get(part) > 0f && after.health(part) <= 0f;
            if (justDestroyed) {
                WoundLimbs.allowSever(player, part);
                if (!part.vital) sever(player, part);
            }
        }
        DiseaseHandler.onInjuries(player, rolled);
        boolean torsoDestroyed = torsoHit && torsoBefore > 0f && Wounds.get(player).health(WoundData.BodyPart.TORSO) <= 0f;
        if (torsoDestroyed && player.isDeadOrDying() && event.getNewDamage() >= maxHealth) {
            WoundLimbs.combust(player, false);
            return;
        }
        boolean oneHit = torsoDestroyed && perPart / (maxHealth * WoundData.BodyPart.TORSO.share) >= 1f;
        checkVitals(player, event.getSource(), targeted != null && targeted.destroys(), oneHit);
    }

    private static void addInjury(WoundData wounds, WoundData.Injury injury) {
        if (injury.kind() != InjuryType.FRACTURE && injury.kind() != InjuryType.SEVERED) {
            wounds.injuries().add(injury);
            return;
        }
        for (int i = 0; i < wounds.injuries().size(); i++) {
            WoundData.Injury existing = wounds.injuries().get(i);
            if (existing.part() == injury.part() && existing.type().equals(injury.type())) {
                if (injury.severity().ordinal() > existing.severity().ordinal()) wounds.injuries().set(i, injury);
                return;
            }
        }
        wounds.injuries().add(injury);
    }

    private static void sever(ServerPlayer player, WoundData.BodyPart part) {
        Wounds.update(player, wounds -> {
            if (wounds.severed(part)) return;
            wounds.injuries().removeIf(injury -> injury.part() == part);
            wounds.injuries().add(WoundData.Injury.create(InjuryType.SEVERED.id(), part, null, WoundData.Severity.CRITICAL));
            wounds.clampHealth();
        });
    }

    private static boolean protectedPart(LivingEntity entity, WoundData.BodyPart part) {
        for (BiPredicate<LivingEntity, WoundData.BodyPart> protection : VITAL_PROTECTIONS) {
            if (protection.test(entity, part)) return true;
        }
        return false;
    }

    private static void checkVitals(ServerPlayer player, DamageSource source, boolean destroys, boolean torsoOneHit) {
        if (player.isDeadOrDying()) return;
        WoundData data = Wounds.get(player);
        boolean head = data.health(WoundData.BodyPart.HEAD) <= 0f && !protectedPart(player, WoundData.BodyPart.HEAD);
        boolean torso = data.health(WoundData.BodyPart.TORSO) <= 0f && !protectedPart(player, WoundData.BodyPart.TORSO);
        boolean fatal = (advancedProtection(player) && !destroys) ? head && torso : head || torso;
        if (!fatal) return;
        boolean explode = torsoOneHit && torso;
        ServerScheduler.scheduleDelayed(1, () -> {
            if (!player.isAlive()) return;
            if (explode) WoundLimbs.combust(player);
            else player.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        });
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0 || !Wounds.enabled(player.level())) return;
        float maxHealth = player.getMaxHealth();
        WoundData data = Wounds.get(player);
        float missing = 0f;
        for (WoundData.BodyPart part : WoundData.BodyPart.values()) missing += Math.max(0f, data.capacity(part) - data.health(part)) * maxHealth * part.share;
        if (missing <= 0f) return;
        float ratio = Math.min(1f, event.getAmount() / missing);
        Wounds.update(player, wounds -> {
            for (WoundData.BodyPart part : WoundData.BodyPart.values()) {
                float health = wounds.health(part);
                wounds.setHealth(part, health + Math.max(0f, wounds.capacity(part) - health) * ratio);
            }
        });
    }
}
