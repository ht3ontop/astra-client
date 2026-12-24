package com.astra.studio.cosmetic;

final class Stuff {
   static final Stuff PLAIN = new Stuff(Stuff.Kind.PLAIN, -1, -1);
   final Stuff.Kind kind;
   final int a;
   final int b;
   double tuft;
   double size = 1.0;
   boolean glow;
   boolean dye;

   private Stuff(Stuff.Kind kind, int a, int b) {
      this.kind = kind;
      this.a = a;
      this.b = b;
   }

   static Stuff of(Stuff.Kind k, int a, int b) {
      return new Stuff(k, 0xFF000000 | a, 0xFF000000 | b);
   }

   private static Stuff tufted(Stuff.Kind k, int a, int b, double t) {
      Stuff s = of(k, a, b);
      s.tuft = t;
      return s;
   }

   static Stuff fur(int a, int b) {
      return tufted(Stuff.Kind.FUR, a, b, 0.62);
   }

   static Stuff fur(int a, int b, double tuft) {
      return tufted(Stuff.Kind.FUR, a, b, tuft);
   }

   static Stuff coat(int a, int b) {
      return tufted(Stuff.Kind.SHORT, a, b, 0.0);
   }

   static Stuff skin(int a, int b) {
      return of(Stuff.Kind.SKIN, a, b);
   }

   static Stuff gloss(int a, int b) {
      return of(Stuff.Kind.GLOSS, a, b);
   }

   static Stuff gloss(int a) {
      return of(Stuff.Kind.GLOSS, a, scale(a, 0.6));
   }

   static Stuff metal(int a, int b) {
      return of(Stuff.Kind.METAL, a, b);
   }

   Stuff dyed() {
      Stuff s = this.copy();
      s.dye = true;
      return s;
   }

   Stuff lit() {
      Stuff s = this.copy();
      s.glow = true;
      return s;
   }

   Stuff size(double v) {
      Stuff s = this.copy();
      s.size = v;
      return s;
   }

   Stuff copy() {
      Stuff s = new Stuff(this.kind, this.a, this.b);
      s.tuft = this.tuft;
      s.size = this.size;
      s.glow = this.glow;
      s.dye = this.dye;
      return s;
   }

   int color(Mold.Spot p, Integer target) {
      int c = this.paint(p);
      if (this.glow && c != 0) {
         c = tone(c, 0.84 + 0.2 * (0.5 - 0.5 * p.ny));
      }

      if (this.dye && target != null && c != 0) {
         c = dye(c, this.a, target);
      }

      return c;
   }

   private static double shine(Mold.Spot p, double sharp) {
      double d = p.nx * 0.3 - p.ny * 0.8 - p.nz * 0.52;
      return Math.pow(Math.max(0.0, d), sharp);
   }

   private static double rim(Mold.Spot p) {
      return Math.pow(Math.max(0.0, p.ny * 0.75 + Math.abs(p.nx) * 0.35), 2.5);
   }

