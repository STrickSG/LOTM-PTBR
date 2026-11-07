package de.jakob.lotm.gui.custom.blessing;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.BlessingAbility;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.BlessingActionPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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

    private final List<String> pathways = new ArrayList<>();
    private final int casterSequence;
    private int kindIndex;
    private int pathwayIndex;
    private int sequence;
    private int amount = 1;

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
        for (String path : BeyonderData.pathwayInfos.keySet()) {
            if (path == null || path.isEmpty() || path.equals("none") || path.equals("placeholder")) continue;
            pathways.add(path);
        }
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
        if (kind() != LuckHandler.GIFT_BEYONDER) return pathways;
        List<String> made = new ArrayList<>();
        for (String path : pathways) if (BeyonderData.implementedPathways.contains(path)) made.add(path);
        return made;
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

    @Override
    protected void init() {
        int left = width / 2 - 210;
        int top = height / 2 - 78;
        int shown = 0;
        for (int i = 0; i < KINDS.length; i++) {
            if (!available(KINDS[i])) continue;
            final int index = i;
            Component label = i == kindIndex
                    ? Component.literal("✔ ").append(Component.translatable(BlessingAbility.kindKey(KINDS[i])))
                    : Component.translatable(BlessingAbility.kindKey(KINDS[i]));
            addRenderableWidget(Button.builder(label, b -> {
                kindIndex = index;
                amount = Math.min(amount, amountCap());
                keepSequence();
                rebuildWidgets();
            }).bounds(left + (shown % 3) * 142, top + (shown / 3) * 20, 138, 16).build());
            shown++;
        }
        int y = top + 52;
        if (picksAmount()) {
            addRenderableWidget(Button.builder(Component.literal("-"), b -> {
                amount = amount <= 1 ? amountCap() : amount - 1;
                rebuildWidgets();
            }).bounds(left, y, 20, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.probability.amount", amount), b -> {
                amount = amount >= amountCap() ? 1 : amount + 1;
                rebuildWidgets();
            }).bounds(left + 24, y, 232, 16).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> {
                amount = amount >= amountCap() ? 1 : amount + 1;
                rebuildWidgets();
            }).bounds(left + 260, y, 20, 16).build());
            y += 20;
        }
        if (picksPathway() && !pathwayChoices().isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.probability.pathway", Component.translatable("lotm.pathway." + pathway())), b -> {
                pathwayIndex = Math.floorMod(pathwayIndex + 1, pathwayChoices().size());
                rebuildWidgets();
            }).bounds(left, y, 280, 16).build());
            y += 20;
        }
        Component label = picksPathway()
                ? Component.translatable("gui.lotmcraft.probability.sequence_named", sequence, Component.translatable("lotm.sequence." + BeyonderData.getSequenceName(pathway(), sequence)))
                : Component.translatable("gui.lotmcraft.probability.sequence", sequence);
        addRenderableWidget(Button.builder(label, b -> {
            int[] options = BlessingAbility.sequences(kind(), casterSequence);
            if (options.length == 0) return;
            int at = 0;
            for (int i = 0; i < options.length; i++) if (options[i] == sequence) at = i;
            sequence = options[(at + 1) % options.length];
            rebuildWidgets();
        }).bounds(left, y, 280, 16).build());
        y += 20;
        int cost = BlessingAbility.luckCost(sequence, casterSequence);
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.blessing.give", cost), b -> {
            PacketHandler.sendToServer(new BlessingActionPacket(BlessingActionPacket.APPLY, kind(), sequence, picksAmount() ? amount : 1, picksPathway() ? pathway() : ""));
            onClose();
        }).bounds(left, y, 280, 16).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 98, 0xFFC0F6FC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
