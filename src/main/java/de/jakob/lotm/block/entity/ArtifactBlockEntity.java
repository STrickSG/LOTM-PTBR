package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.beyonders.artifacts.LivingArtifacts;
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
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ArtifactBlockEntity extends BlockEntity {
    private static final double EFFECT_RADIUS = 6;
    private static final int MIN_PULSE_SECONDS = 8;
    private static final int MAX_PULSE_SECONDS = 15;
    private static final double CAST_RADIUS = 12;
    private static final int MIN_CAST_SECONDS = 30;
    private static final int MAX_CAST_SECONDS = 90;
    private static final int SEALED_CAST_MULTIPLIER = 2;

    private ItemStack artifact = ItemStack.EMPTY;
    private long nextPulse = 0;
    private long nextCast = 0;

    public ArtifactBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARTIFACT_BLOCK_BE.get(), pos, state);
    }

    public ItemStack artifact() {
        return artifact;
    }

    public void setArtifact(ItemStack artifact) {
        this.artifact = artifact;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public SealedArtifactData data() {
        return artifact.get(ModDataComponents.SEALED_ARTIFACT_DATA);
    }

    public BlockState bondedState() {
        String bonded = artifact.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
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
        if (level.getGameTime() % 20 != 0 || artifact.isEmpty()) return;
        SealedArtifactData data = data();
        if (data == null) return;
        if (suppressed()) {
            if (level.getGameTime() % 60 == 0) level.sendParticles(ParticleTypes.ENCHANT, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.2);
            return;
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
        long now = level.getGameTime();
        if (nextCast == 0) scheduleCast(level, now);
        else if (now >= nextCast) {
            scheduleCast(level, now);
            castNear(level, data);
        }
        if (now < nextPulse) return;
        nextPulse = now + 20L * (MIN_PULSE_SECONDS + level.random.nextInt(MAX_PULSE_SECONDS - MIN_PULSE_SECONDS + 1));
        boolean sealed = ArtifactInfluenceHandler.isSealed(artifact);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || player.distanceToSqr(worldPosition.getCenter()) > EFFECT_RADIUS * EFFECT_RADIUS) continue;
            if (AppraisalPassiveAbility.immuneTo(player, data.sequence()) || LivingArtifacts.blocksNegatives(artifact)) continue;
            for (NegativeEffect effect : data.negativeEffect()) {
                if (NegativeEffect.useOnlyTick.contains(effect.getType())) continue;
                effect.apply(player, false, List.of(data.pathway()), sealed, 1);
            }
        }
    }

    private void scheduleCast(ServerLevel level, long now) {
        int multiplier = ArtifactInfluenceHandler.isSealed(artifact) ? SEALED_CAST_MULTIPLIER : 1;
        nextCast = now + 20L * multiplier * (MIN_CAST_SECONDS + level.random.nextInt(MAX_CAST_SECONDS - MIN_CAST_SECONDS + 1));
        setChanged();
    }

    private void castNear(ServerLevel level, SealedArtifactData data) {
        List<Ability> abilities = data.abilities().stream().filter(ability -> !(ability instanceof ToggleAbility)).toList();
        if (abilities.isEmpty()) return;
        Vec3 center = worldPosition.getCenter();
        LivingEntity target = null;
        double best = CAST_RADIUS * CAST_RADIUS;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(CAST_RADIUS), LivingEntity::isAlive)) {
            if (entity instanceof Player player && (player.isSpectator() || player.isCreative())) continue;
            if (AppraisalPassiveAbility.immuneTo(entity, data.sequence())) continue;
            double distance = entity.distanceToSqr(center);
            if (distance < best) {
                best = distance;
                target = entity;
            }
        }
        if (target == null) return;
        Ability ability = abilities.get(level.random.nextInt(abilities.size()));
        BeyonderNPCEntity caster = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, true, data.pathway(), data.sequence());
        caster.setPos(center.x, worldPosition.getY() + 1, center.z);
        caster.setShouldDrop(false);
        caster.setInvisible(true);
        caster.setSilent(true);
        level.addFreshEntity(caster);
        caster.setTarget(target);
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        AbilityUtil.setArtifactScaling(caster, data.pathway(), data.sequence());
        try {
            ability.useAbility(level, caster, false, false, false, false);
        } finally {
            caster.discard();
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, center.x, worldPosition.getY() + 1.1, center.z, 12, 0.3, 0.3, 0.3, 0.03);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        if (!artifact.isEmpty()) tag.put("artifact", artifact.save(registries));
        tag.putLong("next_pulse", nextPulse);
        tag.putLong("next_cast", nextCast);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        artifact = tag.contains("artifact") ? ItemStack.parseOptional(registries, tag.getCompound("artifact")) : ItemStack.EMPTY;
        nextPulse = tag.getLong("next_pulse");
        nextCast = tag.getLong("next_cast");
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ArtifactBlockEntity entity) {
        if (level instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
    }
}