   private int paint(Mold.Spot p) {
      double x = p.x / this.size;
      double y = p.y / this.size;
      double z = p.z / this.size;
      switch (this.kind) {
         case FUR: {
            double f = Mold.Noise.fur(p, 8.5 / this.size);
            double g = Mold.Noise.fur(p, 3.1 / this.size);
            double w = Mold.Noise.fbm(x * 0.7, y * 0.7, z * 0.7, 21);
            int c = mix(this.a, this.b, clamp(0.1 + 0.95 * (1.0 - g) * (1.0 - g) + 0.5 * (w - 0.5)));
            return tone(c, 0.8 + 0.34 * f + 0.16 * (g - 0.5));
         }
         case SHORT: {
            double f = Mold.Noise.fur(p, 11.0 / this.size);
            double g = Mold.Noise.fur(p, 4.5 / this.size);
            double w = Mold.Noise.fbm(x * 0.8, y * 0.8, z * 0.8, 23);
            int c = mix(this.a, this.b, clamp(0.05 + 0.7 * (1.0 - g) * (1.0 - g) + 0.5 * (w - 0.5)));
            return tone(c, 0.88 + 0.2 * f);
         }
         case SKIN: {
            double[] e = Mold.Noise.cells(x * 2.5, y * 3.6, z * 2.5, 31);
            double crease = 1.0 - Mold.Noise.smooth(0.0, 0.2, e[1]);
            double w = Mold.Noise.fbm(x * 0.9, y * 0.9, z * 0.9, 33);
            double g = Mold.Noise.at(x * 7.0, y * 7.0, z * 7.0, 35);
            int c = mix(this.a, this.b, clamp(0.3 * crease + 0.85 * (w - 0.4)));
            return tone(c, 0.92 + 0.14 * g + 0.1 * shine(p, 3.0));
         }
         case GLOSS: {
            double w = Mold.Noise.fbm(x * 0.8, y * 0.8, z * 0.8, 37);
            int c = mix(this.a, this.b, clamp(0.55 * (w - 0.35) + 0.35 * Math.max(0.0, p.ny)));
            c = mix(c, -1, 0.6 * shine(p, 26.0) + 0.14 * shine(p, 4.0));
            return mix(c, tone(this.a, 1.25), 0.25 * rim(p));
         }
         case SCALES: {
            double[] e = Mold.Noise.cells(x * 2.6, y * 2.6, z * 2.2, 45);
            double edge = 1.0 - Mold.Noise.smooth(0.02, 0.2, e[1]);
            double w = Mold.Noise.fbm(x * 0.7, y * 0.7, z * 0.7, 47);
            int c = mix(this.a, this.b, clamp(0.85 * edge + 0.8 * (w - 0.5) + 0.25 * (e[2] - 0.5)));
            c = tone(c, 0.9 + 0.22 * Mold.Noise.smooth(0.5, 0.0, e[0]));
            return mix(c, -1, 0.28 * shine(p, 9.0) * (1.0 - edge));
         }
         case FEATHER: {
            double d = p.x * p.fx + p.y * p.fy + p.z * p.fz;
            double sx = Math.abs(p.nx) > Math.abs(p.ny) ? p.z : p.x;
            double r = d * 1.45 / this.size;
            double row = Math.floor(r);
            double q = sx * 1.9 / this.size + 0.5 * ((int)row & 1) + 0.35 * (Mold.Noise.at(x, y, z, 49) - 0.5);
            double col = Math.floor(q);
            double u = q - col - 0.5;
            double v = r - row;
            double tip = 0.62 + 0.36 * Math.sqrt(Math.max(0.0, 1.0 - 4.0 * u * u));
            double id = Mold.Noise.hash((int)col, (int)row, 51);
            boolean in = v < tip;
            double barb = Mold.Noise.line((u * 1.6 + v * 0.5 * Math.signum(u)) * 13.0 + id * 40.0, 53);
            int c = mix(this.a, this.b, clamp(0.3 * id + (in ? 0.55 * Mold.Noise.smooth(0.35, 0.0, v) : 0.85)));
            c = tone(c, 0.88 + 0.16 * barb + (in ? 0.14 * Mold.Noise.smooth(tip - 0.25, tip, v) : 0.0));
            return in && Math.abs(u) < 0.035 ? tone(c, 1.12) : c;
         }
         case METAL: {
            double br = Mold.Noise.at(x * 1.2, y * 14.0, z * 1.2, 55);
            double w = Mold.Noise.fbm(x, y, z, 57);
            double sky = 0.5 - 0.5 * p.ny + 0.1 * (w - 0.5);
            double hor = Math.exp(-Math.pow((sky - 0.42) * 7.0, 2.0));
            int c = mix(this.b, this.a, clamp(0.15 + 1.05 * sky));
            c = mix(c, scale(this.b, 0.55), 0.55 * hor);
            c = tone(c, 0.95 + 0.09 * br);
            return mix(c, -1, 0.75 * shine(p, 22.0) + 0.22 * shine(p, 4.0));
         }
         case WOOD: {
            double g = Mold.Noise.fbm(x * 5.0, y * 0.55, z * 5.0, 61);
            double r = Math.hypot(x + 0.5 * g, z) * 2.4;
            double ring = r - Math.floor(r);
            int c = mix(this.a, this.b, clamp(0.55 * ring * ring + 0.7 * (g - 0.4)));
            return tone(c, 0.93 + 0.12 * Mold.Noise.at(x * 12.0, y * 1.4, z * 12.0, 63));
         }
         case STRAW: {
            double u = p.s * 2.6 / this.size;
            double v = p.t * 2.6 / this.size;
            int iu = (int)Math.floor(u);
            int iv = (int)Math.floor(v);
            boolean up = (iu + iv & 1) == 0;
            double f = up ? u - iu : v - iv;
            double bulge = 1.0 - Math.pow(Math.abs(f * 2.0 - 1.0), 2.2);
            double along = up ? v * 3.0 : u * 3.0;
            int c = mix(this.b, this.a, clamp(0.25 + 0.75 * bulge + 0.35 * (Mold.Noise.hash(iu, iv, 65) - 0.5)));
            return tone(c, 0.9 + 0.16 * Mold.Noise.line(along + iu * 7 + iv * 13, 67));
         }
         case FELT: {
            double w = Mold.Noise.fbm(x * 1.0, y * 1.0, z * 1.0, 69);
            double g = Mold.Noise.at(x * 10.0, y * 10.0, z * 10.0, 71);
            double h = Mold.Noise.at(x * 4.0, y * 4.0, z * 4.0, 72);
            return tone(mix(this.a, this.b, clamp(0.9 * (w - 0.38))), 0.9 + 0.13 * g + 0.07 * h);
         }
         case LEATHER: {
            double[] e = Mold.Noise.cells(x * 4.5, y * 4.5, z * 4.5, 75);
            double w = Mold.Noise.fbm(x * 0.8, y * 0.8, z * 0.8, 77);
            int c = mix(this.a, this.b, clamp(0.45 * (1.0 - Mold.Noise.smooth(0.0, 0.22, e[1])) + 1.1 * (w - 0.42)));
            return mix(c, -1, 0.16 * shine(p, 7.0));
         }
         case KNIT: {
            double u = p.s * 2.5 / this.size;
            double v = p.t * 2.9 / this.size;
            double fu = u - Math.floor(u) - 0.5;
            double k = v + Math.abs(fu) * 0.95;
            double f = k - Math.floor(k);
            double yarn = Math.sin(Math.PI * f);
            double side = Math.cos(fu * Math.PI * 2.0 + Math.PI) * 0.5 + 0.5;
            double hair = Mold.Noise.at(x * 12.0, y * 12.0, z * 12.0, 79);
            return tone(mix(this.b, this.a, clamp(0.1 + 0.65 * yarn + 0.35 * side)), 0.88 + 0.18 * hair);
         }
         case CLOTH: {
            double u = p.s * 9.0 / this.size;
            double v = p.t * 9.0 / this.size;
            double w = Mold.Noise.fbm(x * 0.9, y * 0.6, z * 0.9, 73);
            double th = 0.5 + 0.25 * Math.cos(u * Math.PI * 2.0) + 0.25 * Math.cos(v * Math.PI * 2.0);
            return tone(mix(this.a, this.b, clamp(1.1 * (w - 0.42))), 0.9 + 0.15 * th);
         }
         case STONE: {
            double w = Mold.Noise.fbm(x * 1.6, y * 1.6, z * 1.6, 81);
            double g = Mold.Noise.at(x * 9.0, y * 9.0, z * 9.0, 83);
            return tone(mix(this.a, this.b, clamp(1.5 * (w - 0.3))), 0.88 + 0.22 * g);
         }
         case SNOW: {
            double w = Mold.Noise.fbm(x * 1.5, y * 1.5, z * 1.5, 85);
            double g = Mold.Noise.hash((int)Math.floor(x * 14.0), (int)Math.floor(y * 14.0) * 57 + (int)Math.floor(z * 14.0), 87);
            int c = tone(mix(this.a, this.b, clamp(1.2 * (w - 0.35) + 0.45 * Math.max(0.0, p.ny))), 0.965 + 0.05 * Mold.Noise.at(x * 8.0, y * 8.0, z * 8.0, 89));
            return g > 0.985 ? -1 : c;
         }
         case GEM: {
            double f = 0.5 - 0.5 * p.ny;
            double w = Mold.Noise.fbm(x * 0.9 + p.nx * 2.0, y * 0.9, z * 0.9 + p.nz * 2.0, 91);
            int c = mix(this.b, this.a, clamp(0.1 + 0.55 * f + 0.65 * (w - 0.3)));
            double e = Math.min(Math.min(p.u - Math.floor(p.u), 1.0 - (p.u - Math.floor(p.u))), Math.min(p.v, 1.0 - p.v));
            c = mix(c, -1, 0.55 * (1.0 - Mold.Noise.smooth(0.0, 0.09, e)) + 0.65 * shine(p, 12.0));
            double line = Mold.Noise.line((x + y * 1.7 + z) * 1.6, 93);
            return line > 0.8 ? mix(c, -1, 0.35) : c;
         }
         case GLOW: {
            double w = Mold.Noise.fbm(x * 1.2, y * 1.2, z * 1.2, 95);
            return mix(this.a, this.b, clamp(1.3 * (w - 0.3)));
         }
         case SHELL: {
            double[] e = Mold.Noise.cells(x * 0.52 + 0.3, 0.3, z * 0.52 + 0.1, 97);
            double ring = Math.abs((1.0 - Math.min(1.0, e[1] * 1.3)) * 4.2 % 1.0 - 0.5) * 2.0;
            double edge = 1.0 - Mold.Noise.smooth(0.03, 0.13, e[1]);
            int c = mix(this.a, this.b, clamp(0.28 + 0.35 * ring - 0.5 * Mold.Noise.smooth(0.5, 0.05, e[0]) + 0.25 * (e[2] - 0.5)));
            c = mix(c, scale(this.b, 0.45), edge);
            c = tone(c, 0.92 + 0.15 * Mold.Noise.at(x * 6.0, y * 6.0, z * 6.0, 99));
            return mix(c, -1, 0.28 * shine(p, 9.0));
         }
         case CHITIN: {
            double w = Mold.Noise.fbm(x, y, z, 101);
            int c = mix(this.a, this.b, clamp(0.8 * (w - 0.3) + 0.4 * Math.max(0.0, p.ny)));
            return mix(c, -1, 0.5 * shine(p, 16.0) + 0.14 * shine(p, 3.0));
         }
         case JELLY: {
            double w = Mold.Noise.fbm(x * 1.1, y * 1.1, z * 1.1, 41);
            int c = mix(this.b, this.a, clamp(0.25 + 0.75 * w + 0.3 * rim(p)));
            double[] e = Mold.Noise.cells(x * 1.3, y * 1.3, z * 1.3, 43);
            if (e[2] > 0.72) {
               c = mix(c, tone(this.a, 1.45), 0.8 * (1.0 - Mold.Noise.smooth(0.06, 0.16, e[0])));
            }

            return mix(c, -1, 0.75 * shine(p, 30.0) + 0.16 * shine(p, 3.0));
         }
         case FOIL: {
            double[] e = Mold.Noise.cells(x * 3.2, y * 3.2, z * 3.2, 59);
            int c = mix(this.a, this.b, e[2]);
            return e[2] > 0.8 ? mix(c, -1, 0.75) : mix(c, -1, 0.35 * shine(p, 8.0));
         }
         case PLASTIC: {
            int c = mix(this.a, this.b, clamp(0.3 * (1.0 + p.ny)));
            c = mix(c, -1, 0.45 * shine(p, 18.0) + 0.1 * shine(p, 3.0));
            return tone(c, 0.985 + 0.03 * Mold.Noise.at(x * 9.0, y * 9.0, z * 9.0, 39));
         }
         case BAND: {
            double f = p.t * 1.6 / this.size;
            return f - Math.floor(f) < 0.5 ? this.a : this.b;
         }
         default:
            return this.a;
      }
   }

