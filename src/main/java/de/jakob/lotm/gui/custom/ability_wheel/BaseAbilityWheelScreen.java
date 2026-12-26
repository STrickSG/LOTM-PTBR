package de.jakob.lotm.gui.custom.ability_wheel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Reusable base class for any ability-wheel GUI screen.
 *
 * <p>Subclasses must implement:
 * <ul>
 *   <li>{@link #getAbilities()} – the ordered list of ability IDs to display</li>
 *   <li>{@link #getMaxAbilities()} – hard cap on how many slots the wheel shows</li>
 *   <li>{@link #getLineColor()} – ARGB colour for the separator lines</li>
 *   <li>{@link #getGlowColor()} – RGB colour (no alpha) used for the hover-glow effect</li>
 *   <li>{@link #renderSlot} – slot-level rendering (icon, badge, tooltip, …)</li>
 * </ul>
 *
 * <p>Subclasses can also override {@link #mouseClicked} and {@link #onClose} to
 * attach their own selection / packet logic.
 */
public abstract class BaseAbilityWheelScreen<T extends AbstractContainerMenu>
        extends AbstractContainerScreen<T> {

    protected static final int WHEEL_SIZE = 180;
    protected static final int CENTER_X = WHEEL_SIZE / 2;
    protected static final int CENTER_Y = WHEEL_SIZE / 2;
    protected static final int WHEEL_RADIUS = WHEEL_SIZE / 2;

    protected static final int SLOT_SIZE = 28;
    protected static final int SLOT_HOVER_SIZE = 32;

    private static final int SINGLE_RING_MAX = 10;
    private static final float HUB_RADIUS = 30f;
    private static final float RING_RADIUS_SINGLE = 70f;
    private static final float OUTER_RADIUS_SINGLE = 96f;
    private static final float RING_INNER = 62f;
    private static final float RING_OUTER = 104f;
    private static final float OUTER_RADIUS_TWO_RINGS = 128f;
    private static final int ARC_SEGMENTS = 72;
    private static final long OPEN_MS = 140L;

    protected int hoveredSlot = -1;

    private long openedAt;
    private float highlightAngle = Float.NaN;
    private float highlightAlpha;
    private int highlightRing;
    private float lastHalf;
    private long lastFrame;

    protected BaseAbilityWheelScreen(T menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = WHEEL_SIZE;
        this.imageHeight = WHEEL_SIZE;
    }

    protected abstract List<String> getAbilities();

    protected abstract int getMaxAbilities();

    protected abstract int getLineColor();

    protected abstract int getGlowColor();


    protected abstract void renderSlot(GuiGraphics guiGraphics, SlotPosition pos,
                                       String abilityId, boolean isHovered, int index);

    protected Component getCenterLabel(String abilityId, int index) {
        return null;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
        openedAt = Util.getMillis();
        lastFrame = openedAt;
    }


    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        List<String> abilities = getAbilities();
        int count = Math.min(abilities.size(), getMaxAbilities());
        hoveredSlot = count == 0 ? -1 : getSlotAtPosition(mouseX, mouseY, count);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(guiGraphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        List<String> abilities = getAbilities();
        if (abilities.isEmpty()) return;

        int count = Math.min(abilities.size(), getMaxAbilities());

        int cx = this.leftPos + CENTER_X;
        int cy = this.topPos + CENTER_Y;

        long now = Util.getMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        float open = Mth.clamp((now - openedAt) / (float) OPEN_MS, 0f, 1f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        float s = 0.86f + 0.14f * ease;
        pose.scale(s, s, 1f);
        pose.translate(-cx, -cy, 0);

        drawWheel(g, cx, cy, count, dt, ease);

        for (int i = 0; i < count; i++) {
            renderSlot(g, getSlotPosition(i, count, cx, cy), abilities.get(i), hoveredSlot == i, i);
        }

        drawCenterLabel(g, cx, cy, abilities, count);

        pose.popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // intentionally empty – no inventory labels
    }


    private static boolean twoRings(int count) {
        return count > SINGLE_RING_MAX;
    }

    private static int outerCount(int count) {
        return twoRings(count) ? (int) Math.ceil(count * 0.58) : count;
    }

    private static float outerRadius(int count) {
        return twoRings(count) ? OUTER_RADIUS_TWO_RINGS : OUTER_RADIUS_SINGLE;
    }

    private static int[] ringOf(int index, int count) {
        int outer = outerCount(count);
        return index < outer ? new int[]{0, index, outer} : new int[]{1, index - outer, count - outer};
    }

    private static float ringRadius(int ring, int count) {
        if (!twoRings(count)) return RING_RADIUS_SINGLE;
        return ring == 0 ? RING_OUTER : RING_INNER;
    }

    private static float[] band(int ring, int count) {
        if (!twoRings(count)) return new float[]{HUB_RADIUS, OUTER_RADIUS_SINGLE};
        float mid = (RING_INNER + RING_OUTER) / 2f;
        return ring == 0 ? new float[]{mid, OUTER_RADIUS_TWO_RINGS} : new float[]{HUB_RADIUS, mid};
    }

    private static float slotAngle(int indexInRing, int slotsInRing, int ring) {
        float step = Mth.TWO_PI / slotsInRing;
        float offset = ring == 1 ? step * 0.5f : 0f;
        return indexInRing * step - Mth.HALF_PI + offset;
    }

    protected SlotPosition getSlotPosition(int index, int totalSlots, int centerX, int centerY) {
        int[] r = ringOf(index, totalSlots);
        float a = slotAngle(r[1], r[2], r[0]);
        float radius = ringRadius(r[0], totalSlots);
        return new SlotPosition(
                centerX + Math.round(Mth.cos(a) * radius),
                centerY + Math.round(Mth.sin(a) * radius)
        );
    }

    protected int getSlotAtPosition(int mouseX, int mouseY, int totalSlots) {
        int cx = this.leftPos + CENTER_X;
        int cy = this.topPos + CENTER_Y;

        float dx = mouseX - cx;
        float dy = mouseY - cy;
        float dist = Mth.sqrt(dx * dx + dy * dy);
        if (dist > outerRadius(totalSlots) + 6f || dist < 18f) return -1;

        int ring = twoRings(totalSlots) && dist < (RING_INNER + RING_OUTER) / 2f ? 1 : 0;
        int outer = outerCount(totalSlots);
        int slots = ring == 0 ? outer : totalSlots - outer;
        if (slots <= 0) return -1;

        float step = Mth.TWO_PI / slots;
        float offset = ring == 1 ? step * 0.5f : 0f;
        float angle = (float) Math.atan2(dy, dx) + Mth.HALF_PI - offset + step * 0.5f;
        int section = Math.floorMod((int) Math.floor(angle / step), slots);
        return ring == 0 ? section : outer + section;
    }


    private void drawWheel(GuiGraphics g, int cx, int cy, int count, float dt, float ease) {
        Matrix4f m = g.pose().last().pose();
        int accent = getGlowColor() & 0xFFFFFF;
        int line = getLineColor();
        float outer = outerRadius(count);
        float alphaScale = ease;

        VertexConsumer c = g.bufferSource().getBuffer(RenderType.gui());

        annulus(c, m, cx, cy, outer, outer + 10f, argb(0x000000, 0), argb(0x000000, (int) (90 * ease)));
        annulus(c, m, cx, cy, HUB_RADIUS, outer, argb(0x0B0910, (int) (200 * ease)), argb(mix(0x0B0910, accent, 0.10f), (int) (215 * ease)));

        if (twoRings(count)) {
            float mid = (RING_INNER + RING_OUTER) / 2f;
            annulus(c, m, cx, cy, mid - 0.6f, mid + 0.6f, argb(accent, (int) (70 * ease)), argb(accent, (int) (70 * ease)));
        }

        int targetRing = -1;
        float targetAngle = 0f;
        float half = 0f;
        if (hoveredSlot >= 0 && hoveredSlot < count) {
            int[] r = ringOf(hoveredSlot, count);
            targetRing = r[0];
            targetAngle = slotAngle(r[1], r[2], r[0]);
            half = Mth.PI / r[2];
        }

        float k = 1f - (float) Math.exp(-dt * 22f);
        if (targetRing >= 0) {
            if (!Float.isNaN(highlightAngle) && targetRing == highlightRing) {
                highlightAngle = highlightAngle + Mth.wrapDegrees((targetAngle - highlightAngle) * (180f / (float) Math.PI)) * (float) (Math.PI / 180.0) * k;
            } else {
                highlightAngle = targetAngle;
            }
            highlightRing = targetRing;
            lastHalf = half;
        }
        highlightAlpha = Mth.lerp(k, highlightAlpha, targetRing >= 0 ? 1f : 0f);

        if (highlightAlpha > 0.01f && !Float.isNaN(highlightAngle)) {
            float[] b = band(highlightRing, count);
            float a0 = highlightAngle - lastHalf;
            float a1 = highlightAngle + lastHalf;
            int ha = (int) (highlightAlpha * ease * 255);
            sector(c, m, cx, cy, b[0], b[1], a0, a1, argb(accent, ha * 10 / 255), argb(accent, ha * 110 / 255));
            sector(c, m, cx, cy, b[1] - 2.2f, b[1], a0, a1, argb(accent, ha * 230 / 255), argb(accent, ha * 230 / 255));
        }

        int la = (line >>> 24) & 0xFF;
        for (int ring = 0; ring < (twoRings(count) ? 2 : 1); ring++) {
            int slots = ring == 0 ? outerCount(count) : count - outerCount(count);
            if (slots < 2) continue;
            float[] b = band(ring, count);
            for (int i = 0; i < slots; i++) {
                float a = slotAngle(i, slots, ring) - Mth.PI / slots;
                spoke(c, m, cx, cy, b[0] + 3f, b[1] - 3f, a, 0.55f, argb(line, 0), argb(line, (int) (la * alphaScale)));
            }
        }

        annulus(c, m, cx, cy, outer - 1.4f, outer, argb(accent, (int) (230 * alphaScale)), argb(accent, (int) (230 * alphaScale)));
        annulus(c, m, cx, cy, outer, outer + 3.5f, argb(accent, (int) (80 * alphaScale)), argb(accent, 0));
        annulus(c, m, cx, cy, outer - 5f, outer - 4.2f, argb(accent, (int) (60 * alphaScale)), argb(accent, (int) (60 * alphaScale)));

        disc(c, m, cx, cy, HUB_RADIUS, argb(0x050408, (int) (235 * alphaScale)), argb(mix(0x050408, accent, 0.18f), (int) (235 * alphaScale)));
        annulus(c, m, cx, cy, HUB_RADIUS - 1.2f, HUB_RADIUS, argb(accent, (int) (200 * alphaScale)), argb(accent, (int) (200 * alphaScale)));

        g.flush();
    }

    private void drawCenterLabel(GuiGraphics g, int cx, int cy, List<String> abilities, int count) {
        if (hoveredSlot < 0 || hoveredSlot >= count) return;
        Component label = getCenterLabel(abilities.get(hoveredSlot), hoveredSlot);
        if (label == null) return;

        Font font = this.font;
        List<FormattedCharSequence> lines = font.split(label, 54);
        if (lines.size() > 3) lines = lines.subList(0, 3);

        float scale = lines.size() > 2 ? 0.75f : (lines.size() == 2 ? 0.85f : 1f);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        pose.scale(scale, scale, 1f);
        int total = lines.size() * (font.lineHeight + 1) - 1;
        int y = -total / 2;
        for (FormattedCharSequence l : lines) {
            g.drawString(font, l, -font.width(l) / 2, y, 0xFFFFFF);
            y += font.lineHeight + 1;
        }
        pose.popPose();
    }


    protected static void annulus(VertexConsumer c, Matrix4f m, float cx, float cy, float r0, float r1, int c0, int c1) {
        sector(c, m, cx, cy, r0, r1, 0f, Mth.TWO_PI, c0, c1);
    }

    protected static void sector(VertexConsumer c, Matrix4f m, float cx, float cy, float r0, float r1, float a0, float a1, int c0, int c1) {
        int seg = Math.max(3, (int) Math.ceil(ARC_SEGMENTS * (a1 - a0) / Mth.TWO_PI));
        float step = (a1 - a0) / seg;
        for (int i = 0; i < seg; i++) {
            float b0 = a0 + i * step;
            float b1 = b0 + step;
            float x0 = Mth.cos(b0), y0 = Mth.sin(b0);
            float x1 = Mth.cos(b1), y1 = Mth.sin(b1);
            c.addVertex(m, cx + x0 * r1, cy + y0 * r1, 0).setColor(c1);
            c.addVertex(m, cx + x0 * r0, cy + y0 * r0, 0).setColor(c0);
            c.addVertex(m, cx + x1 * r0, cy + y1 * r0, 0).setColor(c0);
            c.addVertex(m, cx + x1 * r1, cy + y1 * r1, 0).setColor(c1);
        }
    }

    protected static void disc(VertexConsumer c, Matrix4f m, float cx, float cy, float r, int center, int rim) {
        sector(c, m, cx, cy, 0f, r, 0f, Mth.TWO_PI, center, rim);
    }

    private static void spoke(VertexConsumer c, Matrix4f m, float cx, float cy, float r0, float r1, float a, float halfWidth, int c0, int c1) {
        float dx = Mth.cos(a), dy = Mth.sin(a);
        float nx = -dy * halfWidth, ny = dx * halfWidth;
        float midR = (r0 + r1) * 0.5f;
        c.addVertex(m, cx + dx * r0 - nx, cy + dy * r0 - ny, 0).setColor(c0);
        c.addVertex(m, cx + dx * r0 + nx, cy + dy * r0 + ny, 0).setColor(c0);
        c.addVertex(m, cx + dx * midR + nx, cy + dy * midR + ny, 0).setColor(c1);
        c.addVertex(m, cx + dx * midR - nx, cy + dy * midR - ny, 0).setColor(c1);
        c.addVertex(m, cx + dx * midR - nx, cy + dy * midR - ny, 0).setColor(c1);
        c.addVertex(m, cx + dx * midR + nx, cy + dy * midR + ny, 0).setColor(c1);
        c.addVertex(m, cx + dx * r1 + nx, cy + dy * r1 + ny, 0).setColor(c0);
        c.addVertex(m, cx + dx * r1 - nx, cy + dy * r1 - ny, 0).setColor(c0);
    }

    protected static int argb(int rgb, int alpha) {
        return (Mth.clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    protected static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int gg = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
        return (r << 16) | (gg << 8) | bl;
    }


    protected void drawSmoothLine(GuiGraphics guiGraphics, int x0, int y0, int x1, int y1, int baseColor) {
        float a = (float) Math.atan2(y1 - y0, x1 - x0);
        float len = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        spoke(guiGraphics.bufferSource().getBuffer(RenderType.gui()), guiGraphics.pose().last().pose(), x0, y0, 0f, len, a, 0.6f, baseColor, baseColor);
    }

    protected int wheelBottom() {
        int count = Math.min(getAbilities().size(), getMaxAbilities());
        return this.topPos + CENTER_Y + (int) outerRadius(count) + 8;
    }

    protected record SlotPosition(int x, int y) {}
}
