package de.jakob.lotm.rendering.error;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.LuckySenseAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

public final class LuckySenseOreScanner {
    private static final int RESCAN_TICKS = 20;
    private static final List<Ore> ores = new ArrayList<>();
    private static long nextScan;

    public record Ore(BlockPos pos, int color) {
    }

    private LuckySenseOreScanner() {
    }

    public static boolean active(Minecraft mc) {
        if (mc.player == null || !mc.player.isShiftKeyDown()) return false;
        Ability ability = LOTMCraft.abilityHandler.getById("lucky_sense_ability");
        return ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(mc.player) && LuckySenseAbility.showing(mc.player);
    }

    public static int radius(Minecraft mc) {
        return LuckySenseAbility.oreRadius(mc.player);
    }

    public static List<Ore> ores(Minecraft mc, long now) {
        if (!active(mc)) {
            ores.clear();
            nextScan = 0;
            return ores;
        }
        if (now >= nextScan) {
            scan(mc, radius(mc));
            nextScan = now + RESCAN_TICKS;
        }
        return ores;
    }

    private static void scan(Minecraft mc, int radius) {
        ores.clear();
        BlockPos center = mc.player.blockPosition();
        int minX = center.getX() - radius, maxX = center.getX() + radius;
        int minY = Math.max(mc.level.getMinBuildHeight(), center.getY() - radius);
        int maxY = Math.min(mc.level.getMaxBuildHeight() - 1, center.getY() + radius);
        int minZ = center.getZ() - radius, maxZ = center.getZ() + radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int index = 0; index < sections.length; index++) {
                    LevelChunkSection section = sections[index];
                    if (section == null || section.hasOnlyAir()) continue;
                    int baseY = mc.level.getSectionYFromSectionIndex(index) << 4;
                    if (baseY + 15 < minY || baseY > maxY) continue;
                    if (!section.maybeHas(state -> state.is(Tags.Blocks.ORES))) continue;
                    for (int y = 0; y < 16; y++) {
                        int worldY = baseY + y;
                        if (worldY < minY || worldY > maxY) continue;
                        for (int x = 0; x < 16; x++) {
                            int worldX = (cx << 4) + x;
                            if (worldX < minX || worldX > maxX) continue;
                            for (int z = 0; z < 16; z++) {
                                int worldZ = (cz << 4) + z;
                                if (worldZ < minZ || worldZ > maxZ) continue;
                                BlockState state = section.getBlockState(x, y, z);
                                if (!state.is(Tags.Blocks.ORES)) continue;
                                cursor.set(worldX, worldY, worldZ);
                                if (cursor.distSqr(center) > (double) radius * radius) continue;
                                ores.add(new Ore(cursor.immutable(), state.getMapColor(mc.level, cursor).col));
                            }
                        }
                    }
                }
            }
        }
    }
}
