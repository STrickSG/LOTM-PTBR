package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerPlayer;

public final class ArtPresets {
   private ArtPresets() {
   }

   public static List<MysticArt> pool() {
      MysticArt mirrorCurse = new MysticArt("Mirror Curse", ArtShape.TOUCH, ArtComponent.WITHER, ArtModifier.INCANTATION)
         .with("component", "damage", 4.0F)
         .with("component", "duration", 8.0F);
      mirrorCurse.setMaterial("mirror");
      return List.of(
         new MysticArt("Evans Freezing Ray", ArtShape.RAY, ArtComponent.FREEZE, ArtModifier.LINGERING)
            .with("shape", "range", 24.0F)
            .with("component", "magnitude", 2.0F)
            .with("component", "duration", 6.0F),
         new MysticArt("Vile Thoughts", ArtShape.PROJECTILE, ArtComponent.DAZE).with("component", "magnitude", 4.0F).with("component", "duration", 10.0F),
         mirrorCurse,
         new MysticArt("Gale Step", ArtShape.SELF, ArtComponent.GUST).with("component", "magnitude", 0.0F),
         new MysticArt("Dawn Blade", ArtShape.SELF, ArtComponent.CONJURE).with("component", "magnitude", 2.0F).with("component", "duration", 30.0F),
         new MysticArt("Holy Thaw", ArtShape.EMANATION, ArtComponent.CLEANSE).with("shape", "radius", 4.0F).with("component", "magnitude", 2.0F),
         new MysticArt("Fireball", ArtShape.PROJECTILE, ArtComponent.IGNITE, ArtModifier.LINGERING)
            .with("shape", "speed", 2.0F)
            .with("component", "damage", 6.0F)
            .with("component", "duration", 4.0F)
            .with("lingering", "radius", 3.0F)
            .with("lingering", "duration", 3.0F),
         new MysticArt("Fading", ArtShape.SELF, ArtComponent.SHROUD, ArtModifier.DELAY).with("component", "duration", 8.0F),
         new MysticArt("Arcane Volley", ArtShape.PROJECTILE, ArtComponent.ARCANE_DAMAGE, ArtModifier.SPLIT)
            .with("component", "damage", 5.0F)
            .with("split", "count", 2.0F),
         new MysticArt("Stonebreaker", ArtShape.RAY, ArtComponent.BREAK).with("component", "magnitude", 2.0F),
         new MysticArt("Repulsion", ArtShape.EMANATION, ArtComponent.FLING).with("shape", "radius", 4.0F).with("component", "magnitude", 4.0F),
         new MysticArt("Mending Touch", ArtShape.TOUCH, ArtComponent.MEND).with("component", "magnitude", 3.0F),
         new MysticArt("Aegis", ArtShape.SELF, ArtComponent.WARD).with("component", "magnitude", 2.0F).with("component", "duration", 20.0F),
         new MysticArt("Wall of Flames", ArtShape.WALL, ArtComponent.IGNITE).with("component", "damage", 3.0F).with("component", "duration", 3.0F),
         new MysticArt("Blink", ArtShape.SELF, ArtComponent.BLINK).with("component", "range", 10.0F),
         new MysticArt("Blinding Veil", ArtShape.CONE, ArtComponent.SHROUD).with("shape", "angle", 60.0F).with("component", "duration", 5.0F),
         new MysticArt("Lantern", ArtShape.SELF, ArtComponent.RADIANCE).with("component", "duration", 20.0F)
      );
   }

   public static List<MysticArt> prophet() {
      MysticArt wormbane = new MysticArt("Herabergen's Extermination of Worms", ArtShape.EMANATION, ArtComponent.WORMBANE, ArtModifier.INCANTATION)
         .with("shape", "radius", 10.0F)
         .with("component", "damage", 16.0F);
      wormbane.setMaterial("silver");
      MysticArt armor = new MysticArt("Stiano's Golden Armor", ArtShape.SELF, ArtComponent.WARD, ArtModifier.INCANTATION)
         .with("component", "magnitude", 5.0F)
         .with("component", "duration", 60.0F);
      armor.setMaterial("gold");
      return List.of(
         wormbane,
         armor,
         new MysticArt("Harps Rain of Sterility", ArtShape.EMANATION, ArtComponent.STERILITY, ArtModifier.LINGERING)
            .with("shape", "radius", 8.0F)
            .with("component", "duration", 20.0F)
            .with("lingering", "radius", 4.0F)
            .with("lingering", "duration", 5.0F)
      );
   }

   public static int grantProphet(ServerPlayer player, KnowledgeComponent codex) {
      List<MysticArt> arts = prophet();
      int limit = MysticArt.equipLimit(BeyonderData.getSequence(player));
      int equipped = (int)codex.getArts().stream().filter(MysticArt::isEquipped).count();

      for (MysticArt art : arts) {
         art.inscribe();
         art.setEquipped(equipped < limit);
         if (art.isEquipped()) {
            equipped++;
         }

         codex.getArts().add(art);
      }

      return arts.size();
   }

   public static int grant(ServerPlayer player, KnowledgeComponent codex) {
      List<MysticArt> pool = new ArrayList<>(pool());
      Collections.shuffle(pool, new Random(player.getRandom().nextLong()));
      int count = Math.min(pool.size(), 6 + player.getRandom().nextInt(8));
      int limit = MysticArt.equipLimit(BeyonderData.getSequence(player));
      int equipped = (int)codex.getArts().stream().filter(MysticArt::isEquipped).count();

      for (MysticArt art : pool.subList(0, count)) {
         art.inscribe();
         art.setEquipped(equipped < limit);
         if (art.isEquipped()) {
            equipped++;
         }

         codex.getArts().add(art);
      }

      return count;
   }
}
