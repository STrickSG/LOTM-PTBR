package de.jakob.lotm.story.action;

import com.google.gson.JsonObject;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.engine.StoryCombat;
import de.jakob.lotm.story.engine.StoryContext;
import de.jakob.lotm.story.engine.StoryContext.Target;
import de.jakob.lotm.story.engine.StoryLocations;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class StoryBeyonderActions {

    private StoryBeyonderActions() {}

    static void register() {
        StoryActions.register("beyonder", StoryBeyonderActions::beyonder);
        StoryActions.register("companion", StoryBeyonderActions::companion);
        StoryActions.register("dismiss_companions", StoryBeyonderActions::dismiss);
        StoryActions.register("slay_allies", StoryBeyonderActions::slayAllies);
    }

    private static StoryAction slayAllies(JsonObject json) {
        String by = StoryJson.requireString(json, "by");
        double radius = StoryJson.getDouble(json, "radius", 40);
        List<String> spare = new ArrayList<>();
        if (json.has("spare")) json.getAsJsonArray("spare").forEach(e -> spare.add(e.getAsString()));
        return ctx -> {
            for (ServerPlayer player : ctx.members()) {
                ServerLevel level = player.serverLevel();
                LivingEntity killer = null;
                for (Entity e : level.getAllEntities()) {
                    if (e instanceof LivingEntity l && e.getTags().contains(by) && e.distanceToSqr(player) < 128 * 128) {
                        killer = l;
                        break;
                    }
                }
                Vec3 center = killer != null ? killer.position() : player.position();
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                        new net.minecraft.world.phys.AABB(center, center).inflate(radius), e -> {
                            if (e instanceof net.minecraft.world.entity.player.Player || !e.isAlive()) return false;
                            if (spare.stream().anyMatch(t -> e.getTags().contains(t))) return false;
                            return SubordinateUtils.isSubordinateOf(e, player.getUUID()) || AllyUtil.isAlly(player, e.getUUID());
                        });
                for (LivingEntity victim : victims) {
                    SubordinateUtils.release(victim);
                    if (AllyUtil.isAlly(player, victim.getUUID())) AllyUtil.removeAllies(player, victim, false);
                    victim.removeTag(StoryCombat.UNKILLABLE_TAG);
                    level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 30, 0.3, 0.7, 0.3, 0.05);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, victim.getX(), victim.getY() + 1, victim.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
                    victim.hurt(killer != null ? level.damageSources().mobAttack(killer) : level.damageSources().magic(), Float.MAX_VALUE);
                    if (victim.isAlive()) victim.kill();
                }
            }
        };
    }

    private record Spec(String pathway, int sequence, String skin, StoryText name, @Nullable String tag, int count,
                        @Nullable String location, double dx, double dy, double dz, double spread, boolean unique,
                        boolean unkillable, boolean bossBar, double health) {

        static Spec parse(JsonObject json) {
            String location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            return new Spec(StoryJson.getString(json, "pathway", ""), StoryJson.getInt(json, "sequence", 9),
                    StoryJson.getString(json, "skin", ""), StoryText.parse(json.get("name")), StoryJson.getString(json, "tag", null),
                    Math.max(1, StoryJson.getInt(json, "count", 1)), location,
                    StoryJson.getDouble(json, "dx", 0), StoryJson.getDouble(json, "dy", 0), StoryJson.getDouble(json, "dz", 0),
                    StoryJson.getDouble(json, "spread", 2), StoryJson.getBool(json, "unique", false),
                    StoryJson.getBool(json, "unkillable", false), StoryJson.getBool(json, "boss_bar", false),
                    StoryJson.getDouble(json, "health", 0));
        }

        BeyonderNPCEntity create(ServerLevel level, boolean hostile, Vec3 at) {
            String skinName = skin.isBlank() ? BeyonderNPCEntity.getRandomBeyonderSkin() : skin;
            // No pathway given: pick one, but keep the requested sequence (the NPC's own random pick can be very strong).
            List<String> pathways = de.jakob.lotm.util.BeyonderData.implementedPathways;
            String chosen = pathway.isBlank() ? pathways.get(level.random.nextInt(pathways.size())) : pathway;
            int seqOverride = sequence;
            if (chosen.equals("player") || sequence <= 0) {
                net.minecraft.world.entity.player.Player near = level.getNearestPlayer(at.x, at.y, at.z, 256, false);
                if (near != null && de.jakob.lotm.util.BeyonderData.isBeyonder(near)) {
                    if (chosen.equals("player")) chosen = de.jakob.lotm.util.BeyonderData.getPathway(near);
                    seqOverride = sequence <= 0 ? de.jakob.lotm.util.BeyonderData.getSequence(near) + sequence : sequence;
                } else if (chosen.equals("player")) {
                    chosen = pathways.get(level.random.nextInt(pathways.size()));
                }
            }
            BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile, skinName,
                    chosen, Math.max(0, Math.min(9, seqOverride)), false, false);
            npc.setPersistenceRequired();
            if (tag != null) npc.addTag(tag);
            if (unkillable) npc.addTag(StoryCombat.UNKILLABLE_TAG);
            if (health > 0) StoryCombat.setMaxHealth(npc, health);
            return npc;
        }
    }

    private static StoryAction beyonder(JsonObject json) {
        Spec spec = Spec.parse(json);
        boolean hostile = StoryJson.getBool(json, "hostile", true);
        return ctx -> {
            if (spec.unique() && spec.tag() != null && StoryLocations.exists(ctx.server(), spec.tag())) return;
            Anchor anchor = anchor(ctx, spec, ctx.player());
            if (anchor == null) return;
            for (int i = 0; i < spec.count(); i++) {
                BeyonderNPCEntity npc = spec.create(anchor.level, hostile, anchor.pos);
                place(npc, anchor, spec.spread(), i);
                if (!spec.name().isEmpty()) {
                    npc.setCustomName(spec.name().resolve(ctx, ctx.player()));
                    npc.setCustomNameVisible(true);
                }
                anchor.level.addFreshEntity(npc);
                if (spec.bossBar()) StoryCombat.trackBoss(npc);
            }
        };
    }

    private static StoryAction companion(JsonObject json) {
        Spec spec = Spec.parse(json);
        Target target = Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
        return ctx -> {
            for (ServerPlayer player : ctx.targets(target)) {
                Anchor anchor = anchor(ctx, spec, player);
                if (anchor == null) continue;
                for (int i = 0; i < spec.count(); i++) {
                    BeyonderNPCEntity npc = spec.create(anchor.level, false, anchor.pos);
                    place(npc, anchor, Math.max(1.5, spec.spread()), i);
                    if (!spec.name().isEmpty()) {
                        npc.setCustomName(spec.name().resolve(ctx, player));
                        npc.setCustomNameVisible(true);
                    }
                    anchor.level.addFreshEntity(npc);
                    SubordinateUtils.turnEntityIntoSubordinate(npc, player);
                    AllyUtil.makeAllies(player, npc, false);
                    anchor.level.sendParticles(ParticleTypes.CLOUD, npc.getX(), npc.getY() + 1, npc.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                }
            }
        };
    }

    private static StoryAction dismiss(JsonObject json) {
        String tag = StoryJson.requireString(json, "tag");
        return ctx -> {
            for (ServerLevel level : ctx.server().getAllLevels()) {
                List<Entity> found = new ArrayList<>();
                for (Entity e : level.getAllEntities()) if (e.getTags().contains(tag)) found.add(e);
                for (Entity e : found) {
                    if (e instanceof LivingEntity living) {
                        SubordinateUtils.release(living);
                        for (ServerPlayer p : ctx.server().getPlayerList().getPlayers()) {
                            if (AllyUtil.isAlly(p, e.getUUID())) AllyUtil.removeAllies(p, living, false);
                        }
                    }
                    level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
                    e.discard();
                }
            }
        };
    }

    private record Anchor(ServerLevel level, Vec3 pos) {}

    private static @Nullable Anchor anchor(StoryContext ctx, Spec spec, @Nullable ServerPlayer player) {
        if (spec.location() != null) {
            GlobalPos g = StoryLocations.get(ctx, spec.location());
            if (g == null) return null;
            ServerLevel level = ctx.server().getLevel(g.dimension());
            if (level == null) return null;
            return new Anchor(level, new Vec3(g.pos().getX() + 0.5 + spec.dx(), g.pos().getY() + spec.dy(), g.pos().getZ() + 0.5 + spec.dz()));
        }
        ServerPlayer p = player != null ? player : ctx.members().stream().findFirst().orElse(null);
        if (p == null) return null;
        return new Anchor(p.serverLevel(), p.position().add(spec.dx(), spec.dy(), spec.dz()));
    }

    private static void place(Entity e, Anchor anchor, double spread, int index) {
        double angle = index * 2.399963 + anchor.level.random.nextDouble() * 0.6; // golden angle
        double r = index == 0 && spread <= 0 ? 0 : spread * (0.6 + 0.4 * anchor.level.random.nextDouble());
        double x = anchor.pos.x + Math.cos(angle) * r, z = anchor.pos.z + Math.sin(angle) * r;
        int ground = anchor.level.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)
                .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x) & 15, (int) Math.floor(z) & 15) + 1;
        double y = Math.abs(ground - anchor.pos.y) > 3 ? anchor.pos.y : ground;
        e.moveTo(x, y, z, anchor.level.random.nextFloat() * 360f, 0);
    }
}
