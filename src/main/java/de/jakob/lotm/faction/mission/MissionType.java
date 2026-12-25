package de.jakob.lotm.faction.mission;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

public enum MissionType implements StringRepresentable {
   HUNT("hunt"),
   RETRIEVE("retrieve"),
   DELIVER("deliver"),
   INVESTIGATE("investigate"),
   ERRAND("errand");

   public static final Codec<MissionType> CODEC = StringRepresentable.fromEnum(MissionType::values);
   private final String name;

   private MissionType(String name) {
      this.name = name;
   }

   public String getSerializedName() {
      return this.name;
   }

   public Component title() {
      return Component.translatable("faction.lotmcraft.mission.type." + this.name);
   }

   public boolean handIn() {
      return this == RETRIEVE || this == ERRAND;
   }
}
