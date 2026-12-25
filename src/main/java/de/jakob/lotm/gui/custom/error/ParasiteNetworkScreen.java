package de.jakob.lotm.gui.custom.error;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.error.ErrorActionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ParasiteNetworkScreen extends Screen {

    private static final int PANEL_W = 380;
    private static final int PANEL_H = 256;
    private static final int BAR_H = 18;
    private static final int ACTION_ROWS = 5;
    private static final int ACTION_STEP = 20;
    private static final int LIST_W = 124;
    private static final int ROW_H = 20;
    private static final int VISIBLE_ROWS = 8;
    private static final int ACCENT = 0xFF4742C9;

    private CompoundTag data;
    private final List<CompoundTag> avatars = new ArrayList<>();
    private UUID selected;
    private int scroll;
    private boolean confirmRecall;

    public ParasiteNetworkScreen(CompoundTag data) {
        super(Component.translatable("gui.lotmcraft.parasite_network.title"));
        read(data);
    }

    public void update(CompoundTag data) {
        read(data);
        rebuildWidgets();
    }

    private void read(CompoundTag data) {
        this.data = data;
        avatars.clear();
        ListTag list = data.getList("avatars", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) avatars.add(list.getCompound(i));
        if (selected == null || avatars.stream().noneMatch(a -> a.getUUID("id").equals(selected))) {
            selected = avatars.isEmpty() ? null : avatars.get(0).getUUID("id");
            confirmRecall = false;
        }
        scroll = Math.max(0, Math.min(scroll, avatars.size() - VISIBLE_ROWS));
    }

    private CompoundTag current() {
        if (selected == null) return null;
        for (CompoundTag avatar : avatars) {
            if (avatar.getUUID("id").equals(selected)) return avatar;
        }
        return null;
    }

    private int left() {
        return (width - PANEL_W) / 2;
    }

    private int top() {
        return Math.max(2, (height - PANEL_H) / 2);
    }

    private int bottomBarY() {
        return top() + PANEL_H - BAR_H - 6;
    }

    private int detailX() {
        return left() + LIST_W + 18;
    }

    private int detailWidth() {
        return PANEL_W - (LIST_W + 18) - 8;
    }

    private void send(String key, CompoundTag tag) {
        PacketHandler.sendToServer(new ErrorActionPacket(key, tag));
    }

    private void sendFor(String key) {
        CompoundTag tag = new CompoundTag();
        if (selected != null) tag.putUUID("id", selected);
        send(key, tag);
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("gui.lotmcraft.parasite_network." + key, args);
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();

        // avatar list
        for (int row = 0; row < VISIBLE_ROWS && row + scroll < avatars.size(); row++) {
            CompoundTag avatar = avatars.get(row + scroll);
            UUID id = avatar.getUUID("id");
            MutableComponent label = Component.literal(trim(avatar.getString("name"), 13)).append(" ").append(stageMark(avatar));
            if (id.equals(selected)) label = Component.literal("> ").append(label).withStyle(ChatFormatting.YELLOW);
            addRenderableWidget(Button.builder(label, b -> {
                selected = id;
                confirmRecall = false;
                rebuildWidgets();
            }).bounds(x + 8, y + 24 + row * ROW_H, LIST_W, ROW_H - 2).build());
        }

        // actions for the selected avatar
        CompoundTag avatar = current();
        if (avatar != null) {
            String stage = avatar.getString("stage");
            boolean deep = "DEEP".equals(stage);
            boolean controlled = avatar.getBoolean("controlled");
            int bx = detailX();
            int bw = (detailWidth() - 4) / 2;
            int bh = 18;
            // anchor the action grid just above the bottom bar so it never overlaps it
            int by = bottomBarY() - 8 - (ACTION_ROWS - 1) * ACTION_STEP - bh;

            addAction(t("locate"), bx, by, bw, bh, true, () -> {
                sendFor("parasite_locate");
                onClose();
            });
            addAction(avatar.getBoolean("spectated") ? t("watching") : t("spectate"), bx + bw + 4, by, bw, bh,
                    !avatar.getBoolean("spectated") && !controlled, () -> {
                        sendFor("parasite_spectate");
                        onClose();
                    });

            addAction(controlled ? t("controlled") : t("control"), bx, by + 1 * ACTION_STEP, bw, bh, deep && !controlled, () -> {
                sendFor("parasite_control");
                onClose();
            });
            addAction(t("deepen"), bx + bw + 4, by + 1 * ACTION_STEP, bw, bh, "INITIAL".equals(stage) && !avatar.getBoolean("pending"),
                    () -> sendFor("parasite_deepen"));

            addAction(t("follow"), bx, by + 2 * ACTION_STEP, bw, bh, deep && !controlled, () -> sendFor("parasite_follow"));
            addAction(t("stay"), bx + bw + 4, by + 2 * ACTION_STEP, bw, bh, deep && !controlled, () -> sendFor("parasite_stay"));

            addAction(t("move_here"), bx, by + 3 * ACTION_STEP, bw, bh, deep && !controlled, () -> sendFor("parasite_move"));
            String stance = avatar.getString("stance");
            addAction(t("stance", t("stance." + stance.toLowerCase(Locale.ROOT))), bx + bw + 4, by + 3 * ACTION_STEP, bw, bh, deep && !controlled, () -> {
                CompoundTag tag = new CompoundTag();
                tag.putUUID("id", selected);
                tag.putString("stance", nextStance(stance));
                send("parasite_stance", tag);
            });

            addAction(t("inventory"), bx, by + 4 * ACTION_STEP, bw, bh, deep && !controlled && avatar.getBoolean("loaded") && avatar.getBoolean("inRange"), () -> {
                sendFor("parasite_inventory");
            });
            addAction(confirmRecall ? t("recall_confirm").copy().withStyle(ChatFormatting.RED) : t("recall"), bx + bw + 4, by + 4 * ACTION_STEP, bw, bh, !controlled, () -> {
                if (!confirmRecall) {
                    confirmRecall = true;
                    rebuildWidgets();
                    return;
                }
                confirmRecall = false;
                sendFor("parasite_recall");
            });
        }

        // bottom bar
        int bottom = bottomBarY();
        int closeW = 76;
        int returnW = 92;
        int wormW = PANEL_W - 16 - closeW - returnW - 8;
        addRenderableWidget(Button.builder(t("worm", characteristicLabel(data.getInt("wormChar"))), b -> cycleCharacteristic())
                .bounds(x + 8, bottom, wormW, BAR_H).build());
        boolean away = data.getBoolean("spectating") || data.getBoolean("controlling");
        Button back = Button.builder(t("return"), b -> {
            send("parasite_return", new CompoundTag());
            onClose();
        }).bounds(x + 8 + wormW + 4, bottom, returnW, BAR_H).build();
        back.active = away;
        addRenderableWidget(back);
        addRenderableWidget(Button.builder(t("close"), b -> onClose())
                .bounds(x + PANEL_W - 8 - closeW, bottom, closeW, BAR_H).build());
    }

    private void addAction(Component label, int x, int y, int w, int h, boolean active, Runnable action) {
        Button button = Button.builder(label, b -> action.run()).bounds(x, y, w, h).build();
        button.active = active;
        addRenderableWidget(button);
    }

    private void drawClipped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color, boolean shadow) {
        if (font.width(text) <= maxWidth) {
            graphics.drawString(font, text, x, y, color, shadow);
            return;
        }
        int ellipsis = font.width("…");
        FormattedText cut = font.substrByWidth(text, maxWidth - ellipsis);
        FormattedCharSequence seq = Language.getInstance().getVisualOrder(FormattedText.composite(cut, Component.literal("…")));
        graphics.drawString(font, seq, x, y, color, shadow);
    }

    private static String nextStance(String stance) {
        return switch (stance) {
            case "DEFENSIVE" -> "AGGRESSIVE";
            case "AGGRESSIVE" -> "PASSIVE";
            default -> "DEFENSIVE";
        };
    }

    private void cycleCharacteristic() {
        ListTag chars = data.getList("chars", Tag.TAG_COMPOUND);
        List<Integer> options = new ArrayList<>();
        options.add(-1);
        for (int i = 0; i < chars.size(); i++) options.add(chars.getCompound(i).getInt("seq"));
        int index = options.indexOf(data.getInt("wormChar"));
        int next = options.get((index + 1) % options.size());
        CompoundTag tag = new CompoundTag();
        tag.putInt("seq", next);
        send("parasite_char", tag);
    }

    private Component characteristicLabel(int seq) {
        if (seq < 1) return t("worm_none");
        ListTag chars = data.getList("chars", Tag.TAG_COMPOUND);
        for (int i = 0; i < chars.size(); i++) {
            CompoundTag tag = chars.getCompound(i);
            if (tag.getInt("seq") == seq) {
                return Component.literal(sequenceName(tag.getString("pathway"), seq) + " x" + tag.getInt("stacks"));
            }
        }
        return t("worm_none");
    }

    private static String sequenceName(String pathway, int seq) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        String name = info == null ? pathway : info.getSequenceName(seq);
        return (name == null || name.isEmpty() ? pathway : name) + " (" + seq + ")";
    }

    private static Component stageMark(CompoundTag avatar) {
        return switch (avatar.getString("stage")) {
            case "DEEP" -> Component.literal("●").withStyle(ChatFormatting.DARK_RED);
            case "TRANSFORMING" -> Component.literal("◐").withStyle(ChatFormatting.GOLD);
            default -> Component.literal("○").withStyle(ChatFormatting.GRAY);
        };
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = left();
        if (mouseX >= x + 8 && mouseX <= x + 8 + LIST_W && avatars.size() > VISIBLE_ROWS) {
            int before = scroll;
            scroll = Math.max(0, Math.min(avatars.size() - VISIBLE_ROWS, scroll - (int) Math.signum(scrollY)));
            if (scroll != before) rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();

        graphics.drawString(font, title, x + 8, y + 8, 0xFFFFFF, true);
        Component count = t("count", avatars.size(), data.getInt("max"));
        graphics.drawString(font, count, x + PANEL_W - 8 - font.width(count), y + 8, 0xAAAAAA, false);

        if (avatars.isEmpty()) {
            graphics.drawWordWrap(font, t("empty"), x + 10, y + 30, LIST_W - 4, 0x888888);
        } else if (avatars.size() > VISIBLE_ROWS) {
            graphics.drawString(font, (scroll + 1) + "-" + Math.min(avatars.size(), scroll + VISIBLE_ROWS) + "/" + avatars.size(),
                    x + 8, y + 24 + VISIBLE_ROWS * ROW_H + 2, 0x777777, false);
        }

        CompoundTag avatar = current();
        if (avatar == null) return;
        int dx = detailX();
        int dw = detailWidth();
        int dy = y + 26;
        int line = 11;

        drawClipped(graphics, Component.literal(avatar.getString("name")).withStyle(ChatFormatting.BOLD), dx, dy, dw, 0xFFFFFF, true);
        dy += line + 2;

        String stage = avatar.getString("stage");
        Component stageText = switch (stage) {
            case "DEEP" -> t("stage.deep");
            case "TRANSFORMING" -> t("stage.transforming", Math.round(avatar.getFloat("progress") * 100));
            default -> avatar.getBoolean("pending") ? t("stage.pending") : t("stage.initial");
        };
        drawClipped(graphics, stageText, dx, dy, dw, 0xD0C0FF, false);
        dy += line;

        int dist = avatar.getInt("dist");
        Component where = t("where", avatar.getInt("x"), avatar.getInt("y"), avatar.getInt("z"),
                dist >= 0 ? t("distance", dist) : t("elsewhere", avatar.getString("dim")));
        drawClipped(graphics, where, dx, dy, dw, 0xBBBBBB, false);
        dy += line;

        int charSeq = avatar.getInt("charSeq");
        drawClipped(graphics, t("characteristic", charSeq >= 1 && charSeq <= 9
                ? Component.literal(sequenceName(avatar.getString("charPathway"), charSeq)) : t("none")), dx, dy, dw, 0xBBBBBB, false);
        dy += line;

        int hostSeq = avatar.getInt("hostSeq");
        if (hostSeq >= 1 && hostSeq <= 9) {
            drawClipped(graphics, t("host_powers", Component.literal(sequenceName(avatar.getString("hostPathway"), hostSeq))), dx, dy, dw, 0xBBBBBB, false);
            dy += line;
        }

        if ("DEEP".equals(stage)) {
            drawClipped(graphics, t("orders", t("movement." + avatar.getString("movement").toLowerCase(Locale.ROOT)),
                    t("stance." + avatar.getString("stance").toLowerCase(Locale.ROOT))), dx, dy, dw, 0xBBBBBB, false);
            dy += line;
        }

        if (avatar.contains("health")) {
            drawClipped(graphics, t("health", Math.round(avatar.getFloat("health")), Math.round(avatar.getFloat("maxHealth"))), dx, dy, dw, 0xBBBBBB, false);
        } else if (!avatar.getBoolean("loaded")) {
            drawClipped(graphics, t("unloaded"), dx, dy, dw, 0x888888, false);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        graphics.fill(x, y, x + PANEL_W, y + PANEL_H, 0xE0101018);
        graphics.fill(x, y, x + PANEL_W, y + 1, ACCENT);
        graphics.fill(x, y + PANEL_H - 1, x + PANEL_W, y + PANEL_H, ACCENT);
        graphics.fill(x + LIST_W + 12, y + 22, x + LIST_W + 13, bottomBarY() - 6, 0x40FFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
