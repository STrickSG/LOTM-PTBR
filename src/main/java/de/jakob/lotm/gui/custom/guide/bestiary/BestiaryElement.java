package de.jakob.lotm.gui.custom.guide.bestiary;

import com.google.gson.JsonObject;
import de.jakob.lotm.gui.custom.guide.GuideElement;
import de.jakob.lotm.gui.custom.guide.GuideElements;
import de.jakob.lotm.gui.custom.guide.GuideGraphics;
import de.jakob.lotm.gui.custom.guide.GuidePiece;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * {@code { "type": "bestiary", "entities": [...] }}: an index of the listed mobs followed by one page per mob with its
 * model, base stats, where it lives and a description. What it drops is only shown once the player has slain one.
 * Text keys per mob (all optional): {@code guide.lotmcraft.entity.<path>} (description),
 * {@code guide.lotmcraft.bestiary.habitat.<path>} and {@code guide.lotmcraft.bestiary.subtitle.<path>}.
 */
public class BestiaryElement implements GuideElement {
    private static final String K = "guide.lotmcraft.bestiary.";
    private static final int SLOT_STEP = GuideGraphics.SLOT + 3;
    private static final int MODEL_H = 70;
    private static final float SMALL = 0.7f, BODY = 0.75f;
    private static final int RED = 0xFF8E2A1E;

    private final List<EntityType<?>> types;

    public BestiaryElement(JsonObject json) {
        types = new ArrayList<>(GuideElements.entities(json.get("entities")));
        if (types.isEmpty()) throw new IllegalArgumentException("bestiary: no valid 'entities'");
        types.sort(Comparator.comparing(t -> t.getDescription().getString()));
    }

