package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.network.packets.toClient.ItemHologramPacket;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public final class ParagonVfx {
    private static final double VIEW_RADIUS = 128;

    private ParagonVfx() {
    }

    private static void near(ServerLevel level, Vec3 at, ParagonVfxPacket packet) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, VIEW_RADIUS, packet);
    }

    private static void around(Entity entity, ParagonVfxPacket packet) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
    }

    public static void blessingStar(LivingEntity entity) {
        around(entity, ParagonVfxPacket.entity(ParagonVfxPacket.BLESSING_STAR, entity.getId()));
    }

    public static void starCurse(ServerLevel level, LivingEntity caster, LivingEntity target) {
        near(level, caster.position(), ParagonVfxPacket.target(ParagonVfxPacket.STAR_CURSE, caster.getId(), target.getId()));
    }

    public static void solarStorm(ServerLevel level, Vec3 center, float yaw) {
        Vec3 sun = center.add(0, 3.8, 0);
        near(level, sun, ParagonVfxPacket.at(ParagonVfxPacket.SOLAR_STORM, sun, yaw));
    }

    public static void absorb(ServerLevel level, LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        Vec3 start = eye.add(look.scale(0.6)).add(0, -0.3, 0);
        Vec3 far = eye.add(look.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
        near(level, start, ParagonVfxPacket.line(ParagonVfxPacket.ABSORB, start, end));
    }

    public static void crystalLife(ServerLevel level, LivingEntity caster) {
        near(level, caster.position(), ParagonVfxPacket.at(ParagonVfxPacket.CRYSTAL_LIFE, caster.position(), caster.getYRot()));
    }

    public static void absorbLife(ServerLevel level, LivingEntity caster, List<LivingEntity> targets) {
        near(level, caster.position(), ParagonVfxPacket.ids(ParagonVfxPacket.ABSORB_LIFE, caster.position(), targets.stream().map(Entity::getId).toList()));
    }

    public static void corruptTome(LivingEntity caster) {
        around(caster, ParagonVfxPacket.entity(ParagonVfxPacket.CORRUPT_TOME, caster.getId()));
    }

    public static void controller(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, ParagonVfxPacket.simple(ParagonVfxPacket.CONTROLLER));
    }

    public static void hiddenOnEntity(ServerLevel level, LivingEntity caster, LivingEntity target) {
        near(level, caster.position(), ParagonVfxPacket.hidden(1, caster.getId(), target.getId(), target.getBoundingBox().getCenter(), new Vec3(0, 1, 0)));
    }

    public static void hiddenOnBlock(ServerLevel level, LivingEntity caster, Vec3 point, Vec3 normal) {
        near(level, caster.position(), ParagonVfxPacket.hidden(1, caster.getId(), -1, point, normal));
    }

    public static void hiddenAbsorb(ServerLevel level, LivingEntity caster) {
        near(level, caster.position(), ParagonVfxPacket.hidden(2, caster.getId(), -1, caster.position(), new Vec3(0, 1, 0)));
    }

    public static void hiddenFunnel(ServerLevel level, LivingEntity caster) {
        Vec3 vortex = caster.position().add(0, 1.4, 0).add(Vec3.directionFromRotation(0f, caster.getYRot()).scale(5.0));
        near(level, caster.position(), ParagonVfxPacket.hidden(3, caster.getId(), -1, vortex, new Vec3(0, 1, 0)));
    }

    public static void zone(ServerLevel level, int kind, Vec3 center, float yaw) {
        near(level, center, ParagonVfxPacket.at(kind, center, yaw));
    }

    public static void enhanceReality(ServerLevel level, LivingEntity caster) {
        Vec3 from = caster.position().add(0, 0.1, 0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(0, -10.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 center = hit.getType() == HitResult.Type.MISS ? caster.position().add(0, -10, 0) : hit.getLocation();
        near(level, center, ParagonVfxPacket.at(ParagonVfxPacket.ENHANCE_R, center, caster.getYRot()));
    }

    public static void point(ServerLevel level, int kind, Vec3 point, float yaw) {
        near(level, point, ParagonVfxPacket.point(kind, point, new Vec3(0, 1, 0), yaw));
    }

    public static void fortress(ServerLevel level, Vec3 position, float yaw) {
        near(level, position, ParagonVfxPacket.at(ParagonVfxPacket.FORTRESS, position, yaw));
    }

    public static void targeted(ServerLevel level, int kind, LivingEntity caster, LivingEntity target) {
        near(level, target.position(), ParagonVfxPacket.target(kind, caster.getId(), target.getId()));
    }

    public static void self(int kind, LivingEntity entity) {
        around(entity, ParagonVfxPacket.entity(kind, entity.getId()));
    }

    public static void hologram(ServerPlayer player, ItemStack stack) {
        PacketDistributor.sendToPlayer(player, new ItemHologramPacket(stack.copyWithCount(1)));
    }
}
