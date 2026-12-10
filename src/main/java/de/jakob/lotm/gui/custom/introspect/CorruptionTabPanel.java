package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientCorruptionCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class CorruptionTabPanel {

    public static final int WIDTH = 140;
    public static final int HEIGHT = 240;

    private static final int ROW_H = 18;
    private static final int VISIBLE_ROWS = 3;
    private static final int SUMMARY_Y = 19;
    private static final int LIST_LABEL_Y = 55;
    private static final int LIST_Y = 66;
    private static final int DETAIL_RULE_Y = 123;
    private static final int DETAIL_Y = 127;
    private static final int EFFECTS_Y = 149;
    private static final int EFFECT_LINE_H = 10;
    private static final int EFFECT_GROUP_GAP = 3;

    private static final int TEXT_HEADING = 0xFFF4D58A;
    private static final int TEXT_BODY = 0xFFD8D0BC;
    private static final int TEXT_DIM = 0xFF8C8672;
    private static final int RED = 0xFFE05555;
    private static final int GREEN = 0xFF6FD67A;
    private static final int RULE = 0x66D9A94F;

    private static final CorruptionTier[] EFFECT_TIERS = {CorruptionTier.MINOR, CorruptionTier.NORMAL, CorruptionTier.MAJOR, CorruptionTier.COMPLETE};
    private static final ResourceLocation SPR_DRAWER = sprite("drawer");
    private static final ResourceLocation SPR_COUNTER = sprite("counter_plate");
    private record EffectLine(Component text, int color) {}
    private Component hoverTip;
    private int mouseXNow, mouseYNow;
    private int scroll = 0;
    private String selected = null;

    private static ResourceLocation sprite(String name) {return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/" + name);}
    private static List<Map.Entry<String, CorruptionTier>> entries() {
        List<Map.Entry<String, CorruptionTier>> list = new ArrayList<>(ClientCorruptionCache.getPermanent().entrySet());
        list.sort(Comparator
                .<Map.Entry<String, CorruptionTier>>comparingInt(e -> -e.getValue().level())
                .thenComparing(e -> CorruptionMeterRenderer.pathwayName(e.getKey())));
        return list;
    }
    private void normalize(List<Map.Entry<String, CorruptionTier>> entries) {
        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        if (selected == null || !ClientCorruptionCache.getPermanent().containsKey(selected)) {
            selected = entries.isEmpty() ? null : entries.get(0).getKey();
        }
    }
    //effect lines
    private static List<EffectLine> buildNegativeLines(String pathway, CorruptionTier current) {
        List<EffectLine> lines = new ArrayList<>();
        for (CorruptionTier tier : EFFECT_TIERS) lines.add(new EffectLine(effectText(tier, current, CorruptionEffectText.negative(pathway, tier)), RED));
        return lines;
    }
    private static List<EffectLine> buildBeneficialLines(String pathway, CorruptionTier current) {
        List<EffectLine> lines = new ArrayList<>();
        for (CorruptionTier tier : EFFECT_TIERS) lines.add(new EffectLine(effectText(tier, current, CorruptionEffectText.beneficial(pathway, tier)), GREEN));
        return lines;
    }
    private static Component effectText(CorruptionTier tier, CorruptionTier current, Component real) {
        boolean readable = current.level() >= tier.level();
        MutableComponent line = Component.literal(CorruptionMeterRenderer.tierLabel(tier) + ": ");
        if (readable) return line.append(real);
        return line.append(Component.translatableWithFallback("lotmcraft.msg.corruption_tab_panel.unknown_effect", "Unknown effect").withStyle(ChatFormatting.OBFUSCATED));
    }
    private static boolean matchesBeyonderMap(String pathway) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        if (pathway.equals(BeyonderData.getPathway(player, true))) return true;
        for (String entry : BeyonderData.getPathwayHistory(player)) if (pathway.equals(entry)) return true;
        return false;
    }
    //render
    public void render(GuiGraphics g, Font font, int px, int py, int accentRgb, int sequence, int mouseX, int mouseY) {
        List<Map.Entry<String, CorruptionTier>> entries = entries();
        normalize(entries);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DRAWER, px, py, WIDTH, HEIGHT);
        g.drawString(font, Component.translatableWithFallback("lotmcraft.msg.corruption_tab_panel.corruption", "Corruption").withStyle(ChatFormatting.BOLD), px + 5, py + 5, TEXT_HEADING, true);
        g.fill(px + 4, py + 14, px + WIDTH - 4, py + 15, RULE);
        int y = py + SUMMARY_Y;
        g.drawString(font, CorruptionMeterRenderer.deathThreshold(sequence), px + 5, y, 0xFFFFFFFF, false);
        y += font.lineHeight + 2;
        float penalty = ClientCorruptionCache.getAdvancementPenalty();
        if (penalty > 0.0001f) g.drawString(font, Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.advancement_s", "Advancement: -%s%%", String.valueOf(Math.round(penalty * 100))).withStyle(ChatFormatting.RED), px + 5, y, 0xFFFFFFFF, false);
        else g.drawString(font, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.corruption_tab_panel.advancement_zero", "Advancement: 0%"), px + 5, y, TEXT_DIM, false);
        y += font.lineHeight + 2;
        g.drawString(font, de.jakob.lotm.util.LotmText.f("lotmcraft.msg.corruption_tab_panel.meter", "Meter: %s%%", Math.round(ClientCorruptionCache.getMeterValue())), px + 5, y, 0xFFC9A0FF, false);
        g.fill(px + 4, py + LIST_LABEL_Y - 4, px + WIDTH - 4, py + LIST_LABEL_Y - 3, RULE);
        g.drawString(font, Component.translatableWithFallback("lotmcraft.msg.corruption_tab_panel.permanent_corruption", "Permanent corruption").withStyle(ChatFormatting.BOLD), px + 5, py + LIST_LABEL_Y, TEXT_HEADING, false);
        if (entries.isEmpty()) {
            Component none = Component.translatableWithFallback("lotmcraft.msg.corruption_tab_panel.no_permanent_corruption", "No permanent corruption").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            g.drawString(font, none, px + (WIDTH - font.width(none)) / 2, py + LIST_Y + 22, TEXT_DIM, false);
            return;
        }
        String beneficial = ClientCorruptionCache.getBeneficialPathway();
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scroll + i;
            if (idx >= entries.size()) break;
            Map.Entry<String, CorruptionTier> e = entries.get(idx);
            int ry = py + LIST_Y + i * ROW_H;
            boolean isSelected = e.getKey().equals(selected);
            boolean hovered = mouseX >= px + 4 && mouseX < px + WIDTH - 4 && mouseY >= ry && mouseY < ry + ROW_H - 2;
            RenderSystem.enableBlend();
            if (isSelected) RenderSystem.setShaderColor(((accentRgb >> 16) & 0xFF) / 255f, ((accentRgb >> 8) & 0xFF) / 255f, (accentRgb & 0xFF) / 255f, 1f);
            else if (hovered) RenderSystem.setShaderColor(1.2f, 1.2f, 1.2f, 1f);
            g.blitSprite(SPR_COUNTER, px + 4, ry, WIDTH - 8, ROW_H - 2);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            int textY = ry + (ROW_H - 2 - font.lineHeight) / 2 + 1;
            int nameX = px + 9;
            if (e.getKey().equals(beneficial)) {
                g.fill(px + 6, ry + 5, px + 9, ry + 8, 0xFFFFD470);   // gold marker: has beneficial effects
                nameX += 3;
            }
            String tierText = CorruptionMeterRenderer.tierLabel(e.getValue());
            int tierW = font.width(tierText);
            String name = font.plainSubstrByWidth(CorruptionMeterRenderer.pathwayName(e.getKey()), WIDTH - 24 - tierW - 4);
            g.drawString(font, name, nameX, textY, 0xFF000000 | CorruptionMeterRenderer.pathwayColor(e.getKey()), true);
            g.drawString(font, tierText, px + WIDTH - 8 - tierW, textY, CorruptionMeterRenderer.tierColor(e.getValue()), true);
        }
        if (entries.size() > VISIBLE_ROWS) {
            Component hint = Component.translatableWithFallback("lotmcraft.msg.corruption_tab_panel.scroll", "(Scroll)").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            g.drawString(font, hint, px + WIDTH - font.width(hint) - 5, py + LIST_LABEL_Y, TEXT_DIM, false);
        }
        hoverTip = null;
        mouseXNow = mouseX;
        mouseYNow = mouseY;
        renderDetail(g, font, px, py, beneficial);
        if (hoverTip != null) g.renderTooltip(font, hoverTip, mouseX, mouseY);
    }
    private void renderDetail(GuiGraphics g, Font font, int px, int py, String beneficial) {
        if (selected == null) return;
        CorruptionTier tier = ClientCorruptionCache.getTier(selected);
        g.fill(px + 4, py + DETAIL_RULE_Y, px + WIDTH - 4, py + DETAIL_RULE_Y + 1, RULE);
        g.drawString(font, Component.literal(CorruptionMeterRenderer.pathwayName(selected)).withStyle(ChatFormatting.BOLD), px + 5, py + DETAIL_Y, 0xFF000000 | CorruptionMeterRenderer.pathwayColor(selected), true);
        String share = String.format(Locale.ROOT, "%.1f%%", ClientCorruptionCache.getTemporary(selected));
        g.drawString(font, share, px + WIDTH - 5 - font.width(share), py + DETAIL_Y, 0xFFC9A0FF, false);
        g.drawString(font, de.jakob.lotm.util.LotmText.f("lotmcraft.msg.corruption_tab_panel.tier", "Tier: %s (-%s%%)", CorruptionMeterRenderer.tierLabel(tier), Math.round(tier.advancementPenalty() * 100)), px + 5, py + DETAIL_Y + 10, CorruptionMeterRenderer.tierColor(tier), false);
        int y = py + EFFECTS_Y;
        List<EffectLine> negatives = buildNegativeLines(selected, tier);
        for (int i = 0; i < negatives.size(); i++) {
            EffectLine line = negatives.get(i);
            g.drawString(font, line.text(), px + 6, y, line.color(), false);
            CorruptionTier lineTier = EFFECT_TIERS[i];
            if (tier.level() >= lineTier.level() && mouseXNow >= px + 6 && mouseXNow < px + WIDTH - 6 && mouseYNow >= y && mouseYNow < y + EFFECT_LINE_H) {
                String key = "lotm.corruption." + selected + "." + lineTier.name().toLowerCase(Locale.ROOT) + ".desc";
                if (I18n.exists(key)) hoverTip = Component.translatable(key);
            }
            y += EFFECT_LINE_H;
        }
        if (CorruptionEffectText.canGrantBeneficial(selected) && matchesBeyonderMap(selected)) {
            y += EFFECT_GROUP_GAP;
            boolean active = selected.equals(beneficial);
            String strength = de.jakob.lotm.util.LotmText.f("lotmcraft.msg.corruption_tab_panel.strength", "Ability strength: +%s%%", tier.level() * 5) + (active ? "" : de.jakob.lotm.util.LotmText.t("lotmcraft.msg.corruption_tab_panel.inactive", " (inactive)"));
            g.drawString(font, strength, px + 6, y, active ? GREEN : TEXT_DIM, false);
        }
    }
    //input
    public boolean mouseClicked(double mx, double my, int px, int py) {
        List<Map.Entry<String, CorruptionTier>> entries = entries();
        normalize(entries);
        if (mx < px + 4 || mx >= px + WIDTH - 4) return false;
        if (my < py + LIST_Y || my >= py + LIST_Y + VISIBLE_ROWS * ROW_H) return false;
        int idx = scroll + (int) ((my - (py + LIST_Y)) / ROW_H);
        if (idx < 0 || idx >= entries.size()) return false;
        selected = entries.get(idx).getKey();
        return true;
    }
    public boolean mouseScrolled(double mx, double my, int px, int py, double scrollY) {
        if (mx < px || mx > px + WIDTH || my < py || my > py + HEIGHT) return false;
        int maxScroll = Math.max(0, entries().size() - VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
        return true;
    }
}