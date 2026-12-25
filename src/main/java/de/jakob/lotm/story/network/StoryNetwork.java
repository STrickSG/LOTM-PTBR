package de.jakob.lotm.story.network;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.client.StoryClient;
import de.jakob.lotm.story.engine.StoryManager;
import de.jakob.lotm.util.helper.AbilityUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryNetwork {

    private StoryNetwork() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, path);
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(LOTMCraft.MOD_ID).versioned("story-6");
        registrar.playToClient(Sync.TYPE, Sync.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onSync(p.view())));
        registrar.playToClient(Dialogue.TYPE, Dialogue.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onDialogue(p.speaker(), p.lines())));
        registrar.playToClient(OpenChoice.TYPE, OpenChoice.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onOpenChoice(p.token())));
        registrar.playToClient(Toast.TYPE, Toast.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onToast(p.kind(), p.title(), p.subtitle())));
        registrar.playToClient(Prepare.TYPE, Prepare.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onPrepare(p)));
        registrar.playToClient(History.TYPE, History.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onHistory(p.history())));
        registrar.playToClient(ShowDocument.TYPE, ShowDocument.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> StoryClient.onShowDocument(p.document())));
        registrar.playToClient(Cutscene.TYPE, Cutscene.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> de.jakob.lotm.story.client.StoryCutscene.handle(p)));
        registrar.playToServer(Choose.TYPE, Choose.STREAM_CODEC, Choose::handle);
        registrar.playToServer(RequestHistory.TYPE, RequestHistory.STREAM_CODEC, RequestHistory::handle);
        registrar.playToServer(DialogueRead.TYPE, DialogueRead.STREAM_CODEC, DialogueRead::handle);
        registrar.playToServer(RecoverItems.TYPE, RecoverItems.STREAM_CODEC, RecoverItems::handle);
        registrar.playToServer(CompleteQuest.TYPE, CompleteQuest.STREAM_CODEC, CompleteQuest::handle);
        registrar.playToServer(CutsceneEnded.TYPE, CutsceneEnded.STREAM_CODEC, CutsceneEnded::handle);
    }

    public record Sync(StoryView view) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("story_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> STREAM_CODEC =
                StoryView.STREAM_CODEC.map(Sync::new, Sync::view);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Dialogue(Component speaker, List<Component> lines) implements CustomPacketPayload {
        public static final Type<Dialogue> TYPE = new Type<>(id("story_dialogue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Dialogue> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.TRUSTED_STREAM_CODEC, Dialogue::speaker,
                ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(256)), Dialogue::lines,
                Dialogue::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenChoice(int token) implements CustomPacketPayload {
        public static final Type<OpenChoice> TYPE = new Type<>(id("story_open_choice"));
        public static final StreamCodec<ByteBuf, OpenChoice> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(OpenChoice::new, OpenChoice::token);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Toast(int kind, Component title, Component subtitle) implements CustomPacketPayload {
        public static final int QUEST_STARTED = 0, QUEST_COMPLETED = 1, QUEST_FAILED = 2, CHAPTER = 3, STORY_END = 4, INFO = 5,
                DOCUMENT = 6, KNOWLEDGE = 7;
        public static final Type<Toast> TYPE = new Type<>(id("story_toast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Toast> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Toast::kind,
                ComponentSerialization.TRUSTED_STREAM_CODEC, Toast::title,
                ComponentSerialization.TRUSTED_STREAM_CODEC, Toast::subtitle,
                Toast::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The world is being prepared: show (or update, or close) the loading screen. */
    public record Prepare(boolean active, float progress, Component title, Component stage, List<Component> tips)
            implements CustomPacketPayload {
        public static final Type<Prepare> TYPE = new Type<>(id("story_prepare"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Prepare> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Prepare::active,
                ByteBufCodecs.FLOAT, Prepare::progress,
                ComponentSerialization.TRUSTED_STREAM_CODEC, Prepare::title,
                ComponentSerialization.TRUSTED_STREAM_CODEC, Prepare::stage,
                ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(64)), Prepare::tips,
                Prepare::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record History(StoryHistory history) implements CustomPacketPayload {
        public static final Type<History> TYPE = new Type<>(id("story_history"));
        public static final StreamCodec<RegistryFriendlyByteBuf, History> STREAM_CODEC =
                StoryHistory.STREAM_CODEC.map(History::new, History::history);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Cutscene(int flags, double x, double y, double z, float speed) implements CustomPacketPayload {
        public static final int LOCK = 1, HIDE_HUD = 2, MUTE = 4, THIRD_PERSON = 8, WALK = 16, STOP = 32, LETTERBOX = 64,
                FADE_OUT = 128, FADE_IN = 256, LOOK = 512, LOOK_CLEAR = 1024,
                UNTIL_DIALOGUE = 2048;
        public static final Type<Cutscene> TYPE = new Type<>(id("story_cutscene"));
        public static final StreamCodec<ByteBuf, Cutscene> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cutscene::flags,
                ByteBufCodecs.DOUBLE, Cutscene::x,
                ByteBufCodecs.DOUBLE, Cutscene::y,
                ByteBufCodecs.DOUBLE, Cutscene::z,
                ByteBufCodecs.FLOAT, Cutscene::speed,
                Cutscene::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CutsceneEnded() implements CustomPacketPayload {
        public static final CutsceneEnded INSTANCE = new CutsceneEnded();
        public static final Type<CutsceneEnded> TYPE = new Type<>(id("story_cutscene_ended"));
        public static final StreamCodec<ByteBuf, CutsceneEnded> STREAM_CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(CutsceneEnded payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) de.jakob.lotm.story.engine.StoryCutsceneGuard.release(player);
            });
        }
    }

    public record RecoverItems() implements CustomPacketPayload {
        public static final RecoverItems INSTANCE = new RecoverItems();
        public static final Type<RecoverItems> TYPE = new Type<>(id("story_recover_items"));
        public static final StreamCodec<ByteBuf, RecoverItems> STREAM_CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(RecoverItems payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (!(context.player() instanceof ServerPlayer player)) return;
                if (!de.jakob.lotm.story.engine.StoryManager.isEnabled(player.server)) return;
                int n = de.jakob.lotm.story.engine.StoryItems.recover(player);
                AbilityUtil.sendActionBar(player, n > 0
                        ? Component.translatable("story.lotmcraft.journal.recovered", n).withStyle(net.minecraft.ChatFormatting.GOLD)
                        : Component.translatable("story.lotmcraft.journal.nothing_lost").withStyle(net.minecraft.ChatFormatting.GRAY));
                if (n > 0) player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.8f);
            });
        }
    }

    /** Creative-only debug shortcut from the journal: force-completes one of the player's active quests. */
    public record CompleteQuest(String quest) implements CustomPacketPayload {
        public static final Type<CompleteQuest> TYPE = new Type<>(id("story_complete_quest"));
        public static final StreamCodec<ByteBuf, CompleteQuest> STREAM_CODEC =
                ByteBufCodecs.STRING_UTF8.map(CompleteQuest::new, CompleteQuest::quest);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(CompleteQuest payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (!(context.player() instanceof ServerPlayer player) || !player.isCreative()) return;
                de.jakob.lotm.story.engine.StoryContext ctx = StoryManager.contextFor(player);
                if (ctx == null || ctx.story().quest(payload.quest()) == null || !ctx.progress().isActive(payload.quest())) return;
                StoryManager.completeQuest(ctx, payload.quest());
            });
        }
    }

    public record RequestHistory() implements CustomPacketPayload {
        public static final RequestHistory INSTANCE = new RequestHistory();
        public static final Type<RequestHistory> TYPE = new Type<>(id("story_request_history"));
        public static final StreamCodec<ByteBuf, RequestHistory> STREAM_CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(RequestHistory payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    player.connection.send(new History(de.jakob.lotm.story.engine.StoryLog.build(player)));
                }
            });
        }
    }

    public record ShowDocument(StoryHistory.Document document) implements CustomPacketPayload {
        public static final Type<ShowDocument> TYPE = new Type<>(id("story_show_document"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShowDocument> STREAM_CODEC =
                StoryHistory.DOCUMENT_CODEC.map(ShowDocument::new, ShowDocument::document);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record DialogueRead(int seen) implements CustomPacketPayload {
        public static final Type<DialogueRead> TYPE = new Type<>(id("story_dialogue_read"));
        public static final StreamCodec<ByteBuf, DialogueRead> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(DialogueRead::new, DialogueRead::seen);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(DialogueRead payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    de.jakob.lotm.story.engine.StoryDialogueGrace.dialogueRead(player, payload.seen());
                }
            });
        }
    }

    public record Choose(int token, int option) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(id("story_choose"));
        public static final StreamCodec<ByteBuf, Choose> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Choose::token,
                ByteBufCodecs.VAR_INT, Choose::option,
                Choose::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(Choose payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    StoryManager.answerChoice(player, payload.token(), payload.option());
                }
            });
        }
    }
}
