package com.astra.studio.cosmetic;

import net.minecraft.client.model.geom.ModelPart;

final class BlockWear {
   private static final Cosmetics.Mat GOLD_DARK = Cosmetics.m(-5736433, -7708920, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat WHITE = Cosmetics.m(-723724, -2039584, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat PLUME = Cosmetics.dye(Cosmetics.m(-2606518, -5234640, Cosmetics.Pattern.FEATHER));
   private static final Cosmetics.Mat STEM = Cosmetics.m(-9483734, -10864096, Cosmetics.Pattern.NOISE);
   private static final String LOGO_A = ".w.\nw.w\nwww\nw.w\nw.w";

   private BlockWear() {
   }

   static Cosmetics.Builder disc(Cosmetics.Builder b, float y, float h, float r, Cosmetics.Mat mat) {
      float p = r * 0.55F;
      float q = r * 0.82F;
      b.box(-p, y, -r, 2.0F * p, h, 2.0F * r, mat);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -q : p, y, -q, q - p, h, 2.0F * q, mat).box(s < 0 ? -r : q, y, -p, r - q, h, 2.0F * p, mat);
      }

      return b;
   }

   static Cosmetics.Builder ring(Cosmetics.Builder b, float y, float h, float r, float t, Cosmetics.Mat mat) {
      float p = r * 0.55F;
      float q = r * 0.82F;

      for (int s = -1; s <= 1; s += 2) {
         b.box(-p, y, s < 0 ? -r : r - t, 2.0F * p, h, t, mat).box(s < 0 ? -r : r - t, y, -p, t, h, 2.0F * p, mat);

         for (int e = -1; e <= 1; e += 2) {
            b.box(s < 0 ? -q : p, y, e < 0 ? -q : p, q - p, h, q - p, mat);
         }
      }

      return b;
   }

   static Cosmetics.Builder band(Cosmetics.Builder b, float y, float h, float r, float t, Cosmetics.Mat mat) {
      return b.box(-r, y, -r, 2.0F * r, h, t, mat)
         .box(-r, y, r - t, 2.0F * r, h, t, mat)
         .box(-r, y, t - r, t, h, 2.0F * (r - t), mat)
         .box(r - t, y, t - r, t, h, 2.0F * (r - t), mat);
   }

   static Cosmetics.Builder slab(Cosmetics.Builder b, float y, float h, float r, Cosmetics.Mat mat) {
      return b.box(-r, y, -r, 2.0F * r, h, 2.0F * r, mat);
   }

   static Cosmetics.Builder pix(Cosmetics.Builder b, float x0, float y0, float z, float d, float px, String rows, String keys, Cosmetics.Mat... mats) {
      char[][] g = rows.lines().map(String::toCharArray).toArray(char[][]::new);

      for (int y = 0; y < g.length; y++) {
         for (int x = 0; x < g[y].length; x++) {
            char c = g[y][x];
            int k = keys.indexOf(c);
            if (k >= 0) {
               int w = 1;
               int h = 1;

               while (x + w < g[y].length && g[y][x + w] == c) {
                  w++;
               }

               label61:
               while (y + h < g.length) {
                  for (int i = 0; i < w; i++) {
                     if (x + i >= g[y + h].length || g[y + h][x + i] != c) {
                        break label61;
                     }
                  }

                  h++;
               }

               for (int j = 0; j < h; j++) {
                  for (int ix = 0; ix < w; ix++) {
                     g[y + j][x + ix] = '.';
                  }
               }

               b.box(x0 + x * px, y0 + y * px, z, w * px, h * px, d, mats[k]);
            }
         }
      }

      return b;
   }

   static void sombrero(Cosmetics.Builder b) {
      disc(b, -6.7F, 0.8F, 10.6F, Cosmetics.SOMBRERO);
      ring(b, -7.8F, 1.1F, 10.6F, 1.9F, Cosmetics.SOMBRERO_EDGE);
      slab(b, -10.4F, 3.7F, 4.85F, Cosmetics.SOMBRERO);
      slab(b, -12.6F, 2.2F, 3.9F, Cosmetics.SOMBRERO);
      slab(b, -13.9F, 1.3F, 2.8F, Cosmetics.SOMBRERO);
      slab(b, -8.5F, 1.7F, 5.1F, Cosmetics.SOMBRERO_BAND);

      for (int i = 0; i < 8; i++) {
         double a = (Math.PI * 2) * (i + 0.5) / 8.0;
         float x = (float)Math.cos(a) * 9.6F;
         float z = (float)Math.sin(a) * 9.6F;
         b.box(x - 0.55F, -5.9F, z - 0.55F, 1.1F, 1.2F, 1.1F, i % 2 == 0 ? Cosmetics.BAND_RED : Cosmetics.PETAL_YELLOW);
      }

      b.done();
   }

