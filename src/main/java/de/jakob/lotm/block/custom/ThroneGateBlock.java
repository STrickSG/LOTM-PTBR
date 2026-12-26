package de.jakob.lotm.block.custom;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class ThroneGateBlock extends Block {
   public static final EnumProperty<ThroneGateBlock.Part> PART = EnumProperty.create("part", ThroneGateBlock.Part.class);

   public ThroneGateBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(PART, ThroneGateBlock.Part.PANEL));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{PART});
   }

   public static enum Part implements StringRepresentable {
      PANEL("panel"),
      FRAME("frame"),
      STUD("stud");

      private final String name;

      private Part(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
