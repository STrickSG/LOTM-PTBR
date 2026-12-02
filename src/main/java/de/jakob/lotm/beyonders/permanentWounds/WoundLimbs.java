package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.custom.SeveredLimbEntity;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class WoundLimbs {

    private WoundLimbs() {
    }

    private static boolean destroyed(WoundData data, WoundData.BodyPart part) {
        return data.severed(part) || data.health(part) <= 0f;
    }

    public static boolean limbGone(Player player, WoundData.BodyPart part) {
        return player.hasData(ModAttachments.WOUNDS) && destroyed(Wounds.get(player), part);
    }

    public static boolean crawling(Player player) {
        if (!player.hasData(ModAttachments.WOUNDS) || player.isCreative() || player.isSpectator()) return false;
        WoundData data = Wounds.get(player);
        return destroyed(data, WoundData.BodyPart.LEFT_LEG) && destroyed(data, WoundData.BodyPart.RIGHT_LEG);
    }

    public static boolean handLost(Player player, InteractionHand hand) {
        if (!player.hasData(ModAttachments.WOUNDS) || player.isCreative() || player.isSpectator()) return false;
        boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        return destroyed(Wounds.get(player), right ? WoundData.BodyPart.RIGHT_ARM : WoundData.BodyPart.LEFT_ARM);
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

    private static final ResourceLocation HOP_ONLY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "one_leg_hop");
    private static final WoundData.BodyPart[] LIMBS = {WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG, WoundData.BodyPart.HEAD};
    private static final Map<UUID, Integer> GONE = new ConcurrentHashMap<>();
    private record SeverWindow(int mask, long until) {}
    private static final Map<UUID, SeverWindow> SEVER_WINDOW = new ConcurrentHashMap<>();

    public static boolean oneLegged(Player player) {
        if (!player.hasData(ModAttachments.WOUNDS) || player.isCreative() || player.isSpectator()) return false;
        WoundData data = Wounds.get(player);
        return destroyed(data, WoundData.BodyPart.LEFT_LEG) != destroyed(data, WoundData.BodyPart.RIGHT_LEG);
    }

    private static int goneMask(Player player) {
        if (!player.hasData(ModAttachments.WOUNDS)) return 0;
        WoundData data = Wounds.get(player);
        int mask = 0;
        for (int i = 0; i < LIMBS.length; i++) if (destroyed(data, LIMBS[i])) mask |= 1 << i;
        return mask;
    }

    public static void combust(ServerPlayer player) {
        combust(player, true);
    }

    public static void combust(ServerPlayer player, boolean kill) {
        ServerLevel level = player.serverLevel();
        Wounds.update(player, wounds -> {
            for (WoundData.BodyPart part : WoundData.BodyPart.values()) wounds.setHealth(part, 0f);
        });
        GONE.put(player.getUUID(), goneMask(player));
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vec3 base = player.position();
        Vec3 center = base.add(0, 1.0, 0);
        Vec3[] spots = {
                base.add(0, 1.35, 0).add(left.scale(0.35)),
                base.add(0, 1.35, 0).add(left.scale(-0.35)),
                base.add(0, 0.5, 0).add(left.scale(0.12)),
                base.add(0, 0.5, 0).add(left.scale(-0.12)),
                player.getEyePosition(),
                center
        };
        for (int part = 0; part < spots.length; part++) {
            Vec3 out = spots[part].subtract(center);
            Vec3 direction = out.lengthSqr() < 1.0E-4 ? Vec3.ZERO : out.normalize();
            Vec3 velocity = direction.scale(0.45 + player.getRandom().nextDouble() * 0.3)
                    .add((player.getRandom().nextDouble() - 0.5) * 0.4, 0.35 + player.getRandom().nextDouble() * 0.3, (player.getRandom().nextDouble() - 0.5) * 0.4);
            level.addFreshEntity(new SeveredLimbEntity(level, player.getUUID(), part, spots[part], velocity, player.yBodyRot));
        }
        FxHandler.play(level, "limb_blood_burst", center, 2.0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.5f, 0.6f);
        if (kill) player.kill();
    }

    private static void sever(ServerPlayer player, int index) {
        ServerLevel level = player.serverLevel();
        boolean head = index == 4;
        boolean arm = index < 2;
        boolean left = index % 2 == 0;
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 side = head ? Vec3.ZERO : new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw)).scale(left ? 1 : -1);
        Vec3 pos = head ? player.getEyePosition() : player.position().add(0, arm ? 1.35 : 0.5, 0).add(side.scale(arm ? 0.35 : 0.12));
        Vec3 velocity = side.scale(0.25 + player.getRandom().nextDouble() * 0.2)
                .add((player.getRandom().nextDouble() - 0.5) * 0.2, (head ? 0.4 : 0.3) + player.getRandom().nextDouble() * 0.2, (player.getRandom().nextDouble() - 0.5) * 0.2);
        level.addFreshEntity(new SeveredLimbEntity(level, player.getUUID(), index, pos, velocity, player.yBodyRot));
        FxHandler.play(level, "limb_blood_burst", pos, 1.0);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 0.6f);
    }

    public static void allowSever(ServerPlayer player, WoundData.BodyPart part) {
        int index = java.util.Arrays.asList(LIMBS).indexOf(part);
        if (index < 0) return;
        long now = player.level().getGameTime();
        SEVER_WINDOW.merge(player.getUUID(), new SeverWindow(1 << index, now + 2),
                (old, fresh) -> old.until() < now ? fresh : new SeverWindow(old.mask() | fresh.mask(), now + 2));
    }

    private static void detectLoss(ServerPlayer player) {
        int mask = goneMask(player);
        Integer previous = GONE.put(player.getUUID(), mask);
        if (previous == null) return;
        int fresh = mask & ~previous;
        if (fresh == 0) return;
        SeverWindow window = SEVER_WINDOW.remove(player.getUUID());
        int allowed = window != null && player.level().getGameTime() <= window.until() ? window.mask() : 0;
        for (int i = 0; i < LIMBS.length; i++) {
            if ((fresh & allowed & (1 << i)) != 0) sever(player, i);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) detectLoss(player);
    }

    @SubscribeEvent
    public static void onLimbLoss(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isAlive()) detectLoss(player);

        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean hop = oneLegged(player);
        if (hop && !speed.hasModifier(HOP_ONLY)) speed.addTransientModifier(new AttributeModifier(HOP_ONLY, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else if (!hop && speed.hasModifier(HOP_ONLY)) speed.removeModifier(HOP_ONLY);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || !player.isLocalPlayer() || !oneLegged(player)) return;
        Vec3 input = new Vec3(player.xxa, 0, player.zza);
        if (input.lengthSqr() < 1.0E-4) return;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 direction = input.normalize().yRot(-yaw);
        player.setDeltaMovement(player.getDeltaMovement().add(direction.scale(0.35)));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GONE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onEmptyLostHands(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean moved = false;
        Inventory inventory = player.getInventory();
        if (handLost(player, InteractionHand.OFF_HAND) && !player.getOffhandItem().isEmpty()) {
            if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND) player.stopUsingItem();
            ItemStack stack = player.getOffhandItem().copyAndClear();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            stash(player, stack, inventory.selected);
            moved = true;
        }
        if (handLost(player, InteractionHand.MAIN_HAND) && !player.getMainHandItem().isEmpty()) {
            if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) player.stopUsingItem();
            ItemStack stack = inventory.getSelected().copyAndClear();
            inventory.setItem(inventory.selected, ItemStack.EMPTY);
            stash(player, stack, inventory.selected);
            moved = true;
        }
        if (moved) player.inventoryMenu.sendAllDataToRemote();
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
