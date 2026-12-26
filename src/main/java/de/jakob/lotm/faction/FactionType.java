package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum FactionType implements StringRepresentable {
   ORTHODOX_CHURCH("orthodox_church"),
   SECRET_ORGANIZATION("secret_organization"),
   ANCIENT_FAMILY("ancient_family"),
   EVIL_SECT("evil_sect"),
   KINGDOM("kingdom");

   public static final Codec<FactionType> CODEC = StringRepresentable.fromEnum(FactionType::values);
   private final String name;

   private FactionType(String name) {
      this.name = name;
   }

   public String getSerializedName() {
      return this.name;
   }
}
