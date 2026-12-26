package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ClientPuppetTimerCache;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ArsenalOfDawnAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.SupernaturalResistanceAbility;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.gamerule.ClientGameruleCache;
import de.jakob.lotm.gui.custom.introspect.WoundsTabPanel;
import de.jakob.lotm.rendering.moon.MoonHud;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.ClientConfig;
import de.jakob.lotm.util.data.ClientLuckPerceptionCache;
import de.jakob.lotm.util.data.ClientSacrificeCache;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class StatusPanelRenderer {

    private static final ResourceLocation GRIEFING_ICON =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/griefing_icon.png");
    private static final ResourceLocation FOOD_ICON = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation ARMOR_ICON = ResourceLocation.withDefaultNamespace("hud/armor_full");
    private static final ResourceLocation AIR_ICON = ResourceLocation.withDefaultNamespace("hud/air");
    private static final ResourceLocation RESISTANCE_ICON =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/abilities/passive/supernatural_resistance_ability.png");
    private static final ResourceLocation DANGER_PREMONITION_ICON =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/danger_premonition.png");

    public static final HashSet<String> activeToggleAbilities = new HashSet<>();
    public static final HashSet<UUID> activeDangerPremonition = new HashSet<>();

    private static float smoothSpirit = -1f;
    private static float smoothSanity = -1f;
    private static float smoothHealth = -1f;
    private static float smoothAbsorption = 0f;
    private static float smoothMental = -1f;
    private static float portraitYaw = 0f;
    private static float smoothLuckAlpha = 0f;


    private static final int ORIGIN_X = 6;
    private static final int ORIGIN_Y = 6;
    private static final int MEDALLION_SIZE = 22;
    private static final int PORTRAIT_W = 40;
    private static final int PORTRAIT_H = 46;
    private static final int TUBE_W = 110;
    private static final int TUBE_H = 14;
    private static final int DIAL_SIZE = 28;
    private static final int SOCKET_SIZE = 22;
    private static final int SOCKET_STEP = 24;
    private static final int PUPPET_TUBE_W = 92;
    private static final int PUPPET_TUBE_H = 10;
    private static final int PUPPET_ROW_SPACE = PUPPET_TUBE_H + 3;
    private static final int WOUND_DOLL_H = 34;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isDeadOrDying()) {
            ClientSacrificeCache.resetSacrificeDuration();
            return;
        }
        ClientSacrificeCache.tickDown();
        ClientPuppetTimerCache.tickDown();
    }

    // The portrait HUD draws health, food, armor and air itself
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onVitalsLayer(RenderGuiLayerEvent.Pre event) {
        ResourceLocation name = event.getName();
        if (!name.equals(VanillaGuiLayers.PLAYER_HEALTH) && !name.equals(VanillaGuiLayers.FOOD_LEVEL)
                && !name.equals(VanillaGuiLayers.ARMOR_LEVEL) && !name.equals(VanillaGuiLayers.AIR_LEVEL)) return;
        if (!ClientConfig.PORTRAIT_HUD.get()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ClientBeyonderCache.isBeyonder(mc.player.getUUID())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAirLayer(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.AIR_LEVEL)) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getAirSupply() >= mc.player.getMaxAirSupply()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "status_panel"),
                StatusPanelRenderer::render);
    }

    private static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;

        UUID id = mc.player.getUUID();
        if (!ClientBeyonderCache.isBeyonder(id)) {
            smoothSpirit = -1f;
            smoothSanity = -1f;
            smoothHealth = -1f;
            smoothAbsorption = 0f;
            smoothMental = -1f;
            smoothLuckAlpha = 0f;
            ClientPuppetTimerCache.clear();
            return;
        }

        String pathway = ClientBeyonderCache.getPathway(id);
        int sequence = ClientBeyonderCache.getSequence(id);
        int color = HudTheme.pathwayColor(pathway);
        float time = HudTheme.time(mc, dt);
        float smooth = HudTheme.smoothFactor(dt.getRealtimeDeltaTicks(), 0.8f);


        float max = BeyonderData.getMaxSpirituality(pathway, sequence, mc.player);
        float spiritTarget = max > 0 ? HudTheme.clamp01(ClientBeyonderCache.getSpirituality(id) / max) : 0f;
        // Spirituality Deceit: the bar shows what the Mentor of Deceit wants it to show
        spiritTarget = de.jakob.lotm.rendering.error.ErrorDeceitDisplay.deceiveSpirituality(spiritTarget, time);
        smoothSpirit = smoothSpirit < 0 ? spiritTarget : smoothSpirit + (spiritTarget - smoothSpirit) * smooth;
        if (Math.abs(smoothSpirit - spiritTarget) < 0.002f) smoothSpirit = spiritTarget;

        float sanityTarget = HudTheme.clamp01(mc.player.getData(ModAttachments.SANITY_COMPONENT.get()).getSanity());
        sanityTarget = de.jakob.lotm.rendering.error.ErrorDeceitDisplay.deceiveSanity(sanityTarget);
        smoothSanity = smoothSanity < 0 ? sanityTarget : smoothSanity + (sanityTarget - smoothSanity) * smooth;
        if (Math.abs(smoothSanity - sanityTarget) < 0.002f) smoothSanity = sanityTarget;

        boolean portraitHud = ClientConfig.PORTRAIT_HUD.get();
        boolean wounds = ClientGameruleCache.isPermanentWoundsEnabled;

        float mentalTarget = HudTheme.clamp01(Wounds.get(mc.player).mentalHealth() / WoundData.MAX_MENTAL_HEALTH);
        boolean mental = wounds && Wounds.canSeeMental(pathway, sequence, true) && mentalTarget < 1f;
        if (mental) {
            smoothMental = smoothMental < 0 ? mentalTarget : smoothMental + (mentalTarget - smoothMental) * smooth;
            if (Math.abs(smoothMental - mentalTarget) < 0.002f) smoothMental = mentalTarget;
        } else {
            smoothMental = -1f;
        }

        float dialAlpha = 0f;
        int toggleX = -1;
        int toggleY = 0;
        int tubeX;
        int fuseY;
        int griefX;
        int griefY;
        int rowY;

        if (portraitHud) {
            float maxHealth = Math.max(1f, mc.player.getMaxHealth());
            float absorption = mc.player.getAbsorptionAmount();
            float healthScale = Math.max(maxHealth, mc.player.getHealth() + absorption);
            float healthTarget = HudTheme.clamp01(mc.player.getHealth() / healthScale);
            float absorptionTarget = HudTheme.clamp01(absorption / healthScale);
            smoothHealth = smoothHealth < 0 ? healthTarget : smoothHealth + (healthTarget - smoothHealth) * smooth;
            if (Math.abs(smoothHealth - healthTarget) < 0.002f) smoothHealth = healthTarget;
            smoothAbsorption += (absorptionTarget - smoothAbsorption) * smooth;
            if (Math.abs(smoothAbsorption - absorptionTarget) < 0.002f) smoothAbsorption = absorptionTarget;

            int top = 14;
            renderPortrait(g, mc, ORIGIN_X, top, smooth);
            renderMedallion(g, mc, 2, top + PORTRAIT_H - MEDALLION_SIZE, MEDALLION_SIZE, sequence, time);

            int healthX = ORIGIN_X + PORTRAIT_W + 3;
            int healthY = top + 6;
            int statY = healthY + TUBE_H + 4;

            HudWidgets.drawSplitTube(g, healthX, healthY, TUBE_W, TUBE_H, smoothHealth, 0xFFD0202E,
                    smoothAbsorption, 0xFFF5C542, time, smoothHealth * healthScale / maxHealth < 0.2f);
            Component health = Component.literal(String.valueOf(Mth.ceil(mc.player.getHealth())))
                    .append(Component.literal(absorption > 0 ? "+" + Mth.ceil(absorption) : "").withColor(0xF5C542))
                    .append("/" + Mth.ceil(maxHealth));
            drawCentered(g, mc, health, healthX, healthY, TUBE_W, TUBE_H);

            int statX = healthX + 4;
            RenderSystem.enableBlend();

            String food = String.valueOf(mc.player.getFoodData().getFoodLevel());
            g.drawString(mc.font, food, statX, statY + 1, HudTheme.PARCHMENT, true);
            statX += mc.font.width(food);
            int saturation = Math.round(mc.player.getFoodData().getSaturationLevel());
            if (saturation > 0) {
                String sat = "+" + saturation;
                g.drawString(mc.font, sat, statX, statY + 1, 0xFFF5C542, true);
                statX += mc.font.width(sat);
            }
            statX += 2;
            if ("moon".equals(pathway) && sequence <= 7) {
                MoonHud.drop(g, statX + 1, statY, 2);
            } else {
                g.blitSprite(FOOD_ICON, statX, statY, 9, 9);
            }
            statX += 17;

            int air = mc.player.getAirSupply();
            int maxAir = mc.player.getMaxAirSupply();
            if (air < maxAir) {
                String bubbles = String.valueOf(Mth.ceil(Math.max(0, air) * 10.0 / maxAir));
                g.drawString(mc.font, bubbles, statX, statY + 1, HudTheme.PARCHMENT, true);
                statX += mc.font.width(bubbles) + 2;
                g.blitSprite(AIR_ICON, statX, statY, 9, 9);
                statX += 17;
            }

            if (mc.player.getArmorValue() > 0) {
                String armor = String.valueOf(mc.player.getArmorValue());
                g.drawString(mc.font, armor, statX, statY + 1, HudTheme.PARCHMENT, true);
                statX += mc.font.width(armor) + 2;
                g.blitSprite(ARMOR_ICON, statX, statY, 9, 9);
                statX += 17;
            }

            float supernatural = "twilight_giant".equals(pathway) && sequence <= 8 ? SupernaturalResistanceAbility.reduction(sequence) : 0f;
            float armorReduction = ArsenalOfDawnAbility.armorReduction(mc.player);
            if (supernatural > 0 || armorReduction > 0) {
                float total = 1f - (1f - supernatural) * (1f - armorReduction);
                String reduction = Math.round(total * 100) + "%";
                g.drawString(mc.font, reduction, statX, statY + 1, HudTheme.PARCHMENT, true);
                statX += mc.font.width(reduction) + 2;
                g.blit(RESISTANCE_ICON, statX, statY, 0, 0, 9, 9, 9, 9);
            }

            tubeX = ORIGIN_X;
            int tubeH = 12;
            int tubeY = top + PORTRAIT_H + 3;
            HudWidgets.drawTube(g, tubeX, tubeY, TUBE_W, tubeH, smoothSpirit, color, time, smoothSpirit < 0.2f);
            drawCentered(g, mc, Math.round(spiritTarget * 100) + "%", tubeX, tubeY, TUBE_W, tubeH);
            fuseY = tubeY + tubeH + 2;
            int belowY = fuseY + 3;

            if (sanityTarget <= 0.99f || smoothSanity <= 0.99f) {
                dialAlpha = HudTheme.smoothstep((1 - smoothSanity) / 0.05f);
                int dialX = healthX + TUBE_W + 4;
                int dialY = healthY + TUBE_H / 2 - DIAL_SIZE / 2;
                HudWidgets.drawDial(g, dialX, dialY, DIAL_SIZE, smoothSanity, time, dialAlpha);
            }

            griefX = healthX + TUBE_W + 2 + Math.round((DIAL_SIZE + 4) * dialAlpha);
            griefY = healthY + (statY + 9 - healthY - SOCKET_SIZE) / 2;

            rowY = belowY;
            if (mental) {
                renderMental(g, mc, ORIGIN_X + 2, belowY, mentalTarget, time);
                rowY = belowY + PUPPET_ROW_SPACE;
            }
            if (wounds) {
                renderWoundDoll(g, mc, 26, rowY, pathway, sequence);
                toggleX = 40;
                toggleY = rowY;
                int toggles = activeToggleAbilities.size() + (activeDangerPremonition.contains(id) ? 1 : 0);
                int toggleRows = (toggles + 2) / 3;
                rowY += Math.max(WOUND_DOLL_H, toggleRows * SOCKET_STEP) + 4;
            }
        } else {
            smoothHealth = -1f;
            smoothAbsorption = 0f;

            tubeX = ORIGIN_X + 28 - 6;
            int tubeH = 12;
            int tubeY = ORIGIN_Y + (28 - tubeH) / 2;
            fuseY = tubeY + tubeH + 2;

            HudWidgets.drawTube(g, tubeX, tubeY, TUBE_W, tubeH, smoothSpirit, color, time, smoothSpirit < 0.2f);

            renderMedallion(g, mc, ORIGIN_X, ORIGIN_Y, 28, sequence, time);

            if (sanityTarget <= 0.99f || smoothSanity <= 0.99f) {
                dialAlpha = HudTheme.smoothstep((1 - smoothSanity) / 0.05f);
                int dialX = tubeX + TUBE_W - 8;
                int dialY = ORIGIN_Y + (28 - DIAL_SIZE) / 2;
                HudWidgets.drawDial(g, dialX, dialY, DIAL_SIZE, smoothSanity, time, dialAlpha);
            }

            griefX = tubeX + TUBE_W + 2 + Math.round((DIAL_SIZE - 8) * dialAlpha);
            griefY = ORIGIN_Y + (28 - SOCKET_SIZE) / 2;

            rowY = ORIGIN_Y + 28 + 3;
            if (mental) {
                renderMental(g, mc, ORIGIN_X + 2, rowY, mentalTarget, time);
                rowY += PUPPET_ROW_SPACE;
            }
            if (wounds) {
                renderWoundDoll(g, mc, 20, rowY, pathway, sequence);
                rowY += WOUND_DOLL_H + 4;
            }
        }

        if (BeyonderData.isGriefingEnabled(mc.player)) {
            HudWidgets.blitFull(g, HudTheme.SOCKET, griefX, griefY, SOCKET_SIZE, SOCKET_SIZE);
            int iconSize = Math.round(SOCKET_SIZE * 0.62f);
            int off = (SOCKET_SIZE - iconSize) / 2;
            HudWidgets.drawIcon(g, GRIEFING_ICON, griefX + off, griefY + off, iconSize);
        }

        renderFuse(g, tubeX + 4, fuseY, TUBE_W - 8, time);


        if (ClientPuppetTimerCache.isActive()) {
            renderPuppetTimer(g, mc, ORIGIN_X + 2, rowY, time, dt.getGameTimeDeltaPartialTick(false));
            rowY += PUPPET_ROW_SPACE;
        }

        smoothLuckAlpha += ((ClientLuckPerceptionCache.isActive() ? 1f : 0f) - smoothLuckAlpha) * smooth;
        if (smoothLuckAlpha < 0.01f) smoothLuckAlpha = 0f;
        if (smoothLuckAlpha > 0f) {
            HudWidgets.drawLuckChip(g, mc.font, ORIGIN_X + 2, rowY,
                    ClientLuckPerceptionCache.getSelfLuck(), time, smoothLuckAlpha);
            rowY += Math.round((HudWidgets.LUCK_CHIP_H + 3) * smoothLuckAlpha);
        }

        boolean dangerPremonition = activeDangerPremonition.contains(id);
        if (toggleX >= 0) {
            renderToggles(g, toggleX, toggleY, color, time, dangerPremonition, 3);
        } else {
            renderToggles(g, ORIGIN_X, rowY, color, time, dangerPremonition, 0);
        }
    }

    private static void renderPuppetTimer(GuiGraphics g, Minecraft mc, int x, int y, float time, float partial) {
        float[] data = ClientPuppetTimerCache.getLongest();
        if (data == null) return;

        float total = data[0];
        float remaining = Math.max(0f, data[1] - partial);
        float fill = HudTheme.clamp01(1f - remaining / total);
        boolean finishing = remaining / total < 0.1f;

        HudWidgets.drawTube(g, x, y, PUPPET_TUBE_W, PUPPET_TUBE_H, fill, HudTheme.MARIONETTE_ACCENT, time, finishing);

        int seconds = (int) Math.ceil(remaining / 20f);
        String label = String.format("%d:%02d", seconds / 60, seconds % 60);
        int count = ClientPuppetTimerCache.count();
        if (count > 1) label += " x" + count;

        int textY = y + (PUPPET_TUBE_H - mc.font.lineHeight) / 2 + 1;
        g.drawString(mc.font, label, x + PUPPET_TUBE_W + 4, textY, HudTheme.PARCHMENT, true);
    }

    private static void renderPortrait(GuiGraphics g, Minecraft mc, int x, int y, float smooth) {
        HudWidgets.drawFrame(g, x, y, PORTRAIT_W, PORTRAIT_H);

        LocalPlayer player = mc.player;
        // turn the portrait towards the direction the player is moving in
        Vec3 motion = player.getDeltaMovement();
        float target = 0f;
        if (motion.x * motion.x + motion.z * motion.z > 1.0E-4) {
            float moveYaw = (float) Math.toDegrees(Math.atan2(-motion.x, motion.z));
            target = Mth.wrapDegrees(moveYaw - player.getYRot());
        }
        portraitYaw += Mth.wrapDegrees(target - portraitYaw) * smooth;
        portraitYaw = Mth.wrapDegrees(portraitYaw);

        int x1 = x + 3;
        int y1 = y + 3;
        int x2 = x + PORTRAIT_W - 3;
        int y2 = y + PORTRAIT_H - 3;

        float size = Math.max(player.getBbHeight(), player.getBbWidth() * 1.2f);
        float scale = Mth.clamp((y2 - y1) * 0.78f / Math.max(0.3f, size), 4f, 120f) / player.getScale();

        float bodyRot = player.yBodyRot;
        float bodyRotO = player.yBodyRotO;
        float yRot = player.getYRot();
        float xRot = player.getXRot();
        float headRot = player.yHeadRot;
        float headRotO = player.yHeadRotO;

        float yaw = 180f + portraitYaw;
        player.yBodyRot = yaw;
        player.yBodyRotO = yaw;
        player.setYRot(yaw);
        player.setXRot(0);
        player.yHeadRot = yaw;
        player.yHeadRotO = yaw;

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX((float) (-Math.PI / 18));
        pose.mul(camera);
        Vector3f translate = new Vector3f(0, player.getBbHeight() / 2f + 0.0625f * player.getScale(), 0);

        g.enableScissor(x1, y1, x2, y2);
        try {
            InventoryScreen.renderEntityInInventory(g, (x1 + x2) / 2f, (y1 + y2) / 2f, scale, translate, pose, camera, player);
        } finally {
            g.disableScissor();
            player.yBodyRot = bodyRot;
            player.yBodyRotO = bodyRotO;
            player.setYRot(yRot);
            player.setXRot(xRot);
            player.yHeadRot = headRot;
            player.yHeadRotO = headRotO;
        }
    }

    private static void drawCentered(GuiGraphics g, Minecraft mc, String text, int x, int y, int w, int h) {
        drawCentered(g, mc, Component.literal(text), x, y, w, h);
    }

    private static void drawCentered(GuiGraphics g, Minecraft mc, Component text, int x, int y, int w, int h) {
        int tx = x + (w - mc.font.width(text)) / 2;
        int ty = y + (h - mc.font.lineHeight) / 2 + 1;
        g.pose().pushPose();
        g.pose().translate(0, 0, 50);
        g.drawString(mc.font, text, tx, ty, HudTheme.PARCHMENT, true);
        g.pose().popPose();
    }

    private static void renderWoundDoll(GuiGraphics g, Minecraft mc, int cx, int top, String pathway, int sequence) {
        WoundsTabPanel.renderBody(g, Wounds.get(mc.player), Wounds.canSeeInternal(pathway, sequence, true), cx, top + 1, 1);
    }

    private static void renderMental(GuiGraphics g, Minecraft mc, int x, int y, float target, float time) {
        HudWidgets.drawTube(g, x, y, PUPPET_TUBE_W, PUPPET_TUBE_H, smoothMental, 0xFFB565D9, time, smoothMental < 0.2f);
        drawCentered(g, mc, Math.round(target * 100) + "%", x, y, PUPPET_TUBE_W, PUPPET_TUBE_H);
    }

    private static void renderMedallion(GuiGraphics g, Minecraft mc, int x, int y, int size, int sequence, float time) {

        HudWidgets.blitRotated(g, HudTheme.MEDALLION_COG, x, y, size, size,
                time * 0.8f, 0xFFFFFFFF);
        HudWidgets.blitFull(g, HudTheme.MEDALLION, x, y, size, size);

        String text = String.valueOf(sequence);
        int tw = mc.font.width(text);
        int tx = x + (size - tw) / 2;
        int ty = y + (size - mc.font.lineHeight) / 2 + 1;
        g.drawString(mc.font, text, tx, ty, HudTheme.PARCHMENT, true);
    }

    private static void renderFuse(GuiGraphics g, int x, int y, int width, float time) {
        int total = ClientSacrificeCache.getTotalTicks();
        int remaining = ClientSacrificeCache.getRemainingTicks();
        if (total <= 0 || remaining <= 0) return;

        float frac = HudTheme.clamp01((float) remaining / total);
        int burn = Math.max(1, Math.round(width * frac));


        g.fill(x, y, x + burn, y + 2, 0xFF8A6A3A);
        g.fill(x, y, x + burn, y + 1, 0xFFB8893B);


        int sx = x + burn;
        float flick = 0.6f + 0.4f * (float) Math.abs(Math.sin(time * 1.7f) * Math.sin(time * 0.6f + 2f));
        g.fill(sx - 3, y - 1, sx + 2, y + 3, HudTheme.withAlpha(HudTheme.EMBER, 0.35f * flick));
        g.fill(sx - 1, y - 1, sx + 1, y + 3, HudTheme.withAlpha(HudTheme.EMBER_BRIGHT, flick));
        g.fill(sx - 1, y, sx, y + 2, 0xFFFFF2C0);


        for (int i = 0; i < 3; i++) {
            float p = HudTheme.frac(time * 0.05f + i * 0.33f);
            int px = sx + (int) (Math.sin(i * 12.9f + time * 0.2f) * 3f);
            int py = y - 1 - (int) (p * 6f);
            g.fill(px, py, px + 1, py + 1, HudTheme.withAlpha(HudTheme.EMBER_BRIGHT, 1f - p));
        }
    }

    private static void renderToggles(GuiGraphics g, int startX, int y, int ringColor, float time,
                                      boolean dangerPremonition, int perRow) {
        if (activeToggleAbilities.isEmpty() && !dangerPremonition) return;

        int x = startX;
        int count = 0;

        if (dangerPremonition) {
            renderDangerPremonition(g, x, y, time);
            x += SOCKET_STEP;
            count++;
        }

        List<String> ids = new ArrayList<>(activeToggleAbilities);
        ids.sort(String::compareTo);

        for (String abilityId : ids) {
            Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
            if (ability == null) continue;

            if (perRow > 0 && count > 0 && count % perRow == 0) {
                x = startX;
                y += SOCKET_STEP;
            }

            HudWidgets.drawSocket(g, x, y, SOCKET_SIZE, ability.getTextureLocation(), ringColor, time);
            x += SOCKET_STEP;
            count++;
        }
    }

    private static void renderDangerPremonition(GuiGraphics g, int x, int y, float time) {
        HudWidgets.drawIcon(g, DANGER_PREMONITION_ICON, x, y, SOCKET_SIZE);
    }

    public static void clearCache() {
        activeToggleAbilities.clear();
        activeDangerPremonition.clear();
        ClientPuppetTimerCache.clear();
        ClientLuckPerceptionCache.clear();
        smoothSpirit = -1f;
        smoothSanity = -1f;
        smoothHealth = -1f;
        smoothAbsorption = 0f;
        smoothMental = -1f;
        portraitYaw = 0f;
        smoothLuckAlpha = 0f;
    }
}