   static double clamp(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   static int rgb(double r, double g, double b) {
      return 0xFF000000 | (int)Math.max(0.0, Math.min(255.0, r)) << 16 | (int)Math.max(0.0, Math.min(255.0, g)) << 8 | (int)Math.max(0.0, Math.min(255.0, b));
   }

   static int scale(int c, double f) {
      return rgb((c >> 16 & 0xFF) * f, (c >> 8 & 0xFF) * f, (c & 0xFF) * f);
   }

   static int tone(int c, double f) {
      return f <= 1.0 ? scale(c, f) : mix(scale(c, 1.0 + (f - 1.0) * 0.6), -1, Math.min(1.0, (f - 1.0) * 0.35));
   }

   static int mix(int a, int b, double t) {
      t = clamp(t);
      return rgb(
         (a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t,
         (a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t,
         (a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t
      );
   }

   private static double lum(int c) {
      return 0.3 * (c >> 16 & 0xFF) + 0.59 * (c >> 8 & 0xFF) + 0.11 * (c & 0xFF);
   }

   static int dye(int c, int base, int target) {
      double f = (lum(c) + 8.0) / (lum(base) + 8.0);
      return f <= 1.0 ? scale(target, f) : mix(target, -1, Math.min(0.85, (f - 1.0) * 0.55));
   }

   static enum Kind {
      PLAIN,
      FUR,
      SHORT,
      SKIN,
      GLOSS,
      SCALES,
      FEATHER,
      METAL,
      WOOD,
      STRAW,
      FELT,
      LEATHER,
      KNIT,
      CLOTH,
      STONE,
      SNOW,
      GEM,
      GLOW,
      SHELL,
      CHITIN,
      JELLY,
      FOIL,
      PLASTIC,
      BAND;
   }
}
