package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.GlassScanJob;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.HighSpiritualityAbility;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class MirrorWorldTraversalAbility extends SelectableAbility {

    private static final int MIRROR_RANGE = 20;

    public MirrorWorldTraversalAbility(String id) {
        super(id, 3);
        canBeUsedWhileControlling = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 3, 5, 7, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f, 4000f, 2500f, 1000f, 500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("demoness", 4);
    }

    @Override
    protected float getSpiritualityCost() {
        return 500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_world_traversal.enter",
                "ability.lotmcraft.mirror_world_traversal.scan"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> stepThrough(serverLevel, entity);
            case 1 -> scan(serverLevel, entity);
        }
    }

    private void stepThrough(ServerLevel level, LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (MirrorWorld.isMirrorWorld(level)) {
            leave(level, entity, sequence);
            return;
        }
        BlockPos mirror = DemonessUtil.lookedAtMirror(entity, MIRROR_RANGE);
        if (mirror == null) mirror = DemonessUtil.nearestMirror(level, entity.position().add(0, 1, 0), MIRROR_RANGE);
        if (mirror == null && sequence > 3) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.no_glass");
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
            return;
        }
        HighSpiritualityAbility.mirrored(entity);
        if (HighSpiritualityAbility.blocksTeleport(entity)) return;
        MirrorRoom room = mirror != null ? MirrorWorld.roomForMirror(level, mirror) : MirrorWorld.virtualRoom(level, entity.blockPosition());
        MirrorWorld.enter(entity, room, mirror);
    }

    private void leave(ServerLevel level, LivingEntity entity, int sequence) {
        MirrorRoom room = MirrorWorld.roomAt(level.getServer(), entity.blockPosition());
        BlockPos gate = room == null ? null : MirrorWorld.gateNear(room, entity.position(), 6);
        if (room != null && gate != null) {
            MirrorWorld.exit(entity, room, gate);
            return;
        }
        if (sequence <= 3 && MirrorWorld.exitReflected(entity)) return;
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.no_gate");
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private void scan(ServerLevel level, LivingEntity entity) {
        if (!MirrorWorld.isMirrorWorld(level)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.not_in_mirror");
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
            return;
        }
        MirrorRoom near = MirrorWorld.roomAt(level.getServer(), entity.blockPosition());
        if (near == null) near = MirrorWorld.nearestRoom(level.getServer(), entity.blockPosition());
        if (near == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.no_mirrors_found");
            return;
        }
        ServerLevel real = level.getServer().getLevel(near.dimension);
        if (real == null) return;
        Vec3 center = near.contains(entity.blockPosition(), 6) ? Vec3.atCenterOf(near.toReal(entity.blockPosition())) : Vec3.atCenterOf(near.anchor);
        if (entity instanceof ServerPlayer player) {
            EffectManager.playEffect(EffectIds.RING_PULSE, entity.getX(), entity.getY() + 1, entity.getZ(), level, player, EffectParams.ofParams(0.5f, 0.1f, 0.7f));
        }
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.scanning");
        new GlassScanJob(real, center, 100, DemonessUtil::isMirrorBlock, found -> {
            if (found == null) {
                DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.no_mirrors_found");
                level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
                return;
            }
            MirrorRoom room = MirrorWorld.roomForMirror(real, found);
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.found", found.getX(), found.getY(), found.getZ(), room.origin.getX(), room.origin.getZ());
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }).start();
    }

    @Override
    public void onHold(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !MirrorWorld.isMirrorWorld(level)) return;
        MirrorRoom room = MirrorWorld.roomAt(serverLevel.getServer(), entity.blockPosition());
        if (room == null) return;
        BlockPos real = room.toReal(entity.blockPosition());
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_traversal.overworld_coordinates", real.getX(), real.getY(), real.getZ());
    }
}
