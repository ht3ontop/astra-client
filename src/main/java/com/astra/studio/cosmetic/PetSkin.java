package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

final class PetSkin {
   static final int CELLS = 2;
   static final int SCALE = 8;

   private PetSkin() {
   }

   static boolean is(Cosmetics.Def def) {
      return def.slot() == Cosmetics.Slot.PET || PixelWear.IDS.contains(def.id());
   }

   static int[] paint(Cosmetics.Def def, Map<Cosmetics.Box, int[]> uv, int w, int h, Integer dyeTo, Integer belly) {
      int tw = w * 8;
      int th = h * 8;
      int[] out = new int[tw * th];
      boolean gold = PremiumPets.isGold(def.id());
      String id = PremiumPets.withoutGold(def.id());
      Cosmetics.Def look = gold ? Cosmetics.byId(id) : def;
      if (look == null || look.groups().size() != def.groups().size()) {
         look = def;
      }

      Map<String, Matrix4f> at = new HashMap<>();
      List<PetSkin.Solid> solids = new ArrayList<>();
      float top = Float.MAX_VALUE;
      float bottom = -Float.MAX_VALUE;

      for (Cosmetics.Group g : look.groups()) {
         Matrix4f m = new Matrix4f((Matrix4fc)(g.parent() == null ? new Matrix4f() : (Matrix4fc)at.getOrDefault(g.parent(), new Matrix4f())));
         if (!g.name().equals("pet")) {
            m.translate(g.px(), g.py(), g.pz()).rotateZYX(g.rz(), g.ry(), g.rx());
         }

         at.put(g.name(), m);
         if (!loose(g.name())) {
            for (Cosmetics.Box b : g.boxes()) {
               if (!(Math.min(b.w(), Math.min(b.h(), b.d())) < 0.28F)) {
                  Vector3f mid = m.transformPosition(new Vector3f(b.x() + b.w() / 2.0F, b.y() + b.h() / 2.0F, b.z() + b.d() / 2.0F));
                  float reach = (float)Math.sqrt(b.w() * b.w() + b.h() * b.h() + b.d() * b.d()) / 2.0F;
                  solids.add(new PetSkin.Solid(new Matrix4f(m).invert(), b.x(), b.y(), b.z(), b.x() + b.w(), b.y() + b.h(), b.z() + b.d(), mid, reach));
                  top = Math.min(top, mid.y - b.h() / 2.0F);
                  bottom = Math.max(bottom, mid.y + b.h() / 2.0F);
               }
            }
         }
      }

      float high = Math.max(1.0F, bottom - top);
      int seed = id.hashCode();

      for (int gi = 0; gi < def.groups().size(); gi++) {
         Cosmetics.Group g = def.groups().get(gi);
         Cosmetics.Group lg = look.groups().get(gi);

         for (int bi = 0; bi < g.boxes().size(); bi++) {
            int[] t = uv.get(g.boxes().get(bi));
            if (t != null) {
               box(out, tw, th, t, id, lg.name(), lg.boxes().get(bi), at.get(g.name()), solids, top, high, seed, dyeTo, belly, gold);
            }
         }
      }

      return out;
   }

   private static boolean loose(String g) {
      return g.matches("z[123]d?")
         || g.equals("flame")
         || g.equals("puddle")
         || g.equals("tongue")
         || g.equals("ftongue")
         || g.equals("jet")
         || g.startsWith("bub");
   }

