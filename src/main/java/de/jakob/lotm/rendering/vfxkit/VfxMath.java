package de.jakob.lotm.rendering.vfxkit;

public final class VfxMath {
   public static final float PI = (float) Math.PI;
   public static final float TAU = (float) (Math.PI * 2);
   public static final float DEG = (float) (Math.PI / 180.0);

   private VfxMath() {
   }

   public static float sin(float x) {
      return (float)Math.sin(x);
   }

   public static float cos(float x) {
      return (float)Math.cos(x);
   }

   public static float tan(float x) {
      return (float)Math.tan(x);
   }

   public static float atan2(float y, float x) {
      return (float)Math.atan2(y, x);
   }

   public static float abs(float x) {
      return Math.abs(x);
   }

   public static float sign(float x) {
      return Math.signum(x);
   }

   public static float floor(float x) {
      return (float)Math.floor(x);
   }

   public static float ceil(float x) {
      return (float)Math.ceil(x);
   }

   public static float round(float x) {
      return (float)Math.floor(x + 0.5);
   }

   public static float fract(float x) {
      return x - (float)Math.floor(x);
   }

   public static float mod(float x, float m) {
      return m == 0.0F ? 0.0F : x - m * (float)Math.floor(x / m);
   }

   public static float min(float a, float b) {
      return Math.min(a, b);
   }

   public static float max(float a, float b) {
      return Math.max(a, b);
   }

   public static float clamp(float x, float lo, float hi) {
      return x < lo ? lo : Math.min(x, hi);
   }

   public static float saturate(float x) {
      return clamp(x, 0.0F, 1.0F);
   }

   public static float lerp(float a, float b, float k) {
      return a + (b - a) * k;
   }

   public static float mix(float a, float b, float k) {
      return lerp(a, b, k);
   }

   public static float pow(float x, float p) {
      return (float)Math.pow(x, p);
   }

   public static float sqrt(float x) {
      return x <= 0.0F ? 0.0F : (float)Math.sqrt(x);
   }

   public static float exp(float x) {
      return (float)Math.exp(x);
   }

   public static float rad(float degrees) {
      return degrees * (float) (Math.PI / 180.0);
   }

   public static float deg(float radians) {
      return radians / (float) (Math.PI / 180.0);
   }

   public static float step(float edge, float x) {
      return x < edge ? 0.0F : 1.0F;
   }

   public static float linear(float a, float b, float x) {
      if (a == b) {
         return x < a ? 0.0F : 1.0F;
      } else {
         return saturate((x - a) / (b - a));
      }
   }

   public static float smooth(float a, float b, float x) {
      float k = linear(a, b, x);
      return k * k * (3.0F - 2.0F * k);
   }

   public static float easeIn(float x) {
      x = saturate(x);
      return x * x * x;
   }

   public static float easeOut(float x) {
      x = 1.0F - saturate(x);
      return 1.0F - x * x * x;
   }

   public static float easeInOut(float x) {
      x = saturate(x);
      return x < 0.5F ? 4.0F * x * x * x : 1.0F - (float)Math.pow(-2.0F * x + 2.0F, 3.0) / 2.0F;
   }

   public static float easeOutBack(float x) {
      x = saturate(x) - 1.0F;
      return 1.0F + 2.70158F * x * x * x + 1.70158F * x * x;
   }

   public static float easeInBack(float x) {
      x = saturate(x);
      return 2.70158F * x * x * x - 1.70158F * x * x;
   }

   public static float easeOutElastic(float x) {
      x = saturate(x);
      return x != 0.0F && x != 1.0F ? (float)(Math.pow(2.0, -10.0F * x) * Math.sin((x * 10.0F - 0.75) * (Math.PI * 2.0 / 3.0)) + 1.0) : x;
   }

   public static float easeOutBounce(float x) {
      x = saturate(x);
      float n = 7.5625F;
      float d = 2.75F;
      if (x < 1.0F / d) {
         return n * x * x;
      } else if (x < 2.0F / d) {
         x -= 1.5F / d;
         return n * x * x + 0.75F;
      } else if (x < 2.5F / d) {
         x -= 2.25F / d;
         return n * x * x + 0.9375F;
      } else {
         x -= 2.625F / d;
         return n * x * x + 0.984375F;
      }
   }

   public static float square(float x) {
      return fract(x) < 0.5F ? 1.0F : 0.0F;
   }

   public static float remap(float x, float a, float b, float c, float d) {
      return a == b ? c : c + (d - c) * (x - a) / (b - a);
   }

   public static float fadeIO(float x, float len, float in, float out) {
      float a = in > 0.0F ? smooth(0.0F, in, x) : 1.0F;
      if (out > 0.0F && len > 0.0F) {
         a = Math.min(a, 1.0F - smooth(len - out, len, x));
      }

      return a;
   }

   public static float tri(float x) {
      float f = fract(x);
      return f < 0.5F ? f * 2.0F : 2.0F - f * 2.0F;
   }

