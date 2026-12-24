package com.astra.studio.cosmetic;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.DoubleBinaryOperator;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;

public final class OwnWings {
   public static final String ID = "vip_wings_own";
   private static final String REMOTE = "own_w_";
   private static final String PLAN = "[0-6]\\.[0-6]\\.[0-6](\\.[0-9a-f]{6}){3}";
   static final String START = "0.1.1.ff5fa2.5fc8ff.ffffff";
   public static final int SHAPES = 7;
   public static final int PATTERNS = 7;
   private static final Map<String, Cosmetics.Def> OTHERS = new HashMap<>();

   private OwnWings() {
   }

   public static boolean valid(String plan) {
      return plan != null && plan.matches("[0-6]\\.[0-6]\\.[0-6](\\.[0-9a-f]{6}){3}");
   }

   public static String plan() {
      String p = ModConfig.get().ownWings;
      return valid(p) ? p : "0.1.1.ff5fa2.5fc8ff.ffffff";
   }

   public static OwnWings.Plan read(String plan) {
      String[] s = plan.split("\\.");
      return new OwnWings.Plan(
         Integer.parseInt(s[0]),
         Integer.parseInt(s[1]),
         Integer.parseInt(s[2]),
         Integer.parseInt(s[3], 16),
         Integer.parseInt(s[4], 16),
         Integer.parseInt(s[5], 16)
      );
   }

   public static String shape(int i) {
      return switch (i) {
         case 1 -> Lang.t("Feathers up", "Federn hoch");
         case 2 -> Lang.t("Crystals", "Kristalle");
         case 3 -> Lang.t("Dragon", "Drache");
         case 4 -> Lang.t("Butterfly", "Schmetterling");
         case 5 -> Lang.t("Fairy", "Fee");
         case 6 -> Lang.t("Smoke", "Rauch");
         default -> Lang.t("Feathers", "Federn");
      };
   }

   public static String pattern(int i) {
      return switch (i) {
         case 1 -> Lang.t("Gradient", "Verlauf");
         case 2 -> Lang.t("Stripes", "Streifen");
         case 3 -> Lang.t("Clouds", "Wolken");
         case 4 -> Lang.t("Dots", "Punkte");
         case 5 -> Lang.t("Tips", "Spitzen");
         case 6 -> Lang.t("Stars", "Sterne");
         default -> Lang.t("None", "Keins");
      };
   }

   static void register() {
      build("vip_wings_own", plan()).done();
      fx("vip_wings_own", plan());
   }

   public static void refresh() {
      Cosmetics.replace(build("vip_wings_own", plan()).build());
      fx("vip_wings_own", plan());
   }

   private static Cosmetics.Builder build(String id, String plan) {
      OwnWings.Plan p = read(plan);
      return Cosmetics.ownWings(id, "Own Wings", "Eigene Flügel", 0xFF000000 | p.main, c -> paint(c, p), p.shape == 2);
   }

   private static void fx(String id, String plan) {
      OwnWings.Plan p = read(plan);
      OwnFx.set(id, p.fx, c -> paint(c, p), p.edge);
   }

   static Cosmetics.Def remote(String plan) {
      Cosmetics.Def d = OTHERS.get(plan);
      if (d == null && valid(plan)) {
         String id = "own_w_" + plan.replace('.', '_');
         d = build(id, plan).build();
         Cosmetics.hiddenDef(d);
         fx(id, plan);
         OTHERS.put(plan, d);
         return d;
      } else {
         return d;
      }
   }

   static boolean isRemote(String id) {
      return id.startsWith("own_w_");
   }

   static String planOf(String id) {
      return id.substring("own_w_".length()).replace('_', '.');
   }

   static Sculpt.Made sculpt(String plan, int light, int coarse) {
      OwnWings.Plan p = read(plan);
      int edge = 0xFF000000 | p.edge;
      DoubleBinaryOperator mix = (x, y) -> {
         double u = x / 18.0;
         double v = (y - -13.0) / 23.0;
         if (p.pattern != 6) {
            return weight(p.pattern, u, v);
         } else {
            double gx = x * 0.62;
            double gy = y * 0.62;
            int cx = (int)Math.floor(gx);
            int cy = (int)Math.floor(gy);
            double size = 0.22 + 0.26 * ArtCapes.hash(cx, cy, 91);
            if (ArtCapes.hash(cx, cy, 92) < 0.45) {
               return 0.0;
            } else {
               return Math.sqrt(Math.abs(gx - cx - 0.5) / size) + Math.sqrt(Math.abs(gy - cy - 0.5) / size) < 1.0 ? 1.0 : 0.0;
            }
         }
      };
      boolean feathers = p.shape <= 1 || p.shape == 6;
      return RealWings.blend(
         RealWings.own(p.shape, 0xFF000000 | p.main, edge),
         RealWings.own(p.shape, 0xFF000000 | p.second, edge),
         mix,
         feathers ? edge : 0,
         light,
         p.shape == 2,
         coarse
      );
   }

   static void clearRemote() {
      for (Cosmetics.Def d : OTHERS.values()) {
         Cosmetics.forget(d.id());
      }

      OTHERS.clear();
   }

