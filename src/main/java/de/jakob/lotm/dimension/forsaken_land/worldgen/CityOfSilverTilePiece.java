package de.jakob.lotm.dimension.forsaken_land.worldgen;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * One 48x48 tile of the City of Silver ({@code structure/city_of_silver/tile_X_Z}). The city always keeps the
 * Twin Towers on its north side, so tiles are never rotated.
 * <p>
 * The templates are placed with their stored block shapes (like jigsaw pieces): neighbour shape updates would break
 * ladders, vines, beds and banners whose neighbour lies in a chunk that has not been placed yet. Wall, fence and bar
 * connections are therefore baked into the templates.
 */
public class CityOfSilverTilePiece extends TemplateStructurePiece {

    public CityOfSilverTilePiece(StructureTemplateManager manager, int tileX, int tileZ, BlockPos pos) {
        super(ForsakenLandRegistries.CITY_OF_SILVER_TILE.get(), 0, manager, location(tileX, tileZ),
                location(tileX, tileZ).toString(), settings(), pos);
    }

    public CityOfSilverTilePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ForsakenLandRegistries.CITY_OF_SILVER_TILE.get(), tag, manager, location -> settings());
    }

    public static ResourceLocation location(int tileX, int tileZ) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "city_of_silver/tile_" + tileX + "_" + tileZ);
    }

    private static StructurePlaceSettings settings() {
        return new StructurePlaceSettings()
                .setRotation(Rotation.NONE)
                .setMirror(Mirror.NONE)
                .setLiquidSettings(LiquidSettings.APPLY_WATERLOGGING)
                .setKnownShape(true);
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