   private static void box(
      int[] out,
      int tw,
      int th,
      int[] t,
      String id,
      String group,
      Cosmetics.Box b,
      Matrix4f m,
      List<PetSkin.Solid> solids,
      float top,
      float high,
      int seed,
      Integer dyeTo,
      Integer belly,
      boolean gold
   ) {
      float w = b.w();
      float h = b.h();
      float d = b.d();
      float u = t[0];
      float v = t[1];
      Vector3f mid = m.transformPosition(new Vector3f(b.x() + w / 2.0F, b.y() + h / 2.0F, b.z() + d / 2.0F));
      float reach = (float)Math.sqrt(w * w + h * h + d * d) / 2.0F + 1.3F;
      List<PetSkin.Solid> near = new ArrayList<>();

      for (PetSkin.Solid s : solids) {
         if (s.mid.distance(mid) < s.reach + reach) {
            near.add(s);
         }
      }

      PetSkin.Paint p = new PetSkin.Paint(out, tw, th, id, group, b, m, near, top, high, seed, dyeTo, belly, gold);
      p.face(u + d, v, w, d, 0, -1, 0);
      p.face(u + d + w, v, w, d, 0, 1, 0);
      p.face(u, v + d, d, h, -1, 0, 0);
      p.face(u + d, v + d, w, h, 0, 0, -1);
      p.face(u + d + w, v + d, d, h, 1, 0, 0);
      p.face(u + 2.0F * d + w, v + d, w, h, 0, 0, 1);
      int x0 = t[0] * 8;
      int y0 = t[1] * 8;
      int x1 = Math.min(tw, x0 + (int)Math.ceil(2.0F * (w + d)) * 8);
      int y1 = Math.min(th, y0 + (int)Math.ceil(h + d) * 8);
      int[] add = new int[(x1 - x0) * (y1 - y0)];

      for (int y = y0; y < y1; y++) {
         for (int x = x0; x < x1; x++) {
            if (out[y * tw + x] == 0) {
               for (int k = 1; k < 9 && add[(y - y0) * (x1 - x0) + x - x0] == 0; k++) {
                  int ox = x + k % 3 - 1;
                  int oy = y + (k / 3 == 2 ? -1 : k / 3);
                  if (ox >= x0 && ox < x1 && oy >= y0 && oy < y1) {
                     add[(y - y0) * (x1 - x0) + x - x0] = out[oy * tw + ox];
                  }
               }
            }
         }
      }

      for (int i = 0; i < add.length; i++) {
         if (add[i] != 0) {
            out[(y0 + i / (x1 - x0)) * tw + x0 + i % (x1 - x0)] = add[i];
         }
      }
   }

   private static float scale(PetSkin.Spot s, Vector3f n) {
      int a = Math.round((s.nx != 0 ? s.pz : s.px) * 2.0F);
      int b = Math.round((s.ny != 0 ? s.pz : s.py) * 2.0F);
      int row = Math.floorDiv(b, 2);
      int in = Math.floorMod(b, 2);
      int col = Math.floorMod(a + (row & 1) * 2, 4);
      return in == 1 && col < 3 ? (col == 1 ? 0.55F : 0.1F) : (col == 3 ? -0.75F : 0.0F);
   }

   private static float plume(PetSkin.Spot s) {
      int a = Math.round((s.nx != 0 ? s.pz : s.px) * 2.0F);
      int b = Math.round((s.ny != 0 ? s.pz : s.py) * 2.0F);
      int row = Math.floorDiv(b, 3);
      int in = Math.floorMod(b, 3);
      int col = Math.floorMod(a + (row & 1) * 2, 4);
      return in == 2 ? (col != 1 && col != 2 ? 0.2F : -0.95F) : (in == 0 ? 0.5F : 0.0F);
   }

   private static PetSkin.Kind kind(String id, Cosmetics.Mat m) {
      if (!m.glow()) {
         if (m != TailsAndPets.DARK_EYE && m != WalkingPets.EYE_GLINT) {
            PetSkin.Kind own = PetMarks.kind(id, m);
            if (own != null) {
               return own;
            } else {
               return switch (m.pattern()) {
                  case NOISE -> PetSkin.Kind.FUR;
                  case STITCH -> PetSkin.Kind.SCALES;
                  case FEATHER -> PetSkin.Kind.FEATHER;
                  case SHINE -> PetSkin.Kind.HARD;
                  default -> PetSkin.Kind.SKIN;
               };
            }
         } else {
            return PetSkin.Kind.FLAT;
         }
      } else {
         return m.pattern() == Cosmetics.Pattern.NOISE && m.base() == TailsAndPets.SNORE.base() ? PetSkin.Kind.FLAT : PetSkin.Kind.LIGHT;
      }
   }

   private static int tone(int c, int step, PetSkin.Kind k) {
      if (step != 0 && k != PetSkin.Kind.FLAT) {
         float[] hsb = Color.RGBtoHSB(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, null);
         float h = hsb[0];
         float s = hsb[1];
         float v = hsb[2];
         if (step < 0) {
            int i = -step;
            v *= 1.0F - 0.085F * i - 0.006F * i * i;
            s = s < 0.06F ? Math.min(1.0F, s + 0.018F * i) : Math.min(1.0F, s * (1.0F + 0.05F * i));
            if (s < 0.1F) {
               h = s == hsb[1] ? h : 0.62F;
            } else {
               h += (h < 0.17F ? -1 : (h > 0.72F ? 0 : 1)) * 0.006F * i;
            }
         } else {
            v = Math.min(1.0F, v * (1.0F + 0.065F * step) + 0.012F * step);
            s *= 1.0F - 0.055F * step;
            if (hsb[1] >= 0.1F && h < 0.14F) {
               h += 0.005F * step;
            }
         }

         return 0xFF000000 | Color.HSBtoRGB((h % 1.0F + 1.0F) % 1.0F, Math.max(0.0F, Math.min(1.0F, s)), Math.max(0.0F, v)) & 16777215;
      } else {
         return c;
      }
   }

