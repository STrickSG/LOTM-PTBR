package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.dimension.spirit_world.SpiritWorldCoordinatesOverlay;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.data.ClientCorrosionFovCache;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toServer.InventoryOpenedPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import com.mojang.blaze3d.shaders.FogShape;
import de.jakob.lotm.network.packets.toClient.ResetClientEffectsPacket;
import de.jakob.lotm.network.packets.toServer.InventoryOpenedPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.util.scheduling.ClientScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import de.jakob.lotm.rendering.SealedArtifactModels;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import de.jakob.lotm.rendering.MiniatureCreatureRenderer;
import de.jakob.lotm.rendering.SpiritTokenRenderer;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        boolean hidden = ClientHandler.hideCoordinatesUntil > 0 && minecraft.level.getGameTime() <= ClientHandler.hideCoordinatesUntil;
        boolean spiritWorld = minecraft.level.dimension() == ModDimensions.SPIRIT_WORLD_DIMENSION_KEY
                && !SpiritWorldCoordinatesOverlay.seesCoordinates(minecraft.player.getUUID());
        if (!hidden && !spiritWorld) return;
        event.getLeft().removeIf(ClientEvents::coordinateLine);
        event.getRight().removeIf(ClientEvents::coordinateLine);
    }

    private static boolean coordinateLine(String line) {
        String text = line.toLowerCase(Locale.ROOT);
        return text.contains("xyz") || text.startsWith("block:") || text.startsWith("chunk:") || text.contains("facing:")
                || text.contains("targeted block") || text.contains("targeted fluid");
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        LOTMCraft.pathwayInfosKey = new KeyMapping("key.beyonders.pathway_infos", GLFW.GLFW_KEY_J, "key.categories.beyonders");
        LOTMCraft.factionHelpKey = new KeyMapping("key.lotmcraft.faction_help", GLFW.GLFW_KEY_O, "key.categories.beyonders");
        LOTMCraft.parryKey = new KeyMapping("key.lotmcraft.parry", GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.beyonders");
        LOTMCraft.dodgeKey = new KeyMapping("key.lotmcraft.dodge", GLFW.GLFW_KEY_CAPS_LOCK, "key.categories.beyonders");
        LOTMCraft.blockKey = new KeyMapping("key.lotmcraft.block", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_4, "key.categories.beyonders");
        LOTMCraft.toggleGriefingKey = new KeyMapping("key.beyonders.toggle_griefing", GLFW.GLFW_KEY_K, "key.categories.beyonders");
        LOTMCraft.nextAbilityKey = new KeyMapping("key.beyonders.next_ability", GLFW.GLFW_KEY_V, "key.categories.beyonders");
        LOTMCraft.previousAbilityKey = new KeyMapping("key.beyonders.previous_ability", GLFW.GLFW_KEY_X, "key.categories.beyonders");
        LOTMCraft.enterSefirotKey = new KeyMapping("key.beyonders.enter_sefirot", GLFW.GLFW_KEY_U, "key.categories.beyonders");
        LOTMCraft.openWheelToggleKey = new KeyMapping("key.beyonders.open_wheel_toggle", GLFW.GLFW_KEY_LEFT_ALT, "key.categories.beyonders");
        LOTMCraft.openWheelHoldKey = new KeyMapping("key.beyonders.open_wheel_hold", GLFW.GLFW_KEY_Y, "key.categories.beyonders");
        LOTMCraft.useSelectedAbilityKey = new KeyMapping("key.beyonders.use_ability", GLFW.GLFW_KEY_M, "key.categories.beyonders");
        LOTMCraft.toggleAbilityHotbarKey = new KeyMapping("key.beyonders.toggle_ability_hotbar", GLFW.GLFW_KEY_R, "key.categories.beyonders");
        LOTMCraft.nextArtifactAbilityKey = new KeyMapping("key.beyonders.next_artifact_ability", GLFW.GLFW_KEY_P, "key.categories.beyonders");
        LOTMCraft.returnToMainBody = new KeyMapping("key.beyonders.return_to_main_body", GLFW.GLFW_KEY_P, "key.categories.beyonders");
        LOTMCraft.openArtifactWheel = new KeyMapping("key.beyonders.openArtifactWheel", GLFW.GLFW_KEY_L, "key.categories.beyonders");
        LOTMCraft.openSharedAbilityWheelKey = new KeyMapping("key.beyonders.open_shared_ability_wheel", GLFW.GLFW_KEY_H, "key.categories.beyonders");
        LOTMCraft.useSharedAbilityKey = new KeyMapping("key.beyonders.use_shared_ability", GLFW.GLFW_KEY_N, "key.categories.beyonders");
        LOTMCraft.nextSharedAbilityKey = new KeyMapping("key.beyonders.next_shared_ability", GLFW.GLFW_KEY_PERIOD, "key.categories.beyonders");
        LOTMCraft.previousSharedAbilityKey = new KeyMapping("key.beyonders.previous_shared_ability", GLFW.GLFW_KEY_COMMA, "key.categories.beyonders");
        LOTMCraft.openMarionetteMenuKey = new KeyMapping("key.beyonders.open_marionette_menu", GLFW.GLFW_KEY_B, "key.categories.beyonders");
        LOTMCraft.nextMarionetteKey = new KeyMapping("key.beyonders.next_marionette", GLFW.GLFW_KEY_X, "key.categories.beyonders");
        LOTMCraft.openSubordinateMenuKey = new KeyMapping("key.beyonders.open_subordinate_menu", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.beyonders");
        LOTMCraft.toggleTickFreezeKey = new KeyMapping("key.beyonders.toggle_tick_freeze", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.beyonders");
        LOTMCraft.nextBarSetKey = new KeyMapping("key.beyonders.next_bar_set", GLFW.GLFW_KEY_UNKNOWN, "key.categories.beyonders");
        LOTMCraft.previousBarSetKey = new KeyMapping("key.beyonders.previous_bar_set", GLFW.GLFW_KEY_UNKNOWN, "key.categories.beyonders");
        int[] castSlotDefaults = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B};
        LOTMCraft.castSlotKeys = new KeyMapping[castSlotDefaults.length];
        for (int i = 0; i < LOTMCraft.castSlotKeys.length; i++) {
            LOTMCraft.castSlotKeys[i] = new KeyMapping("key.beyonders.cast_slot_" + (i + 1), castSlotDefaults[i], "key.categories.beyonders");
        }


        event.register(LOTMCraft.pathwayInfosKey);
        event.register(LOTMCraft.factionHelpKey);
        event.register(LOTMCraft.parryKey);
        event.register(LOTMCraft.dodgeKey);
        event.register(LOTMCraft.blockKey);
        event.register(LOTMCraft.toggleGriefingKey);
        event.register(LOTMCraft.nextAbilityKey);
        event.register(LOTMCraft.previousAbilityKey);
        event.register(LOTMCraft.enterSefirotKey);
        event.register(LOTMCraft.openWheelToggleKey);
        event.register(LOTMCraft.openWheelHoldKey);
        event.register(LOTMCraft.useSelectedAbilityKey);
        event.register(LOTMCraft.toggleAbilityHotbarKey);
        event.register(LOTMCraft.returnToMainBody);
        event.register(LOTMCraft.openArtifactWheel);
        event.register(LOTMCraft.nextArtifactAbilityKey);
        event.register(LOTMCraft.openSharedAbilityWheelKey);
        event.register(LOTMCraft.useSharedAbilityKey);
        event.register(LOTMCraft.nextSharedAbilityKey);
        event.register(LOTMCraft.previousSharedAbilityKey);
        event.register(LOTMCraft.openMarionetteMenuKey);
        event.register(LOTMCraft.nextMarionetteKey);
        event.register(LOTMCraft.openSubordinateMenuKey);
        event.register(LOTMCraft.toggleTickFreezeKey);
        for (KeyMapping key : LOTMCraft.castSlotKeys) {
            event.register(key);
        }
        event.register(LOTMCraft.nextBarSetKey);
        event.register(LOTMCraft.previousBarSetKey);
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen)) return;

        var font = screen.getMinecraft().font;
        var widget = new StringWidget(
                0, 4, screen.width, 10,
                Component.translatable("lotmcraft.epilepsy_warning").withStyle(ChatFormatting.RED),
                font
        );
        event.addListener(widget);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return MiniatureCreatureRenderer.instance();
            }
        }, ModItems.MINIATURE_CREATURE.get());
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SpiritTokenRenderer.instance();
            }
        }, ModItems.SPIRIT_TOKEN.get());
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return de.jakob.lotm.entity.client.uniqueness.UniquenessItemRenderer.instance();
            }
        }, ModItems.RED_PRIEST_UNIQUENESS.get(), ModItems.TYRANT_UNIQUENESS.get(), ModItems.SUN_UNIQUENESS.get(),
                ModItems.FOOL_UNIQUENESS.get(), ModItems.ERROR_UNIQUENESS.get(), ModItems.VISIONARY_UNIQUENESS.get(),
                ModItems.DOOR_UNIQUENESS.get(), ModItems.DARKNESS_UNIQUENESS.get(), ModItems.WHEEL_OF_FORTUNE_UNIQUENESS.get(),
                ModItems.ABYSS_UNIQUENESS.get(), ModItems.MOTHER_UNIQUENESS.get(), ModItems.DEMONESS_UNIQUENESS.get(),
                ModItems.JUSTICIAR_UNIQUENESS.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        registerSealedArtifactTint(ModItems.SEALED_ARTIFACT.get(), event);
        registerSealedArtifactTint(ModItems.SEALED_ARTIFACT_BELL.get(), event);
        registerSealedArtifactTint(ModItems.SEALED_ARTIFACT_STAR.get(), event);
        registerSealedArtifactTint(ModItems.SEALED_ARTIFACT_GEM.get(), event);
        registerSealedArtifactTint(ModItems.SEALED_ARTIFACT_CHAIN.get(), event);
    }

    private static final int UNAPPRAISED_TINT = 0xFF8A8A8A;

    private static void registerSealedArtifactTint(Item item, RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> {
                    Item bonded = SealedArtifactModels.bondedDisplayItem(stack);
                    if (bonded != null) return Minecraft.getInstance().getItemColors().getColor(new ItemStack(bonded), tintIndex);
                    if (tintIndex == 1) {
                        // Read data from the stack however you like
                        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                        if (data != null && !SealedArtifactItem.isAppraised(stack)) return UNAPPRAISED_TINT;
                        if (data != null) {
                            String pathway = data.pathway();
                            return BeyonderData.pathwayInfos.get(pathway).color();
                        }
                        // return random color
                        int randomColor = BeyonderData.pathwayInfos.values().stream()
                                .map(PathwayInfos::color)
                                .findAny()
                                .orElse(0xFFFFFF);
                        return randomColor;
                    }
                    return -1; // -1 = no tint for this layer
                },
                item
        );
    }

    @SubscribeEvent
    public static void onRevelationFog(ViewportEvent.RenderFog event) {
        if (!mercurySight() || event.getType() != FogType.NONE) return;
        event.setFogShape(FogShape.SPHERE);
        event.setNearPlaneDistance(4f);
        event.setFarPlaneDistance(28f);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (mercurySight()) {
            event.setRed(0.75f);
            event.setGreen(0.8f);
            event.setBlue(0.84f);
        }
    }
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!player.hasEffect(ModEffects.REVERSED_CONTROLS)) return;

        Input input = event.getInput();
        input.forwardImpulse = -input.forwardImpulse;
        input.leftImpulse    = -input.leftImpulse;

    }

    private static boolean mercurySight() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || LOTMCraft.abilityHandler == null) return false;
        Ability revelation = LOTMCraft.abilityHandler.getById("revelation_of_fate_ability");
        return revelation instanceof ToggleAbility toggle && toggle.isActiveForEntity(mc.player);
    }

    @SubscribeEvent
    public static void onScreenOpen(ScreenEvent.Opening event) {
        if (!(event.getScreen() instanceof InventoryScreen)) return;

        PacketHandler.sendToServer(new InventoryOpenedPacket());
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        float multiplier = ClientCorrosionFovCache.getFovMultiplier();
        if (multiplier != 1.0f) {
            event.setFOV(event.getFOV() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        // Don't carry cached beyonder data / overlay states into the next world or server
        ResetClientEffectsPacket.resetClientState();
        ClientScheduler.clearAll();
    }
}