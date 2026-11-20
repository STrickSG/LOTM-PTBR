package de.jakob.lotm.story.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public record StoryHistory(List<Entry> log, List<Chapter> chapters, boolean finished) {

    public static final StoryHistory EMPTY = new StoryHistory(List.of(), List.of(), false);

    public record Entry(int kind, Component speaker, List<Component> lines, Component extra, String who) {}

    public record Item(int kind, Component text, Component detail) {
        public static final int COMPLETED = 0, FAILED = 1, ACTIVE = 2, DECISION = 3;
    }

    public record Chapter(Component title, Component description, boolean current, List<Item> items) {}

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;

    public static final StreamCodec<RegistryFriendlyByteBuf, StoryHistory> STREAM_CODEC = StreamCodec.of(StoryHistory::write, StoryHistory::read);

    private static void write(RegistryFriendlyByteBuf buf, StoryHistory h) {
        writeList(buf, h.log, (b, e) -> {
            b.writeVarInt(e.kind());
            TEXT.encode(b, e.speaker());
            writeList(b, e.lines(), TEXT::encode);
            TEXT.encode(b, e.extra());
            b.writeUtf(e.who());
        });
        writeList(buf, h.chapters, (b, c) -> {
            TEXT.encode(b, c.title());
            TEXT.encode(b, c.description());
            b.writeBoolean(c.current());
            writeList(b, c.items(), (b2, i) -> {
                b2.writeVarInt(i.kind());
                TEXT.encode(b2, i.text());
                TEXT.encode(b2, i.detail());
            });
        });
        buf.writeBoolean(h.finished);
    }

    private static StoryHistory read(RegistryFriendlyByteBuf buf) {
        List<Entry> log = readList(buf, b -> new Entry(b.readVarInt(), TEXT.decode(b), readList(b, TEXT::decode), TEXT.decode(b), b.readUtf()));
        List<Chapter> chapters = readList(buf, b -> new Chapter(TEXT.decode(b), TEXT.decode(b), b.readBoolean(),
                readList(b, b2 -> new Item(b2.readVarInt(), TEXT.decode(b2), TEXT.decode(b2)))));
        return new StoryHistory(log, chapters, buf.readBoolean());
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
