
package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UndyingBloodAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodDomainEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BloodDomainAbility extends Ability {
    private static final float CAST_COST = 400f;
    public static final double RADIUS = 10;
    private static final double HEIGHT = 6;
    private static final int DURATION_TICKS = 20 * 60 * 10;
    private static final float TICK_DAMAGE = 1f;
    private static final float COST_MULT = 0.5f;
    public static final float DAMAGE_BOOST = 1.25f;
    private static final float RANGE_BOOST = 1.2f;
    private static final float BLOOD_PER_HEALTH = 10f;
    private static final float MIN_HEALTH_AFTER_COST = 1f;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(0.72f, 0.00f, 0.05f), 2.0f);
    private static final DustParticleOptions FILL = new DustParticleOptions(new Vector3f(0.40f, 0.00f, 0.03f), 1.4f);
    private static final DustParticleOptions ACID = new DustParticleOptions(new Vector3f(0.88f, 0.72f, 0.0f), 1.2f);
    public record Domain(ServerLevel level, Vec3 center, long endTick) {
        public boolean contains(Entity entity) {
            if (entity.level() != level) return false;
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            return dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(entity.getY() - center.y) <= HEIGHT;
        }
    }
    private static final Map<UUID, Domain> DOMAINS = new ConcurrentHashMap<>();
    public BloodDomainAbility(String id) {
        super(id, 60f);
        canBeCopied = false;
        canBeUsedInArtifact = true;
        canBeShared = true;
        canBeImitated = false;
        canBeReplicated = true;
        cannotBeStolen = false;
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 2));
    }
    @Override
    protected float getSpiritualityCost() {
        return 300;
    }
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        activate(player, serverLevel);
    }
    public static Domain domainOf(LivingEntity owner) {
        Domain domain = DOMAINS.get(owner.getUUID());
        return domain != null && domain.contains(owner) ? domain : null;
    }
    public static boolean isActive(LivingEntity owner) {
        return DOMAINS.containsKey(owner.getUUID());
    }
    public static float damageBoost(LivingEntity owner) {
        return domainOf(owner) != null ? DAMAGE_BOOST : 1f;
    }
    public static float rangeBoost(LivingEntity owner) {
        return domainOf(owner) != null ? RANGE_BOOST : 1f;
    }
    public static boolean spend(ServerPlayer player, float baseCost) {
        float cost = baseCost * (domainOf(player) != null ? COST_MULT : 1f);
        float currentBlood = UndyingBloodAbility.getBlood(player);
        if (currentBlood >= cost) return UndyingBloodAbility.consumeBlood(player, cost);
        float missingBlood = cost - currentBlood;
        float healthCost = missingBlood / BLOOD_PER_HEALTH;
        if (player.getHealth() - healthCost < MIN_HEALTH_AFTER_COST) {
            notEnoughBlood(player);
            return false;
        }
        if (currentBlood > 0) UndyingBloodAbility.consumeBlood(player, currentBlood);
        player.setHealth(player.getHealth() - healthCost);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.8f, 0.7f);
        return true;
    }
    public static boolean spendBloodOnly(ServerPlayer player, float baseCost) {
        float cost = baseCost * (domainOf(player) != null ? COST_MULT : 1f);
        return UndyingBloodAbility.consumeBlood(player, cost);
    }
    private static void notEnoughBlood(ServerPlayer player) {
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.blood_domain_ability.not_enough_blood", "Not enough blood.").withColor(0xB01818));
    }
    public static boolean activate(ServerPlayer owner, ServerLevel level) {
        if (DOMAINS.containsKey(owner.getUUID())) {
            dispel(owner.getUUID());
            return false;
        }

        if (!UndyingBloodAbility.hasBloodSovereign(owner)) return false;

        if (!UndyingBloodAbility.consumeBlood(owner, CAST_COST)) {
            notEnoughBlood(owner);
            return false;
        }
        Domain domain = new Domain(level, owner.position(), level.getGameTime() + DURATION_TICKS);
        DOMAINS.put(owner.getUUID(), domain);
        // Spawn visual entity
        BloodDomainEntity visual = ModEntities.BLOOD_DOMAIN.get().create(level);
        if (visual != null) {
            visual.setPos(domain.center().x, domain.center().y, domain.center().z);
            visual.setNoGravity(true);
            visual.setInvulnerable(true);
            visual.setSilent(true);
            level.addFreshEntity(visual);
        }
        level.playSound(null, BlockPos.containing(owner.position()), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 3f, 0.5f);
        level.playSound(null, BlockPos.containing(owner.position()), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 2f, 0.4f);
        return true;
    }
    public static void dispel(UUID owner) {
        Domain domain = DOMAINS.remove(owner);
        if (domain == null) return;

        ServerLevel level = domain.level();

        for (BloodDomainEntity entity : level.getEntitiesOfClass(
                BloodDomainEntity.class,
                new AABB(domain.center(), domain.center()).inflate(1.0),
                e -> true
        )) {
            entity.discard();
        }
    }
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (DOMAINS.isEmpty()) return;
        for (var it = DOMAINS.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Domain domain = entry.getValue();
            ServerPlayer owner = event.getServer().getPlayerList().getPlayer(entry.getKey());
            long now = domain.level().getGameTime();
            if (owner == null || !owner.isAlive() || !UndyingBloodAbility.hasBloodSovereign(owner) || now >= domain.endTick()) {
                it.remove();
                for (BloodDomainEntity visual : domain.level().getEntitiesOfClass(BloodDomainEntity.class, new AABB(domain.center(), domain.center()).inflate(1.0), e -> true)) {
                    visual.discard();
                }

                continue;
            }
            if (now % 10 == 0) particles(domain);
            if (now % 20 == 0) damage(owner, domain);
        }
    }
    private static void damage(ServerPlayer owner, Domain domain) {
        ServerLevel level = domain.level();
        AABB box = new AABB(domain.center(), domain.center()).inflate(RADIUS, HEIGHT, RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, entity -> entity != owner && entity.isAlive() && domain.contains(entity))) {
            if (AllyUtil.areAllies(owner, target) || !AbilityUtil.mayDamage(owner, target)) continue;
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, owner), TICK_DAMAGE);
        }
    }
    private static void particles(Domain domain) {
        ServerLevel level = domain.level();
        Vec3 center = domain.center();
        double y = center.y + 0.1;
        for (int i = 0; i < 48; i++) {
            double angle = i / 48.0 * Math.PI * 2;
            level.sendParticles(RING, center.x + Math.cos(angle) * RADIUS, y, center.z + Math.sin(angle) * RADIUS, 1, 0.1, 0.05, 0.1, 0);
        }
        for (int i = 0; i < 50; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double radius = Math.sqrt(level.random.nextDouble()) * RADIUS;
            level.sendParticles(i % 5 == 0 ? ACID : FILL, center.x + Math.cos(angle) * radius, y, center.z + Math.sin(angle) * radius, 1, 0.2, 0.02, 0.2, 0);
        }
    }
    @SubscribeEvent
    public static void onPurification(LivingIncomingDamageEvent event) {
        if (DOMAINS.isEmpty() || !UndyingBloodAbility.isPurification(event.getSource())) return;
        DOMAINS.values().removeIf(domain -> domain.contains(event.getEntity()));
    }
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        DOMAINS.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DOMAINS.remove(event.getEntity().getUUID());
    }
}
