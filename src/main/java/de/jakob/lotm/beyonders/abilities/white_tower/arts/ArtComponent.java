package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import java.util.List;
import java.util.Locale;

public enum ArtComponent {
   ARCANE_DAMAGE(5.0F, ArtComponent.Target.HARMFUL, List.of(), ArtAttribute.of("damage", 2.0F, 30.0F, 6.0F, 1.0F, 1.0F)),
   BREAK(4.0F, ArtComponent.Target.BLOCK, List.of(), ArtAttribute.of("magnitude", 0.0F, 4.0F, 1.0F, 1.0F, 4.0F).lock()),
   FLING(3.0F, ArtComponent.Target.HARMFUL, List.of(), ArtAttribute.symmetric("magnitude", -6.0F, 6.0F, 2.0F, 1.0F, 1.0F)),
   IGNITE(
      6.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.FIRE),
      ArtAttribute.of("damage", 1.0F, 20.0F, 4.0F, 1.0F, 1.0F),
      ArtAttribute.of("duration", 1.0F, 15.0F, 4.0F, 1.0F, 0.5F)
   ),
   FREEZE(
      6.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.FROST),
      ArtAttribute.of("magnitude", 1.0F, 5.0F, 2.0F, 1.0F, 3.0F),
      ArtAttribute.of("duration", 1.0F, 15.0F, 5.0F, 1.0F, 0.5F)
   ),
   GUST(4.0F, ArtComponent.Target.HARMFUL, List.of(ArtPrinciple.WIND), ArtAttribute.of("magnitude", 0.0F, 2.0F, 0.0F, 1.0F, 3.0F).lock()),
   RADIANCE(
      6.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.LIGHT),
      ArtAttribute.of("damage", 1.0F, 20.0F, 4.0F, 1.0F, 1.0F),
      ArtAttribute.of("duration", 2.0F, 30.0F, 10.0F, 1.0F, 0.25F)
   ),
   SHROUD(5.0F, ArtComponent.Target.HARMFUL, List.of(ArtPrinciple.SHADOW), ArtAttribute.of("duration", 2.0F, 20.0F, 6.0F, 1.0F, 0.75F)),
   MEND(8.0F, ArtComponent.Target.HELPFUL, List.of(ArtPrinciple.HEALING), ArtAttribute.of("magnitude", 1.0F, 10.0F, 2.0F, 1.0F, 3.0F)),
   CLEANSE(6.0F, ArtComponent.Target.HELPFUL, List.of(ArtPrinciple.PURIFICATION), ArtAttribute.of("magnitude", 1.0F, 5.0F, 1.0F, 1.0F, 3.0F)),
   DAZE(
      7.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.MIND),
      ArtAttribute.of("magnitude", 1.0F, 8.0F, 2.0F, 1.0F, 2.0F),
      ArtAttribute.of("duration", 2.0F, 20.0F, 6.0F, 1.0F, 0.5F)
   ),
   WITHER(
      7.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.DECAY),
      ArtAttribute.of("damage", 1.0F, 16.0F, 3.0F, 1.0F, 1.0F),
      ArtAttribute.of("duration", 2.0F, 15.0F, 5.0F, 1.0F, 0.5F)
   ),
   WARD(
      7.0F,
      ArtComponent.Target.HELPFUL,
      List.of(ArtPrinciple.PROTECTION),
      ArtAttribute.of("magnitude", 1.0F, 5.0F, 1.0F, 1.0F, 4.0F),
      ArtAttribute.of("duration", 5.0F, 60.0F, 15.0F, 1.0F, 0.2F)
   ),
   BLINK(8.0F, ArtComponent.Target.HARMFUL, List.of(ArtPrinciple.SPACE), ArtAttribute.of("range", 4.0F, 24.0F, 8.0F, 1.0F, 1.0F)),
   CONJURE(
      8.0F,
      ArtComponent.Target.HELPFUL,
      List.of(ArtPrinciple.LIGHT, ArtPrinciple.STEEL),
      ArtAttribute.of("magnitude", 1.0F, 5.0F, 2.0F, 1.0F, 4.0F).lock(),
      ArtAttribute.of("duration", 10.0F, 120.0F, 30.0F, 5.0F, 0.2F)
   ),
   IMITATE(0.0F, ArtComponent.Target.SELF, List.of()),
   MISFORTUNE(
      9.0F,
      ArtComponent.Target.HARMFUL,
      List.of(ArtPrinciple.FATE),
      ArtAttribute.of("magnitude", 1.0F, 6.0F, 2.0F, 1.0F, 3.0F),
      ArtAttribute.of("duration", 3.0F, 20.0F, 8.0F, 1.0F, 0.5F)
   ),
   SEAL(14.0F, ArtComponent.Target.HARMFUL, List.of(ArtPrinciple.SEALING), ArtAttribute.of("duration", 1.0F, 3.0F, 1.0F, 1.0F, 6.0F)),
   WORMBANE(10.0F, ArtComponent.Target.HARMFUL, List.of(), ArtAttribute.of("damage", 4.0F, 40.0F, 12.0F, 1.0F, 0.5F)),
   STERILITY(9.0F, ArtComponent.Target.HARMFUL, List.of(), ArtAttribute.of("duration", 5.0F, 60.0F, 20.0F, 5.0F, 0.3F));

   public final float base;
   public final ArtComponent.Target target;
   public final List<ArtPrinciple> principles;
   public final List<ArtAttribute> attributes;

   private ArtComponent(float base, ArtComponent.Target target, List<ArtPrinciple> principles, ArtAttribute... attributes) {
      this.base = base;
      this.target = target;
      this.principles = principles;
      this.attributes = List.of(attributes);
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public String key() {
      return "gui.lotmcraft.grimoire.component." + this.id();
   }

   public int unlockSequence() {
      return switch (this) {
         case MISFORTUNE, SEAL -> 3;
         case WORMBANE, STERILITY -> 4;
         default -> 9;
      };
   }

   public boolean unique() {
      return this == WORMBANE || this == STERILITY;
   }

   public boolean fits(ArtShape shape) {
      return switch (this) {
         case ARCANE_DAMAGE, IGNITE, FREEZE, DAZE, WITHER, MISFORTUNE, SEAL, WORMBANE, STERILITY -> shape != ArtShape.SELF;
         case BREAK -> shape == ArtShape.TOUCH || shape == ArtShape.PROJECTILE || shape == ArtShape.RAY;
         default -> true;
         case IMITATE -> shape == ArtShape.SELF;
      };
   }

   public static ArtComponent byId(String id) {
      for (ArtComponent component : values()) {
         if (component.id().equals(id)) {
            return component;
         }
      }

      return null;
   }

   public static enum Target {
      HARMFUL,
      HELPFUL,
      BLOCK,
      SELF;
   }
}
