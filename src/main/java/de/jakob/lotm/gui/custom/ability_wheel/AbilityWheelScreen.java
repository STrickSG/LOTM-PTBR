package de.jakob.lotm.gui.custom.ability_wheel;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.events.KeyInputHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toServer.SelectAbilityWheelPacket;
import de.jakob.lotm.network.packets.toServer.UpdateSelectedAbilityPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import de.jakob.lotm.util.helper.AbilityId;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AbilityWheelScreen extends BaseAbilityWheelScreen<AbilityWheelMenu> {

    private static final int MAX_ABILITIES = 27;
    private static final int ACCENT = 0xc4a8e3;
    private static final int IDLE = 0x9989ab;
    private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

    public AbilityWheelScreen(AbilityWheelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected List<String> getAbilities() {
        if (AbilityWheelClientData.sharedAbilityMode) {
            return AbilityWheelClientData.getSharedWheelAbilities();
        }
        return AbilityWheelClientData.getAbilityWheelAbilities();
    }

    @Override
    protected int getMaxAbilities() {
        return MAX_ABILITIES;
    }

    @Override
    protected int getLineColor() {
        return 0x66c4a8e3;
    }

    @Override
    protected int getGlowColor() {
        return 0xc4a8e3;
    }

    private static ResourceLocation icon(String baseId) {
        return ICONS.computeIfAbsent(baseId, id -> ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/abilities/" + id + ".png"));
    }

    @Override
    protected void renderSlot(GuiGraphics guiGraphics, SlotPosition pos, String abilityId, boolean isHovered, int index) {
        boolean isSelected = index == AbilityWheelClientData.getSelectedAbility();
        AbilityId parsed = AbilityId.parse(abilityId);

        int size = isHovered ? SLOT_HOVER_SIZE : SLOT_SIZE;
        float r = size / 2f;
        int x = pos.x();
        int y = pos.y();

        Matrix4f m = guiGraphics.pose().last().pose();
        VertexConsumer c = guiGraphics.bufferSource().getBuffer(RenderType.gui());

        if (isSelected) {
            annulus(c, m, x, y, r, r + 5f, argb(ACCENT, 150), argb(ACCENT, 0));
        } else if (isHovered) {
            annulus(c, m, x, y, r, r + 3f, argb(ACCENT, 90), argb(ACCENT, 0));
        }

        disc(c, m, x, y, r, argb(mix(0x0C0A12, ACCENT, isHovered ? 0.16f : 0.06f), 235), argb(mix(0x141020, ACCENT, isHovered ? 0.24f : 0.10f), 245));

        int border = parsed.copied() ? 0xFFFFFF : !isSelected && !isHovered ? IDLE : ACCENT;
        float bw = isSelected ? 1.8f : 1.1f;
        annulus(c, m, x, y, r - bw, r, argb(border, !isSelected && !isHovered ? 190 : 255), argb(border, !isSelected && !isHovered ? 190 : 255));
        guiGraphics.flush();

        int iconSize = isHovered ? 22 : 20;
        guiGraphics.blit(icon(parsed.baseId()), x - iconSize / 2, y - iconSize / 2, 0, 0, iconSize, iconSize, iconSize, iconSize);

        // Draw sub-index badge in the bottom-right corner of the slot
        if (parsed.subIndex() >= 0) {
            Font font = Minecraft.getInstance().font;
            String badge = String.valueOf(parsed.subIndex());
            guiGraphics.drawString(font, badge, x + (int) (r * 0.62f) - font.width(badge) / 2, y + (int) (r * 0.62f) - font.lineHeight / 2, 0xFFFFFF, true);
        }
    }

    @Override
    protected Component getCenterLabel(String abilityId, int index) {
        AbilityId parsed = AbilityId.parse(abilityId);
        Ability ability = LOTMCraft.abilityHandler.getById(parsed.baseId());
        if (ability == null) return null;
        int subIndex = parsed.subIndex();
        if (subIndex >= 0 && ability instanceof SelectableAbility sa) {
            String[] names = sa.getAbilityNamesCopy();
            if (subIndex < names.length) {
                String pathway = BeyonderData.getPathway(ClientHandler.getPlayer());
                int color = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 0xFFFFFF;
                return Component.translatable(names[subIndex]).withStyle(ChatFormatting.BOLD).withColor(color);
            }
        }
        return ability.getNameFormatted(ClientHandler.getPlayer());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!AbilityWheelClientData.sharedAbilityMode && AbilityWheelClientData.getWheelCount() > 1 && scrollY != 0) {
            int next = Math.floorMod(AbilityWheelClientData.getActiveWheel() + (scrollY < 0 ? 1 : -1), AbilityWheelClientData.getWheelCount());
            AbilityWheelClientData.setActiveWheel(next);
            hoveredSlot = -1;
            PacketHandler.sendToServer(new SelectAbilityWheelPacket(next));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (AbilityWheelClientData.sharedAbilityMode || AbilityWheelClientData.getWheelCount() <= 1) {
            return;
        }
        String label = (AbilityWheelClientData.getActiveWheel() + 1) + "/" + AbilityWheelClientData.getWheelCount();
        var font = net.minecraft.client.Minecraft.getInstance().font;
        guiGraphics.drawString(font, label, leftPos + imageWidth / 2 - font.width(label) / 2, wheelBottom(), 0xFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hoveredSlot != -1) {
            if (AbilityWheelClientData.sharedAbilityMode) {
                AbilityWheelClientData.setSelectedSharedAbility(hoveredSlot);
            } else {
                PacketHandler.sendToServer(new UpdateSelectedAbilityPacket(hoveredSlot));
                AbilityWheelClientData.setAbilityWheelData(
                        new java.util.ArrayList<>(getAbilities()),
                        hoveredSlot
                );
            }

            KeyInputHandler.holdAbilityWheelCooldownTicks = 12;
            this.onClose();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (KeyInputHandler.wasWheelOpenedWithHold && hoveredSlot != -1) {
            PacketHandler.sendToServer(new UpdateSelectedAbilityPacket(hoveredSlot));
            if (AbilityWheelClientData.sharedAbilityMode) {
                AbilityWheelClientData.setSelectedSharedAbility(hoveredSlot);
            } else {
                AbilityWheelClientData.setAbilityWheelData(
                        new java.util.ArrayList<>(getAbilities()),
                        hoveredSlot
                );
            }
        }
        AbilityWheelClientData.sharedAbilityMode = false;
        super.onClose();
    }
}