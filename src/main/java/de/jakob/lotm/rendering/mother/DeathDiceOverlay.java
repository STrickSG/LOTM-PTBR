package de.jakob.lotm.rendering.mother;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class DeathDiceOverlay {
    private static final ResourceLocation DICE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/mother/trial_dice.png");
    private static final int MAX_SHOWN = 3;
    private static final float HOLD_SECONDS = 1.9f, FADE_SECONDS = 0.45f;
    private static final int HALF = 13;
    private static final int[] ROW_COLOR = {0xFFE8DCC0, 0xFFC9A6F0, 0xFF9FE0B0};

    private static final Quaternionf[] FACE = new Quaternionf[7];
    private static final Random RANDOM = new Random();
    private static final List<Roll> ROLLS = new ArrayList<>();

    static {
        FACE[1] = new Quaternionf();
        FACE[6] = new Quaternionf().rotateY(Mth.PI);
        FACE[2] = new Quaternionf().rotateY(Mth.HALF_PI);
        FACE[5] = new Quaternionf().rotateY(-Mth.HALF_PI);
        FACE[3] = new Quaternionf().rotateX(Mth.HALF_PI);
        FACE[4] = new Quaternionf().rotateX(-Mth.HALF_PI);
    }

    private DeathDiceOverlay() {
    }

    private static final class Roll {
        final String name;
        final int kind, value;
        final boolean shielded;
        final float rollSeconds;
        final long start = System.nanoTime();
        final Vector3f axis;
        final float turns;
        final Quaternionf settle;

        Roll(String name, int kind, int result, int rollTicks) {
            this.name = name;
            this.kind = Mth.clamp(kind, 0, 2);
            this.value = Mth.clamp(result % 10, 1, 6);
            this.shielded = result >= 10;
            this.rollSeconds = Math.max(0.6f, rollTicks / 20f);
            this.axis = new Vector3f(RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f).normalize();
            this.turns = 2.5f + RANDOM.nextFloat() * 1.5f;
            this.settle = new Quaternionf().rotateX(-0.42f).rotateY(0.5f + (RANDOM.nextFloat() - 0.5f) * 0.3f)
                    .mul(new Quaternionf(FACE[value]).conjugate());
        }

        float age() {
            return (System.nanoTime() - start) / 1.0e9f;
        }
    }

    public static void push(String targetName, int kind, int result, int rollTicks) {
        ROLLS.add(new Roll(targetName, kind, result, rollTicks));
        while (ROLLS.size() > MAX_SHOWN) ROLLS.remove(0);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (ROLLS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        int x = g.guiWidth() - 34;
        int y = 30;
        Iterator<Roll> it = ROLLS.iterator();
        while (it.hasNext()) {
            Roll roll = it.next();
            float age = roll.age();
            float total = roll.rollSeconds + HOLD_SECONDS + FADE_SECONDS;
            if (age > total) {
                it.remove();
                continue;
            }
            float alpha = age > roll.rollSeconds + HOLD_SECONDS ? 1f - (age - roll.rollSeconds - HOLD_SECONDS) / FADE_SECONDS : 1f;
            drawRoll(g, mc.font, roll, x, y, age, alpha);
            y += 64;
        }
    }

    private static void drawRoll(GuiGraphics g, Font font, Roll roll, int cx, int cy, float age, float alpha) {
        float t = Mth.clamp(age / roll.rollSeconds, 0f, 1f);
        float ease = 1f - (float) Math.pow(1f - t, 3);

        float drop = (1f - Math.min(1f, t * 2.2f));
        float yOffset = -drop * drop * 26f;
        float landed = Math.max(0f, age - roll.rollSeconds);
        float pulse = landed < 0.25f ? 1f + 0.18f * Mth.sin(landed / 0.25f * Mth.PI) : 1f;

        Quaternionf spin = new Quaternionf().rotateAxis((1f - ease) * roll.turns * Mth.TWO_PI, roll.axis.x, roll.axis.y, roll.axis.z);
        Quaternionf orientation = new Quaternionf(roll.settle).mul(spin);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy + yOffset, 400);
        pose.scale(pulse, pulse, pulse);

        if (landed > 0) {
            int glow = verdictColor(roll) & 0x00FFFFFF;
            float a = Math.min(1f, landed * 4f) * alpha * 0.55f;
            disc(g, 0, 0, HALF + 7, ((int) (a * 255) << 24) | glow);
        }

        RenderSystem.enableBlend();
        for (int face = 1; face <= 6; face++) {
            Quaternionf faceRot = new Quaternionf(orientation).mul(FACE[face]);
            Vector3f normal = faceRot.transform(new Vector3f(0, 0, 1));
            if (normal.z <= 0.001f) continue;
            float light = 0.58f + 0.42f * Math.max(0f, normal.dot(-0.35f, -0.62f, 0.7f) / 0.995f);
            pose.pushPose();
            pose.mulPose(faceRot);
            pose.translate(0, 0, HALF);
            g.setColor(light, light, light, alpha);
            g.blit(DICE, -HALF, -HALF, HALF * 2, HALF * 2, (face - 1) * 32, roll.kind * 32, 32, 32, 192, 96);
            pose.popPose();
        }
        g.setColor(1f, 1f, 1f, 1f);
        pose.popPose();

        int a = Mth.clamp((int) (alpha * 255), 8, 255) << 24;
        Component title = Component.translatable(switch (roll.kind) {
            case 1 -> "hud.lotmcraft.trial.losing_control";
            case 2 -> "hud.lotmcraft.trial.authority";
            default -> "hud.lotmcraft.trial.death";
        });
        drawRight(g, font, title, cx + 26, cy + HALF + 10, a | (ROW_COLOR[roll.kind] & 0xFFFFFF));
        drawRight(g, font, Component.literal(roll.name), cx + 26, cy + HALF + 20, a | 0xBFBFBF);
        if (landed > 0) {
            int va = Mth.clamp((int) (Math.min(1f, landed * 5f) * alpha * 255), 8, 255) << 24;
            drawRight(g, font, verdict(roll), cx - HALF - 8, cy - 4, va | (verdictColor(roll) & 0xFFFFFF));
        }
    }

    private static Component verdict(Roll roll) {
        boolean fatal = roll.kind == 2 ? roll.value < 6 : roll.value == 1;
        if (roll.value == 6) return Component.translatable(roll.kind == 1 ? "hud.lotmcraft.trial.unshaken" : "hud.lotmcraft.trial.spared");
        if (fatal && roll.shielded) return Component.translatable("hud.lotmcraft.trial.resisted");
        if (fatal) return Component.translatable(roll.kind == 1 ? "hud.lotmcraft.trial.shattered" : "hud.lotmcraft.trial.dead");
        int percent = (6 - roll.value) * 20;
        return Component.translatable(roll.kind == 1 ? "hud.lotmcraft.trial.sanity_loss" : "hud.lotmcraft.trial.life_loss", percent);
    }

    private static int verdictColor(Roll roll) {
        if (roll.value == 6) return 0xFF9FE6A8;
        boolean fatal = roll.kind == 2 ? roll.value < 6 : roll.value == 1;
        if (fatal && !roll.shielded) return roll.kind == 1 ? 0xFFB070FF : 0xFFE23A3A;
        return roll.kind == 1 ? 0xFFC9A6F0 : 0xFFE8B070;
    }

    private static void drawRight(GuiGraphics g, Font font, Component text, int right, int y, int color) {
        g.drawString(font, text, right - font.width(text), y, color, true);
    }

    private static void disc(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            float falloff = 1f - Math.abs(dy) / (float) (radius + 1);
            int half = (int) Math.round(Math.sqrt((double) radius * radius - (double) dy * dy));
            int a = (int) (((color >>> 24) & 0xFF) * falloff);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, (a << 24) | (color & 0xFFFFFF));
        }
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_trial_dice"), DeathDiceOverlay::render);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ROLLS.clear();
    }
}
