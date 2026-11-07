package de.jakob.lotm.gui.custom.probability;

import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ProbabilityActionPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProbabilityMenuScreen extends Screen {
    private static final int[] KINDS = {
            LuckHandler.GIFT_POUNDS,
            LuckHandler.GIFT_VALUABLES,
            LuckHandler.GIFT_CHARACTERISTIC,
            LuckHandler.GIFT_RECIPE,
            LuckHandler.GIFT_SUPPLEMENTARY,
            LuckHandler.GIFT_BEYONDER
    };
    private static final String[] KEYS = {
            "ability.lotmcraft.probability.pounds",
            "ability.lotmcraft.probability.valuables",
            "ability.lotmcraft.probability.characteristic",
            "ability.lotmcraft.probability.recipe",
            "ability.lotmcraft.probability.supplementary",
            "ability.lotmcraft.probability.beyonder"
    };

    private final List<String> pathways = new ArrayList<>();
    private int kindIndex;
    private int amount = 1;
    private int pathwayIndex;
    private int sequence = 9;

    public ProbabilityMenuScreen(int kind) {
        super(Component.translatable("ability.lotmcraft.probability.gifts"));
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i] == kind) kindIndex = i;
        for (String path : BeyonderData.pathwayInfos.keySet()) {
            if (path == null || path.isEmpty() || path.equals("none") || path.equals("placeholder")) continue;
            pathways.add(path);
        }
        Collections.sort(pathways);
        if (sequence < lowestSequence()) sequence = lowestSequence();
    }

    private int kind() {
        return KINDS[kindIndex];
    }

    private boolean picksPathway() {
        int kind = kind();
        return kind == LuckHandler.GIFT_CHARACTERISTIC || kind == LuckHandler.GIFT_BEYONDER;
    }

    private boolean picksSequence() {
        return kind() != LuckHandler.GIFT_POUNDS;
    }

    private int lowestSequence() {
        int kind = kind();
        if (kind == LuckHandler.GIFT_VALUABLES) return 5;
        if (kind == LuckHandler.GIFT_BEYONDER || kind == LuckHandler.GIFT_CHARACTERISTIC || kind == LuckHandler.GIFT_RECIPE) return 3;
        if (kind == LuckHandler.GIFT_SUPPLEMENTARY) return 1;
        return 0;
    }

    private int amountCap() {
        int kind = kind();
        if (kind == LuckHandler.GIFT_BEYONDER) return 8;
        if (kind == LuckHandler.GIFT_POUNDS) return 64;
        return 16;
    }

    private List<String> pathwayChoices() {
        if (kind() != LuckHandler.GIFT_BEYONDER) return pathways;
        List<String> made = new ArrayList<>();
        for (String path : pathways) if (BeyonderData.implementedPathways.contains(path)) made.add(path);
        return made;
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
        for (int i = 0; i < KINDS.length; i++) {
            final int index = i;
            Component label = i == kindIndex
                    ? Component.literal("✔ ").append(Component.translatable(KEYS[i]))
                    : Component.translatable(KEYS[i]);
            addRenderableWidget(Button.builder(label, b -> {
                kindIndex = index;
                amount = Math.min(amount, amountCap());
                if (sequence < lowestSequence()) sequence = lowestSequence();
                rebuildWidgets();
            }).bounds(left + (i % 3) * 142, top + (i / 3) * 20, 138, 16).build());
        }
        int y = top + 52;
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
        if (picksPathway() && !pathwayChoices().isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.probability.pathway", Component.translatable("lotm.pathway." + pathway())), b -> {
                pathwayIndex = Math.floorMod(pathwayIndex + 1, pathways.size());
                rebuildWidgets();
            }).bounds(left, y, 280, 16).build());
            y += 20;
        }
        if (picksSequence()) {
            Component label = picksPathway()
                    ? Component.translatable("gui.lotmcraft.probability.sequence_named", sequence, Component.translatable("lotm.sequence." + BeyonderData.getSequenceName(pathway(), sequence)))
                    : Component.translatable("gui.lotmcraft.probability.sequence", sequence);
            addRenderableWidget(Button.builder(label, b -> {
                sequence = sequence <= lowestSequence() ? 9 : sequence - 1;
                rebuildWidgets();
            }).bounds(left, y, 280, 16).build());
            y += 20;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.probability.give"), b -> {
            PacketHandler.sendToServer(new ProbabilityActionPacket(kind(), amount, picksPathway() ? pathway() : "", sequence));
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
