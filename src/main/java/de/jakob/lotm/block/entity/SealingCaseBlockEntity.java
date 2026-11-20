package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;

import java.util.UUID;

public class SealingCaseBlockEntity extends BaseContainerBlockEntity {
    public static final int UNATTUNED = 10;
    private static final int SIZE = 9;
    private static final int BASE_DURABILITY = 100;
    private static final int DURABILITY_PER_SEQUENCE = 100;
    private static final float STRAIN_PER_MINUTE = 1f;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private UUID owner;
    private BlockPos gatePos;
    private int sealSequence = UNATTUNED;
    private boolean locked = false;
    private int durability = BASE_DURABILITY;
    private float strain = 0f;

    public SealingCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEALING_CASE_BE.get(), pos, state);
    }

    public static int maxDurability(int sequence) {
        if (sequence >= UNATTUNED) return BASE_DURABILITY;
        return BASE_DURABILITY + DURABILITY_PER_SEQUENCE * (9 - Math.max(0, sequence));
    }

    public int maxDurability() {
        return maxDurability(sealSequence());
    }

    public int durability() {
        return Math.min(durability, maxDurability());
    }

    public boolean attuned() {
        return owner != null || gatePos != null;
    }

    public boolean locked() {
        return locked;
    }

    public UUID owner() {
        return owner;
    }

    public BlockPos gatePos() {
        return gatePos;
    }

    @Nullable
    public ArtifactGateBlockEntity gate() {
        if (gatePos == null || level == null || !level.isLoaded(gatePos)) return null;
        return level.getBlockEntity(gatePos) instanceof ArtifactGateBlockEntity gate ? gate : null;
    }

    public int sealSequence() {
        ArtifactGateBlockEntity gate = gate();
        if (gate != null && gate.attuned()) return gate.sequence();
        return sealSequence;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public void attuneToPlayer(Player player) {
        owner = player.getUUID();
        gatePos = null;
        sealSequence = BeyonderData.getSequence(player);
        durability = maxDurability();
        locked = false;
        changed();
    }

    public void attuneToGate(ArtifactGateBlockEntity gate) {
        owner = null;
        gatePos = gate.getBlockPos().immutable();
        sealSequence = gate.sequence();
        durability = maxDurability();
        locked = false;
        changed();
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
        changed();
    }

    public int restore(int amount) {
        int restored = Math.max(0, Math.min(amount, maxDurability() - durability));
        durability += restored;
        changed();
        return restored;
    }

    private boolean gateSupports(int artifactSequence) {
        ArtifactGateBlockEntity gate = gate();
        return gate != null && gate.powered() && gate.roomContains(worldPosition) && artifactSequence >= gate.sequence();
    }

    public static int sequenceOf(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data != null && ArtifactInfluenceHandler.isArtifact(stack)) return data.sequence();
        if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic && !ArtifactInfluenceHandler.isSealed(stack)) return characteristic.getSequence();
        return -1;
    }

    public boolean suppresses(ItemStack stack) {
        int sequence = sequenceOf(stack);
        if (sequence < 0) return false;
        if (gateSupports(sequence)) return true;
        return attuned() && locked && durability > 0 && sequence >= sealSequence();
    }

    public float gateCost() {
        ArtifactGateBlockEntity gate = gate();
        if (gate == null || !gate.attuned()) return 0f;
        float cost = 0f;
        for (ItemStack stack : items) {
            int sequence = sequenceOf(stack);
            if (sequence >= gate.sequence()) cost += ArtifactGateBlockEntity.sealingCost(sequence);
        }
        return cost;
    }

    public void serverTick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return;
        if (durability > maxDurability()) {
            durability = maxDurability();
            changed();
        }
        if (!attuned() || durability <= 0) return;
        float perSecond = 0f;
        int sequence = sealSequence();
        for (ItemStack stack : items) {
            int itemSequence = sequenceOf(stack);
            if (itemSequence < 0 || gateSupports(itemSequence)) continue;
            if (!locked || itemSequence < sequence) continue;
            perSecond += STRAIN_PER_MINUTE * (10 - itemSequence) / 60f;
        }
        if (perSecond <= 0f) return;
        strain += perSecond;
        if (strain < 1f) return;
        int loss = (int) strain;
        strain -= loss;
        durability = Math.max(0, durability - loss);
        if (durability <= 0) breakSeal(level);
        changed();
    }

    private void breakSeal(ServerLevel level) {
        owner = null;
        gatePos = null;
        sealSequence = UNATTUNED;
        locked = false;
        level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.5f, 0.6f);
        level.sendParticles(ParticleTypes.SCULK_SOUL, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("block.lotmcraft.sealing_case");
    }

    @Override
    protected @NotNull NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(@NotNull NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory) {
        return new DispenserMenu(containerId, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return ArtifactInfluenceHandler.isArtifact(stack);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (owner != null) tag.putUUID("owner", owner);
        if (gatePos != null) tag.putLong("gate", gatePos.asLong());
        tag.putInt("seal_sequence", sealSequence);
        tag.putBoolean("locked", locked);
        tag.putInt("durability", durability);
        tag.putFloat("strain", strain);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        gatePos = tag.contains("gate") ? BlockPos.of(tag.getLong("gate")) : null;
        sealSequence = tag.contains("seal_sequence") ? tag.getInt("seal_sequence") : UNATTUNED;
        locked = tag.getBoolean("locked");
        durability = tag.contains("durability") ? tag.getInt("durability") : BASE_DURABILITY;
        strain = tag.getFloat("strain");
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SealingCaseBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (level.getGameTime() % 5 == 0) entity.openersCounter.recheckOpeners(level, pos, state);
        entity.serverTick(serverLevel);
    }

    private static final float LID_SPEED = 0.1f;
    private int openCount = 0;
    private float openness = 0f;
    private float previousOpenness = 0f;

    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5f, 0.7f);
        }

        @Override
        protected void onClose(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5f, 0.7f);
        }

        @Override
        protected void openerCountChanged(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, int count, int openCount) {
            level.blockEvent(pos, state.getBlock(), 1, openCount);
        }

        @Override
        protected boolean isOwnContainer(@NotNull Player player) {
            return !player.containerMenu.slots.isEmpty() && player.containerMenu.slots.getFirst().container == SealingCaseBlockEntity.this;
        }
    };

    @Override
    public void startOpen(@NotNull Player player) {
        if (!remove && !player.isSpectator() && level != null) openersCounter.incrementOpeners(player, level, getBlockPos(), getBlockState());
    }

    @Override
    public void stopOpen(@NotNull Player player) {
        if (!remove && !player.isSpectator() && level != null) openersCounter.decrementOpeners(player, level, getBlockPos(), getBlockState());
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == 1) {
            openCount = type;
            return true;
        }
        return super.triggerEvent(id, type);
    }

    public float openness(float partialTick) {
        return previousOpenness + (openness - previousOpenness) * partialTick;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SealingCaseBlockEntity entity) {
        entity.previousOpenness = entity.openness;
        entity.openness = Math.max(0f, Math.min(1f, entity.openness + (entity.openCount > 0 ? LID_SPEED : -LID_SPEED)));
    }
}
