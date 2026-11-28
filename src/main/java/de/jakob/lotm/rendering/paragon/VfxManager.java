package de.jakob.lotm.rendering.paragon;

import de.jakob.lotm.LOTMCraft;
import java.util.ArrayList;
import java.util.List;

import de.jakob.lotm.gui.custom.environment_controller.ControllerScreen;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** The list of active effects on the client. */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class VfxManager {
    private static final List<VfxEffects.Effect> ACTIVE = new ArrayList<>();

    public static void spawn(ParagonVfxPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        VfxEffects.Effect effect = null;
        switch (p.kind()) {
            case ParagonVfxPacket.BLESSING_STAR -> effect = new VfxEffects.BlessingStar(now, p.entityId());
            case ParagonVfxPacket.STAR_CURSE -> {
                Entity caster = mc.level.getEntity(p.entityId());
                if (caster != null) {
                    Vec3 from = caster.position().add(0, caster.getBbHeight() * 0.7, 0);
                    effect = new VfxEffects.StarCurse(now, from, p.targetId());
                }
            }
            case ParagonVfxPacket.SOLAR_STORM -> effect = new VfxEffects.SolarStorm(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.GOLEM -> effect = new VfxEffects.Golem(now, new Vec3(p.x(), p.y(), p.z()), p.yaw());
            case ParagonVfxPacket.ABSORB -> effect = new VfxEffects.AbsorbBeam(now, new Vec3(p.x(), p.y(), p.z()),
                    new Vec3(p.x2(), p.y2(), p.z2()));
            case ParagonVfxPacket.CRYSTAL_LIFE -> effect = new VfxEffects.CrystalDome(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.ABSORB_LIFE -> effect = new VfxEffects.AbsorbLife(now, p.ids());
            case ParagonVfxPacket.CORRUPT_TOME -> effect = new VfxMagic.CorruptTome(now, p.entityId());
            case ParagonVfxPacket.CONTROLLER -> mc.setScreen(new ControllerScreen());
            case ParagonVfxPacket.HIDDEN_INFO -> effect = new VfxMagic.HiddenInfo(now, p.mode(), p.entityId(), p.targetId(),
                    new Vec3(p.x(), p.y(), p.z()), new Vec3(p.x2(), p.y2(), p.z2()));
            case ParagonVfxPacket.NGRAV -> effect = new VfxMagic.Ngrav(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.INGRAV -> effect = new VfxMagic.Ingrav(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.DISTORT_LAW -> effect = new VfxMagic.DistortLaw(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.ENHANCE_R -> effect = new VfxMagic.EnhanceR(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.DISTORT_E -> effect = new VfxMagic.DistortE(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.FALL -> effect = new VfxMore.Fall(now, new Vec3(p.x(), p.y(), p.z()), new Vec3(p.x2(), p.y2(), p.z2()));
            case ParagonVfxPacket.TRANSPORT -> effect = new VfxMore.Transport(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.FORTRESS -> effect = new VfxMore.Fortress(now, new Vec3(p.x(), p.y(), p.z()), p.yaw());
            case ParagonVfxPacket.SEAL -> effect = new VfxMore.Seal(now, p.targetId());
            case ParagonVfxPacket.LEARNING -> effect = new VfxMore.Learning(now, p.entityId());
            case ParagonVfxPacket.MAZE -> effect = new VfxMore.Maze(now, p.targetId());
            case ParagonVfxPacket.INT -> effect = new VfxMore.Intellect(now, p.entityId());
            case ParagonVfxPacket.DIST_INF -> effect = new VfxMore.DistInf(now, new Vec3(p.x(), p.y(), p.z()));
            case ParagonVfxPacket.COR_KNOW -> effect = new VfxMore.CorKnow(now, p.targetId(), new Vec3(p.x(), p.y(), p.z()));
            default -> { }
        }
        if (effect != null) {
            ACTIVE.add(effect);
        }
    }

    static List<VfxEffects.Effect> all() {
        return ACTIVE;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        for (VfxEffects.Effect f : ACTIVE) {
            f.dispose(mc);
        }
        ACTIVE.clear();
    }
}
