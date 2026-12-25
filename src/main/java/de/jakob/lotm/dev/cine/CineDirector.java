package de.jakob.lotm.dev.cine;

import com.google.gson.Gson;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.hermit.high.MysticalReenactmentAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.Reenactment;
import de.jakob.lotm.beyonders.abilities.hermit.high.Reenactments;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtCaster;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPresets;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.story.client.StoryClient;
import de.jakob.lotm.story.client.StoryCutscene;
import de.jakob.lotm.story.client.StoryDialogueScreen;
import de.jakob.lotm.story.network.StoryView;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import de.jakob.lotm.util.helper.AdvancementUtil;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;
import java.util.stream.Stream;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class CineDirector {
    public static final boolean ENABLED = Boolean.getBoolean("lotm.cine");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final String WORLD = "cine";

    private enum Phase {BOOT, IDLE, SETUP, SETTLE, RUN, COOLDOWN}

    private static volatile Phase phase = Phase.BOOT;
    private static boolean bootStarted;
    private static int ticker;

    private static volatile CineScene scene;
    private static volatile double[] origin;
    private static volatile boolean setupDone;
    private static volatile Throwable setupError;
    private static final Map<String, Entity> actors = new HashMap<>();

    private static int loadedChunks;
    private static int stableTicks;
    private static final int SWEEP = 8;
    private static int sweep;
    private static int meshedTicks;
    private static int sweepTicks;
    private static boolean sweeping;
    private static long stableSince;
    private static int held;
    private static int hopeless;
    private static int frame;
    private static int prerollFrames;
    private static int captureFrames;
    private static double fov = 70;
    private static CineEncoder encoder;
    private static ByteBuffer readback;
    private static final CineAudio AUDIO = new CineAudio();

    private static double[] mouseFrom = {0.5, 0.5};
    private static double[] mouseTo = {0.5, 0.5};
    private static double mouseStart;
    private static double mouseTicks;
    private static boolean mouseShown;

    private static volatile long fakeNanos;
    private static long fakeBase;
    private static long lastFrameReal;
    private static volatile boolean serverRunning;
    private static volatile int serverTick;
    private static volatile int serverTicksDone;

    private static Method cameraSetPosition;
    private static Field nextTickTime;
    private static final int CHOICE_TOKEN = 7001;
    private static Supplier<PlayerSkin> ownSkin;
    private static volatile long dialogueOpenedAt = -1;
    private static long buttonsShownFake = -1;
    private static Field dialoguePageStart, dialogueOpened, dialogueButtonsShown, dialogueButtonsAt;
    private static Field mouseX, mouseY;
    private static final String[] POINTER = {
            "#",
            "##",
            "#o#",
            "#oo#",
            "#ooo#",
            "#oooo#",
            "#ooooo#",
            "#oooooo#",
            "#ooooooo#",
            "#oooooooo#",
            "#ooooooooo#",
            "#oooooo#####",
            "#ooo#oo#",
            "#oo##oo#",
            "#o#  #oo#",
            "##   #oo#",
            "      ##"
    };

    private CineDirector() {
    }


    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            tick(mc);
        } catch (Throwable t) {
            fail(mc, t);
        }
    }

    private static void tick(Minecraft mc) throws Exception {
        ticker++;
        switch (phase) {
            case BOOT -> {
                if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null) {
                    onWorldReady(mc);
                    phase = Phase.IDLE;
                } else if (!bootStarted && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                    bootStarted = true;
                    createWorld(mc);
                }
                return;
            }
            case IDLE -> {
                if (ticker % 10 == 0) pollQueue(mc);
            }
            case SETUP -> {
                if (!setupDone) break;
                if (setupError != null) throw new RuntimeException("staging failed", setupError);
                if (scene.scan != null) {
                    Files.writeString(statusFile(mc, scene), "ok scan");
                    log("scanned " + scene.name);
                    phase = Phase.IDLE;
                    break;
                }
                ticker = 0;
                stableTicks = 0;
                loadedChunks = -1;
                sweeping = false;
                hopeless = 0;
                held = 0;
                sweepTicks = 0;
                meshedTicks = 0;
                sweep = 0;
                phase = Phase.SETTLE;
            }
            case SETTLE -> {
                applyWindow(mc);
                int radius = mc.options.getEffectiveRenderDistance() - 1;
                int wanted = 0, loaded = 0;
                ChunkPos middle = mc.player.chunkPosition();
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + z * z > radius * radius) continue;
                        wanted++;
                        if (mc.level.getChunkSource().hasChunk(middle.x + x, middle.z + z)) loaded++;
                    }
                }
                if (loaded != loadedChunks) {
                    loadedChunks = loaded;
                    stableTicks = 0;
                    stableSince = System.nanoTime();
                } else {
                    stableTicks++;
                }
                boolean built = loaded >= 0.97 * wanted && stableTicks >= 40 && System.nanoTime() - stableSince > 2_500_000_000L;
                if (ticker >= scene.settle && (built || sweep > 0 || ticker >= scene.settle + 2000)) {
                    if (!sweeping) log("terrain: " + loaded + " of " + wanted + " chunks loaded" + (built ? "" : ", gave up waiting for more"));
                    sweeping = true;
                    // sweep the camera path so every section it will see gets meshed before the take
                    if (meshedTicks >= 15 || sweepTicks > 900) {
                        sweepTicks = 0;
                        meshedTicks = 0;
                        if (sweep++ >= (scene.camera.keys.size() > 1 ? SWEEP : 0)) startRun(mc);
                    }
                }
            }
            case COOLDOWN -> {
                if (ticker >= scene.cooldown) finish(mc);
            }
            default -> {
            }
        }

        mc.options.hideGui = scene == null || !scene.gui;
        mc.getToasts().clear(); // advancement / recipe toasts are not part of any shot
        if (mc.screen != null && (scene == null || !scene.screens || phase == Phase.IDLE)) mc.setScreen(null);
        if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
    }

    private static void createWorld(Minecraft mc) throws IOException {
        Path save = mc.gameDirectory.toPath().resolve("saves").resolve(WORLD);
        if (Files.exists(save)) {
            try (Stream<Path> walk = Files.walk(save)) {
                walk.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }

        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT);
        long seed = Long.getLong("lotm.cine.seed", 20261110L);
        log("creating world, seed " + seed);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(seed, true, false), WorldPresets::createNormalWorldDimensions, mc.screen);
    }

    private static void onWorldReady(Minecraft mc) throws Exception {
        cameraSetPosition = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
        cameraSetPosition.setAccessible(true);
        nextTickTime = MinecraftServer.class.getDeclaredField("nextTickTimeNanos");
        nextTickTime.setAccessible(true);

        mc.options.hideGui = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.bobView().set(false);
        mc.options.enableVsync().set(false);
        mc.options.framerateLimit().set(260);
        mc.getWindow().updateVsync(false);
        AUDIO.install(mc);

        Path root = root(mc);
        Files.createDirectories(root.resolve("queue"));
        Files.createDirectories(root.resolve("done"));
        Files.createDirectories(root.resolve("out"));

        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (String rule : List.of("doMobSpawning false", "doDaylightCycle false", "doWeatherCycle false", "allowBeyonderSpawning false",
                    "doFireTick false", "mobGriefing false", "doTraderSpawning false", "doPatrolSpawning false", "doInsomnia false",
                    "spawnWithCharacteristic false", "applyNotActingPenalty false", "sendCommandFeedback false")) {
                command(server, player, "gamerule " + rule);
            }
        });
        log("world ready, waiting for scenes in " + root.resolve("queue"));
        Files.writeString(root.resolve("ready.txt"), "ready");
    }

    private static void pollQueue(Minecraft mc) throws IOException {
        Path queue = root(mc).resolve("queue");
        Path next;
        try (Stream<Path> files = Files.list(queue)) {
            next = files.filter(p -> p.toString().endsWith(".json")).sorted().findFirst().orElse(null);
        }
        if (next == null) return;

        String json = Files.readString(next);
        Files.move(next, root(mc).resolve("done").resolve(next.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        CineScene parsed = GSON.fromJson(json, CineScene.class);
        if (parsed.name == null) parsed.name = next.getFileName().toString().replace(".json", "");
        if (parsed.quit) {
            log("quit requested");
            mc.stop();
            return;
        }
        Files.deleteIfExists(statusFile(mc, parsed));

        applySkin(mc, parsed.caster.skin);
        if (parsed.shaders != null) applyShaders(parsed.shaders);
        scene = parsed;
        origin = null;
        setupDone = false;
        setupError = null;
        mouseShown = false;
        mc.getSoundManager().stop();
        phase = Phase.SETUP;
        log("staging " + parsed.name);

        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            try {
                if (parsed.scan != null) scan(server, parsed, root(mc).resolve("out").resolve(parsed.name + ".csv"));
                else stage(server, parsed);
            } catch (Throwable t) {
                setupError = t;
            } finally {
                setupDone = true;
            }
        });
    }

    private static void startRun(Minecraft mc) throws IOException {
        CineScene s = scene;
        applyWindow(mc);
        RenderTarget target = mc.getMainRenderTarget();
        if (target.width != s.width || target.height != s.height) {
            throw new IOException("render target is " + target.width + "x" + target.height + ", wanted " + s.width + "x" + s.height);
        }

        Path root = root(mc);
        String ffmpeg = System.getProperty("lotm.cine.ffmpeg", "ffmpeg");
        encoder = new CineEncoder(ffmpeg, s.width, s.height, s.fps, s.crf, s.preset, root.resolve("out").resolve(s.name + ".mp4").toFile(), root.resolve("out").resolve(s.name + ".ffmpeg.log").toFile());
        if (readback == null || readback.capacity() != s.width * s.height * 4) {
            if (readback != null) MemoryUtil.memFree(readback);
            readback = MemoryUtil.memAlloc(s.width * s.height * 4);
        }

        AUDIO.start(root.resolve("out").resolve(s.name + ".f32").toFile());
        frame = 0;
        prerollFrames = s.preroll * s.fps / 20;
        captureFrames = s.duration * s.fps / 20;
        serverTick = 0;
        fakeBase = Util.getNanos();
        fakeNanos = fakeBase;
        lastFrameReal = System.nanoTime();
        Util.timeSource = () -> fakeNanos;
        serverRunning = true;
        phase = Phase.RUN;
        log("rolling " + s.name + ": " + prerollFrames + " preroll + " + captureFrames + " frames");
    }

    @SubscribeEvent
    public static void onFrameEnd(RenderFrameEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        Phase current = phase;
        if (current != Phase.RUN && current != Phase.BOOT) {
            try {
                AUDIO.idle();
            } catch (IOException e) {
                fail(mc, e);
            }
        }
        if (current != Phase.RUN && current != Phase.SETTLE && current != Phase.COOLDOWN) return;

        try {
            if (current == Phase.SETTLE && sweeping) {
                sweepTicks++;
                meshedTicks = mc.levelRenderer.hasRenderedAllSections() ? meshedTicks + 1 : 0;
            }
            if (current == Phase.RUN) {
                syncDialogueClock(mc);
                // hold the clock for a few frames while chunk sections are still being meshed
                boolean meshed = mc.levelRenderer.hasRenderedAllSections();
                if (meshed || held++ >= (hopeless >= 12 ? 0 : frame < prerollFrames ? 6 : 1)) {
                    hopeless = meshed ? 0 : hopeless + 1;
                    held = 0;
                    if (frame >= prerollFrames) capture(mc);
                    AUDIO.frame(scene.fps, frame >= prerollFrames);
                    frame++;
                    if (frame >= prerollFrames + captureFrames) {
                        stopRun();
                    } else {
                        advanceClock(mc);
                    }
                }
            }
            double[] focus = scene.camera.focus != null ? scene.camera.focus : new double[]{0, 1, 0};
            cameraSetPosition.invoke(mc.gameRenderer.getMainCamera(), toWorld(focus));
        } catch (Throwable t) {
            fail(mc, t);
        }
    }

    private static void capture(Minecraft mc) throws IOException, InterruptedException {
        CineScene s = scene;
        RenderTarget target = mc.getMainRenderTarget();
        if (target.width != s.width || target.height != s.height) throw new IOException("window was resized during the take");

        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        readback.clear();
        GL11.glReadPixels(0, 0, s.width, s.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, readback);
        target.bindWrite(false);

        byte[] pixels = encoder.buffer();
        readback.get(0, pixels, 0, pixels.length);
        encoder.submit(pixels);
    }

    private static void advanceClock(Minecraft mc) throws IllegalAccessException {
        long frameNanos = 1_000_000_000L / scene.fps;
        long wait = lastFrameReal + frameNanos - System.nanoTime();
        if (wait > 0 && scene.throttle) LockSupport.parkNanos(wait);
        lastFrameReal = System.nanoTime();

        long now = fakeBase + frame * 1_000_000_000L / scene.fps;
        MinecraftServer server = mc.getSingleplayerServer();
        int done = serverTicksDone;
        fakeNanos = now;
        if (server != null && now - nextTickTime.getLong(server) >= 0) {
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (serverTicksDone == done && System.nanoTime() < deadline) LockSupport.parkNanos(200_000L);
        }
    }

    private static void stopRun() throws IOException, InterruptedException {
        serverRunning = false;
        releaseClock();
        AUDIO.stop();
        int exit = encoder.finish();
        encoder = null;
        if (exit != 0) throw new IOException("ffmpeg exited with " + exit);
        ticker = 0;
        phase = Phase.COOLDOWN;
    }

    private static void releaseClock() {
        long offset = fakeNanos - System.nanoTime();
        Util.timeSource = () -> System.nanoTime() + offset;
    }

    private static void finish(Minecraft mc) throws IOException {
        CineScene s = scene;
        double[] o = origin;
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> clearStage(server));
        clearTasks("de.jakob.lotm.util.scheduling.ClientScheduler");
        mc.setScreen(null);
        dialogueOpenedAt = -1;
        StoryCutscene.apply(false, false, false, false, false);
        StoryClient.onSync(StoryView.DISABLED);
        mc.particleEngine.setLevel(mc.level);
        Files.writeString(statusFile(mc, s), "ok origin=" + o[0] + "," + o[1] + "," + o[2] + " frames=" + captureFrames);
        log("finished " + s.name);
        phase = Phase.IDLE;
    }

    private static void fail(Minecraft mc, Throwable t) {
        LOGGER.error("[cine] take failed", t);
        if (serverRunning) {
            serverRunning = false;
            releaseClock();
        }
        if (encoder != null) {
            encoder.abort();
            encoder = null;
        }
        CineScene s = scene;
        try {
            AUDIO.stop();
            log("FAILED " + (s == null ? "?" : s.name) + ": " + t);
            if (s != null) Files.writeString(statusFile(mc, s), "error " + t + (t.getCause() != null ? " / " + t.getCause() : ""));
        } catch (IOException ignored) {
        }
        if (phase != Phase.BOOT) phase = Phase.IDLE;
    }


    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CineScene.Pose pose = currentPose();
        if (pose == null) return;
        Vec3 from = toWorld(new double[]{pose.x(), pose.y(), pose.z()});
        Vec3 to = toWorld(new double[]{pose.lx(), pose.ly(), pose.lz()});
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        float roll = pose.roll();

        float shake = scene.camera.shake;
        if (shake > 0) {
            double t = sceneTime();
            yaw += shake * (float) (Math.sin(t * 0.31) + 0.6 * Math.sin(t * 0.73 + 1.3));
            pitch += shake * (float) (Math.sin(t * 0.27 + 0.5) + 0.6 * Math.sin(t * 0.61 + 2.1));
            roll += shake * 0.4f * (float) Math.sin(t * 0.19 + 0.9);
        }
        event.setYaw(yaw);
        event.setPitch(pitch);
        event.setRoll(roll);
    }

    @SubscribeEvent
    public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
        CineScene s = scene;
        if (!ENABLED || s == null || s.hud == null || phase == Phase.IDLE) return;
        if (!s.hud.contains(event.getName().toString())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        CineScene.Pose pose = currentPose();
        if (pose == null) return;
        try {
            cameraSetPosition.invoke(event.getCamera(), toWorld(new double[]{pose.x(), pose.y(), pose.z()}));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        event.setFOV(pose.fov());
    }

    private static CineScene.Pose currentPose() {
        if (!ENABLED || scene == null || origin == null || cameraSetPosition == null) return null;
        Phase current = phase;
        if (current != Phase.RUN && current != Phase.SETTLE && current != Phase.COOLDOWN) return null;
        return scene.evalCamera(sceneTime());
    }

    private static double sceneTime() {
        return switch (phase) {
            case SETTLE -> scene.duration * (sweep % SWEEP) / (double) SWEEP;
            case RUN -> -scene.preroll + frame * 20.0 / scene.fps;
            case COOLDOWN -> scene.duration;
            default -> 0;
        };
    }

    private static void applyWindow(Minecraft mc) {
        Window window = mc.getWindow();
        boolean scale = mc.options.guiScale().get() != scene.guiScale;
        if (mc.options.renderDistance().get() != scene.renderDistance) mc.options.renderDistance().set(scene.renderDistance);
        if (scale) mc.options.guiScale().set(scene.guiScale);
        if (scale || window.getWidth() != scene.width || window.getHeight() != scene.height) {
            window.setWidth(scene.width);
            window.setHeight(scene.height);
            mc.resizeDisplay();
        }
        CameraType wanted = scene.caster.hidden ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK;
        if (mc.options.getCameraType() != wanted) mc.options.setCameraType(wanted);
    }


    @SubscribeEvent
    public static void onServerTickStart(ServerTickEvent.Pre event) {
        if (!ENABLED || !serverRunning) return;
        CineScene s = scene;
        int t = serverTick++ - s.preroll;
        for (CineScene.Event e : s.events) {
            if (e.t != t) continue;
            try {
                play(event.getServer(), s, e);
            } catch (Throwable error) {
                LOGGER.error("[cine] event at t={} failed", t, error);
                log("event at t=" + t + " failed: " + error);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTickEnd(ServerTickEvent.Post event) {
        if (ENABLED) serverTicksDone++;
    }

    private static ServerLevel level(MinecraftServer server, CineScene s) {
        if (s == null || s.world == null || s.world.dimension == null) return server.overworld();
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s.world.dimension)));
        if (level == null) throw new IllegalArgumentException("unknown dimension " + s.world.dimension);
        return level;
    }

    private static void stage(MinecraftServer server, CineScene s) throws Exception {
        ServerLevel level = level(server, s);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        clearStage(server);

        if (s.world.time != null) server.overworld().setDayTime(s.world.time); // other dimensions share the overworld's clock
        String weather = s.world.weather == null ? "clear" : s.world.weather;
        command(server, player, "weather " + weather);
        command(server, player, "gamerule allowAbilityGriefing " + s.world.griefing);

        double[] o = locate(level, player, s.world);
        log("origin " + o[0] + " " + o[1] + " " + o[2]);

        Vec3 at = place(level, o, s.world.heading, s.caster.pos, s.caster.snap);
        player.setGameMode(GameType.CREATIVE);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        String pathway = s.caster.pathway == null ? "none" : s.caster.pathway;
        BeyonderData.setBeyonder(player, pathway, s.caster.sequence, true, true, true, true);
        player.getAbilities().flying = s.caster.fly;
        player.onUpdateAbilities();
        player.teleportTo(level, at.x, at.y, at.z, s.caster.yaw + s.world.heading, s.caster.pitch);
        player.setYHeadRot(s.caster.yaw + s.world.heading);

        for (CineScene.Actor a : s.actors) {
            Entity entity;
            if (a.pathway != null) {
                String skin = a.skin != null ? a.skin : BeyonderNPCEntity.getRandomBeyonderSkin();
                entity = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, a.hostile, skin, a.pathway, a.sequence, false, false);
            } else {
                entity = EntityType.byString(a.type).orElseThrow(() -> new IllegalArgumentException("unknown entity " + a.type)).create(level);
            }
            if (entity == null) throw new IllegalArgumentException("could not create " + a.type);
            Vec3 p = place(level, o, s.world.heading, a.pos, a.snap);
            entity.moveTo(p.x, p.y, p.z, a.yaw + s.world.heading, 0);
            entity.setYHeadRot(a.yaw + s.world.heading);
            if (entity instanceof Mob mob) {
                mob.setNoAi(a.noai);
                mob.setPersistenceRequired();
                mob.yBodyRot = a.yaw + s.world.heading;
            }
            if (a.nbt != null) {
                CompoundTag tag = entity.saveWithoutId(new CompoundTag());
                tag.merge(TagParser.parseTag(a.nbt));
                entity.load(tag);
            }
            entity.setSilent(s.silent);
            level.addFreshEntity(entity);
            if (a.id != null) actors.put(a.id, entity);
        }

        origin = o;
    }

    private static void scan(MinecraftServer server, CineScene s, Path out) throws IOException {
        ServerLevel level = level(server, s);
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        StringBuilder csv = new StringBuilder("x,z,surface,floor,biome").append(System.lineSeparator());
        int cx = (int) s.scan.center[0], cz = (int) s.scan.center[1];
        for (int x = cx - s.scan.radius; x <= cx + s.scan.radius; x += s.scan.step) {
            for (int z = cz - s.scan.radius; z <= cz + s.scan.radius; z += s.scan.step) {
                int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random);
                int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                String biome = generator.getBiomeSource().getNoiseBiome(x >> 2, surface >> 2, z >> 2, random.sampler())
                        .unwrapKey().map(key -> key.location().toString()).orElse("?");
                csv.append(x).append(',').append(z).append(',').append(surface).append(',').append(floor).append(',').append(biome).append(System.lineSeparator());
            }
        }
        Files.writeString(out, csv);
    }

    private static void clearStage(MinecraftServer server) {
        List<Entity> stale = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity != null && !(entity instanceof Player)) stale.add(entity);
            }
        }
        stale.forEach(Entity::discard);
        actors.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            try {
                ToggleAbility.cleanUp(player.serverLevel(), player);
                player.getData(ModAttachments.TRANSFORMATION_COMPONENT).setTransformedAndSync(false, player);
            } catch (RuntimeException e) {
                LOGGER.warn("[cine] could not stop toggled abilities", e);
            }
        }
        clearTasks("de.jakob.lotm.util.scheduling.ServerScheduler");
    }

    private static void clearTasks(String scheduler) {
        try {
            Field tasks = Class.forName(scheduler).getDeclaredField("tasks");
            tasks.setAccessible(true);
            ((Map<?, ?>) tasks.get(null)).clear();
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[cine] could not clear {}", scheduler, e);
        }
    }

    private static double[] locate(ServerLevel level, ServerPlayer player, CineScene.World world) {
        if (world.origin != null) {
            double x = world.origin[0], z = world.origin[world.origin.length - 1];
            double y = world.origin.length == 3 ? world.origin[1] : ground(level, x, z, world);
            return new double[]{x, y, z};
        }

        BlockPos from = world.searchFrom != null ? BlockPos.containing(world.searchFrom[0], 80, world.searchFrom[1]) : player.blockPosition();
        if (world.structure != null) {
            Holder<Structure> holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(world.structure)));
            Pair<BlockPos, Holder<Structure>> hit = level.getChunkSource().getGenerator()
                    .findNearestMapStructure(level, HolderSet.direct(holder), from, 200, false);
            if (hit == null) throw new IllegalStateException("no " + world.structure + " within range");
            BlockPos p = hit.getFirst();
            StructureStart start = level.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(holder.value());
            if (start == null || !start.isValid()) throw new IllegalStateException("no valid start for " + world.structure + " at " + p);
            BoundingBox box = start.getBoundingBox();
            log("structure " + world.structure + " box " + box);
            return new double[]{box.getCenter().getX() + 0.5, box.minY(), box.getCenter().getZ() + 0.5};
        }
        BlockPos found = from;
        if (world.biome != null) {
            ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(world.biome));
            Pair<BlockPos, Holder<Biome>> result = level.findClosestBiome3d(holder -> holder.is(key), from, 6400, 32, 64);
            if (result == null) throw new IllegalStateException("no " + world.biome + " within range");
            found = result.getFirst();
        }

        double bestX = found.getX() + 0.5, bestZ = found.getZ() + 0.5;
        if (world.flat > 0) {
            double best = Double.MAX_VALUE;
            for (int dx = -world.flat; dx <= world.flat; dx += 8) {
                for (int dz = -world.flat; dz <= world.flat; dz += 8) {
                    double x = found.getX() + dx + 0.5, z = found.getZ() + dz + 0.5;
                    double sum = 0, sumSq = 0;
                    boolean wet = false;
                    for (int sx = -12; sx <= 12; sx += 6) {
                        for (int sz = -12; sz <= 12; sz += 6) {
                            double h = ground(level, x + sx, z + sz, world);
                            sum += h;
                            sumSq += h * h;
                            wet |= !level.getFluidState(BlockPos.containing(x + sx, h - 1, z + sz)).isEmpty();
                        }
                    }
                    double variance = sumSq / 25 - (sum / 25) * (sum / 25) + (wet ? 1000 : 0) + (dx * dx + dz * dz) * 1e-4;
                    if (variance < best) {
                        best = variance;
                        bestX = x;
                        bestZ = z;
                    }
                }
            }
        }
        return new double[]{bestX, ground(level, bestX, bestZ, world), bestZ};
    }

    private static double ground(ServerLevel level, double x, double z, CineScene.World world) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        level.getChunk(bx >> 4, bz >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
    }

    private static Vec3 place(ServerLevel level, double[] o, float heading, double[] local, boolean snap) {
        double[] w = toWorld(o, heading, local);
        if (snap) {
            int bx = (int) Math.floor(w[0]), bz = (int) Math.floor(w[2]);
            level.getChunk(bx >> 4, bz >> 4);
            w[1] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) + local[1];
        }
        return new Vec3(w[0], w[1], w[2]);
    }

    private static void play(MinecraftServer server, CineScene s, CineScene.Event e) {
        ServerLevel level = level(server, s);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        LivingEntity who = e.who == null ? player : (LivingEntity) actors.get(e.who);
        if (who == null) throw new IllegalArgumentException("unknown actor " + e.who);
        double[] o = origin;

        if (e.move != null) {
            Vec3 p = place(level, o, s.world.heading, e.move, e.snap);
            if (who == player) player.connection.teleport(p.x, p.y, p.z, player.getYRot(), player.getXRot());
            else who.moveTo(p.x, p.y, p.z, who.getYRot(), who.getXRot());
        }

        Float yaw = e.yaw == null ? null : e.yaw + s.world.heading;
        Float pitch = e.pitch;
        Vec3 aim = null;
        if (e.aimAt != null) {
            Entity target = actors.get(e.aimAt);
            if (target != null) aim = target.getEyePosition();
        } else if (e.aim != null) {
            double[] w = toWorld(o, s.world.heading, e.aim);
            aim = new Vec3(w[0], w[1], w[2]);
        }
        if (aim != null) {
            Vec3 d = aim.subtract(who.getEyePosition());
            yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        }
        if (yaw != null || pitch != null) {
            float y = yaw != null ? yaw : who.getYRot();
            float p = pitch != null ? pitch : who.getXRot();
            if (who == player) {
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), y, p);
            } else {
                who.setYRot(y);
                who.setXRot(p);
                who.yBodyRot = y;
            }
            who.setYHeadRot(y);
        }

        if (e.vel != null) {
            double[] v = toWorld(new double[]{0, 0, 0}, s.world.heading, e.vel);
            who.setDeltaMovement(v[0], v[1], v[2]);
            who.hurtMarked = true;
        }
        if (e.target != null && who instanceof Mob mob && actors.get(e.target) instanceof LivingEntity target) {
            mob.setTarget(target);
        }
        if (e.swing) who.swing(InteractionHand.MAIN_HAND, true);
        if (e.command != null) command(server, player, e.command, e.at == null ? null : place(level, o, s.world.heading, e.at, false));
        if (e.pressure != null) StrataAbility.setStacks(player, e.pressure);
        if (e.bar != null) {
            AbilityWheelHelper.setAbilities(player, new ArrayList<>(e.bar));
            AbilityWheelHelper.setSelectedAbility(player, 0);
            AbilityBarHelper.setAbilities(player, new ArrayList<>(e.bar));
        }
        if (e.advance != null) AdvancementUtil.advance(player, s.caster.pathway, e.advance);
        if (e.reenact != null) {
            Reenactment r = Reenactment.byId(e.reenact);
            if (r == null) throw new IllegalArgumentException("unknown reenactment " + e.reenact);
            if (!MysticalReenactmentAbility.castFree(level, player, r, null)) {
                Reenactments.cast(level, player, r, HermitHigh.reenactmentPower(player, r), null);
            }
        }
        if (e.art != null) {
            MysticArt art = Stream.concat(ArtPresets.pool().stream(), ArtPresets.prophet().stream())
                    .filter(a -> a.getName().equals(e.art))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("unknown mystic art " + e.art));
            ArtCaster.cast(level, player, art, 1, 1, false);
        }
        if (e.interact != null) {
            Entity target = actors.get(e.interact);
            if (target == null) throw new IllegalArgumentException("unknown actor " + e.interact);
            player.interactOn(target, InteractionHand.MAIN_HAND);
        }
        if (e.dialogue != null || e.letterbox != null || e.closeScreen || e.key != null || e.mouse != null || e.button != null
                || e.click || e.scroll != 0) {
            Minecraft.getInstance().execute(() -> playClient(e));
        }

        if (e.cast != null) {
            Ability ability = LOTMCraft.abilityHandler.getById(e.cast);
            if (ability == null) throw new IllegalArgumentException("unknown ability " + e.cast);
            who.getData(ModAttachments.COOLDOWN_COMPONENT).removeAllCooldowns();
            AbilityCooldownComponent.syncToClient(who);
            if (e.hold > 0) {
                int needed = ability.getHoldTime(who, e.sub);
                for (int k = 1; k <= e.hold; k++) {
                    int tick = k;
                    de.jakob.lotm.util.scheduling.ServerScheduler.scheduleDelayed(k - 1, () -> ability.onHolding(level, who, e.sub, tick, needed), level);
                }
                de.jakob.lotm.util.scheduling.ServerScheduler.scheduleDelayed(e.hold, () -> ability.onRelease(level, who, e.sub, e.hold, needed), level);
                return;
            }
            if (ability instanceof SelectableAbility selectable && e.sub >= 0) selectable.addSubAbilityOverride(who, e.sub);
            ability.useAbility(level, who, false, false, false, false);
        }
    }

    private static void applyShaders(boolean enabled) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object config = api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));
            boolean now = (boolean) config.getClass().getMethod("areShadersEnabled").invoke(config);
            if (now != enabled) {
                config.getClass().getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, enabled);
                log("shaders " + (enabled ? "on" : "off"));
            }
        } catch (ClassNotFoundException e) {
            log("shaders requested but Iris is not installed");
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[cine] could not switch shaders", e);
        }
    }

    /** null = the account's own skin. */
    @SuppressWarnings("unchecked")
    private static void applySkin(Minecraft mc, String texture) {
        try {
            PlayerInfo info = mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info == null) return;
            Field lookup = PlayerInfo.class.getDeclaredField("skinLookup");
            lookup.setAccessible(true);
            if (ownSkin == null) ownSkin = (Supplier<PlayerSkin>) lookup.get(info);
            if (texture == null) {
                lookup.set(info, ownSkin);
            } else {
                PlayerSkin skin = new PlayerSkin(ResourceLocation.parse(texture), null, null, null, PlayerSkin.Model.WIDE, true);
                lookup.set(info, (Supplier<PlayerSkin>) () -> skin);
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[cine] could not set the caster skin", e);
        }
    }

    private static void playClient(CineScene.Event e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.key != null) {
            for (KeyMapping mapping : mc.options.keyMappings) {
                if (mapping.getName().equals(e.key)) KeyMapping.click(mapping.getKey());
            }
        }
        if (e.button != null && mc.screen != null) {
            for (GuiEventListener child : mc.screen.children()) {
                if (child instanceof AbstractWidget w && w.visible && w.getMessage().getString().toLowerCase().contains(e.button.toLowerCase())) {
                    e.mouse = new double[]{(w.getX() + w.getWidth() * 0.6) / mc.getWindow().getGuiScaledWidth(),
                            (w.getY() + w.getHeight() * 0.55) / mc.getWindow().getGuiScaledHeight()};
                    break;
                }
            }
            if (e.mouse == null) log("no button \"" + e.button + "\" on " + mc.screen.getClass().getSimpleName());
        }
        if (e.mouse != null) {
            mouseFrom = mouseShown ? mousePosition() : e.mouse;
            mouseTo = e.mouse;
            mouseStart = sceneTime();
            mouseTicks = e.over;
            mouseShown = true;
        }
        if (mc.screen != null && (e.click || e.scroll != 0)) {
            double[] at = mousePosition();
            double x = at[0] * mc.getWindow().getGuiScaledWidth();
            double y = at[1] * mc.getWindow().getGuiScaledHeight();
            if (e.scroll != 0) mc.screen.mouseScrolled(x, y, 0, e.scroll);
            if (e.click) {
                Screen clicked = mc.screen;
                clicked.mouseClicked(x, y, 0);
                clicked.mouseReleased(x, y, 0);
            }
        }
        if (e.closeScreen) {
            mc.setScreen(null);
            dialogueOpenedAt = -1;
        }
        if (e.letterbox != null) StoryCutscene.apply(e.letterbox, true, false, false, e.letterbox);
        if (e.dialogue != null) {
            StoryDialogueScreen screen = new StoryDialogueScreen();
            Component speaker = Component.literal(e.dialogue.speaker);
            List<Component> lines = e.dialogue.lines.stream().<Component>map(Component::literal).toList();
            if (e.dialogue.options.isEmpty()) {
                screen.addPages(speaker, lines);
            } else {
                List<StoryView.OptionView> options = new ArrayList<>();
                for (int i = 0; i < e.dialogue.options.size(); i++) options.add(new StoryView.OptionView(i, Component.literal(e.dialogue.options.get(i)), true));
                StoryView.ChoiceView choice = new StoryView.ChoiceView(CHOICE_TOKEN, speaker, lines, options);
                StoryClient.onSync(new StoryView(true, Component.empty(), Component.empty(), Component.empty(), false,
                        List.of(), List.of(), List.of(choice), List.of(), List.of(), List.of()));
                screen.addChoice(CHOICE_TOKEN);
            }
            mc.setScreen(screen);
            dialogueOpenedAt = Util.getMillis();
            buttonsShownFake = -1;
        }
    }

    /**
     * The dialogue panel types its text by wall-clock time, but a take runs on the harness clock (slower or faster than
     * real time). Pin the panel's clock to the take so the typing speed in the footage is the one players see.
     */
    private static void syncDialogueClock(Minecraft mc) throws ReflectiveOperationException {
        if (dialogueOpenedAt < 0 || !(mc.screen instanceof StoryDialogueScreen screen)) return;
        if (dialoguePageStart == null) {
            dialoguePageStart = StoryDialogueScreen.class.getDeclaredField("pageStart");
            dialoguePageStart.setAccessible(true);
            dialogueOpened = StoryDialogueScreen.class.getDeclaredField("openedAt");
            dialogueOpened.setAccessible(true);
            dialogueButtonsShown = StoryDialogueScreen.class.getDeclaredField("buttonsShown");
            dialogueButtonsShown.setAccessible(true);
            dialogueButtonsAt = StoryDialogueScreen.class.getDeclaredField("buttonsShownAt");
            dialogueButtonsAt.setAccessible(true);
        }
        long real = System.currentTimeMillis(), fake = Util.getMillis();
        long start = real - (fake - dialogueOpenedAt);
        dialoguePageStart.setLong(screen, start);
        dialogueOpened.setLong(screen, start);
        if (dialogueButtonsShown.getBoolean(screen)) {
            if (buttonsShownFake < 0) buttonsShownFake = fake;
            dialogueButtonsAt.setLong(screen, real - (fake - buttonsShownFake));
        }
    }

    private static double[] mousePosition() {
        double u = mouseTicks <= 0 ? 1 : Math.max(0, Math.min(1, (sceneTime() - mouseStart) / mouseTicks));
        u = u * u * (3 - 2 * u);
        return new double[]{mouseFrom[0] + (mouseTo[0] - mouseFrom[0]) * u, mouseFrom[1] + (mouseTo[1] - mouseFrom[1]) * u};
    }

    /** Screens read the cursor from the mouse handler, so park it where the scripted pointer is. */
    @SubscribeEvent
    public static void onFrameStart(RenderFrameEvent.Pre event) {
        if (!ENABLED || phase != Phase.RUN || scene == null || !scene.screens) return;
        Minecraft mc = Minecraft.getInstance();
        double[] at = mouseShown ? mousePosition() : new double[]{0, 0};
        try {
            if (mouseX == null) {
                mouseX = MouseHandler.class.getDeclaredField("xpos");
                mouseY = MouseHandler.class.getDeclaredField("ypos");
                mouseX.setAccessible(true);
                mouseY.setAccessible(true);
            }
            mouseX.setDouble(mc.mouseHandler, at[0] * mc.getWindow().getScreenWidth());
            mouseY.setDouble(mc.mouseHandler, at[1] * mc.getWindow().getScreenHeight());
        } catch (ReflectiveOperationException e) {
            fail(mc, e);
        }
    }

    @SubscribeEvent
    public static void onScreenDrawn(ScreenEvent.Render.Post event) {
        if (!ENABLED || phase != Phase.RUN || !mouseShown) return;
        Minecraft mc = Minecraft.getInstance();
        double[] at = mousePosition();
        double scale = mc.getWindow().getGuiScale();
        GuiGraphics g = event.getGuiGraphics();
        g.flush();
        g.pose().pushPose();
        g.pose().translate(at[0] * mc.getWindow().getGuiScaledWidth(), at[1] * mc.getWindow().getGuiScaledHeight(), 900);
        g.pose().scale((float) (2 / scale), (float) (2 / scale), 1);
        for (int row = 0; row < POINTER.length; row++) {
            for (int col = 0; col < POINTER[row].length(); col++) {
                char c = POINTER[row].charAt(col);
                if (c == ' ') continue;
                g.fill(col, row, col + 1, row + 1, c == '#' ? 0xFF101010 : 0xFFFFFFFF);
            }
        }
        g.pose().popPose();
        g.flush();
    }

    private static void command(MinecraftServer server, ServerPlayer player, String command) {
        command(server, player, command, null);
    }

    private static void command(MinecraftServer server, ServerPlayer player, String command, Vec3 at) {
        CommandSourceStack source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(at == null ? source : source.withPosition(at), command);
    }


    private static Vec3 toWorld(double[] local) {
        double[] w = toWorld(origin, scene.world.heading, local);
        return new Vec3(w[0], w[1], w[2]);
    }

    private static double[] toWorld(double[] o, float heading, double[] local) {
        double rad = Math.toRadians(heading);
        double cos = Math.cos(rad), sin = Math.sin(rad);
        return new double[]{
                o[0] + local[0] * cos - local[2] * sin,
                o[1] + local[1],
                o[2] + local[0] * sin + local[2] * cos
        };
    }

    private static Path root(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve("cine");
    }

    private static Path statusFile(Minecraft mc, CineScene s) {
        return root(mc).resolve("done").resolve(s.name + ".txt");
    }

    private static void log(String message) {
        LOGGER.info("[cine] {}", message);
        try {
            Path file = root(Minecraft.getInstance()).resolve("log.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, message + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
