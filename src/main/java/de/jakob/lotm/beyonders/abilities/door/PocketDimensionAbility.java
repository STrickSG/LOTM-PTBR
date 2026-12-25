package de.jakob.lotm.beyonders.abilities.door;

import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.PocketDimensionData;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ReturnPortalEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PocketDimensionAbility extends Ability {
    public PocketDimensionAbility(String id) {
        super(id, 2);

        canBeCopied = false;
        canBeUsedByNPC = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(100000f, 45000f, 25000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("door", 2));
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
        PocketDimensionData data = PocketDimensionData.get(serverLevel.getServer());

        // Store the return location
        Vec3 returnPos = entity.position();
        ResourceKey<Level> returnDimension = level.dimension();

        // Get Space Level
        ResourceKey<Level> spaceDimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "deep_space"));
        ServerLevel spaceLevel = serverLevel.getServer().getLevel(spaceDimension);
        if (spaceLevel == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.pocket_dimension.missing").withColor(0xFF7c4dff));
            return;
        }

        if(spaceLevel == level) {
            spaceLevel.getEntitiesOfClass(ReturnPortalEntity.class, player.getBoundingBox().inflate(48))
                    .stream()
                    .findFirst()
                    .ifPresent(portal -> portal.sendHome(player));
            return;
        }

        BlockPos pocketCenter = data.getOrCreatePocketLocation(player.getUUID(), spaceLevel);
        if (pocketCenter == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.pocket_dimension.no_space").withColor(0xFF7c4dff));
            return;
        }

        // Generate the hollow sphere
        int radius = 22;
        generateHollowSphere(spaceLevel, pocketCenter, radius, data.isFirstVisit(player.getUUID()));

        if (data.isFirstVisit(player.getUUID())) {
            data.markVisited(player.getUUID());
        }

        double feet = standY(pocketCenter, radius);

        // Teleport player to center of pocket dimension
        player.teleportTo(spaceLevel,
                pocketCenter.getX() + 0.5,
                feet,
                pocketCenter.getZ() + 0.5,
                Set.of(),
                player.getYRot(),
                player.getXRot());

        for (ReturnPortalEntity old : spaceLevel.getEntitiesOfClass(ReturnPortalEntity.class, new AABB(pocketCenter).inflate(radius))) old.discard();

        // Spawn return portal entity at center
        ReturnPortalEntity portalEntity = new ReturnPortalEntity(spaceLevel,
                new Vec3(pocketCenter.getX() + .5, feet, pocketCenter.getZ() + .5),
                returnPos,
                returnDimension);
        spaceLevel.addFreshEntity(portalEntity);
    }

    private static double standY(BlockPos center, int radius) {
        return center.getY() - radius + 14;
    }

    private void generateHollowSphere(ServerLevel level, BlockPos center, int radius, boolean isFirstVisit) {
        int minChunkX = (center.getX() - radius) >> 4;
        int maxChunkX = (center.getX() + radius) >> 4;
        int minChunkZ = (center.getZ() - radius) >> 4;
        int maxChunkZ = (center.getZ() + radius) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                level.getChunk(chunkX, chunkZ);
            }
        }

        int outer = radius * radius;
        int shell = (radius - 2) * (radius - 2);
        int hollow = (radius - 4) * (radius - 4);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int dist = x * x + y * y + z * z;
                    if (dist > outer) continue;
                    pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);

                    if (dist >= shell) {
                        if(!isFirstVisit && !level.getBlockState(pos).isAir())
                            continue;
                        level.setBlock(pos, ModBlocks.SOLID_VOID.get().defaultBlockState(), 2);
                    } else if (dist >= hollow) {
                        if(!isFirstVisit && !level.getBlockState(pos).is(ModBlocks.SOLID_VOID))
                            continue;
                        boolean lamp = x % 6 == 0 && y % 6 == 0 && z % 6 == 0;
                        level.setBlock(pos, (lamp ? Blocks.LIGHT : Blocks.AIR).defaultBlockState(), 2);
                    } else {
                        if(!isFirstVisit && !level.getBlockState(pos).is(Blocks.LIGHT))
                            continue;
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        if(!isFirstVisit) {
            return;
        }

        int floorHeight = 10;
        int sphereBottom = center.getY() - radius + 4; // +4 because we have 4 block thick walls

        for (int x = -radius + 4; x <= radius - 4; x++) {
            for (int z = -radius + 4; z <= radius - 4; z++) {
                BlockPos checkPos = center.offset(x, 0, z);
                if (checkPos.distSqr(center) <= (radius - 4) * (radius - 4)) {
                    for (int y = sphereBottom; y < sphereBottom + floorHeight; y++) {
                        BlockPos floorPos = new BlockPos(center.getX() + x, y, center.getZ() + z);
                        if(level.getBlockState(floorPos).is(ModBlocks.SOLID_VOID)) {
                            continue;
                        }
                        if (y == sphereBottom + floorHeight - 1) {
                            level.setBlock(floorPos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                        } else {
                            level.setBlock(floorPos, Blocks.DIRT.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }
}
