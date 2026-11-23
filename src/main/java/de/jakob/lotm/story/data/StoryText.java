package de.jakob.lotm.story.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import de.jakob.lotm.story.engine.StoryContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class StoryText {

    public static final StoryText EMPTY = new StoryText(new JsonPrimitive(""));
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{var:([A-Za-z0-9_.\\-]+)}");

    private final JsonElement raw;
    private final boolean hasPlaceholders;
    private Component cached;

    private StoryText(JsonElement raw) {
        this.raw = raw;
        String s = raw.toString();
        this.hasPlaceholders = s.contains("{player}") || s.contains("{var:");
    }

    public static StoryText of(String literal) {
        return new StoryText(new JsonPrimitive(literal));
    }

    public static StoryText parse(@Nullable JsonElement el) {
        if (el == null || el.isJsonNull()) return EMPTY;
        return new StoryText(el);
    }

    public boolean isEmpty() {
        return this == EMPTY || (raw.isJsonPrimitive() && raw.getAsString().isEmpty());
    }

    public Component resolve() {
        if (cached == null) cached = toComponent(raw);
        return cached;
    }

    public Component resolve(@Nullable StoryContext ctx, @Nullable ServerPlayer viewer) {
        if (!hasPlaceholders) return resolve();
        if (raw.isJsonPrimitive()) {
            return toComponent(new JsonPrimitive(substitute(raw.getAsString(), ctx, viewer)));
        }
        String json = substitute(raw.toString(), ctx, viewer);
        try {
            return toComponent(JsonParser.parseString(json));
        } catch (Exception e) {
            return resolve();
        }
    }

    private static String substitute(String s, @Nullable StoryContext ctx, @Nullable ServerPlayer viewer) {
        if (viewer != null) s = s.replace("{player}", viewer.getGameProfile().getName());
        if (ctx != null && s.contains("{var:")) {
            Matcher m = VAR_PATTERN.matcher(s);
            StringBuilder sb = new StringBuilder();
            while (m.find()) {
                m.appendReplacement(sb, Matcher.quoteReplacement(ctx.progress().display(m.group(1))));
            }
            m.appendTail(sb);
            s = sb.toString();
        }
        return s;
    }

    private static Component toComponent(JsonElement el) {
        if (el.isJsonPrimitive()) {
            String s = el.getAsString();
            if (s.startsWith("#") && s.length() > 1 && !s.contains(" ")) {
                return Component.translatable(s.substring(1));
            }
            return Component.literal(s);
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, el)
                .result()
                .orElseGet(() -> Component.literal(el.toString()));
    }

    @Override
    public String toString() {
        return raw.toString();
    }
}