   public static float pulse(float x) {
      return 0.5F + 0.5F * (float)Math.sin(x);
   }

   public static float keys(float x, float... kv) {
      return keyframes(x, true, kv);
   }

   public static float lkeys(float x, float... kv) {
      return keyframes(x, false, kv);
   }

   private static float keyframes(float x, boolean eased, float[] kv) {
      int n = kv.length / 2;
      if (n == 0) {
         return 0.0F;
      } else if (x <= kv[0]) {
         return kv[1];
      } else {
         for (int i = 1; i < n; i++) {
            float x1 = kv[i * 2];
            if (x <= x1) {
               float x0 = kv[i * 2 - 2];
               float k = x1 == x0 ? 1.0F : (x - x0) / (x1 - x0);
               if (eased) {
                  k = k * k * (3.0F - 2.0F * k);
               }

               return lerp(kv[i * 2 - 1], kv[i * 2 + 1], k);
            }
         }

         return kv[n * 2 - 1];
      }
   }

   public static float ihash(int a) {
      int h = a * -1640531535;
      h ^= h >>> 16;
      h *= -2048144789;
      h ^= h >>> 13;
      h *= -1028477387;
      h ^= h >>> 16;
      return (h >>> 8) * 5.9604645E-8F;
   }

   public static float hash(float x) {
      return ihash((int)Math.floor(x * 1013.0));
   }

   public static float hash2(float x, float y) {
      return ihash((int)Math.floor(x * 1013.0) * 73856093 ^ (int)Math.floor(y * 1013.0) * 19349663);
   }

   private static float lattice(int x, int y) {
      return ihash(x * 73856093 ^ y * 19349663);
   }

   public static float noise(float x) {
      int i = (int)Math.floor(x);
      float f = x - i;
      float u = f * f * (3.0F - 2.0F * f);
      return lerp(ihash(i), ihash(i + 1), u);
   }

   public static float noise2(float x, float y) {
      int i = (int)Math.floor(x);
      int j = (int)Math.floor(y);
      float fx = x - i;
      float fy = y - j;
      float ux = fx * fx * (3.0F - 2.0F * fx);
      float uy = fy * fy * (3.0F - 2.0F * fy);
      float a = lerp(lattice(i, j), lattice(i + 1, j), ux);
      float b = lerp(lattice(i, j + 1), lattice(i + 1, j + 1), ux);
      return lerp(a, b, uy);
   }

   public static float[] rgb(int hex) {
      return new float[]{(hex >> 16 & 0xFF) / 255.0F, (hex >> 8 & 0xFF) / 255.0F, (hex & 0xFF) / 255.0F};
   }

   public static int argb(float[] rgb, float alpha) {
      return argb(rgb[0], rgb[1], rgb[2], alpha);
   }

   public static int argb(float r, float g, float b, float a) {
      return channel(a) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
   }

   private static int channel(float v) {
      int c = (int)(v * 255.0F + 0.5F);
      return c < 0 ? 0 : Math.min(c, 255);
   }

   public static int lerpArgb(int a, int b, float k) {
      if (a == b || k <= 0.0F) {
         return a;
      } else if (k >= 1.0F) {
         return b;
      } else {
         int aa = a >>> 24;
         int ar = a >> 16 & 0xFF;
         int ag = a >> 8 & 0xFF;
         int ab = a & 0xFF;
         int ba = b >>> 24;
         int br = b >> 16 & 0xFF;
         int bg = b >> 8 & 0xFF;
         int bb = b & 0xFF;
         return (int)(aa + (ba - aa) * k + 0.5F) << 24
            | (int)(ar + (br - ar) * k + 0.5F) << 16
            | (int)(ag + (bg - ag) * k + 0.5F) << 8
            | (int)(ab + (bb - ab) * k + 0.5F);
      }
   }

   public static int fadeArgb(int c, float k) {
      int a = (int)((c >>> 24) * saturate(k) + 0.5F);
      return a << 24 | c & 16777215;
   }

   public static int argbMix(float[] a, float[] b, float k, float alpha) {
      k = saturate(k);
      return argb(a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, alpha);
   }

   public static int shadeArgb(int c, float k) {
      if (k < 0.0F) {
         k = 0.0F;
      }

      int r = (int)Math.min(255.0F, (c >> 16 & 0xFF) * k + 0.5F);
      int g = (int)Math.min(255.0F, (c >> 8 & 0xFF) * k + 0.5F);
      int b = (int)Math.min(255.0F, (c & 0xFF) * k + 0.5F);
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int lightenArgb(int c, float k) {
      int r = c >> 16 & 0xFF;
      int g = c >> 8 & 0xFF;
      int b = c & 0xFF;
      r = (int)(r + (255 - r) * k + 0.5F);
      g = (int)(g + (255 - g) * k + 0.5F);
      b = (int)(b + (255 - b) * k + 0.5F);
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
