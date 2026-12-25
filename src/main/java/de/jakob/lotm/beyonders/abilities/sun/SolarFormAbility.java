package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public abstract class SolarFormAbility extends ToggleAbility {

    private static final int BURN_BUDGET = 12000;
    private final HashMap<UUID, Vec3> anchors = new HashMap<>();

    protected SolarFormAbility(String id) {
        super(id, "light_strong", "light_weak", "purification", "drought");
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        autoClear = false;
        canBeShared = false;
        cannotBeStolen = true;
        interactionRadius = 50;
        canBeImitated = false;
    }

    protected abstract SolarRadiance.Tier tier();
    protected abstract SunCombat.State state();
    protected abstract double meltRadius();
    protected boolean setsDay() { return false; }
    protected String formName() { return "envoy"; }
    protected boolean ignitesDimension() { return false; }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            ClientHandler.changeToThirdPerson(entity);
            return;
        }
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformation.setTransformedAndSync(true, entity);
        transformation.setTransformationIndexAndSync(TransformationComponent.TransformationType.SOLAR_ENVOY, entity);
        transformation.setAdditionalDataAndSync(formName(), entity);
        FxHandler.playOnBody(serverLevel, "solar_form_ignite", entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3f, 0.7f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2f, 0.6f);
        anchors.put(entity.getUUID(), entity.position().add(0, 5, 0));
        SunCombat.set(entity, state(), true);
        if (setsDay() && !serverLevel.isDay()) serverLevel.setDayTime(serverLevel.getDayTime() - serverLevel.getDayTime() % 24000 + 24000 + 1000);
        hover(entity);
        burnTerrain(serverLevel, entity);
    }

    private static void hover(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.getAbilities().setFlyingSpeed(0.005f);
            player.onUpdateAbilities();
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            ClientHandler.changeToThirdPerson(entity);
            return;
        }
        if (!(entity instanceof ServerPlayer)) {
            entity.setDeltaMovement(0, 0, 0);
            entity.setNoGravity(true);
            Vec3 anchor = anchors.get(entity.getUUID());
            if (anchor != null) entity.teleportTo(anchor.x, anchor.y, anchor.z);
        } else {
            hover(entity);
        }

        if (entity.tickCount % SolarRadiance.PULSE_TICKS < tickRate) {
            int seq = AbilityUtil.getSeqWithArt(entity, this);
            SolarRadiance.pulse(serverLevel, entity, entity.getBoundingBox().getCenter(), tier(), seq, (float) multiplier(entity), true);
        }
        if (setsDay() && entity.tickCount % 100 < tickRate && !serverLevel.isDay()) {
            serverLevel.setDayTime(serverLevel.getDayTime() - serverLevel.getDayTime() % 24000 + 24000 + 1000);
        }
        if (ignitesDimension() && entity.tickCount % 40 < tickRate) SolarRadiance.igniteDimension(serverLevel, entity);

        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!transformation.isTransformed() || transformation.getTransformationIndex() != TransformationComponent.TransformationType.SOLAR_ENVOY.getIndex()) {
            cancel(serverLevel, entity);
            return;
        }
        if (entity.tickCount % 20 < tickRate) burnTerrain(serverLevel, entity);
    }

    private void burnTerrain(ServerLevel level, LivingEntity entity) {
        if (!BeyonderData.isGriefingEnabled(entity)) return;
        List<BlockPos> sphere = AbilityUtil.getBlocksInSphereRadius(level, entity.position(), meltRadius() * multiplier(entity), true, true, false);
        if (sphere.isEmpty()) return;
        if (sphere.size() > BURN_BUDGET) {
            BlockPos centre = entity.blockPosition();
            sphere.sort(Comparator.comparingDouble(p -> p.distSqr(centre)));
            sphere = sphere.subList(0, BURN_BUDGET);
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : sphere) {
            if (!level.getBlockState(pos).isAir()) level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        BlockState fire = Blocks.FIRE.defaultBlockState();
        for (BlockPos pos : sphere) {
            if (random.nextInt(3) == 0 && level.isEmptyBlock(pos) && fire.canSurvive(level, pos)) level.setBlock(pos, fire, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        SunCombat.set(entity, state(), false);
        if (level.isClientSide) {
            ClientHandler.changeToFirstPerson(entity);
            return;
        }
        entity.setNoGravity(false);
        anchors.remove(entity.getUUID());
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.SOLAR_ENVOY.getIndex()) {
            transformation.setTransformedAndSync(false, entity);
            transformation.setAdditionalDataAndSync("", entity);
        }
        if (level instanceof ServerLevel serverLevel && entity.isAlive()) {
            FxHandler.playOnBody(serverLevel, "solar_form_end", entity);
            level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.5f, 0.7f);
            level.playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.5f, 0.6f);
        }
        if (entity instanceof ServerPlayer player) {
            if (!player.isCreative() && !player.isSpectator()) player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.getAbilities().setFlyingSpeed(0.05f);
            player.onUpdateAbilities();
        }
        clearArtifactScaling(entity);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 30);
    }
}
