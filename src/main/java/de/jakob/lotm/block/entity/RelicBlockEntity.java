package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.beyonders.artifacts.LivingRelics;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.artifacts.NegativeEffect;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class RelicBlockEntity extends BlockEntity {
    private static final double EFFECT_RADIUS = 6;
    private static final int MIN_PULSE_SECONDS = 8;
    private static final int MAX_PULSE_SECONDS = 15;

    private ItemStack relic = ItemStack.EMPTY;
    private long nextPulse = 0;

    public RelicBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RELIC_BLOCK_BE.get(), pos, state);
    }

    public ItemStack relic() {
        return relic;
    }

    public void setRelic(ItemStack relic) {
        this.relic = relic;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public SealedArtifactData data() {
        return relic.get(ModDataComponents.SEALED_ARTIFACT_DATA);
    }

    public BlockState bondedState() {
        String bonded = relic.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        if (id != null && BuiltInRegistries.ITEM.get(id) instanceof BlockItem blockItem) return blockItem.getBlock().defaultBlockState();
        return Blocks.AMETHYST_BLOCK.defaultBlockState();
    }

    public boolean suppressed() {
        SealedArtifactData data = data();
        if (data == null || level == null) return false;
        ArtifactGateBlockEntity gate = ArtifactGateBlockEntity.gateFor(level, worldPosition);
        return gate != null && gate.powered() && data.sequence() >= gate.sequence();
    }

    public float gateCost(ArtifactGateBlockEntity gate) {
        SealedArtifactData data = data();
        if (data == null || data.sequence() < gate.sequence()) return 0f;
        return ArtifactGateBlockEntity.sealingCost(data.sequence());
    }

    public void serverTick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0 || relic.isEmpty()) return;
        SealedArtifactData data = data();
        if (data == null) return;
        if (suppressed()) {
            if (level.getGameTime() % 60 == 0) level.sendParticles(ParticleTypes.ENCHANT, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.2);
            return;
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
        long now = level.getGameTime();
        if (now < nextPulse) return;
        nextPulse = now + 20L * (MIN_PULSE_SECONDS + level.random.nextInt(MAX_PULSE_SECONDS - MIN_PULSE_SECONDS + 1));
        boolean sealed = ArtifactInfluenceHandler.isSealed(relic);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || player.distanceToSqr(worldPosition.getCenter()) > EFFECT_RADIUS * EFFECT_RADIUS) continue;
            if (AppraisalPassiveAbility.immuneTo(player, data.sequence()) || LivingRelics.blocksNegatives(relic)) continue;
            for (NegativeEffect effect : data.negativeEffect()) {
                if (NegativeEffect.useOnlyTick.contains(effect.getType())) continue;
                effect.apply(player, false, List.of(data.pathway()), sealed, 1);
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        if (!relic.isEmpty()) tag.put("relic", relic.save(registries));
        tag.putLong("next_pulse", nextPulse);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        relic = tag.contains("relic") ? ItemStack.parseOptional(registries, tag.getCompound("relic")) : ItemStack.EMPTY;
        nextPulse = tag.getLong("next_pulse");
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RelicBlockEntity entity) {
        if (level instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
    }
}
