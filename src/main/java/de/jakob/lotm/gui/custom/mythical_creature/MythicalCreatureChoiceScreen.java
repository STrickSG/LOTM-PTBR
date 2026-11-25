package de.jakob.lotm.gui.custom.mythical_creature;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MythicalCreatureChoicePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MythicalCreatureChoiceScreen extends Screen {
    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/" + name);
    }

    private static final ResourceLocation SPR_FRAME = sprite("frame");
    private static final ResourceLocation SPR_NAMEPLATE = sprite("nameplate");
    private static final ResourceLocation SPR_DIVIDER = sprite("divider");
    private static final ResourceLocation SPR_ICON_FRAME = sprite("icon_frame");
    private static final ResourceLocation SPR_ICON_SHADOW = sprite("icon_frame_shadow");
    private static final ResourceLocation SPR_ICON_GLOW = sprite("icon_frame_glow_mask");
    private static final ResourceLocation SPR_COG_LARGE = sprite("cog_large");
    private static final ResourceLocation SPR_COG_SMALL = sprite("cog_small");
    private static final ResourceLocation SPR_TAB_IDLE = sprite("tab_idle");
    private static final ResourceLocation SPR_TAB_HOVER = sprite("tab_hover");
    private static final ResourceLocation SPR_TAB_ACTIVE = sprite("tab_active");
    private static final ResourceLocation SPR_TAB_GLOW_THIN = sprite("tab_glow_thin_mask");
    private static final ResourceLocation SPR_PANEL_INSET = sprite("panel_inset");

    private static final int TEXT_HEADING = 0xFFF4D58A;
    private static final int TEXT_NORMAL = 0xFFE8CF94;
    private static final int TEXT_DIM = 0xFF8C8672;
    private static final int TEXT_GAIN = 0xFF8FD48A;
    private static final int TEXT_COST = 0xFFE07A6E;
    private static final int FALLBACK_ACCENT = 0xD9A94F;

    private static final int PANEL_W = 360;
    private static final int PANEL_H = 236;
    private static final int LEFT_X = 16;
    private static final int LEFT_W = 112;
    private static final int RIGHT_X = 140;
    private static final int RIGHT_W = 204;
    private static final int BUTTON_W = 160;
    private static final int BUTTON_H = 20;
    private static final int ACCEPT_X = 18;
    private static final int DECLINE_X = PANEL_W - 18 - BUTTON_W;
    private static final int BUTTON_Y = 202;
    private static final long CONFIRM_TIMEOUT_MS = 5000L;

    private static final String[][] LINES = {
            {"gain", "lotmcraft.mythical_creature_choice.line.sequence"},
            {"gain", "lotmcraft.mythical_creature_choice.line.floor"},
            {"gain", "lotmcraft.mythical_creature_choice.line.form"},
            {"cost", "lotmcraft.mythical_creature_choice.line.corruption"},
            {"cost", "lotmcraft.mythical_creature_choice.line.sanity"},
            {"cost", "lotmcraft.mythical_creature_choice.line.locked"},
            {"cost", "lotmcraft.mythical_creature_choice.line.savezone"}
    };

    private final String pathway;
    private boolean confirming = false;
    private long confirmStartedAt = 0L;
    private boolean sent = false;

    private float scale = 1f;
    private int originX = 0;
    private int originY = 0;

    public MythicalCreatureChoiceScreen(String pathway) {
        super(Component.translatable("lotmcraft.mythical_creature_choice.title"));
        this.pathway = pathway;
    }

    private void updateLayout() {
        scale = Math.min(1f, Math.min((this.width - 8f) / PANEL_W, (this.height - 8f) / PANEL_H));
        scale = Math.max(scale, 0.3f);
        originX = Math.round((this.width - PANEL_W * scale) / 2f);
        originY = Math.round((this.height - PANEL_H * scale) / 2f);
    }

    private int toLocalX(double screenX) {
        return (int) Math.floor((screenX - originX) / scale);
    }

    private int toLocalY(double screenY) {
        return (int) Math.floor((screenY - originY) / scale);
    }

    private static boolean inside(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private static void setTint(int rgb, float alpha) {
        RenderSystem.setShaderColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
    }

    private static void resetTint() {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private static float animTicks() {
        return (Util.getMillis() % 1_000_000L) / 50f;
    }

    private static void playClick(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    private int accent() {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        return info != null ? (info.color() & 0xFFFFFF) : FALLBACK_ACCENT;
    }

    private String fit(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        return this.font.plainSubstrByWidth(text, maxWidth - this.font.width("…")) + "…";
    }

    private void drawCentered(GuiGraphics g, Component text, int centerX, int y, int color) {
        g.drawString(this.font, text, centerX - this.font.width(text) / 2, y, color, true);
    }

    private void drawRotated(GuiGraphics g, ResourceLocation spr, float cx, float cy, int size, float degrees) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        g.blitSprite(spr, -size / 2, -size / 2, size, size);
        pose.popPose();
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        updateLayout();
        if (confirming && Util.getMillis() - confirmStartedAt > CONFIRM_TIMEOUT_MS) confirming = false;

        int lx = toLocalX(mouseX);
        int ly = toLocalY(mouseY);
        float t = animTicks();
        int rgb = accent();

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(originX, originY, 0);
        pose.scale(scale, scale, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        resetTint();

        float spin = t * 0.5f;
        drawRotated(g, SPR_COG_LARGE, 10, -2, 48, -spin);
        drawRotated(g, SPR_COG_SMALL, 42, -10, 24, spin * 1.25f + 15f);
        drawRotated(g, SPR_COG_LARGE, PANEL_W - 10, -2, 48, spin);
        drawRotated(g, SPR_COG_SMALL, PANEL_W - 42, -10, 24, -spin * 1.25f + 15f);
        resetTint();

        g.blitSprite(SPR_FRAME, 0, 0, PANEL_W, PANEL_H);

        int plateW = 190;
        g.blitSprite(SPR_NAMEPLATE, (PANEL_W - plateW) / 2, 14, plateW, 20);
        drawCentered(g, this.title.copy().withStyle(ChatFormatting.BOLD), PANEL_W / 2, 20, TEXT_HEADING);
        g.blitSprite(SPR_DIVIDER, 14, 37, PANEL_W - 28, 5);
        g.blitSprite(SPR_DIVIDER, 14, 194, PANEL_W - 28, 5);
        g.fill(RIGHT_X - 6, 46, RIGHT_X - 5, 190, 0x66D9A94F);

        renderPathway(g, t, rgb);
        renderLines(g);
        renderButtons(g, lx, ly, rgb);

        resetTint();
        pose.popPose();
    }

    private void renderPathway(GuiGraphics g, float t, int rgb) {
        int frameSize = 74;
        int fx = LEFT_X + (LEFT_W - frameSize) / 2;
        int fy = 48;
        ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/icons/" + pathway + "_icon.png");
        g.blit(icon, fx + 6, fy + 6, 62, 62, 0, 0, 62, 62, 62, 62);
        g.blitSprite(SPR_ICON_SHADOW, fx, fy, frameSize, frameSize);
        g.blitSprite(SPR_ICON_FRAME, fx, fy, frameSize, frameSize);
        setTint(rgb, 0.55f + 0.25f * Mth.sin(t * 0.12f));
        g.blitSprite(SPR_ICON_GLOW, fx, fy, frameSize, frameSize);
        resetTint();

        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        int argb = 0xFF000000 | rgb;
        String name = info != null ? info.getName() : pathway;
        g.blitSprite(SPR_NAMEPLATE, LEFT_X, 128, LEFT_W, 18);
        g.drawString(this.font, fit(name, LEFT_W - 22), LEFT_X + (LEFT_W - this.font.width(fit(name, LEFT_W - 22))) / 2, 133, argb, true);

        if (info == null) return;
        g.drawString(this.font, Component.translatable("lotmcraft.mythical_creature_choice.awakens").withStyle(ChatFormatting.BOLD), LEFT_X + 4, 154, TEXT_HEADING, true);
        g.drawString(this.font, fit(info.getSequenceName(4), LEFT_W - 6), LEFT_X + 4, 165, argb, true);
        g.drawString(this.font, Component.translatable("lotmcraft.mythical_creature_choice.sequence"), LEFT_X + 4, 177, TEXT_DIM, false);
    }

    private void renderLines(GuiGraphics g) {
        g.blitSprite(SPR_PANEL_INSET, RIGHT_X, 46, RIGHT_W, 144);
        int y = 51;
        for (String[] line : LINES) {
            boolean gain = line[0].equals("gain");
            int color = gain ? TEXT_GAIN : TEXT_COST;
            g.drawString(this.font, gain ? "+" : "−", RIGHT_X + 6, y, color, true);
            List<FormattedCharSequence> wrapped = this.font.split(Component.translatable(line[1]), RIGHT_W - 22);
            for (FormattedCharSequence part : wrapped) {
                g.drawString(this.font, part, RIGHT_X + 16, y, TEXT_NORMAL, false);
                y += 9;
            }
            y += 2;
        }
    }

    private void renderButtons(GuiGraphics g, int lx, int ly, int rgb) {
        boolean acceptHover = !sent && inside(lx, ly, ACCEPT_X, BUTTON_Y, BUTTON_W, BUTTON_H);
        boolean declineHover = !sent && inside(lx, ly, DECLINE_X, BUTTON_Y, BUTTON_W, BUTTON_H);

        g.blitSprite(confirming ? SPR_TAB_ACTIVE : acceptHover ? SPR_TAB_HOVER : SPR_TAB_IDLE, ACCEPT_X, BUTTON_Y, BUTTON_W, BUTTON_H);
        if (confirming) {
            setTint(rgb, 0.6f + 0.2f * Mth.sin(animTicks() * 0.15f));
            g.blitSprite(SPR_TAB_GLOW_THIN, ACCEPT_X, BUTTON_Y, BUTTON_W, BUTTON_H);
            resetTint();
        }
        Component accept = Component.translatable(confirming ? "lotmcraft.mythical_creature_choice.confirm" : "lotmcraft.mythical_creature_choice.accept");
        drawCentered(g, accept, ACCEPT_X + BUTTON_W / 2, BUTTON_Y + 6, confirming ? 0xFF000000 | rgb : acceptHover ? 0xFFFFFFFF : TEXT_NORMAL);

        g.blitSprite(declineHover ? SPR_TAB_HOVER : SPR_TAB_IDLE, DECLINE_X, BUTTON_Y, BUTTON_W, BUTTON_H);
        drawCentered(g, Component.translatable("lotmcraft.mythical_creature_choice.decline"), DECLINE_X + BUTTON_W / 2, BUTTON_Y + 6, declineHover ? 0xFFFFFFFF : TEXT_NORMAL);
    }

    private void send(boolean accept) {
        if (sent) return;
        sent = true;
        PacketHandler.sendToServer(new MythicalCreatureChoicePacket(accept));
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        updateLayout();
        if (button == 0 && !sent) {
            int lx = toLocalX(mouseX);
            int ly = toLocalY(mouseY);
            if (inside(lx, ly, ACCEPT_X, BUTTON_Y, BUTTON_W, BUTTON_H)) {
                if (!confirming) {
                    confirming = true;
                    confirmStartedAt = Util.getMillis();
                    playClick(1.0f);
                } else {
                    playClick(1.3f);
                    send(true);
                }
                return true;
            }
            if (inside(lx, ly, DECLINE_X, BUTTON_Y, BUTTON_W, BUTTON_H)) {
                playClick(0.9f);
                send(false);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
