package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.gui.custom.wounds.WoundScreen;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class WoundsTabPanel {
    public static final int WIDTH = 140;
    public static final int HEIGHT = 240;

    private static final int SCALE = 3;
    private static final int MIND_Y = 19;
    private static final int BRAIN_Y = 31;
    private static final int BODY_RULE_Y = 62;
    private static final int BODY_Y = 68;
    private static final int DISEASE_RULE_Y = 172;
    private static final int DISEASE_Y = 176;
    private static final int LINE_H = 11;

    private static final int TEXT_HEADING = 0xFFF4D58A;
    private static final int TEXT_BODY = 0xFFD8D0BC;
    private static final int TEXT_DIM = 0xFF8C8672;
    private static final int RULE = 0x66D9A94F;
    private static final int OUTLINE = 0xFF1A140E;
    private static final int SEVERED = 0xFF2B2118;
    private static final int HEALTHY = 0xFF6FBF5A;
    private static final int DESTROYED = 0xFF5A1E1E;
    private static final int BRAIN = 0xFFC98A9A;
    private static final int BRAIN_UNKNOWN = 0xFF6A5E58;

    private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/drawer");

    private static int[] part(WoundData.BodyPart part, int cx, int top) {
        return part(part, cx, top, SCALE);
    }

    private static int[] part(WoundData.BodyPart part, int cx, int top, int scale) {
        return switch (part) {
            case HEAD -> new int[]{cx - 4 * scale, top, 8 * scale, 8 * scale};
            case TORSO -> new int[]{cx - 4 * scale, top + 8 * scale, 8 * scale, 12 * scale};
            case RIGHT_ARM -> new int[]{cx - 8 * scale, top + 8 * scale, 4 * scale, 12 * scale};
            case LEFT_ARM -> new int[]{cx + 4 * scale, top + 8 * scale, 4 * scale, 12 * scale};
            case RIGHT_LEG -> new int[]{cx - 4 * scale, top + 20 * scale, 4 * scale, 12 * scale};
            case LEFT_LEG -> new int[]{cx, top + 20 * scale, 4 * scale, 12 * scale};
        };
    }

    public static void renderBody(GuiGraphics g, WoundData data, boolean internal, int cx, int top, int scale) {
        for (WoundData.BodyPart bodyPart : WoundData.BodyPart.values()) {
            int[] r = part(bodyPart, cx, top, scale);
            float health = data.health(bodyPart);
            WoundData.Severity worst = WoundScreen.worst(WoundScreen.visibleInjuries(data, bodyPart, internal));
            int fill = data.severed(bodyPart) ? SEVERED : health <= 0f ? DESTROYED : WoundScreen.lerpColor(DESTROYED, HEALTHY, health);
            g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, worst == null ? OUTLINE : worst.color);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], fill);
        }
    }

    private static boolean inside(int[] r, int mouseX, int mouseY) {
        return mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3];
    }

    public void render(GuiGraphics g, Font font, int px, int py, int mouseX, int mouseY) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        String pathway = ClientBeyonderCache.getPathway(player.getUUID());
        int sequence = ClientBeyonderCache.getSequence(player.getUUID());
        boolean internal = Wounds.canSeeInternal(pathway, sequence, true);
        boolean diseases = Wounds.canSeeDiseases(pathway, sequence, true);
        boolean mental = Wounds.canSeeMental(pathway, sequence, true);
        WoundData data = Wounds.get(player);

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DRAWER, px, py, WIDTH, HEIGHT);
        g.drawString(font, Component.translatable("gui.lotmcraft.wounds.title").withStyle(ChatFormatting.BOLD), px + 5, py + 5, TEXT_HEADING, true);
        g.fill(px + 4, py + 14, px + WIDTH - 4, py + 15, RULE);

        g.drawString(font, Component.translatable("gui.lotmcraft.wounds.mind"), px + 5, py + MIND_Y, TEXT_HEADING, false);
        int brainX = px + 8;
        int brainY = py + BRAIN_Y;
        int brainColor = mental ? WoundScreen.lerpColor(DESTROYED, BRAIN, data.mentalHealth()) : BRAIN_UNKNOWN;
        g.fill(brainX, brainY, brainX + 28, brainY + 20, OUTLINE);
        g.fill(brainX + 1, brainY + 1, brainX + 27, brainY + 19, brainColor);
        g.fill(brainX + 13, brainY + 2, brainX + 14, brainY + 18, OUTLINE);
        g.fill(brainX + 6, brainY + 19, brainX + 10, brainY + 26, brainColor);
        g.drawString(font, mental ? Component.literal(Math.round(data.mentalHealth() * 100) + "%") : Component.literal("?"), brainX + 36, brainY + 6, mental ? TEXT_BODY : TEXT_DIM, false);

        g.fill(px + 4, py + BODY_RULE_Y, px + WIDTH - 4, py + BODY_RULE_Y + 1, RULE);
        int cx = px + WIDTH / 2;
        int bodyTop = py + BODY_Y;
        WoundData.BodyPart hovered = null;
        for (WoundData.BodyPart bodyPart : WoundData.BodyPart.values()) {
            int[] r = part(bodyPart, cx, bodyTop);
            float health = data.health(bodyPart);
            WoundData.Severity worst = WoundScreen.worst(WoundScreen.visibleInjuries(data, bodyPart, internal));
            int fill = data.severed(bodyPart) ? SEVERED : health <= 0f ? DESTROYED : WoundScreen.lerpColor(DESTROYED, HEALTHY, health);
            g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, worst == null ? OUTLINE : worst.color);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], fill);
            if (inside(r, mouseX, mouseY)) {
                g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x40FFFFFF);
                hovered = bodyPart;
            }
        }

        g.fill(px + 4, py + DISEASE_RULE_Y, px + WIDTH - 4, py + DISEASE_RULE_Y + 1, RULE);
        g.drawString(font, Component.translatable("gui.lotmcraft.wounds.diseases").withStyle(ChatFormatting.BOLD), px + 5, py + DISEASE_Y, TEXT_HEADING, false);
        int lineY = py + DISEASE_Y + 12;
        if (diseases && data.diseases().isEmpty()) {
            g.drawString(font, Component.translatable("gui.lotmcraft.wounds.none"), px + 7, lineY, 0xFF55FF55, false);
        }
        else if (diseases) {
            for (WoundData.Disease disease : data.diseases()) {
                if (lineY > py + HEIGHT - 14) break;
                MutableComponent line = Component.translatableWithFallback(disease.key(), WoundScreen.pretty(disease.type()));
                if (!disease.active()) line.append(Component.translatable("gui.lotmcraft.wounds.incubating"));
                g.drawString(font, line, px + 7, lineY, disease.active() ? disease.severity().color : TEXT_DIM, false);
                lineY += LINE_H;
            }
        }

        if (hovered != null) {
            List<Component> tooltip = WoundScreen.partTooltip(data, hovered, internal);
            g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
        else if (mouseX >= brainX && mouseX < brainX + 28 && mouseY >= brainY && mouseY < brainY + 26) {
            g.renderComponentTooltip(font, WoundScreen.mindTooltip(data, mental), mouseX, mouseY);
        }
    }
}
