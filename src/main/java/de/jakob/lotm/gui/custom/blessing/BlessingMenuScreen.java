package de.jakob.lotm.gui.custom.blessing;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.BlessingAbility;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.BlessingActionPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BlessingMenuScreen extends Screen {
    private static final int[] KINDS = {
            LuckHandler.GIFT_POUNDS,
            LuckHandler.GIFT_VALUABLES,
            LuckHandler.GIFT_CHARACTERISTIC,
            LuckHandler.GIFT_RECIPE,
            LuckHandler.GIFT_SUPPLEMENTARY,
            LuckHandler.GIFT_BEYONDER
    };
    private static final int PANEL_WIDTH = 394;
    private static final int INNER = 374;

    private final List<String> pathways = new ArrayList<>();
    private final int casterSequence;
    private int kindIndex;
    private int pathwayIndex;
    private int sequence;
    private int amount = 1;
    private int panelX;
    private int panelY;
    private int panelHeight;
    private int dividerY;

    public BlessingMenuScreen(int kind, int sequence, int casterSequence, int luck) {
        super(Component.translatable("gui.lotmcraft.blessing.wheel"));
        this.casterSequence = casterSequence;
        this.sequence = sequence;
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i] == kind && available(KINDS[i])) kindIndex = i;
        if (!available(kind())) {
            for (int i = 0; i < KINDS.length; i++) {
                if (available(KINDS[i])) {
                    kindIndex = i;
                    break;
                }
            }
        }
        pathways.addAll(BeyonderData.implementedPathways);
        Collections.sort(pathways);
        keepSequence();
    }

    private int kind() {
        return KINDS[kindIndex];
    }

    private boolean available(int kind) {
        return BlessingAbility.sequences(kind, casterSequence).length > 0;
    }

    private boolean picksAmount() {
        return casterSequence <= 0;
    }

    private int amountCap() {
        int kind = kind();
        if (kind == LuckHandler.GIFT_BEYONDER) return 8;
        if (kind == LuckHandler.GIFT_POUNDS) return 64;
        return 16;
    }

    private boolean picksPathway() {
        int kind = kind();
        return kind == LuckHandler.GIFT_CHARACTERISTIC || kind == LuckHandler.GIFT_BEYONDER;
    }

    private List<String> pathwayChoices() {
        return pathways;
    }

    private void keepSequence() {
        int[] options = BlessingAbility.sequences(kind(), casterSequence);
        for (int option : options) if (option == sequence) return;
        if (options.length > 0) sequence = options[0];
    }

    private String pathway() {
        List<String> choices = pathwayChoices();
        if (choices.isEmpty()) return "fool";
        return choices.get(Math.floorMod(pathwayIndex, choices.size()));
    }

    private int availableKinds() {
        int count = 0;
        for (int kind : KINDS) if (available(kind)) count++;
        return count;
    }

    @Override
    protected void init() {
        int kindRows = Math.max(1, (availableKinds() + 2) / 3);
        int optionRows = 1 + (picksAmount() ? 1 : 0) + (picksPathway() && !pathwayChoices().isEmpty() ? 1 : 0);
        panelHeight = 24 + kindRows * 20 + 12 + optionRows * 22 + 20 + 10;
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - panelHeight / 2;
        int left = panelX + 10;
        int top = panelY + 24;
        int shown = 0;
        for (int i = 0; i < KINDS.length; i++) {
            if (!available(KINDS[i])) continue;
            final int index = i;
            Component label = Component.translatable(BlessingAbility.kindKey(KINDS[i]));
            addRenderableWidget(new FortuneButton(left + (shown % 3) * 126, top + (shown / 3) * 20, 122, 18, label, b -> {
                kindIndex = index;
                amount = Math.min(amount, amountCap());
                keepSequence();
                rebuildWidgets();
            }).accent(FortuneGui.GOLD).selected(i == kindIndex).fullTextTooltip());
            shown++;
        }
        dividerY = top + kindRows * 20 + 3;
        int y = dividerY + 6;
        if (picksAmount()) {
            addRenderableWidget(new FortuneButton(left, y, 22, 18, Component.literal("-"), b -> {
                amount = amount <= 1 ? amountCap() : amount - 1;
                rebuildWidgets();
            }));
            addRenderableWidget(new FortuneButton(left + 26, y, INNER - 52, 18, Component.translatable("gui.lotmcraft.probability.amount", amount), b -> {
                amount = amount >= amountCap() ? 1 : amount + 1;
                rebuildWidgets();
            }).progress(amount / (float) amountCap()));
            addRenderableWidget(new FortuneButton(left + INNER - 22, y, 22, 18, Component.literal("+"), b -> {
                amount = amount >= amountCap() ? 1 : amount + 1;
                rebuildWidgets();
            }));
            y += 22;
        }
        if (picksPathway() && !pathwayChoices().isEmpty()) {
            addRenderableWidget(new FortuneButton(left, y, INNER, 18, Component.translatable("gui.lotmcraft.probability.pathway", Component.translatable("lotm.pathway." + pathway())), b -> {
                pathwayIndex = Math.floorMod(pathwayIndex + 1, pathwayChoices().size());
                rebuildWidgets();
            }));
            y += 22;
        }
        Component label = picksPathway()
                ? Component.translatable("gui.lotmcraft.probability.sequence_named", sequence, Component.translatable("lotm.sequence." + BeyonderData.getSequenceName(pathway(), sequence)))
                : Component.translatable("gui.lotmcraft.probability.sequence", sequence);
        addRenderableWidget(new FortuneButton(left, y, INNER, 18, label, b -> {
            int[] options = BlessingAbility.sequences(kind(), casterSequence);
            if (options.length == 0) return;
            int at = 0;
            for (int i = 0; i < options.length; i++) if (options[i] == sequence) at = i;
            sequence = options[(at + 1) % options.length];
            rebuildWidgets();
        }).fullTextTooltip());
        y += 22;
        int cost = BlessingAbility.luckCost(sequence, casterSequence);
        addRenderableWidget(new FortuneButton(left, y, INNER, 20, Component.translatable("gui.lotmcraft.blessing.give", cost), b -> {
            PacketHandler.sendToServer(new BlessingActionPacket(BlessingActionPacket.APPLY, kind(), sequence, picksAmount() ? amount : 1, picksPathway() ? pathway() : ""));
            onClose();
        }).accent(FortuneGui.LUCK).selected(true));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, panelHeight);
        FortuneGui.divider(graphics, panelX + 10, dividerY, INNER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
