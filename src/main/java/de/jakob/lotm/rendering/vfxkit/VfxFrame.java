package de.jakob.lotm.rendering.vfxkit;

public final class VfxFrame {
   public float ox;
   public float oy;
   public float oz;
   public float ux = 1.0F;
   public float uy;
   public float uz;
   public float vx;
   public float vy;
   public float vz = 1.0F;
   public float wx;
   public float wy = 1.0F;
   public float wz;
   public float scale = 1.0F;

   public void p(float x, float y, float[] out) {
      out[0] = this.ox + this.ux * x + this.vx * y;
      out[1] = this.oy + this.uy * x + this.vy * y;
      out[2] = this.oz + this.uz * x + this.vz * y;
   }

   public void p3(float x, float y, float z, float[] out) {
      out[0] = this.ox + this.ux * x + this.wx * y + this.vx * z;
      out[1] = this.oy + this.uy * x + this.wy * y + this.vy * z;
      out[2] = this.oz + this.uz * x + this.wz * y + this.vz * z;
   }

   public VfxFrame copy() {
      VfxFrame f = new VfxFrame();
      f.ox = this.ox;
      f.oy = this.oy;
      f.oz = this.oz;
      f.ux = this.ux;
      f.uy = this.uy;
      f.uz = this.uz;
      f.vx = this.vx;
      f.vy = this.vy;
      f.vz = this.vz;
      f.wx = this.wx;
      f.wy = this.wy;
      f.wz = this.wz;
      f.scale = this.scale;
      return f;
   }

   void setU(float x, float y, float z) {
      this.ux = x;
      this.uy = y;
      this.uz = z;
   }

   void setV(float x, float y, float z) {
      this.vx = x;
      this.vy = y;
      this.vz = z;
   }

   void updateW() {
      this.wx = this.vy * this.uz - this.vz * this.uy;
      this.wy = this.vz * this.ux - this.vx * this.uz;
      this.wz = this.vx * this.uy - this.vy * this.ux;
      float l = (float)Math.sqrt(this.wx * this.wx + this.wy * this.wy + this.wz * this.wz);
      if (l > 1.0E-6F) {
         this.wx /= l;
         this.wy /= l;
         this.wz /= l;
      }
   }

   void rotate(float ax, float ay, float az, float degrees) {
      if (degrees != 0.0F) {
         float a = degrees * (float) (Math.PI / 180.0);
         float c = (float)Math.cos(a);
         float s = (float)Math.sin(a);
         float[] t = new float[3];
         rot(this.ux, this.uy, this.uz, ax, ay, az, c, s, t);
         this.ux = t[0];
         this.uy = t[1];
         this.uz = t[2];
         rot(this.vx, this.vy, this.vz, ax, ay, az, c, s, t);
         this.vx = t[0];
         this.vy = t[1];
         this.vz = t[2];
         rot(this.wx, this.wy, this.wz, ax, ay, az, c, s, t);
         this.wx = t[0];
         this.wy = t[1];
         this.wz = t[2];
      }
   }

   private static void rot(float x, float y, float z, float ax, float ay, float az, float c, float s, float[] out) {
      float dot = ax * x + ay * y + az * z;
      float cx = ay * z - az * y;
      float cy = az * x - ax * z;
      float cz = ax * y - ay * x;
      out[0] = x * c + cx * s + ax * dot * (1.0F - c);
      out[1] = y * c + cy * s + ay * dot * (1.0F - c);
      out[2] = z * c + cz * s + az * dot * (1.0F - c);
   }

   public void mirror() {
      this.ux = -this.ux;
      this.uy = -this.uy;
      this.uz = -this.uz;
   }

   void mulAxes(float k) {
      this.ux *= k;
      this.uy *= k;
      this.uz *= k;
      this.vx *= k;
      this.vy *= k;
      this.vz *= k;
      this.wx *= k;
      this.wy *= k;
      this.wz *= k;
      this.scale = k;
   }
}
