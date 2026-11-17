package de.jakob.lotm.story.npc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ApprenticeDoorEntity;
import de.jakob.lotm.story.data.StoryJson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class StoryNpcVanish {

    public static final String NOW = "now", AWAY = "away", UNSEEN = "unseen";
    public static final double AWAY_RADIUS = 40;
    private static final DustParticleOptions DOOR_DUST = new DustParticleOptions(new Vector3f(0.55f, 0.8f, 1f), 1);

    private StoryNpcVanish() {}

    public static CompoundTag parse(JsonElement el) {
        CompoundTag order = new CompoundTag();
        if (el == null || el.isJsonNull()) return order;
        if (el.isJsonPrimitive()) {
            String s = el.getAsString();
            if (s.equals(AWAY) || s.equals(UNSEEN) || s.equals(NOW)) {
                order.putString("When", s);
                order.putString("Effect", "none");
            } else {
                order.putString("When", NOW);
                order.putString("Effect", s);
            }
            return order;
        }
        JsonObject o = el.getAsJsonObject();
        order.putString("When", StoryJson.getString(o, "when", NOW));
        JsonElement effect = o.get("effect");
        if (effect == null) {
            order.putString("Effect", "none");
        } else if (effect.isJsonPrimitive()) {
            order.putString("Effect", effect.getAsString());
        } else {
            JsonObject e = effect.getAsJsonObject();
            order.putString("Effect", "custom");
            order.putString("Particle", StoryJson.getString(e, "particle", "minecraft:poof"));
            order.putInt("Count", StoryJson.getInt(e, "count", 30));
            order.putString("Sound", StoryJson.getString(e, "sound", ""));
            order.putFloat("Pitch", StoryJson.getFloat(e, "pitch", 1f));
        }
        if (o.has("radius")) order.putDouble("Radius", StoryJson.getDouble(o, "radius", AWAY_RADIUS));
        return order;
    }

    public static void issue(net.minecraft.server.MinecraftServer server, String tag, CompoundTag order) {
        long now = server.overworld().getGameTime();
        CompoundTag o = order.copy();
        o.putLong("IssuedAt", now);
        for (ServerLevel level : server.getAllLevels()) {
            for (var e : level.getAllEntities()) {
                if (e instanceof StoryNpcEntity npc && e.getTags().contains(tag) && npc.bornAt() < now) npc.vanish(o);
            }
        }
        CompoundTag standing = o.copy();
        if (NOW.equals(standing.getString("When"))) {
            standing.putString("When", AWAY);
            standing.putString("Effect", "none");
        }
        de.jakob.lotm.story.engine.StorySavedData.get(server).setNpcOrder(tag, standing);
    }

    public static boolean unobserved(StoryNpcEntity npc, String when, double radius) {
        for (Player p : npc.level().players()) {
            if (p.isSpectator()) continue;
            double d = p.distanceTo(npc);
            if (when.equals(AWAY)) {
                if (d < radius) return false;
                continue;
            }
            if (d > 96) continue;
            if (d < 4) return false;
            Vec3 look = p.getViewVector(1f);
            Vec3 to = npc.position().add(0, npc.getBbHeight() * 0.6, 0).subtract(p.getEyePosition()).normalize();
            if (look.dot(to) > 0.35 && p.hasLineOfSight(npc)) return false;
        }
        return true;
    }

    public static int instant(StoryNpcEntity npc, CompoundTag order) {
        ServerLevel level = (ServerLevel) npc.level();
        Vec3 c = npc.position().add(0, npc.getBbHeight() * 0.5, 0);
        double w = npc.getBbWidth() * 0.6, h = npc.getBbHeight() * 0.5;
        switch (order.getString("Effect")) {
            case "smoke" -> {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 40, w, h, w, 0.03);
                level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 25, w, h, w, 0.05);
                sound(level, c, SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.8f);
                return 0;
            }
            case "shadow" -> {
                level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 35, w, h, w, 0.02);
                level.sendParticles(ParticleTypes.SMOKE, c.x, npc.getY() + 0.1, c.z, 40, w, 0.1, w, 0.01);
                sound(level, c, SoundEvents.SOUL_ESCAPE.value(), 1f, 0.6f);
                return 6;
            }
            case "sparkle", "fade" -> {
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, w, h, w, 0.04);
                level.sendParticles(ParticleTypes.ENCHANT, c.x, c.y, c.z, 60, w, h, w, 0.6);
                sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.7f);
                return 4;
            }
            case "custom" -> {
                ParticleOptions particle = particle(order.getString("Particle"));
                if (particle != null) level.sendParticles(particle, c.x, c.y, c.z, order.getInt("Count"), w, h, w, 0.03);
                ResourceLocation id = ResourceLocation.tryParse(order.getString("Sound"));
                SoundEvent s = id == null ? null : BuiltInRegistries.SOUND_EVENT.get(id);
                if (s != null) sound(level, c, s, 1f, order.getFloat("Pitch"));
                return 0;
            }
            default -> { return 0; }
        }
    }

    private static ParticleOptions particle(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        var type = BuiltInRegistries.PARTICLE_TYPE.get(rl);
        return type instanceof SimpleParticleType simple ? simple : null;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    // Matches the Apprentice door's animation: open by tick 16, closes in its last 12
    public static final int DOOR_OPEN = 18, DOOR_TOTAL = 80;

    public static Vec3 openDoor(StoryNpcEntity npc) {
        ServerLevel level = (ServerLevel) npc.level();
        Direction ahead = Direction.fromYRot(npc.getYRot());
        Direction[] tries = {ahead, ahead.getClockWise(), ahead.getCounterClockWise(), ahead.getOpposite()};
        for (Direction dir : tries) {
            for (double dist : new double[]{1.8, 1.3}) {
                Vec3 spot = npc.position().add(dir.getStepX() * dist, 0, dir.getStepZ() * dist);
                BlockPos feet = BlockPos.containing(spot.x, npc.getY() + 0.1, spot.z);
                if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) continue;
                ApprenticeDoorEntity door = ApprenticeDoorEntity.visual(ModEntities.APPRENTICE_DOOR.get(), level, dir.getOpposite(),
                        new Vec3(spot.x, npc.getY(), spot.z), DOOR_TOTAL);
                level.addFreshEntity(door);
                sound(level, spot, SoundEvents.ENCHANTMENT_TABLE_USE, 1f, 0.8f);
                sound(level, spot, SoundEvents.WOODEN_DOOR_OPEN, 0.8f, 0.7f);
                return spot;
            }
        }
        return null;
    }

    public static void throughDoor(StoryNpcEntity npc, Vec3 door) {
        ServerLevel level = (ServerLevel) npc.level();
        level.sendParticles(ParticleTypes.END_ROD, door.x, door.y + 1, door.z, 30, 0.3, 0.7, 0.3, 0.04);
        level.sendParticles(DOOR_DUST, door.x, door.y + 1, door.z, 30, 0.3, 0.7, 0.3, 0.02);
        sound(level, door, SoundEvents.ENDERMAN_TELEPORT, 0.35f, 0.8f);
        sound(level, door, SoundEvents.WOODEN_DOOR_CLOSE, 0.8f, 0.7f);
    }

    public static float yawTowards(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90f;
    }
}
