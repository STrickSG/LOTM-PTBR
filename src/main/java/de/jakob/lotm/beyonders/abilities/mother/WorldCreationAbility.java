package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.WorldCreationData;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.ReturnFromNatureEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class WorldCreationAbility extends Ability {
    private static final String RETURN_TAG = "lotm_world_creation_return";

    public WorldCreationAbility(String id) {
        super(id, 2);

        canBeCopied = false;
        canBeUsedByNPC = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeImitated = false;
        canBeUsedInArtifact = false;

        hasDynamicCooldown =  true;
        dynamicCooldown = new LinkedList<>(List.of(1, 2));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(32500f, 12500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 1000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }

        // Get or create pocket dimension location for this player
        WorldCreationData data = WorldCreationData.get(serverLevel.getServer());
        BlockPos pocketCenter = data.getOrCreatePocketLocation(player.getUUID());

        // Store the return location
        Vec3 returnPos = entity.position();
        ResourceKey<Level> returnDimension = level.dimension();

        // Get Space Level
        ResourceKey<Level> spaceDimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "nature"));
        ServerLevel spaceLevel = serverLevel.getServer().getLevel(spaceDimension);
        if (spaceLevel == null) {
            return;
        }

        if(spaceLevel == level) {
            leave(player, spaceLevel, pocketCenter);
            return;
        }

        if (data.isFirstVisit(player.getUUID())) {
            data.markVisited(player.getUUID());
        }

        CompoundTag back = new CompoundTag();
        back.putString("dim", returnDimension.location().toString());
        back.putDouble("x", returnPos.x);
        back.putDouble("y", returnPos.y);
        back.putDouble("z", returnPos.z);
        player.getPersistentData().put(RETURN_TAG, back);

        // Teleport player to center of pocket dimension
        player.teleportTo(spaceLevel,
                pocketCenter.getX() + 0.5,
                66,
                pocketCenter.getZ() + 0.5,
                player.getYRot(),
                player.getXRot());

        for (ReturnFromNatureEntity old : spaceLevel.getEntitiesOfClass(ReturnFromNatureEntity.class,
                new AABB(pocketCenter.getX() - 8, 40, pocketCenter.getZ() - 8, pocketCenter.getX() + 9, 100, pocketCenter.getZ() + 9))) {
            old.discard();
        }

        ReturnFromNatureEntity portalEntity = new ReturnFromNatureEntity(spaceLevel,
                new Vec3(pocketCenter.getX() + .5, 66, pocketCenter.getZ() + .5),
                returnPos,
                returnDimension);
        spaceLevel.addFreshEntity(portalEntity);
    }

    private static void leave(ServerPlayer player, ServerLevel spaceLevel, BlockPos pocketCenter) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN_TAG);
        ServerLevel target = null;
        if (back.contains("dim")) {
            ResourceLocation dim = ResourceLocation.tryParse(back.getString("dim"));
            if (dim != null) target = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        }
        if (target != null && target != spaceLevel) {
            player.getPersistentData().remove(RETURN_TAG);
            player.teleportTo(target, back.getDouble("x"), back.getDouble("y"), back.getDouble("z"), player.getYRot(), player.getXRot());
            player.fallDistance = 0;
            for (ReturnFromNatureEntity old : spaceLevel.getEntitiesOfClass(ReturnFromNatureEntity.class,
                    new AABB(pocketCenter.getX() - 8, 40, pocketCenter.getZ() - 8, pocketCenter.getX() + 9, 100, pocketCenter.getZ() + 9))) {
                old.discard();
            }
            return;
        }
        List<ReturnFromNatureEntity> portals = spaceLevel.getEntitiesOfClass(ReturnFromNatureEntity.class, player.getBoundingBox().inflate(200));
        if (!portals.isEmpty()) {
            portals.get(0).teleportPlayerBack(player);
            return;
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        player.teleportTo(overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, player.getYRot(), player.getXRot());
    }
}
