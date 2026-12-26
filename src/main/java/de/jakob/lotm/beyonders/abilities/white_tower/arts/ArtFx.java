package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayTintedPhotonEffectPacket;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class ArtFx {
   public static final String HIT = "mystic_art_hit";
   public static final String IGNITE = "mystic_art_ignite";
   public static final String FROST = "mystic_art_frost";
   public static final String MEND = "mystic_art_mend";
   public static final String GUST = "mystic_art_gust";
   public static final String RAY = "mystic_art_ray";
   public static final String CONE = "mystic_art_cone";
   public static final String EMANATION = "mystic_art_emanation";
   public static final String BLINK_OUT = "mystic_art_blink_out";
   public static final String BLINK_IN = "mystic_art_blink_in";
   public static final String DELAY = "mystic_art_delay";
   public static final String LINGERING = "mystic_art_lingering";
   public static final String WALL = "mystic_art_wall";
   public static final String CHAIN = "mystic_art_chain";
   public static final String SMITE = "mystic_art_smite";
   public static final String SMITE_MARK = "mystic_art_smite_mark";
   public static final String SIGIL = "mystic_art_sigil";
   public static final String SIGIL_TRIGGER = "mystic_art_sigil_trigger";
   public static final String CHANNEL = "mystic_art_channel";
   private static final double RANGE = 160.0;

   private ArtFx() {
   }

   public static void at(ArtCaster.Cast cast, String fx, Vec3 pos, double scale) {
      at(cast, fx, pos, new Vec3(scale, scale, scale), null);
   }

   public static void at(ArtCaster.Cast cast, String fx, Vec3 pos, Vec3 scale, Quaternionf rotation) {
      send(cast.level(), new PlayTintedPhotonEffectPacket(fx, -1, pos, scale, rotation, null, cast.art().getColor()), pos);
   }

   public static void beam(ArtCaster.Cast cast, String fx, Vec3 from, Vec3 to) {
      Vec3 path = to.subtract(from);
      double length = path.length();
      if (length >= 0.2) {
         at(cast, fx, from, new Vec3(1.0, length, 1.0), FxHandler.pointing(path));
      }
   }

   public static void body(ArtCaster.Cast cast, String fx, LivingEntity entity) {
      follow(cast.level(), cast.art(), fx, entity, entity.getBbHeight() * 0.5 - entity.getEyeHeight(), FxHandler.bodyScale(entity), null);
   }

   public static void caster(ArtCaster.Cast cast, String fx, Vec3 pos) {
      if (cast.caster() instanceof ServerPlayer player) {
         PacketHandler.sendToPlayer(player, new PlayTintedPhotonEffectPacket(fx, -1, pos, new Vec3(1.0, 1.0, 1.0), null, null, cast.art().getColor()));
      }
   }

   public static UUID loop(ArtCaster.Cast cast, String fx, Vec3 pos, double scale) {
      return loop(cast, fx, pos, new Vec3(scale, scale, scale), null);
   }

   public static UUID loop(ArtCaster.Cast cast, String fx, Vec3 pos, Vec3 scale, Quaternionf rotation) {
      UUID id = UUID.randomUUID();
      send(cast.level(), new PlayTintedPhotonEffectPacket(fx, -1, pos, scale, rotation, id, cast.art().getColor()), pos);
      return id;
   }

   public static void stop(ArtCaster.Cast cast, UUID id) {
      FxHandler.cancel(cast.level(), id);
   }

   public static UUID aura(ServerLevel level, MysticArt art, String fx, LivingEntity entity) {
      UUID id = UUID.randomUUID();
      follow(level, art, fx, entity, -entity.getEyeHeight(), 1.0, id);
      return id;
   }

   public static void stopAura(ServerLevel level, UUID id) {
      FxHandler.cancelOnEntity(level, id);
   }

   private static void follow(ServerLevel level, MysticArt art, String fx, LivingEntity entity, double yOffset, double scale, UUID id) {
      send(
         level,
         new PlayTintedPhotonEffectPacket(fx, entity.getId(), new Vec3(0.0, yOffset, 0.0), new Vec3(scale, scale, scale), null, id, art.getColor()),
         entity.position()
      );
   }

   private static void send(ServerLevel level, PlayTintedPhotonEffectPacket packet, Vec3 pos) {
      PacketHandler.sendToNearbyPlayers(packet, level, pos, 160.0);
   }
}
