package de.jakob.lotm.rendering.paragon;

/** Word sets for effects. */
final class VfxWords {
    private VfxWords() {}

    /** Words "in an incomprehensible language": lowercase letters are drawn in the Galactic font. */
    static final String[] RUNES = {
            "ankhor zhel", "vorneth ul", "nythra", "sorrak ae", "ia ia mor", "khazul", "omnoth", "velketha",
            "ithaqua", "zul grath", "ngai nor", "umbra sek", "thanatar", "oth ilem", "yog sothar", "mal khuun",
            "ezrahel", "xul tharn", "orrovak", "nul phem"};

    /** Information words and their colors (as in the information window: cyan, turquoise, green, purple). */
    static final String[] INFO = {
            "Beyonder", "Sequence", "Pathway", "True Body", "True name", "Spirituality",
            "Divinity", "Authority", "Origin", "Fate", "Soul", "Mystery"};
    static final int[] INFO_RGB = {
            0x55FFFF, 0x00AAAA, 0x00AAAA, 0x55FF55, 0xFF55FF, 0x55FFFF,
            0xFF55FF, 0x55FF55, 0x00AAAA, 0xFFFFFF, 0x55FFFF, 0xFF55FF};

    /** Words for the black-red mode. */
    static final String[] DARK = {
            "Corrupt", "Abyss", "Hunger", "Rot", "Whisper", "Madness", "Ruin", "Void", "Blasphemy",
            "Decay", "Hollow", "Silence", "Curse", "Doom", "Wither", "Nothing", "Despair", "Maw"};

    /** Words of the "law". */
    static final String[] LAW = {
            "LAW", "ORDER", "OBEY", "FORBIDDEN", "NULL", "VOID", "VERDICT", "CHAOS", "ERROR", "DENIED",
            "REWRITE", "PROHIBITED", "ABSOLUTE", "BROKEN", "JUDGMENT", "SILENCE", "RULE", "SEAL", "DECREE", "CONTRACT"};

    static final int[][] LAW_RGB = {
            {235, 235, 245}, {255, 215, 90}, {255, 70, 90}, {190, 120, 255}, {90, 230, 255}};

    static final String GLITCH = "#@%&$?!/|<>*+=~^";

    private static final String[] SYLLABLES = {
            "ka", "zu", "ne", "thal", "vor", "ish", "mo", "ra", "xe", "ul", "dra", "sho", "qi", "ben", "oth", "yl",
            "zar", "nu", "gor", "eth", "ia", "mur", "kha", "sel", "vi", "zho", "un", "tha", "ryx", "os", "phe", "dun"};

    /** A word of an invented language (lowercase letters - the alt font turns them into Galactic symbols). */
    static String pseudo(int seed) {
        StringBuilder sb = new StringBuilder();
        int parts = 1 + (int) (VfxGeo.rnd(seed * 3 + 1) * 2.4f);     // 1-2 words
        for (int w = 0; w < parts; w++) {
            if (w > 0) {
                sb.append(' ');
            }
            int syl = 2 + (int) (VfxGeo.rnd(seed * 5 + w * 11 + 2) * 2.5f); // 2-4 syllables
            for (int k = 0; k < syl; k++) {
                sb.append(SYLLABLES[(int) (VfxGeo.rnd(seed * 7 + w * 13 + k * 17 + 3) * SYLLABLES.length)]);
            }
        }
        return sb.toString();
    }

    /** A "broken" version of a word: some letters replaced by random ones (for interference). */
    static String scramble(String w, int seed) {
        char[] ch = w.toCharArray();
        for (int k = 0; k < ch.length; k++) {
            if (ch[k] != ' ' && VfxGeo.rnd(seed * 31 + k) < 0.55f) {
                ch[k] = (char) ('a' + (int) (VfxGeo.rnd(seed * 17 + k * 3) * 26));
            }
        }
        return new String(ch);
    }
}
