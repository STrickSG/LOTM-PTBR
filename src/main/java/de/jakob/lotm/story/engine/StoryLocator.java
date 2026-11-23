package de.jakob.lotm.story.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

final class StoryLocator {

    private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_story_locate", Comparator.comparingLong(ChunkPos::toLong));
    private static final int MAX_CANDIDATES = 16;
    private static final int TIMEOUT_TICKS = 20 * 120;

    private record Candidate(ChunkPos chunk, Holder<Structure> structure, double distance) {}

    private final ServerLevel level;
    private final List<Candidate> candidates;
    private int waited;
    private boolean released;

    private StoryLocator(ServerLevel level, List<Candidate> candidates) {
        this.level = level;
        this.candidates = candidates;
        for (Candidate c : candidates) level.getChunkSource().addRegionTicket(TICKET, c.chunk(), 0, c.chunk());
    }

    static @Nullable StoryLocator start(ServerLevel level, HolderSet<Structure> set, BlockPos origin, int maxDistance) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        long seed = state.getLevelSeed();
        List<Candidate> found = new ArrayList<>();
        for (Holder<Structure> holder : set) {
            for (StructurePlacement placement : state.getPlacementsForStructure(holder)) {
                if (!(placement instanceof RandomSpreadStructurePlacement spread)) return null;
                int spacing = spread.spacing();
                int cx0 = (origin.getX() - maxDistance) >> 4, cx1 = (origin.getX() + maxDistance) >> 4;
                int cz0 = (origin.getZ() - maxDistance) >> 4, cz1 = (origin.getZ() + maxDistance) >> 4;
                for (int rx = Math.floorDiv(cx0, spacing); rx <= Math.floorDiv(cx1, spacing); rx++) {
                    for (int rz = Math.floorDiv(cz0, spacing); rz <= Math.floorDiv(cz1, spacing); rz++) {
                        ChunkPos chunk = spread.getPotentialStructureChunk(seed, rx * spacing, rz * spacing);
                        double dx = chunk.getMiddleBlockX() - origin.getX(), dz = chunk.getMiddleBlockZ() - origin.getZ();
                        double distance = Math.sqrt(dx * dx + dz * dz);
                        if (distance > maxDistance) continue;
                        if (!placement.isStructureChunk(state, chunk.x, chunk.z)) continue;
                        if (!biomeAllows(level, holder, chunk)) continue;
                        found.add(new Candidate(chunk, holder, distance));
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(Candidate::distance));
        if (found.size() > MAX_CANDIDATES) found = new ArrayList<>(found.subList(0, MAX_CANDIDATES));
        return new StoryLocator(level, found);
    }

    private static boolean biomeAllows(ServerLevel level, Holder<Structure> structure, ChunkPos chunk) {
        HolderSet<Biome> biomes = structure.value().biomes();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState random = level.getChunkSource().randomState();
        int[][] spots = {{8, 8}, {0, 0}, {15, 0}, {0, 15}, {15, 15}};
        for (int[] o : spots) {
            int x = chunk.getMinBlockX() + o[0], z = chunk.getMinBlockZ() + o[1];
            int y = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random);
            Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z),
                    random.sampler());
            if (biomes.contains(biome)) return true;
        }
        return false;
    }

    int candidateCount() {
        return candidates.size();
    }

    @Nullable Optional<BoundingBox> poll() {
        boolean timedOut = ++waited > TIMEOUT_TICKS;
        for (Candidate c : candidates) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(c.chunk().x, c.chunk().z);
            if (chunk == null) {
                if (!timedOut) return null; // keep nearest-first order: wait for this one
                continue;
            }
            StructureStart start = chunk.getStartForStructure(c.structure().value());
            if (start != null && start.isValid()) return Optional.of(start.getBoundingBox());
        }
        return Optional.empty();
    }

    void release() {
        if (released) return;
        released = true;
        for (Candidate c : candidates) level.getChunkSource().removeRegionTicket(TICKET, c.chunk(), 0, c.chunk());
    }
}
