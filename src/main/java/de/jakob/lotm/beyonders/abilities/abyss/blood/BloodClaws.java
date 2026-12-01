package de.jakob.lotm.beyonders.abilities.abyss.blood;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UndyingBloodAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodClawEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BloodClaws {
    public enum Tier {
        NONE, FILTHY, DEMONIC, BLOODY;
        public static Tier of(int seq) {
            if (seq <= 2) return BLOODY;
            if (seq <= 4) return DEMONIC;
            if (seq <= 9) return FILTHY;
            return NONE;
        }
    }
    public static final String PATHWAY = "abyss";
    public static final float DAMAGE_MULT = 1.5f;
    public static final int MAX_CHARGES = 3;
    public static final float SPIRIT_PER_HIT = 60f;
    public static final float MIN_FIST_DAMAGE = 14f;
    public static final float BLOOD_PER_DAMAGE = 0.5f;
    public static final double PROJECTILE_RANGE = 2;
    public static final double PROJECTILE_WIDTH = 1.0;

    public static final DustParticleOptions FILTH = new DustParticleOptions(new Vector3f(0.35f, 0.30f, 0.05f), 1.5f);
    public static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.72f, 0.00f, 0.05f), 1.6f);

    private static final Map<UUID, Integer> CHARGES = new ConcurrentHashMap<>();
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();   // Demonic / Bloody toggled on
    private static final ThreadLocal<Boolean> IN_CLAW_HIT = ThreadLocal.withInitial(() -> false);

    public static Tier tierOf(LivingEntity e) {
        if (!BeyonderData.isBeyonder(e)) return Tier.NONE;
        return Tier.of(BeyonderData.getSequence(e));
    }
    public static int charges(LivingEntity e) {
        return CHARGES.getOrDefault(e.getUUID(), 0);
    }
    public static boolean isFull(LivingEntity e) {
        return charges(e) >= MAX_CHARGES;
    }
    public static int addCharge(ServerPlayer player) {
        int c = Math.min(MAX_CHARGES, charges(player) + 1);
        CHARGES.put(player.getUUID(), c);
        return c;
    }
    public static void setActive(LivingEntity e, boolean on) {
        if (on) ACTIVE.add(e.getUUID());
        else ACTIVE.remove(e.getUUID());
    }
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMeleeHit(LivingIncomingDamageEvent event) {
        if (IN_CLAW_HIT.get()) return;
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker) return;
        if (!source.is(DamageTypes.PLAYER_ATTACK)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        Tier tier = tierOf(attacker);
        LivingEntity victim = event.getEntity();
        UUID id = attacker.getUUID();
        if (tier == Tier.BLOODY && isHighAbyss(victim)) return;
        switch (tier) {
            case FILTHY -> {
                int charges = charges(attacker);
                if (charges <= 0) return;
                CHARGES.put(id, charges - 1);
            }
            case DEMONIC, BLOODY -> {
                if (!ACTIVE.contains(id)) return;
                if (!spendSpirituality(attacker)) {
                    return;
                }
            }
            default -> {
                return;
            }
        }
        boolean bloodyFists = tier == Tier.BLOODY && attacker.getMainHandItem().isEmpty();
        float weaponDamage = event.getAmount();
        if (bloodyFists) weaponDamage = Math.max(weaponDamage, MIN_FIST_DAMAGE);
        float boosted = weaponDamage * DAMAGE_MULT;

        if (bloodyFists) {
            event.setCanceled(true);
            IN_CLAW_HIT.set(true);
            try {
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, attacker), boosted);
            } finally {
                IN_CLAW_HIT.set(false);
            }
        } else {
            event.setAmount(boosted);
        }
        int extraHits = fireProjectile(level, attacker, victim, weaponDamage, tier == Tier.BLOODY);
        if (tier == Tier.BLOODY) {
            float gain = (boosted + weaponDamage * extraHits) * BLOOD_PER_DAMAGE;
            UndyingBloodAbility.addBlood(attacker, gain);
        }
    }
    private static int fireProjectile(ServerLevel level, ServerPlayer attacker, LivingEntity primary, float damage, boolean bloody) {
        Vec3 origin = attacker.getEyePosition();
        Vec3 dir = attacker.getLookAngle();
        spawnAirSlash(level, attacker, bloody ? 1.3f : 1.1f);   // replaces the old dust line

        int hits = 0;
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(attacker, level, attacker.position(), PROJECTILE_RANGE + 1);
        IN_CLAW_HIT.set(true);
        try {
            for (LivingEntity t : nearby) {
                if (t == primary || t == attacker || !AbilityUtil.mayDamage(attacker, t)) continue;
                if (bloody && isHighAbyss(t)) continue;
                Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0).subtract(origin);
                double along = to.dot(dir);
                if (along < 0 || along > PROJECTILE_RANGE) continue;
                if (to.subtract(dir.scale(along)).length() > PROJECTILE_WIDTH) continue;
                t.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, attacker), damage);
                hits++;
            }
        } finally {
            IN_CLAW_HIT.set(false);
        }
        return hits;
    }
    private static boolean isHighAbyss(LivingEntity e) {
        return BeyonderData.isBeyonder(e)
                && PATHWAY.equalsIgnoreCase(BeyonderData.getPathway(e))
                && BeyonderData.getSequence(e) <= 2;
    }
    private static boolean spendSpirituality(ServerPlayer player) {
        float current = BeyonderData.getSpirituality(player);
        if (current < BloodClaws.SPIRIT_PER_HIT) return false;
        BeyonderData.setSpirituality(player, current - BloodClaws.SPIRIT_PER_HIT);
        return true;
    }
    private static void spawnAirSlash(ServerLevel level, ServerPlayer attacker, float scale) {
        Vec3 look = attacker.getLookAngle();
        Vec3 c = attacker.getEyePosition().add(look.scale(PROJECTILE_RANGE * 0.75)).add(0, -0.2, 0);

        // the slash plane faces the attacker; "up" must be perpendicular to the normal
        Vec3 n = look.scale(-1);
        Vec3 u = new Vec3(0, 1, 0).subtract(n.scale(n.y));   // remove the component along n
        u = u.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : u.normalize();

        BloodClawEntity claw = new BloodClawEntity(ModEntities.BLOOD_CLAW.get(), level);
        claw.setPos(c.x, c.y, c.z);
        claw.setup(0, -1, Vec3.ZERO, n, u, scale);
        level.addFreshEntity(claw);
    }
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (tierOf(player) != Tier.FILTHY) CHARGES.remove(player.getUUID());
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CHARGES.remove(id);
        ACTIVE.remove(id);
    }
}