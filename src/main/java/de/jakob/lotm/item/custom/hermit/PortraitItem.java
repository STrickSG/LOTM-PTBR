package de.jakob.lotm.item.custom.hermit;

import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class PortraitItem extends Item {

    private static final float COST = 15f;

    public PortraitItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(LivingEntity subject) {
        ItemStack stack = new ItemStack(de.jakob.lotm.item.HermitItems.PORTRAIT.get());
        stack.set(ModDataComponents.PORTRAIT_TARGET, subject.getUUID());
        stack.set(ModDataComponents.PORTRAIT_NAME, subject.getDisplayName().getString());
        return stack;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        UUID target = stack.get(ModDataComponents.PORTRAIT_TARGET);
        if (target == null || !(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!BeyonderData.isBeyonder(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.portrait.mundane").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.fail(stack);
        }
        if (!player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < COST) {
                AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.no_spirituality").withStyle(ChatFormatting.RED));
                return InteractionResultHolder.fail(stack);
            }
            BeyonderData.reduceSpirituality(player, COST);
        }
        player.getCooldowns().addCooldown(this, 100);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);

        Entity subject = find(serverPlayer, target);
        if (subject == null || subject.level() != level) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.portrait.far").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.consume(stack);
        }
        if (subject instanceof LivingEntity living && (AbilityUtil.isTargetSignificantlyStronger(player, living) || HermitHigh.undivinable(player, living))) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.portrait.blurred").withStyle(ChatFormatting.DARK_PURPLE));
            return InteractionResultHolder.consume(stack);
        }
        Vec3 to = subject.position().subtract(player.position());
        int distance = (int) Math.round(to.length());
        Component direction = Component.translatable("lotm.hermit.direction." + direction(to));
        String height = to.y > 6 ? "above" : to.y < -6 ? "below" : "level";
        AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.portrait.divined",
                stack.getOrDefault(ModDataComponents.PORTRAIT_NAME, "?"), rough(distance), direction,
                Component.translatable("lotm.hermit.height." + height)).withColor(0xD2B8FF));
        Vec3 dir = to.normalize();
        Vec3 eye = player.getEyePosition();
        for (int i = 2; i < 14; i++) {
            Vec3 p = eye.add(dir.scale(i * 0.5));
            serverLevel.sendParticles(serverPlayer, ModParticles.STAR.get(), true, p.x, p.y - 0.3, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
        return InteractionResultHolder.consume(stack);
    }

    private static String rough(int distance) {
        if (distance < 32) return "<32";
        if (distance < 128) return "~" + (distance / 16 * 16);
        return "~" + (distance / 100 * 100);
    }

    private static String direction(Vec3 to) {
        double angle = Math.toDegrees(Math.atan2(to.x, -to.z));
        String[] names = {"north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west"};
        return names[(int) Math.floorMod(Math.round(angle / 45.0), 8)];
    }

    private static Entity find(ServerPlayer player, UUID target) {
        ServerPlayer other = player.server.getPlayerList().getPlayer(target);
        if (other != null) return other;
        for (ServerLevel level : player.server.getAllLevels()) {
            Entity e = level.getEntity(target);
            if (e != null) return e;
        }
        return null;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        String name = stack.get(ModDataComponents.PORTRAIT_NAME);
        return name == null ? super.getName(stack) : Component.translatable("item.lotmcraft.portrait.named", name);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.lotmcraft.portrait.usage").withStyle(ChatFormatting.DARK_GRAY));
    }
}