   static float hash(int x, int y, int z, int seed) {
      int h = x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ seed * 1327217885;
      h ^= h >>> 13;
      h *= 1540483477;
      h ^= h >>> 15;
      return (h & 65535) / 65535.0F;
   }

   static float soft(float x, float y, float z, int seed) {
      int x0 = (int)Math.floor(x);
      int y0 = (int)Math.floor(y);
      int z0 = (int)Math.floor(z);
      float fx = ease(x - x0);
      float fy = ease(y - y0);
      float fz = ease(z - z0);
      float r = 0.0F;

      for (int i = 0; i < 8; i++) {
         int dx = i & 1;
         int dy = i >> 1 & 1;
         int dz = i >> 2;
         r += hash(x0 + dx, y0 + dy, z0 + dz, seed) * (dx == 1 ? fx : 1.0F - fx) * (dy == 1 ? fy : 1.0F - fy) * (dz == 1 ? fz : 1.0F - fz);
      }

      return r;
   }

   private static float ease(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   static enum Kind {
      FUR,
      SKIN,
      SCALES,
      FEATHER,
      HARD,
      LIGHT,
      FLAT;
   }

   private record Paint(
      int[] out,
      int tw,
      int th,
      String id,
      String group,
      Cosmetics.Box b,
      Matrix4f m,
      List<PetSkin.Solid> near,
      float top,
      float high,
      int seed,
      Integer dyeTo,
      Integer belly,
      boolean gold
   ) {
      void face(float u, float v, float fw, float fh, int nx, int ny, int nz) {
         int cols = Math.max(1, Math.round(fw * 2.0F));
         int rows = Math.max(1, Math.round(fh * 2.0F));
         Vector3f n = this.m.transformDirection(new Vector3f(nx, ny, nz));
         int[] cell = new int[cols * rows];

         for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
               float a = (c + 0.5F) / cols;
               float e = (r + 0.5F) / rows;
               float x;
               float y;
               float z;
               if (ny != 0) {
                  x = this.b.x() + a * this.b.w();
                  y = ny < 0 ? this.b.y() : this.b.y() + this.b.h();
                  z = this.b.z() + (1.0F - e) * this.b.d();
               } else {
                  y = this.b.y() + e * this.b.h();
                  x = nx < 0 ? this.b.x() : (nx > 0 ? this.b.x() + this.b.w() : (nz < 0 ? this.b.x() + a * this.b.w() : this.b.x() + (1.0F - a) * this.b.w()));
                  z = nz < 0 ? this.b.z() : (nz > 0 ? this.b.z() + this.b.d() : (nx < 0 ? this.b.z() + (1.0F - a) * this.b.d() : this.b.z() + a * this.b.d()));
               }

               cell[r * cols + c] = this.color(x, y, z, nx, ny, nz, n, c, r, cols, rows);
            }
         }

         int x0 = Math.round(u * 8.0F);
         int y0 = Math.round(v * 8.0F);
         int x1 = Math.max(x0 + 1, Math.round((u + fw) * 8.0F));
         int y1 = Math.max(y0 + 1, Math.round((v + fh) * 8.0F));

         for (int y = y0; y < y1 && y < this.th; y++) {
            for (int x = x0; x < x1 && x < this.tw; x++) {
               int c = Math.min(cols - 1, (x - x0) * cols / (x1 - x0));
               int r = Math.min(rows - 1, (y - y0) * rows / (y1 - y0));
               if (x >= 0 && y >= 0) {
                  this.out[y * this.tw + x] = cell[r * cols + c];
               }
            }
         }
      }

