package de.jakob.lotm.story.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public record StoryView(boolean enabled, Component storyTitle, Component chapterTitle, Component chapterDescription,
                        boolean finished, List<QuestView> active, List<QuestView> history, List<ChoiceView> choices,
                        List<AreaView> areas, List<WaypointView> waypoints, List<RoadView> roads) {

    public static final StoryView DISABLED = new StoryView(false, Component.empty(), Component.empty(), Component.empty(),
            false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());

    public static final int WAYPOINT_OBJECTIVE = 0, WAYPOINT_QUEST = 1, WAYPOINT_PLACE = 2;

    public record WaypointView(String id, String questId, Component name, Component quest, String dimension, double x, double y, double z, int kind) {}

    public record RoadView(String dimension, int[] xz) {}

    public record ParticleView(String type, int density, float spread, float fall) {}

    public record ExcludeView(double x, double z, float radius) {}

    public record AreaView(String dimension, double x, double y, double z, float radius, List<ParticleView> particles,
                           float fogStart, float fogEnd, int fogColor, String sound, int soundInterval, float soundVolume,
                           float soundPitch, List<ExcludeView> exclude, float darkness, int tint, float tintStrength,
                           float vignette, float fogColorStrength) {
        public boolean global() { return radius < 0; }
    }

    public static final int ACTIVE = 0, COMPLETED = 1, FAILED = 2;

    public record ObjectiveView(Component text, int progress, int target, boolean locked) {
        public boolean done() { return progress >= target; }
    }

    public record QuestView(String id, Component title, Component description, Component chapter, int status,
                            int secondsLeft, List<ObjectiveView> objectives) {}

    public record OptionView(int index, Component text, boolean available) {}

    public record ChoiceView(int token, Component speaker, List<Component> lines, List<OptionView> options) {}

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;

    public static final StreamCodec<RegistryFriendlyByteBuf, StoryView> STREAM_CODEC = StreamCodec.of(StoryView::write, StoryView::read);

    private static void write(RegistryFriendlyByteBuf buf, StoryView v) {
        buf.writeBoolean(v.enabled);
        if (!v.enabled) return;
        TEXT.encode(buf, v.storyTitle);
        TEXT.encode(buf, v.chapterTitle);
        TEXT.encode(buf, v.chapterDescription);
        buf.writeBoolean(v.finished);
        writeList(buf, v.active, StoryView::writeQuest);
        writeList(buf, v.history, StoryView::writeQuest);
        writeList(buf, v.choices, (b, c) -> {
            b.writeVarInt(c.token());
            TEXT.encode(b, c.speaker());
            writeList(b, c.lines(), TEXT::encode);
            writeList(b, c.options(), (b2, o) -> {
                b2.writeVarInt(o.index());
                TEXT.encode(b2, o.text());
                b2.writeBoolean(o.available());
            });
        });
        writeList(buf, v.areas, (b, a) -> {
            b.writeUtf(a.dimension());
            b.writeDouble(a.x());
            b.writeDouble(a.y());
            b.writeDouble(a.z());
            b.writeFloat(a.radius());
            writeList(b, a.particles(), (b2, p) -> {
                b2.writeUtf(p.type());
                b2.writeVarInt(p.density());
                b2.writeFloat(p.spread());
                b2.writeFloat(p.fall());
            });
            b.writeFloat(a.fogStart());
            b.writeFloat(a.fogEnd());
            b.writeInt(a.fogColor());
            b.writeUtf(a.sound());
            b.writeVarInt(a.soundInterval());
            b.writeFloat(a.soundVolume());
            b.writeFloat(a.soundPitch());
            writeList(b, a.exclude(), (b2, e) -> {
                b2.writeDouble(e.x());
                b2.writeDouble(e.z());
                b2.writeFloat(e.radius());
            });
            b.writeFloat(a.darkness());
            b.writeInt(a.tint());
            b.writeFloat(a.tintStrength());
            b.writeFloat(a.vignette());
            b.writeFloat(a.fogColorStrength());
        });
        writeList(buf, v.waypoints, (b, w) -> {
            b.writeUtf(w.id());
            b.writeUtf(w.questId());
            TEXT.encode(b, w.name());
            TEXT.encode(b, w.quest());
            b.writeUtf(w.dimension());
            b.writeDouble(w.x());
            b.writeDouble(w.y());
            b.writeDouble(w.z());
            b.writeVarInt(w.kind());
        });
        writeList(buf, v.roads, (b, r) -> {
            b.writeUtf(r.dimension());
            b.writeVarIntArray(r.xz());
        });
    }

    private static StoryView read(RegistryFriendlyByteBuf buf) {
        if (!buf.readBoolean()) return DISABLED;
        Component title = TEXT.decode(buf);
        Component chapter = TEXT.decode(buf);
        Component chapterDesc = TEXT.decode(buf);
        boolean finished = buf.readBoolean();
        List<QuestView> active = readList(buf, StoryView::readQuest);
        List<QuestView> history = readList(buf, StoryView::readQuest);
        List<ChoiceView> choices = readList(buf, b -> new ChoiceView(b.readVarInt(), TEXT.decode(b),
                readList(b, TEXT::decode),
                readList(b, b2 -> new OptionView(b2.readVarInt(), TEXT.decode(b2), b2.readBoolean()))));
        List<AreaView> areas = readList(buf, b -> new AreaView(b.readUtf(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(),
                readList(b, b2 -> new ParticleView(b2.readUtf(), b2.readVarInt(), b2.readFloat(), b2.readFloat())),
                b.readFloat(), b.readFloat(), b.readInt(), b.readUtf(), b.readVarInt(), b.readFloat(), b.readFloat(),
                readList(b, b2 -> new ExcludeView(b2.readDouble(), b2.readDouble(), b2.readFloat())),
                b.readFloat(), b.readInt(), b.readFloat(), b.readFloat(), b.readFloat()));
        List<WaypointView> waypoints = readList(buf, b -> new WaypointView(b.readUtf(), b.readUtf(), TEXT.decode(b), TEXT.decode(b), b.readUtf(),
                b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt()));
        List<RoadView> roads = readList(buf, b -> new RoadView(b.readUtf(), b.readVarIntArray()));
        return new StoryView(true, title, chapter, chapterDesc, finished, active, history, choices, areas, waypoints, roads);
    }

    private static void writeQuest(RegistryFriendlyByteBuf buf, QuestView q) {
        buf.writeUtf(q.id());
        TEXT.encode(buf, q.title());
        TEXT.encode(buf, q.description());
        TEXT.encode(buf, q.chapter());
        buf.writeVarInt(q.status());
        buf.writeVarInt(q.secondsLeft());
        writeList(buf, q.objectives(), (b, o) -> {
            TEXT.encode(b, o.text());
            b.writeVarInt(o.progress());
            b.writeVarInt(o.target());
            b.writeBoolean(o.locked());
        });
    }

    private static QuestView readQuest(RegistryFriendlyByteBuf buf) {
        return new QuestView(buf.readUtf(), TEXT.decode(buf), TEXT.decode(buf), TEXT.decode(buf), buf.readVarInt(),
                buf.readVarInt(), readList(buf, b -> new ObjectiveView(TEXT.decode(b), b.readVarInt(), b.readVarInt(), b.readBoolean())));
    }

    private static <T> void writeList(RegistryFriendlyByteBuf buf, List<T> list, BiConsumer<RegistryFriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        for (T t : list) writer.accept(buf, t);
    }

    private static <T> List<T> readList(RegistryFriendlyByteBuf buf, Function<RegistryFriendlyByteBuf, T> reader) {
        int n = buf.readVarInt();
        List<T> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(reader.apply(buf));
        return out;
    }
}
