package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientCorruptionCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CorruptionMeterRenderer {

    public static final int SIZE = 32;
    private static final String LABEL = "Corruption";

    private static final ResourceLocation SPR_DIAL = sprite("dial");
    private static final ResourceLocation SPR_NEEDLE = sprite("needle");
    private static final ResourceLocation SPR_DIAL_GLASS = sprite("dial_glass");

    private CorruptionMeterRenderer() {}
    private static ResourceLocation sprite(String name) {return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/" + name);}
    //dial
    public static void render(GuiGraphics g, Font font, int x, int y, float value01, float t) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.78f, 0.5f, 1f, 1f);
        g.blitSprite(SPR_DIAL, x, y, SIZE, SIZE);

        float value = Mth.clamp(value01, 0f, 1f);
        float angle = -120f + 240f * value;
        if (value > 0.75f) angle += Mth.sin(t * 1.9f) * (1.5f + (value - 0.75f) * 10f);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + SIZE / 2f, y + SIZE / 2f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        g.blitSprite(SPR_NEEDLE, -SIZE / 2, -SIZE / 2, SIZE, SIZE);
        pose.popPose();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DIAL_GLASS, x, y, SIZE, SIZE);
        pose.pushPose();
        pose.translate(x + SIZE / 2f, y + SIZE, 0);
        pose.scale(0.5f, 0.5f, 1f);
        String label = de.jakob.lotm.util.LotmText.t("lotmcraft.msg.corruption_tab_panel.corruption", "Corruption"); g.drawString(font, label, -font.width(label) / 2, 0, 0xFFC9A0FF, false);
        pose.popPose();
    }

    public static boolean isHovered(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }
    //tooltip
    public static List<Component> tooltip(int sequence) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.corruption_meter_s", "Corruption Meter: %s%%", String.valueOf(Math.round(ClientCorruptionCache.getMeterValue()))).withStyle(ChatFormatting.BOLD).withColor(0xC9A0FF));
        Map<String, Float> temporary = ClientCorruptionCache.getTemporary();
        if (temporary.isEmpty()) lines.add(Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.no_active_corruption", "No active corruption").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        else temporary.entrySet().stream().sorted(Map.Entry.<String, Float>comparingByValue().reversed()).forEach(e -> lines.add(Component.literal(pathwayName(e.getKey()) + ": " + String.format(Locale.ROOT, "%.1f%%", e.getValue())).withColor(pathwayColor(e.getKey()))));
        lines.add(Component.literal(""));
        lines.add(deathThreshold(sequence));
        float penalty = ClientCorruptionCache.getAdvancementPenalty();
        if (penalty > 0.0001f) lines.add(Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.advancement_s", "Advancement: -%s%%", String.valueOf(Math.round(penalty * 100))).withStyle(ChatFormatting.RED));
        return lines;
    }
    //shared text helpers
    public static Component deathThreshold(int sequence) {
        if (ClientCorruptionCache.isImmune()) return Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.immune_to_corruption_death", "Immune to corruption death").withStyle(ChatFormatting.GREEN);
        CorruptionTier survivable = ClientCorruptionCache.getSurvivableTier(sequence);
        return Component.translatableWithFallback("lotmcraft.msg.corruption_meter_renderer.resists_s", "Resists: %s", String.valueOf(tierLabel(survivable))).withStyle(survivable == CorruptionTier.NONE ? ChatFormatting.RED : ChatFormatting.GRAY);
    }
    public static String tierLabel(CorruptionTier tier) {
        String n = tier.name().toLowerCase(Locale.ROOT);
        return de.jakob.lotm.util.LotmText.t("lotmcraft.corruption.tier." + n, Character.toUpperCase(n.charAt(0)) + n.substring(1));
    }
    public static int tierColor(CorruptionTier tier) {
        return switch (tier) {
            case MINOR -> 0xFFE8BB68;
            case NORMAL -> 0xFFE08A3C;
            case MAJOR -> 0xFFE36C54;
            case COMPLETE -> 0xFFB04BD6;
            default -> 0xFF8C8672;
        };
    }
    public static String pathwayName(String pathway) {
        String name = BeyonderData.getSequenceName(pathway, 0);
        if (name.isBlank() || name.equals("Unknown")) return pathway.replace('_', ' ');
        return name;
    }
    public static int pathwayColor(String pathway) {
        var info = BeyonderData.pathwayInfos.get(pathway);
        return info != null ? (info.color() & 0xFFFFFF) : 0xFFFFFF;
    }
}