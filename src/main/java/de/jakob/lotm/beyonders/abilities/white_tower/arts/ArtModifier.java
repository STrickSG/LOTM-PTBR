package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import java.util.List;
import java.util.Locale;

public enum ArtModifier {
   DELAY(2.0F, ArtAttribute.of("delay", 1.0F, 10.0F, 2.0F, 1.0F, 0.5F)),
   LINGERING(8.0F, ArtAttribute.of("radius", 1.0F, 6.0F, 2.0F, 1.0F, 2.0F), ArtAttribute.of("duration", 2.0F, 10.0F, 3.0F, 1.0F, 1.0F)),
   PIERCING(4.0F, ArtAttribute.of("pierce", 1.0F, 5.0F, 1.0F, 1.0F, 3.0F)),
   SPLIT(6.0F, ArtAttribute.of("count", 1.0F, 6.0F, 2.0F, 1.0F, 4.0F)),
   INCANTATION(5.0F),
   CHAIN(8.0F, ArtAttribute.of("radius", 2.0F, 8.0F, 4.0F, 1.0F, 1.0F), ArtAttribute.of("magnitude", 1.0F, 10.0F, 3.0F, 1.0F, 1.5F)),
   SMITE(6.0F, ArtAttribute.of("height", 3.0F, 15.0F, 6.0F, 1.0F, 0.5F)),
   SIGIL(5.0F, ArtAttribute.of("duration", 10.0F, 120.0F, 30.0F, 5.0F, 0.2F)),
   CHANNELED(8.0F, ArtAttribute.of("duration", 2.0F, 10.0F, 4.0F, 1.0F, 1.5F)),
   PRECISION(2.0F),
   DAMAGE(4.0F),
   DURATION(3.0F),
   MAGNITUDE(4.0F),
   LESSER_MAGNITUDE(2.0F),
   RADIUS(4.0F),
   RANGE(3.0F),
   SPEED(2.0F);

   public static final float RAISE = 1.5F;
   public final float base;
   public final List<ArtAttribute> attributes;

   private ArtModifier(float base, ArtAttribute... attributes) {
      this.base = base;
      this.attributes = List.of(attributes);
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public String key() {
      return "gui.lotmcraft.grimoire.modifier." + this.id();
   }

   public List<String> raises() {
      return switch (this) {
         case DAMAGE -> List.of("damage");
         case DURATION -> List.of("duration");
         case MAGNITUDE, LESSER_MAGNITUDE -> List.of("magnitude");
         case RADIUS -> List.of("radius", "width", "height");
         case RANGE -> List.of("range");
         case SPEED -> List.of("speed");
         default -> List.of();
      };
   }

   public boolean raises(ArtAttribute attribute) {
      return !attribute.locked() && this.raises().contains(attribute.id());
   }

   public float raise(ArtAttribute attribute, float max) {
      if (!this.raises(attribute)) {
         return max;
      } else {
         return this == LESSER_MAGNITUDE ? max + 1.0F : max * 1.5F;
      }
   }

   private boolean raisesAny(List<ArtAttribute> attributes) {
      for (ArtAttribute attribute : attributes) {
         if (this.raises(attribute)) {
            return true;
         }
      }

      return false;
   }

   private static boolean point(ArtShape shape) {
      return shape == ArtShape.TOUCH || shape == ArtShape.PROJECTILE || shape == ArtShape.RAY;
   }

   private static boolean living(ArtComponent component) {
      return component.target == ArtComponent.Target.HARMFUL || component.target == ArtComponent.Target.HELPFUL;
   }

   public boolean fits(ArtShape shape, ArtComponent component) {
      return switch (this) {
         case DELAY, INCANTATION -> true;
         case LINGERING -> (shape == ArtShape.EMANATION || shape == ArtShape.CONE || shape == ArtShape.PROJECTILE || shape == ArtShape.RAY)
            && component != ArtComponent.BREAK
            && component != ArtComponent.CONJURE
            && component != ArtComponent.IMITATE;
         case PIERCING -> (shape == ArtShape.PROJECTILE || shape == ArtShape.RAY) && component != ArtComponent.BREAK;
         case SPLIT -> shape == ArtShape.PROJECTILE;
         case CHAIN -> shape != ArtShape.SELF && living(component);
         case SMITE -> point(shape) && component != ArtComponent.BREAK;
         case SIGIL -> point(shape) && living(component);
         case CHANNELED -> shape != ArtShape.WALL
            && component != ArtComponent.BLINK
            && component != ArtComponent.CONJURE
            && component != ArtComponent.IMITATE
            && component != ArtComponent.SEAL
            && !component.unique();
         case PRECISION -> shape == ArtShape.WALL
            || component == ArtComponent.BREAK
            || component == ArtComponent.IGNITE
            || component == ArtComponent.FREEZE
            || component == ArtComponent.GUST;
         case DAMAGE, DURATION, MAGNITUDE, LESSER_MAGNITUDE, RADIUS, RANGE, SPEED -> this.raisesAny(shape.attributes) || this.raisesAny(component.attributes);
      };
   }

   public boolean fits(ArtShape shape, ArtComponent component, List<ArtModifier> modifiers) {
      if (this.fits(shape, component)) {
         return true;
      } else if (this.raises().isEmpty()) {
         return false;
      } else {
         for (ArtModifier modifier : modifiers) {
            if (modifier != this && modifier.fits(shape, component) && this.raisesAny(modifier.attributes)) {
               return true;
            }
         }

         return false;
      }
   }

   public static ArtModifier byId(String id) {
      for (ArtModifier modifier : values()) {
         if (modifier.id().equals(id)) {
            return modifier;
         }
      }

      return null;
   }
}
