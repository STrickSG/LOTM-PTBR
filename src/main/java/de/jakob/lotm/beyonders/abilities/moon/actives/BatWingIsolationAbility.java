package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.entity.goals.NPCAI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class BatWingIsolationAbility extends ToggleAbility {
   private static final double RADIUS = 14.0;
   private static final int REFRESH = 60;
   private static final Map<UUID, List<BlockPos>> WALLS = new ConcurrentHashMap<>();

   public BatWingIsolationAbility(String id) {
      super(id);
      this.canBeShared = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 14.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.BAT_DOME);
         MoonFields.add(server, entity, entity.position(), 14.0, MoonFields.Type.BAT_DOME, 60, false);
         raiseWall(server, entity);
         server.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 2.5F, 0.5F);
         server.playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 2.0F, 0.4F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.Field dome = MoonFields.owned(server, entity.getUUID(), MoonFields.Type.BAT_DOME);
         if (dome != null && !(entity.position().distanceTo(dome.center) > 13.0)) {
            dome.expires = server.getGameTime() + 60L;
         } else {
            this.cancel(server, entity);
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.BAT_DOME);
         lowerWall(server, entity.getUUID());
      }
   }

   private static void raiseWall(ServerLevel level, LivingEntity entity) {
      lowerWall(level, entity.getUUID());
      List<BlockPos> placed = new ArrayList<>();
      BlockPos c = entity.blockPosition();
      int r = (int)Math.ceil(14.0);
      double inner = 182.25;
      double outer = 210.25;

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               double d = dx * dx + dy * dy + dz * dz;
               if (!(d < inner) && !(d > outer)) {
                  BlockPos p = c.offset(dx, dy, dz);
                  BlockState state = level.getBlockState(p);
                  if ((state.isAir() || state.canBeReplaced()) && state.getFluidState().isEmpty()) {
                     level.setBlock(p, Blocks.BARRIER.defaultBlockState(), 2);
                     placed.add(p);
                  }
               }
            }
         }
      }

      WALLS.put(entity.getUUID(), placed);
   }

   private static void lowerWall(ServerLevel level, UUID owner) {
      List<BlockPos> placed = WALLS.remove(owner);
      if (placed != null) {
         for (BlockPos p : placed) {
            if (level.getBlockState(p).is(Blocks.BARRIER)) {
               level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.attack(entity, 10.0);
   }
}
