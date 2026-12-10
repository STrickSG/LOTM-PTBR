package de.jakob.lotm.util;

import net.minecraft.network.chat.Component;

import net.minecraft.locale.Language;

/**
 * Texts that are built as plain Strings (drawn on screens, measured with Font#width, stored in labels...).
 * Looks the key up in the active language and falls back to the English text, so it is safe on both sides:
 * on a dedicated server, where the mod's language files are not loaded, the English fallback is used.
 * Texts that end up in a Component use Component.translatableWithFallback instead, which is translated on the
 * client of whoever reads it.
 */
public final class LotmText {
    private LotmText() {}

    // English text -> key, for display data built once at class load (before any language is loaded)
    private static final java.util.Map<String, String> REGISTERED = new java.util.concurrent.ConcurrentHashMap<>();

    static {
        // Compass directions used as data (danger arrows, divination); translated where shown
        reg("lotmcraft.text.direction.north", "North");
        reg("lotmcraft.text.direction.north_east", "North-East");
        reg("lotmcraft.text.direction.east", "East");
        reg("lotmcraft.text.direction.south_east", "South-East");
        reg("lotmcraft.text.direction.south", "South");
        reg("lotmcraft.text.direction.south_west", "South-West");
        reg("lotmcraft.text.direction.west", "West");
        reg("lotmcraft.text.direction.north_west", "North-West");
        reg("lotmcraft.text.direction.below_above", "directly below/above");
        reg("lotmcraft.text.unknown_beyonder", "Unknown Beyonder");
        reg("lotmcraft.text.compass.n", "↑ N");
        reg("lotmcraft.text.compass.ne", "↗ NE");
        reg("lotmcraft.text.compass.e", "→ E");
        reg("lotmcraft.text.compass.se", "↘ SE");
        reg("lotmcraft.text.compass.s", "↓ S");
        reg("lotmcraft.text.compass.sw", "↙ SW");
        reg("lotmcraft.text.compass.w", "← W");
        reg("lotmcraft.text.compass.nw", "↖ NW");
    }

    /**
     * For static data (records, enum constants, lists built at class load): keeps the English text as the
     * stored value and remembers its key. Translate it where it is shown with {@link #tr(String)}; translating
     * here would freeze the text in whatever language was active when the class loaded (usually none yet).
     */
    public static String reg(String key, String english) {
        REGISTERED.put(english, key);
        return english;
    }

    /** Like {@link #tr} but as a Component, so it is translated on the client of whoever reads it. */
    public static net.minecraft.network.chat.MutableComponent trc(String english) {
        if (english == null) return net.minecraft.network.chat.Component.empty();
        String key = REGISTERED.get(english);
        return key == null ? net.minecraft.network.chat.Component.literal(english)
                : net.minecraft.network.chat.Component.translatableWithFallback(key, english);
    }

    /** Translation of a text stored with {@link #reg}; any other text is returned unchanged. */
    public static String tr(String english) {
        if (english == null) return null;
        String key = REGISTERED.get(english);
        return key == null ? english : t(key, english);
    }

    // ---- texts built as Strings on the server: the key travels inside the text and the client translates it
    private static final char MARK_START = '\u0001', MARK_KEY = '\u0002', MARK_ARG = '\u0004', MARK_END = '\u0003';

    /**
     * Server-safe version of {@link #f}: returns the key, the English text and the arguments packed into the
     * String. Show it with {@link #decode} (client, plain String) or {@link #comp} (a Component for chat).
     */
    public static String k(String key, String fallback, Object... args) {
        StringBuilder sb = new StringBuilder().append(MARK_START).append(key).append(MARK_KEY).append(fallback);
        for (Object a : args) sb.append(MARK_ARG).append(String.valueOf(a));
        return sb.append(MARK_END).toString();
    }

    private interface Segment { void accept(String text, String key, String fallback, java.util.List<String> args); }

