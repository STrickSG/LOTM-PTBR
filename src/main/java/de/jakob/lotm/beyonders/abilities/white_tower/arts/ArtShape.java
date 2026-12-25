package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import java.util.List;
import java.util.Locale;

public enum ArtShape {
   TOUCH(2.0F),
   SELF(1.0F),
   PROJECTILE(5.0F, ArtAttribute.of("speed", 0.5F, 3.0F, 1.0F, 0.25F, 1.0F), ArtAttribute.of("range", 8.0F, 48.0F, 24.0F, 4.0F, 1.0F)),
   RAY(6.0F, ArtAttribute.of("range", 8.0F, 48.0F, 16.0F, 4.0F, 1.5F)),
   EMANATION(8.0F, ArtAttribute.of("radius", 2.0F, 10.0F, 3.0F, 1.0F, 3.0F)),
   CONE(7.0F, ArtAttribute.of("range", 3.0F, 16.0F, 6.0F, 1.0F, 1.5F), ArtAttribute.of("angle", 20.0F, 120.0F, 45.0F, 5.0F, 0.5F)),
   WALL(
      10.0F,
      ArtAttribute.of("width", 2.0F, 12.0F, 5.0F, 1.0F, 1.0F),
      ArtAttribute.of("height", 1.0F, 6.0F, 3.0F, 1.0F, 1.0F),
      ArtAttribute.of("duration", 3.0F, 20.0F, 6.0F, 1.0F, 1.0F)
   );

   public final float base;
   public final List<ArtAttribute> attributes;

   private ArtShape(float base, ArtAttribute... attributes) {
      this.base = base;
      this.attributes = List.of(attributes);
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public String key() {
      return "gui.lotmcraft.grimoire.shape." + this.id();
   }

   public boolean area() {
      return this == EMANATION || this == CONE || this == WALL;
   }

   public static ArtShape byId(String id) {
      for (ArtShape shape : values()) {
         if (shape.id().equals(id)) {
            return shape;
         }
      }

      return null;
   }
}
