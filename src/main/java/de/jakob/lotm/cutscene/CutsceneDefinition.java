package de.jakob.lotm.cutscene;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

public record CutsceneDefinition(
   int duration,
   int effect,
   boolean follow,
   CutsceneDefinition.Audience audience,
   double radius,
   boolean skippable,
   boolean invulnerable,
   boolean hideHud,
   boolean letterbox,
   int fadeIn,
   int fadeOut,
   boolean turnWithYaw,
   boolean lookAt,
   boolean smooth,
   List<CutsceneDefinition.Key> keys,
   List<CutsceneDefinition.Caption> captions,
   List<CutsceneDefinition.Command> commands
) {
   public static final double MAX_RADIUS = 512.0;

   public CutsceneDefinition(
      int duration,
      int effect,
      boolean follow,
      CutsceneDefinition.Audience audience,
      double radius,
      boolean skippable,
      boolean invulnerable,
      boolean hideHud,
      boolean letterbox,
      int fadeIn,
      int fadeOut,
      boolean turnWithYaw,
      boolean lookAt,
      boolean smooth,
      List<CutsceneDefinition.Key> keys,
      List<CutsceneDefinition.Caption> captions,
      List<CutsceneDefinition.Command> commands
   ) {
      duration = Math.max(1, duration);
      radius = Mth.clamp(radius, 1.0, 512.0);
      fadeIn = Math.max(0, fadeIn);
      fadeOut = Math.max(0, fadeOut);
      keys = List.copyOf(keys);
      captions = List.copyOf(captions);
      List<CutsceneDefinition.Command> sorted = new ArrayList<>(commands);
      sorted.sort(Comparator.comparingInt(CutsceneDefinition.Command::t));
      commands = List.copyOf(sorted);
      this.duration = duration;
      this.effect = effect;
      this.follow = follow;
      this.audience = audience;
      this.radius = radius;
      this.skippable = skippable;
      this.invulnerable = invulnerable;
      this.hideHud = hideHud;
      this.letterbox = letterbox;
      this.fadeIn = fadeIn;
      this.fadeOut = fadeOut;
      this.turnWithYaw = turnWithYaw;
      this.lookAt = lookAt;
      this.smooth = smooth;
      this.keys = keys;
      this.captions = captions;
      this.commands = commands;
   }

   public static CutsceneDefinition fromJson(JsonObject o) {
      List<CutsceneDefinition.Key> keys = new ArrayList<>();

      for (JsonElement el : GsonHelper.getAsJsonArray(o, "keys", new JsonArray())) {
         JsonObject k = el.getAsJsonObject();
         keys.add(
            new CutsceneDefinition.Key(
               d(k, "t", 0.0),
               d(k, "x", 0.0),
               d(k, "y", 0.0),
               d(k, "z", 0.0),
               d(k, "yaw", 0.0),
               d(k, "pitch", 0.0),
               d(k, "roll", 0.0),
               d(k, "fov", 70.0),
               d(k, "tx", 0.0),
               d(k, "ty", 0.0),
               d(k, "tz", 0.0),
               CutsceneDefinition.Ease.of(GsonHelper.getAsString(k, "ease", "linear"))
            )
         );
      }

      List<CutsceneDefinition.Caption> captions = new ArrayList<>();

      for (JsonElement el : GsonHelper.getAsJsonArray(o, "captions", new JsonArray())) {
         JsonObject c = el.getAsJsonObject();
         captions.add(
            new CutsceneDefinition.Caption(GsonHelper.getAsInt(c, "t", 0), GsonHelper.getAsInt(c, "length", 40), GsonHelper.getAsString(c, "text", ""))
         );
      }

      List<CutsceneDefinition.Command> commands = new ArrayList<>();

      for (JsonElement el : GsonHelper.getAsJsonArray(o, "commands", new JsonArray())) {
         JsonObject c = el.getAsJsonObject();
         String cmd = GsonHelper.getAsString(c, "command", "").trim();
         if (!cmd.isEmpty()) {
            commands.add(
               new CutsceneDefinition.Command(GsonHelper.getAsInt(c, "t", 0), cmd, CutsceneDefinition.As.of(GsonHelper.getAsString(c, "as", "server")))
            );
         }
      }

      return new CutsceneDefinition(
         GsonHelper.getAsInt(o, "duration", 100),
         GsonHelper.getAsInt(o, "effect", -1),
         GsonHelper.getAsBoolean(o, "follow", false),
         CutsceneDefinition.Audience.of(GsonHelper.getAsString(o, "audience", "subject")),
         d(o, "radius", 64.0),
         GsonHelper.getAsBoolean(o, "skippable", true),
         GsonHelper.getAsBoolean(o, "invulnerable", true),
         GsonHelper.getAsBoolean(o, "hide_hud", true),
         GsonHelper.getAsBoolean(o, "letterbox", true),
         GsonHelper.getAsInt(o, "fade_in", 0),
         GsonHelper.getAsInt(o, "fade_out", 0),
         GsonHelper.getAsBoolean(o, "turn_with_yaw", true),
         GsonHelper.getAsBoolean(o, "look_at", false),
         GsonHelper.getAsBoolean(o, "smooth", true),
         keys,
         captions,
         commands
      );
   }

   private static double d(JsonObject o, String key, double def) {
      return o.has(key) ? GsonHelper.getAsDouble(o, key) : def;
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.duration);
      buf.writeVarInt(this.effect + 1);
      buf.writeBoolean(this.follow);
      buf.writeEnum(this.audience);
      buf.writeDouble(this.radius);
      buf.writeBoolean(this.skippable);
      buf.writeBoolean(this.invulnerable);
      buf.writeBoolean(this.hideHud);
      buf.writeBoolean(this.letterbox);
      buf.writeVarInt(this.fadeIn);
      buf.writeVarInt(this.fadeOut);
      buf.writeBoolean(this.turnWithYaw);
      buf.writeBoolean(this.lookAt);
      buf.writeBoolean(this.smooth);
      buf.writeVarInt(this.keys.size());

      for (CutsceneDefinition.Key k : this.keys) {
         buf.writeDouble(k.t());
         buf.writeDouble(k.x());
         buf.writeDouble(k.y());
         buf.writeDouble(k.z());
         buf.writeDouble(k.yaw());
         buf.writeDouble(k.pitch());
         buf.writeDouble(k.roll());
         buf.writeDouble(k.fov());
         buf.writeDouble(k.tx());
         buf.writeDouble(k.ty());
         buf.writeDouble(k.tz());
         buf.writeEnum(k.ease());
      }

      buf.writeVarInt(this.captions.size());

      for (CutsceneDefinition.Caption c : this.captions) {
         buf.writeVarInt(c.t());
         buf.writeVarInt(c.length());
         buf.writeUtf(c.text(), 1024);
      }
   }

   public static CutsceneDefinition read(FriendlyByteBuf buf) {
      int duration = buf.readVarInt();
      int effect = buf.readVarInt() - 1;
      boolean follow = buf.readBoolean();
      CutsceneDefinition.Audience audience = (CutsceneDefinition.Audience)buf.readEnum(CutsceneDefinition.Audience.class);
      double radius = buf.readDouble();
      boolean skippable = buf.readBoolean();
      boolean invulnerable = buf.readBoolean();
      boolean hideHud = buf.readBoolean();
      boolean letterbox = buf.readBoolean();
      int fadeIn = buf.readVarInt();
      int fadeOut = buf.readVarInt();
      boolean turn = buf.readBoolean();
      boolean lookAt = buf.readBoolean();
      boolean smooth = buf.readBoolean();
      int nk = Math.min(buf.readVarInt(), 4096);
      List<CutsceneDefinition.Key> keys = new ArrayList<>(nk);

      for (int i = 0; i < nk; i++) {
         keys.add(
            new CutsceneDefinition.Key(
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               (CutsceneDefinition.Ease)buf.readEnum(CutsceneDefinition.Ease.class)
            )
         );
      }

      int nc = Math.min(buf.readVarInt(), 1024);
      List<CutsceneDefinition.Caption> captions = new ArrayList<>(nc);

      for (int i = 0; i < nc; i++) {
         captions.add(new CutsceneDefinition.Caption(buf.readVarInt(), buf.readVarInt(), buf.readUtf(1024)));
      }

      return new CutsceneDefinition(
         duration,
         effect,
         follow,
         audience,
         radius,
         skippable,
         invulnerable,
         hideHud,
         letterbox,
         fadeIn,
         fadeOut,
         turn,
         lookAt,
         smooth,
         keys,
         captions,
         List.of()
      );
   }

   public static enum As {
      SERVER,
      SUBJECT,
      VIEWERS;

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public static CutsceneDefinition.As of(String s) {
         for (CutsceneDefinition.As a : values()) {
            if (a.id().equalsIgnoreCase(s)) {
               return a;
            }
         }

         return SERVER;
      }
   }

   public static enum Audience {
      SUBJECT,
      RADIUS,
      DIMENSION;

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public static CutsceneDefinition.Audience of(String s) {
         for (CutsceneDefinition.Audience a : values()) {
            if (a.id().equalsIgnoreCase(s)) {
               return a;
            }
         }

         return SUBJECT;
      }
   }

   public record Caption(int t, int length, String text) {
   }

   public record Command(int t, String command, CutsceneDefinition.As as) {
   }

   public static enum Ease {
      LINEAR,
      SMOOTH,
      IN,
      OUT,
      CUT;

      public static CutsceneDefinition.Ease of(String s) {
         for (CutsceneDefinition.Ease e : values()) {
            if (e.name().equalsIgnoreCase(s)) {
               return e;
            }
         }

         return LINEAR;
      }
   }

   public record Key(
      double t, double x, double y, double z, double yaw, double pitch, double roll, double fov, double tx, double ty, double tz, CutsceneDefinition.Ease ease
   ) {
   }
}