   private static void paint(ArtCapes.Canvas c, OwnWings.Plan p) {
      ArtCapes.Canvas other = new ArtCapes.Canvas(c.w, c.h);
      draw(c, p.shape, 0xFF000000 | p.main);
      draw(other, p.shape, 0xFF000000 | p.second);

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int i = y * c.w + x;
            if (c.px[i] != 0) {
               double k = weight(p.pattern, (x + 0.5) / c.w, (y + 0.5) / c.h);
               if (k > 0.0) {
                  c.px[i] = ArtCapes.mix(c.px[i], other.px[i], k);
               }
            }
         }
      }

      if (p.pattern == 6) {
         Random r = new Random(27L);

         for (int i = 0; i < 46; i++) {
            star(c, r.nextDouble() * c.w, r.nextDouble() * c.h, c.w * (0.015 + 0.04 * r.nextDouble()), 0xFF000000 | p.second);
         }
      }

      rim(c, 0xFF000000 | p.edge);
   }

   private static void draw(ArtCapes.Canvas c, int shape, int color) {
      int dark = ArtCapes.mix(color, -16777216, 0.55);
      int light = ArtCapes.mix(color, -1, 0.5);
      switch (shape) {
         case 1:
            ArtWings.upwardFeathers(c, color, dark, light);
            break;
         case 2:
            ArtWings.crystalShards(c, color);
            break;
         case 3:
            ArtWings.dragon(c, ArtCapes.mix(color, -16777216, 0.35), color, light, false, 0);
            break;
         case 4:
            ArtWings.butterfly(c, light, color, dark, light, 0);
            break;
         case 5:
            ArtWings.butterfly(c, light, color, dark, light, 1);
            break;
         case 6:
            ArtWings.spreadFeathers(c, color, dark, light);

            for (int y = 0; y < c.h; y++) {
               for (int x = 0; x < c.w; x++) {
                  double u = x * 112.0 / c.w;
                  double v = y * 160.0 / c.h;
                  double f = (double)y / c.h;
                  double n = ArtCapes.fbm(u / 13.0, v / 17.0, 701) * 0.7 + ArtCapes.fbm(u / 5.0, v / 7.0, 702) * 0.3;
                  if (n < (f - 0.38) * 0.95) {
                     c.px[y * c.w + x] = 0;
                  }
               }
            }
            break;
         default:
            ArtWings.spreadFeathers(c, color, dark, light);
      }
   }

   private static double weight(int pattern, double u, double v) {
      double far = Math.hypot(u - 0.06, (v - 0.4) * 1.2);

      return switch (pattern) {
         case 1 -> smooth(0.1, 0.85, far);
         case 2 -> smooth(-0.25, 0.25, Math.sin(far * 42.0));
         case 3 -> smooth(0.4, 0.62, ArtCapes.fbm(u * 5.0, v * 7.0, 81));
         case 4 -> {
            double a = u * 9.0;
            double b = v * 12.8 + (int)Math.floor(a) % 2 * 0.5;
            double fa = a - Math.floor(a) - 0.5;
            double fb = b - Math.floor(b) - 0.5;
            yield 1.0 - smooth(0.24, 0.32, Math.hypot(fa, fb));
         }
         case 5 -> smooth(0.5, 0.75, far);
         default -> 0.0;
      };
   }

   private static double smooth(double a, double b, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static void star(ArtCapes.Canvas c, double cx, double cy, double r, int color) {
      for (int y = (int)(cy - r); y <= cy + r; y++) {
         for (int x = (int)(cx - r); x <= cx + r; x++) {
            if (x >= 0 && y >= 0 && x < c.w && y < c.h && c.px[y * c.w + x] != 0) {
               double k = Math.sqrt(Math.abs(x - cx) / r) + Math.sqrt(Math.abs(y - cy) / r);
               if (k < 1.0) {
                  c.px[y * c.w + x] = ArtCapes.mix(color, -1, 0.5 * (1.0 - k));
               }
            }
         }
      }
   }

   private static void rim(ArtCapes.Canvas c, int color) {
      int[] copy = (int[])c.px.clone();
      int wide = Math.max(2, c.w / 45);

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int p = copy[y * c.w + x];
            if (p != 0) {
               for (int r = 1; r <= wide; r++) {
                  if (empty(copy, c, x - r, y) || empty(copy, c, x + r, y) || empty(copy, c, x, y - r) || empty(copy, c, x, y + r)) {
                     c.px[y * c.w + x] = ArtCapes.mix(p, color, 0.95 * (1.0 - (double)(r - 1) / wide));
                     break;
                  }
               }
            }
         }
      }
   }

   private static boolean empty(int[] px, ArtCapes.Canvas c, int x, int y) {
      return x < 0 || y < 0 || x >= c.w || y >= c.h || px[y * c.w + x] == 0;
   }

   public record Plan(int shape, int pattern, int fx, int main, int second, int edge) {
      @Override
      public String toString() {
         return String.format(
            Locale.ROOT, "%d.%d.%d.%06x.%06x.%06x", this.shape, this.pattern, this.fx, this.main & 16777215, this.second & 16777215, this.edge & 16777215
         );
      }
   }
}
