package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Words in the world: billboard text turned to the camera. The "alt" font is the standard Galactic alphabet. */
final class VfxText {
    static final Style ALT_STYLE = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt"));
    static final Style BOLD_STYLE = Style.EMPTY.withBold(true);

    private VfxText() {}

    /** Text in an incomprehensible language (drawn with Galactic symbols). */
    static Component alt(String s) {
        return Component.literal(s).withStyle(ALT_STYLE);
    }

    static Component bold(String s) {
        return Component.literal(s).withStyle(BOLD_STYLE);
    }

    static Component plain(String s) {
        return Component.literal(s);
    }

    static int argb(int a, int r, int g, int b) {
        return (Math.max(0, Math.min(255, a)) << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Draws a word at point pos (world). scale - the size of one "text unit" in blocks (0.03 ~ a letter of 0.27 block),
     * rollDeg - rotation in the screen plane, outline - the color of the offset underlay (alpha <= 4 - without it).
     */
    static void word(VfxCtx c, Component text, Vec3 pos, float scale, float rollDeg, int argb, int outline) {
        if ((argb >>> 24) < 10) {
            return; // with a very low alpha the font makes the color opaque
        }
        PoseStack pose = c.pose;
        pose.pushPose();
        pose.translate(pos.x - c.cam.x, pos.y - c.cam.y, pos.z - c.cam.z);
        pose.mulPose(c.camera.rotation());
        if (rollDeg != 0f) {
            pose.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        }
        pose.scale(-scale, -scale, scale);
        Font font = c.mc.font;
        float w = font.width(text);
        if ((outline >>> 24) >= 10) {
            pose.pushPose();
            pose.translate(1.0f, 1.0f, 0.0f);
            font.drawInBatch(text, -w / 2f, -4.5f, outline, false, pose.last().pose(), c.buffers,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        font.drawInBatch(text, -w / 2f, -4.5f, argb, false, pose.last().pose(), c.buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
