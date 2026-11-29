package de.jakob.lotm.beyonders.abilities.red_priest.weather;

import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.ElectromagneticTornadoEntity;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of weather made by abilities, so Calm the Weather can tell its own storms from everyone else's.
 * Weather abilities register their scheduler task (and how to clean up their visuals); rain and thunderstorms made
 * by Weather Manipulation claim the level's vanilla weather.
 */
public final class WeatherControl {

    private record Weather(UUID owner, ResourceKey<Level> dimension, Vec3 center, double radius, long until,
                           @Nullable UUID task, @Nullable Runnable onCancel) {
    }

    private record Claim(UUID owner, long until) {
    }

    public record Result(int own, int foreign, int resisted) {
    }

    public static final float FOREIGN_CHANCE = 0.3f;

    private static final Map<UUID, Weather> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Claim> VANILLA = new ConcurrentHashMap<>();

    private WeatherControl() {
    }

    public static void register(LivingEntity owner, ServerLevel level, Vec3 center, double radius, int ticks,
                                @Nullable UUID task, @Nullable Runnable onCancel) {
        prune(level.getGameTime());
        ACTIVE.put(UUID.randomUUID(), new Weather(owner.getUUID(), level.dimension(), center, radius,
                level.getGameTime() + ticks, task, onCancel));
    }

    public static void claimSky(LivingEntity owner, ServerLevel level, int ticks) {
        VANILLA.put(level.dimension(), new Claim(owner.getUUID(), level.getGameTime() + ticks));
    }

    private static void prune(long now) {
        ACTIVE.values().removeIf(w -> w.until() < now);
    }

    public static Result calm(LivingEntity caster, ServerLevel level, double radius) {
        long now = level.getGameTime();
        prune(now);
        RandomSource random = caster.getRandom();
        Vec3 at = caster.position();
        int own = 0, foreign = 0, resisted = 0;

        Iterator<Weather> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Weather weather = it.next();
            if (!weather.dimension().equals(level.dimension()) || weather.center().distanceTo(at) > radius + weather.radius()) continue;
            boolean mine = weather.owner().equals(caster.getUUID());
            if (!mine && random.nextFloat() >= FOREIGN_CHANCE) {
                resisted++;
                continue;
            }
            if (weather.task() != null) ServerScheduler.cancel(weather.task());
            if (weather.onCancel() != null) weather.onCancel().run();
            it.remove();
            if (mine) own++;
            else foreign++;
        }

        AABB box = new AABB(at, at).inflate(radius);
        for (Entity entity : level.getEntities((Entity) null, box, e -> e instanceof TornadoEntity || e instanceof ElectromagneticTornadoEntity)) {
            UUID owner = entity instanceof TornadoEntity tornado ? tornado.getCasterUUID()
                    : ((ElectromagneticTornadoEntity) entity).getCasterUUID();
            boolean mine = caster.getUUID().equals(owner);
            if (!mine && random.nextFloat() >= FOREIGN_CHANCE) {
                resisted++;
                continue;
            }
            entity.discard();
            if (mine) own++;
            else foreign++;
        }

        if (level.isRaining() || level.isThundering()) {
            Claim claim = VANILLA.get(level.dimension());
            boolean mine = claim != null && claim.until() >= now && claim.owner().equals(caster.getUUID());
            if (mine || random.nextFloat() < FOREIGN_CHANCE) {
                level.setWeatherParameters(20 * 60 * 10, 0, false, false);
                VANILLA.remove(level.dimension());
                if (mine) own++;
                else foreign++;
            } else {
                resisted++;
            }
        }
        return new Result(own, foreign, resisted);
    }
}
