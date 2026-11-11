package de.jakob.lotm.entity.client.ability_entities.door_pathway.apprentice_door;

import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ApprenticeDoorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public final class ApprenticeDoorEffects {
    private static final DustParticleOptions BLUE_DUST = new DustParticleOptions(
            new Vector3f(140 / 255f, 205 / 255f, 255 / 255f),
            1
    );

    private ApprenticeDoorEffects() {
    }

    public static void tick(ApprenticeDoorEntity door) {
        UUID owner = door.getOwnerUUID();
        Player viewer = Minecraft.getInstance().player;
        if (owner != null && (viewer == null || !viewer.getUUID().equals(owner)))
            return;

        int total = door.getTotalDuration();
        if (total <= 0)
            return;

        int age = door.tickCount;
        float yawRad = door.getYRot() * Mth.DEG_TO_RAD;
        Vec3 normal = new Vec3(-Mth.sin(yawRad), 0, Mth.cos(yawRad));
        Vec3 across = new Vec3(Mth.cos(yawRad), 0, Mth.sin(yawRad));
        var level = door.level();
        var random = door.getRandom();

        if (age == 1) {
            for (int i = 0; i < 24; i++) {
                Vec3 p = point(door, across, normal, (random.nextDouble() - 0.5) * 1.1, random.nextDouble() * 2.1, 0.05);
                level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, normal.x * 0.04, 0.02, normal.z * 0.04);
            }
            for (int i = 0; i < 16; i++) {
                Vec3 p = point(door, across, normal, (random.nextDouble() - 0.5) * 1.1, random.nextDouble() * 2.1, 0.05);
                level.addParticle(BLUE_DUST, p.x, p.y, p.z, 0, 0.01, 0);
            }
        }

        boolean open = age > ApprenticeDoorRenderer.SWING_END && age < total - ApprenticeDoorRenderer.CLOSE_TICKS;
        if (open && random.nextFloat() < 0.5f) {
            Vec3 p = point(door, across, normal, (random.nextDouble() - 0.5) * 0.9, 0.1 + random.nextDouble() * 1.8, 0.1);
            level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, normal.x * 0.02, 0.01, normal.z * 0.02);
        }
        if (open && random.nextFloat() < 0.2f) {
            Vec3 p = point(door, across, normal, (random.nextDouble() - 0.5) * 0.9, random.nextDouble() * 0.2, 0.2);
            level.addParticle(BLUE_DUST, p.x, p.y, p.z, normal.x * 0.03, 0.02, normal.z * 0.03);
        }

        if (age == total - ApprenticeDoorRenderer.CLOSE_TICKS) {
            for (int i = 0; i < 14; i++) {
                Vec3 p = point(door, across, normal, (random.nextDouble() - 0.5) * 1.1, random.nextDouble() * 2.1, 0.05);
                level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0.03, 0);
            }
        }
    }

    private static Vec3 point(ApprenticeDoorEntity door, Vec3 across, Vec3 normal, double x, double y, double z) {
        return new Vec3(door.getX(), door.getY() + y, door.getZ()).add(across.scale(x)).add(normal.scale(z));
    }
}
