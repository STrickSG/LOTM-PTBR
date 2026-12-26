package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.acting.method.ActingText;
import de.jakob.lotm.beyonders.acting.method.client.ClientActingState;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toServer.*;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.ClientCorruptionCache;
import de.jakob.lotm.util.data.*;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityId;
import de.jakob.lotm.util.helper.ClientTeamData;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;
import de.jakob.lotm.gamerule.ClientGameruleCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import de.jakob.lotm.util.LotmText;

public class IntrospectScreen extends AbstractContainerScreen<IntrospectMenu> {

    // =====================================================================================
    //  Sprites
    // =====================================================================================
    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/" + name);
    }

    private static final ResourceLocation SPR_FRAME = sprite("frame");
    private static final ResourceLocation SPR_DRAWER = sprite("drawer");
    private static final ResourceLocation SPR_NAMEPLATE = sprite("nameplate");
    private static final ResourceLocation SPR_COUNTER = sprite("counter_plate");
    private static final ResourceLocation SPR_DIVIDER = sprite("divider");
    private static final ResourceLocation SPR_ICON_FRAME = sprite("icon_frame");
    private static final ResourceLocation SPR_ICON_SHADOW = sprite("icon_frame_shadow");
    private static final ResourceLocation SPR_ICON_GLOW = sprite("icon_frame_glow_mask");
    private static final ResourceLocation SPR_COG_LARGE = sprite("cog_large");
    private static final ResourceLocation SPR_COG_SMALL = sprite("cog_small");

    private static final ResourceLocation SPR_TUBE_FRAME = sprite("tube_frame");
    private static final ResourceLocation SPR_TUBE_GLASS = sprite("tube_glass");
    private static final ResourceLocation SPR_DIAL = sprite("dial");
    private static final ResourceLocation SPR_NEEDLE = sprite("needle");
    private static final ResourceLocation SPR_DIAL_GLASS = sprite("dial_glass");

    private static final ResourceLocation SPR_TAB_IDLE = sprite("tab_idle");
    private static final ResourceLocation SPR_TAB_HOVER = sprite("tab_hover");
    private static final ResourceLocation SPR_TAB_ACTIVE = sprite("tab_active");
    private static final ResourceLocation SPR_TAB_LOCKED = sprite("tab_locked");
    private static final ResourceLocation SPR_TAB_GLOW = sprite("tab_glow_mask");

    private static final ResourceLocation SPR_MINI_IDLE = sprite("mini_btn_idle");
    private static final ResourceLocation SPR_MINI_HOVER = sprite("mini_btn_hover");
    private static final ResourceLocation SPR_MINI_PRESSED = sprite("mini_btn_pressed");
    private static final ResourceLocation SPR_MINI_DISABLED = sprite("mini_btn_disabled");

    private static final ResourceLocation SPR_SLOT_IDLE = sprite("slot_idle");
    private static final ResourceLocation SPR_SLOT_HOVER = sprite("slot_hover");
    private static final ResourceLocation SPR_SLOT_DROP = sprite("slot_drop");
    private static final ResourceLocation SPR_SLOT_COPIED = sprite("slot_copied");
    private static final ResourceLocation SPR_SLOT_EMPTY = sprite("slot_empty");
    private static final ResourceLocation SPR_SLOT_RING = sprite("slot_ring_mask");

    private static final ResourceLocation SPR_LEVER_ON = sprite("lever_on");
    private static final ResourceLocation SPR_LEVER_OFF = sprite("lever_off");

    private static final ResourceLocation ICON_ABILITIES = sprite("icon_abilities");
    private static final ResourceLocation ICON_QUESTS = sprite("icon_quests");
    private static final ResourceLocation ICON_ACTING = sprite("icon_acting");
    private static final ResourceLocation ICON_MISSED = sprite("icon_missed");
    private static final ResourceLocation ICON_HONORIFIC = sprite("icon_honorific");
    private static final ResourceLocation ICON_ALLIES = sprite("icon_allies");
    private static final ResourceLocation ICON_APOTHEOSIS = sprite("icon_apotheosis");
    private static final ResourceLocation ICON_CORRUPTION = ICON_MISSED;
    private static final ResourceLocation ICON_WOUNDS = ICON_ACTING;

    private static final ResourceLocation ICON_ANCHORS = sprite("icon_anchors");
    private static final ResourceLocation ICON_CHARACTERISTICS = sprite("icon_characteristics");

    // =====================================================================================
    //  Palette (text)
    // =====================================================================================
    private static final int TEXT_HEADING = 0xFFF4D58A;   // pale brass
    private static final int TEXT_NORMAL = 0xFFE8CF94;
    private static final int TEXT_BODY = 0xFFD8D0BC;
    private static final int TEXT_DIM = 0xFF8C8672;
    private static final int TEXT_GOLD = 0xFFFFD470;
    private static final int FALLBACK_ACCENT = 0xD9A94F;

    private static final boolean SHOW_COGS = true;

    // =====================================================================================
    //  Main panel layout (relative to leftPos / topPos)
    // =====================================================================================
    private static final int PAD_X = 14;
    private static final int CONTENT_W = 164;

    private static final int ICON_FRAME_X = 114;
    private static final int ICON_FRAME_Y = 13;
    private static final int ICON_FRAME_SIZE = 64;

    private static final int SEQ_LABEL_Y = 15;
    private static final int SEQ_COUNTER_Y = 26;
    private static final int NAMEPLATE_Y = 47;
    private static final int NAMEPLATE_W = 94;
    private static final int NAMEPLATE_H = 30;

    private static final int DIV1_Y = 81;
    private static final int DIGEST_LABEL_Y = 87;
    private static final int TUBE_Y = 97;
    // a corrupção: tubo vinho logo abaixo da digestão (no lugar do mostrador ao lado da sanidade)
    private static final int CORRUPTION_LABEL_Y = 117;
    private static final int CORRUPTION_TUBE_Y = 127;
    private static final int DIV2_Y = 149;
    private static final int DIAL_Y = 154;
    private static final int DIV3_Y = 191;
    private static final int PASSIVE_LABEL_Y = 197;
    private static final int PASSIVE_SLOT_Y = 208;
    private static final int PASSIVE_COLS = 9;
    private static final int PASSIVE_ROWS = 2;
    private static final int BOTTOM_Y = 248;

    private static final int TUBE_W = 128;
    private static final int TUBE_H = 16;
    private static final int TUBE_LIQUID_X = 12;
    private static final int TUBE_LIQUID_Y = 4;
    private static final int TUBE_LIQUID_W = 104;
    private static final int TUBE_LIQUID_H = 8;

    // Side tabs
    private static final int TAB_W = 78;
    private static final int TAB_H = 20;

    // =====================================================================================
    //  State
    // =====================================================================================
    private final Inventory playerInventory;

    private boolean showAbilities = false;
    private boolean showAllAbilities = false;
    private boolean showSubAbilities = false;

    private boolean showQuests = false;

    private boolean showActing = false;
    private int actingScrollOffset = 0;
    private int maxActingScroll = 0;
    private int actingListTop = 0;

    private boolean showAllies = false;
    private boolean showAnchors = false;
    private boolean showCharacteristics = false;

    private boolean showCorruption = false;
    private boolean showWounds = false;
    private final WoundsTabPanel woundsPanel = new WoundsTabPanel();
    private final CorruptionTabPanel corruptionPanel = new CorruptionTabPanel();
    private boolean showCodex = false;
    private final CodexTabPanel codexPanel = new CodexTabPanel();
    private boolean showFaction = false;
    private final FactionTabPanel factionPanel = new FactionTabPanel();
    private float displayCorruption = 0f;

    private enum SidePanel {ABILITIES, QUESTS, ACTING, ALLIES, CORRUPTION, WOUNDS, ANCHORS, CHARACTERISTICS, CODEX, FACTION}

    private enum Tab {
        ABILITY_WHEEL,
        ABILITY_BAR,
        SHARED_ABILITIES,
        RECORDED_ABILITIES
    }

    private Tab currentTab = Tab.ABILITY_WHEEL;

    private EditBox allyNameInput;

    // Ally widgets are (re)built only when the data changes – not every frame.
    private final List<net.minecraft.client.gui.components.AbstractWidget> allyWidgets = new ArrayList<>();
    private String allyWidgetSignature = null;

    private PassiveAbility hoveredPassive = null;
    private float displaySanity = -1f;

    private final List<PassiveAbility> passiveAbilities = new ArrayList<>();
    private final List<Ability> availableAbilities = new ArrayList<>();
    private final List<SubAbilityEntry> subAbilityEntries = new ArrayList<>();
    private final List<Ability> abilityWheelSlots = new ArrayList<>();
    private final List<Integer> abilityWheelSubIndexes = new ArrayList<>();
    private final List<Ability> abilityBarSlots = new ArrayList<>();
    private final List<Boolean> abilityWheelIsCopied = new ArrayList<>();
    private final List<Boolean> abilityBarIsCopied = new ArrayList<>();
    private final List<Integer> abilityBarSubIndexes = new ArrayList<>();
    private final List<String> sharedWheelSlots = new ArrayList<>();
    private int abilityWheelIndex;
    private int abilityBarPage;
    private int abilityWheelCount = 1;
    private int draggedFromSharedWheelIndex = -1;
    private int draggedFromSharedPoolIndex = -1;
    private Ability draggedAbility = null;
    private int draggedSubIndex = -1;
    private int draggedFromWheelIndex = -1;
    private int draggedFromBarIndex = -1;
    private boolean draggedFromAvailable = false;
    // For copied-ability dragging: index in the copied list
    private int draggedFromCopiedIndex = -1;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    private static final int ABILITIES_PANEL_WIDTH = 120;
    private static final int ABILITIES_PANEL_HEIGHT = 115;
    private static final int ABILITY_WHEEL_HEIGHT = 100;
    // Ability bar: 2 rows x 5 columns (the old single row overlapped its own icons)
    private static final int BAR_COLS = 5;
    private static final int BAR_CELL_W = 22;
    private static final int BAR_CELL_H = 18;
    private static final int ABILITY_BAR_HEIGHT = 100;
    private static final int BAR_PAGE_SLOTS = 20;
    private static final int ABILITY_ICON_SIZE = 16;
    private static final int ABILITY_WHEEL_MAX = 24;
    private static final int ABILITY_BAR_MAX = AbilityBarHelper.MAX_SLOTS;
    private static final int SHARED_POOL_HEIGHT = 50;
    private static final int SHARED_WHEEL_HEIGHT = 60;

    // Height of the copied-abilities list panel (replaces the normal ABILITIES_PANEL when active)
    private static final int COPIED_PANEL_HEIGHT = 115;

    private static final int QUESTS_PANEL_WIDTH = 140;
    private static final int COMPLETED_QUESTS_HEIGHT = 80;
    private static final int ACTIVE_QUEST_HEIGHT = 140;
    private static final int QUEST_ITEM_SIZE = 16;

    private static final int ACTING_PANEL_WIDTH = 170;
    private static final int ACTING_PANEL_HEIGHT = 190;

    private static final int ALLY_PANEL_WIDTH = 140;
    private static final int ALLY_PANEL_HEIGHT = 200;
    private static final int ALLY_ROW_H = 12;
    private static final int ALLY_MAX_ROWS = 8;
    private static final int ALLY_MAX_REQUESTS = 5;

    private static final String[] KEYBIND_LABELS = new String[ABILITY_BAR_MAX];

    private int abilitiesScrollOffset = 0;
    private int maxAbilitiesScroll = 0;
    private int completedQuestsScrollOffset = 0;
    private int maxCompletedQuestsScroll = 0;
    private int sharedPoolScrollOffset = 0;
    private int maxSharedPoolScroll = 0;
    private int copiedScrollOffset = 0;
    private int maxCopiedScroll = 0;

    // Filled while rendering the active-quest drawer so tooltips use the exact same positions
    private int questRewardX = 0;
    private int questRewardY = 0;

    private record SubAbilityEntry(Ability parent, int subIndex) {}

    // =====================================================================================
    //  Custom widgets
    // =====================================================================================

    /** Brass index-tab style button (works at any size thanks to the 9-slice sprites). */
    private static class BrassButton extends Button {
        private final ResourceLocation icon;
        private boolean selected = false;
        private int glowRgb = FALLBACK_ACCENT;

        BrassButton(int x, int y, int w, int h, Component label, ResourceLocation icon, OnPress onPress) {
            super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
            this.icon = icon;
        }

        BrassButton selected(boolean selected) {
            this.selected = selected;
            return this;
        }

        BrassButton glow(int rgb) {
            this.glowRgb = rgb;
            return this;
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();

            ResourceLocation spr;
            if (!this.active) spr = SPR_TAB_LOCKED;
            else if (selected) spr = SPR_TAB_ACTIVE;
            else if (isHoveredOrFocused()) spr = SPR_TAB_HOVER;
            else spr = SPR_TAB_IDLE;

            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            g.blitSprite(spr, x, y, w, h);

            if (selected && this.active) {
                float pulse = 0.65f + 0.2f * Mth.sin((Util.getMillis() % 100000L) / 160f);
                setTint(glowRgb, pulse);
                g.blitSprite(SPR_TAB_GLOW, x, y, w, h);
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }

            int color;
            if (!this.active) color = 0xFF6E6C78;
            else if (selected) color = 0xFF000000 | glowRgb;
            else if (isHoveredOrFocused()) color = 0xFFFFFFFF;
            else color = TEXT_NORMAL;

            int textX;
            if (icon != null) {
                g.blitSprite(icon, x + 6, y + (h - 9) / 2, 9, 9);
                textX = x + 19;
            } else {
                textX = x + (w - font.width(getMessage())) / 2;
            }
            int textY = y + (h - 8) / 2;

            g.enableScissor(x + 3, y + 1, x + w - 3, y + h - 1);
            // rótulo comprido demais (ex.: "Características"): encolhe para caber, em vez de cortar
            int room = x + w - 4 - Math.max(textX, x + 3);
            int tw = font.width(getMessage());
            if (tw > room && room > 0) {
                float sc = room / (float) tw;
                g.pose().pushPose();
                g.pose().translate(Math.max(textX, x + 3), textY + (8 - 8 * sc) / 2f, 0);
                g.pose().scale(sc, sc, 1f);
                g.drawString(font, getMessage(), 0, 0, color, true);
                g.pose().popPose();
            } else {
                g.drawString(font, getMessage(), Math.max(textX, x + 3), textY, color, true);
            }
            g.disableScissor();
        }
    }

    /** Small square keycap button (✓ / ✗). */
    private static class MiniButton extends Button {
        MiniButton(int x, int y, int size, Component label, OnPress onPress) {
            super(x, y, size, size, label, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            ResourceLocation spr;
            if (!this.active) spr = SPR_MINI_DISABLED;
            else if (isHoveredOrFocused()) spr = SPR_MINI_HOVER;
            else spr = SPR_MINI_IDLE;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            g.blitSprite(spr, getX(), getY(), getWidth(), getHeight());
            int tw = font.width(getMessage());
            g.drawString(font, getMessage(), getX() + (getWidth() - tw) / 2 + 1, getY() + (getHeight() - 8) / 2 + 1, 0xFFFFFFFF, true);
        }
    }

    /** "All abilities" toggle drawn as a little lever. */
    private static class LeverButton extends Button {
        private final boolean on;

        LeverButton(int x, int y, boolean on, OnPress onPress) {
            super(x, y, 60, 16, Component.translatableWithFallback("lotmcraft.text.all", "All"), onPress, DEFAULT_NARRATION);
            this.on = on;
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            g.blitSprite(on ? SPR_LEVER_ON : SPR_LEVER_OFF, getX() + getWidth() - 24, getY(), 24, 16);
            int color = on ? 0xFF8FD694 : (isHoveredOrFocused() ? 0xFFFFFFFF : TEXT_DIM);
            g.drawString(font, LotmText.t("lotmcraft.text.all", "All"), getX() + 4, getY() + 4, color, true);
        }
    }

    // =====================================================================================

    /*
     * The whole screen (tabs on the left + frame + panels on the right) needs about 423 x 264 GUI pixels.
     * With Minecraft's automatic GUI scale, 1440p, 4K, 1366x768 and 720p monitors only get 240-256 of height
     * and ~427-455 of width, so part of the abilities, the wheel and the buttons were cut off. While this
     * screen is open the GUI scale goes down as much as needed (always a whole number, so the pixel art stays
     * sharp) and goes back to the configured one when it closes.
     */
    private static final int CONTENT_LEFT = TAB_W + 6;
    private static final int CONTENT_RIGHT = 192 + 5 + 140 + 2;
    private static final int CONTENT_HEIGHT = 15 + 115 + 5 + 100 + 5 + 20 + 4;
    private static final int COG_HEIGHT = 26;
    private boolean scaleChanged = false;

    public IntrospectScreen(IntrospectMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.playerInventory = playerInventory;
        this.imageHeight = 279;
        this.imageWidth = 192;
    }

    private boolean hasRecordAbility() {
        return !AbilityWheelClientData.getCopiedAbilityIds().isEmpty();
    }

    // -----------------------------------------------------------------------
    //  Small drawing helpers
    // -----------------------------------------------------------------------

    private static void setTint(int rgb, float alpha) {
        RenderSystem.setShaderColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
    }

    private int accentRgb() {
        var info = BeyonderData.pathwayInfos.get(menu.getPathway());
        return info != null ? (info.color() & 0xFFFFFF) : FALLBACK_ACCENT;
    }

    private float animTicks(float partialTick) {
        return (Util.getMillis() % 1_000_000L) / 50f;
    }

    private void heading(GuiGraphics g, Component text, int x, int y) {
        g.drawString(this.font, text.copy().withStyle(ChatFormatting.BOLD), x, y, TEXT_HEADING, true);
    }

    private void drawDrawer(GuiGraphics g, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DRAWER, x, y, w, h);
    }

    /** Thin brass rule under a drawer title. */
    private void drawTitleRule(GuiGraphics g, int x, int y, int w) {
        g.fill(x + 4, y + 14, x + w - 4, y + 15, 0x66D9A94F);
    }

    private void drawSlot(GuiGraphics g, int x, int y, boolean hover, boolean dropTarget, boolean copied) {
        ResourceLocation s;
        if (dropTarget) s = SPR_SLOT_DROP;
        else if (copied) s = SPR_SLOT_COPIED;
        else if (hover) s = SPR_SLOT_HOVER;
        else s = SPR_SLOT_IDLE;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(s, x, y, 18, 18);
    }

    private void drawCounter(GuiGraphics g, int x, int y, int w, int h, String text, int color) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_COUNTER, x, y, w, h);
        int tw = this.font.width(text);
        g.drawString(this.font, text, x + (w - tw) / 2, y + (h - 8) / 2, color, false);
    }

    private void drawRotated(GuiGraphics g, ResourceLocation spr, float cx, float cy, int size, float degrees) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        g.blitSprite(spr, -size / 2, -size / 2, size, size);
        pose.popPose();
    }

    private void renderCogs(GuiGraphics g, int x, int y, float t) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        // Large cog peeks out of the top-right corner; small one meshes with it (8:10 tooth ratio)
        float large = t * 0.5f;
        drawRotated(g, SPR_COG_LARGE, x + 170, y - 2, 48, large);
        drawRotated(g, SPR_COG_SMALL, x + 138, y - 10, 24, -large * 1.25f + 15f);
    }

    /** Tube gauge: frame -> liquid -> glass. progress 0..1. */
    private void renderTube(GuiGraphics g, int x, int y, float progress, int topColor, int bottomColor, float t) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_TUBE_FRAME, x, y, TUBE_W, TUBE_H);

        int lx = x + TUBE_LIQUID_X;
        int ly = y + TUBE_LIQUID_Y;
        int fill = Mth.clamp((int) (TUBE_LIQUID_W * progress), 0, TUBE_LIQUID_W);
        if (progress > 0.001f && fill < 1) fill = 1;

        if (fill > 0) {
            g.fillGradient(lx, ly, lx + fill, ly + TUBE_LIQUID_H, topColor, bottomColor);
            g.fill(lx, ly, lx + fill, ly + 1, 0x55FFFFFF);          // surface shine

            int sheenW = 6;
            int sx = lx + (int) ((t * 0.7f) % (TUBE_LIQUID_W + sheenW)) - sheenW;
            int x0 = Math.max(sx, lx);
            int x1 = Math.min(sx + sheenW, lx + fill);
            if (x1 > x0) g.fill(x0, ly + 1, x1, ly + TUBE_LIQUID_H - 1, 0x26FFFFFF);

            g.fill(lx + fill - 1, ly, lx + fill, ly + TUBE_LIQUID_H, 0x40FFFFFF);   // meniscus
        }
        g.blitSprite(SPR_TUBE_GLASS, x, y, TUBE_W, TUBE_H);
    }

    /** Pressure dial for sanity. value 0..1, needle sweeps -120..+120 degrees. */
    private void renderDial(GuiGraphics g, int x, int y, float value, float t) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DIAL, x, y, 32, 32);

        float angle = -120f + 240f * Mth.clamp(value, 0f, 1f);
        if (value < 0.25f) {
            angle += Mth.sin(t * 1.7f) * (1.5f + (0.25f - value) * 8f);   // nervous needle
        }
        drawRotated(g, SPR_NEEDLE, x + 16f, y + 16f, 32, angle);
        g.blitSprite(SPR_DIAL_GLASS, x, y, 32, 32);
    }

    // -----------------------------------------------------------------------

    private void initializeAbilities() {
        availableAbilities.clear();
        subAbilityEntries.clear();
        passiveAbilities.clear();
        abilitiesScrollOffset = 0;

        if (showAllAbilities) {
            availableAbilities.addAll(LOTMCraft.abilityHandler.getAllAbilitiesUpToSequenceOrdered(menu.getSequence()));
        } else {
            availableAbilities.addAll(LOTMCraft.abilityHandler.getAllAbilitiesForEntity(minecraft.player));
        }

        List<Ability> unique = availableAbilities.stream().distinct().toList();
        availableAbilities.clear();
        availableAbilities.addAll(unique);
        availableAbilities.removeIf(Ability::getShouldBeHidden);

        // Sub-abilities toggle only applies on normal tabs (not copied tabs)
        if (showSubAbilities && !isCopiedTab(currentTab)) {
            List<Ability> expanded = new ArrayList<>();
            for (Ability ability : availableAbilities) {
                expanded.add(ability);
                subAbilityEntries.add(null);
                if (ability instanceof SelectableAbility sa) {
                    String[] names = null;
                    if (minecraft != null) {
                        names = sa.getSequenceDependantAbilityNames(minecraft.player, menu.getSequence());
                    }
                    if (names.length > 1) {
                        for (int si = 0; si < names.length; si++) {
                            expanded.add(ability);
                            subAbilityEntries.add(new SubAbilityEntry(ability, si));
                        }
                    }
                }
            }
            availableAbilities.clear();
            availableAbilities.addAll(expanded);
        } else {
            for (int i = 0; i < availableAbilities.size(); i++) {
                subAbilityEntries.add(null);
            }
        }

        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int rows = (int) Math.ceil((double) availableAbilities.size() / iconsPerRow);
        int visibleRows = (ABILITIES_PANEL_HEIGHT - 20) / (ABILITY_ICON_SIZE + 2);
        maxAbilitiesScroll = Math.max(0, rows - visibleRows);

        // Also recompute copied scroll
        updateCopiedScroll();

        passiveAbilities.addAll(LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(minecraft.player));
    }

    private boolean isCopiedTab(Tab tab) {
        return tab == Tab.RECORDED_ABILITIES;
    }

    private void updateCopiedScroll() {
        List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int rows = (int) Math.ceil((double) ids.size() / iconsPerRow);
        int visibleRows = (COPIED_PANEL_HEIGHT - 20) / (ABILITY_ICON_SIZE + 2);
        maxCopiedScroll = Math.max(0, rows - visibleRows);
        copiedScrollOffset = Math.min(copiedScrollOffset, maxCopiedScroll);
    }

    private void updateCompletedQuestsScroll() {
        int questsCount = ClientQuestData.getCompletedQuests().size();
        int lineHeight = this.font.lineHeight + 2;
        int visibleLines = (COMPLETED_QUESTS_HEIGHT - 20) / lineHeight;
        maxCompletedQuestsScroll = Math.max(0, questsCount - visibleLines);
    }

    public void setWheelPage(int index, int count) {
        this.abilityWheelIndex = index;
        this.abilityWheelCount = Math.max(1, count);
        draggedAbility = null;
        draggedFromWheelIndex = -1;
        if (allyNameInput != null) {
            updateButtonPositions();
        }
    }

    public void setAbilityWheelSlots(ArrayList<String> abilityIds) {
        this.abilityWheelSlots.clear();
        this.abilityWheelSubIndexes.clear();
        this.abilityWheelIsCopied.clear();
        for (String id : abilityIds) {
            AbilityId parsed = AbilityId.parse(id);
            Ability ability = LOTMCraft.abilityHandler.getById(parsed.baseId());
            if (ability != null) {
                this.abilityWheelSlots.add(ability);
                this.abilityWheelSubIndexes.add(parsed.subIndex());
                this.abilityWheelIsCopied.add(parsed.copied());
            }
        }
    }

    public void setAbilityBarSlots(ArrayList<String> abilityIds) {
        this.abilityBarSlots.clear();
        this.abilityBarSubIndexes.clear();
        this.abilityBarIsCopied.clear();
        for (String id : abilityIds) {
            AbilityId parsed = AbilityId.parse(id);
            Ability ability = id.isEmpty() ? null : LOTMCraft.abilityHandler.getById(parsed.baseId());
            this.abilityBarSlots.add(ability);
            this.abilityBarSubIndexes.add(ability != null ? parsed.subIndex() : 0);
            this.abilityBarIsCopied.add(ability != null && parsed.copied());
        }
        trimBar();
    }

    private void placeBar(int slot, Ability ability, int subIndex, boolean copied) {
        while (abilityBarSlots.size() <= slot) {
            abilityBarSlots.add(null);
            abilityBarSubIndexes.add(0);
            abilityBarIsCopied.add(false);
        }
        abilityBarSlots.set(slot, ability);
        abilityBarSubIndexes.set(slot, subIndex);
        abilityBarIsCopied.set(slot, copied);
        trimBar();
    }

    private void clearBar(int slot) {
        if (slot < 0 || slot >= abilityBarSlots.size()) return;
        abilityBarSlots.set(slot, null);
        abilityBarSubIndexes.set(slot, 0);
        abilityBarIsCopied.set(slot, false);
        trimBar();
    }

    private void swapBar(int from, int to) {
        if (from < 0 || from >= abilityBarSlots.size()) return;
        Ability ability = abilityBarSlots.get(from);
        int subIndex = abilityBarSubIndexes.get(from);
        boolean copied = abilityBarIsCopied.get(from);
        boolean filled = to < abilityBarSlots.size() && abilityBarSlots.get(to) != null;
        if (filled) {
            placeBar(from, abilityBarSlots.get(to), abilityBarSubIndexes.get(to), abilityBarIsCopied.get(to));
        } else {
            clearBar(from);
        }
        placeBar(to, ability, subIndex, copied);
    }

    private void trimBar() {
        for (int last = abilityBarSlots.size() - 1; last >= 0 && abilityBarSlots.get(last) == null; last--) {
            abilityBarSlots.remove(last);
            abilityBarSubIndexes.remove(last);
            abilityBarIsCopied.remove(last);
        }
    }

    private ArrayList<String> wheelSlotsToIdList() {
        ArrayList<String> ids = new ArrayList<>();
        for (int i = 0; i < abilityWheelSlots.size(); i++) {
            ids.add(AbilityId.of(abilityWheelSlots.get(i), abilityWheelSubIndexes.get(i), abilityWheelIsCopied.get(i)).toString());
        }
        return ids;
    }

    private ArrayList<String> barSlotsToIdList() {
        ArrayList<String> ids = new ArrayList<>();
        for (int i = 0; i < abilityBarSlots.size(); i++) {
            ids.add(abilityBarSlots.get(i) == null
                    ? ""
                    : AbilityId.of(abilityBarSlots.get(i), abilityBarSubIndexes.get(i), abilityBarIsCopied.get(i)).toString());
        }
        return ids;
    }

    @Override
    protected void init() {
        if (this.minecraft != null) {
            com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
            int wanted = window.calculateScale(this.minecraft.options.guiScale().get(), this.minecraft.isEnforceUnicode());
            int fits = (int) Math.floor(Math.min(window.getWidth() / (double) (CONTENT_LEFT + CONTENT_RIGHT),
                    window.getHeight() / (double) CONTENT_HEIGHT));
            int scale = Math.max(1, Math.min(wanted, fits));
            if (scale != (int) window.getGuiScale()) {
                window.setGuiScale(scale);
                scaleChanged = true;
            }
            this.width = window.getGuiScaledWidth();
            this.height = window.getGuiScaledHeight();
        }
        super.init();

        if (this.minecraft == null) return;

        // Center everything, not just the frame (the tabs and the right panels have different widths)
        this.leftPos = (this.width - (CONTENT_LEFT + CONTENT_RIGHT)) / 2 + CONTENT_LEFT;
        this.topPos = this.height >= CONTENT_HEIGHT + COG_HEIGHT
                ? (this.height - CONTENT_HEIGHT - COG_HEIGHT) / 2 + COG_HEIGHT
                : Math.max(0, (this.height - CONTENT_HEIGHT) / 2);

        this.killCount = ClientSacrificeCache.getKillCount();

        PacketHandler.sendToServer(new RequestAbilityBarPacket());
        PacketHandler.sendToServer(new RequestQuestDataPacket());
        PacketHandler.sendToServer(new RequestSharedAbilitiesPacket());
        PacketHandler.sendToServer(new RequestCorruptionPacket());

        sharedWheelSlots.clear();
        sharedWheelSlots.addAll(AbilityWheelClientData.getSharedWheelAbilities());

        for (int i = 0; i < KEYBIND_LABELS.length; i++) {
            KeyMapping key = LOTMCraft.castSlotKeys[i % LOTMCraft.castSlotKeys.length];
            KEYBIND_LABELS[i] = key == null ? String.valueOf(i % LOTMCraft.castSlotKeys.length + 1) : key.getTranslatedKeyMessage().getString();
        }

        int panelX = this.leftPos + this.imageWidth + 5;
        int inputWidth = ALLY_PANEL_WIDTH - 10;
        int inputHeight = 16;
        int inputX = panelX + 5;
        int inputY = this.topPos + ALLY_PANEL_HEIGHT + 5;

        allyNameInput = new EditBox(this.font, inputX, inputY, inputWidth, inputHeight, Component.translatableWithFallback("lotmcraft.text.ally_name", "Ally name"));
        allyNameInput.setMaxLength(32);
        allyNameInput.setHint(Component.translatableWithFallback("lotmcraft.text.enter_player_name", "Enter player name"));
        this.addWidget(allyNameInput);

        updateCompletedQuestsScroll();
        updateButtonPositions();
    }

    private String abbreviateKeybind(String keybind) {
        if (keybind.startsWith("Button ")) return "B" + keybind.substring(7);
        if (keybind.equalsIgnoreCase("Not Bound") || keybind.equalsIgnoreCase("Unbound")) return "-";
        if (keybind.equalsIgnoreCase("Middle Mouse Button") || keybind.equalsIgnoreCase(net.minecraft.client.resources.language.I18n.get("key.mouse.middle"))) return "MMB";
        if (keybind.equalsIgnoreCase("Left Mouse Button") || keybind.equalsIgnoreCase(net.minecraft.client.resources.language.I18n.get("key.mouse.left"))) return "LMB";
        if (keybind.equalsIgnoreCase("Right Mouse Button") || keybind.equalsIgnoreCase(net.minecraft.client.resources.language.I18n.get("key.mouse.right"))) return "RMB";
        if (keybind.length() > 5) return keybind.substring(0, 4) + "…";
        return keybind;
    }

    /** Opens one side drawer (or closes it if it was already open). */
    private void togglePanel(SidePanel panel) {
        boolean wasOpen = switch (panel) {
            case ABILITIES -> showAbilities;
            case QUESTS -> showQuests;
            case ACTING -> showActing;
            case ALLIES -> showAllies;
            case CORRUPTION -> showCorruption;
            case WOUNDS -> showWounds;
            case ANCHORS -> showAnchors;
            case CHARACTERISTICS -> showCharacteristics;
            case CODEX -> showCodex;
            case FACTION -> showFaction;
        };

        showAbilities = false;
        showQuests = false;
        showActing = false;
        showAllies = false;
        showCorruption = false;
        showWounds = false;
        showAnchors = false;
        showCharacteristics = false;
        showCodex = false;
        showFaction = false;
        allyNameInput.setFocused(false);

        if (!wasOpen) {
            switch (panel) {
                case ABILITIES -> showAbilities = true;
                case QUESTS -> showQuests = true;
                case ACTING -> showActing = true;
                case ALLIES -> showAllies = true;
                case CORRUPTION -> showCorruption = true;
                case WOUNDS -> showWounds = true;
                case ANCHORS -> showAnchors = true;
                case CHARACTERISTICS -> showCharacteristics = true;
                case CODEX -> showCodex = true;
                case FACTION -> showFaction = true;
            }
        }
        updateButtonPositions();
    }

    private boolean isWhiteTower() {
        return this.minecraft != null && this.minecraft.player != null
                && "white_tower".equals(ClientBeyonderCache.getPathway(this.minecraft.player.getUUID()));
    }

    private void addSideTab(String label, ResourceLocation icon, int yOffset, boolean selected, Button.OnPress press) {
        int growth = selected ? 4 : 0;
        int x = this.leftPos - TAB_W + 2 - growth;
        BrassButton b = new BrassButton(x, this.topPos + yOffset, TAB_W + growth, TAB_H,
                Component.literal(label), icon, press)
                .selected(selected)
                .glow(accentRgb());
        this.addRenderableWidget(b);
    }

    private int openDrawerWidth() {
        if (showAbilities) return ABILITIES_PANEL_WIDTH;
        if (showQuests) return QUESTS_PANEL_WIDTH;
        if (showActing) return ACTING_PANEL_WIDTH;
        if (showAllies) return ALLY_PANEL_WIDTH;
        if (showCorruption) return CorruptionTabPanel.WIDTH;
        if (showWounds) return WoundsTabPanel.WIDTH;
        if (showAnchors) return ACTING_PANEL_WIDTH;
        if (showCharacteristics) return characteristicsPanelWidth();
        if (showCodex) return CodexTabPanel.WIDTH;
        return showFaction ? FactionTabPanel.WIDTH : 0;
    }

    private void fitOpenDrawer() {
        // centraliza tudo (abas + moldura + painéis), como no nosso init(); a 1.14.1 centralizava só a moldura
        int centered = (this.width - (CONTENT_LEFT + CONTENT_RIGHT)) / 2 + CONTENT_LEFT;
        int drawer = openDrawerWidth();
        int left = centered;
        if (drawer > 0) {
            int maxLeft = this.width - 4 - drawer - 5 - this.imageWidth;
            int minLeft = 84;
            left = Math.max(Math.min(centered, maxLeft), Math.min(minLeft, centered));
        }
        this.leftPos = left;
    }

    private void updateButtonPositions() {
        this.clearWidgets();
        allyWidgets.clear();
        allyWidgetSignature = null;
        fitOpenDrawer();

        int baseLeftPos = this.leftPos;

        allyNameInput.setX(this.leftPos + this.imageWidth + 10);
        this.addRenderableWidget(allyNameInput);
        allyNameInput.setVisible(showAllies);
        allyNameInput.setEditable(showAllies);

        addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.abilities", "Abilities"), ICON_ABILITIES, 10, showAbilities, b -> togglePanel(SidePanel.ABILITIES));
        addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.quests", "Quests"), ICON_QUESTS, 35, showQuests, b -> togglePanel(SidePanel.QUESTS));
        addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.acting", "Role Journal"), ICON_ACTING, 60, showActing, b -> togglePanel(SidePanel.ACTING));
        addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.corruption", "Corruption"), ICON_CORRUPTION, 85, showCorruption, b -> togglePanel(SidePanel.CORRUPTION));
        // a nossa aba: as características do corpo e a Unicidade
        addSideTab(Component.translatable("lotm.characteristics").getString(), ICON_CHARACTERISTICS, 110, showCharacteristics, b -> togglePanel(SidePanel.CHARACTERISTICS));
        if (menu.getSequence() < 4) {
            addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.honorific", "Honorific"), ICON_HONORIFIC, 210, false, b -> openHonorificNamesMenu());
        }

        if (ClientUniquenessCache.hasUniqueness() && menu.getSequence() == 1) {
            boolean canApotheosize = false;
            if (this.minecraft != null && this.minecraft.player != null) {
                int charStack = ClientBeyonderCache.getCharStack(this.minecraft.player.getUUID());
                canApotheosize = ClientUniquenessCache.getKillCount() >= RequestUniquenessApotheosisPacket.KILLS_REQUIRED_FOR_APOTHEOSIS && charStack >= 2;
            }
            final boolean finalCanApotheosize = canApotheosize;

            BrassButton apotheosisButton = new BrassButton(baseLeftPos - TAB_W + 2, this.topPos + 235, TAB_W, TAB_H,
                    Component.translatableWithFallback("lotmcraft.msg.introspect_screen.apotheosis", "Apotheosis").withStyle(finalCanApotheosize ? ChatFormatting.GOLD : ChatFormatting.GRAY),
                    ICON_APOTHEOSIS,
                    button -> {
                        if (finalCanApotheosize) PacketHandler.sendToServer(new RequestUniquenessApotheosisPacket());
                    })
                    .glow(0xFFAA00);
            apotheosisButton.active = finalCanApotheosize;
            this.addRenderableWidget(apotheosisButton);
        }

        if (isCreativeOp()) {
            LeverButton lever = new LeverButton(baseLeftPos - TAB_W + 2, this.topPos + 260, showAllAbilities,
                    button -> {
                        showAllAbilities = !showAllAbilities;
                        initializeAbilities();
                        updateButtonPositions();
                    });
            this.addRenderableWidget(lever);
        }

        if (ClientGameruleCache.isPermanentWoundsEnabled) {
            addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.wounds", "Wounds"), ICON_WOUNDS, 135, showWounds, b -> togglePanel(SidePanel.WOUNDS));
        }
        addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.allies", "Allies"), ICON_ALLIES, 160, showAllies, b -> togglePanel(SidePanel.ALLIES));
        // Âncoras (fiéis): só quem pode ter fiéis, Sequência 3 ou maior
        if (menu.getSequence() <= de.jakob.lotm.addons.rituals.Believers.MAX_SEQUENCE) {
            addSideTab(de.jakob.lotm.util.LotmText.t("lotmcraft.introspect.tab.anchors", "Anchors"), ICON_ANCHORS, 185, showAnchors, b -> togglePanel(SidePanel.ANCHORS));
        }
        // abas da 1.14.1 (Facção, Códex): nos primeiros espaços livres depois das nossas
        // (Sequência < 4: Honorífico 210, Apoteose 235, alavanca 260; senão 185/210 ficam livres)
        boolean apotheosisShown = ClientUniquenessCache.hasUniqueness() && menu.getSequence() == 1;
        int[] extraTabSlots = menu.getSequence() < 4
                ? (apotheosisShown ? new int[]{285, 310} : new int[]{235, 285})
                : new int[]{185, 210};
        int extraTab = 0;
        if (FactionTabPanel.available()) {
            addSideTab(LotmText.t("lotmcraft.introspect.tab.faction", "Faction"), ICON_ALLIES, extraTabSlots[extraTab++], showFaction, b -> togglePanel(SidePanel.FACTION));
        } else {
            showFaction = false;
        }

        if (isWhiteTower()) {
            addSideTab(LotmText.t("gui.lotmcraft.codex.title", "Codex"), ICON_QUESTS, extraTabSlots[extraTab++], showCodex, b -> togglePanel(SidePanel.CODEX));
        }

        if (showAbilities) {
            addAbilityButtons(baseLeftPos);
        }

        if (showQuests) {
            addQuestButtons(baseLeftPos);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (allyNameInput.isFocused() && allyNameInput.isVisible()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                allyNameInput.setFocused(false);
                return true;
            }
            return allyNameInput.keyPressed(keyCode, scanCode, modifiers)
                    || allyNameInput.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static String tabLabel(String full, String abbreviated, int width) {
        return width >= 38 ? full : abbreviated;
    }

    private void addAbilityButtons(int baseLeftPos) {
        int panelX = baseLeftPos + this.imageWidth + 5;
        int tabButtonY = this.topPos;

        boolean showSharedTab = ClientTeamData.hasTeam();
        boolean showCopiedTab = hasRecordAbility();

        // Count how many tabs we have
        int tabCount = 2; // Wheel + Bar always present
        if (showSharedTab) tabCount++;
        if (showCopiedTab) tabCount++;

        // Sub-abilities button only shown on non-copied tabs
        boolean showSubToggle = !isCopiedTab(currentTab);
        int subButtonWidth = showSubToggle ? 34 : 0;
        int remainingWidth = ABILITIES_PANEL_WIDTH - subButtonWidth;
        int tabButtonWidth = remainingWidth / tabCount;

        int tabX = panelX;

        this.addRenderableWidget(new BrassButton(tabX, tabButtonY, tabButtonWidth, 15,
                Component.literal(tabLabel(LotmText.t("lotmcraft.text.wheel", "Wheel"), LotmText.t("lotmcraft.text.whl", "Whl"), tabButtonWidth)), null,
                button -> {
                    currentTab = Tab.ABILITY_WHEEL;
                    copiedScrollOffset = 0;
                    updateButtonPositions();
                })
                .selected(currentTab == Tab.ABILITY_WHEEL).glow(accentRgb()));
        tabX += tabButtonWidth;

        this.addRenderableWidget(new BrassButton(tabX, tabButtonY, tabButtonWidth, 15,
                Component.translatableWithFallback("lotmcraft.text.bar", "Bar"), null,
                button -> {
                    currentTab = Tab.ABILITY_BAR;
                    copiedScrollOffset = 0;
                    updateButtonPositions();
                })
                .selected(currentTab == Tab.ABILITY_BAR).glow(accentRgb()));
        tabX += tabButtonWidth;

        if (showSharedTab) {
            this.addRenderableWidget(new BrassButton(tabX, tabButtonY, tabButtonWidth, 15,
                    Component.literal(tabLabel(LotmText.t("lotmcraft.text.shared", "Shared"), LotmText.t("lotmcraft.text.shr", "Shr"), tabButtonWidth)), null,
                    button -> {
                        currentTab = Tab.SHARED_ABILITIES;
                        sharedPoolScrollOffset = 0;
                        copiedScrollOffset = 0;
                        updateButtonPositions();
                    })
                    .selected(currentTab == Tab.SHARED_ABILITIES).glow(accentRgb()));
            tabX += tabButtonWidth;
        } else if (currentTab == Tab.SHARED_ABILITIES) {
            currentTab = Tab.ABILITY_WHEEL;
        }

        if (showCopiedTab) {
            this.addRenderableWidget(new BrassButton(tabX, tabButtonY, tabButtonWidth, 15,
                    Component.translatableWithFallback("lotmcraft.text.cop", "Cop").withStyle(ChatFormatting.LIGHT_PURPLE), null,
                    button -> {
                        currentTab = Tab.RECORDED_ABILITIES;
                        copiedScrollOffset = 0;
                        updateCopiedScroll();
                        updateButtonPositions();
                    })
                    .selected(currentTab == Tab.RECORDED_ABILITIES).glow(0xB07CE8));
            tabX += tabButtonWidth;
        } else if (currentTab == Tab.RECORDED_ABILITIES) {
            currentTab = Tab.ABILITY_WHEEL;
        }

        // Sub-abilities toggle — only for non-copied tabs
        if (showSubToggle) {
            this.addRenderableWidget(new BrassButton(panelX + ABILITIES_PANEL_WIDTH - subButtonWidth, tabButtonY, subButtonWidth, 15,
                    Component.translatableWithFallback("lotmcraft.text.sub", "Sub").withStyle(showSubAbilities ? ChatFormatting.AQUA : ChatFormatting.GRAY), null,
                    button -> {
                        showSubAbilities = !showSubAbilities;
                        initializeAbilities();
                        updateButtonPositions();
                    })
                    .selected(showSubAbilities).glow(0x55FFFF));
        }

        int clearButtonX = baseLeftPos + this.imageWidth + 5;
        int clearButtonY;

        if (currentTab == Tab.ABILITY_WHEEL) {
            clearButtonY = this.topPos + 15 + ABILITIES_PANEL_HEIGHT + 5 + ABILITY_WHEEL_HEIGHT + 5;
            boolean compact = clearButtonY + 42 > this.height;
            addWheelSwitchButtons(clearButtonX, clearButtonY, compact ? 100 : ABILITIES_PANEL_WIDTH);
            this.addRenderableWidget(new BrassButton(
                    compact ? clearButtonX + ABILITIES_PANEL_WIDTH - 18 : clearButtonX,
                    compact ? clearButtonY : clearButtonY + 22,
                    compact ? 18 : ABILITIES_PANEL_WIDTH, 20,
                    (compact ? Component.literal("X") : Component.translatableWithFallback("lotmcraft.text.clear_wheel", "Clear Wheel")).withStyle(ChatFormatting.RED), null,
                    button -> {
                        abilityWheelSlots.clear();
                        abilityWheelSubIndexes.clear();
                        abilityWheelIsCopied.clear();
                        PacketHandler.sendToServer(new SyncAbilityWheelAbilitiesPacket(new ArrayList<>()));
                    }));
        } else if (currentTab == Tab.ABILITY_BAR) {
            clearButtonY = this.topPos + 15 + ABILITIES_PANEL_HEIGHT + 5 + ABILITY_BAR_HEIGHT + 5;
            boolean compact = clearButtonY + 42 > this.height;
            this.addRenderableWidget(new BrassButton(clearButtonX, clearButtonY, compact ? 64 : ABILITIES_PANEL_WIDTH, 20,
                    Component.translatableWithFallback("lotmcraft.text.clear_bar", "Clear Bar").withStyle(ChatFormatting.RED), null,
                    button -> {
                        abilityBarSlots.clear();
                        abilityBarSubIndexes.clear();
                        abilityBarIsCopied.clear();
                        PacketHandler.sendToServer(new SyncAbilityBarAbilitiesPacket(new ArrayList<>()));
                    }));
            int sizeY = compact ? clearButtonY : clearButtonY + 22;
            int sizeW = compact ? 26 : 59;
            this.addRenderableWidget(new BrassButton(compact ? clearButtonX + ABILITIES_PANEL_WIDTH - 54 : clearButtonX, sizeY, sizeW, 20,
                    Component.literal(compact ? "-5" : "- 5"), null,
                    button -> resizeBar(barSize() - 5)));
            this.addRenderableWidget(new BrassButton(clearButtonX + ABILITIES_PANEL_WIDTH - sizeW, sizeY, sizeW, 20,
                    Component.literal(compact ? "+5" : "+ 5"), null,
                    button -> resizeBar(barSize() + 5)));
        }
        // Copied tabs: clear button for the wheel drop zone
        else if (isCopiedTab(currentTab)) {
            clearButtonY = this.topPos + 15 + COPIED_PANEL_HEIGHT + 5 + ABILITY_WHEEL_HEIGHT + 5;
            addWheelSwitchButtons(clearButtonX, clearButtonY, ABILITIES_PANEL_WIDTH);
            clearButtonY += 22;
            this.addRenderableWidget(new BrassButton(clearButtonX, clearButtonY, ABILITIES_PANEL_WIDTH / 2 - 1, 20,
                    Component.translatableWithFallback("lotmcraft.text.clear_wheel", "Clear Wheel").withStyle(ChatFormatting.RED), null,
                    button -> {
                        abilityWheelSlots.clear();
                        abilityWheelSubIndexes.clear();
                        abilityWheelIsCopied.clear();
                        PacketHandler.sendToServer(new SyncAbilityWheelAbilitiesPacket(new ArrayList<>()));
                    }));
        }
    }

    private void addWheelSwitchButtons(int x, int y, int width) {
        int mini = 18;
        this.addRenderableWidget(new BrassButton(x, y, width - mini * 2 - 4, 20,
                Component.translatableWithFallback("lotmcraft.text.wheel_3", "Wheel %s/%s", String.valueOf((abilityWheelIndex + 1)), String.valueOf(abilityWheelCount)), null,
                button -> PacketHandler.sendToServer(new SwitchAbilityWheelPacket(0))));
        BrassButton remove = new BrassButton(x + width - mini * 2 - 2, y, mini, 20,
                Component.literal("−").withStyle(ChatFormatting.RED), null,
                button -> PacketHandler.sendToServer(new SwitchAbilityWheelPacket(2)));
        remove.active = abilityWheelCount > 1;
        this.addRenderableWidget(remove);
        BrassButton add = new BrassButton(x + width - mini, y, mini, 20,
                Component.literal("+"), null,
                button -> PacketHandler.sendToServer(new SwitchAbilityWheelPacket(1)));
        add.active = abilityWheelCount < AbilityWheelComponent.MAX_WHEELS;
        this.addRenderableWidget(add);
    }

    private void addQuestButtons(int baseLeftPos) {
        int panelX = baseLeftPos + this.imageWidth + 5;

        if (ClientQuestData.hasActiveQuest()) {
            int discardButtonY = this.topPos + COMPLETED_QUESTS_HEIGHT + 5 + ACTIVE_QUEST_HEIGHT + 5;

            this.addRenderableWidget(new BrassButton(panelX, discardButtonY, QUESTS_PANEL_WIDTH, 20,
                    Component.translatableWithFallback("lotmcraft.text.discard_quest", "Discard Quest").withStyle(ChatFormatting.RED), null,
                    button -> {
                        PacketHandler.sendToServer(new DiscardQuestPacket());
                        PacketHandler.sendToServer(new RequestQuestDataPacket());
                    }));
        }
    }

    private void openHonorificNamesMenu() {
        if (menu.getSequence() >= 4) return;
        PacketHandler.sendToServer(new OpenHonorificNamesMenuPacket());
    }

    private boolean isCreativeOp() {
        return this.minecraft != null && this.minecraft.player != null
                && this.minecraft.player.isCreative()
                && this.minecraft.player.hasPermissions(2);
    }

    private int killCount = 0;
    private int knowledgeX;
    private int knowledgeW;

    public void updateKillCount(int killCount) {
        this.killCount = killCount;
    }

    public void updateMenuData(int sequence, String pathway, float digestionProgress, float sanity, int frenzy, float years) {
        this.menu.updateData(sequence, pathway, digestionProgress, sanity, frenzy, years);
        initializeAbilities();
    }
    private void refreshPassivesIfChanged() {
        if (minecraft == null || minecraft.player == null) return;

        List<PassiveAbility> fresh =
                LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(minecraft.player);

        if (!fresh.equals(passiveAbilities)) {
            passiveAbilities.clear();
            passiveAbilities.addAll(fresh);
        }
    }
    @Override
    protected void containerTick() {
        super.containerTick();
        refreshPassivesIfChanged();
    }

    // =====================================================================================
    //  Render
    // =====================================================================================

    /** Closed (or another screen opened on top): the GUI scale goes back to the one in the options. */
    @Override
    public void removed() {
        super.removed();
        if (scaleChanged && this.minecraft != null) {
            com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
            window.setGuiScale(window.calculateScale(this.minecraft.options.guiScale().get(), this.minecraft.isEnforceUnicode()));
            scaleChanged = false;
        }
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Ally widgets must be rebuilt *before* the widget pass, never during it
        if (showAllies) {
            syncAllyWidgets();
        }

        this.hoveredPassive = null;
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        // renderBg (below) draws the frame AND all drawers, so widgets render on top of them
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (draggedAbility != null) {
            renderAbilityIcon(guiGraphics, draggedAbility, mouseX - dragOffsetX, mouseY - dragOffsetY, draggedSubIndex);
        }

        this.renderTooltip(guiGraphics, mouseX, mouseY);

        if (showAbilities && draggedAbility == null) {
            renderAbilityTooltips(guiGraphics, mouseX, mouseY);
        }

        if (showQuests) {
            renderQuestItemTooltips(guiGraphics, mouseX, mouseY);
        }
        if (showCorruption) {
            corruptionPanel.render(guiGraphics, this.font, this.leftPos + this.imageWidth + 5, this.topPos,
                    accentRgb(), menu.getSequence(), mouseX, mouseY);
        }
        if (showWounds && ClientGameruleCache.isPermanentWoundsEnabled) {
            woundsPanel.render(guiGraphics, this.font, this.leftPos + this.imageWidth + 5, this.topPos, mouseX, mouseY);
        }
        if (showFaction && FactionTabPanel.available()) {
            factionPanel.render(guiGraphics, this.font, this.leftPos + this.imageWidth + 5, this.topPos, mouseX, mouseY);
        }
        if (showCodex && isWhiteTower()) {
            codexPanel.render(guiGraphics, this.font, this.leftPos + this.imageWidth + 5, this.topPos, mouseX, mouseY);
        }

        renderPassiveTooltip(guiGraphics, mouseX, mouseY);
        renderCorruptionMeterTooltip(guiGraphics, mouseX, mouseY);
        renderKnowledgeTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int x = this.leftPos;
        int y = this.topPos;
        float t = animTicks(partialTick);

        if (SHOW_COGS) renderCogs(guiGraphics, x, y, t);

        guiGraphics.blitSprite(SPR_FRAME, x, y, this.imageWidth, this.imageHeight);

        renderHeader(guiGraphics, x, y, t);
        renderDigestion(guiGraphics, x, y, t);
        renderSanity(guiGraphics, x, y, t);
        renderCorruptionMeter(guiGraphics, x, y, t);
        renderPassiveSection(guiGraphics, x, y, mouseX, mouseY);
        renderBottomRow(guiGraphics, x, y);

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        // Side drawers are drawn here (not in render()) so that their buttons draw on top
        if (showQuests) renderQuestPanel(guiGraphics);
        if (showAbilities) renderAbilitiesPanel(guiGraphics, mouseX, mouseY);
        if (showActing) {
            renderActingPanel(guiGraphics);
        }
        if (showAllies) renderAlliesPanel(guiGraphics);
        if (showAnchors) renderAnchorsPanel(guiGraphics);
        if (showCharacteristics) renderCharacteristicsPanel(guiGraphics);
        RenderSystem.disableBlend();
    }

    // -------------------------------------------------------------- main panel sections

    private void renderHeader(GuiGraphics g, int x, int y, float t) {
        int accent = accentRgb();

        // --- pathway icon in the brass frame ---
        int fx = x + ICON_FRAME_X;
        int fy = y + ICON_FRAME_Y;
        int s = ICON_FRAME_SIZE;
        int inner = s - 12;

        ResourceLocation iconTexture = ResourceLocation.fromNamespaceAndPath(
                LOTMCraft.MOD_ID, "textures/gui/icons/" + menu.getPathway() + "_icon.png");
        g.blit(iconTexture, fx + 6, fy + 6, inner, inner, 0, 0, 62, 62, 62, 62);
        g.blitSprite(SPR_ICON_SHADOW, fx, fy, s, s);
        g.blitSprite(SPR_ICON_FRAME, fx, fy, s, s);

        float pulse = 0.55f + 0.25f * Mth.sin(t * 0.12f);
        setTint(accent, pulse);
        g.blitSprite(SPR_ICON_GLOW, fx, fy, s, s);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        // --- sequence counter ---
        heading(g, Component.translatable("lotm.sequence"), x + 16, y + SEQ_LABEL_Y);
        drawCounter(g, x + 16, y + SEQ_COUNTER_Y, 30, 16, String.valueOf(menu.getSequence()), TEXT_HEADING);

        Player player = playerInventory.player;
        int charStackCount = 0;
        if (player.level().isClientSide) {
            charStackCount = ClientBeyonderCache.getCharStack(player.getUUID());
        }
        if (charStackCount > 0) {
            g.drawString(this.font, Component.literal("+" + charStackCount).withStyle(ChatFormatting.BOLD),
                    x + 50, y + SEQ_COUNTER_Y + 4, TEXT_GOLD, true);
        }

        float years = menu.getYears();
        String yearsLabel = LotmText.f("lotmcraft.text.age", "Age: %s", (years == (int) years ? String.valueOf((int) years) : String.format(java.util.Locale.ROOT, "%.1f", years)));
        int yearsX = x + 50;
        if (charStackCount > 0) yearsX += this.font.width("+" + charStackCount) + 4;
        g.drawString(this.font, yearsLabel, yearsX, y + SEQ_COUNTER_Y + 4, TEXT_NORMAL, true);

        // --- sequence name on a nameplate (wraps to two lines) ---
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_NAMEPLATE, x + 16, y + NAMEPLATE_Y, NAMEPLATE_W, NAMEPLATE_H);

        String name = BeyonderData.getSequenceName(menu.getPathway(), menu.getSequence());
        List<String> nameLines = wrapText(name, NAMEPLATE_W - 20);
        if (nameLines.size() > 2) {
            nameLines = new ArrayList<>(nameLines.subList(0, 2));
            nameLines.set(1, nameLines.get(1) + "…");
        }
        int totalH = nameLines.size() * this.font.lineHeight;
        int ty = y + NAMEPLATE_Y + (NAMEPLATE_H - totalH) / 2 + 1;
        for (String line : nameLines) {
            int lw = this.font.width(line);
            g.drawString(this.font, line, x + 16 + (NAMEPLATE_W - lw) / 2, ty, 0xFF000000 | accent, true);
            ty += this.font.lineHeight;
        }

    }

    private void renderDigestion(GuiGraphics g, int x, int y, float t) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DIVIDER, x + PAD_X, y + DIV1_Y, CONTENT_W, 5);

        heading(g, Component.translatable("lotm.digestion"), x + 16, y + DIGEST_LABEL_Y);

        float progress = menu.getDigestionProgress();
        renderTube(g, x + PAD_X, y + TUBE_Y, progress, 0xFFE8795F, 0xFFA8422D, t);

        drawCounter(g, x + PAD_X + TUBE_W + 4, y + TUBE_Y + 1, 30, 14,
                (int) (Mth.clamp(progress, 0f, 1f) * 100) + "%", TEXT_NORMAL);

        renderKnowledge(g, x, y);
    }

    private boolean showsKnowledge() {
        return "hermit".equals(menu.getPathway()) && this.minecraft != null && this.minecraft.player != null;
    }

    private void renderKnowledge(GuiGraphics g, int x, int y) {
        knowledgeW = 0;
        if (!showsKnowledge()) return;
        int knowledge = this.minecraft.player.getData(ModAttachments.HERMIT_COMPONENT).knowledge();
        int cap = HermitUtil.knowledgeCap(menu.getSequence());
        Component label = Component.translatable("lotm.hermit.knowledge.label");
        String value = String.valueOf(knowledge);
        int valueColor = knowledge >= cap ? TEXT_GOLD : 0xFFD2B8FF;
        int lw = this.font.width(label);
        int vw = this.font.width(value);
        knowledgeW = lw + 4 + vw;
        knowledgeX = x + PAD_X + CONTENT_W - knowledgeW;
        g.drawString(this.font, label, knowledgeX, y + DIGEST_LABEL_Y, TEXT_HEADING, true);
        g.drawString(this.font, value, knowledgeX + lw + 4, y + DIGEST_LABEL_Y, valueColor, true);
    }

    private void renderKnowledgeTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (knowledgeW <= 0 || !showsKnowledge()) return;
        int ty = this.topPos + DIGEST_LABEL_Y;
        if (mouseX < knowledgeX || mouseX > knowledgeX + knowledgeW || mouseY < ty - 1 || mouseY > ty + this.font.lineHeight) return;
        int knowledge = this.minecraft.player.getData(ModAttachments.HERMIT_COMPONENT).knowledge();
        int cap = HermitUtil.knowledgeCap(menu.getSequence());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("lotm.hermit.knowledge.label").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        lines.add(Component.translatable("lotm.hermit.knowledge.tooltip.amount", knowledge).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("lotm.hermit.knowledge.tooltip.cap", cap)
                .withStyle(knowledge >= cap ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        lines.add(Component.translatable("lotm.hermit.knowledge.tooltip.power").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("lotm.hermit.knowledge.tooltip.gain").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    private void renderSanity(GuiGraphics g, int x, int y, float t) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DIVIDER, x + PAD_X, y + DIV2_Y, CONTENT_W, 5);

        float sanity = Mth.clamp(menu.getSanity(), 0f, 1f);
        if (displaySanity < 0f) displaySanity = sanity;
        displaySanity += (sanity - displaySanity) * 0.12f;        // needle eases towards the value

        renderDial(g, x + 16, y + DIAL_Y, displaySanity, t);

        int tx = x + 56;
        heading(g, Component.translatable("lotm.sanity"), tx, y + DIAL_Y + 1);

        drawCounter(g, tx, y + DIAL_Y + 12, 30, 14, (int) (sanity * 100) + "%", TEXT_NORMAL);

        String state;
        int stateColor;
        if (sanity > 0.66f) {
            state = LotmText.t("lotmcraft.text.stable", "Stable");
            stateColor = 0xFF8FD694;
        } else if (sanity > 0.33f) {
            state = LotmText.t("lotmcraft.text.strained", "Strained");
            stateColor = 0xFFE8BB68;
        } else {
            state = LotmText.t("lotmcraft.text.critical", "Critical");
            stateColor = 0xFFE36C54;
        }
        g.drawString(this.font, state, tx + 36, y + DIAL_Y + 15, stateColor, true);

        if (minecraft != null && minecraft.player != null) {
            float capReduction = minecraft.player.getPersistentData()
                    .getFloat(de.jakob.lotm.beyonders.acting.ActingCapHelper.CAP_REDUCTION_KEY);
            if (capReduction > 0.001f) {
                int capPct = Math.round((1f - capReduction) * 100);
                g.drawString(this.font, Component.translatableWithFallback("lotmcraft.text.acting_cap", "Acting cap: %s%%", String.valueOf(capPct)).withStyle(ChatFormatting.GOLD),
                        tx, y + DIAL_Y + 26, 0xFFFFAA00, true);
            } else {
                float sanityCap = de.jakob.lotm.util.helper.SanityCapHelper.getCap(minecraft.player);
                if (sanityCap < 0.999f) {
                    int pct = Math.round(sanityCap * 100);
                    g.drawString(this.font, Component.translatableWithFallback("lotmcraft.msg.introspect_screen.sanity_cap_s", "Sanity cap: %s%%", String.valueOf(pct)).withStyle(ChatFormatting.GOLD),
                            tx, y + DIAL_Y + 26, 0xFFAA55FF, true);
                }
            }
        }
    }
    /** A corrupção: a barra da 1.14 (0 a 100) num tubo vinho avermelhado, logo abaixo da digestão */
    private void renderCorruptionMeter(GuiGraphics g, int x, int y, float t) {
        heading(g, Component.translatable("lotm.corruption"), x + 16, y + CORRUPTION_LABEL_Y);
        float target = Mth.clamp(ClientCorruptionCache.getMeterValue() / 100f, 0f, 1f);
        displayCorruption += (target - displayCorruption) * 0.12f;      // o líquido sobe e desce devagar
        renderTube(g, x + PAD_X, y + CORRUPTION_TUBE_Y, displayCorruption, 0xFFA63358, 0xFF5E1232, t);
        drawCounter(g, x + PAD_X + TUBE_W + 4, y + CORRUPTION_TUBE_Y + 1, 30, 14,
                Math.round(target * 100) + "%", TEXT_NORMAL);
    }

    private void renderCorruptionMeterTooltip(GuiGraphics g, int mouseX, int mouseY) {
        int tx = this.leftPos + PAD_X, ty = this.topPos + CORRUPTION_TUBE_Y;
        if (mouseX >= tx && mouseX < tx + TUBE_W + 34 && mouseY >= ty && mouseY < ty + TUBE_H) {
            g.renderTooltip(this.font, CorruptionMeterRenderer.tooltip(menu.getSequence()), java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    private void renderPassiveSection(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DIVIDER, x + PAD_X, y + DIV3_Y, CONTENT_W, 5);

        heading(g, Component.translatable("lotm.passive_abilities"), x + 16, y + PASSIVE_LABEL_Y);

        int slotsX = x + PAD_X;
        int accent = accentRgb();

        for (int row = 0; row < PASSIVE_ROWS; row++) {
            int slotsY = y + PASSIVE_SLOT_Y + row * 18;

            for (int col = 0; col < PASSIVE_COLS; col++) {
                int i = row * PASSIVE_COLS + col;
                int sx = slotsX + col * 18;
                boolean filled = i < passiveAbilities.size();
                boolean hovered = filled && mouseX >= sx && mouseX < sx + 18 && mouseY >= slotsY && mouseY < slotsY + 18;

                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                g.blitSprite(!filled ? SPR_SLOT_EMPTY : (hovered ? SPR_SLOT_HOVER : SPR_SLOT_IDLE), sx, slotsY, 18, 18);

                if (filled) {
                    PassiveAbility passive = passiveAbilities.get(i);
                    renderPassiveAbilityIcon(g, passive, sx + 1, slotsY + 1);
                    if (hovered) {
                        setTint(accent, 0.9f);
                        g.blitSprite(SPR_SLOT_RING, sx, slotsY, 18, 18);
                        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                        hoveredPassive = passive;
                    }
                }
            }
        }
    }

    private void renderBottomRow(GuiGraphics g, int x, int y) {
        // Red priest kill counter (right aligned)
        if (menu.getPathway().equals("red_priest") && menu.getSequence() <= 3) {
            Component text = Component.translatableWithFallback("lotmcraft.text.kills_3", "Kills: %s", String.valueOf(killCount)).withStyle(ChatFormatting.BOLD);
            int w = this.font.width(text);
            g.drawString(this.font, text, x + PAD_X + CONTENT_W - w, y + BOTTOM_Y + 5, TEXT_BODY, true);
        } else if(menu.getPathway().equals("black_emperor") && menu.getSequence() <= 3) {
            int stacks = menu.getFrenzyStacks();
            Component text = Component.translatableWithFallback("lotmcraft.msg.introspect_screen.frenzy_s", "Frenzy: %s", String.valueOf(stacks)).withStyle(ChatFormatting.BOLD);
            int w = this.font.width(text);
            g.drawString(this.font, text, x + PAD_X + CONTENT_W - w, y + BOTTOM_Y + 5, TEXT_BODY, true);
        }

        // Uniqueness
        if (!ClientUniquenessCache.hasUniqueness()) return;
        String pathway = ClientUniquenessCache.getPathway();
        if (pathway.isEmpty()) return;

        ResourceLocation textureLocation = ResourceLocation.fromNamespaceAndPath(
                LOTMCraft.MOD_ID, "textures/item/" + pathway + "_uniqueness.png");

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_SLOT_HOVER, x + PAD_X, y + BOTTOM_Y, 18, 18);
        g.blit(textureLocation, x + PAD_X + 1, y + BOTTOM_Y + 1, 0, 0, 16, 16, 16, 16);

        int kills = ClientUniquenessCache.getKillCount();
        Component killText = Component.translatableWithFallback("lotmcraft.text.kills_progress", "%s/%s kills", String.valueOf(kills), String.valueOf(RequestUniquenessApotheosisPacket.KILLS_REQUIRED_FOR_APOTHEOSIS))
                .withStyle(ChatFormatting.GOLD);
        g.drawString(this.font, killText, x + PAD_X + 22, y + BOTTOM_Y + 5, 0xFFFFAA00, true);
    }

    private void renderPassiveTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (hoveredPassive == null) return;

        MutableComponent name = hoveredPassive.getName();
        MutableComponent description = hoveredPassive.getDescription();
        int color = BeyonderData.pathwayInfos.containsKey(menu.getPathway()) ? BeyonderData.pathwayInfos.get(menu.getPathway()).color() : 0xFFFFFF;

        List<Component> tooltipLines = new ArrayList<>();
        tooltipLines.add(name.withStyle(ChatFormatting.BOLD).withColor(color));
        if (description != null && !description.getString().startsWith("ability.")) {
            String descText = description.getString();
            List<String> wrappedLines = wrapToFit(descText, 6);
            for (String line : wrappedLines) {
                tooltipLines.add(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        g.renderTooltip(this.font, tooltipLines, java.util.Optional.empty(), mouseX, mouseY);
    }

    // -------------------------------------------------------------- Acting drawer

    private void renderActingPanel(GuiGraphics guiGraphics) {
        int panelX = this.leftPos + this.imageWidth + 5;
        int panelY = this.topPos;
        CompoundTag view = ClientActingState.view;

        drawDrawer(guiGraphics, panelX, panelY, ACTING_PANEL_WIDTH, ACTING_PANEL_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.acting", "Role Journal"), panelX + 5, panelY + 5);
        drawTitleRule(guiGraphics, panelX, panelY, ACTING_PANEL_WIDTH);

        int x = panelX + 6;
        int y = panelY + 17;
        int w = ACTING_PANEL_WIDTH - 12;
        int maxY = panelY + ACTING_PANEL_HEIGHT - 4;

        float immersion = view.getFloat("immersion");
        guiGraphics.drawString(this.font, Component.translatableWithFallback("lotmcraft.text.acting_immersion", "Immersion %s%%", String.valueOf(Math.round(immersion * 100))), x, y, TEXT_BODY, false);
        y += this.font.lineHeight + 1;
        guiGraphics.fill(x, y, x + w, y + 4, 0xFF2A2620);
        int fillColor = immersion >= 0.95f ? 0xFFE34A4A : immersion >= 0.75f ? 0xFFE39A4A : immersion >= 0.5f ? 0xFFB98AE0 : 0xFF8A8AE0;
        guiGraphics.fill(x, y, x + Math.round(w * Math.min(1f, immersion)), y + 4, fillColor);
        for (float t : new float[]{0.5f, 0.75f, 0.95f}) {
            int tx = x + Math.round(w * t);
            guiGraphics.fill(tx, y - 1, tx + 1, y + 5, TEXT_BODY);
        }
        y += 7;

        if (view.contains("tierCap")) {
            guiGraphics.drawString(this.font, view.getBoolean("hold")
                    ? Component.translatableWithFallback("lotmcraft.text.acting_hold_band", "Hold the band: 60-80%%")
                    : Component.translatableWithFallback("lotmcraft.text.acting_digestion_cap", "Digestion cap: %s%%", String.valueOf(Math.round(view.getFloat("tierCap") * 100))), x, y, TEXT_DIM, false);
            y += this.font.lineHeight + 3;
        }

        ListTag principles = view.getList("principles", Tag.TAG_COMPOUND);
        if (principles.isEmpty()) {
            Component none = Component.translatableWithFallback("lotmcraft.text.acting_no_principles", "No principles for this role").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            guiGraphics.drawString(this.font, none, panelX + (ACTING_PANEL_WIDTH - this.font.width(none)) / 2, y + 10, TEXT_DIM, false);
            return;
        }

        int listTop = y;
        actingListTop = listTop;
        guiGraphics.enableScissor(x - 1, listTop, x + w + 1, maxY);
        y = listTop - actingScrollOffset;
        for (int i = 0; i < principles.size(); i++) {
            CompoundTag pr = principles.getCompound(i);
            y = renderPrinciple(guiGraphics, pr, x, y, w - 4, maxY);
            y += 3;
        }

        ListTag anchors = view.getList("anchorsToday", Tag.TAG_STRING);
        if (!anchors.isEmpty()) {
            StringBuilder sb = new StringBuilder(LotmText.t("lotmcraft.text.acting_anchored_today", "Anchored today: "));
            for (int i = 0; i < anchors.size(); i++) {
                sb.append(i > 0 ? ", " : "").append(anchorLabel(anchors.getString(i)));
            }
            for (String line : wrapText(sb.toString(), w - 4)) {
                guiGraphics.drawString(this.font, line, x, y, 0xFF8FD694, false);
                y += this.font.lineHeight;
            }
        }
        guiGraphics.disableScissor();

        int content = y + actingScrollOffset - listTop;
        int visible = maxY - listTop;
        maxActingScroll = Math.max(0, content - visible);
        if (actingScrollOffset > maxActingScroll) actingScrollOffset = maxActingScroll;
        if (maxActingScroll > 0) {
            int barH = Math.max(12, visible * visible / content);
            int barY = listTop + (visible - barH) * actingScrollOffset / maxActingScroll;
            guiGraphics.fill(x + w - 2, listTop, x + w, maxY, 0xFF2A2620);
            guiGraphics.fill(x + w - 2, barY, x + w, barY + barH, 0xFF8A8070);
        }
    }

    private int renderPrinciple(GuiGraphics g, CompoundTag pr, int x, int y, int w, int maxY) {
        boolean realized = pr.getBoolean("realized");
        String tier = pr.getString("tier");
        String tierLabel = switch (tier) {
            case "SURFACE" -> LotmText.t("lotmcraft.text.principle_tier.surface", "Surface");
            case "DEEPER" -> LotmText.t("lotmcraft.text.principle_tier.deeper", "Deeper");
            case "CORE" -> LotmText.t("lotmcraft.text.principle_tier.core", "Core");
            case "HOLD" -> LotmText.t("lotmcraft.text.principle_tier.hold", "Hold");
            default -> tier.isEmpty() ? "" : tier.charAt(0) + tier.substring(1).toLowerCase(Locale.ROOT);
        };
        int tierColor = switch (tier) {
            case "SURFACE" -> 0xFF9FB8C8;
            case "DEEPER" -> 0xFFB98AE0;
            case "CORE" -> 0xFFE0B860;
            default -> 0xFFE36C54;
        };
        g.drawString(this.font, tierLabel, x, y, tierColor, false);
        int ev = pr.getInt("evidence");
        for (int i = 0; i < 5; i++) {
            int px = x + w - (5 - i) * 6;
            g.fill(px, y + 2, px + 4, y + 6, i < ev ? tierColor : 0xFF3A352C);
        }
        y += this.font.lineHeight;

        // acting data texts arrive in English; translated here with the keys derived from the principle id
        String id = pr.getString("id");
        String name = realized ? ActingText.t(ActingText.nameKey(id), LotmText.decode(pr.getString("name"))) : "???";
        for (String line : wrapText(name, w)) {
            g.drawString(this.font, line, x + 4, y, realized ? TEXT_BODY : TEXT_DIM, false);
            y += this.font.lineHeight;
        }

        if (!pr.contains("rule")) {
            for (String line : wrapText(ActingText.t(ActingText.hintKey(id), LotmText.decode(pr.getString("hint"))), w - 4)) {
                g.drawString(this.font, Component.literal(line).withStyle(ChatFormatting.ITALIC), x + 4, y, TEXT_DIM, false);
                y += this.font.lineHeight;
            }
        }

        if (pr.contains("rule")) {
            boolean first = true;
            // split the translated rule, not the English one
            for (String para : ActingText.t(ActingText.ruleKey(id), LotmText.decode(pr.getString("rule"))).split("\n")) {
                for (String line : wrapText((first ? "▸ " : "  ") + para, w - 4)) {
                    g.drawString(this.font, line, x + 4, y, first ? TEXT_BODY : 0xFFC8BFA8, false);
                    y += this.font.lineHeight;
                }
                first = false;
            }
        }

        if (realized && pr.contains("readings")) {
            ListTag readings = pr.getList("readings", Tag.TAG_STRING);
            int chosen = pr.getInt("reading");
            String text = chosen < 0
                    ? LotmText.t("lotmcraft.text.acting_reading_not_chosen", "Reading: not chosen (see chat)")
                    : LotmText.f("lotmcraft.text.acting_reading", "Reading: %s", (chosen == 0 ? LotmText.t("lotmcraft.text.acting_reading_upright", "upright") : LotmText.t("lotmcraft.text.acting_reading_reversed", "reversed"))
                            + (pr.getBoolean("readingChanged") ? "" : LotmText.t("lotmcraft.text.acting_reading_can_change_once", " (can change once)")));
            if (chosen >= 0 && chosen < readings.size()) {
                String reading = readings.getString(chosen);
                if (!"???".equals(reading)) reading = ActingText.t(ActingText.readingKey(id, chosen), LotmText.decode(reading));
                text = LotmText.f("lotmcraft.text.acting_reading", "Reading: %s", reading);
            }
            for (String line : wrapText(text, w - 4)) {
                g.drawString(this.font, line, x + 4, y, 0xFFE0B860, false);
                y += this.font.lineHeight;
            }
        }

        return y;
    }

    /** Anchor ids sent by the server (Anchors.use); the id itself is the English fallback. */
    private static String anchorLabel(String id) {
        return switch (id) {
            case "bed" -> LotmText.t("lotmcraft.text.acting_anchor.bed", "bed");
            case "cooked" -> LotmText.t("lotmcraft.text.acting_anchor.cooked", "cooked");
            case "allies" -> LotmText.t("lotmcraft.text.acting_anchor.allies", "allies");
            case "pathway" -> LotmText.t("lotmcraft.text.acting_anchor.pathway", "pathway");
            default -> id;
        };
    }

    // -------------------------------------------------------------- Allies drawer

    private List<AllyComponent.AllyInfo> playerAllies(boolean requests) {
        Player player = ClientHandler.getPlayer();
        var component = player.getData(ModAttachments.ALLY_COMPONENT);
        var source = requests ? component.requests() : component.allies();
        return source.stream().filter(ally -> ally.isPlayer()).collect(Collectors.toList());
    }

    private int allyRowY(int panelY, int index) {
        return panelY + 17 + index * ALLY_ROW_H;
    }

    private int allyRequestsLabelY(int panelY) {
        return panelY + 17 + ALLY_MAX_ROWS * ALLY_ROW_H + 6;
    }

    private int allyRequestRowY(int panelY, int index) {
        return allyRequestsLabelY(panelY) + 13 + index * ALLY_ROW_H;
    }

    private String allySignature(List<AllyComponent.AllyInfo> allies, List<AllyComponent.AllyInfo> requests) {
        StringBuilder sb = new StringBuilder();
        for (AllyComponent.AllyInfo a : allies) sb.append(a.playerName()).append(',');
        sb.append('|');
        for (AllyComponent.AllyInfo a : requests) sb.append(a.playerName()).append(',');
        return sb.toString();
    }

    /** (Re)creates the ✓ / ✗ / "Request Ally" widgets only when the ally data actually changed. */
    private void syncAllyWidgets() {
        if (this.minecraft == null || this.minecraft.player == null) return;

        List<AllyComponent.AllyInfo> allies = playerAllies(false);
        List<AllyComponent.AllyInfo> requests = playerAllies(true);
        String signature = allySignature(allies, requests);
        if (signature.equals(allyWidgetSignature)) return;
        allyWidgetSignature = signature;

        for (var w : allyWidgets) this.removeWidget(w);
        allyWidgets.clear();

        int panelX = this.leftPos + this.imageWidth + 5;
        int panelY = this.topPos;
        int btn = ALLY_ROW_H - 1;

        for (int i = 0; i < Math.min(allies.size(), ALLY_MAX_ROWS); i++) {
            AllyComponent.AllyInfo ally = allies.get(i);
            int plateW = this.font.width(ally.playerName()) + this.font.width("- ") + 8;
            MiniButton remove = new MiniButton(panelX + 4 + plateW + 3, allyRowY(panelY, i), btn,
                    Component.literal("✗").withStyle(ChatFormatting.RED),
                    button -> {
                        PacketHandler.sendToServer(new RemoveAllyPacket(ally.uuid(), ally.playerName()));
                        allyWidgetSignature = null;
                    });
            allyWidgets.add(remove);
            this.addRenderableWidget(remove);
        }

        for (int i = 0; i < Math.min(requests.size(), ALLY_MAX_REQUESTS); i++) {
            AllyComponent.AllyInfo ally = requests.get(i);
            int plateW = this.font.width(ally.playerName()) + this.font.width("- ") + 8;
            int by = allyRequestRowY(panelY, i);
            int bx = panelX + 4 + plateW + 3;

            MiniButton accept = new MiniButton(bx, by, btn,
                    Component.literal("✓").withStyle(ChatFormatting.GREEN),
                    button -> {
                        PacketHandler.sendToServer(new HandleAllyRequestPacket(ally.uuid(), ally.playerName(), true));
                        ClientHandler.closeGUI();
                    });
            MiniButton deny = new MiniButton(bx + btn + 2, by, btn,
                    Component.literal("✗").withStyle(ChatFormatting.RED),
                    button -> {
                        PacketHandler.sendToServer(new HandleAllyRequestPacket(ally.uuid(), ally.playerName(), false));
                        ClientHandler.closeGUI();
                    });
            allyWidgets.add(accept);
            allyWidgets.add(deny);
            this.addRenderableWidget(accept);
            this.addRenderableWidget(deny);
        }

        int inputWidth = ALLY_PANEL_WIDTH - 10;
        int inputX = panelX + 5;
        int inputY = panelY + ALLY_PANEL_HEIGHT + 5;
        int buttonY = inputY + 16 + 5;

        BrassButton requestAllyButton = new BrassButton(inputX, buttonY, inputWidth, 20,
                Component.translatableWithFallback("lotmcraft.text.request_ally", "Request Ally"), null,
                button -> {
                    String targetName = allyNameInput.getValue();
                    if (!targetName.isBlank()) {
                        PacketHandler.sendToServer(new SendAllyRequestPacket(targetName));
                    }
                    allyNameInput.setValue("");
                })
                .glow(accentRgb());
        allyWidgets.add(requestAllyButton);
        this.addRenderableWidget(requestAllyButton);
    }

    private void renderAlliesPanel(GuiGraphics guiGraphics) {
        int baseLeftPos = this.leftPos;
        int panelX = baseLeftPos + this.imageWidth + 5;
        int panelY = this.topPos;

        drawDrawer(guiGraphics, panelX, panelY, ALLY_PANEL_WIDTH, ALLY_PANEL_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.allies", "Allies"), panelX + 5, panelY + 5);
        drawTitleRule(guiGraphics, panelX, panelY, ALLY_PANEL_WIDTH);

        List<AllyComponent.AllyInfo> allies = playerAllies(false);
        for (int i = 0; i < Math.min(allies.size(), ALLY_MAX_ROWS); i++) {
            drawAllyRow(guiGraphics, panelX, allyRowY(panelY, i), allies.get(i).playerName());
        }
        if (allies.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatableWithFallback("lotmcraft.text.no_allies_yet", "No allies yet").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                    panelX + 8, allyRowY(panelY, 0) + 2, TEXT_DIM, false);
        }

        int requestsY = allyRequestsLabelY(panelY);
        guiGraphics.fill(panelX + 4, requestsY - 4, panelX + ALLY_PANEL_WIDTH - 4, requestsY - 3, 0x66D9A94F);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.ally_requests", "Ally Requests"), panelX + 5, requestsY);

        List<AllyComponent.AllyInfo> requests = playerAllies(true);
        for (int i = 0; i < Math.min(requests.size(), ALLY_MAX_REQUESTS); i++) {
            drawAllyRow(guiGraphics, panelX, allyRequestRowY(panelY, i), requests.get(i).playerName());
        }
    }

    private void drawAllyRow(GuiGraphics g, int panelX, int rowY, String name) {
        int plateW = this.font.width(name) + this.font.width("- ") + 8;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_COUNTER, panelX + 4, rowY, plateW, ALLY_ROW_H - 1);
        g.drawString(this.font, "- ", panelX + 8, rowY + 2, 0xFFFFFFFF, false);
        g.drawString(this.font, Component.literal(name).withStyle(ChatFormatting.GOLD),
                panelX + 8 + this.font.width("- "), rowY + 2, 0xFFCCCCCC, false);
    }

    // -------------------------------------------------------------- Anchors drawer

    /** Âncoras: quantos fiéis seguram o jogador (só o número, sem o que o ritual pede). */
    private void renderAnchorsPanel(GuiGraphics guiGraphics) {
        int panelX = this.leftPos + this.imageWidth + 5;
        int panelY = this.topPos;
        int panelW = ACTING_PANEL_WIDTH;
        int panelH = 52;

        drawDrawer(guiGraphics, panelX, panelY, panelW, panelH);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.anchors", "Anchors"), panelX + 5, panelY + 5);
        drawTitleRule(guiGraphics, panelX, panelY, panelW);

        Component number = Component.literal(String.valueOf(menu.getAnchors())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(panelX + panelW / 2f, panelY + 22, 0);
        guiGraphics.pose().scale(2f, 2f, 1f);
        guiGraphics.drawString(this.font, number, -this.font.width(number) / 2, 0, TEXT_HEADING, true);
        guiGraphics.pose().popPose();
    }

    // -------------------------------------------------------------- Characteristics drawer

    /**
     * Características: as que estão no corpo, da Sequência 9 até a atual, com quantas cópias de cada e quanto as cópias
     * extras pesam na corrupção. Embaixo, a corrupção total e quanto ela sobe por dia.
     */
    /** O caminho que a pessoa tinha naquela Sequência (quem trocou de caminho tem mais de um) */
    private String pathOf(int seq, String fallback) {
        if (this.minecraft == null || this.minecraft.player == null) return fallback;
        String[] h = ClientBeyonderCache.getPathwayHistory(this.minecraft.player.getUUID());
        return h != null && seq >= 0 && seq < h.length && h[seq] != null && !h[seq].isEmpty() ? h[seq] : fallback;
    }

    /** Característica de outro caminho guardada no corpo (sistema da 1.14): "caminho:seq", com "!" quando não é vizinho */
    private record ForeignChar(String pathway, int seq, int count, boolean adjacent) {}

    private static java.util.List<ForeignChar> foreignChars() {
        java.util.List<ForeignChar> out = new java.util.ArrayList<>();
        for (var e : de.jakob.lotm.util.ClientCorruptionCache.getNonAdjChars().entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) continue;
            boolean nonAdj = e.getKey().startsWith("!");
            String key = nonAdj ? e.getKey().substring(1) : e.getKey();
            int split = key.lastIndexOf(':');
            if (split <= 0) continue;
            int seq;
            try { seq = Integer.parseInt(key.substring(split + 1)); } catch (NumberFormatException ex) { continue; }
            if (seq < 0 || seq > 9) continue;
            out.add(new ForeignChar(key.substring(0, split), seq, e.getValue(), !nonAdj));
        }
        out.sort(java.util.Comparator.comparing(ForeignChar::adjacent).reversed().thenComparing(ForeignChar::pathway).thenComparing(f -> -f.seq()));
        return out;
    }

    /** A cor do caminho, clareada para ler no fundo escuro */
    private static int pathwayTint(String pathway) {
        var info = BeyonderData.pathwayInfos.get(pathway);
        int c = info == null ? 0xC8C0AC : info.color() & 0xFFFFFF;
        int r = (c >> 16) & 0xFF, gr = (c >> 8) & 0xFF, b = c & 0xFF;
        r = r + (255 - r) / 3; gr = gr + (255 - gr) / 3; b = b + (255 - b) / 3;
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    /** Linha pequena embaixo do nome (o caminho de onde a característica veio) */
    private void subtitle(GuiGraphics g, Component text, int x, int y, int color, int maxW) {
        float sc = Math.min(0.75f, maxW / (float) Math.max(1, this.font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(sc, sc, 1f);
        g.drawString(this.font, text, 0, 0, (color & 0xFFFFFF) | 0xB0000000, true);
        g.pose().popPose();
    }

    /** Larga só o bastante para o nome mais comprido não encolher (com um teto) */
    private int characteristicsPanelWidth() {
        String pathway = menu.getPathway();
        int current = menu.getSequence();
        int longest = 0;
        for (int sq = 9; sq >= Math.max(1, current); sq--)
            longest = Math.max(longest, this.font.width(sq + " · " + BeyonderData.getSequenceName(pathOf(sq, pathway), sq)));
        for (ForeignChar f : foreignChars())
            longest = Math.max(longest, this.font.width(f.seq() + " · " + BeyonderData.getSequenceName(f.pathway(), f.seq())));
        return Math.max(ACTING_PANEL_WIDTH + 20, Math.min(ACTING_PANEL_WIDTH + 90, longest + 58));
    }

    private void renderCharacteristicsPanel(GuiGraphics g) {
        int panelX = this.leftPos + this.imageWidth + 5;
        int panelY = this.topPos;
        String pathway = menu.getPathway();
        int current = menu.getSequence();
        java.util.List<ForeignChar> foreign = foreignChars();
        int panelW = characteristicsPanelWidth();
        // nunca passa da borda da tela (os nomes compridos encolhem)
        panelW = Math.max(ACTING_PANEL_WIDTH, Math.min(panelW, this.width - panelX - 4));
        int[] stacks = this.minecraft != null && this.minecraft.player != null
                ? ClientBeyonderCache.getCharStacks(this.minecraft.player.getUUID()) : new int[10];
        int rows = Math.max(0, 9 - current + 1) + foreign.size();
        // muitas linhas: as linhas apertam para o painel caber na tela
        int extraH = 22 + 36;
        int rowH = Math.max(12, Math.min(18, (this.height - panelY - 6 - extraH) / Math.max(1, rows)));
        int panelH = extraH + rows * rowH;
        // linhas apertadas: a porcentagem vai para o lado da contagem (o nome encolhe um pouco)
        int shift = rowH < 18 ? 24 : 0;

        drawDrawer(g, panelX, panelY, panelW, panelH);
        heading(g, Component.translatable("lotm.characteristics"), panelX + 5, panelY + 5);
        drawTitleRule(g, panelX, panelY, panelW);

        int y = panelY + 19;
        for (int seq = 9; seq >= current && seq >= 0; seq--) {
            int extra = stacks != null && seq < stacks.length ? Math.max(0, stacks[seq]) : 0;
            // o Deus é a soma das 3 de Sequência 1 com a Unicidade (as 2 extras ficam guardadas; tiradas, o número cai)
            if (seq == 0) {
                var uniq = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, pathway + "_uniqueness"));
                if (uniq != net.minecraft.world.item.Items.AIR) {
                    g.pose().pushPose();
                    g.pose().translate(panelX + 5, y, 0);
                    g.pose().scale(0.875f, 0.875f, 1f);
                    g.renderItem(new ItemStack(uniq), 0, 0);
                    g.pose().popPose();
                }
                g.drawString(this.font, Component.translatable("lotm.characteristics.uniqueness"), panelX + 22, y + 4, TEXT_HEADING, true);
                y += rowH;
                continue;
            }
            String seqPath = pathOf(seq, pathway);
            var item = de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(seqPath, seq);
            if (item != null) {
                g.pose().pushPose();
                g.pose().translate(panelX + 5, y, 0);
                g.pose().scale(0.875f, 0.875f, 1f);
                g.renderItem(new ItemStack(item), 0, 0);
                g.pose().popPose();
            }
            String name = BeyonderData.getSequenceName(seqPath, seq);
            Component line = Component.literal(seq + " · " + name);
            int maxW = panelW - 24 - 34 - shift;
            float sc = Math.min(1f, maxW / (float) Math.max(1, this.font.width(line)));
            boolean former = !seqPath.equals(pathway);   // tomada antes de trocar de caminho
            g.pose().pushPose();
            g.pose().translate(panelX + 22, y + 4, 0);
            g.pose().scale(sc, sc, 1f);
            g.drawString(this.font, line, 0, 0, former ? pathwayTint(seqPath) : seq == current ? TEXT_HEADING : TEXT_BODY, true);
            g.pose().popPose();
            Component count = Component.literal("×" + (1 + extra)).withStyle(extra > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY);
            g.drawString(this.font, count, panelX + panelW - 32 - shift, y + 4, TEXT_NORMAL, true);
            if (extra > 0) {
                int pct = Math.round(extra * (0.04f + 0.02f * (9 - seq)) * 100);
                Component w = Component.literal("+" + pct + "%");
                g.pose().pushPose();
                g.pose().translate(panelX + panelW - 6 - this.font.width(w) * 0.75f, (shift > 0 ? y + 5 : y + 13), 0);
                g.pose().scale(0.75f, 0.75f, 1f);
                g.drawString(this.font, w, 0, 0, 0xFFC0506E, true);
                g.pose().popPose();
            }
            y += rowH;
        }

        // as de outros caminhos guardadas no corpo (absorvidas de outro caminho): vizinho ou não vizinho
        for (ForeignChar f : foreign) {
            var item = de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(f.pathway(), f.seq());
            if (item != null) {
                g.pose().pushPose();
                g.pose().translate(panelX + 5, y, 0);
                g.pose().scale(0.875f, 0.875f, 1f);
                g.renderItem(new ItemStack(item), 0, 0);
                g.pose().popPose();
            }
            int color = f.adjacent() ? 0xFF9DBCE8 : 0xFFE88080;
            Component line = Component.literal(f.seq() + " · " + BeyonderData.getSequenceName(f.pathway(), f.seq()));
            int maxW = panelW - 24 - 34 - shift;
            float sc = Math.min(1f, maxW / (float) Math.max(1, this.font.width(line)));
            g.pose().pushPose();
            g.pose().translate(panelX + 22, y + 4, 0);
            g.pose().scale(sc, sc, 1f);
            g.drawString(this.font, line, 0, 0, color, true);
            g.pose().popPose();
            g.drawString(this.font, Component.literal("×" + f.count()).withColor(color), panelX + panelW - 32 - shift, y + 4, TEXT_NORMAL, true);
            if (shift == 0) subtitle(g, Component.translatable(f.adjacent() ? "lotm.characteristics.foreign_adjacent" : "lotm.characteristics.foreign_non_adjacent",
                    Component.translatable("lotm.pathway." + f.pathway())), panelX + 22, y + 13, color, panelW - 24 - 40);
            y += rowH;
        }

        g.fill(panelX + 6, y + 1, panelX + panelW - 6, y + 2, 0x60F4D58A);
        float corruption = (de.jakob.lotm.util.ClientCorruptionCache.getMeterValue() / 100f);
        float daily = de.jakob.lotm.addons.corruption.Corruption.dailyGrowth(current, stacks);
        g.drawString(this.font, Component.translatable("lotm.characteristics.corruption", (int) (corruption * 100)), panelX + 6, y + 6, 0xFFD06A8A, true);
        g.drawString(this.font, Component.translatable("lotm.characteristics.rate", String.format(java.util.Locale.ROOT, "%.1f", daily * 100)), panelX + 6, y + 18, TEXT_DIM, true);
    }

    private static int safeParseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    private static final Map<String, String> SUFFIXES = Map.of(
            "_while_full_health", "lotm.acting.condition.while_full_health",
            "_while_low_health", "lotm.acting.condition.while_low_health",
            "_while_hurt", "lotm.acting.condition.while_hurt",
            "_at_night", "lotm.acting.condition.at_night"
    );

    private MutableComponent getActingTaskName(String taskId) {
        String suffixKey = null;
        for (String suffix : SUFFIXES.keySet()) {
            if (taskId.endsWith(suffix)) {
                suffixKey = SUFFIXES.get(suffix);
                taskId = taskId.substring(0, taskId.length() - suffix.length());
                break;
            }
        }

        if (taskId.startsWith("use_") && taskId.contains("_ability")) {
            String abilityId = taskId.substring(4);
            String abilitySuffixKey = null;
            for (String suffix : SUFFIXES.keySet()) {
                if (abilityId.endsWith(suffix)) {
                    abilitySuffixKey = SUFFIXES.get(suffix);
                    abilityId = abilityId.substring(0, abilityId.length() - suffix.length());
                    break;
                }
            }

            return Component.translatable("lotm.acting.ability_use").append(Component.translatable("lotmcraft." + abilityId))
                    .append(abilitySuffixKey != null ? Component.translatable(abilitySuffixKey) : Component.empty())
                    .append(suffixKey != null ? Component.translatable(suffixKey) : Component.empty());
        }

        return Component.translatable("lotm.acting." + taskId).append(suffixKey != null ? Component.translatable(suffixKey) : Component.empty());
    }

    // -------------------------------------------------------------- Quest drawers

    private void renderQuestPanel(GuiGraphics guiGraphics) {
        int baseLeftPos = this.leftPos;
        int panelX = baseLeftPos + this.imageWidth + 5;
        int panelY = this.topPos;

        renderCompletedQuestsSection(guiGraphics, panelX, panelY);

        int activeQuestY = panelY + COMPLETED_QUESTS_HEIGHT + 5;
        renderActiveQuestSection(guiGraphics, panelX, activeQuestY);
    }

    private void renderCompletedQuestsSection(GuiGraphics guiGraphics, int panelX, int panelY) {
        drawDrawer(guiGraphics, panelX, panelY, QUESTS_PANEL_WIDTH, COMPLETED_QUESTS_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.completed_quests", "Completed Quests"), panelX + 5, panelY + 5);
        drawTitleRule(guiGraphics, panelX, panelY, QUESTS_PANEL_WIDTH);

        int listY = panelY + 15;
        int listHeight = COMPLETED_QUESTS_HEIGHT - 20;

        List<String> completedQuests = new ArrayList<>(ClientQuestData.getCompletedQuests());
        int lineHeight = this.font.lineHeight + 2;

        int startIndex = completedQuestsScrollOffset;
        int endIndex = Math.min(completedQuests.size(), startIndex + (listHeight / lineHeight));

        for (int i = startIndex; i < endIndex; i++) {
            String questId = completedQuests.get(i);
            Component questName = Component.translatable("lotm.quest.impl." + questId);
            if (questName.getString().length() > 24) {
                questName = Component.literal(questName.getString().substring(0, 21).strip() + "…");
            }
            int textY = listY + (i - startIndex) * lineHeight + 2;
            guiGraphics.drawString(this.font, "✓ ", panelX + 5, textY, 0xFF4CAF50, false);
            guiGraphics.drawString(this.font, questName, panelX + 15, textY, TEXT_BODY, false);
        }

        if (maxCompletedQuestsScroll > 0) {
            Component scrollHint = Component.translatableWithFallback("lotmcraft.text.scroll", "(Scroll)").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            int hintWidth = this.font.width(scrollHint);
            guiGraphics.drawString(this.font, scrollHint, panelX + QUESTS_PANEL_WIDTH - hintWidth - 5,
                    panelY + COMPLETED_QUESTS_HEIGHT - 12, TEXT_DIM, false);
        }
    }

    private void renderActiveQuestSection(GuiGraphics guiGraphics, int panelX, int panelY) {
        drawDrawer(guiGraphics, panelX, panelY, QUESTS_PANEL_WIDTH, ACTIVE_QUEST_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.active_quest", "Active Quest"), panelX + 5, panelY + 5);
        drawTitleRule(guiGraphics, panelX, panelY, QUESTS_PANEL_WIDTH);

        if (!ClientQuestData.hasActiveQuest()) {
            Component noQuest = Component.translatableWithFallback("lotmcraft.text.no_active_quest", "No active quest").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            int textWidth = this.font.width(noQuest);
            guiGraphics.drawString(this.font, noQuest, panelX + (QUESTS_PANEL_WIDTH - textWidth) / 2,
                    panelY + 40, TEXT_DIM, false);
            return;
        }

        int accent = accentRgb();
        int contentY = panelY + 19;

        Component questName = Component.literal(ClientQuestData.getActiveQuestName())
                .withStyle(ChatFormatting.BOLD)
                .withColor(accent);

        if (questName.getString().length() > 24) {
            questName = Component.literal(questName.getString().substring(0, 21).strip() + "…")
                    .withStyle(ChatFormatting.BOLD)
                    .withColor(accent);
        }

        guiGraphics.drawString(this.font, questName, panelX + 5, contentY, 0xFFFFFFFF, false);
        contentY += this.font.lineHeight + 3;

        String description = ClientQuestData.getActiveQuestDescription();
        List<String> wrappedDesc = wrapText(description, QUESTS_PANEL_WIDTH - 10);
        for (String line : wrappedDesc) {
            guiGraphics.drawString(this.font, line, panelX + 5, contentY, TEXT_BODY, false);
            contentY += this.font.lineHeight;
        }
        contentY += 3;

        // Progress as a tube gauge
        float progress = ClientQuestData.getActiveQuestProgress();
        int tubeX = panelX + (QUESTS_PANEL_WIDTH - TUBE_W) / 2;
        renderTube(guiGraphics, tubeX, contentY, progress, 0xFF4DB0FF, 0xFF1976D2, animTicks(0f));

        Component progressText = Component.literal((int) (progress * 100) + "%");
        int progressTextWidth = this.font.width(progressText);
        guiGraphics.drawString(this.font, progressText,
                tubeX + TUBE_LIQUID_X + (TUBE_LIQUID_W - progressTextWidth) / 2, contentY + 4, 0xFFFFFFFF, true);

        contentY += TUBE_H + 5;

        Component rewardsLabel = Component.translatableWithFallback("lotmcraft.text.rewards", "Rewards:").withStyle(ChatFormatting.BOLD);
        guiGraphics.drawString(this.font, rewardsLabel, panelX + 5, contentY, TEXT_HEADING, false);
        contentY += this.font.lineHeight + 3;

        List<ItemStack> rewards = ClientQuestData.getActiveQuestRewards();
        int rewardX = panelX + 5;
        int rewardY = contentY;
        questRewardX = rewardX;
        questRewardY = rewardY;

        for (int i = 0; i < rewards.size() && i < 8; i++) {
            ItemStack reward = rewards.get(i);
            int x = rewardX + (i % 4) * (QUEST_ITEM_SIZE + 6);
            int y = rewardY + (i / 4) * (QUEST_ITEM_SIZE + 6);
            drawSlot(guiGraphics, x - 1, y - 1, false, false, false);
            guiGraphics.renderItem(reward, x, y);
            guiGraphics.renderItemDecorations(this.font, reward, x, y);
        }

        contentY += (((Math.max(rewards.size(), 1) - 1) / 4) + 1) * (QUEST_ITEM_SIZE + 6) + 2;

        int digestion = ClientQuestData.getActiveQuestDigestionReward();
        if (digestion > 0) {
            Component digestionText = Component.translatableWithFallback("lotmcraft.text.digestion", "+%s Digestion", String.valueOf(digestion)).withStyle(ChatFormatting.GOLD);
            guiGraphics.drawString(this.font, digestionText, panelX + 5, contentY, 0xFFFFAA00, false);
        }
    }

    private void renderQuestItemTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!ClientQuestData.hasActiveQuest()) return;

        List<ItemStack> rewards = ClientQuestData.getActiveQuestRewards();

        for (int i = 0; i < rewards.size() && i < 8; i++) {
            ItemStack reward = rewards.get(i);
            int x = questRewardX + (i % 4) * (QUEST_ITEM_SIZE + 6);
            int y = questRewardY + (i / 4) * (QUEST_ITEM_SIZE + 6);

            if (mouseX >= x && mouseX < x + QUEST_ITEM_SIZE && mouseY >= y && mouseY < y + QUEST_ITEM_SIZE) {
                guiGraphics.renderTooltip(this.font, reward, mouseX, mouseY);
                return;
            }
        }
    }

    // -------------------------------------------------------------- Ability tooltips

    private void renderAbilityTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int baseLeftPos = this.leftPos;
        int panelX = baseLeftPos + this.imageWidth + 5;
        int panelY = this.topPos + 15;
        int slotY = panelY + ABILITIES_PANEL_HEIGHT + 5;

        Ability hoveredAbility = null;
        int hoveredSubIndex = -1;

        // On copied tabs, the upper panel shows the copied list, not the normal abilities list
        if (!isCopiedTab(currentTab)) {
            int availIdx = getAbilityIndexAt(mouseX, mouseY, panelX, panelY);
            if (availIdx >= 0) {
                hoveredAbility = availableAbilities.get(availIdx);
                hoveredSubIndex = (subAbilityEntries.size() > availIdx && subAbilityEntries.get(availIdx) != null)
                        ? subAbilityEntries.get(availIdx).subIndex() : -1;
            }
        } else {
            // Hover over the copied-abilities list
            int copiedIdx = getCopiedAbilityIndexAt(mouseX, mouseY, panelX, panelY);
            if (copiedIdx >= 0) {
                List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
                if (copiedIdx < ids.size()) {
                    AbilityId parsed = AbilityId.parse(ids.get(copiedIdx));
                    hoveredAbility = LOTMCraft.abilityHandler.getById(parsed.baseId());
                    hoveredSubIndex = parsed.subIndex();
                }
            }
        }

        if (hoveredAbility == null) {
            if (currentTab == Tab.ABILITY_WHEEL) {
                int wheelSlot = getAbilityWheelSlot(mouseX, mouseY, panelX, slotY);
                if (wheelSlot >= 0 && wheelSlot < abilityWheelSlots.size()) {
                    hoveredAbility = abilityWheelSlots.get(wheelSlot);
                    hoveredSubIndex = abilityWheelSubIndexes.get(wheelSlot);
                }
            } else if (currentTab == Tab.SHARED_ABILITIES && ClientTeamData.hasTeam()) {
                int iconsPerRow2 = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
                List<String> allPooledTooltip = getAllPooledAbilities();
                for (int s = 0; s < allPooledTooltip.size(); s++) {
                    int sRow = s / iconsPerRow2 - sharedPoolScrollOffset;
                    int sx = panelX + 5 + (s % iconsPerRow2) * (ABILITY_ICON_SIZE + 2);
                    int sy = slotY + 14 + sRow * (ABILITY_ICON_SIZE + 2);
                    if (sy < slotY + 14 || sy + ABILITY_ICON_SIZE > slotY + SHARED_POOL_HEIGHT) continue;
                    if (mouseX >= sx && mouseX <= sx + ABILITY_ICON_SIZE && mouseY >= sy && mouseY <= sy + ABILITY_ICON_SIZE) {
                        hoveredAbility = LOTMCraft.abilityHandler.getById(allPooledTooltip.get(s));
                        break;
                    }
                }
                if (hoveredAbility == null) {
                    int wheelY2 = slotY + SHARED_POOL_HEIGHT + 5;
                    int iconsPerRowW2 = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
                    for (int i = 0; i < sharedWheelSlots.size(); i++) {
                        int wx = panelX + 5 + (i % iconsPerRowW2) * (ABILITY_ICON_SIZE + 2);
                        int wy = wheelY2 + 14 + (i / iconsPerRowW2) * (ABILITY_ICON_SIZE + 2);
                        if (mouseX >= wx && mouseX <= wx + ABILITY_ICON_SIZE && mouseY >= wy && mouseY <= wy + ABILITY_ICON_SIZE) {
                            hoveredAbility = LOTMCraft.abilityHandler.getById(sharedWheelSlots.get(i));
                            break;
                        }
                    }
                }
            } else if (currentTab == Tab.ABILITY_BAR) {
                int barSlot = getAbilityBarSlot(mouseX, mouseY, panelX, slotY);
                if (barSlot >= 0 && barSlot < abilityBarSlots.size() && abilityBarSlots.get(barSlot) != null) {
                    hoveredAbility = abilityBarSlots.get(barSlot);
                    hoveredSubIndex = abilityBarSubIndexes.get(barSlot);
                }
            } else if (isCopiedTab(currentTab)) {
                // Hover over wheel drop zone (reused for copied tabs)
                int wheelSlot = getAbilityWheelSlot(mouseX, mouseY, panelX, slotY);
                if (wheelSlot >= 0 && wheelSlot < abilityWheelSlots.size()) {
                    hoveredAbility = abilityWheelSlots.get(wheelSlot);
                    hoveredSubIndex = abilityWheelSubIndexes.get(wheelSlot);
                }
                int barSlot = getAbilityBarSlot(mouseX, mouseY, panelX, slotY + ABILITY_WHEEL_HEIGHT + 5);
                if (barSlot >= 0 && barSlot < abilityBarSlots.size() && abilityBarSlots.get(barSlot) != null) {
                    hoveredAbility = abilityBarSlots.get(barSlot);
                    hoveredSubIndex = abilityBarSubIndexes.get(barSlot);
                }
            }
        }

        if (hoveredAbility != null) {
            List<Component> tooltipLines = new ArrayList<>();

            if (hoveredSubIndex >= 0 && hoveredAbility instanceof SelectableAbility sa) {
                String[] names = sa.getSequenceDependantAbilityNames(ClientHandler.getPlayer(), menu.getSequence());
                if (hoveredSubIndex < names.length) {
                    int color = showAllAbilities ? 0xFFFFFF : BeyonderData.pathwayInfos.get(menu.getPathway()).color();
                    tooltipLines.add(Component.translatable(names[hoveredSubIndex]).withStyle(ChatFormatting.BOLD).withColor(color));
                    tooltipLines.add(Component.literal("(" + hoveredAbility.getNameFormatted(ClientHandler.getPlayer()).getString() + ")").withStyle(ChatFormatting.DARK_GRAY));
                } else {
                    tooltipLines.add(hoveredAbility.getNameFormatted(ClientHandler.getPlayer()));
                }
            } else if (showAllAbilities) {
                tooltipLines.add(hoveredAbility.getNameFormatted(ClientHandler.getPlayer()));
            } else {
                int color = BeyonderData.pathwayInfos.get(menu.getPathway()).color();
                tooltipLines.add(hoveredAbility.getName().withStyle(ChatFormatting.BOLD).withColor(color));
            }

            Component description = hoveredAbility.getDescription();
            if (description != null) {
                String descText = description.getString();
                List<String> wrappedLines = wrapToFit(descText, 6);
                for (String line : wrappedLines) {
                    tooltipLines.add(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY));
                }
                tooltipLines.add(Component.literal(""));
            }

            float cooldown = hoveredAbility.getCooldown(menu.getSequence());
            if (cooldown > 0) {
                tooltipLines.add(Component.translatableWithFallback("lotmcraft.text.cooldown", "Cooldown: ").withStyle(ChatFormatting.DARK_GRAY)
                        .append(Component.literal(Math.round(cooldown / 20f) + "s").withStyle(ChatFormatting.BLUE)));
            }

            float spiritualityCost = hoveredAbility.spiritualityCost(menu.getSequence());
            if (spiritualityCost > 0) {
                tooltipLines.add(Component.translatableWithFallback("lotmcraft.text.spirituality_cost", "Spirituality Cost: ").withStyle(ChatFormatting.DARK_GRAY)
                        .append(Component.literal(spiritualityCost + "").withStyle(ChatFormatting.DARK_PURPLE)));
            }

            guiGraphics.renderTooltip(this.font, tooltipLines, java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    /**
     * Wraps a tooltip description so the whole tooltip fits on screen: widens the column (from 100px) until the
     * lines fit the screen height, since long descriptions at a fixed 100px ran far off the top of the screen.
     */
    private List<String> wrapToFit(String text, int otherLines) {
        int maxLines = Math.max(4, (this.height - 16) / 10 - otherLines);
        int widest = Math.max(100, this.width - 40);
        List<String> lines = wrapText(text, 100);
        for (int w = 140; lines.size() > maxLines && w <= widest; w += 40) lines = wrapText(text, w);
        return lines;
    }

    private List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            String testLine = currentLine.isEmpty() ? word : currentLine + " " + word;
            int lineWidth = this.font.width(testLine);

            if (lineWidth > maxWidth && !currentLine.isEmpty()) {
                lines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
            } else {
                if (!currentLine.isEmpty()) currentLine.append(" ");
                currentLine.append(word);
            }
        }

        if (!currentLine.isEmpty()) lines.add(currentLine.toString());
        return lines;
    }

    // -------------------------------------------------------------- Abilities drawer

    private void renderAbilitiesPanel(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int baseLeftPos = this.leftPos;
        int panelX = baseLeftPos + this.imageWidth + 5;
        int panelY = this.topPos + 15;

        if (isCopiedTab(currentTab)) {
            renderCopiedAbilitiesPanel(guiGraphics, panelX, panelY, mouseX, mouseY);
            return;
        }

        drawDrawer(guiGraphics, panelX, panelY, ABILITIES_PANEL_WIDTH, ABILITIES_PANEL_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.abilities", "Abilities"), panelX + 5, panelY + 5);

        int hoverIdx = draggedAbility == null ? getAbilityIndexAt(mouseX, mouseY, panelX, panelY) : -1;
        renderAvailableAbilities(guiGraphics, panelX, panelY + 15, hoverIdx);

        int slotY = panelY + ABILITIES_PANEL_HEIGHT + 5;

        if (currentTab == Tab.ABILITY_WHEEL) {
            renderAbilityWheelSection(guiGraphics, panelX, slotY, mouseX, mouseY);
        } else if (currentTab == Tab.ABILITY_BAR) {
            renderAbilityBarSection(guiGraphics, panelX, slotY, mouseX, mouseY);
        } else if (currentTab == Tab.SHARED_ABILITIES) {
            renderSharedAbilitiesTab(guiGraphics, panelX, slotY);
        }
    }


    private void renderCopiedAbilitiesPanel(GuiGraphics guiGraphics, int panelX, int panelY, int mouseX, int mouseY) {
        boolean isRecorded = currentTab == Tab.RECORDED_ABILITIES;
        List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
        List<Integer> remainingUses = AbilityWheelClientData.getCopiedAbilityRemainingUses();

        String tabLabel = LotmText.t("lotmcraft.text.copied", "Copied");

        // Upper panel – copied ability pool
        drawDrawer(guiGraphics, panelX, panelY, ABILITIES_PANEL_WIDTH, COPIED_PANEL_HEIGHT);
        guiGraphics.drawString(this.font,
                Component.literal(tabLabel).withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.LIGHT_PURPLE),
                panelX + 5, panelY + 5, 0xFFFFFFFF, true);

        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int clipTop = panelY + 14;
        int clipBottom = panelY + COPIED_PANEL_HEIGHT - 2;

        for (int listIdx = 0; listIdx < ids.size(); listIdx++) {
            int row = listIdx / iconsPerRow - copiedScrollOffset;
            int col = listIdx % iconsPerRow;
            int ix = panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
            int iy = panelY + 14 + row * (ABILITY_ICON_SIZE + 2);
            if (iy < clipTop || iy + ABILITY_ICON_SIZE > clipBottom) continue;
            if (draggedFromCopiedIndex == listIdx) continue; // being dragged

            AbilityId parsed = AbilityId.parse(ids.get(listIdx));
            Ability ability = LOTMCraft.abilityHandler.getById(parsed.baseId());
            if (ability != null) {
                boolean hover = draggedAbility == null
                        && mouseX >= ix && mouseX < ix + ABILITY_ICON_SIZE && mouseY >= iy && mouseY < iy + ABILITY_ICON_SIZE;
                drawSlot(guiGraphics, ix - 1, iy - 1, hover, false, true);
                int uses = listIdx < remainingUses.size() ? remainingUses.get(listIdx) : -1;
                renderCopiedAbilityIcon(guiGraphics, ability, ix, iy, isRecorded, uses);
            }
        }

        if (ids.isEmpty()) {
            Component empty = Component.translatableWithFallback("lotmcraft.text.no_abilities", "No %s abilities", String.valueOf(tabLabel.toLowerCase(Locale.ROOT)))
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            int w = this.font.width(empty);
            guiGraphics.drawString(this.font, empty,
                    panelX + (ABILITIES_PANEL_WIDTH - w) / 2,
                    panelY + COPIED_PANEL_HEIGHT / 2 - this.font.lineHeight / 2,
                    TEXT_DIM, false);
        }

        if (maxCopiedScroll > 0) {
            Component scrollHint = Component.translatableWithFallback("lotmcraft.text.scroll", "(Scroll)").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            int hintWidth = this.font.width(scrollHint);
            guiGraphics.drawString(this.font, scrollHint,
                    panelX + ABILITIES_PANEL_WIDTH - hintWidth - 5,
                    panelY + COPIED_PANEL_HEIGHT - 12, TEXT_DIM, false);
        }

        int slotY = panelY + COPIED_PANEL_HEIGHT + 5;
        renderAbilityWheelSection(guiGraphics, panelX, slotY, mouseX, mouseY);
    }

    /**
     * Renders a single copied-ability icon.
     * Recorded abilities show remaining uses (bottom-left badge).
     */
    private void renderCopiedAbilityIcon(GuiGraphics guiGraphics, Ability ability, int x, int y,
                                         boolean isRecorded, int remainingUses) {
        // Draw the icon
        if (ability.getTextureLocation() != null) {
            guiGraphics.blit(ability.getTextureLocation(), x, y, 0, 0,
                    ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE);
        } else {
            guiGraphics.fill(x, y, x + ABILITY_ICON_SIZE, y + ABILITY_ICON_SIZE, 0xFFFFFFFF);
        }

        // Recorded: show remaining-uses badge (bottom-left)
        if (isRecorded && remainingUses >= 0) {
            String badge = String.valueOf(remainingUses);
            int bx = x + 1;
            int by = y + ABILITY_ICON_SIZE - font.lineHeight + 1;
            guiGraphics.fill(bx - 1, by - 1, bx + font.width(badge) + 1, y + ABILITY_ICON_SIZE, 0x99000000);
            guiGraphics.drawString(font, badge, bx, by, 0xFFFFFF, false);
        }
    }

    // -----------------------------------------------------------------------

    private void renderAvailableAbilities(GuiGraphics guiGraphics, int panelX, int panelY, int hoverIdx) {
        int startX = panelX + 5;
        int startY = panelY - abilitiesScrollOffset * (ABILITY_ICON_SIZE + 2);

        List<Ability> displayedAbilities = currentTab == Tab.SHARED_ABILITIES
                ? buildDisplayedSharedAbilities()
                : availableAbilities;

        List<SubAbilityEntry> displayedEntries = currentTab == Tab.SHARED_ABILITIES
                ? buildDisplayedSharedEntries()
                : subAbilityEntries;

        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        for (int i = 0; i < displayedAbilities.size(); i++) {
            int row = i / iconsPerRow;
            int col = i % iconsPerRow;

            int x = startX + col * (ABILITY_ICON_SIZE + 2);
            int y = startY + row * (ABILITY_ICON_SIZE + 2);

            if (y >= panelY && y + ABILITY_ICON_SIZE <= panelY + ABILITIES_PANEL_HEIGHT - 15) {
                Ability ability = displayedAbilities.get(i);
                int si = (displayedEntries.size() > i && displayedEntries.get(i) != null)
                        ? displayedEntries.get(i).subIndex() : -1;
                drawSlot(guiGraphics, x - 1, y - 1, i == hoverIdx, false, false);
                renderAbilityIcon(guiGraphics, ability, x, y, si);
            }
        }
    }

    private List<Ability> buildDisplayedSharedAbilities() {
        List<Ability> result = new ArrayList<>();
        for (int i = 0; i < availableAbilities.size(); i++) {
            Ability a = availableAbilities.get(i);
            SubAbilityEntry e = subAbilityEntries.size() > i ? subAbilityEntries.get(i) : null;
            if (e != null || a.canBeShared) result.add(a);
        }
        return result;
    }

    private List<SubAbilityEntry> buildDisplayedSharedEntries() {
        List<SubAbilityEntry> result = new ArrayList<>();
        for (int i = 0; i < availableAbilities.size(); i++) {
            Ability a = availableAbilities.get(i);
            SubAbilityEntry e = subAbilityEntries.size() > i ? subAbilityEntries.get(i) : null;
            if (e != null || a.canBeShared) result.add(e);
        }
        return result;
    }

    private void renderAbilityWheelSection(GuiGraphics guiGraphics, int panelX, int wheelY, int mouseX, int mouseY) {
        drawDrawer(guiGraphics, panelX, wheelY, ABILITIES_PANEL_WIDTH, ABILITY_WHEEL_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.wheel_2", "Wheel %s", String.valueOf((abilityWheelIndex + 1))), panelX + 5, wheelY + 5);

        renderAbilityWheel(guiGraphics, panelX, wheelY + 15, mouseX, mouseY);
    }

    private void renderAbilityBarSection(GuiGraphics guiGraphics, int panelX, int barY, int mouseX, int mouseY) {
        drawDrawer(guiGraphics, panelX, barY, ABILITIES_PANEL_WIDTH, ABILITY_BAR_HEIGHT);
        heading(guiGraphics, Component.translatableWithFallback("lotmcraft.text.ability_bar", "Ability Bar %s/%s", String.valueOf(abilityBarPage + 1), String.valueOf(barPages())), panelX + 5, barY + 5);

        renderAbilityBar(guiGraphics, panelX, barY, mouseX, mouseY);
    }

    private void renderAbilityWheel(GuiGraphics guiGraphics, int panelX, int panelY, int mouseX, int mouseY) {
        int startX = panelX + 5;
        int startY = panelY;
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        for (int i = 0; i < ABILITY_WHEEL_MAX; i++) {
            int row = i / iconsPerRow;
            int col = i % iconsPerRow;
            int x = startX + col * (ABILITY_ICON_SIZE + 2);
            int y = startY + row * (ABILITY_ICON_SIZE + 2);

            boolean over = mouseX >= x && mouseX < x + ABILITY_ICON_SIZE && mouseY >= y && mouseY < y + ABILITY_ICON_SIZE;
            boolean copied = i < abilityWheelSlots.size() && i < abilityWheelIsCopied.size() && abilityWheelIsCopied.get(i);
            drawSlot(guiGraphics, x - 1, y - 1, over && draggedAbility == null, over && draggedAbility != null, copied);

            if (i < abilityWheelSlots.size() && draggedFromWheelIndex != i) {
                int si = abilityWheelSubIndexes.get(i);
                renderAbilityIcon(guiGraphics, abilityWheelSlots.get(i), x, y, si);
            }
        }
    }

    // Bar layout helpers: 2 rows x 5 columns
    private int barIconX(int slot, int panelX) {
        return panelX + 5 + (slot % BAR_COLS) * BAR_CELL_W + (BAR_CELL_W - ABILITY_ICON_SIZE) / 2;
    }

    private int barIconY(int slot, int barY) {
        return barY + 25 + (slot % BAR_PAGE_SLOTS / BAR_COLS) * BAR_CELL_H;
    }

    private int barSize() {
        return AbilityBarHelper.getSize(this.minecraft.player);
    }

    private int barPages() {
        return (barSize() + BAR_PAGE_SLOTS - 1) / BAR_PAGE_SLOTS;
    }

    private void resizeBar(int size) {
        int clamped = Math.max(5, Math.min(ABILITY_BAR_MAX, size));
        while (abilityBarSlots.size() > clamped) {
            abilityBarSlots.remove(abilityBarSlots.size() - 1);
            abilityBarSubIndexes.remove(abilityBarSubIndexes.size() - 1);
            abilityBarIsCopied.remove(abilityBarIsCopied.size() - 1);
        }
        trimBar();
        this.minecraft.player.getData(ModAttachments.ABILITY_BAR_COMPONENT).setSize(clamped);
        PacketHandler.sendToServer(new SetAbilityBarSizePacket(clamped));
        abilityBarPage = Math.min(abilityBarPage, barPages() - 1);
    }

    private void renderAbilityBar(GuiGraphics guiGraphics, int panelX, int barY, int mouseX, int mouseY) {
        abilityBarPage = Math.min(abilityBarPage, barPages() - 1);
        for (int i = abilityBarPage * BAR_PAGE_SLOTS; i < Math.min((abilityBarPage + 1) * BAR_PAGE_SLOTS, barSize()); i++) {
            int x = barIconX(i, panelX);
            int y = barIconY(i, barY);

            boolean over = mouseX >= x && mouseX < x + ABILITY_ICON_SIZE && mouseY >= y && mouseY < y + ABILITY_ICON_SIZE;
            boolean copied = i < abilityBarSlots.size() && i < abilityBarIsCopied.size() && abilityBarIsCopied.get(i);
            drawSlot(guiGraphics, x - 1, y - 1, over && draggedAbility == null, over && draggedAbility != null, copied);

            if (i < abilityBarSlots.size() && abilityBarSlots.get(i) != null && draggedFromBarIndex != i) {
                int si = abilityBarSubIndexes.get(i);
                renderAbilityIcon(guiGraphics, abilityBarSlots.get(i), x, y, si);
            }

            if (i % BAR_PAGE_SLOTS < BAR_COLS) {
                String keybind = abbreviateKeybind(KEYBIND_LABELS[i]);
                Component keybindText = Component.literal(keybind).withStyle(ChatFormatting.GRAY);
                int textWidth = this.font.width(keybindText);
                int textX = x + (ABILITY_ICON_SIZE - textWidth) / 2;
                int textY = y - 10;
                guiGraphics.drawString(this.font, keybindText, textX, textY, 0xFFAAAAAA, false);
            }
        }
    }

    private void renderSharedAbilitiesTab(GuiGraphics guiGraphics, int panelX, int sectionY) {
        String myUUID = this.minecraft.player.getStringUUID();
        List<String> myContributions = new ArrayList<>(ClientTeamData.getContributionsFor(myUUID));
        int maxSlots = ClientTeamData.getSlotsPerMember();
        List<String> allPooled = getAllPooledAbilities();

        drawDrawer(guiGraphics, panelX, sectionY, ABILITIES_PANEL_WIDTH, SHARED_POOL_HEIGHT);
        guiGraphics.drawString(this.font, Component.translatableWithFallback("lotmcraft.text.sharing", "Sharing").withStyle(ChatFormatting.BOLD), panelX + 5, sectionY + 3, TEXT_HEADING, true);

        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        int slotsToShow = allPooled.size();
        int myFilledCount = myContributions.size();
        int emptyOwnSlots = Math.max(0, maxSlots - myFilledCount);
        int totalSlots = slotsToShow + emptyOwnSlots;
        int totalRows = (int) Math.ceil((double) totalSlots / iconsPerRow);
        int visibleRows = (SHARED_POOL_HEIGHT - 14) / (ABILITY_ICON_SIZE + 2);
        maxSharedPoolScroll = Math.max(0, totalRows - visibleRows);

        for (int i = 0; i < slotsToShow; i++) {
            String abilityId = allPooled.get(i);
            int row = i / iconsPerRow - sharedPoolScrollOffset;
            int col = i % iconsPerRow;
            int ix = panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
            int iy = sectionY + 14 + row * (ABILITY_ICON_SIZE + 2);
            if (iy < sectionY + 14 || iy + ABILITY_ICON_SIZE > sectionY + SHARED_POOL_HEIGHT) continue;

            // Own contributions use the plain slot, other members' abilities get the brass-rimmed one
            boolean isMine = myContributions.contains(abilityId);
            drawSlot(guiGraphics, ix - 1, iy - 1, !isMine, false, false);

            Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
            if (ability != null && draggedFromSharedPoolIndex != i) {
                renderAbilityIcon(guiGraphics, ability, ix, iy, -1);
            }
        }

        for (int e = 0; e < emptyOwnSlots; e++) {
            int i = slotsToShow + e;
            int row = i / iconsPerRow - sharedPoolScrollOffset;
            int col = i % iconsPerRow;
            int ix = panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
            int iy = sectionY + 14 + row * (ABILITY_ICON_SIZE + 2);
            if (iy < sectionY + 14 || iy + ABILITY_ICON_SIZE > sectionY + SHARED_POOL_HEIGHT) continue;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            guiGraphics.blitSprite(SPR_SLOT_EMPTY, ix - 1, iy - 1, 18, 18);
        }

        int wheelY = sectionY + SHARED_POOL_HEIGHT + 5;
        drawDrawer(guiGraphics, panelX, wheelY, ABILITIES_PANEL_WIDTH, SHARED_WHEEL_HEIGHT);
        guiGraphics.drawString(this.font, Component.translatableWithFallback("lotmcraft.text.shared_wheel", "Shared Wheel").withStyle(ChatFormatting.BOLD), panelX + 5, wheelY + 3, TEXT_HEADING, true);

        int startX = panelX + 5;
        int startY = wheelY + 14;
        int iconsPerRowW = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int maxWheelSlots = iconsPerRowW * 2;

        if (allPooled.isEmpty()) {
            Component empty = Component.translatableWithFallback("lotmcraft.text.no_shared_abilities", "No shared abilities").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            int w = this.font.width(empty);
            guiGraphics.drawString(this.font, empty, panelX + (ABILITIES_PANEL_WIDTH - w) / 2, wheelY + 28, TEXT_DIM, false);
        } else {
            for (int i = 0; i < maxWheelSlots; i++) {
                int wx = startX + (i % iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
                int wy = startY + (i / iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
                drawSlot(guiGraphics, wx - 1, wy - 1, false, false, false);
                if (i < sharedWheelSlots.size() && draggedFromSharedWheelIndex != i) {
                    Ability ability = LOTMCraft.abilityHandler.getById(sharedWheelSlots.get(i));
                    if (ability != null) {
                        renderAbilityIcon(guiGraphics, ability, wx, wy, -1);
                    }
                }
            }
        }
    }

    private List<String> getAllPooledAbilities() {
        List<String> result = new ArrayList<>();
        String leaderUUID = ClientTeamData.getLeaderUUID();
        if (!leaderUUID.isEmpty()) {
            for (String id : ClientTeamData.getContributionsFor(leaderUUID)) {
                if (!result.contains(id)) result.add(id);
            }
        }
        for (String memberUUID : ClientTeamData.getMemberUUIDs()) {
            for (String id : ClientTeamData.getContributionsFor(memberUUID)) {
                if (!result.contains(id)) result.add(id);
            }
        }
        String myUUID = this.minecraft.player.getStringUUID();
        for (String id : ClientTeamData.getContributionsFor(myUUID)) {
            if (!result.contains(id)) result.add(id);
        }
        return result;
    }


    private void renderAbilityIcon(GuiGraphics guiGraphics, Ability ability, int x, int y, int subIndex) {
        if (ability.getTextureLocation() != null) {
            guiGraphics.blit(ability.getTextureLocation(), x, y, 0, 0, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE);
        } else {
            guiGraphics.fill(x, y, x + ABILITY_ICON_SIZE, y + ABILITY_ICON_SIZE, 0xFFFFFFFF);
            guiGraphics.renderOutline(x, y, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, 0xFF000000);
        }
        if (subIndex >= 0) {
            String badge = String.valueOf(subIndex);
            int bx = x + ABILITY_ICON_SIZE - font.width(badge) - 1;
            int by = y + ABILITY_ICON_SIZE - font.lineHeight + 1;
            guiGraphics.fill(bx - 1, by - 1, x + ABILITY_ICON_SIZE, y + ABILITY_ICON_SIZE, 0xCC0F0E13);
            guiGraphics.drawString(font, badge, bx, by, 0xF4D58A, false);
        }
    }

    /** Draws only the passive icon; hover + tooltip are handled by the passive section. */
    private void renderPassiveAbilityIcon(GuiGraphics guiGraphics, PassiveAbility ability, int x, int y) {
        if (ability.getTexture() != null) {
            guiGraphics.blit(ability.getTexture(), x, y, 0, 0, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE);
        } else {
            guiGraphics.fill(x, y, x + ABILITY_ICON_SIZE, y + ABILITY_ICON_SIZE, 0xFFFFFFFF);
            guiGraphics.renderOutline(x, y, ABILITY_ICON_SIZE, ABILITY_ICON_SIZE, 0xFF000000);
        }
    }

    private int getCopiedAbilityIndexAt(int mouseX, int mouseY, int panelX, int panelY) {
        List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int clipTop = panelY + 14;
        int clipBottom = panelY + COPIED_PANEL_HEIGHT - 2;

        for (int listIdx = 0; listIdx < ids.size(); listIdx++) {
            int row = listIdx / iconsPerRow - copiedScrollOffset;
            int col = listIdx % iconsPerRow;
            int ix = panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
            int iy = panelY + 14 + row * (ABILITY_ICON_SIZE + 2);
            if (iy < clipTop || iy + ABILITY_ICON_SIZE > clipBottom) continue;
            if (mouseX >= ix && mouseX <= ix + ABILITY_ICON_SIZE
                    && mouseY >= iy && mouseY <= iy + ABILITY_ICON_SIZE) {
                return listIdx;
            }
        }
        return -1;
    }

    private boolean handleSharedTabClick(int mouseX, int mouseY, int panelX, int sectionY) {
        if (!ClientTeamData.hasTeam()) return false;

        String myUUID = this.minecraft.player.getStringUUID();
        List<String> myContributions = new ArrayList<>(ClientTeamData.getContributionsFor(myUUID));
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        List<String> allPooled = getAllPooledAbilities();
        for (int i = 0; i < allPooled.size(); i++) {
            int row = i / iconsPerRow - sharedPoolScrollOffset;
            int ix = panelX + 5 + (i % iconsPerRow) * (ABILITY_ICON_SIZE + 2);
            int iy = sectionY + 14 + row * (ABILITY_ICON_SIZE + 2);
            if (iy < sectionY + 14 || iy + ABILITY_ICON_SIZE > sectionY + SHARED_POOL_HEIGHT) continue;
            if (mouseX >= ix && mouseX <= ix + ABILITY_ICON_SIZE && mouseY >= iy && mouseY <= iy + ABILITY_ICON_SIZE) {
                Ability ability = LOTMCraft.abilityHandler.getById(allPooled.get(i));
                if (ability == null) return false;
                draggedAbility = ability;
                draggedSubIndex = -1;
                draggedFromSharedPoolIndex = myContributions.contains(allPooled.get(i)) ? i : -1;
                draggedFromSharedWheelIndex = -1;
                draggedFromWheelIndex = -1;
                draggedFromBarIndex = -1;
                draggedFromAvailable = false;
                draggedFromCopiedIndex = -1;
                dragOffsetX = mouseX - ix;
                dragOffsetY = mouseY - iy;
                return true;
            }
        }

        int wheelY = sectionY + SHARED_POOL_HEIGHT + 5;
        int startX = panelX + 5;
        int startY = wheelY + 14;
        int iconsPerRowW = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int maxWheelSlots = iconsPerRowW * 2;

        for (int i = 0; i < maxWheelSlots; i++) {
            int wx = startX + (i % iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
            int wy = startY + (i / iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
            if (mouseX >= wx && mouseX <= wx + ABILITY_ICON_SIZE && mouseY >= wy && mouseY <= wy + ABILITY_ICON_SIZE) {
                if (i < sharedWheelSlots.size()) {
                    draggedAbility = LOTMCraft.abilityHandler.getById(sharedWheelSlots.get(i));
                    draggedSubIndex = -1;
                    draggedFromSharedWheelIndex = i;
                    draggedFromSharedPoolIndex = -1;
                    draggedFromWheelIndex = -1;
                    draggedFromBarIndex = -1;
                    draggedFromAvailable = false;
                    draggedFromCopiedIndex = -1;
                    dragOffsetX = mouseX - wx;
                    dragOffsetY = mouseY - wy;
                    return true;
                }
                return false;
            }
        }

        return false;
    }

    // =====================================================================================
    //  Input
    // =====================================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && showCorruption
                && corruptionPanel.mouseClicked(mouseX, mouseY, this.leftPos + this.imageWidth + 5, this.topPos)) {
            return true;
        }
        if (button == 0 && showFaction && FactionTabPanel.available()
                && factionPanel.mouseClicked(mouseX, mouseY, this.leftPos + this.imageWidth + 5, this.topPos)) {
            return true;
        }
        if (button == 0 && showCodex && isWhiteTower()
                && codexPanel.mouseClicked(mouseX, mouseY, this.leftPos + this.imageWidth + 5, this.topPos)) {
            return true;
        }
        if (button == 0 && showAbilities) {
            int baseLeftPos = this.leftPos;
            int panelX = baseLeftPos + this.imageWidth + 5;
            int panelY = this.topPos + 15;
            int slotY = panelY + ABILITIES_PANEL_HEIGHT + 5;

            if (isCopiedTab(currentTab)) {
                int copiedListIdx = getCopiedAbilityIndexAt((int) mouseX, (int) mouseY, panelX, panelY);
                if (copiedListIdx >= 0) {
                    List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
                    if (copiedListIdx < ids.size()) {
                        AbilityId parsed = AbilityId.parse(ids.get(copiedListIdx));
                        Ability ability = LOTMCraft.abilityHandler.getById(parsed.baseId());
                        if (ability != null) {
                            draggedAbility = ability;
                            draggedSubIndex = parsed.subIndex();
                            draggedFromCopiedIndex = copiedListIdx;
                            draggedFromWheelIndex = -1;
                            draggedFromBarIndex = -1;
                            draggedFromAvailable = false;
                            draggedFromSharedPoolIndex = -1;
                            draggedFromSharedWheelIndex = -1;
                            // Compute icon position for offset
                            int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
                            int row = copiedListIdx / iconsPerRow - copiedScrollOffset;
                            int col = copiedListIdx % iconsPerRow;
                            int ix = panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
                            int iy = panelY + 14 + row * (ABILITY_ICON_SIZE + 2);
                            dragOffsetX = (int) mouseX - ix;
                            dragOffsetY = (int) mouseY - iy;
                            return true;
                        }
                    }
                }

                int copiedWheelSlotY = panelY + COPIED_PANEL_HEIGHT + 5;
                int wheelSlot = getAbilityWheelSlot((int) mouseX, (int) mouseY, panelX, copiedWheelSlotY);
                if (wheelSlot >= 0 && wheelSlot < abilityWheelSlots.size()) {
                    draggedAbility = abilityWheelSlots.get(wheelSlot);
                    draggedSubIndex = abilityWheelSubIndexes.get(wheelSlot);
                    draggedFromWheelIndex = wheelSlot;
                    draggedFromBarIndex = -1;
                    draggedFromAvailable = false;
                    draggedFromCopiedIndex = -1;
                    dragOffsetX = (int) mouseX - getWheelSlotX(wheelSlot, panelX, copiedWheelSlotY);
                    dragOffsetY = (int) mouseY - getWheelSlotY(wheelSlot, panelX, copiedWheelSlotY);
                    return true;
                }

                int copiedBarSlotY = panelY + COPIED_PANEL_HEIGHT + 5 + ABILITY_WHEEL_HEIGHT + 5;
                int barSlot = getAbilityBarSlot((int) mouseX, (int) mouseY, panelX, copiedBarSlotY);
                if (barSlot >= 0 && barSlot < abilityBarSlots.size() && abilityBarSlots.get(barSlot) != null) {
                    draggedAbility = abilityBarSlots.get(barSlot);
                    draggedSubIndex = abilityBarSubIndexes.get(barSlot);
                    draggedFromBarIndex = barSlot;
                    draggedFromWheelIndex = -1;
                    draggedFromAvailable = false;
                    draggedFromCopiedIndex = -1;
                    dragOffsetX = (int) mouseX - getBarSlotX(barSlot, panelX, copiedBarSlotY);
                    dragOffsetY = (int) mouseY - getBarSlotY(barSlot, panelX, copiedBarSlotY);
                    return true;
                }

                return super.mouseClicked(mouseX, mouseY, button);
            }

            // ---- Normal tabs ----
            if (currentTab == Tab.SHARED_ABILITIES) {
                if (handleSharedTabClick((int) mouseX, (int) mouseY, panelX, slotY)) return true;
            }

            if (currentTab == Tab.ABILITY_WHEEL) {
                int wheelSlot = getAbilityWheelSlot((int) mouseX, (int) mouseY, panelX, slotY);
                if (wheelSlot >= 0 && wheelSlot < abilityWheelSlots.size()) {
                    draggedAbility = abilityWheelSlots.get(wheelSlot);
                    draggedSubIndex = abilityWheelSubIndexes.get(wheelSlot);
                    draggedFromWheelIndex = wheelSlot;
                    draggedFromBarIndex = -1;
                    draggedFromAvailable = false;
                    draggedFromCopiedIndex = -1;
                    dragOffsetX = (int) mouseX - getWheelSlotX(wheelSlot, panelX, slotY);
                    dragOffsetY = (int) mouseY - getWheelSlotY(wheelSlot, panelX, slotY);
                    return true;
                }
            } else if (currentTab == Tab.ABILITY_BAR) {
                int barSlot = getAbilityBarSlot((int) mouseX, (int) mouseY, panelX, slotY);
                if (barSlot >= 0 && barSlot < abilityBarSlots.size() && abilityBarSlots.get(barSlot) != null) {
                    draggedAbility = abilityBarSlots.get(barSlot);
                    draggedSubIndex = abilityBarSubIndexes.get(barSlot);
                    draggedFromBarIndex = barSlot;
                    draggedFromWheelIndex = -1;
                    draggedFromAvailable = false;
                    draggedFromCopiedIndex = -1;
                    dragOffsetX = (int) mouseX - getBarSlotX(barSlot, panelX, slotY);
                    dragOffsetY = (int) mouseY - getBarSlotY(barSlot, panelX, slotY);
                    return true;
                }
            }

            int availIdx = getAbilityIndexAt((int) mouseX, (int) mouseY, panelX, panelY);
            if (availIdx >= 0) {
                List<Ability> clickableAbilities = currentTab == Tab.SHARED_ABILITIES
                        ? buildDisplayedSharedAbilities() : availableAbilities;
                List<SubAbilityEntry> clickableEntries = currentTab == Tab.SHARED_ABILITIES
                        ? buildDisplayedSharedEntries() : subAbilityEntries;

                draggedAbility = clickableAbilities.get(availIdx);
                draggedSubIndex = (clickableEntries.size() > availIdx && clickableEntries.get(availIdx) != null)
                        ? clickableEntries.get(availIdx).subIndex() : -1;
                draggedFromWheelIndex = -1;
                draggedFromBarIndex = -1;
                draggedFromAvailable = true;
                draggedFromCopiedIndex = -1;
                dragOffsetX = (int) mouseX - getAbilityXByIndex(availIdx, panelX);
                dragOffsetY = (int) mouseY - getAbilityYByIndex(availIdx, panelY);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggedAbility != null) {
            int baseLeftPos = this.leftPos;
            int panelX = baseLeftPos + this.imageWidth + 5;
            int panelY = this.topPos + 15;
            int slotY = panelY + ABILITIES_PANEL_HEIGHT + 5;

            if (isCopiedTab(currentTab) || draggedFromCopiedIndex >= 0) {
                int copiedWheelSlotY = panelY + COPIED_PANEL_HEIGHT + 5;
                int copiedBarSlotY = copiedWheelSlotY + ABILITY_WHEEL_HEIGHT + 5;

                if (draggedFromCopiedIndex >= 0) {
                    if (isInAbilityWheelArea((int) mouseX, (int) mouseY, panelX, copiedWheelSlotY)) {
                        int targetSlot = getAbilityWheelSlot((int) mouseX, (int) mouseY, panelX, copiedWheelSlotY);
                        if (targetSlot >= 0 && targetSlot < ABILITY_WHEEL_MAX) {
                            if (targetSlot < abilityWheelSlots.size()) {
                                abilityWheelSlots.set(targetSlot, draggedAbility);
                                abilityWheelSubIndexes.set(targetSlot, draggedSubIndex);
                                abilityWheelIsCopied.set(targetSlot, true);
                            } else {
                                while (abilityWheelSlots.size() < targetSlot) {
                                    abilityWheelSlots.add(draggedAbility);
                                    abilityWheelSubIndexes.add(-1);
                                    abilityWheelIsCopied.add(false);
                                }
                                abilityWheelSlots.add(draggedAbility);
                                abilityWheelSubIndexes.add(draggedSubIndex);
                                abilityWheelIsCopied.add(true);
                            }
                            PacketHandler.sendToServer(new SyncAbilityWheelAbilitiesPacket(wheelSlotsToIdList()));
                        }
                    } else if (isInAbilityBarArea((int) mouseX, (int) mouseY, panelX, copiedBarSlotY)) {
                        int targetSlot = getAbilityBarSlot((int) mouseX, (int) mouseY, panelX, copiedBarSlotY);
                        if (targetSlot >= 0 && targetSlot < barSize()) {
                            placeBar(targetSlot, draggedAbility, draggedSubIndex, true);
                            PacketHandler.sendToServer(new SyncAbilityBarAbilitiesPacket(barSlotsToIdList()));
                        }
                    }
                } else if (draggedFromWheelIndex >= 0) {
                    if (isInAbilityWheelArea((int) mouseX, (int) mouseY, panelX, copiedWheelSlotY)) {
                        int targetSlot = getAbilityWheelSlot((int) mouseX, (int) mouseY, panelX, copiedWheelSlotY);
                        if (targetSlot >= 0 && targetSlot < ABILITY_WHEEL_MAX && targetSlot != draggedFromWheelIndex) {
                            if (targetSlot < abilityWheelSlots.size()) {
                                Ability temp = abilityWheelSlots.get(targetSlot);
                                int tempSi = abilityWheelSubIndexes.get(targetSlot);
                                boolean tempCopied = abilityWheelIsCopied.get(targetSlot);
                                boolean draggedCopied = abilityWheelIsCopied.get(draggedFromWheelIndex);
                                abilityWheelSlots.set(targetSlot, draggedAbility);
                                abilityWheelSubIndexes.set(targetSlot, draggedSubIndex);
                                abilityWheelIsCopied.set(targetSlot, draggedCopied);
                                abilityWheelSlots.set(draggedFromWheelIndex, temp);
                                abilityWheelSubIndexes.set(draggedFromWheelIndex, tempSi);
                                abilityWheelIsCopied.set(draggedFromWheelIndex, tempCopied);
                            } else {
                                boolean wasCopied = abilityWheelIsCopied.get(draggedFromWheelIndex);
                                abilityWheelSlots.remove(draggedFromWheelIndex);
                                abilityWheelSubIndexes.remove(draggedFromWheelIndex);
                                abilityWheelIsCopied.remove(draggedFromWheelIndex);
                                abilityWheelSlots.add(draggedAbility);
                                abilityWheelSubIndexes.add(draggedSubIndex);
                                abilityWheelIsCopied.add(wasCopied);
                            }
                        } else if (targetSlot < 0) {
                            abilityWheelSlots.remove(draggedFromWheelIndex);
                            abilityWheelSubIndexes.remove(draggedFromWheelIndex);
                            abilityWheelIsCopied.remove(draggedFromWheelIndex);
                        }
                    } else {
                        abilityWheelSlots.remove(draggedFromWheelIndex);
                        abilityWheelSubIndexes.remove(draggedFromWheelIndex);
                        abilityWheelIsCopied.remove(draggedFromWheelIndex);
                    }
                    PacketHandler.sendToServer(new SyncAbilityWheelAbilitiesPacket(wheelSlotsToIdList()));
                } else if (draggedFromBarIndex >= 0) {
                    if (isInAbilityBarArea((int) mouseX, (int) mouseY, panelX, copiedBarSlotY)) {
                        int targetSlot = getAbilityBarSlot((int) mouseX, (int) mouseY, panelX, copiedBarSlotY);
                        if (targetSlot >= 0 && targetSlot < barSize() && targetSlot != draggedFromBarIndex) {
                            swapBar(draggedFromBarIndex, targetSlot);
                        } else if (targetSlot < 0) {
                            clearBar(draggedFromBarIndex);
                        }
                    } else {
                        clearBar(draggedFromBarIndex);
                    }
                    PacketHandler.sendToServer(new SyncAbilityBarAbilitiesPacket(barSlotsToIdList()));
                }

                clearDragState();
                return true;
            }

            if (currentTab == Tab.ABILITY_WHEEL) {
                if (isInAbilityWheelArea((int) mouseX, (int) mouseY, panelX, slotY)) {
                    int targetSlot = getAbilityWheelSlot((int) mouseX, (int) mouseY, panelX, slotY);
                    if (targetSlot >= 0 && targetSlot < ABILITY_WHEEL_MAX) {
                        if (draggedFromAvailable) {
                            if (targetSlot < abilityWheelSlots.size()) {
                                abilityWheelSlots.set(targetSlot, draggedAbility);
                                abilityWheelSubIndexes.set(targetSlot, draggedSubIndex);
                                abilityWheelIsCopied.set(targetSlot, false);
                            } else {
                                while (abilityWheelSlots.size() < targetSlot) {
                                    abilityWheelSlots.add(draggedAbility);
                                    abilityWheelSubIndexes.add(-1);
                                    abilityWheelIsCopied.add(false);
                                }
                                abilityWheelSlots.add(draggedAbility);
                                abilityWheelSubIndexes.add(draggedSubIndex);
                                abilityWheelIsCopied.add(false);
                            }
                        } else if (draggedFromWheelIndex >= 0) {
                            if (targetSlot < abilityWheelSlots.size() && targetSlot != draggedFromWheelIndex) {
                                Ability temp = abilityWheelSlots.get(targetSlot);
                                int tempSi = abilityWheelSubIndexes.get(targetSlot);
                                boolean tempCopied = abilityWheelIsCopied.get(targetSlot);
                                boolean draggedCopied = abilityWheelIsCopied.get(draggedFromWheelIndex);
                                abilityWheelSlots.set(targetSlot, draggedAbility);
                                abilityWheelSubIndexes.set(targetSlot, draggedSubIndex);
                                abilityWheelIsCopied.set(targetSlot, draggedCopied);
                                abilityWheelSlots.set(draggedFromWheelIndex, temp);
                                abilityWheelSubIndexes.set(draggedFromWheelIndex, tempSi);
                                abilityWheelIsCopied.set(draggedFromWheelIndex, tempCopied);
                            } else if (targetSlot >= abilityWheelSlots.size()) {
                                boolean wasCopied = abilityWheelIsCopied.get(draggedFromWheelIndex);
                                abilityWheelSlots.remove(draggedFromWheelIndex);
                                abilityWheelSubIndexes.remove(draggedFromWheelIndex);
                                abilityWheelIsCopied.remove(draggedFromWheelIndex);
                                abilityWheelSlots.add(draggedAbility);
                                abilityWheelSubIndexes.add(draggedSubIndex);
                                abilityWheelIsCopied.add(wasCopied);
                            }
                        }
                    }
                } else {
                    if (!draggedFromAvailable && draggedFromWheelIndex >= 0) {
                        abilityWheelSlots.remove(draggedFromWheelIndex);
                        abilityWheelSubIndexes.remove(draggedFromWheelIndex);
                        abilityWheelIsCopied.remove(draggedFromWheelIndex);
                    }
                }
                PacketHandler.sendToServer(new SyncAbilityWheelAbilitiesPacket(wheelSlotsToIdList()));

            } else if (currentTab == Tab.ABILITY_BAR) {
                if (isInAbilityBarArea((int) mouseX, (int) mouseY, panelX, slotY)) {
                    int targetSlot = getAbilityBarSlot((int) mouseX, (int) mouseY, panelX, slotY);
                    if (targetSlot >= 0 && targetSlot < barSize()) {
                        if (draggedFromAvailable) {
                            placeBar(targetSlot, draggedAbility, draggedSubIndex, false);
                        } else if (draggedFromBarIndex >= 0 && targetSlot != draggedFromBarIndex) {
                            swapBar(draggedFromBarIndex, targetSlot);
                        }
                    }
                } else {
                    if (!draggedFromAvailable && draggedFromBarIndex >= 0) {
                        clearBar(draggedFromBarIndex);
                    }
                }
                PacketHandler.sendToServer(new SyncAbilityBarAbilitiesPacket(barSlotsToIdList()));

            } else if (currentTab == Tab.SHARED_ABILITIES && draggedAbility != null) {
                int sectionY = panelY + ABILITIES_PANEL_HEIGHT + 5;
                String myUUID = this.minecraft.player.getStringUUID();
                List<String> myContributions = new ArrayList<>(ClientTeamData.getContributionsFor(myUUID));
                String draggedId = draggedAbility.getId();

                boolean inPoolArea = (int) mouseX >= panelX && (int) mouseX <= panelX + ABILITIES_PANEL_WIDTH
                        && (int) mouseY >= sectionY && (int) mouseY <= sectionY + SHARED_POOL_HEIGHT;

                int wheelY = sectionY + SHARED_POOL_HEIGHT + 5;
                int startX = panelX + 5;
                int startY = wheelY + 14;
                int iconsPerRowW = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
                int maxWheelSlots = iconsPerRowW * 2;

                int targetWheelSlot = -1;
                for (int i = 0; i < maxWheelSlots; i++) {
                    int wx = startX + (i % iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
                    int wy = startY + (i / iconsPerRowW) * (ABILITY_ICON_SIZE + 2);
                    if ((int) mouseX >= wx && (int) mouseX <= wx + ABILITY_ICON_SIZE
                            && (int) mouseY >= wy && (int) mouseY <= wy + ABILITY_ICON_SIZE) {
                        targetWheelSlot = i;
                        break;
                    }
                }

                if (draggedFromAvailable) {
                    if (inPoolArea && !myContributions.contains(draggedId)) {
                        myContributions.add(draggedId);
                        PacketHandler.sendToServer(new SyncSharedAbilitiesPacket(new ArrayList<>(myContributions)));
                    }
                } else if (draggedFromSharedWheelIndex >= 0) {
                    if (targetWheelSlot >= 0 && targetWheelSlot != draggedFromSharedWheelIndex) {
                        sharedWheelSlots.remove(draggedFromSharedWheelIndex);
                        sharedWheelSlots.add(Math.min(targetWheelSlot, sharedWheelSlots.size()), draggedId);
                    } else if (targetWheelSlot < 0 && !inPoolArea) {
                        sharedWheelSlots.remove(draggedFromSharedWheelIndex);
                    }
                } else if (draggedFromSharedPoolIndex >= 0) {
                    if (targetWheelSlot >= 0) {
                        List<String> allPooled = getAllPooledAbilities();
                        if (allPooled.contains(draggedId) && !sharedWheelSlots.contains(draggedId)) {
                            if (targetWheelSlot < sharedWheelSlots.size()) {
                                sharedWheelSlots.add(targetWheelSlot, draggedId);
                            } else {
                                sharedWheelSlots.add(draggedId);
                            }
                        }
                    } else if (!inPoolArea) {
                        myContributions.remove(draggedId);
                        sharedWheelSlots.remove(draggedId);
                        AbilityWheelClientData.setSharedWheelAbilities(sharedWheelSlots);
                        PacketHandler.sendToServer(new SyncSharedAbilitiesPacket(new ArrayList<>(myContributions)));
                    }
                } else {
                    if (targetWheelSlot >= 0) {
                        List<String> allPooled = getAllPooledAbilities();
                        if (allPooled.contains(draggedId) && !sharedWheelSlots.contains(draggedId)) {
                            int mySeq = BeyonderData.getSequence(this.minecraft.player);
                            int reqSeq = draggedAbility.lowestSequenceUsable();
                            if (reqSeq >= 0 && mySeq > reqSeq) {
                                this.minecraft.player.displayClientMessage(
                                        Component.translatableWithFallback("lotmcraft.text.your_sequence_is_too_low_to", "Your sequence is too low to use this ability.").withStyle(ChatFormatting.RED), true);
                            } else {
                                if (targetWheelSlot < sharedWheelSlots.size()) {
                                    sharedWheelSlots.add(targetWheelSlot, draggedId);
                                } else {
                                    sharedWheelSlots.add(draggedId);
                                }
                            }
                        }
                    }
                }
            }

            AbilityWheelClientData.setSharedWheelAbilities(sharedWheelSlots);
            clearDragState();
            return true;
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void clearDragState() {
        draggedAbility = null;
        draggedSubIndex = -1;
        draggedFromWheelIndex = -1;
        draggedFromBarIndex = -1;
        draggedFromSharedWheelIndex = -1;
        draggedFromSharedPoolIndex = -1;
        draggedFromAvailable = false;
        draggedFromCopiedIndex = -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (showCorruption && corruptionPanel.mouseScrolled(mouseX, mouseY, this.leftPos + this.imageWidth + 5, this.topPos, scrollY)) {
            return true;
        }
        if (showAbilities) {
            int baseLeftPos = this.leftPos;
            int panelX = baseLeftPos + this.imageWidth + 5;
            int panelY = this.topPos + 15;

            if (isCopiedTab(currentTab)) {
                // Scroll the copied-ability pool
                if (mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                        mouseY >= panelY && mouseY <= panelY + COPIED_PANEL_HEIGHT) {
                    copiedScrollOffset = Math.max(0, Math.min(maxCopiedScroll, copiedScrollOffset - (int) scrollY));
                    return true;
                }
            } else {
                if (mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                        mouseY >= panelY && mouseY <= panelY + ABILITIES_PANEL_HEIGHT - 15) {
                    abilitiesScrollOffset = Math.max(0, Math.min(maxAbilitiesScroll, abilitiesScrollOffset - (int) scrollY));
                    return true;
                }

                if (currentTab == Tab.ABILITY_BAR && scrollY != 0) {
                    int barY = this.topPos + 15 + ABILITIES_PANEL_HEIGHT + 5;
                    if (mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                            mouseY >= barY && mouseY <= barY + ABILITY_BAR_HEIGHT) {
                        abilityBarPage = Math.floorMod(abilityBarPage - (int) Math.signum(scrollY), barPages());
                        return true;
                    }
                }

                if (currentTab == Tab.SHARED_ABILITIES) {
                    int slotY = this.topPos + 15 + ABILITIES_PANEL_HEIGHT + 5;
                    if (mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                            mouseY >= slotY && mouseY <= slotY + SHARED_POOL_HEIGHT) {
                        sharedPoolScrollOffset = Math.max(0, Math.min(maxSharedPoolScroll, sharedPoolScrollOffset - (int) scrollY));
                        return true;
                    }
                }
            }
        }

        if (showActing) {
            int panelX = this.leftPos + this.imageWidth + 5;
            if (mouseX >= panelX && mouseX <= panelX + ACTING_PANEL_WIDTH &&
                    mouseY >= actingListTop && mouseY <= this.topPos + ACTING_PANEL_HEIGHT) {
                actingScrollOffset = Math.max(0, Math.min(maxActingScroll, actingScrollOffset - (int) (scrollY * 10)));
                return true;
            }
        }

        if (showQuests) {
            int baseLeftPos = this.leftPos;
            int panelX = baseLeftPos + this.imageWidth + 5;
            int panelY = this.topPos;

            if (mouseX >= panelX && mouseX <= panelX + QUESTS_PANEL_WIDTH &&
                    mouseY >= panelY && mouseY <= panelY + COMPLETED_QUESTS_HEIGHT) {
                completedQuestsScrollOffset = Math.max(0, Math.min(maxCompletedQuestsScroll, completedQuestsScrollOffset - (int) scrollY));
                updateCompletedQuestsScroll();
                return true;
            }
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // =====================================================================================
    //  Hit-test helpers
    // =====================================================================================

    private int getAbilityIndexAt(int mouseX, int mouseY, int panelX, int panelY) {
        int adjustedMouseY = mouseY - 15;
        int startX = panelX + 5;
        int startY = panelY - (abilitiesScrollOffset * (ABILITY_ICON_SIZE + 2));
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        int clipBottom = panelY + ABILITIES_PANEL_HEIGHT - 15;

        List<Ability> displayedAbilities = currentTab == Tab.SHARED_ABILITIES
                ? buildDisplayedSharedAbilities() : availableAbilities;

        for (int i = 0; i < displayedAbilities.size(); i++) {
            int row = i / iconsPerRow;
            int col = i % iconsPerRow;
            int x = startX + col * (ABILITY_ICON_SIZE + 2);
            int y = startY + row * (ABILITY_ICON_SIZE + 2);

            if (y < panelY || y + ABILITY_ICON_SIZE > clipBottom) continue;

            if (mouseX >= x && mouseX <= x + ABILITY_ICON_SIZE &&
                    adjustedMouseY >= y && adjustedMouseY <= y + ABILITY_ICON_SIZE) {
                return i;
            }
        }

        return -1;
    }

    private int getAbilityXByIndex(int index, int panelX) {
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int col = index % iconsPerRow;
        return panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
    }

    private int getAbilityYByIndex(int index, int panelY) {
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int row = index / iconsPerRow;
        return panelY - abilitiesScrollOffset * (ABILITY_ICON_SIZE + 2) + row * (ABILITY_ICON_SIZE + 2) + 15;
    }

    private boolean isInAbilityWheelArea(int mouseX, int mouseY, int panelX, int wheelY) {
        return mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                mouseY >= wheelY + 15 && mouseY <= wheelY + ABILITY_WHEEL_HEIGHT;
    }

    private boolean isInAbilityBarArea(int mouseX, int mouseY, int panelX, int barY) {
        return mouseX >= panelX && mouseX <= panelX + ABILITIES_PANEL_WIDTH &&
                mouseY >= barY + 15 && mouseY <= barY + ABILITY_BAR_HEIGHT;
    }

    private int getAbilityWheelSlot(int mouseX, int mouseY, int panelX, int wheelY) {
        int startX = panelX + 5;
        int startY = wheelY + 15;
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);

        for (int i = 0; i < ABILITY_WHEEL_MAX; i++) {
            int row = i / iconsPerRow;
            int col = i % iconsPerRow;
            int x = startX + col * (ABILITY_ICON_SIZE + 2);
            int y = startY + row * (ABILITY_ICON_SIZE + 2);

            if (mouseX >= x && mouseX <= x + ABILITY_ICON_SIZE &&
                    mouseY >= y && mouseY <= y + ABILITY_ICON_SIZE) {
                return i;
            }
        }
        return -1;
    }

    private int getAbilityBarSlot(int mouseX, int mouseY, int panelX, int barY) {
        for (int i = abilityBarPage * BAR_PAGE_SLOTS; i < Math.min((abilityBarPage + 1) * BAR_PAGE_SLOTS, barSize()); i++) {
            int x = barIconX(i, panelX);
            int y = barIconY(i, barY);

            if (mouseX >= x && mouseX <= x + ABILITY_ICON_SIZE &&
                    mouseY >= y && mouseY <= y + ABILITY_ICON_SIZE) {
                return i;
            }
        }
        return -1;
    }

    private int getWheelSlotX(int slot, int panelX, int wheelY) {
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int col = slot % iconsPerRow;
        return panelX + 5 + col * (ABILITY_ICON_SIZE + 2);
    }

    private int getWheelSlotY(int slot, int panelX, int wheelY) {
        int iconsPerRow = (ABILITIES_PANEL_WIDTH - 10) / (ABILITY_ICON_SIZE + 2);
        int row = slot / iconsPerRow;
        return wheelY + 15 + row * (ABILITY_ICON_SIZE + 2);
    }

    private int getBarSlotX(int slot, int panelX, int barY) {
        return barIconX(slot, panelX);
    }

    private int getBarSlotY(int slot, int panelX, int barY) {
        return barIconY(slot, barY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title.getString(), this.titleLabelX, this.titleLabelY, 0xCCCCCC, true);
    }
}