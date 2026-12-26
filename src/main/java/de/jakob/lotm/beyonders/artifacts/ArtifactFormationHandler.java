package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactFormationHandler {
    public static final long DECAY_TICKS = 24000L * 3;
    private static final int CHECK_INTERVAL = 200;
    private static final int STAMP_INTERVAL = 100;
    private static final int SINGLE_CHECK_INTERVAL = 40;
    private static final int MAX_ARTIFACTS_PER_CHECK = 16;

    private static final Map<UUID, BlockPos> openedContainers = new ConcurrentHashMap<>();

    private ArtifactFormationHandler() {
    }

    private static boolean isFreeCharacteristic(ItemStack stack) {
        return stack.getItem() instanceof BeyonderCharacteristicItem && !ArtifactInfluenceHandler.isSealed(stack);
    }

    private static boolean isDecaying(ItemStack stack) {
        if (Boolean.TRUE.equals(stack.get(ModDataComponents.NO_DECAY))) return false;
        return isFreeCharacteristic(stack) || stack.getItem() instanceof BeyonderPotion;
    }

    public static boolean isCatalyst(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof BeyonderCharacteristicItem) && !(stack.getItem() instanceof SealedArtifactItem)
                && !(stack.getItem() instanceof BeyonderPotion);
    }

    public static ArtifactGenerator.Source sourceOf(ItemStack stack) {
        if (isFreeCharacteristic(stack)) {
            BeyonderCharacteristicItem characteristic = (BeyonderCharacteristicItem) stack.getItem();
            return new ArtifactGenerator.Source(characteristic.getPathway(), characteristic.getSequence());
        }
        if (stack.getItem() instanceof BeyonderPotion potion) return new ArtifactGenerator.Source(potion.getPathway(), potion.getSequence());
        return null;
    }

    public static void stamp(ItemStack stack, long now) {
        Long paused = stack.get(ModDataComponents.DECAY_PAUSED);
        if (paused != null) {
            stack.remove(ModDataComponents.DECAY_PAUSED);
            if (isDecaying(stack)) stack.set(ModDataComponents.DECAY_STARTED, now - paused);
            return;
        }
        if (isDecaying(stack) && !stack.has(ModDataComponents.DECAY_STARTED)) stack.set(ModDataComponents.DECAY_STARTED, now);
    }

    private static void pause(ItemStack stack, long now) {
        if (stack.has(ModDataComponents.DECAY_PAUSED)) return;
        Long started = stack.get(ModDataComponents.DECAY_STARTED);
        stack.remove(ModDataComponents.DECAY_STARTED);
        stack.set(ModDataComponents.DECAY_PAUSED, started == null ? 0L : Math.max(0L, now - started));
    }

    private static boolean suppressed(Container container, ItemStack stack) {
        return container instanceof SealingCaseBlockEntity sealing && sealing.suppresses(stack);
    }

    private static void update(Container container, ItemStack stack, long now) {
        if (suppressed(container, stack)) pause(stack, now);
        else stamp(stack, now);
    }

    private static boolean decayed(ItemStack stack, long now) {
        Long started = stack.get(ModDataComponents.DECAY_STARTED);
        return isDecaying(stack) && started != null && now - started >= DECAY_TICKS;
    }

    private static boolean hasDecaying(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (isDecaying(container.getItem(i))) return true;
        }
        return false;
    }

    private static boolean pendingLoot(BlockEntity blockEntity) {
        return blockEntity instanceof RandomizableContainerBlockEntity randomizable && randomizable.getLootTable() != null;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockEntity blockEntity = player.level().getBlockEntity(event.getPos());
        if (!(blockEntity instanceof Container container)) return;
        openedContainers.put(player.getUUID(), event.getPos().immutable());
        if (!pendingLoot(blockEntity) && hasDecaying(container)) processContainer(player.serverLevel(), event.getPos(), container, player.level().getGameTime());
    }

    private static void processContainer(ServerLevel level, BlockPos pos, Container container, long now) {
        for (int i = 0; i < container.getContainerSize(); i++) update(container, container.getItem(i), now);
        for (int formed = 0; formed < MAX_ARTIFACTS_PER_CHECK; formed++) {
            int base = nextBase(container, now);
            if (base < 0) break;
            form(level, pos, container, base);
        }
        container.setChanged();
        track(level, pos, container);
    }

    public static boolean expired(ItemStack stack, long now) {
        return decayed(stack, now);
    }

    public static ItemStack formSingle(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemStack artifact = createArtifact(sourceOf(stack), List.of(), ArtifactGenerator.Method.TIME, ItemStack.EMPTY, List.of(stack.copyWithCount(1)), new Random(level.random.nextLong()));
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.5, at.z, 20, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6f, 0.5f);
        return artifact;
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || event.getEntity().tickCount % SINGLE_CHECK_INTERVAL != 0) return;
        long now = level.getGameTime();
        if (event.getEntity() instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            if (!decayed(stack, now)) return;
            ItemStack artifact = formSingle(level, item.position(), stack);
            if (stack.getCount() > 1) {
                stack.shrink(1);
                item.setItem(stack);
                level.addFreshEntity(new ItemEntity(level, item.getX(), item.getY(), item.getZ(), artifact));
            }
            else item.setItem(artifact);
        }
        else if (event.getEntity() instanceof ItemFrame frame) {
            ItemStack stack = frame.getItem();
            if (decayed(stack, now)) frame.setItem(formSingle(level, frame.position(), stack));
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos pos = openedContainers.remove(player.getUUID());
        if (pos == null || !(player.level().getBlockEntity(pos) instanceof Container container)) return;
        long now = player.level().getGameTime();
        for (Slot slot : event.getContainer().slots) {
            if (!(slot.container instanceof Inventory)) update(slot.container, slot.getItem(), now);
        }
        track(player.serverLevel(), pos, container);
    }

    private static void track(ServerLevel level, BlockPos pos, Container container) {
        ArtifactStorageData data = ArtifactStorageData.get(level);
        if (hasDecaying(container)) data.addFormation(pos);
        else data.removeFormation(pos);
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        List<BlockPos> found = new ArrayList<>();
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (blockEntity instanceof Container container && !pendingLoot(blockEntity) && hasDecaying(container)) found.add(blockEntity.getBlockPos());
        }
        if (found.isEmpty()) return;
        level.getServer().execute(() -> {
            ArtifactStorageData data = ArtifactStorageData.get(level);
            for (BlockPos pos : found) data.addFormation(pos);
        });
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Inventory inventory = player.getInventory();
        long now = player.level().getGameTime();
        ItemStack carried = player.containerMenu.getCarried();
        if (player.tickCount % SINGLE_CHECK_INTERVAL == 0 && decayed(carried, now)) {
            ItemStack artifact = formSingle(player.serverLevel(), player.position(), carried);
            carried.shrink(1);
            if (!inventory.add(artifact)) player.drop(artifact, false);
        }
        if (player.tickCount % STAMP_INTERVAL != 0) return;
        for (int i = 0; i < inventory.getContainerSize(); i++) stamp(inventory.getItem(i), now);
        boolean formedAny = false;
        for (int formed = 0; formed < MAX_ARTIFACTS_PER_CHECK; formed++) {
            int base = nextBase(inventory, now);
            if (base < 0) break;
            form(player.serverLevel(), player.blockPosition(), inventory, base);
            formedAny = true;
        }
        if (formedAny) inventory.setChanged();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) return;
        ArtifactStorageData data = ArtifactStorageData.get(level);
        long now = level.getGameTime();
        for (BlockPos pos : data.getFormations()) {
            if (!level.isLoaded(pos)) continue;
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!(blockEntity instanceof Container container) || !hasDecaying(container)) {
                data.removeFormation(pos);
                continue;
            }
            if (pendingLoot(blockEntity)) continue;
            processContainer(level, pos, container, now);
        }
    }

    private static int nextBase(Container container, long now) {
        int best = -1;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!decayed(stack, now)) continue;
            if (best < 0) {
                best = i;
                continue;
            }
            ItemStack current = container.getItem(best);
            int sequence = sourceOf(stack).sequence();
            int bestSequence = sourceOf(current).sequence();
            if (sequence < bestSequence || (sequence == bestSequence
                    && stack.getOrDefault(ModDataComponents.DECAY_STARTED, now) < current.getOrDefault(ModDataComponents.DECAY_STARTED, now))) best = i;
        }
        return best;
    }

    private static void form(ServerLevel level, BlockPos pos, Container container, int baseSlot) {
        ItemStack baseStack = container.getItem(baseSlot);
        ArtifactGenerator.Source base = sourceOf(baseStack);
        List<ItemStack> consumed = new ArrayList<>();
        consumed.add(baseStack.copyWithCount(1));
        baseStack.shrink(1);

        List<ArtifactGenerator.Source> additional = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            ArtifactGenerator.Source source = sourceOf(stack);
            if (source == null || source.sequence() < base.sequence() || suppressed(container, stack) || !ArtifactGenerator.absorbable(base, source)) continue;
            for (int count = 0; count < stack.getCount(); count++) additional.add(source);
            consumed.add(stack.copy());
            container.setItem(i, ItemStack.EMPTY);
        }

        ItemStack bonded = ItemStack.EMPTY;
        int bondedSlot = -1;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!isCatalyst(stack) || (container instanceof Inventory && i != Inventory.SLOT_OFFHAND)) continue;
            bonded = stack.copyWithCount(1);
            bondedSlot = i;
            break;
        }

        ItemStack artifact = createArtifact(base, additional, ArtifactGenerator.Method.TIME, bonded, consumed, new Random(level.random.nextLong()));
        if (bondedSlot >= 0 && artifact.has(ModDataComponents.SEALED_ARTIFACT_BONDED)) container.getItem(bondedSlot).shrink(1);
        boolean placed = container instanceof Inventory inventory && inventory.add(artifact);
        for (int i = 0; i < container.getContainerSize() && !placed && !(container instanceof Inventory); i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, artifact);
                placed = true;
                break;
            }
        }
        if (!placed) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, artifact);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6f, 0.5f);
    }

    public static ItemStack createArtifact(ArtifactGenerator.Source base, List<ArtifactGenerator.Source> additional, ArtifactGenerator.Method method,
                                        ItemStack bonded, List<ItemStack> consumed, Random random) {
        boolean corrupted = consumed.stream().anyMatch(CorruptedCharacteristics::isCorrupted);
        ArtifactGenerator.GeneratedArtifact generated = ArtifactGenerator.generate(base, additional, method,
                bonded.isEmpty() ? null : ArtifactAbilityType.ofItem(bonded.getItem()), corrupted, random);
        boolean isBonded = generated.bonded() && !bonded.isEmpty();
        ItemStack artifact = new ItemStack(ModItems.SEALED_ARTIFACT.get());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_DATA, generated.data());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(isBonded ? bonded.getItem() : null, random));
        artifact.set(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, "item");
        if (isBonded) artifact.set(ModDataComponents.SEALED_ARTIFACT_BONDED, BuiltInRegistries.ITEM.getKey(bonded.getItem()).toString());
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
        artifact.set(ModDataComponents.SEALED_ARTIFACT_SEALED, true);
        if (random.nextFloat() < LivingArtifacts.LIVING_CHANCE) {
            List<String> pathways = new ArrayList<>();
            pathways.add(base.pathway());
            for (ArtifactGenerator.Source source : additional) pathways.add(source.pathway());
            LivingArtifacts.init(artifact, pathways, random);
        }
        for (ItemStack source : consumed) {
            if (CorruptedCharacteristics.isCorrupted(source)) {
                CorruptedCharacteristics.copy(source, artifact);
                break;
            }
        }
        return artifact;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof BeyonderCharacteristicItem && ArtifactInfluenceHandler.isSealed(stack)) {
            event.getToolTip().add(Component.translatable("lotm.sealed_characteristic").withStyle(ChatFormatting.AQUA));
            return;
        }
        Long started = stack.get(ModDataComponents.DECAY_STARTED);
        if (started == null || event.getEntity() == null || !isDecaying(stack)) return;
        long remaining = Math.max(0, DECAY_TICKS - (event.getEntity().level().getGameTime() - started));
        event.getToolTip().add(Component.translatable("lotm.characteristic.decay", remaining / 24000, (remaining % 24000) / 1000).withStyle(ChatFormatting.DARK_GRAY));
    }
}