    private static void walk(String s, Segment out) {
        int i = 0;
        while (i < s.length()) {
            int start = s.indexOf(MARK_START, i);
            if (start < 0) { out.accept(s.substring(i), null, null, null); return; }
            if (start > i) out.accept(s.substring(i, start), null, null, null);
            // packed texts can hold other packed texts as arguments: split only at depth 0
            int depth = 0, end = -1;
            java.util.List<Integer> cuts = new java.util.ArrayList<>();
            for (int j = start; j < s.length(); j++) {
                char c = s.charAt(j);
                if (c == MARK_START) depth++;
                else if (c == MARK_END && --depth == 0) { end = j; break; }
                else if (depth == 1 && (c == MARK_KEY || c == MARK_ARG)) cuts.add(j);
            }
            if (end < 0) { out.accept(s.substring(start + 1), null, null, null); return; }
            cuts.add(end);
            String key = s.substring(start + 1, cuts.get(0));
            java.util.List<String> parts = new java.util.ArrayList<>();
            for (int c = 0; c + 1 < cuts.size(); c++) parts.add(s.substring(cuts.get(c) + 1, cuts.get(c + 1)));
            if (parts.isEmpty()) parts.add("");
            out.accept(null, key, parts.get(0), parts.subList(1, parts.size()));
            i = end + 1;
        }
    }

    /** Client side: replaces the keys packed by {@link #k} with the text in the active language. */
    public static String decode(String s) {
        if (s == null || s.indexOf(MARK_START) < 0) return s;
        StringBuilder sb = new StringBuilder();
        walk(s, (text, key, fallback, args) -> sb.append(text != null ? text : f(key, fallback, args.stream().map(LotmText::decode).toArray())));
        return sb.toString();
    }

    /**
     * Any side: turns a String with keys packed by {@link #k} into a Component that is translated on the client of
     * whoever reads it. Legacy formatting codes (§) keep working across the pieces.
     */
    public static net.minecraft.network.chat.MutableComponent comp(String s) {
        net.minecraft.network.chat.MutableComponent root = net.minecraft.network.chat.Component.empty();
        if (s == null) return root;
        StringBuilder seen = new StringBuilder();
        walk(s, (text, key, fallback, args) -> {
            net.minecraft.network.chat.Style style = styleAfter(seen);
            if (text != null) {
                root.append(net.minecraft.network.chat.Component.literal(text).withStyle(style));
                seen.append(text);
            } else {
                Object[] a = args.stream().map(x -> x.indexOf(MARK_START) < 0 ? (Object) x : comp(x)).toArray();
                String english;
                try { english = String.format(fallback, args.toArray()); } catch (java.util.IllegalFormatException e) { english = fallback; }
                root.append(net.minecraft.network.chat.Component.translatableWithFallback(key, fallback.replace("%d", "%s"), a).withStyle(style));
                seen.append(english);
            }
        });
        return root;
    }

    private static net.minecraft.network.chat.Style styleAfter(CharSequence text) {
        net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY;
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != '\u00a7') continue;
            net.minecraft.ChatFormatting f = net.minecraft.ChatFormatting.getByCode(text.charAt(++i));
            if (f == null) continue;
            style = f == net.minecraft.ChatFormatting.RESET ? net.minecraft.network.chat.Style.EMPTY
                    : f.isColor() ? net.minecraft.network.chat.Style.EMPTY.withColor(f) : style.applyFormat(f);
        }
        return style;
    }

    /** Translated text for {@code key}, or {@code fallback} when the key is unknown. */
    public static String t(String key, String fallback) {
        return Language.getInstance().getOrDefault(key, fallback);
    }

    /** Translated format for {@code key} (or {@code fallback}) filled with {@code args} like String.format. */
    public static String f(String key, String fallback, Object... args) {
        String format = t(key, fallback);
        try {
            return String.format(format, args);
        } catch (java.util.IllegalFormatException e) {
            return String.format(fallback, args);
        }
    }
}
