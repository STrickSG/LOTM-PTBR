package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.cutscene.client.CutsceneClient;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.custom.ability_wheel.AbilityWheelScreen;
import de.jakob.lotm.gui.custom.reconstruction.ReconstructionReplayScreen;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toServer.*;
import de.jakob.lotm.rendering.AbilityHotBarRenderer;
import de.jakob.lotm.rendering.white_tower.ReconstructionRenderer;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class KeyInputHandler {

    // set from the ability wheel screen when clicked
    public static int holdAbilityWheelCooldownTicks = 0;
    public static boolean wasWheelOpenedWithHold = false;

    private static KeyMapping holdKey;
    private static Runnable holdCast;
    private static String holdAbility;
    private static int holdNeeded;
    private static boolean holdStart;

    private static int needed() {
        int server = ClientHandler.holdNeeded();
        return server > 0 ? server : holdNeeded;
    }

    public static float holdProgress(float partialTick) {
        if ((holdKey == null && !ClientHandler.remoteHold()) || needed() <= 0) return -1;
        if (holdKey != null && !showsHoldBar(Minecraft.getInstance().player, holdAbility)) return -1;
        return Math.min(1f, ClientHandler.holdCharge() / needed());
    }

    private static boolean showsHoldBar(Player player, String abilityId) {
        if (player == null || abilityId == null) return true;
        Ability ability = LOTMCraft.abilityHandler.getById(abilityId.split(":")[0]);
        return ability == null || ability.showsHoldBar(player, getIndex(abilityId));
    }

    public static int holdTicksLeft() {
        if (holdKey == null && !ClientHandler.remoteHold()) return 0;
        return (int) Math.ceil(Math.max(0f, needed() - ClientHandler.holdCharge()));
    }

    private static void hold(KeyMapping key, int ticks, String abilityId, Runnable cast) {
        if (ticks < 0) return;
        if (ticks == 0) {
            cast.run();
            return;
        }
        if (holdKey != null) return;
        holdKey = key;
        holdCast = cast;
        holdAbility = abilityId;
        holdNeeded = ticks;
        holdStart = true;
        ClientHandler.setHoldCharge(0, 0);
    }

    private static void tickHold(Minecraft mc) {
        if (holdKey == null) return;
        if (mc.player == null || mc.screen != null || !mc.player.isAlive()) {
            holdKey = null;
            holdCast = null;
            ClientHandler.setHoldCharge(0, 0);
            return;
        }
        if (holdKey.isDown()) {
            while (holdKey.consumeClick()) {}
            if (holdAbility != null) PacketHandler.sendToServer(new HoldAbilityPacket(holdAbility, 1, holdStart));
            holdStart = false;
            return;
        } else {
            if (holdAbility != null) PacketHandler.sendToServer(new HoldAbilityPacket(holdAbility, 0, holdStart));
        }
        Runnable cast = holdCast;
        boolean ready = ClientHandler.holdCharge() >= needed();
        holdKey = null;
        holdCast = null;
        ClientHandler.setHoldCharge(0, 0);
        if (ready) cast.run();
    }

    private static int holdTime(Player player, String abilityId) {
        if (player == null || abilityId == null) return 0;
        Ability ability = LOTMCraft.abilityHandler.getById(abilityId.split(":")[0]);
        if (ability == null) return 0;
        int ticks = ability.getHoldTime(player, getIndex(abilityId));
        if (ticks > 0 && player.getData(ModAttachments.COOLDOWN_COMPONENT).isOnCooldown(ability.getId())) return -1;
        return ticks;
    }

    private static void castBarSlot(Minecraft mc, int index) {
        String abilityId = AbilityHotBarRenderer.slotAbility(index);
        if (abilityId == null || mc.player == null) return;
        if (mc.player.getData(ModAttachments.COOLDOWN_COMPONENT).isOnCooldown(abilityId.split(":")[0])) return;
        int slot = AbilityHotBarRenderer.slotIndex(index);
        if (replayMenu(mc, abilityId)) return;
        hold(LOTMCraft.castSlotKeys[index], holdTime(mc.player, abilityId), abilityId, () -> PacketHandler.sendToServer(new UseKeyboundAbilityPacket(slot)));
    }

    private static void swallowBarConflicts(Minecraft mc) {
        if (!AbilityHotBarRenderer.isActive()) return;
        for (KeyMapping other : mc.options.keyMappings) {
            if (!"key.categories.beyonders".equals(other.getCategory()) || other.isUnbound()) continue;
            for (KeyMapping cast : LOTMCraft.castSlotKeys) {
                if (cast != null && cast != other && cast.getKey().equals(other.getKey())) {
                    while (other.consumeClick()) {}
                    break;
                }
            }
        }
    }

    private static boolean replayMenu(Minecraft mc, String abilityId) {
        if (abilityId == null || !ReconstructionRenderer.active() || !"reconstruction_ability".equals(abilityId.split(":")[0])) return false;
        mc.setScreen(new ReconstructionReplayScreen());
        return true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        de.jakob.lotm.gui.custom.rhythm_game.RhythmGameScreen.reopenIfInterrupted();

        if (CutsceneClient.isActive()) {
            if (holdKey != null) {
                if (holdAbility != null) PacketHandler.sendToServer(new HoldAbilityPacket(holdAbility, 0, holdStart));
                holdKey = null;
                holdCast = null;
                ClientHandler.setHoldCharge(0, 0);
            }
            CutsceneClient.swallowModKeys();
            return;
        }

        tickHold(mc);
        swallowBarConflicts(mc);

        if (LOTMCraft.toggleTickFreezeKey != null && LOTMCraft.toggleTickFreezeKey.consumeClick()
                && mc.player != null && mc.level != null) {
            // Runs the vanilla /tick command, so it needs the usual permission level (op 3 / cheats on)
            mc.player.connection.sendCommand(mc.level.tickRateManager().isFrozen() ? "tick unfreeze" : "tick freeze");
        }

        if(LOTMCraft.toggleGriefingKey != null && LOTMCraft.toggleGriefingKey.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                PacketHandler.sendToServer(new ToggleGriefingPacket());
            }
        }

        if(LOTMCraft.parryKey != null && LOTMCraft.parryKey.consumeClick()) {
            PacketHandler.sendToServer(new ParryPacket());
        }

        if(LOTMCraft.dodgeKey != null && LOTMCraft.dodgeKey.consumeClick()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                PacketHandler.sendToServer(new DodgePacket(player.input.leftImpulse, player.input.forwardImpulse));
            }
        }

        if(LOTMCraft.blockKey != null && LOTMCraft.blockKey.consumeClick()) {
            PacketHandler.sendToServer(new BlockPacket());
        }

        if(LOTMCraft.factionHelpKey != null && LOTMCraft.factionHelpKey.consumeClick()) {
            PacketHandler.sendToServer(new CallForHelpPacket());
        }

        if(LOTMCraft.pathwayInfosKey != null && LOTMCraft.pathwayInfosKey.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                PacketHandler.sendToServer(new OpenIntrospectMenuPacket(ClientBeyonderCache.getSequence(player.getUUID()), ClientBeyonderCache.getPathway(player.getUUID())));
            }
        }

        if(LOTMCraft.enterSefirotKey != null && LOTMCraft.enterSefirotKey.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                PacketHandler.sendToServer(new TeleportToSefirotPacket());
            }
        }

        if(LOTMCraft.nextAbilityKey != null && LOTMCraft.nextAbilityKey.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            if (player.isCrouching()){
                ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (!stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                    stack = player.getItemInHand(InteractionHand.OFF_HAND);
                }
                if (stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                    SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                    // was "||": a null/empty artifact or a stale index threw here and crashed the client
                    int selectedIndex = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
                    if (data != null && selectedIndex >= 0 && selectedIndex < data.abilities().size()) {
                        Ability artifactAbility = data.abilities().get(selectedIndex);
                        if(artifactAbility instanceof SelectableAbility artifactSelectableAbility) {
                            artifactSelectableAbility.nextAbility(player);

                            AbilityUtil.sendActionBar(player, Component.translatable(artifactSelectableAbility.getSelectedAbility(player)).withStyle(ChatFormatting.AQUA));
                            return;
                        }
                    }
                }
            }

            // if no return was triggered, run the normal code
            if(ClientBeyonderCache.isBeyonder(player.getUUID())) {
                if(AbilityWheelClientData.getSelectedAbility() < 0 || AbilityWheelClientData.getSelectedAbility() >= AbilityWheelClientData.getAbilityWheelAbilities().size()) {
                    return;
                }

                String abilityId = AbilityWheelClientData.getAbilityWheelAbilities().get(AbilityWheelClientData.getSelectedAbility());
                String baseId = abilityId.split(":")[0];
                int subIndex = getIndex(abilityId);
                if(subIndex > 0) return;
                Ability ability = LOTMCraft.abilityHandler.getById(baseId);
                if(!(ability instanceof SelectableAbility selectableAbility)) {
                    return;
                }

                selectableAbility.nextAbility(player);
            }
        }

        if(LOTMCraft.previousAbilityKey != null && LOTMCraft.previousAbilityKey.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            if (player.isCrouching()){
                ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (!stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                    stack = player.getItemInHand(InteractionHand.OFF_HAND);
                }
                if (stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                    SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                    int selectedIndex = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
                    if (data != null && selectedIndex >= 0 && selectedIndex < data.abilities().size()) {
                        Ability artifactAbility = data.abilities().get(selectedIndex);
                        if(artifactAbility instanceof SelectableAbility artifactSelectableAbility) {
                            artifactSelectableAbility.previousAbility(player);

                            AbilityUtil.sendActionBar(player, Component.translatable(artifactSelectableAbility.getSelectedAbility(player)).withStyle(ChatFormatting.AQUA));
                            return;
                        }
                    }
                }
            }

            // if no return was triggered, run the normal code
            if(ClientBeyonderCache.isBeyonder(player.getUUID())) {
                if(AbilityWheelClientData.getSelectedAbility() < 0 || AbilityWheelClientData.getSelectedAbility() >= AbilityWheelClientData.getAbilityWheelAbilities().size()) {
                    return;
                }

                String abilityId = AbilityWheelClientData.getAbilityWheelAbilities().get(AbilityWheelClientData.getSelectedAbility());
                String baseId = abilityId.split(":")[0];
                int subIndex = getIndex(abilityId);
                if(subIndex >= 0) return;
                Ability ability = LOTMCraft.abilityHandler.getById(baseId);
                if(!(ability instanceof SelectableAbility selectableAbility)) {
                    return;
                }

                selectableAbility.previousAbility(player);
            }
        }

        if (LOTMCraft.openWheelToggleKey != null && LOTMCraft.openWheelToggleKey.consumeClick()) {
            wasWheelOpenedWithHold = false;
            openAbilityWheel();
        }

        if (LOTMCraft.openWheelHoldKey != null && LOTMCraft.openWheelHoldKey.consumeClick() && mc.screen == null && holdAbilityWheelCooldownTicks <= 0) {
            wasWheelOpenedWithHold = true;
            openAbilityWheel();
        }

        // Handle use ability key
        if (LOTMCraft.useSelectedAbilityKey != null && LOTMCraft.useSelectedAbilityKey.consumeClick()) {
            List<String> wheel = AbilityWheelClientData.getAbilityWheelAbilities();
            int selected = AbilityWheelClientData.getSelectedAbility();
            String abilityId = selected >= 0 && selected < wheel.size() ? wheel.get(selected) : null;
            if (!replayMenu(mc, abilityId)) {
                hold(LOTMCraft.useSelectedAbilityKey, holdTime(mc.player, abilityId), abilityId, () -> PacketHandler.sendToServer(new UseSelectedAbilityPacket()));
            }
        }

        for (int i = 0; i < LOTMCraft.castSlotKeys.length; i++) {
            if (LOTMCraft.castSlotKeys[i] != null && LOTMCraft.castSlotKeys[i].consumeClick()) {
                castBarSlot(mc, i);
            }
        }

        if (LOTMCraft.nextBarSetKey != null && LOTMCraft.nextBarSetKey.consumeClick()) {
            AbilityHotBarRenderer.cycleSet(1);
        }

        if (LOTMCraft.previousBarSetKey != null && LOTMCraft.previousBarSetKey.consumeClick()) {
            AbilityHotBarRenderer.cycleSet(-1);
        }

        // Open shared ability wheel
        if (LOTMCraft.openSharedAbilityWheelKey != null && LOTMCraft.openSharedAbilityWheelKey.consumeClick()
                && mc.screen == null) {
            openSharedAbilityWheel();
        }

        // Use selected shared ability
        if (LOTMCraft.useSharedAbilityKey != null && LOTMCraft.useSharedAbilityKey.consumeClick()) {
            List<String> sharedWheel = AbilityWheelClientData.getSharedWheelAbilities();
            int idx = AbilityWheelClientData.getSelectedSharedAbility();
            if (!sharedWheel.isEmpty() && idx >= 0 && idx < sharedWheel.size()) {
                String abilityId = sharedWheel.get(idx);
                hold(LOTMCraft.useSharedAbilityKey, holdTime(mc.player, abilityId), abilityId, () -> PacketHandler.sendToServer(new UseSharedAbilityPacket(abilityId)));
            }
        }

        // Cycle sub-abilities of the selected shared ability forward
        if (LOTMCraft.nextSharedAbilityKey != null && LOTMCraft.nextSharedAbilityKey.consumeClick()) {
            Player player = mc.player;
            if (player != null) {
                List<String> sharedWheel = AbilityWheelClientData.getSharedWheelAbilities();
                int idx = AbilityWheelClientData.getSelectedSharedAbility();
                if (!sharedWheel.isEmpty() && idx >= 0 && idx < sharedWheel.size()) {
                    Ability sharedAbility = LOTMCraft.abilityHandler.getById(sharedWheel.get(idx));
                    if (sharedAbility instanceof SelectableAbility selectableShared) {
                        selectableShared.nextAbility(player);
                        AbilityUtil.sendActionBar(player,
                                Component.translatable(selectableShared.getSelectedAbility(player)).withStyle(ChatFormatting.AQUA));
                    }
                }
            }
        }

        // Cycle sub-abilities of the selected shared ability backward
        if (LOTMCraft.previousSharedAbilityKey != null && LOTMCraft.previousSharedAbilityKey.consumeClick()) {
            Player player = mc.player;
            if (player != null) {
                List<String> sharedWheel = AbilityWheelClientData.getSharedWheelAbilities();
                int idx = AbilityWheelClientData.getSelectedSharedAbility();
                if (!sharedWheel.isEmpty() && idx >= 0 && idx < sharedWheel.size()) {
                    Ability sharedAbility = LOTMCraft.abilityHandler.getById(sharedWheel.get(idx));
                    if (sharedAbility instanceof SelectableAbility selectableShared) {
                        selectableShared.previousAbility(player);
                        AbilityUtil.sendActionBar(player,
                                Component.translatable(selectableShared.getSelectedAbility(player)).withStyle(ChatFormatting.AQUA));
                    }
                }
            }
        }

        if(holdAbilityWheelCooldownTicks > 0) {
            holdAbilityWheelCooldownTicks--;
        }

        if (LOTMCraft.toggleAbilityHotbarKey != null && LOTMCraft.toggleAbilityHotbarKey.consumeClick()) {
            AbilityHotBarRenderer.toggle();
        }


        if (LOTMCraft.returnToMainBody != null && LOTMCraft.returnToMainBody.consumeClick()) {
            PacketHandler.sendToServer(new ReturnToMainBodyPacket());
            PacketHandler.sendToServer(new StopDiscernmentPacket());
        }
        if (LOTMCraft.openArtifactWheel != null && LOTMCraft.openArtifactWheel.consumeClick()) {
            openArtifactWheel();
        }
        if(LOTMCraft.nextArtifactAbilityKey != null && LOTMCraft.nextArtifactAbilityKey.consumeClick()) {
            PacketHandler.sendToServer(new NextArtifactAbilityPacket());
        }
        if(LOTMCraft.openMarionetteMenuKey != null && LOTMCraft.openMarionetteMenuKey.consumeClick()) {
            PacketHandler.sendToServer(new RequestOpenMarionetteMenuPacket());
        }
        if(LOTMCraft.openSubordinateMenuKey != null && LOTMCraft.openSubordinateMenuKey.consumeClick()) {
            PacketHandler.sendToServer(new de.jakob.lotm.network.packets.toServer.RequestCommandMenuPacket(-1));
        }
        if(LOTMCraft.nextMarionetteKey != null && LOTMCraft.nextMarionetteKey.consumeClick()) {
            PacketHandler.sendToServer(new NextMarionettePacket());
        }
    }

    private static int getIndex(String s) {
        String[] parts = s.split(":");
        if (parts.length < 2) return -1;
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }



    @SubscribeEvent
    public static void onKeyReleased(ScreenEvent.KeyReleased.Post event) {
        if(event.getKeyCode() == LOTMCraft.openWheelHoldKey.getKey().getValue()) {
            if(Minecraft.getInstance().screen instanceof AbilityWheelScreen && wasWheelOpenedWithHold) {
                Minecraft.getInstance().screen.onClose();
                PacketHandler.sendToServer(new CloseAbilityWheelPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        int key = event.getKey();

        int number = -1;

        // Check if it's a number key (top row)
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            number = (key == GLFW.GLFW_KEY_0) ? 0 : (key - GLFW.GLFW_KEY_0);
        }

        // Or check numpad keys
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            number = key - GLFW.GLFW_KEY_KP_0;
        }

        if(number <= 0) {
            return;
        }

        if(!(Minecraft.getInstance().screen instanceof AbilityWheelScreen)) {
            return;
        }

        if((number - 1) >= AbilityWheelClientData.getAbilityWheelAbilities().size()) {
            return;
        }

        if(LOTMCraft.openWheelHoldKey.getKey().getNumericKeyValue().orElse(-1) == number) {
            return;
        }
        if(LOTMCraft.openWheelToggleKey.getKey().getNumericKeyValue().orElse(-1) == number) {
            return;
        }

        PacketHandler.sendToServer(new UpdateSelectedAbilityPacket(number - 1));
        AbilityWheelClientData.setAbilityWheelData(
                new ArrayList<>(AbilityWheelClientData.getAbilityWheelAbilities()),
                number - 1
        );
        PacketHandler.sendToServer(new CloseAbilityWheelPacket());
    }

    private static void openSharedAbilityWheel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (!de.jakob.lotm.util.helper.ClientTeamData.hasTeam()) {
            AbilityUtil.sendActionBar(mc.player,
                    Component.translatableWithFallback("lotmcraft.text.you_are_not_part_of_a", "You are not part of a Red Priest's team.").withStyle(ChatFormatting.RED));
            return;
        }

        List<String> sharedAbilities = AbilityWheelClientData.getSharedWheelAbilities();
        if (sharedAbilities.isEmpty()) {
            AbilityUtil.sendActionBar(mc.player,
                    Component.translatableWithFallback("lotmcraft.text.no_abilities_have_been_added_to", "No abilities have been added to the shared wheel yet.").withStyle(ChatFormatting.YELLOW));
            return;
        }

        AbilityWheelClientData.sharedAbilityMode = true;
        PacketHandler.sendToServer(new OpenAbilityWheelPacket());
    }

    private static void openAbilityWheel() {
        Minecraft mc = Minecraft.getInstance();
        if (!AbilityWheelClientData.hasAnyAbilities()) {
            AbilityUtil.sendActionBar(mc.player, Component.translatable("lotm.ability_wheel.no_abilities"));
        } else {
            PacketHandler.sendToServer(new OpenAbilityWheelPacket());
        }
    }

    private static void openArtifactWheel() {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
            stack = mc.player.getItemInHand(InteractionHand.OFF_HAND);
            if (!stack.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                return;
            }
        }
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.abilities().isEmpty()) {
            return;
        }
        PacketHandler.sendToServer(new OpenArtifactWheelPacket(stack));
    }
}