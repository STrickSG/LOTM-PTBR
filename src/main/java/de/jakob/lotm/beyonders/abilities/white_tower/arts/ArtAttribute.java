package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import java.util.Locale;

public record ArtAttribute(String id, float min, float max, float def, float step, float stepComplexity, boolean symmetric, boolean locked) {
   public static ArtAttribute of(String id, float min, float max, float def, float step, float stepComplexity) {
      return new ArtAttribute(id, min, max, def, step, stepComplexity, false, false);
   }

   public static ArtAttribute symmetric(String id, float min, float max, float def, float step, float stepComplexity) {
      return new ArtAttribute(id, min, max, def, step, stepComplexity, true, false);
   }

   public ArtAttribute lock() {
      return new ArtAttribute(this.id, this.min, this.max, this.def, this.step, this.stepComplexity, this.symmetric, true);
   }

   public ArtAttribute raise(float limit) {
      float top = Math.max(this.max, this.min + (float)Math.floor((limit - this.min) / this.step + 0.001F) * this.step);
      return new ArtAttribute(this.id, this.symmetric ? -top : this.min, top, this.def, this.step, this.stepComplexity, this.symmetric, this.locked);
   }

   public String key() {
      return "gui.lotmcraft.grimoire.attribute." + this.id;
   }

   public float clamp(float value) {
      float clamped = Math.max(this.min, Math.min(this.max, value));
      return Math.max(this.min, Math.min(this.max, this.min + Math.round((clamped - this.min) / this.step) * this.step));
   }

   public boolean within(float value, float ceiling) {
      return this.symmetric ? Math.abs(value) <= Math.abs(ceiling) + 0.001F : value <= ceiling + 0.001F;
   }

   public float complexity(float value) {
      float steps = this.symmetric ? Math.abs(value) / this.step : (value - this.min) / this.step;
      return Math.max(0.0F, steps) * this.stepComplexity;
   }

   public String format(float value) {
      String number = this.step < 1.0F ? String.format(Locale.ROOT, "%.2f", value) : String.valueOf(Math.round(value));
      return number + this.unit();
   }

   public String unit() {
      String var1 = this.id;

      return switch (var1) {
         case "duration", "delay" -> "s";
         case "angle" -> "°";
         default -> "";
      };
   }
}
