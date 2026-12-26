package de.jakob.lotm.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

public interface ForcedStructureStart {
   @Nullable
   StructureStart forcedStart(ServerLevel var1, BlockPos var2);
}
