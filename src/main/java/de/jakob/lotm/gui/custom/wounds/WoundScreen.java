package de.jakob.lotm.gui.custom.wounds;

import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class WoundScreen extends Screen {
    private static final int WIDTH = 280;
    private static final int HEIGHT = 210;
    private static final int SCALE = 3;
    private static final int BACKGROUND = 0xF02B2118;
    private static final int BORDER = 0xFFB08A4A;
    private static final int TITLE = 0xFFF4D58A;
    private static final int TEXT = 0xFFE8CF94;
    private static final int MUTED = 0xFF8A7A62;
    private static final int OUTLINE = 0xFF1A140E;
    private static final int HEALTHY = 0xFF6FBF5A;
    private static final int DESTROYED = 0xFF5A1E1E;
    private static final int BRAIN = 0xFFC98A9A;
    private static final int BRAIN_UNKNOWN = 0xFF6A5E58;

    private final LivingEntity target;
    private final boolean self;
    private final WoundData snapshot;
    private final Map<WoundData.BodyPart, int[]> parts = new EnumMap<>(WoundData.BodyPart.class);
    private int left;
    private int top;
    private int brainX;
    private int brainY;

    public WoundScreen(LivingEntity target, boolean self) {
        this(target, self, null);
    }

    public WoundScreen(LivingEntity target, boolean self, WoundData snapshot) {
        super(Component.translatable(self ? "gui.lotmcraft.wounds.title" : "gui.lotmcraft.wounds.title_other", target.getDisplayName()));
        this.target = target;
        this.self = self;
        this.snapshot = snapshot;
    }

    private String viewerPathway() {
        return Minecraft.getInstance().player == null ? "" : ClientBeyonderCache.getPathway(Minecraft.getInstance().player.getUUID());
    }

    private int viewerSequence() {
        return Minecraft.getInstance().player == null ? 10 : ClientBeyonderCache.getSequence(Minecraft.getInstance().player.getUUID());
    }

    private boolean seesInternal() {
        return Wounds.canSeeInternal(viewerPathway(), viewerSequence(), self);
    }

    private boolean seesDiseases() {
        return Wounds.canSeeDiseases(viewerPathway(), viewerSequence(), self);
    }

    private boolean seesMental() {
        return Wounds.canSeeMental(viewerPathway(), viewerSequence(), self);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        int cx = left + WIDTH / 2;
        int bodyTop = top + 34;
        parts.clear();
        parts.put(WoundData.BodyPart.HEAD, rect(cx - 4 * SCALE, bodyTop, 8 * SCALE, 8 * SCALE));
        parts.put(WoundData.BodyPart.TORSO, rect(cx - 4 * SCALE, bodyTop + 8 * SCALE, 8 * SCALE, 12 * SCALE));
        parts.put(WoundData.BodyPart.RIGHT_ARM, rect(cx - 8 * SCALE, bodyTop + 8 * SCALE, 4 * SCALE, 12 * SCALE));
        parts.put(WoundData.BodyPart.LEFT_ARM, rect(cx + 4 * SCALE, bodyTop + 8 * SCALE, 4 * SCALE, 12 * SCALE));
        parts.put(WoundData.BodyPart.RIGHT_LEG, rect(cx - 4 * SCALE, bodyTop + 20 * SCALE, 4 * SCALE, 12 * SCALE));
        parts.put(WoundData.BodyPart.LEFT_LEG, rect(cx, bodyTop + 20 * SCALE, 4 * SCALE, 12 * SCALE));
        brainX = left + 14;
        brainY = top + 30;
    }

    private static int[] rect(int x, int y, int w, int h) {
        return new int[]{x, y, w, h};
    }

    private static boolean inside(int[] r, double mouseX, double mouseY) {
        return mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3];
    }

    public static int lerpColor(int from, int to, float t) {
        int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private List<WoundData.Injury> visibleInjuries(WoundData data, WoundData.BodyPart part) {
        return visibleInjuries(data, part, seesInternal());
    }

    public static List<WoundData.Injury> visibleInjuries(WoundData data, WoundData.BodyPart part, boolean internal) {
        List<WoundData.Injury> visible = new ArrayList<>();
        for (WoundData.Injury injury : data.injuries(part)) {
            if (!injury.internal() || internal) visible.add(injury);
        }
        return visible;
    }

    public static WoundData.Severity worst(List<WoundData.Injury> injuries) {
        WoundData.Severity worst = null;
        for (WoundData.Injury injury : injuries) {
            if (worst == null || injury.severity().ordinal() > worst.ordinal()) worst = injury.severity();
        }
        return worst;
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, BORDER);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, BACKGROUND);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        WoundData data = snapshot != null ? snapshot : Wounds.get(target);
        graphics.drawCenteredString(font, title, left + WIDTH / 2, top + 8, TITLE);

        for (Map.Entry<WoundData.BodyPart, int[]> entry : parts.entrySet()) {
            int[] r = entry.getValue();
            float health = data.health(entry.getKey());
            WoundData.Severity worst = worst(visibleInjuries(data, entry.getKey()));
            int fill = data.severed(entry.getKey()) ? BACKGROUND : health <= 0f ? DESTROYED : lerpColor(DESTROYED, HEALTHY, health);
            graphics.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, worst == null ? OUTLINE : worst.color);
            graphics.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], fill);
            if (inside(r, mouseX, mouseY)) graphics.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x40FFFFFF);
        }

        boolean mental = seesMental();
        int brainColor = mental ? lerpColor(DESTROYED, BRAIN, data.mentalHealth()) : BRAIN_UNKNOWN;
        graphics.drawString(font, Component.translatable("gui.lotmcraft.wounds.mind"), left + 10, top + 20, TITLE, false);
        graphics.fill(brainX + 2, brainY, brainX + 30, brainY + 20, OUTLINE);
        graphics.fill(brainX + 3, brainY + 1, brainX + 29, brainY + 19, brainColor);
        graphics.fill(brainX + 15, brainY + 2, brainX + 16, brainY + 18, OUTLINE);
        graphics.fill(brainX + 8, brainY + 19, brainX + 12, brainY + 26, brainColor);
        graphics.drawString(font, mental ? Component.literal(Math.round(data.mentalHealth() * 100) + "%") : Component.literal("?"), brainX + 36, brainY + 6, mental ? TEXT : MUTED, false);

        int diseaseX = left + WIDTH - 98;
        graphics.drawString(font, Component.translatable("gui.lotmcraft.wounds.diseases"), diseaseX, top + 20, TITLE, false);
        int lineY = top + 32;
        if (seesDiseases() && data.diseases().isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.lotmcraft.wounds.none").withStyle(ChatFormatting.GREEN), diseaseX, lineY, 0xFF55FF55, false);
        }
        else if (seesDiseases()) {
            for (WoundData.Disease disease : data.diseases()) {
                MutableComponent line = Component.translatableWithFallback(disease.key(), pretty(disease.type()));
                if (!disease.active()) line.append(Component.translatable("gui.lotmcraft.wounds.incubating"));
                graphics.drawString(font, line, diseaseX, lineY, disease.active() ? disease.severity().color : MUTED, false);
                lineY += 11;
                if (lineY > top + HEIGHT - 20) break;
            }
        }

        graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.wounds.hint"), left + WIDTH / 2, top + HEIGHT - 14, MUTED);

        for (Map.Entry<WoundData.BodyPart, int[]> entry : parts.entrySet()) {
            if (inside(entry.getValue(), mouseX, mouseY)) {
                graphics.renderComponentTooltip(font, partTooltip(data, entry.getKey()), mouseX, mouseY);
                return;
            }
        }
        if (mouseX >= brainX && mouseX < brainX + 32 && mouseY >= brainY && mouseY < brainY + 26) {
            graphics.renderComponentTooltip(font, mindTooltip(data, mental), mouseX, mouseY);
        }
    }

    private List<Component> partTooltip(WoundData data, WoundData.BodyPart part) {
        return partTooltip(data, part, seesInternal());
    }

    public static List<Component> partTooltip(WoundData data, WoundData.BodyPart part, boolean internal) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(part.key()).withStyle(ChatFormatting.GOLD));
        float health = data.health(part);
        float capacity = data.capacity(part);
        if (data.severed(part)) lines.add(Component.translatable("gui.lotmcraft.wounds.severed").withStyle(ChatFormatting.DARK_RED));
        else if (health <= 0f) lines.add(Component.translatable("gui.lotmcraft.wounds.destroyed").withStyle(ChatFormatting.DARK_RED));
        else if (capacity < 1f) lines.add(Component.translatable("gui.lotmcraft.wounds.health_capped", Math.round(health * 100), Math.round(capacity * 100)).withStyle(ChatFormatting.GRAY));
        else lines.add(Component.translatable("gui.lotmcraft.wounds.health", Math.round(health * 100)).withStyle(ChatFormatting.GRAY));
        List<WoundData.Injury> visible = visibleInjuries(data, part, internal);
        List<WoundData.Injury> external = new ArrayList<>();
        List<WoundData.Injury> organs = new ArrayList<>();
        for (WoundData.Injury injury : visible) (injury.organ() == null ? external : organs).add(injury);
        if (external.isEmpty() && organs.isEmpty()) {
            lines.add(Component.translatable("gui.lotmcraft.wounds.normal").withStyle(ChatFormatting.GREEN));
            return lines;
        }
        for (WoundData.Injury injury : external) lines.add(injuryLine(injury, null));
        if (!organs.isEmpty()) {
            lines.add(Component.translatable("gui.lotmcraft.wounds.organs").withStyle(ChatFormatting.GRAY));
            for (WoundData.Injury injury : organs) lines.add(injuryLine(injury, injury.organ()));
        }
        return lines;
    }

    private static Component injuryLine(WoundData.Injury injury, WoundData.Organ organ) {
        MutableComponent line = Component.literal(organ == null ? " - " : "   - ");
        if (organ != null) line.append(Component.translatable(organ.key())).append(": ");
        line.append(Component.translatableWithFallback(injury.key(), pretty(injury.type())));
        line.append(" (").append(Component.translatable(injury.severity().key())).append(")");
        if (!injury.started()) line.append(Component.translatable("gui.lotmcraft.wounds.not_healing"));
        else if (injury.healed() > 0f) line.append(Component.translatable("gui.lotmcraft.wounds.healing", Math.round(injury.healed() * 100)));
        return line.withColor(injury.severity().color);
    }

    public static List<Component> mindTooltip(WoundData data, boolean mental) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.lotmcraft.wounds.mind").withStyle(ChatFormatting.GOLD));
        if (!mental) {
            lines.add(Component.translatable("gui.lotmcraft.wounds.mind_unknown").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable("gui.lotmcraft.wounds.mental_health", Math.round(data.mentalHealth() * 100)).withStyle(ChatFormatting.AQUA));
        if (data.mentalInjuries().isEmpty()) lines.add(Component.translatable("gui.lotmcraft.wounds.normal").withStyle(ChatFormatting.GREEN));
        for (WoundData.MentalInjury injury : data.mentalInjuries()) {
            lines.add(Component.literal(" - ").append(Component.translatableWithFallback(injury.key(), pretty(injury.type())))
                    .append(" (").append(Component.translatable(injury.severity().key())).append(")").withColor(injury.severity().color));
        }
        return lines;
    }

    public static String pretty(String id) {
        String text = id.replace('_', ' ');
        return text.isEmpty() ? id : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
