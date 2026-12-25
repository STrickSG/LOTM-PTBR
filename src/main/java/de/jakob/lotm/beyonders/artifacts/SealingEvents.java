package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.block.entity.ArtifactGateBlockEntity;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import de.jakob.lotm.block.custom.ArtifactGateBlock;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SealingEvents {
    private static final float SPIRITUALITY_PER_DURABILITY = 50f;

    private SealingEvents() {
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown()
                || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        if (level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing) {
            event.setCanceled(true);
            restore(player, sealing);
            return;
        }
        BlockPos master = level.getBlockState(pos).getBlock() instanceof ArtifactGateBlock ? ArtifactGateBlock.masterPos(pos, level.getBlockState(pos)) : pos;
        if (level.getBlockEntity(master) instanceof ArtifactGateBlockEntity gate) {
            event.setCanceled(true);
            AbilityUtil.sendActionBar(player, Component.translatable(gate.roomValid() ? "block.lotmcraft.artifact_gate.room_valid" : "block.lotmcraft.artifact_gate.room_invalid",
                    ArtifactGateBlockEntity.MAX_WIDTH, ArtifactGateBlockEntity.MAX_WIDTH, ArtifactGateBlockEntity.MAX_HEIGHT).withStyle(ChatFormatting.AQUA));
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.artifact_gate.info",
                    Math.round(gate.stored()), Math.round(gate.total()), String.format("%.1f", gate.consumption()),
                    Component.translatable(gate.powered() ? "block.lotmcraft.artifact_gate.active" : "block.lotmcraft.artifact_gate.inactive")).withStyle(ChatFormatting.AQUA));
        }
    }

    private static void restore(Player player, SealingCaseBlockEntity sealing) {
        int missing = sealing.maxDurability() - sealing.durability();
        if (missing <= 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.sealing_case.full", sealing.durability(), sealing.maxDurability()).withStyle(ChatFormatting.AQUA));
            return;
        }
        int affordable = player.isCreative() ? missing : (int) (BeyonderData.getSpirituality(player) / SPIRITUALITY_PER_DURABILITY);
        int restored = sealing.restore(Math.min(missing, affordable));
        if (restored <= 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.sealing_case.no_spirituality").withStyle(ChatFormatting.RED));
            return;
        }
        if (!player.isCreative()) BeyonderData.reduceSpirituality(player, restored * SPIRITUALITY_PER_DURABILITY);
        player.level().playSound(null, sealing.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
        AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.sealing_case.restored", sealing.durability(), sealing.maxDurability()).withStyle(ChatFormatting.AQUA));
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.getPlacedBlock().is(ModBlocks.SEALING_CASE.get()) || !(event.getLevel() instanceof ServerLevel level)) return;
        ArtifactGateBlockEntity gate = ArtifactGateBlockEntity.gateFor(level, event.getPos());
        if (gate == null) return;
        for (BlockPos other : gate.cases()) {
            if (other.equals(event.getPos()) || !(level.getBlockEntity(other) instanceof SealingCaseBlockEntity)) continue;
            if (Math.max(Math.abs(other.getX() - event.getPos().getX()), Math.max(Math.abs(other.getY() - event.getPos().getY()), Math.abs(other.getZ() - event.getPos().getZ()))) <= ArtifactGateBlockEntity.MIN_CASE_SPACING) {
                event.setCanceled(true);
                if (event.getEntity() instanceof Player player) {
                    AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.sealing_case.too_close", ArtifactGateBlockEntity.MIN_CASE_SPACING).withStyle(ChatFormatting.RED));
                }
                return;
            }
        }
        gate.cases().add(event.getPos().immutable());
        if (gate.attuned() && level.getBlockEntity(event.getPos()) instanceof SealingCaseBlockEntity sealing) sealing.attuneToGate(gate);
    }
}