   static void topHat(Cosmetics.Builder b) {
      disc(b, -6.7F, 0.7F, 7.4F, Cosmetics.FELT_BLACK);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -7.8F : 6.9F, -7.4F, -3.9F, 0.9F, 0.8F, 7.8F, Cosmetics.FELT_BLACK);
      }

      slab(b, -14.6F, 7.9F, 4.8F, Cosmetics.FELT_BLACK);
      slab(b, -15.9F, 1.3F, 5.15F, Cosmetics.FELT_BLACK);
      slab(b, -8.7F, 1.9F, 5.0F, Cosmetics.BAND_RED);
      b.box(-1.1F, -9.0F, -5.25F, 2.2F, 0.5F, 0.3F, Cosmetics.GOLD)
         .box(-1.1F, -7.2F, -5.25F, 2.2F, 0.5F, 0.3F, Cosmetics.GOLD)
         .box(-1.1F, -8.5F, -5.25F, 0.5F, 1.3F, 0.3F, Cosmetics.GOLD)
         .box(0.6F, -8.5F, -5.25F, 0.5F, 1.3F, 0.3F, Cosmetics.GOLD);
      b.group("card", 4.9F, -8.0F, -2.2F, 0.25F, 0.0F, 0.0F)
         .box(0.0F, -2.9F, -0.9F, 0.3F, 3.2F, 2.2F, WHITE)
         .box(0.28F, -2.3F, -0.3F, 0.1F, 1.0F, 1.0F, Cosmetics.GEM_RED)
         .done();
   }

   static void cowboy(Cosmetics.Builder b) {
      b.box(-5.6F, -6.7F, -8.2F, 11.2F, 0.7F, 16.4F, Cosmetics.LEATHER);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -7.2F : 5.6F, -7.3F, -7.6F, 1.6F, 0.8F, 15.2F, Cosmetics.LEATHER)
            .box(s < 0 ? -8.4F : 7.2F, -8.5F, -6.8F, 1.2F, 1.5F, 13.6F, Cosmetics.LEATHER)
            .box(s < 0 ? -8.9F : 8.2F, -9.4F, -5.2F, 0.7F, 1.4F, 10.4F, Cosmetics.LEATHER);
      }

      slab(b, -10.4F, 3.7F, 4.8F, Cosmetics.LEATHER);
      b.box(-4.3F, -12.1F, -3.4F, 3.1F, 1.7F, 7.6F, Cosmetics.LEATHER)
         .box(1.2F, -12.1F, -3.4F, 3.1F, 1.7F, 7.6F, Cosmetics.LEATHER)
         .box(-1.2F, -11.1F, -2.8F, 2.4F, 0.7F, 6.4F, Cosmetics.LEATHER)
         .box(-3.3F, -11.4F, -4.3F, 1.9F, 1.0F, 0.9F, Cosmetics.LEATHER)
         .box(1.4F, -11.4F, -4.3F, 1.9F, 1.0F, 0.9F, Cosmetics.LEATHER);
      slab(b, -8.0F, 1.3F, 5.05F, Cosmetics.LEATHER_DARK);
      pix(b, -1.25F, -9.1F, -5.35F, 0.35F, 0.5F, "..g..\nggggg\n.ggg.\n.g.g.", "g", Cosmetics.GOLD);
      b.done();
   }

   private static void capBody(Cosmetics.Builder b, Cosmetics.Mat cloth, Cosmetics.Mat knob) {
      slab(b, -9.2F, 3.6F, 4.8F, cloth);
      slab(b, -10.2F, 1.0F, 4.2F, cloth);
      slab(b, -10.8F, 0.6F, 3.0F, cloth);
      b.box(-0.6F, -11.3F, -0.6F, 1.2F, 0.5F, 1.2F, knob);
   }

   private static void brim(Cosmetics.Builder b, int s, Cosmetics.Mat mat) {
      b.box(-2.6F, -6.3F, s < 0 ? -9.2F : 4.8F, 5.2F, 0.6F, 4.4F, mat);

      for (int e = -1; e <= 1; e += 2) {
         b.box(e < 0 ? -4.0F : 2.6F, -6.2F, s < 0 ? -8.7F : 4.8F, 1.4F, 0.6F, 3.9F, mat)
            .box(e < 0 ? -4.7F : 4.0F, -5.9F, s < 0 ? -7.6F : 4.8F, 0.7F, 0.6F, 2.8F, mat);
      }
   }

   static void cap(Cosmetics.Builder b) {
      capBody(b, Cosmetics.CAP_BLUE, Cosmetics.CAP_DARK);
      brim(b, -1, Cosmetics.CAP_DARK);
      pix(b, -0.75F, -9.1F, -4.95F, 0.3F, 0.5F, ".w.\nw.w\nwww\nw.w\nw.w", "w", WHITE);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -4.88F : 4.78F, -8.4F, -0.3F, 0.1F, 0.6F, 0.6F, Cosmetics.CAP_DARK);
      }

      b.done();
   }

   static void snapback(Cosmetics.Builder b, Cosmetics.Mat cloth, Cosmetics.Mat brim, Cosmetics.Mat strap) {
      capBody(b, cloth, brim);
      brim(b, 1, brim);
      b.box(-2.3F, -7.1F, -5.0F, 4.6F, 1.2F, 0.3F, strap)
         .box(-0.5F, -7.1F, -5.15F, 1.0F, 1.2F, 0.25F, Cosmetics.METAL)
         .box(-2.3F, -8.0F, -4.9F, 4.6F, 0.5F, 0.2F, brim);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -4.95F : 4.75F, -8.3F, -1.5F, 0.2F, 1.5F, 3.0F, brim);
      }

      pix(b, -0.75F, -9.0F, 4.75F, 0.3F, 0.5F, ".w.\nw.w\nwww\nw.w\nw.w", "w", WHITE);
      b.done();
   }

   static void propeller(Cosmetics.Builder b) {
      capBody(b, Cosmetics.PROPELLER_CAP, Cosmetics.CAP_DARK);
      brim(b, -1, Cosmetics.CAP_DARK);
      b.box(-0.4F, -12.6F, -0.4F, 0.8F, 1.4F, 0.8F, Cosmetics.METAL)
         .group("propeller", 0.0F, -12.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -0.5F, -0.9F, 1.8F, 0.6F, 1.8F, Cosmetics.GOLD)
         .box(-5.4F, -0.35F, -1.1F, 4.5F, 0.35F, 2.2F, Cosmetics.BLADE)
         .box(0.9F, -0.35F, -1.1F, 4.5F, 0.35F, 2.2F, Cosmetics.BLADE)
         .box(-1.1F, -0.35F, -5.4F, 2.2F, 0.35F, 4.5F, Cosmetics.BLADE_2)
         .box(-1.1F, -0.35F, 0.9F, 2.2F, 0.35F, 4.5F, Cosmetics.BLADE_2)
         .anim((p, age, walk) -> p.get("propeller").yRot = age * (0.35F + walk * 0.8F))
         .done();
   }

   static void crown(Cosmetics.Builder b) {
      band(b, -8.9F, 2.4F, 4.9F, 0.9F, Cosmetics.GOLD);
      band(b, -6.9F, 0.6F, 5.1F, 0.5F, GOLD_DARK);
      Cosmetics.Mat[] gems = new Cosmetics.Mat[]{Cosmetics.GEM_RED, Cosmetics.GEM_BLUE, Cosmetics.GEM_GREEN};
      int n = 0;

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0) {
               float cx = x * 4.45F;
               float cz = z * 4.45F;
               float w = z != 0 ? 1.2F : 0.45F;
               float d = x != 0 ? 1.2F : 0.45F;
               boolean mid = x == 0 || z == 0;
               float top = mid ? -10.9F : -10.3F;
               if (!mid) {
                  b.box(x < 0 ? -4.9F : 3.1F, -9.8F, z < 0 ? -4.9F : 4.0F, 1.8F, 0.9F, 0.9F, Cosmetics.GOLD)
                     .box(x < 0 ? -4.9F : 4.0F, -9.8F, z < 0 ? -4.0F : 3.1F, 0.9F, 0.9F, 0.9F, Cosmetics.GOLD);
               } else {
                  b.box(cx - w, -9.8F, cz - d, 2.0F * w, 0.9F, 2.0F * d, Cosmetics.GOLD);
               }

               b.box(cx - 0.45F, top, cz - 0.45F, 0.9F, -9.8F - top, 0.9F, Cosmetics.GOLD)
                  .box(cx - 0.6F, top - 1.1F, cz - 0.6F, 1.2F, 1.1F, 1.2F, gems[n++ % 3]);
            }
         }
      }

      b.box(-1.0F, -8.6F, -5.15F, 2.0F, 1.5F, 0.3F, Cosmetics.GEM_RED)
         .box(-1.0F, -8.6F, 4.85F, 2.0F, 1.5F, 0.3F, Cosmetics.GEM_GREEN)
         .box(-5.15F, -8.6F, -1.0F, 0.3F, 1.5F, 2.0F, Cosmetics.GEM_BLUE)
         .box(4.85F, -8.6F, -1.0F, 0.3F, 1.5F, 2.0F, Cosmetics.GEM_BLUE)
         .done();
   }

   static void halo(Cosmetics.Builder b) {
      b.group("disc", 0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      ring(b, -0.6F, 1.2F, 5.2F, 1.5F, Cosmetics.HALO);
      b.anim((p, age, walk) -> {
         ModelPart disc = p.get("disc");
         disc.yRot = age * 0.02F;
         disc.y = -12.0F + (float)Math.sin(age * 0.08F) * 0.5F;
      }).done();
   }

   static void partyHat(Cosmetics.Builder b) {
      b.group("cone", 0.0F, -7.5F, 0.0F, 0.0F, 0.0F, 0.15F);

      for (int i = 0; i < 6; i++) {
         slab(b, -2.0F - i * 1.6F, 1.6F, 3.3F - i * 0.45F, Cosmetics.PARTY);
      }

      band(b, -1.0F, 1.0F, 3.7F, 0.9F, Cosmetics.POMPOM);
      slab(b, -12.2F, 2.0F, 1.2F, Cosmetics.POMPOM);
      b.box(-1.6F, -11.8F, -0.7F, 3.2F, 1.2F, 1.4F, Cosmetics.POMPOM).box(-0.7F, -11.8F, -1.6F, 1.4F, 1.2F, 3.2F, Cosmetics.POMPOM).done();
   }

   static void wizardHat(Cosmetics.Builder b) {
      disc(b, -6.7F, 0.8F, 7.8F, Cosmetics.WIZARD);
      slab(b, -8.2F, 1.5F, 4.95F, GOLD_DARK);
      b.box(-1.0F, -8.5F, -5.3F, 2.0F, 2.0F, 0.4F, Cosmetics.GOLD).group("cone", 0.0F, -8.2F, 0.0F, -0.06F, 0.0F, 0.05F);
      slab(b, -2.4F, 2.6F, 4.6F, Cosmetics.WIZARD);
      slab(b, -4.6F, 2.2F, 3.8F, Cosmetics.WIZARD);
      b.child("c2", "cone", 0.0F, -4.6F, 0.2F, -0.2F, 0.0F, 0.14F);
      slab(b, -2.0F, 2.1F, 3.0F, Cosmetics.WIZARD);
      slab(b, -3.9F, 1.9F, 2.2F, Cosmetics.WIZARD);
      b.child("c3", "c2", 0.0F, -3.9F, 0.2F, -0.45F, 0.0F, 0.3F);
      slab(b, -1.8F, 1.9F, 1.5F, Cosmetics.WIZARD);
      slab(b, -3.4F, 1.6F, 0.9F, Cosmetics.WIZARD);
      b.box(-0.6F, -4.5F, -0.6F, 1.2F, 1.2F, 1.2F, Cosmetics.GOLD).anim((p, age, walk) -> {
         p.get("c2").xRot = -0.2F - walk * 0.1F;
         p.get("c3").xRot = -0.45F - walk * 0.2F + (float)Math.sin(age * 0.09F) * 0.04F;
      }).done();
   }

   static void santaHat(Cosmetics.Builder b) {
      slab(b, -8.2F, 2.7F, 5.15F, Cosmetics.FUR_WHITE);
      slab(b, -10.8F, 2.6F, 4.6F, Cosmetics.SANTA_RED);
      b.box(-3.2F, -12.4F, -3.6F, 7.6F, 1.6F, 7.4F, Cosmetics.SANTA_RED)
         .group("t1", 1.6F, -12.2F, 0.2F, 0.0F, 0.0F, 0.75F)
         .box(-2.2F, -2.2F, -2.5F, 4.6F, 2.6F, 5.0F, Cosmetics.SANTA_RED)
         .child("t2", "t1", 0.4F, -2.0F, 0.0F, 0.0F, 0.0F, 0.75F)
         .box(-1.6F, -2.4F, -1.8F, 3.2F, 2.6F, 3.6F, Cosmetics.SANTA_RED)
         .child("t3", "t2", 0.2F, -2.2F, 0.0F, 0.0F, 0.0F, 0.55F)
         .box(-1.0F, -2.0F, -1.1F, 2.0F, 2.2F, 2.2F, Cosmetics.SANTA_RED)
         .box(-1.4F, -4.4F, -1.4F, 2.8F, 2.6F, 2.8F, Cosmetics.FUR_WHITE)
         .box(-1.8F, -3.8F, -0.9F, 3.6F, 1.4F, 1.8F, Cosmetics.FUR_WHITE)
         .box(-0.9F, -3.8F, -1.8F, 1.8F, 1.4F, 3.6F, Cosmetics.FUR_WHITE)
         .anim((p, age, walk) -> {
            float f = (float)Math.sin(age * 0.5F) * walk * 0.18F;
            p.get("t2").zRot = 0.75F + f;
            p.get("t3").zRot = 0.55F + f * 1.5F + (float)Math.sin(age * 0.08F) * 0.05F;
         })
         .done();
   }

   static void chefHat(Cosmetics.Builder b) {
      slab(b, -9.4F, 3.6F, 4.85F, Cosmetics.CHEF_WHITE);
      float[] up = new float[]{0.0F, 0.7F, 0.4F, 0.2F};

      for (int i = 0; i < 4; i++) {
         float x = i % 2 == 0 ? -5.9F : 0.15F;
         float z = i < 2 ? -5.9F : 0.15F;
         b.box(x, -13.4F - up[i], z, 5.75F, 4.0F + up[i], 5.75F, WHITE).box(x + 0.7F, -14.2F - up[i], z + 0.7F, 4.35F, 0.8F, 4.35F, WHITE);
      }

      b.box(-5.2F, -12.8F, -5.2F, 10.4F, 3.4F, 10.4F, Cosmetics.CHEF_WHITE).done();
   }

   static void viking(Cosmetics.Builder b) {
      slab(b, -9.4F, 3.9F, 4.8F, Cosmetics.METAL);
      slab(b, -10.5F, 1.1F, 4.0F, Cosmetics.METAL);
      slab(b, -11.0F, 0.5F, 2.6F, Cosmetics.METAL);
      slab(b, -6.6F, 1.2F, 5.05F, Cosmetics.GOLD);
      b.box(-0.6F, -10.8F, -4.25F, 1.2F, 1.2F, 8.5F, Cosmetics.GOLD)
         .box(-4.25F, -10.8F, -0.6F, 8.5F, 1.2F, 1.2F, Cosmetics.GOLD)
         .box(-0.6F, -9.6F, -5.0F, 1.2F, 3.1F, 0.4F, Cosmetics.GOLD)
         .box(-0.6F, -9.6F, 4.6F, 1.2F, 3.1F, 0.4F, Cosmetics.GOLD)
         .box(-0.7F, -11.9F, -0.7F, 1.4F, 1.1F, 1.4F, Cosmetics.GOLD)
         .box(-0.6F, -5.5F, -5.15F, 1.2F, 2.8F, 0.6F, Cosmetics.METAL);

      for (float x : new float[]{-3.6F, -1.9F, 1.4F, 3.1F}) {
         b.box(x, -6.3F, -5.2F, 0.5F, 0.5F, 0.2F, Cosmetics.METAL);
      }

      for (int s = -1; s <= 1; s += 2) {
         String g = s < 0 ? "hr" : "hl";
         b.group(g, s * 4.7F, -8.2F, 0.0F, 0.0F, 0.0F, s * 0.25F)
            .box(s < 0 ? -0.9F : -0.1F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F, GOLD_DARK)
            .box(s < 0 ? -3.0F : 0.8F, -1.2F, -1.2F, 2.2F, 2.4F, 2.4F, Cosmetics.BONE)
            .child(g + "2", g, s * 2.8F, 0.0F, 0.0F, 0.0F, 0.0F, -s * 0.75F)
            .box(s < 0 ? -2.2F : 0.0F, -1.0F, -0.95F, 2.2F, 1.9F, 1.9F, Cosmetics.BONE)
            .child(g + "3", g + "2", s * 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -s * 0.6F)
            .box(s < 0 ? -2.0F : 0.0F, -0.75F, -0.7F, 2.0F, 1.4F, 1.4F, Cosmetics.BONE)
            .box(s < 0 ? -3.1F : 1.9F, -0.45F, -0.4F, 1.2F, 0.8F, 0.8F, Cosmetics.BONE);
      }

      b.done();
   }

   static void devilHorns(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         String g = s < 0 ? "r" : "l";
         b.group(g, s * 2.7F, -7.9F, -1.4F, -0.1F, 0.0F, s * 0.5F)
            .box(-1.2F, -0.9F, -1.2F, 2.4F, 1.0F, 2.4F, Cosmetics.FUR_DARK)
            .box(-0.95F, -2.6F, -0.95F, 1.9F, 1.8F, 1.9F, Cosmetics.DEVIL)
            .child(g + "2", g, 0.0F, -2.5F, 0.0F, 0.0F, 0.0F, -s * 0.35F)
            .box(-0.75F, -1.8F, -0.75F, 1.5F, 1.9F, 1.5F, Cosmetics.DEVIL)
            .child(g + "3", g + "2", 0.0F, -1.7F, 0.0F, 0.0F, 0.0F, -s * 0.5F)
            .box(-0.5F, -1.6F, -0.5F, 1.0F, 1.7F, 1.0F, Cosmetics.DEVIL)
            .box(-0.25F, -2.5F, -0.25F, 0.5F, 0.9F, 0.5F, Cosmetics.DEVIL);
      }

      b.done();
   }

   static void headphones(Cosmetics.Builder b) {
      b.box(-4.2F, -9.6F, -1.2F, 8.4F, 1.0F, 2.4F, Cosmetics.HP_BLACK).box(-3.6F, -8.7F, -0.9F, 7.2F, 0.5F, 1.8F, FreshCosmetics.HS_PAD);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -5.2F : 4.2F, -9.1F, -1.2F, 1.0F, 1.2F, 2.4F, Cosmetics.HP_BLACK)
            .box(s < 0 ? -5.5F : 4.6F, -8.0F, -0.8F, 0.9F, 3.0F, 1.6F, Cosmetics.METAL)
            .box(s < 0 ? -5.0F : 4.2F, -5.6F, -2.2F, 0.8F, 4.4F, 4.4F, FreshCosmetics.HS_PAD)
            .box(s < 0 ? -6.2F : 5.0F, -5.9F, -1.6F, 1.2F, 5.0F, 3.2F, Cosmetics.HP_ACCENT)
            .box(s < 0 ? -6.2F : 5.0F, -5.2F, -2.5F, 1.2F, 3.6F, 0.9F, Cosmetics.HP_ACCENT)
            .box(s < 0 ? -6.2F : 5.0F, -5.2F, 1.6F, 1.2F, 3.6F, 0.9F, Cosmetics.HP_ACCENT)
            .box(s < 0 ? -6.5F : 6.2F, -4.4F, -1.0F, 0.3F, 2.0F, 2.0F, Cosmetics.HP_BLACK);
      }

      b.done();
   }

   static void beanie(Cosmetics.Builder b) {
      slab(b, -7.8F, 2.4F, 5.15F, Cosmetics.KNIT_DARK);
      slab(b, -10.2F, 2.4F, 4.8F, Cosmetics.KNIT);
      slab(b, -11.2F, 1.0F, 4.1F, Cosmetics.KNIT);
      slab(b, -11.8F, 0.6F, 2.8F, Cosmetics.KNIT);
      slab(b, -14.2F, 2.5F, 1.3F, Cosmetics.POMPOM);
      b.box(-1.8F, -13.7F, -0.9F, 3.6F, 1.5F, 1.8F, Cosmetics.POMPOM).box(-0.9F, -13.7F, -1.8F, 1.8F, 1.5F, 3.6F, Cosmetics.POMPOM).done();
   }

   static void pirate(Cosmetics.Builder b) {
      slab(b, -9.6F, 3.6F, 4.8F, Cosmetics.FELT_BLACK);
      slab(b, -10.6F, 1.0F, 4.0F, Cosmetics.FELT_BLACK);

      for (int s = -1; s <= 1; s += 2) {
         float z = s < 0 ? -6.0F : 4.8F;
         float[][] part = new float[][]{{0.0F, 3.0F, 12.4F}, {3.0F, 2.2F, 11.4F}, {5.2F, 1.6F, 10.0F}, {6.8F, 1.3F, 8.5F}};

         for (float[] q : part) {
            for (int e = -1; e <= 1; e += 2) {
               float x = e < 0 ? -q[0] - q[1] : q[0];
               if (q[0] != 0.0F || e <= 0) {
                  float w = q[0] == 0.0F ? q[1] * 2.0F : q[1];
                  b.box(x, -q[2], z, w, q[2] - 6.2F, 1.2F, Cosmetics.FELT_BLACK).box(x, -q[2] - 0.6F, z - 0.1F, w, 0.6F, 1.4F, Cosmetics.GOLD);
               }
            }
         }
      }

      pix(
         b,
         -2.5F,
         -11.9F,
         -6.2F,
         0.3F,
         0.5F,
         "...wwww...\n..wwwwww..\n..w.ww.w..\n..wwwwww..\n...w..w...\nw..wwww..w\n.ww....ww.\n...wwww...\n.ww....ww.\nw........w",
         "w",
         Cosmetics.BONE
      );
      b.group("plume", 4.8F, -10.4F, 1.5F, 0.3F, 0.0F, 0.5F)
         .box(-0.5F, -3.4F, -0.9F, 1.0F, 3.6F, 1.8F, PLUME)
         .child("plume2", "plume", 0.0F, -3.2F, 0.0F, -0.5F, 0.0F, 0.4F)
         .box(-0.45F, -3.0F, -0.8F, 0.9F, 3.2F, 1.6F, PLUME)
         .box(-0.3F, -3.8F, -0.4F, 0.6F, 0.9F, 0.8F, PLUME)
         .anim((p, age, walk) -> p.get("plume2").zRot = 0.4F + (float)Math.sin(age * 0.1F) * 0.07F + walk * 0.15F)
         .done();
   }

   static void graduation(Cosmetics.Builder b) {
      slab(b, -9.2F, 3.8F, 4.8F, Cosmetics.FELT_BLACK);
      slab(b, -6.2F, 0.7F, 4.95F, Cosmetics.BAND_RED);
      b.group("board", 0.0F, -9.2F, 0.0F, 0.0F, 0.785F, 0.0F)
         .box(-6.3F, -0.8F, -6.3F, 12.6F, 0.8F, 12.6F, Cosmetics.FELT_BLACK)
         .box(-0.7F, -1.3F, -0.7F, 1.4F, 0.5F, 1.4F, Cosmetics.GOLD)
         .box(-0.25F, -1.05F, -6.6F, 0.5F, 0.25F, 5.9F, Cosmetics.GOLD)
         .child("tassel", "board", 0.0F, -0.9F, -6.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.25F, 0.0F, -0.25F, 0.5F, 2.2F, 0.5F, Cosmetics.GOLD)
         .box(-0.55F, 2.0F, -0.55F, 1.1F, 0.6F, 1.1F, GOLD_DARK)
         .box(-0.7F, 2.6F, -0.7F, 1.4F, 2.2F, 1.4F, Cosmetics.GOLD)
         .anim((p, age, walk) -> {
            p.get("tassel").xRot = (float)Math.sin(age * 0.45F) * walk * 0.35F - walk * 0.2F;
            p.get("tassel").zRot = (float)Math.sin(age * 0.07F) * 0.06F;
         })
         .done();
   }

   static void antennae(Cosmetics.Builder b) {
      b.box(-4.8F, -8.9F, -0.9F, 9.6F, 0.9F, 1.8F, Cosmetics.ALIEN);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -4.9F : 4.1F, -8.0F, -0.9F, 0.8F, 4.2F, 1.8F, Cosmetics.ALIEN);
      }

      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "left" : "right", s * 2.5F, -8.7F, 0.0F, 0.0F, 0.0F, s * 0.3F).box(-0.8F, -0.6F, -0.8F, 1.6F, 0.7F, 1.6F, Cosmetics.ALIEN);

         for (int i = 0; i < 4; i++) {
            b.box(-0.3F, -1.6F - i * 1.1F, -0.3F, 0.6F, 1.0F, 0.6F, Cosmetics.ALIEN).box(-0.5F, -1.2F - i * 1.1F, -0.5F, 1.0F, 0.35F, 1.0F, Cosmetics.ALIEN);
         }

         b.box(-1.1F, -7.2F, -1.1F, 2.2F, 2.2F, 2.2F, Cosmetics.ALIEN_GLOW)
            .box(-0.7F, -7.6F, -0.7F, 1.4F, 0.4F, 1.4F, Cosmetics.ALIEN_GLOW)
            .box(-0.7F, -5.0F, -0.7F, 1.4F, 0.3F, 1.4F, Cosmetics.ALIEN_GLOW);
      }

      b.anim((p, age, walk) -> {
         float sway = (float)Math.sin(age * 0.12F) * 0.12F + (float)Math.sin(age * 0.6F) * walk * 0.12F;
         p.get("left").zRot = -0.3F + sway;
         p.get("right").zRot = 0.3F - sway;
      }).done();
   }

   static void energyRing(Cosmetics.Builder b) {
      b.group("ring", 0.0F, -10.5F, 0.0F, 0.0F, 0.0F, 0.0F);
      ring(b, -0.2F, 1.1F, 7.4F, 1.4F, MoreCosmetics.ENERGY);
      b.child("bits", "ring", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int i = 0; i < 6; i++) {
         double a = (Math.PI * 2) * i / 6.0;
         float x = (float)Math.cos(a) * 5.2F;
         float z = (float)Math.sin(a) * 5.2F;
         float h = i % 2 == 0 ? 1.4F : 0.9F;
         b.box(x - 0.4F, -h / 2.0F - 1.2F, z - 0.4F, 0.8F, h, 0.8F, MoreCosmetics.ENERGY);
      }

      b.anim((p, age, walk) -> {
         ModelPart ring = p.get("ring");
         ring.yRot = age * 0.02F;
         ring.y = -10.5F + (float)Math.sin(age * 0.07F) * 0.5F;
         p.get("bits").yRot = age * -0.07F;
      }).done();
   }

   static void trapper(Cosmetics.Builder b, Cosmetics.Mat fur, Cosmetics.Mat cloth, Cosmetics.Mat seam) {
      slab(b, -9.8F, 4.0F, 4.8F, cloth);
      slab(b, -10.9F, 1.1F, 4.1F, cloth);
      b.box(-0.35F, -11.1F, -4.2F, 0.7F, 0.3F, 8.4F, seam).box(-4.2F, -11.05F, -0.35F, 8.4F, 0.25F, 0.7F, seam);
      b.box(-4.6F, -9.4F, -5.7F, 9.2F, 3.2F, 1.1F, fur)
         .box(-3.9F, -9.9F, -5.6F, 7.8F, 0.5F, 0.9F, fur)
         .box(-0.7F, -8.6F, -5.95F, 1.4F, 1.4F, 0.3F, Cosmetics.GOLD)
         .box(-4.5F, -7.4F, 4.6F, 9.0F, 3.4F, 0.7F, fur);

      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "flapR" : "flapL", s * 4.8F, -7.4F, 0.0F, 0.0F, 0.0F, 0.0F)
            .box(s < 0 ? -0.6F : -0.2F, 0.0F, -2.9F, 0.8F, 4.0F, 5.8F, fur)
            .box(s < 0 ? -0.6F : -0.2F, 4.0F, -2.2F, 0.8F, 1.6F, 4.4F, fur)
            .box(s < 0 ? -0.75F : 0.5F, 0.2F, -2.0F, 0.25F, 4.6F, 4.0F, cloth)
            .box(-0.15F, 5.6F, -0.2F, 0.3F, 1.8F, 0.4F, seam);
      }

      b.anim((p, age, walk) -> {
         float sway = 0.04F + walk * 0.22F * Math.abs((float)Math.sin(age * 0.6F));
         p.get("flapL").zRot = -sway;
         p.get("flapR").zRot = sway;
      }).done();
   }

   static void bucket(Cosmetics.Builder b, Cosmetics.Mat cloth, Cosmetics.Mat strap) {
      slab(b, -10.4F, 3.6F, 4.75F, cloth);
      slab(b, -11.0F, 0.6F, 4.0F, cloth);
      slab(b, -8.2F, 1.1F, 4.95F, strap);
      disc(b, -7.1F, 0.6F, 6.5F, cloth);
      ring(b, -6.6F, 0.7F, 7.6F, 1.6F, cloth);
      pix(b, 1.2F, -10.2F, -5.0F, 0.3F, 0.4F, ".yyy.\nykyky\nyyyyy\nykkky\n.yyy.", "yk", Cosmetics.PETAL_YELLOW, Cosmetics.FRAME);
      b.done();
   }

   static void beret(Cosmetics.Builder b, Cosmetics.Mat cloth, Cosmetics.Mat rim) {
      slab(b, -8.8F, 1.5F, 4.85F, rim);
      b.group("beret", 0.5F, -8.6F, 0.3F, 0.08F, 0.0F, 0.16F);
      disc(b, -1.8F, 1.8F, 6.4F, cloth);
      disc(b, -2.5F, 0.7F, 5.2F, cloth);
      b.box(-0.35F, -3.7F, -0.35F, 0.7F, 1.2F, 0.7F, rim).done();
   }

   static void mushroom(Cosmetics.Builder b, Cosmetics.Mat cap, Cosmetics.Mat spot, Cosmetics.Mat gill) {
      disc(b, -7.6F, 0.5F, 6.4F, gill);
      disc(b, -9.6F, 2.0F, 7.6F, cap);
      disc(b, -11.4F, 1.8F, 6.5F, cap);
      disc(b, -12.6F, 1.2F, 4.9F, cap);
      disc(b, -13.2F, 0.6F, 3.0F, cap);
      b.box(-1.2F, -13.45F, -1.2F, 2.4F, 0.4F, 2.4F, spot)
         .box(-4.6F, -11.65F, -4.0F, 1.8F, 0.4F, 1.8F, spot)
         .box(2.2F, -12.85F, 1.6F, 1.5F, 0.4F, 1.5F, spot)
         .box(3.2F, -11.65F, -4.4F, 1.4F, 0.4F, 1.4F, spot)
         .box(-4.2F, -12.85F, 0.8F, 1.4F, 0.4F, 1.6F, spot)
         .box(-2.9F, -9.2F, -7.8F, 2.0F, 1.3F, 0.4F, spot)
         .box(1.7F, -9.0F, -7.8F, 1.4F, 1.0F, 0.4F, spot)
         .box(-0.6F, -11.0F, -6.7F, 1.5F, 1.1F, 0.4F, spot)
         .box(7.4F, -9.1F, -2.6F, 0.4F, 1.2F, 1.8F, spot)
         .box(6.3F, -11.0F, 0.4F, 0.4F, 1.1F, 1.5F, spot)
         .box(-7.8F, -9.1F, 0.9F, 0.4F, 1.2F, 2.0F, spot)
         .box(-6.7F, -11.0F, -2.2F, 0.4F, 1.1F, 1.5F, spot)
         .box(-1.8F, -9.2F, 7.4F, 2.0F, 1.3F, 0.4F, spot)
         .box(1.6F, -11.0F, 6.3F, 1.4F, 1.1F, 0.4F, spot)
         .done();
   }

   static void vipCrown(Cosmetics.Builder b, Cosmetics.Mat gold, Cosmetics.Mat deep, Cosmetics.Mat gem, Cosmetics.Mat diamond) {
      Cosmetics.Mat velvet = Cosmetics.m(-11920260, -13102497, Cosmetics.Pattern.NOISE);
      b.group("crown", 0.0F, -11.5F, 0.0F, 0.0F, 0.0F, 0.0F);
      band(b, -1.2F, 2.2F, 4.4F, 0.8F, gold);
      band(b, 0.9F, 0.6F, 4.65F, 0.6F, deep);
      band(b, -1.5F, 0.4F, 4.55F, 0.5F, deep);
      slab(b, -1.9F, 2.6F, 3.5F, velvet);
      slab(b, -2.6F, 0.7F, 2.6F, velvet);

      for (int s = -1; s <= 1; s += 2) {
         b.box(-1.0F, -1.0F, s < 0 ? -4.75F : 4.35F, 2.0F, 1.8F, 0.4F, deep)
            .box(-0.65F, -0.7F, s < 0 ? -4.95F : 4.55F, 1.3F, 1.2F, 0.4F, gem)
            .box(s < 0 ? -4.75F : 4.35F, -1.0F, -1.0F, 0.4F, 1.8F, 2.0F, deep)
            .box(s < 0 ? -4.95F : 4.55F, -0.7F, -0.65F, 0.4F, 1.2F, 1.3F, gem);

         for (int e = -1; e <= 1; e += 2) {
            b.box(e * 2.6F - 0.35F, -0.45F, s < 0 ? -4.6F : 4.25F, 0.7F, 0.7F, 0.35F, diamond)
               .box(s < 0 ? -4.6F : 4.25F, -0.45F, e * 2.6F - 0.35F, 0.35F, 0.7F, 0.7F, diamond);
         }
      }

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0) {
               boolean corner = x != 0 && z != 0;
               float cx = x * 4.0F;
               float cz = z * 4.0F;
               float h = corner ? 2.6F : 1.8F;
               b.box(cx - 0.75F, -2.4F, cz - 0.75F, 1.5F, 1.0F, 1.5F, gold)
                  .box(cx - 0.4F, -1.4F - h - 0.2F, cz - 0.4F, 0.8F, h - 0.8F, 0.8F, gold)
                  .box(cx - 0.6F, -2.7F - h, cz - 0.6F, 1.2F, 1.2F, 1.2F, corner ? diamond : gem);
            }
         }
      }

      b.child("gem", "crown", 0.0F, -5.6F, 0.0F, 0.6155F, 0.0F, 0.7854F)
         .box(-1.2F, -1.2F, -1.2F, 2.4F, 2.4F, 2.4F, diamond)
         .child("bits", "crown", 0.0F, -5.4F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int i = 0; i < 4; i++) {
         b.box(i == 0 ? 2.6F : (i == 1 ? -3.2F : -0.3F), i % 2 == 0 ? -0.6F : 0.1F, i == 2 ? 2.6F : (i == 3 ? -3.2F : -0.3F), 0.6F, 1.0F, 0.6F, gem);
      }

      b.anim((p, age, walk) -> {
         ModelPart crown = p.get("crown");
         crown.y = -11.5F + (float)Math.sin(age * 0.07F) * 0.45F;
         crown.yRot = age * 0.025F;
         crown.xRot = (float)Math.sin(age * 0.05F) * 0.04F + walk * 0.05F;
         p.get("gem").yRot = age * 0.06F;
         p.get("bits").yRot = age * -0.09F;
      }).done();
   }
}
