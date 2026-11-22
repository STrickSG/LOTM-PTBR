package de.jakob.lotm.story.client;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class StoryCutscene {

    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "story_cinematic");
    private static final Set<ResourceLocation> KEPT_LAYERS = Set.of(VanillaGuiLayers.TITLE, VanillaGuiLayers.OVERLAY_MESSAGE,
            VanillaGuiLayers.SUBTITLE_OVERLAY, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "story_atmosphere"), LAYER);

    private static boolean locked, hideHud, muteMusic, letterbox;
    private static boolean untilDialogue, sawDialogue, unlockAsked;
    private static int idleTicks;
    private static final int IDLE_END = 14;
    private static @Nullable CameraType previousCamera;
    private static @Nullable Vec3 walkTarget, lookTarget;
    private static float walkSpeed = 0.5f;
    private static float bars, barsO, fade, fadeO, fadeTarget, fadeStep = 0.05f;

    private StoryCutscene() {}

    public static void handle(StoryNetwork.Cutscene p) {
        int f = p.flags();
        if ((f & StoryNetwork.Cutscene.WALK) != 0) {
            walk(new Vec3(p.x(), p.y(), p.z()), p.speed());
        } else if ((f & StoryNetwork.Cutscene.STOP) != 0) {
            walk(null, 0);
        } else if ((f & (StoryNetwork.Cutscene.FADE_OUT | StoryNetwork.Cutscene.FADE_IN)) != 0) {
            fadeTarget = (f & StoryNetwork.Cutscene.FADE_OUT) != 0 ? 1f : 0f;
            fadeStep = 1f / Math.max(1f, p.speed() * 20f);
        } else if ((f & StoryNetwork.Cutscene.LOOK) != 0) {
            lookTarget = new Vec3(p.x(), p.y(), p.z());
        } else if ((f & StoryNetwork.Cutscene.LOOK_CLEAR) != 0) {
            lookTarget = null;
        } else {
            boolean lock = (f & StoryNetwork.Cutscene.LOCK) != 0;
            if (lock) {
                untilDialogue = (f & StoryNetwork.Cutscene.UNTIL_DIALOGUE) != 0;
                sawDialogue = unlockAsked = false;
                idleTicks = 0;
            } else if (locked && untilDialogue && StoryClient.dialogueActive()) {
                unlockAsked = true;
                return;
            }
            apply(lock, (f & StoryNetwork.Cutscene.HIDE_HUD) != 0, (f & StoryNetwork.Cutscene.MUTE) != 0,
                    (f & StoryNetwork.Cutscene.THIRD_PERSON) != 0, (f & StoryNetwork.Cutscene.LETTERBOX) != 0);
        }
    }

    public static void apply(boolean lock, boolean hud, boolean music, boolean thirdPerson, boolean bars) {
        Minecraft mc = Minecraft.getInstance();
        locked = lock;
        hideHud = lock && hud;
        muteMusic = lock && music;
        letterbox = lock && bars;
        if (muteMusic) mc.getMusicManager().stopPlaying();
        if (lock && thirdPerson && previousCamera == null) {
            previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (!lock) {
            untilDialogue = sawDialogue = unlockAsked = false;
            walkTarget = null;
            lookTarget = null;
            if (previousCamera != null) mc.options.setCameraType(previousCamera);
            previousCamera = null;
        }
    }

    public static void walk(@Nullable Vec3 target, float speed) {
        walkTarget = target;
        walkSpeed = Mth.clamp(speed, 0.1f, 1f);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER, StoryCutscene::render);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        barsO = bars;
        fadeO = fade;
        bars = Mth.approach(bars, letterbox ? 1f : 0f, 0.06f);
        fade = Mth.approach(fade, fadeTarget, fadeStep);
        if (locked && untilDialogue) {
            if (StoryClient.dialogueActive()) {
                sawDialogue = true;
                idleTicks = 0;
            } else if ((sawDialogue || unlockAsked) && ++idleTicks >= IDLE_END) {
                apply(false, false, false, false, false);
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(de.jakob.lotm.story.network.StoryNetwork.CutsceneEnded.INSTANCE);
            }
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || lookTarget == null || walkTarget != null) return;
        Vec3 eye = player.getEyePosition();
        double dx = lookTarget.x - eye.x, dy = lookTarget.y - eye.y, dz = lookTarget.z - eye.z;
        float wantYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        float wantPitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        player.setYRot(Mth.approachDegrees(player.getYRot(), wantYaw, 4f));
        player.setXRot(Mth.approach(player.getXRot(), wantPitch, 3f));
        player.setYHeadRot(player.getYRot());
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        float pt = delta.getGameTimeDeltaPartialTick(false);
        float b = Mth.lerp(pt, barsO, bars), f = Mth.lerp(pt, fadeO, fade);
        int w = g.guiWidth(), h = g.guiHeight();
        if (b > 0.001f) {
            int bh = (int) (h * 0.11f * ease(b));
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);
        }
        if (f > 0.001f) g.fill(0, 0, w, h, ((int) (Mth.clamp(f, 0f, 1f) * 255) << 24));
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (!locked) return;
        var input = event.getInput();
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        LocalPlayer player = Minecraft.getInstance().player;
        if (walkTarget == null || player == null) return;
        double dx = walkTarget.x - player.getX(), dz = walkTarget.z - player.getZ();
        if (dx * dx + dz * dz < 1.5) {
            walkTarget = null;
            return;
        }
        double len = Math.sqrt(dx * dx + dz * dz);
        double ux = dx / len, uz = dz / len;
        float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        float forward = (float) (-ux * Mth.sin(yawRad) + uz * Mth.cos(yawRad));
        float left = (float) (ux * Mth.cos(yawRad) + uz * Mth.sin(yawRad));
        input.forwardImpulse = forward * walkSpeed;
        input.leftImpulse = left * walkSpeed;
        input.up = forward > 0.3f;
        input.down = forward < -0.3f;
        input.left = left > 0.3f;
        input.right = left < -0.3f;
        player.setSprinting(false);
        input.jumping = player.horizontalCollision && player.onGround();
    }

    @SubscribeEvent
    public static void onTurn(CalculatePlayerTurnEvent event) {
        if (locked && lookTarget != null && walkTarget == null) event.setMouseSensitivity(-1d / 3d);
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!locked) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onLayer(RenderGuiLayerEvent.Pre event) {
        if (hideHud && !KEPT_LAYERS.contains(event.getName())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onMusic(SelectMusicEvent event) {
        if (muteMusic) event.setMusic(null);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        apply(false, false, false, false, false);
        fade = fadeO = fadeTarget = 0;
        bars = barsO = 0;
    }
}
