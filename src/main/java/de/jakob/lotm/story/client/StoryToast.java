package de.jakob.lotm.story.client;

import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class StoryToast implements Toast {

    private final Component header;
    private final Component title;
    private final int headerColor;
    private final ResourceLocation icon;

    public StoryToast(int kind, Component title) {
        this.title = title;
        switch (kind) {
            case StoryNetwork.Toast.QUEST_STARTED -> {
                header = Component.translatable("story.lotmcraft.toast.started");
                headerColor = StoryUi.GOLD;
                icon = StoryUi.ICON_QUEST;
            }
            case StoryNetwork.Toast.QUEST_COMPLETED -> {
                header = Component.translatable("story.lotmcraft.toast.completed");
                headerColor = StoryUi.DONE;
                icon = StoryUi.ICON_CHECK;
            }
            case StoryNetwork.Toast.QUEST_FAILED -> {
                header = Component.translatable("story.lotmcraft.toast.failed");
                headerColor = StoryUi.FAILED;
                icon = StoryUi.ICON_FAILED;
            }
            case StoryNetwork.Toast.DOCUMENT -> {
                header = Component.translatable("story.lotmcraft.toast.document");
                headerColor = StoryUi.GOLD;
                icon = StoryUi.ICON_CHAPTER;
            }
            case StoryNetwork.Toast.KNOWLEDGE -> {
                header = Component.translatable("story.lotmcraft.toast.knowledge");
                headerColor = StoryUi.DECISION;
                icon = StoryUi.ICON_DECISION;
            }
            case StoryNetwork.Toast.STORY_END -> {
                header = Component.translatable("story.lotmcraft.toast.story_end");
                headerColor = StoryUi.DECISION;
                icon = StoryUi.ICON_CHAPTER;
            }
            default -> {
                header = Component.translatable("story.lotmcraft.toast.info");
                headerColor = StoryUi.PARCHMENT;
                icon = StoryUi.ICON_CHAPTER;
            }
        }
    }

    @Override
    public int width() {
        Font font = net.minecraft.client.Minecraft.getInstance().font;
        return Mth.clamp(Math.max(font.width(title), font.width(header)) + 46, 160, 240);
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long time) {
        Font font = toasts.getMinecraft().font;
        StoryUi.panel(g, 0, 0, width(), height());
        float pulse = 1f + 0.25f * (1f - Mth.clamp(time / 900f, 0f, 1f)) * (float) Math.sin(time / 90.0);
        g.pose().pushPose();
        g.pose().translate(16.5f, 16f, 0);
        g.pose().scale(1.5f * pulse, 1.5f * pulse, 1f);
        g.blitSprite(icon, -5, -5, 9, 9);
        g.pose().popPose();
        g.fill(29, 8, 30, 24, 0x60B08D57);
        StoryUi.text(g, font, header, 35, 7, headerColor);
        StoryUi.text(g, font, Component.literal(font.substrByWidth(title, width() - 42).getString()), 35, 18, StoryUi.PARCHMENT);
        return time >= 5000.0 * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
