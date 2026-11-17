package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactFormationHandler {
    private static final int FORMATION_INTERVAL = 20 * 60 * 5;
    private static final float FORMATION_CHANCE = 0.25f;
    private static final int MAX_CHARACTERISTICS = 3;
    private static final int MAX_ABILITIES = 3;

    private static final Map<UUID, BlockPos> openedContainers = new ConcurrentHashMap<>();

    private ArtifactFormationHandler() {
    }

    private static boolean isFreeCharacteristic(ItemStack stack) {
        return stack.getItem() instanceof BeyonderCharacteristicItem && !ArtifactInfluenceHandler.isSealed(stack);
    }

    private static boolean isCatalyst(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof BeyonderCharacteristicItem) && !(stack.getItem() instanceof SealedArtifactItem);
    }

    private static boolean canForm(Container container) {
        int characteristics = 0;
        boolean catalyst = false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (isFreeCharacteristic(stack)) characteristics += stack.getCount();
            else if (isCatalyst(stack)) catalyst = true;
        }
        return characteristics >= 2 || (characteristics >= 1 && catalyst);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().getBlockEntity(event.getPos()) instanceof Container) openedContainers.put(player.getUUID(), event.getPos().immutable());
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos pos = openedContainers.remove(player.getUUID());
        if (pos == null || !(player.level().getBlockEntity(pos) instanceof Container container)) return;
        boolean hasCharacteristic = false;
        for (Slot slot : event.getContainer().slots) {
            if (slot.container instanceof Inventory) continue;
            if (isFreeCharacteristic(slot.getItem())) {
                hasCharacteristic = true;
                break;
            }
        }
        ArtifactStorageData data = ArtifactStorageData.get(player.serverLevel());
        if (hasCharacteristic && canForm(container)) data.addFormation(pos);
        else data.removeFormation(pos);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % FORMATION_INTERVAL != 0) return;
        ArtifactStorageData data = ArtifactStorageData.get(level);
        for (BlockPos pos : data.getFormations()) {
            if (!level.isLoaded(pos)) continue;
            if (!(level.getBlockEntity(pos) instanceof Container container) || !canForm(container)) {
                data.removeFormation(pos);
                continue;
            }
            if (level.random.nextFloat() >= FORMATION_CHANCE) continue;
            form(level, pos, container);
            if (!canForm(container)) data.removeFormation(pos);
        }
    }

    private static void form(ServerLevel level, BlockPos pos, Container container) {
        List<Integer> characteristicSlots = new ArrayList<>();
        List<Integer> catalystSlots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (isFreeCharacteristic(stack)) characteristicSlots.add(i);
            else if (isCatalyst(stack)) catalystSlots.add(i);
        }
        Collections.shuffle(characteristicSlots);
        Collections.shuffle(catalystSlots);

        int available = 0;
        for (int slot : characteristicSlots) available += container.getItem(slot).getCount();
        boolean useCatalyst = !catalystSlots.isEmpty() && (available == 1 || level.random.nextBoolean());
        if (!useCatalyst && available < 2) return;
        int wanted = useCatalyst ? 1 + level.random.nextInt(MAX_CHARACTERISTICS) : 2 + level.random.nextInt(MAX_CHARACTERISTICS - 1);
        wanted = Math.min(wanted, available);

        List<String> pathways = new ArrayList<>();
        List<Integer> sequences = new ArrayList<>();
        List<ItemStack> consumed = new ArrayList<>();
        int taken = 0;
        for (int slot : characteristicSlots) {
            ItemStack stack = container.getItem(slot);
            while (taken < wanted && !stack.isEmpty()) {
                BeyonderCharacteristicItem characteristic = (BeyonderCharacteristicItem) stack.getItem();
                pathways.add(characteristic.getPathway());
                sequences.add(characteristic.getSequence());
                consumed.add(stack.copyWithCount(1));
                stack.shrink(1);
                taken++;
            }
            if (taken >= wanted) break;
        }
        if (useCatalyst) container.getItem(catalystSlots.getFirst()).shrink(1);

        int abilityCount = level.random.nextInt(MAX_ABILITIES + 1);
        SealedArtifactData artifactData = SealedArtifactHandler.createNaturalArtifactData(pathways, sequences, abilityCount);
        ItemStack artifact = new ItemStack(ModItems.SEALED_ARTIFACT.get());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_DATA, artifactData);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.randomName());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, "item");
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
        for (ItemStack source : consumed) {
            if (CorruptedCharacteristics.isCorrupted(source)) {
                CorruptedCharacteristics.copy(source, artifact);
                break;
            }
        }

        boolean placed = false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, artifact);
                placed = true;
                break;
            }
        }
        if (!placed) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, artifact);
        }
        container.setChanged();
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6f, 0.5f);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof BeyonderCharacteristicItem && ArtifactInfluenceHandler.isSealed(stack)) {
            event.getToolTip().add(Component.translatable("lotm.sealed_characteristic").withStyle(ChatFormatting.AQUA));
        }
    }
}