      private int color(float x, float y, float z, int nx, int ny, int nz, Vector3f n, int c, int r, int cols, int rows) {
         Cosmetics.Mat mat = this.b.mat();
         Vector3f p = this.m.transformPosition(new Vector3f(x, y, z));
         int ix = Math.round(p.x * 2.0F);
         int iy = Math.round(p.y * 2.0F);
         int iz = Math.round(p.z * 2.0F);
         float grain = PetSkin.hash(ix, iy, iz, this.seed);
         PetSkin.Spot s = new PetSkin.Spot(this.id, this.group, this.b, x, y, z, nx, ny, nz, p.x, p.y, p.z, (p.y - this.top) / this.high, grain, this.seed);
         PetSkin.Kind k = PetSkin.kind(this.id, mat);
         int col = PetMarks.color(s, mat);
         if (col == 0) {
            col = switch (mat.pattern()) {
               case NOISE, STITCH, FEATHER, SHINE -> mat.base();
               default -> Cosmetics.color(mat, c, r, cols, rows, this.seed);
            };
         }

         float l = 0.0F;
         if (k != PetSkin.Kind.FLAT) {
            boolean small = cols < 3 || rows < 3;
            l += -n.y * (n.y < 0.0F ? 0.75F : 1.3F) + (0.42F - s.down) * 0.9F + Math.abs(n.x) * -0.15F;
            float big = PetSkin.soft(p.x * 0.55F, p.y * (k == PetSkin.Kind.FUR ? 0.28F : 0.55F), p.z * 0.45F, this.seed) - 0.5F;
            switch (k) {
               case FUR:
                  l += big * 2.0F + (grain - 0.5F) * 1.15F;
                  break;
               case SKIN:
                  l += big * 1.3F + (grain > 0.9F ? -0.7F : 0.0F);
                  break;
               case SCALES:
                  l += big * 0.9F + PetSkin.scale(s, n);
                  break;
               case FEATHER:
                  l += big * 0.8F + PetSkin.plume(s);
                  break;
               case HARD:
                  l += Math.floorMod(c + r, 7) < 2 && !small ? 0.9F : 0.0F;
                  break;
               case LIGHT:
                  l = l * 0.4F + (Math.floorMod(c + r, 6) == 0 ? 1.0F : 0.0F);
            }

            if (!small && ny == 0 && k != PetSkin.Kind.LIGHT) {
               if (r == 0) {
                  l += 0.7F;
               } else if (r == rows - 1) {
                  l -= 0.7F;
               }
            }

            if (k != PetSkin.Kind.LIGHT) {
               l -= 2.6F * this.touch(p, n);
            }
         }

         int made = PetSkin.tone(col, Math.round(Math.max(-4.0F, Math.min(3.0F, l))), k);
         if (this.dyeTo != null && mat.dye()) {
            made = Cosmetics.dyePixel(made, mat.base(), this.dyeTo);
         } else if (this.belly != null && BigPets.belly(this.id, mat)) {
            made = Cosmetics.dyePixel(made, mat.base(), this.belly);
         }

         if (this.gold && !this.group.matches("z[123]d?") && Math.min(made >> 16 & 0xFF, Math.min(made >> 8 & 0xFF, made & 0xFF)) < 238) {
            made = PremiumPets.gold(made);
         }

         return made | 0xFF000000;
      }

      private float touch(Vector3f p, Vector3f n) {
         Vector3f a = Math.abs(n.y) > 0.8F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
         Vector3f t1 = new Vector3f(n).cross(a).normalize();
         Vector3f t2 = new Vector3f(n).cross(t1);
         float hit = 0.0F;

         for (int i = 0; i < 8; i++) {
            double w = i * Math.PI / 4.0;
            float ca = (float)Math.cos(w) * 0.75F;
            float sa = (float)Math.sin(w) * 0.75F;
            if (this.inside(p.x + n.x * 0.5F + t1.x * ca + t2.x * sa, p.y + n.y * 0.5F + t1.y * ca + t2.y * sa, p.z + n.z * 0.5F + t1.z * ca + t2.z * sa)) {
               hit++;
            }
         }

         return hit / 8.0F;
      }

      private boolean inside(float x, float y, float z) {
         Vector3f q = new Vector3f();

         for (PetSkin.Solid s : this.near) {
            s.inv.transformPosition(x, y, z, q);
            if (q.x > s.x0 && q.x < s.x1 && q.y > s.y0 && q.y < s.y1 && q.z > s.z0 && q.z < s.z1) {
               return true;
            }
         }

         return false;
      }
   }

   private record Solid(Matrix4f inv, float x0, float y0, float z0, float x1, float y1, float z1, Vector3f mid, float reach) {
   }

   record Spot(
      String id,
      String group,
      Cosmetics.Box box,
      float x,
      float y,
      float z,
      int nx,
      int ny,
      int nz,
      float px,
      float py,
      float pz,
      float down,
      float n,
      int seed
   ) {
      boolean top() {
         return this.ny < 0;
      }

      boolean front() {
         return this.nz < 0;
      }

      boolean side() {
         return this.nx != 0;
      }
   }
}
