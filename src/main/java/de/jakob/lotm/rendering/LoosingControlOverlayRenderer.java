package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class LoosingControlOverlayRenderer {

    private static final ResourceLocation VEINS = tex("veins");
    private static final ResourceLocation EYE = tex("eye");
    private static final ResourceLocation FIGURE = tex("figure");

    private static final String[] WHISPERS = {
            "let it in", "they are watching", "you are not you", "listen...", "it is under your skin",
            "SHED THE HUMAN", "closer", "do you hear them?", "the voices are right", "give in",
            "you were never in control", "something is wearing you", "LOOK BEHIND YOU", "it's so loud", "stop stop stop"
    };

    private static final RandomSource RANDOM = RandomSource.create();

    private static float intensity;
    private static float clock;
    private static float heartPhase;
    private static float heart;
    private static float flash;
    private static int nextWhisperSound = 200;
    private static int figureAge = -1;
    private static float figureX;
    private static boolean figureLeft;
    private static final List<Eye> EYES = new ArrayList<>();
    private static final List<Whisper> TEXTS = new ArrayList<>();

    private record Eye(float x, float y, float size, int life, int[] age) {}

    private record Whisper(String text, float x, float y, int life, int[] age, boolean obfuscated) {}

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/insanity/" + name + ".png");
    }


    public static float intensity() {
        return intensity;
    }

    public static float clock() {
        return clock;
    }

    public static float heart() {
        return heart;
    }

    public static float flash() {
        return flash;
    }

    private static boolean losingControl(LocalPlayer player) {
        return player.hasEffect(ModEffects.LOOSING_CONTROL);
    }

    private static float target(LocalPlayer player) {
        float sanity = player.getData(ModAttachments.SANITY_COMPONENT.get()).getSanity();
        float t = Mth.clamp((0.6F - sanity) / 0.6F, 0, 1);
        t = t * (0.6F + 0.4F * t);
        if (losingControl(player)) t = Math.max(t, 0.75F) + 0.2F;
        return Mth.clamp(t, 0, 1);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;

        float goal = player.isSpectator() ? 0 : target(player);
        intensity += (goal - intensity) * (goal > intensity ? 0.02F : 0.05F);
        if (intensity < 0.002F) intensity = 0;
        clock += 0.05F;

        float bpm = 60 + 110 * intensity;
        float before = heartPhase;
        heartPhase += bpm / 60F / 20F;
        if (heartPhase >= 1) heartPhase -= 1;
        boolean beat = before > heartPhase;
        heart = (float) (Math.exp(-heartPhase * 9) + 0.6 * Math.exp(-Math.abs(heartPhase - 0.22) * 14));
        heart = Mth.clamp(heart, 0, 1);
        flash *= 0.6F;

        if (intensity < 0.05F) {
            EYES.clear();
            TEXTS.clear();
            figureAge = -1;
            return;
        }

        if (beat && intensity > 0.25F) {
            local(mc, SoundEvents.WARDEN_HEARTBEAT, 0.25F + 0.75F * intensity, 0.9F + 0.2F * intensity);
        }

        if (--nextWhisperSound <= 0) {
            nextWhisperSound = (int) Mth.lerp(intensity, 400, 70) + RANDOM.nextInt(80);
            SoundEvent[] pool = {SoundEvents.AMBIENT_CAVE.value(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundEvents.SOUL_ESCAPE.value(),
                    SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS.value(), SoundEvents.WARDEN_NEARBY_CLOSE};
            SoundEvent sound = pool[RANDOM.nextInt(intensity > 0.6F ? pool.length : 3)];
            double a = RANDOM.nextDouble() * Math.PI * 2;
            mc.level.playLocalSound(player.getX() + Math.cos(a) * 3, player.getEyeY(), player.getZ() + Math.sin(a) * 3,
                    sound, SoundSource.AMBIENT, 0.25F + 0.5F * intensity, 0.5F + RANDOM.nextFloat() * 0.4F, false);
        }

        if (intensity > 0.4F && EYES.size() < 1 + (int) (intensity * 5) && RANDOM.nextFloat() < 0.01F + 0.05F * intensity) {
            float side = RANDOM.nextFloat();
            float x = side < 0.5F ? RANDOM.nextFloat() * 0.2F : 0.8F + RANDOM.nextFloat() * 0.2F;
            EYES.add(new Eye(x, 0.08F + RANDOM.nextFloat() * 0.84F, 0.5F + RANDOM.nextFloat() * 0.9F, 40 + RANDOM.nextInt(80), new int[]{0}));
        }
        EYES.removeIf(e -> ++e.age()[0] > e.life());

        if (figureAge < 0 && intensity > 0.6F && RANDOM.nextFloat() < 0.002F + 0.006F * intensity) {
            figureAge = 0;
            figureLeft = RANDOM.nextBoolean();
            figureX = 0.03F + RANDOM.nextFloat() * 0.12F;
            local(mc, SoundEvents.AMBIENT_CAVE.value(), 0.6F, 0.5F);
        }
        if (figureAge >= 0 && ++figureAge > 46) {
            figureAge = -1;
            if (RANDOM.nextFloat() < 0.5F) flash = 1;
        }

        if (losingControl(player) && TEXTS.size() < 6 && RANDOM.nextFloat() < 0.08F) {
            int whisper = RANDOM.nextInt(WHISPERS.length);
            TEXTS.add(new Whisper(de.jakob.lotm.util.LotmText.t("lotmcraft.whisper." + whisper, WHISPERS[whisper]), 0.1F + RANDOM.nextFloat() * 0.8F,
                    0.15F + RANDOM.nextFloat() * 0.7F, 20 + RANDOM.nextInt(40), new int[]{0}, RANDOM.nextFloat() < 0.25F));
        }
        TEXTS.removeIf(w -> ++w.age()[0] > w.life());

        if (intensity > 0.85F && RANDOM.nextFloat() < 0.004F) flash = 1;
    }

    private static void local(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        LocalPlayer p = mc.player;
        mc.level.playLocalSound(p.getX(), p.getEyeY(), p.getZ(), sound, SoundSource.AMBIENT, volume, pitch, false);
    }


    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (intensity <= 0) return;
        float t = clock + (float) event.getPartialTick() * 0.05F;
        float sway = intensity * intensity;
        event.setRoll(event.getRoll() + Mth.sin(t * 0.6F) * 4.5F * sway + Mth.sin(t * 2.3F) * 1.2F * sway);
        event.setPitch(event.getPitch() + Mth.sin(t * 0.43F) * 1.5F * sway);
        event.setYaw(event.getYaw() + Mth.sin(t * 0.37F) * 1.5F * sway);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && losingControl(mc.player)) {
            event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5F) * 1.6F * intensity);
            event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5F) * 0.8F * intensity);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (intensity <= 0) return;
        event.setFOV(event.getFOV() * (1 + 0.05 * intensity * heart + 0.03 * intensity * Math.sin(clock * 0.8)));
    }


    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "loosing_control_overlay"),
                (guiGraphics, deltaTracker) -> renderOverlay(guiGraphics));
    }

    private static void renderOverlay(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || intensity < 0.05F || mc.options.hideGui) return;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        float veins = Mth.clamp((intensity - 0.2F) / 0.6F, 0, 1);
        if (veins > 0) {
            float grow = 1.12F - 0.12F * veins - 0.02F * heart;
            int vw = (int) (w * grow), vh = (int) (h * grow);
            RenderSystem.setShaderColor(0.42F + 0.25F * heart, 0.02F, 0.04F, veins * (0.55F + 0.45F * heart));
            g.blit(VEINS, (w - vw) / 2, (h - vh) / 2, vw, vh, 0, 0, 512, 288, 512, 288);
        }

        for (Eye e : EYES) {
            int age = e.age()[0];
            int frame;
            if (age < 6) frame = age / 2;
            else if (age > e.life() - 6) frame = Math.max(0, (e.life() - age) / 2);
            else frame = (age % 50 > 46) ? 0 : 3;
            float ew = 22 * e.size(), eh = 11 * e.size();
            float lookX = (0.5F - e.x()) * 4;
            RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(intensity * 1.2F, 0, 0.95F));
            g.blit(EYE, (int) (e.x() * w - ew / 2 + lookX), (int) (e.y() * h - eh / 2), (int) ew, (int) eh,
                    frame * 64, 0, 64, 32, 256, 32);
        }

        if (figureAge >= 0) {
            float a = figureAge < 12 ? figureAge / 12F : 1;
            float jitter = (RANDOM.nextFloat() - 0.5F) * 2;
            int fh = (int) (h * 0.62F), fw = fh / 2;
            int fx = (int) (figureLeft ? figureX * w : w - figureX * w - fw);
            RenderSystem.setShaderColor(1, 1, 1, 0.85F * a);
            g.blit(FIGURE, (int) (fx + jitter), h - fh + 4, fw, fh, 0, 0, 64, 128, 64, 128);
        }

        RenderSystem.setShaderColor(1, 1, 1, 1);

        Font font = mc.font;
        for (Whisper t : TEXTS) {
            int age = t.age()[0];
            float a = Math.min(1, Math.min(age / 5F, (t.life() - age) / 8F)) * (0.6F + 0.4F * RANDOM.nextFloat());
            int alpha = (int) (Mth.clamp(a, 0, 1) * 230);
            if (alpha < 8) continue;
            Component text = Component.literal(t.text()).withStyle(t.obfuscated() && age % 10 < 5 ? ChatFormatting.OBFUSCATED : ChatFormatting.ITALIC);
            float sx = t.x() * w + (RANDOM.nextFloat() - 0.5F) * 2.5F, sy = t.y() * h + (RANDOM.nextFloat() - 0.5F) * 2.5F;
            g.pose().pushPose();
            g.pose().translate(sx, sy, 0);
            float s = 0.9F + 0.5F * (age / (float) t.life());
            g.pose().scale(s, s, 1);
            int color = (alpha << 24) | (t.text().equals(t.text().toUpperCase(Locale.ROOT)) ? 0xC0101A : 0xB8A8A0);
            g.drawString(font, text, -font.width(text) / 2, 0, color, false);
            g.pose().popPose();
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
