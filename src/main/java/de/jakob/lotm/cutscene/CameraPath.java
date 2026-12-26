package de.jakob.lotm.cutscene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CameraPath {
   private static final int X = 0;
   private static final int Y = 1;
   private static final int Z = 2;
   private static final int YAW = 3;
   private static final int PITCH = 4;
   private static final int ROLL = 5;
   private static final int FOV = 6;
   private static final int TX = 7;
   private static final int TY = 8;
   private static final int TZ = 9;
   private static final int N = 10;
   private final double[][] v;
   private final double[] t;
   private final CutsceneDefinition.Ease[] ease;
   private final boolean lookAt;
   private final boolean smooth;

   public CameraPath(CutsceneDefinition def) {
      this(def.keys(), def.lookAt(), def.smooth());
   }

   public CameraPath(List<CutsceneDefinition.Key> keys, boolean lookAt, boolean smooth) {
      this.lookAt = lookAt;
      this.smooth = smooth;
      List<CutsceneDefinition.Key> ks = new ArrayList<>(keys);
      ks.sort(Comparator.comparingDouble(CutsceneDefinition.Key::t));
      int n = ks.size();
      this.v = new double[n][10];
      this.t = new double[n];
      this.ease = new CutsceneDefinition.Ease[n];

      for (int i = 0; i < n; i++) {
         CutsceneDefinition.Key k = ks.get(i);
         this.t[i] = k.t();
         this.ease[i] = k.ease();
         double[] r = this.v[i];
         r[0] = k.x();
         r[1] = k.y();
         r[2] = k.z();
         r[3] = k.yaw();
         r[4] = k.pitch();
         r[5] = k.roll();
         r[6] = k.fov();
         r[7] = k.tx();
         r[8] = k.ty();
         r[9] = k.tz();
         if (i > 0) {
            while (r[3] - this.v[i - 1][3] > 180.0) {
               r[3] -= 360.0;
            }

            while (r[3] - this.v[i - 1][3] < -180.0) {
               r[3] += 360.0;
            }
         }
      }
   }

   public boolean isEmpty() {
      return this.t.length == 0;
   }

   public CameraPath.Shot sample(double time) {
      int n = this.t.length;
      if (n == 0) {
         return null;
      } else {
         double[] out = new double[10];
         if (n == 1 || time <= this.t[0]) {
            System.arraycopy(this.v[0], 0, out, 0, 10);
         } else if (time >= this.t[n - 1]) {
            System.arraycopy(this.v[n - 1], 0, out, 0, 10);
         } else {
            int i = 0;

            while (i < n - 2 && time >= this.t[i + 1]) {
               i++;
            }

            if (this.ease[i + 1] == CutsceneDefinition.Ease.CUT) {
               System.arraycopy(this.v[i], 0, out, 0, 10);
            } else {
               double u = ease(this.ease[i + 1], clamp((time - this.t[i]) / Math.max(1.0E-6, this.t[i + 1] - this.t[i]), 0.0, 1.0));
               double[] a = this.v[i];
               double[] b = this.v[i + 1];
               double[] p0 = i > 0 && this.ease[i] != CutsceneDefinition.Ease.CUT ? this.v[i - 1] : a;
               double[] p3 = i + 2 < n && this.ease[i + 2] != CutsceneDefinition.Ease.CUT ? this.v[i + 2] : b;

               for (int f = 0; f < 10; f++) {
                  out[f] = this.smooth ? spline(p0[f], a[f], b[f], p3[f], u) : a[f] + (b[f] - a[f]) * u;
               }
            }
         }

         if (this.lookAt) {
            double dx = out[7] - out[0];
            double dy = out[8] - out[1];
            double dz = out[9] - out[2];
            if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) >= 1.0E-9) {
               out[3] = Math.toDegrees(Math.atan2(-dx, dz));
               out[4] = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            }
         }

         return new CameraPath.Shot(out[0], out[1], out[2], out[3], clamp(out[4], -90.0, 90.0), out[5], clamp(out[6], 5.0, 170.0));
      }
   }

   public static CameraPath.Shot turn(CameraPath.Shot s, double yaw) {
      if (s != null && yaw != 0.0) {
         double c = Math.cos(Math.toRadians(yaw));
         double sn = Math.sin(Math.toRadians(yaw));
         return new CameraPath.Shot(s.x() * c - s.z() * sn, s.y(), s.x() * sn + s.z() * c, s.yaw() + yaw, s.pitch(), s.roll(), s.fov());
      } else {
         return s;
      }
   }

   private static double ease(CutsceneDefinition.Ease e, double u) {
      return switch (e) {
         case SMOOTH -> u * u * (3.0 - 2.0 * u);
         case IN -> u * u;
         case OUT -> 1.0 - (1.0 - u) * (1.0 - u);
         default -> u;
      };
   }

   private static double spline(double p0, double p1, double p2, double p3, double u) {
      double u2 = u * u;
      double u3 = u2 * u;
      return 0.5 * (2.0 * p1 + (-p0 + p2) * u + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * u2 + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * u3);
   }

   private static double clamp(double x, double lo, double hi) {
      return x < lo ? lo : Math.min(hi, x);
   }

   public record Shot(double x, double y, double z, double yaw, double pitch, double roll, double fov) {
   }
}
