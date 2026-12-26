package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.beyonders.abilities.tyrant.CataclysmBeaconingAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.FireballEntity;
import de.jakob.lotm.entity.custom.projectiles.GiantFireballEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DownpourFlameHandler {
    private static final float FIRE_DAMAGE_FACTOR = 0.5f;
    private static final int FIREBALL_LIFE = 10;
    private static final int MAX_BURN_TICKS = 20;
    private static final Map<UUID, Integer> drenched = new ConcurrentHashMap<>();
    private static final Set<String> PERCEPTION = Set.of(
            "spirit_vision_ability", "decryption_ability", "superior_observation_focus_ability", "divination_ability",
            "danger_premonition_divination_ability", "luck_perception_ability", "evil_detection_ability", "holy_eye_ability");
    private static final String[] FIRE_WORDS = {"fire", "flame", "burn", "inferno", "blaze", "ember", "pyro", "scorch"};

    private DownpourFlameHandler() {
    }

    private static boolean inDownpour(ServerLevel level, Vec3 position) {
        for (CataclysmBeaconingAbility.TorrentialDownpourData data : CataclysmBeaconingAbility.getActiveDownpours()) {
            if (data.frozen() || data.loc().getLevel() != level) continue;
            if (data.loc().getPosition().distanceToSqr(position) <= data.radius() * data.radius()) return true;
        }
        return false;
    }

    private static CataclysmBeaconingAbility.TorrentialDownpourData strongDownpour(ServerLevel level, LivingEntity entity) {
        for (CataclysmBeaconingAbility.TorrentialDownpourData data : CataclysmBeaconingAbility.getActiveDownpours()) {
            if (data.frozen() || data.sequence() > 3 || data.loc().getLevel() != level || entity.getUUID().equals(data.owner())) continue;
            if (data.loc().getPosition().distanceToSqr(entity.position()) <= data.radius() * data.radius()) return data;
        }
        return null;
    }

    private static boolean isFireAbility(Ability ability) {
        for (String flag : ability.getInteractionFlags()) {
            if (flag.equals("burning")) return true;
        }
        String id = ability.getId().toLowerCase(Locale.ROOT);
        for (String word : FIRE_WORDS) {
            if (id.contains(word)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel level) || CataclysmBeaconingAbility.getActiveDownpours().isEmpty()) return;
        Ability ability = event.getAbility();
        boolean fire = isFireAbility(ability);
        boolean perception = PERCEPTION.contains(ability.getId());
        if (!fire && !perception) return;
        if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(user)) return;
        if (strongDownpour(level, user) == null) return;
        event.setCanceled(true);
        if (fire) {
            level.sendParticles(ParticleTypes.CLOUD, user.getX(), user.getEyeY(), user.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, user.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 1f);
        }
        AbilityUtil.sendActionBar(user, Component.translatable(fire ? "ability.lotmcraft.torrential_downpour.fire_failed" : "ability.lotmcraft.torrential_downpour.perception_failed").withColor(0xFF1e78ff));
    }

    private static void suppressPerception(ServerLevel level) {
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, everywhere(level), e -> strongDownpour(level, e) != null)) {
            for (String id : PERCEPTION) {
                if (LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity)) {
                    toggle.forceCancel(level, entity);
                    AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.torrential_downpour.perception_failed").withColor(0xFF1e78ff));
                }
            }
        }
    }

    private static AABB everywhere(ServerLevel level) {
        AABB box = null;
        for (CataclysmBeaconingAbility.TorrentialDownpourData data : CataclysmBeaconingAbility.getActiveDownpours()) {
            if (data.frozen() || data.sequence() > 3 || data.loc().getLevel() != level) continue;
            Vec3 center = data.loc().getPosition();
            AABB area = new AABB(center, center).inflate(data.radius(), 24, data.radius());
            box = box == null ? area : box.minmax(area);
        }
        return box == null ? new AABB(0, 0, 0, 0, 0, 0) : box;
    }

    private static void sense(ServerLevel level) {
        for (CataclysmBeaconingAbility.TorrentialDownpourData data : CataclysmBeaconingAbility.getActiveDownpours()) {
            if (data.frozen() || data.sequence() > 3 || data.loc().getLevel() != level || data.owner() == null) continue;
            if (!(level.getEntity(data.owner()) instanceof Player owner)) continue;
            Vec3 center = data.loc().getPosition();
            List<String> felt = new ArrayList<>();
            boolean global = data.sequence() <= 2;
            for (Player player : level.players()) {
                if (player == owner || player.isSpectator()) continue;
                boolean underRain = player.distanceToSqr(center) <= data.radius() * data.radius() || (global && level.isRainingAt(player.blockPosition().above()));
                if (!underRain) continue;
                felt.add(player.getName().getString() + " (" + de.jakob.lotm.util.LotmText.tr(direction(player.getBlockX() - owner.getBlockX(), player.getBlockZ() - owner.getBlockZ())) + ", " + (int) player.distanceTo(owner) + "m)");
            }
            if (felt.isEmpty()) continue;
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.torrential_downpour.sense", String.join(", ", felt)).withColor(0xFF1e78ff));
        }
    }

    private static String direction(int dx, int dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        if (angle < 0) angle += 360;
        String[] directions = {
                "East", "South-East", "South", "South-West",
                "West", "North-West", "North", "North-East", "East"
        };
        return directions[(int) Math.floor((angle + 22.5) / 45)];
    }

    private static boolean isFire(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(ModDamageTypes.FIRE) || source.is(ModDamageTypes.SOUL_FIRE) || source.is(ModDamageTypes.BLACK_FLAME);
    }

    private static boolean isFlaming(Projectile projectile) {
        return projectile instanceof FireballEntity || projectile instanceof GiantFireballEntity || projectile instanceof Fireball || projectile.isOnFire();
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || !isFire(event.getSource())) return;
        if (CataclysmBeaconingAbility.getActiveDownpours().isEmpty() || !inDownpour(level, victim.position())) return;
        event.setAmount(event.getAmount() * FIRE_DAMAGE_FACTOR);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (CataclysmBeaconingAbility.getActiveDownpours().isEmpty()) {
            drenched.clear();
            return;
        }
        for (CataclysmBeaconingAbility.TorrentialDownpourData data : CataclysmBeaconingAbility.getActiveDownpours()) {
            if (data.frozen() || data.loc().getLevel() != level) continue;
            Vec3 center = data.loc().getPosition();
            AABB area = new AABB(center, center).inflate(data.radius(), 24, data.radius());
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, area, DownpourFlameHandler::isFlaming)) {
                int ticks = drenched.merge(projectile.getUUID(), 1, Integer::sum);
                if (ticks < FIREBALL_LIFE) continue;
                drenched.remove(projectile.getUUID());
                level.sendParticles(ParticleTypes.CLOUD, projectile.getX(), projectile.getY(), projectile.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
                level.playSound(null, projectile.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 1.2f);
                projectile.discard();
            }
            if (level.getGameTime() % 10 != 0) continue;
            for (Entity burning : level.getEntities((Entity) null, area, Entity::isOnFire)) {
                if (burning.getRemainingFireTicks() > MAX_BURN_TICKS) burning.setRemainingFireTicks(MAX_BURN_TICKS);
            }
        }
        if (level.getGameTime() % 20 == 0) suppressPerception(level);
        if (level.getGameTime() % 200 == 0) sense(level);
        if (level.getGameTime() % 200 == 0) drenched.keySet().removeIf(id -> level.getEntity(id) == null);
    }
}
