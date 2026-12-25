package de.jakob.lotm.story.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.network.StoryHistory;
import de.jakob.lotm.story.network.StoryNetwork;
import de.jakob.lotm.story.network.StoryView;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class StoryClient {

    public static final KeyMapping JOURNAL_KEY = new KeyMapping("key.lotmcraft.story_journal", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.beyonders");
    public static final KeyMapping MAP_KEY = new KeyMapping("key.lotmcraft.story_map", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.beyonders");
    public static final KeyMapping LOG_KEY = new KeyMapping("key.lotmcraft.story_log", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.beyonders");

    private static StoryView view = StoryView.DISABLED;
    private static StoryHistory history = StoryHistory.EMPTY;
    private static int historyVersion;
    private static long historyRequestedAt;
    private static long syncedAt = 0;
    public static boolean hudVisible = true;
    private static final Deque<Runnable> queued = new ArrayDeque<>();
    private static final Deque<Toast> heldToasts = new ArrayDeque<>();
    private static int dialoguesReceived;
    private static int dialoguesReported;

    private StoryClient() {}

    public static StoryView view() {
        return view;
    }

    public static int secondsLeft(StoryView.QuestView quest) {
        if (quest.secondsLeft() < 0) return -1;
        return (int) Math.max(0, quest.secondsLeft() - (System.currentTimeMillis() - syncedAt) / 1000L);
    }

    /** The world is being prepared (null when it isn't): what the loading screen shows. */
    private static @Nullable StoryNetwork.Prepare prepare;

    public static @Nullable StoryNetwork.Prepare prepare() {
        return prepare;
    }

    public static void onPrepare(StoryNetwork.Prepare p) {
        prepare = p.active() ? p : null;
        Minecraft mc = Minecraft.getInstance();
        if (prepare != null && mc.screen == null && mc.player != null) mc.setScreen(new StoryPreparingScreen());
    }

    public static StoryHistory history() {
        return history;
    }

    public static int historyVersion() {
        return historyVersion;
    }

    public static void requestHistory() {
        long now = System.currentTimeMillis();
        if (now - historyRequestedAt < 300) return;
        historyRequestedAt = now;
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(StoryNetwork.RequestHistory.INSTANCE);
    }

    public static void onHistory(StoryHistory newHistory) {
        history = newHistory;
        historyVersion++;
    }

    public static @Nullable StoryView.ChoiceView choice(int token) {
        for (StoryView.ChoiceView c : view.choices()) if (c.token() == token) return c;
        return null;
    }

    public static void onSync(StoryView newView) {
        view = newView;
        syncedAt = System.currentTimeMillis();
    }

    public static boolean dialogueActive() {
        var screen = Minecraft.getInstance().screen;
        return screen instanceof StoryDialogueScreen || screen instanceof StoryDocumentScreen || !queued.isEmpty();
    }

    public static void onDialogue(Component speaker, List<Component> lines) {
        dialoguesReceived++;
        show(screen -> screen.addPages(speaker, lines));
    }

    public static void onShowDocument(StoryHistory.Document doc) {
        dialoguesReceived++;
        historyRequestedAt = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) mc.setScreen(new StoryDocumentScreen(doc, null));
        else queued.add(() -> Minecraft.getInstance().setScreen(new StoryDocumentScreen(doc, null)));
    }

    public static void onOpenChoice(int token) {
        dialoguesReceived++;
        show(screen -> screen.addChoice(token));
    }

    public static void onToast(int kind, Component title, Component subtitle) {
        Minecraft mc = Minecraft.getInstance();
        mc.getToasts().addToast(new StoryToast(kind, title));
        if (mc.player != null) {
            var sound = switch (kind) {
                case StoryNetwork.Toast.QUEST_COMPLETED -> SoundEvents.PLAYER_LEVELUP;
                case StoryNetwork.Toast.QUEST_FAILED -> SoundEvents.VILLAGER_NO;
                case StoryNetwork.Toast.STORY_END -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
                default -> SoundEvents.BOOK_PAGE_TURN;
            };
            mc.player.playSound(sound, 0.6f, 1.0f);
        }
    }

    private static void show(java.util.function.Consumer<StoryDialogueScreen> content) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof StoryDialogueScreen dialogue) {
            content.accept(dialogue);
        } else if (mc.screen == null) {
            StoryDialogueScreen dialogue = new StoryDialogueScreen();
            content.accept(dialogue);
            mc.setScreen(dialogue);
        } else {
            queued.add(() -> show(content));
        }
    }

    public static boolean openPendingChoice() {
        if (view.choices().isEmpty()) return false;
        int token = view.choices().get(0).token();
        StoryDialogueScreen dialogue = new StoryDialogueScreen();
        dialogue.addChoice(token);
        Minecraft.getInstance().setScreen(dialogue);
        return true;
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(JOURNAL_KEY);
        event.register(LOG_KEY);
        event.register(MAP_KEY);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SCOREBOARD_SIDEBAR,
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "story_tracker"), StoryHud::render);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "story_atmosphere"), StoryAmbience::renderOverlay);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (JOURNAL_KEY.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new StoryJournalScreen());
        }
        while (MAP_KEY.consumeClick()) {
            if (mc.screen == null && view.enabled()) mc.setScreen(new StoryMapScreen());
        }
        while (LOG_KEY.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new StoryJournalScreen(StoryJournalScreen.TAB_LOG));
        }
        // Open the loading screen as soon as nothing else is showing (vanilla's terrain loading screen goes first).
        if (prepare != null && mc.screen == null && mc.getOverlay() == null) mc.setScreen(new StoryPreparingScreen());
        while (!heldToasts.isEmpty() && !preparingCoversGame()) mc.getToasts().addToast(heldToasts.poll());
        if (mc.screen == null && !queued.isEmpty() && mc.getOverlay() == null) {
            queued.poll().run();
        }
        if (dialoguesReported != dialoguesReceived && !dialogueActive() && mc.getConnection() != null) {
            dialoguesReported = dialoguesReceived;
            mc.getConnection().send(new StoryNetwork.DialogueRead(dialoguesReceived));
        }
    }

    private static boolean preparingCoversGame() {
        return Minecraft.getInstance().screen instanceof StoryPreparingScreen screen && screen.coversGame();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        if (preparingCoversGame()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onToastAdded(ToastAddEvent event) {
        if (!preparingCoversGame()) return;
        heldToasts.add(event.getToast());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        view = StoryView.DISABLED;
        history = StoryHistory.EMPTY;
        prepare = null;
        historyVersion++;
        queued.clear();
        heldToasts.clear();
        dialoguesReceived = 0;
        dialoguesReported = 0;
    }
}
