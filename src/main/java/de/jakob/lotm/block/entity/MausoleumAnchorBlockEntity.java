package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.MausoleumState;
import de.jakob.lotm.block.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MausoleumAnchorBlockEntity extends BlockEntity {
   private UUID owner;
   private boolean unloading;

   public MausoleumAnchorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.MAUSOLEUM_ANCHOR_BE.get(), pos, state);
   }

   public void setOwner(UUID uuid) {
      this.owner = uuid;
      this.setChanged();
   }

   public void clearOwner() {
      this.owner = null;
      this.setChanged();
   }

   public boolean isBoundTo(ServerPlayer player) {
      return this.owner != null && this.owner.equals(player.getUUID());
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      if (this.owner != null) {
         tag.putUUID("owner", this.owner);
      }
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      this.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
   }

   public void onChunkUnloaded() {
      this.unloading = true;
      super.onChunkUnloaded();
   }

   public void setRemoved() {
      if (!this.unloading && this.level instanceof ServerLevel serverLevel && this.owner != null) {
         ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(this.owner);
         if (player != null) {
            MausoleumState.clear(player, this.worldPosition);
         }
      }

      super.setRemoved();
   }
}
