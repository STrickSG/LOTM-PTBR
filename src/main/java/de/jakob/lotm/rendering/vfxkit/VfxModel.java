package de.jakob.lotm.rendering.vfxkit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class VfxModel {
   public static final int MAX_TRIS = 65536;
   public static final int MAX_EDGES = 65536;
   public static final int MAX_VERTS = 65536;
   public static final VfxModel EMPTY = new VfxModel(new float[0], new float[0], new float[0], new float[0], new float[0], 0.0F, 0.0F);
   final float[] tp;
   final float[] tuv;
   final float[] tn;
   final float[] ep;
   final float[] vp;
   public final int tris;
   public final int edges;
   public final int verts;
   public final float top;
   public final float radius;
   boolean textured;

   private VfxModel(float[] tp, float[] tuv, float[] tn, float[] ep, float[] vp, float top, float radius) {
      this.tp = tp;
      this.tuv = tuv;
      this.tn = tn;
      this.ep = ep;
      this.vp = vp;
      this.tris = tp.length / 9;
      this.edges = ep.length / 6;
      this.verts = vp.length / 3;
      this.top = top;
      this.radius = radius;
   }

   public boolean textured() {
      return this.textured;
   }

   public static VfxModel parse(String text) {
      VfxModel.FloatList v = new VfxModel.FloatList();
      VfxModel.FloatList vt = new VfxModel.FloatList();
      VfxModel.FloatList vn = new VfxModel.FloatList();
      VfxModel.FloatList tp = new VfxModel.FloatList();
      VfxModel.FloatList tuv = new VfxModel.FloatList();
      VfxModel.FloatList tn = new VfxModel.FloatList();
      List<int[]> edgeList = new ArrayList<>();
      Set<Long> seen = new HashSet<>();
      int[] cv = new int[64];
      int[] ct = new int[64];
      int[] cn = new int[64];

      for (String raw : text.split("\n")) {
         String line = raw.trim();
         if (line.length() < 2 || line.charAt(0) == '#') {
            continue;
         }
         String[] tok = line.split("\\s+");
         switch (tok[0]) {
            case "v":
               if (tok.length >= 4 && v.size() / 3 < 65536) {
                  float x = num(tok[1]);
                  float y = num(tok[2]);
                  float z = num(tok[3]);
                  v.add(x);
                  v.add(y);
                  v.add(z);
               }
               break;
            case "vt":
               if (tok.length >= 3) {
                  vt.add(num(tok[1]));
                  vt.add(num(tok[2]));
               }
               break;
            case "vn":
               if (tok.length >= 4) {
                  vn.add(num(tok[1]));
                  vn.add(num(tok[2]));
                  vn.add(num(tok[3]));
               }
               break;
            case "f":
               int k = 0;
               int nv = v.size() / 3;
               int nt = vt.size() / 2;
               int nn = vn.size() / 3;
               boolean ok = true;

               for (int i = 1; i < tok.length && k < 64; i++) {
                  String[] parts = tok[i].split("/", -1);
                  int pi = index(parts[0], nv);
                  if (pi < 0) {
                     ok = false;
                     break;
                  }

                  cv[k] = pi;
                  ct[k] = parts.length > 1 ? index(parts[1], nt) : -1;
                  cn[k] = parts.length > 2 ? index(parts[2], nn) : -1;
                  k++;
               }

               if (!ok || k < 3) {
                  break;
               }
               for (int i = 0; i < k; i++) {
                  int a = cv[i];
                  int b = cv[(i + 1) % k];
                  if (a == b || edgeList.size() >= 65536) {
                     continue;
                  }
                  long key = Math.min(a, b) * 65536L + Math.max(a, b);
                  if (seen.add(key)) {
                     edgeList.add(new int[]{a, b});
                  }
               }

               for (int i = 1; i + 1 < k && tp.size() / 9 < 65536; i++) {
                  corner3(v, cv[0], tp);
                  corner3(v, cv[i], tp);
                  corner3(v, cv[i + 1], tp);
                  cornerUv(vt, ct[0], tuv);
                  cornerUv(vt, ct[i], tuv);
                  cornerUv(vt, ct[i + 1], tuv);
                  float[] fnrm = faceNormal(v, cv[0], cv[i], cv[i + 1]);
                  cornerNormal(vn, cn[0], fnrm, tn);
                  cornerNormal(vn, cn[i], fnrm, tn);
                  cornerNormal(vn, cn[i + 1], fnrm, tn);
               }
               break;
            default:
               break;
         }
      }

      if (tp.size() == 0) {
         return EMPTY;
      }
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      float maxZ = -Float.MAX_VALUE;

      for (int i = 0; i < v.size(); i += 3) {
         float x = v.get(i);
         float y = v.get(i + 1);
         float z = v.get(i + 2);
         minX = Math.min(minX, x);
         maxX = Math.max(maxX, x);
         minY = Math.min(minY, y);
         maxY = Math.max(maxY, y);
         minZ = Math.min(minZ, z);
         maxZ = Math.max(maxZ, z);
      }

      float cx = (minX + maxX) * 0.5F;
      float cz = (minZ + maxZ) * 0.5F;
      float ext = Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ));
      float s = ext > 0.0F ? 1.0F / ext : 1.0F;
      float[] p = tp.toArray();

      for (int i = 0; i < p.length; i += 3) {
         normalise(p, i, cx, minY, cz, s);
      }

      float[] vpos = v.toArray();

      for (int i = 0; i < vpos.length; i += 3) {
         normalise(vpos, i, cx, minY, cz, s);
      }

      float[] e = new float[edgeList.size() * 6];

      for (int i = 0; i < edgeList.size(); i++) {
         int[] ab = edgeList.get(i);
         System.arraycopy(vpos, ab[0] * 3, e, i * 6, 3);
         System.arraycopy(vpos, ab[1] * 3, e, i * 6 + 3, 3);
      }

      float top = (maxY - minY) * s;
      float half = top * 0.5F;
      float r = 0.0F;

      for (int i = 0; i < vpos.length; i += 3) {
         float dx = vpos[i];
         float dy = vpos[i + 1] - half;
         float dz = vpos[i + 2];
         r = Math.max(r, (float)Math.sqrt(dx * dx + dy * dy + dz * dz));
      }

      return new VfxModel(p, tuv.toArray(), tn.toArray(), e, vpos, top, r);
   }

   private static void normalise(float[] p, int i, float cx, float by, float cz, float s) {
      p[i] = (p[i] - cx) * s;
      p[i + 1] = (p[i + 1] - by) * s;
      p[i + 2] = (p[i + 2] - cz) * s;
   }

   private static float num(String s) {
      try {
         float f = Float.parseFloat(s);
         return Float.isFinite(f) ? f : 0.0F;
      } catch (NumberFormatException e) {
         return 0.0F;
      }
   }

   private static int index(String s, int count) {
      if (s.isEmpty()) {
         return -1;
      } else {
         int i;
         try {
            i = Integer.parseInt(s);
         } catch (NumberFormatException e) {
            return -1;
         }

         int r = i < 0 ? count + i : i - 1;
         return r >= 0 && r < count ? r : -1;
      }
   }

   private static void corner3(VfxModel.FloatList v, int i, VfxModel.FloatList out) {
      out.add(v.get(i * 3));
      out.add(v.get(i * 3 + 1));
      out.add(v.get(i * 3 + 2));
   }

   private static void cornerUv(VfxModel.FloatList vt, int i, VfxModel.FloatList out) {
      if (i < 0) {
         out.add(0.0F);
         out.add(0.0F);
      } else {
         out.add(vt.get(i * 2));
         out.add(1.0F - vt.get(i * 2 + 1));
      }
   }

   private static void cornerNormal(VfxModel.FloatList vn, int i, float[] face, VfxModel.FloatList out) {
      float x = face[0];
      float y = face[1];
      float z = face[2];
      if (i >= 0) {
         float nx = vn.get(i * 3);
         float ny = vn.get(i * 3 + 1);
         float nz = vn.get(i * 3 + 2);
         float l = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         if (l > 1.0E-6F) {
            x = nx / l;
            y = ny / l;
            z = nz / l;
         }
      }

      out.add(x);
      out.add(y);
      out.add(z);
   }

   private static float[] faceNormal(VfxModel.FloatList v, int a, int b, int c) {
      float ax = v.get(a * 3);
      float ay = v.get(a * 3 + 1);
      float az = v.get(a * 3 + 2);
      float e1x = v.get(b * 3) - ax;
      float e1y = v.get(b * 3 + 1) - ay;
      float e1z = v.get(b * 3 + 2) - az;
      float e2x = v.get(c * 3) - ax;
      float e2y = v.get(c * 3 + 1) - ay;
      float e2z = v.get(c * 3 + 2) - az;
      float nx = e1y * e2z - e1z * e2y;
      float ny = e1z * e2x - e1x * e2z;
      float nz = e1x * e2y - e1y * e2x;
      float l = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      return l > 1.0E-12F ? new float[]{nx / l, ny / l, nz / l} : new float[]{0.0F, 1.0F, 0.0F};
   }

   private static final class FloatList {
      private float[] a = new float[256];
      private int n;

      void add(float f) {
         if (this.n == this.a.length) {
            this.a = Arrays.copyOf(this.a, this.n * 2);
         }

         this.a[this.n++] = f;
      }

      float get(int i) {
         return this.a[i];
      }

      int size() {
         return this.n;
      }

      float[] toArray() {
         return Arrays.copyOf(this.a, this.n);
      }
   }
}
