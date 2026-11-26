package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public final class SolarRadiance {
    private SolarRadiance() {}

    public enum Tier {
        FLARING(24, 2.5, 4f, 0.0f, 3, false),
        ENVOY(50, 3.5, 10f, 0.003f, 6, false),
        SUN(80, 6, 20f, 0.005f, 12, true),
        EMBODIMENT(160, 12, 40f, 0.01f, 24, true);

        public final double radius, core;
        public final float damage, digestion;
        public final int armor;
        public final boolean sovereign;

        Tier(double radius, double core, float damage, float digestion, int armor, boolean sovereign) {
            this.radius = radius; this.core = core; this.damage = damage; this.digestion = digestion;
            this.armor = armor; this.sovereign = sovereign;
        }

        public static Tier forSequence(int seq) {
            if (seq <= 0) return EMBODIMENT;
            if (seq == 1) return SUN;
            if (seq == 2) return ENVOY;
            return FLARING;
        }
    }

    public static final int PULSE_TICKS = 10;
    private static final String[] DISPERSAL_FLAGS = {"purification", "drought", "light_strong", "light_source"};

    public static void pulse(ServerLevel level, LivingEntity caster, Vec3 center, Tier tier, int casterSeq, float damageScale, boolean harmful) {
        double r = tier.radius;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r))) {
            if (e == caster || !e.isAlive() || e.isSpectator() || e.position().distanceTo(center) > r) continue;
            e.removeEffect(MobEffects.BLINDNESS);
            e.removeEffect(MobEffects.DARKNESS);
            boolean ally = caster != null && AllyUtil.areAllies(caster, e);
            if (ally || !harmful) {
                if (ally) SunPurity.purify(e, caster, PULSE_TICKS * 3);
                continue;
            }
            boolean inCore = e.getBoundingBox().getCenter().distanceTo(center) <= tier.core + e.getBbWidth();
            float mult = inCore ? 2f : 1f;
            e.invulnerableTime = 0;
            e.hurt(caster != null ? ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, caster)
                    : ModDamageTypes.source(level, ModDamageTypes.PURIFICATION), tier.damage * damageScale * mult);
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), (int) (60 * mult)));
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false, false));
            if (caster != null) SunPurity.purify(e, caster, 40);
            else SunPurity.purifyAtSequence(e, casterSeq, 40);
            SunPurity.drainDigestion(e, tier.digestion * mult);
            SunCombat.burnEquipment(e, Math.round(tier.armor * mult));
            if (tier.sovereign) forceReverence(e, center, casterSeq);
        }
        if (tier.sovereign && harmful) meltProjectiles(level, caster, center, r, casterSeq);
        if (caster != null) {
            de.jakob.lotm.beyonders.abilities.core.Ability source = de.jakob.lotm.LOTMCraft.abilityHandler.getById("solar_envoy_ability");
            if (source != null) NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, caster, source, DISPERSAL_FLAGS, r, PULSE_TICKS * 2));
        }
    }

    private static boolean twoBelow(Entity e, int casterSeq) {
        int seq = e instanceof LivingEntity l && BeyonderData.isBeyonder(l) ? BeyonderData.getSequence(l) : de.jakob.lotm.LOTMCraft.NON_BEYONDER_SEQ;
        return seq >= casterSeq + 2;
    }

    private static void meltProjectiles(ServerLevel level, LivingEntity caster, Vec3 center, double r, int casterSeq) {
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(r))) {
            Entity owner = p.getOwner();
            if (owner == caster || (caster != null && owner instanceof LivingEntity lo && AllyUtil.areAllies(caster, lo))) continue;
            if (owner == null || twoBelow(owner, casterSeq)) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, p.getX(), p.getY(), p.getZ(), 6, .1, .1, .1, .02);
                p.discard();
            }
        }
    }

    private static void forceReverence(LivingEntity e, Vec3 center, int casterSeq) {
        if (!(e instanceof ServerPlayer player) || !twoBelow(player, casterSeq)) return;
        Vec3 look = player.getViewVector(1f);
        Vec3 to = center.subtract(player.getEyePosition()).normalize();
        if (look.dot(to) < 0.9) return;
        player.setShiftKeyDown(true);
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), 75f);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3, true, false, false));
    }

    public static void igniteDimension(ServerLevel level, LivingEntity caster) {
        for (Entity e : level.getAllEntities()) {
            if (e instanceof LivingEntity l && l != caster && l.isAlive() && !(caster != null && AllyUtil.areAllies(caster, l))) {
                l.setRemainingFireTicks(Math.max(l.getRemainingFireTicks(), 60));
            }
        }
    }
}
