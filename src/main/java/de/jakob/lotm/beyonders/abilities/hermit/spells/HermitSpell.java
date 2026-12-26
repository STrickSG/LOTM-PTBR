package de.jakob.lotm.beyonders.abilities.hermit.spells;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.item.HermitItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public enum HermitSpell {
    // ---- Warlock (Sequence 7) ----
    HAND_OF_FORCE("hand_of_force", 7, true, 40, () -> HermitItems.IRON_BLACK_POWDER.get(), Sigil.VIOLET),
    WIND("wind", 7, true, 30, () -> HermitItems.TRANSLUCENT_POWDER.get(), Sigil.WHITE),
    FLAMES("flames", 7, true, 35, () -> HermitItems.SCARLET_POWDER.get(), Sigil.SCARLET),
    WEED_REMOVAL("weed_removal", 7, false, 25, () -> HermitItems.PEARL_POWDER.get(), Sigil.WHITE),
    INVISIBILITY("invisibility", 7, false, 60, () -> HermitItems.FLUORESCENT_POWDER.get(), Sigil.GREEN),
    SCENE_DEPICTION("scene_depiction", 7, false, 40, () -> HermitItems.MIRROR_POWDER.get(), Sigil.BLUE),
    SOUL_SUMMONING("soul_summoning", 7, false, 45, () -> HermitItems.SOUL_POWDER.get(), Sigil.VIOLET),
    // researched by prying into other domains
    PURIFICATION("purification", 7, false, 50, () -> HermitItems.SUNFLOWER_POWDER.get(), Sigil.GOLD, "sun", "justiciar"),
    LIGHTNING("lightning", 7, false, 60, () -> HermitItems.THUNDERWOOD_POWDER.get(), Sigil.BLUE, "tyrant", "red_priest"),
    PLANT_SNARE("plant_snare", 7, false, 45, () -> HermitItems.BRAMBLE_BUNDLE.get(), Sigil.GREEN, "mother"),
    SEA_WAVE("sea_wave", 7, false, 45, () -> HermitItems.LIGHT_BLUE_POWDER.get(), Sigil.BLUE, "tyrant"),
    // ---- Constellations Master gestures (Sequence 5) ----
    ILLUSORY_ROPES("illusory_ropes", 5, true, 70, null, Sigil.GOLD),
    BLOOD_RETRIEVAL("blood_retrieval", 5, true, 15, null, Sigil.SCARLET),
    MYOPIA("myopia", 5, true, 30, () -> Items.INK_SAC, Sigil.VIOLET),
    // ---- scroll only (Sequence 6) ----
    SECRET_VOICE("secret_voice", HermitSpell.NEVER, false, 60, () -> Items.AMETHYST_SHARD, Sigil.VIOLET),
    FREEZING("freezing", HermitSpell.NEVER, false, 70, () -> Items.PACKED_ICE, Sigil.BLUE),
    STORM("storm", HermitSpell.NEVER, false, 140, () -> HermitItems.THUNDERWOOD_POWDER.get(), Sigil.BLUE),
    NUMB("numb", HermitSpell.NEVER, false, 70, () -> Items.FERMENTED_SPIDER_EYE, Sigil.GREEN),
    BURNING("burning", HermitSpell.NEVER, false, 90, () -> HermitItems.SCARLET_POWDER.get(), Sigil.SCARLET),
    HASTE_WIND("haste_wind", HermitSpell.NEVER, false, 50, () -> HermitItems.TRANSLUCENT_POWDER.get(), Sigil.WHITE),
    HEALING("healing", HermitSpell.NEVER, false, 80, () -> Items.GLISTERING_MELON_SLICE, Sigil.GREEN),
    SUN("sun", HermitSpell.NEVER, false, 110, () -> HermitItems.SUNFLOWER_POWDER.get(), Sigil.GOLD);

    public static final int NEVER = -1;
    public static final int SCROLL_SEQ = 6;

    public enum Sigil {
        VIOLET, SCARLET, GOLD, BLUE, GREEN, WHITE;

        public String fx() {
            return "hermit_sigil_" + name().toLowerCase(Locale.ROOT);

        }
    }

    private final String id;
    private final int liveSeq;
    private final boolean gesture;
    private final float cost;
    private final Supplier<Item> material;
    private final Sigil sigil;
    private final String[] research;

    HermitSpell(String id, int liveSeq, boolean gesture, float cost, Supplier<Item> material, Sigil sigil, String... research) {
        this.id = id;
        this.liveSeq = liveSeq;
        this.gesture = gesture;
        this.cost = cost;
        this.material = material;
        this.sigil = sigil;
        this.research = research;
    }

    public String id() { return id; }
    public float cost() { return cost; }
    public Sigil sigil() { return sigil; }
    public String[] research() { return research; }
    public boolean scrollOnly() { return liveSeq == NEVER; }

    public String key() {
        return "ability.lotmcraft.hermit_spell." + id;
    }

    public Item material() {
        return material == null ? null : material.get();
    }

    public Item materialFor(int sequence, boolean writingScroll) {
        if (material == null) return null;
        if (!writingScroll && gesture && sequence <= 5) return null;
        return material.get();
    }

    public boolean researched(LivingEntity entity) {
        if (research.length == 0) return true;
        HermitComponent data = HermitUtil.data(entity);
        for (String pathway : research) {
            if (data.symbols(pathway) >= HermitUtil.SYMBOLS_NEEDED) return true;
        }
        return false;
    }

    public boolean castableLive(LivingEntity entity, int sequence) {
        return castableLiveIgnoringResearch(sequence) && researched(entity);
    }

    public boolean castableLiveIgnoringResearch(int sequence) {
        return liveSeq != NEVER && sequence <= liveSeq;
    }

    public boolean canWrite(LivingEntity entity, int sequence) {
        if (sequence > SCROLL_SEQ) return false;
        if (this == MYOPIA) return true;
        return liveSeq == NEVER || castableLive(entity, sequence);
    }

    public static List<HermitSpell> live(LivingEntity entity, int sequence) {
        List<HermitSpell> out = new ArrayList<>();
        for (HermitSpell spell : values()) if (spell.castableLive(entity, sequence)) out.add(spell);
        return out;
    }

    public static List<HermitSpell> writable(LivingEntity entity, int sequence) {
        List<HermitSpell> out = new ArrayList<>();
        for (HermitSpell spell : values()) if (spell.canWrite(entity, sequence)) out.add(spell);
        return out;
    }

    public static HermitSpell byId(String id) {
        for (HermitSpell spell : values()) if (spell.id.equals(id)) return spell;
        return null;
    }

    public static List<HermitSpell> researchedBy(String pathway) {
        List<HermitSpell> out = new ArrayList<>();
        for (HermitSpell spell : values()) {
            for (String p : spell.research) if (p.equals(pathway)) out.add(spell);
        }
        return out;
    }
}