    private static String path(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    private static String anchor(EntityType<?> type) {
        return "bestiary:" + path(type);
    }

    @Override
    public List<GuidePiece> layout(Layout layout) {
        List<GuidePiece> pieces = new ArrayList<>();
        index(layout, pieces);
        for (EntityType<?> type : types) entry(layout, type, pieces);
        return pieces;
    }

    private void index(Layout layout, List<GuidePiece> pieces) {
        long slain = types.stream().filter(t -> ClientBestiary.kills(path(t)) > 0).count();
        pieces.add(piece(24, false, null, (gg, x, y, w) -> {
            gg.centered(Component.translatable(K + "index").withStyle(ChatFormatting.BOLD), x + w / 2f, y, 1f, GuideGraphics.INK);
            gg.centered(Component.translatable(K + "discovered", slain, types.size()), x + w / 2f, y + 12, SMALL, GuideGraphics.INK_SOFT);
        }));
        int colW = layout.width() / 2;
        for (int i = 0; i < types.size(); i += 2) {
            List<EntityType<?>> row = types.subList(i, Math.min(types.size(), i + 2));
            pieces.add(piece(9, false, null, (gg, x, y, w) -> {
                for (int c = 0; c < row.size(); c++) indexName(gg, row.get(c), x + c * colW, y, colW - 3);
            }));
        }
    }

    private static void indexName(GuideGraphics gg, EntityType<?> type, int x, int y, int w) {
        boolean known = ClientBestiary.kills(path(type)) > 0;
        boolean hov = gg.hovered(x - 1, y - 1, w + 2, 9);
        if (hov) gg.g.fill(x - 1, y - 1, x + w + 1, y + 8, 0x22A06020);
        gg.g.fill(x, y + 2, x + 3, y + 5, known ? GuideGraphics.GOLD : GuideGraphics.INK_FAINT);
        String name = type.getDescription().getString();
        int max = (int) ((w - 6) / SMALL);
        if (gg.font.width(name) > max) name = gg.font.plainSubstrByWidth(name, max - gg.font.width("…")) + "…";
        gg.text(Component.literal(name), x + 6, y + 1, SMALL, hov ? GuideGraphics.GOLD_DARK : known ? GuideGraphics.INK : GuideGraphics.INK_SOFT);
        gg.click(x - 1, y - 1, w + 2, 9, () -> gg.screen.goToAnchor(anchor(type)));
    }

    private static float displayFit(String id) {
        return switch (id) {
            case "thousand_eyed_evil" -> 0.4f;
            default -> 1f;
        };
    }

    private void entry(Layout layout, EntityType<?> type, List<GuidePiece> pieces) {
        String id = path(type);
        int width = layout.width();

        List<FormattedCharSequence> title = layout.font().split(type.getDescription().copy().withStyle(ChatFormatting.BOLD), (int) (width / 1.1f));
        Component subtitle = optional(K + "subtitle." + id);
        int titleH = title.size() * 11 + (subtitle != null ? 9 : 0) + 2;
        pieces.add(piece(titleH, true, anchor(type), (gg, x, y, w) -> {
            int ty = y;
            for (FormattedCharSequence line : title) {
                gg.centered(line, x + w / 2f, ty, 1.1f, GuideGraphics.INK);
                ty += 11;
            }
            if (subtitle != null) gg.centered(subtitle.copy().withStyle(ChatFormatting.ITALIC), x + w / 2f, ty, SMALL, GuideGraphics.INK_SOFT);
        }));

        pieces.add(piece(MODEL_H, false, null, (gg, x, y, w) -> {
            int cx = x + w / 2;
            gg.circle(cx, y + MODEL_H - 6, (int) (MODEL_H * 1.3f), true);
            LivingEntity entity = GuideGraphics.entity(type);
            if (entity != null) gg.entity(entity, cx - MODEL_H / 2, y + 2, MODEL_H, MODEL_H - 8, gg.time * 30f, displayFit(id));
        }));

        List<Component> stats = stats(type, ClientBestiary.kills(id));
        int statRows = (stats.size() + 1) / 2;
        pieces.add(piece(statRows * 9 + 2, false, null, (gg, x, y, w) -> {
            for (int i = 0; i < stats.size(); i++) {
                int col = i % 2, row = i / 2;
                gg.text(stats.get(i), x + col * (w / 2) + 2, y + row * 9, SMALL, GuideGraphics.INK_TEXT);
            }
        }));

        Component habitat = optional(K + "habitat." + id);
        if (habitat != null) {
            MutableComponent line = Component.translatable(K + "habitat").withStyle(ChatFormatting.BOLD).append(Component.literal(" ").withStyle(ChatFormatting.RESET)).append(habitat);
            textLines(layout, line, SMALL, GuideGraphics.INK_TEXT, 4, pieces);
        }

        Component description = optional("guide.lotmcraft.entity." + id);
        if (description != null) textLines(layout, description, BODY, GuideGraphics.INK_TEXT, 4, pieces);

        drops(layout, id, pieces);
    }

    private static List<Component> stats(EntityType<?> type, int kills) {
        List<Component> out = new ArrayList<>();
        AttributeSupplier supplier = supplier(type);
        if (supplier != null) {
            stat(out, supplier, Attributes.MAX_HEALTH, "health");
            stat(out, supplier, Attributes.ATTACK_DAMAGE, "attack");
            stat(out, supplier, Attributes.ARMOR, "armor");
        }
        out.add(label("slain").append(kills > 0 ? Component.literal(String.valueOf(kills)) : Component.translatable(K + "never").withStyle(ChatFormatting.ITALIC)));
        return out;
    }

    private static void stat(List<Component> out, AttributeSupplier supplier, Holder<Attribute> attribute, String key) {
        if (!supplier.hasAttribute(attribute)) return;
        double value = supplier.getBaseValue(attribute);
        if (value <= 0 && !"armor".equals(key)) return;
        String shown = value == Math.floor(value) ? String.valueOf((long) value) : String.format("%.1f", value);
        out.add(label(key).append(Component.literal(shown)));
    }

    private static MutableComponent label(String key) {
        return Component.translatable(K + key).withColor(RED).append(Component.literal(": ").withColor(RED));
    }

    @SuppressWarnings("unchecked")
    private static AttributeSupplier supplier(EntityType<?> type) {
        try {
            EntityType<? extends LivingEntity> living = (EntityType<? extends LivingEntity>) type;
            return DefaultAttributes.hasSupplier(living) ? DefaultAttributes.getSupplier(living) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static void drops(Layout layout, String id, List<GuidePiece> pieces) {
        pieces.add(piece(13, false, null, (gg, x, y, w) -> {
            gg.g.hLine(x, x + w - 1, y + 1, GuideGraphics.INK_FAINT);
            gg.text(Component.translatable(K + "drops").withStyle(ChatFormatting.BOLD), x, y + 4, BODY, GuideGraphics.INK);
        }));
        if (ClientBestiary.kills(id) <= 0) {
            textLines(layout, Component.translatable(K + "drops_unknown").withStyle(ChatFormatting.ITALIC), SMALL, GuideGraphics.INK_SOFT, 0, pieces);
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (String item : ClientBestiary.drops(id)) {
            ResourceLocation rl = ResourceLocation.tryParse(item);
            if (rl != null && BuiltInRegistries.ITEM.containsKey(rl)) items.add(new ItemStack(BuiltInRegistries.ITEM.get(rl)));
        }
        if (items.isEmpty()) {
            textLines(layout, Component.translatable(K + "drops_none").withStyle(ChatFormatting.ITALIC), SMALL, GuideGraphics.INK_SOFT, 0, pieces);
            return;
        }
        int perRow = Math.max(1, (layout.width() + 3) / SLOT_STEP);
        for (int start = 0; start < items.size(); start += perRow) {
            List<ItemStack> row = items.subList(start, Math.min(items.size(), start + perRow));
            pieces.add(piece(SLOT_STEP, false, null, (gg, x, y, w) -> {
                for (int i = 0; i < row.size(); i++) gg.slotItem(row.get(i), x + i * SLOT_STEP, y);
            }));
        }
    }

    private static void textLines(Layout layout, Component text, float scale, int color, int gapBefore, List<GuidePiece> pieces) {
        List<FormattedCharSequence> lines = layout.font().split(text, (int) (layout.width() / scale));
        int lineH = Math.round(10 * scale) + 1;
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int extra = i == 0 ? gapBefore : 0;
            pieces.add(piece(lineH + extra, false, null, (gg, x, y, w) -> gg.text(line, x, y + extra, scale, color)));
        }
    }

    private static Component optional(String key) {
        return I18n.exists(key) ? Component.translatable(key) : null;
    }

    private static GuidePiece piece(int height, boolean breakBefore, String anchor, GuidePiece.Renderer renderer) {
        return new GuidePiece() {
            @Override public int height() { return height; }
            @Override public void render(GuideGraphics gg, int x, int y, int width) { renderer.render(gg, x, y, width); }
            @Override public boolean breakBefore() { return breakBefore; }
            @Override public String anchor() { return anchor; }
        };
    }
}
