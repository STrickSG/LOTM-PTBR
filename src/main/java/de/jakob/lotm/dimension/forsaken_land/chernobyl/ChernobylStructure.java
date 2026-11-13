package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class ChernobylStructure extends Structure {

    public static final MapCodec<ChernobylStructure> CODEC = simpleCodec(ChernobylStructure::new);

    public ChernobylStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!ChernobylSites.isFor(ctx.randomState())) return Optional.empty();
        ChernobylSites.Site site = ChernobylSites.siteAt(ctx.chunkPos());
        if (site == null) return Optional.empty();
        ChernobylLayout layout = ChernobylLayout.get();
        if (layout == null) return Optional.empty();
        BlockPos origin = new BlockPos(site.originX(), site.baseY(), site.originZ());
        return Optional.of(new GenerationStub(new BlockPos(site.centerX(), site.baseY(), site.centerZ()), builder -> {
            builder.addPiece(new ChernobylPiece(ctx.structureTemplateManager(), origin, site.rotation()));
            ChernobylRuins.add(builder, ctx, site, layout);
        }));
    }

    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext ctx) {
        return findGenerationPoint(ctx);
    }

    @Override
    public StructureType<?> type() {
        return ForsakenLandRegistries.CHERNOBYL_TYPE.get();
    }
}
