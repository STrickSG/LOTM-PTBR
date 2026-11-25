package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class WoundLimbs {

    private WoundLimbs() {
    }

    private static boolean destroyed(WoundData data, WoundData.BodyPart part) {
        return data.severed(part) || data.health(part) <= 0f;
    }

    public static boolean crawling(Player player) {
        if (!player.hasData(ModAttachments.WOUNDS) || player.isCreative() || player.isSpectator()) return false;
        WoundData data = Wounds.get(player);
        return destroyed(data, WoundData.BodyPart.LEFT_LEG) && destroyed(data, WoundData.BodyPart.RIGHT_LEG);
    }

    public static boolean handLost(Player player, InteractionHand hand) {
        if (!player.hasData(ModAttachments.WOUNDS) || player.isCreative() || player.isSpectator()) return false;
        boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        return Wounds.get(player).severed(right ? WoundData.BodyPart.RIGHT_ARM : WoundData.BodyPart.LEFT_ARM);
    }

    public static Pose desiredPose(Player player) {
        byte form = player.getData(ModAttachments.HANGED_MAN_COMPONENT).getForm();
        if (form == HangedManComponent.FORM_PUDDLE || form == HangedManComponent.FORM_RUG) return Pose.SWIMMING;
        return crawling(player) ? Pose.SWIMMING : null;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        Pose desired = desiredPose(player);
        if (player.getForcedPose() != desired) player.setForcedPose(desired);
        if (desired == Pose.SWIMMING && crawling(player) && player.isSprinting()) player.setSprinting(false);
    }

    @SubscribeEvent
    public static void onEmptyLostHands(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (handLost(player, InteractionHand.OFF_HAND) && !player.getOffhandItem().isEmpty()) {
            ItemStack stack = player.getOffhandItem();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            stash(player, stack, -1);
        }
        if (handLost(player, InteractionHand.MAIN_HAND) && !player.getMainHandItem().isEmpty()) {
            Inventory inventory = player.getInventory();
            ItemStack stack = inventory.getSelected();
            inventory.setItem(inventory.selected, ItemStack.EMPTY);
            stash(player, stack, inventory.selected);
        }
    }

    private static void stash(ServerPlayer player, ItemStack stack, int skip) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (slot == skip || !inventory.getItem(slot).isEmpty()) continue;
            inventory.setItem(slot, stack);
            return;
        }
        player.drop(stack, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!handLost(event.getEntity(), event.getHand())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!handLost(event.getEntity(), event.getHand())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!handLost(event.getEntity(), event.getHand())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!handLost(event.getEntity(), event.getHand())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (handLost(event.getEntity(), InteractionHand.MAIN_HAND)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (handLost(event.getEntity(), InteractionHand.MAIN_HAND)) event.setCanceled(true);
    }
}
