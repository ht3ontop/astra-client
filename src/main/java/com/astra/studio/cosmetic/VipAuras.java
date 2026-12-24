package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.function.Consumer;
import com.astra.studio.compat.Compat;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

final class VipAuras {
   private static final Map<String, int[]> COLORS = Map.of(
      "prem_aura_gold",
      new int[]{-3400, -15814, -4691440},
      "prem_aura_storm",
      new int[]{-721921, -10704641, -10863361},
      "prem_aura_stars",
      new int[]{-1832, -11174, -26054},
      "vip_kaiser_aura",
      new int[]{-2876, -15814, -2092705},
      "vip_daemon_aura",
      new int[]{-12176, -46574, -6683120},
      "vip_galaxie_aura",
      new int[]{-793345, -6266625, -12944129},
      "vip_eis_aura",
      new int[]{-1, -6495489, -12935952},
      "prem_aura_comet",
      new int[]{-1, -9449217, -5222913},
      "vip_aura_dragon",
      new int[]{-3152, -19154, -1948886}
   );
   private static final Identifier STAR5 = id("star5");
   private static final Identifier RAYS = id("rays");
   private static final Identifier PLANET = id("planet");
   private static final Identifier FLAME = id("flame");
   private static final Identifier SOLID = id("solid");
   private static boolean ready;

   private VipAuras() {
   }

   private static Identifier id(String name) {
      return Identifier.fromNamespaceAndPath("astrax", "fx/aura/" + name);
   }

   static boolean has(String id) {
      return COLORS.containsKey(id);
   }

   static int base(String id) {
      return COLORS.get(id)[1];
   }

   static void render(String id, PoseStack m, float t, float k, Auras.Sink sink) {
      textures();
      int[] p = COLORS.get(id);
      Cosmetics.Def def = Cosmetics.byId(id);
      Integer dye = def == null ? null : Cosmetics.color(def);
      if (dye != null) {
         p = new int[]{CapeFx.recolor(p[0], p[1], dye), CapeFx.recolor(p[1], p[1], dye), CapeFx.recolor(p[2], p[1], dye)};
      }

      switch (id) {
         case "prem_aura_gold":
            gold(m, t, k, p, sink);
            break;
         case "prem_aura_storm":
            storm(m, t, k, p, sink);
            break;
         case "prem_aura_stars":
            stars(m, t, k, p, sink);
            break;
         case "prem_aura_comet":
            comets(m, t, k, p, sink);
            break;
         case "vip_aura_dragon":
            dragon(m, t, k, p, sink);
            break;
         case "vip_kaiser_aura":
            kaiser(m, t, k, p, sink);
            break;
         case "vip_daemon_aura":
            daemon(m, t, k, p, sink);
            break;
         case "vip_galaxie_aura":
            galaxie(m, t, k, p, sink);
            break;
         default:
            eis(m, t, k, p, sink);
      }
   }

   private static void gold(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         for (int s = 0; s < 2; s++) {
            for (int i = 0; i < 22; i++) {
               float[] q = helix(s, i / 22.0F, t);
               Auras.cross(vc, pose, q[0], q[1], q[2], 3.2F, Auras.lit(p[1], 0.16F * q[3] * k));
            }
         }
      });
      sink.draw(m, Auras.light(Auras.SPARK), (pose, vc) -> {
         for (int s = 0; s < 2; s++) {
            for (int i = 0; i < 64; i++) {
               float f = i / 64.0F;
               float[] q = helix(s, f, t);
               float jx = (Auras.hash(i, s, 301) - 0.5F) * 3.4F;
               float jy = (Auras.hash(i, s, 302) - 0.5F) * 3.6F;
               float jz = (Auras.hash(i, s, 303) - 0.5F) * 3.4F;
               float flick = 0.55F + 0.45F * Mth.sin(t * (4.0F + 5.0F * Auras.hash(i, s, 304)) + i);
               float size = 0.28F + 0.5F * Auras.hash(i, s, 305);
               Auras.cross(vc, pose, q[0] + jx, q[1] + jy, q[2] + jz, size, Auras.lit(Auras.mix(p[1], p[0], Auras.hash(i, s, 306)), q[3] * flick * k));
            }
         }
      });
      sink.draw(
         m,
         Auras.light(CapeFx.starTexture()),
         (pose, vc) -> {
            for (int i = 0; i < 16; i++) {
               float life = 1.5F + Auras.hash(i, 1, 311);
               float pr = t / life + Auras.hash(i, 2, 311) * 5.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               float ang = Auras.hash(i, round, 312) * (float) (Math.PI * 2);
               float r = 9.0F + 8.0F * Auras.hash(i, round, 313);
               float s = Mth.sin(f * (float) Math.PI);
               Auras.cross(
                  vc,
                  pose,
                  Mth.cos(ang) * r,
                  Mth.lerp(Auras.hash(i, round, 314), -14.0F, 18.0F) - f * 2.0F,
                  Mth.sin(ang) * r,
                  (1.2F + 1.3F * Auras.hash(i, 3, 315)) * s,
                  Auras.lit(p[0], s * k)
               );
            }
         }
      );
   }

   private static float[] helix(int s, float f, float t) {
      float run = CapeFx.frac(f + t * 0.07F);
      float ang = (s == 0 ? 1.0F : -1.0F) * (run * (float) (Math.PI * 2) * 1.6F + t * 0.9F) + s * (float) Math.PI;
      float r = 12.0F + 2.5F * Mth.sin(run * (float) Math.PI);
      return new float[]{
         Mth.cos(ang) * r,
         Mth.lerp(run, 18.0F, -15.0F),
         Mth.sin(ang) * r,
         Mth.clamp(Mth.sin(run * (float) Math.PI) * 1.7F, 0.0F, 1.0F)
      };
   }

   private static void storm(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      float[][] orb = new float[3][];

      for (int i = 0; i < 3; i++) {
         float a = t * 1.3F + i * (float) (Math.PI * 2) / 3.0F;
         orb[i] = new float[]{
            Mth.cos(a) * 14.0F, 4.0F + 7.0F * Mth.sin(t * 0.9F + i * 2.1F), Mth.sin(a) * 14.0F
         };
      }

      int tick = (int)(t * 12.0F);
      float hit = CapeFx.frac(t / 2.6F) * 2.6F;
      int target = (int)(t / 2.6F) % 3;
      float flash = hit < 0.35F ? 1.0F - hit / 0.35F : 0.0F;
      sink.draw(
         m,
         Auras.light(Auras.BEAM),
         (pose, vc) -> {
            for (int i = 0; i < 3; i++) {
               float[] a = orb[i];
               float[] b = orb[(i + 1) % 3];
               if (Auras.hash(tick, i, 321) > 0.18F) {
                  arc(vc, pose, a, b, 9, 3.0F, tick * 7 + i, p, k, 1.5F);
               }

               if (Auras.hash(tick, i, 322) > 0.55F) {
                  arc(vc, pose, a, b, 9, 5.0F, tick * 11 + i, p, k * 0.6F, 0.9F);
               }

               float ang = Auras.hash(tick, i, 323) * (float) (Math.PI * 2);
               float[] e = new float[]{
                  a[0] * 1.3F + Mth.cos(ang) * 4.0F,
                  a[1] + (Auras.hash(tick, i, 324) - 0.5F) * 12.0F,
                  a[2] * 1.3F + Mth.sin(ang) * 4.0F
               };
               arc(vc, pose, a, e, 4, 2.0F, tick * 13 + i, p, k * 0.8F, 0.8F);
            }

            if (flash > 0.0F) {
               float[] ax = orb[target];
               float[] top = new float[]{ax[0] * 0.6F + 3.0F, -44.0F, ax[2] * 0.6F - 2.0F};
               arc(vc, pose, top, ax, 12, 5.0F, (int)(t / 2.6F) * 31 + (hit < 0.12F ? 0 : 5), p, k * flash, 2.6F);
            }
         }
      );
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         for (int i = 0; i < 3; i++) {
            float s = 1.0F + 0.15F * Mth.sin(t * 17.0F + i * 3.0F) + (i == target ? flash * 1.2F : 0.0F);
            Auras.billboard(vc, pose, orb[i][0], orb[i][1], orb[i][2], 5.0F * s, Auras.lit(p[2], 0.55F * k));
            Auras.billboard(vc, pose, orb[i][0], orb[i][1], orb[i][2], 2.6F * s, Auras.lit(p[1], 0.9F * k));
            Auras.billboard(vc, pose, orb[i][0], orb[i][1], orb[i][2], 1.3F * s, Auras.lit(p[0], k));
         }
      });
      sink.draw(
         m,
         Auras.light(Auras.SPARK),
         (pose, vc) -> {
            for (int i = 0; i < 22; i++) {
               float life = 0.9F + Auras.hash(i, 1, 331);
               float pr = t / life + Auras.hash(i, 2, 331) * 3.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               float ang = Auras.hash(i, round, 332) * (float) (Math.PI * 2);
               float r = 9.0F + 9.0F * Auras.hash(i, round, 333);
               if (!(Auras.hash((int)(t * 22.0F), i, 334) < 0.35F)) {
                  Auras.cross(
                     vc,
                     pose,
                     Mth.cos(ang) * r,
                     Mth.lerp(Auras.hash(i, round, 335), -16.0F, 18.0F) + f * f * 4.0F,
                     Mth.sin(ang) * r,
                     0.7F * (1.0F - f * 0.5F),
                     Auras.lit(p[1], (1.0F - f) * k)
                  );
               }
            }
         }
      );
   }

   private static void arc(VertexConsumer vc, Pose pose, float[] a, float[] b, int n, float rough, int seed, int[] p, float k, float w) {
      float px = a[0];
      float py = a[1];
      float pz = a[2];

      for (int i = 1; i <= n; i++) {
         float f = (float)i / n;
         float j = i == n ? 0.0F : rough * Mth.sin(f * (float) Math.PI) * 1.3F;
         float x = Mth.lerp(f, a[0], b[0]);
         float y = Mth.lerp(f, a[1], b[1]);
         float z = Mth.lerp(f, a[2], b[2]);
         float r = Mth.sqrt(x * x + z * z);
         float want = Mth.lerp(f, Mth.sqrt(a[0] * a[0] + a[2] * a[2]), Mth.sqrt(b[0] * b[0] + b[2] * b[2]));
         float s = r > 0.5F ? Math.max(1.0F, want * 0.92F / r) : 1.0F;
         x = x * s + (Auras.hash(i, seed, 341) - 0.5F) * j;
         y += (Auras.hash(i, seed, 342) - 0.5F) * j * 1.5F;
         z = z * s + (Auras.hash(i, seed, 343) - 0.5F) * j;
         Auras.segment(vc, pose, px, py, pz, x, y, z, w, Auras.lit(p[1], 0.85F * k));
         Auras.segment(vc, pose, px, py, pz, x, y, z, w * 0.3F, Auras.lit(-1, k));
         px = x;
         py = y;
         pz = z;
      }
   }

   private static void stars(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      int n = 16;
      sink.draw(
         m,
         Auras.light(Auras.BEAM),
         (pose, vc) -> {
            float[] a = new float[3];
            float[] b = new float[3];

            for (int i = 0; i < 48; i++) {
               ring(i / 48.0F, t, 0.0F, a);
               ring((i + 1) / 48.0F, t, 0.0F, b);
               float f = 0.5F + 0.5F * Mth.sin(i / 48.0F * (float) (Math.PI * 2) * 2.0F - t * 3.0F);
               Auras.quad(
                  vc,
                  pose,
                  a[0],
                  a[1] - 0.7F,
                  a[2],
                  a[0],
                  a[1] + 0.7F,
                  a[2],
                  b[0],
                  b[1] + 0.7F,
                  b[2],
                  b[0],
                  b[1] - 0.7F,
                  b[2],
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  Auras.lit(Auras.mix(p[2], p[1], f), (0.2F + 0.5F * f) * k),
                  Auras.lit(Auras.mix(p[2], p[1], f), (0.2F + 0.5F * f) * k)
               );
            }
         }
      );
      sink.draw(m, Auras.light(STAR5), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < n; i++) {
            float turn = t * 0.11F + (float)i / n;
            ring(turn, t, 0.5F * Mth.sin(t * 2.0F + i * 1.7F), a);
            float size = (i % 4 == 0 ? 3.3F : 1.9F) * (0.9F + 0.12F * Mth.sin(t * 3.0F + i));
            star(vc, pose, a, size * 1.5F, t * 1.2F + i, Auras.lit(p[2], 0.35F * k));
            star(vc, pose, a, size, t * 1.2F + i, Auras.lit(i % 4 == 0 ? p[0] : Auras.mix(p[0], p[1], 0.5F), k));
         }
      });
      sink.draw(m, Auras.light(Auras.SPARK), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < 46; i++) {
            float f = CapeFx.frac(Auras.hash(i, 1, 351) + t * (0.08F + 0.06F * Auras.hash(i, 2, 351)));
            ring(f, t, (Auras.hash(i, 3, 351) - 0.5F) * 6.0F, a);
            float s = 1.0F + (Auras.hash(i, 4, 351) - 0.5F) * 0.35F;
            float fl = 0.5F + 0.5F * Mth.sin(t * 5.0F * (0.6F + Auras.hash(i, 5, 351)) + i);
            Auras.cross(vc, pose, a[0] * s, a[1], a[2] * s, 0.35F + 0.35F * Auras.hash(i, 6, 351), Auras.lit(p[0], fl * 0.9F * k));
         }
      });
   }

   private static void ring(float f, float t, float up, float[] out) {
      float a = f * (float) (Math.PI * 2);
      float r = 15.5F;
      float tilt = 0.32F;
      float dir = t * 0.25F;
      out[0] = Mth.cos(a) * r;
      out[2] = Mth.sin(a) * r;
      out[1] = 5.0F + up + Mth.sin(a - dir) * r * tilt;
   }

   private static void star(VertexConsumer vc, Pose pose, float[] c, float size, float spin, int color) {
      float r = Mth.sqrt(c[0] * c[0] + c[2] * c[2]);
      float tx = -c[2] / r;
      float tz = c[0] / r;
      float[] x = new float[4];
      float[] y = new float[4];

      for (int i = 0; i < 4; i++) {
         float a = spin + (float) (Math.PI / 2) * i + (float) (Math.PI / 4);
         x[i] = Mth.cos(a) * size * Mth.SQRT_OF_TWO;
         y[i] = Mth.sin(a) * size * Mth.SQRT_OF_TWO;
      }

      Auras.quad(
         vc,
         pose,
         c[0] + tx * x[0],
         c[1] + y[0],
         c[2] + tz * x[0],
         c[0] + tx * x[1],
         c[1] + y[1],
         c[2] + tz * x[1],
         c[0] + tx * x[2],
         c[1] + y[2],
         c[2] + tz * x[2],
         c[0] + tx * x[3],
         c[1] + y[3],
         c[2] + tz * x[3],
         0.0F,
         0.0F,
         1.0F,
         1.0F,
         color,
         color
      );
   }

   private static void comets(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      int n = 5;

      for (int layer = 0; layer < 2; layer++) {
         boolean core = layer == 1;
         sink.draw(
            m,
            Auras.light(Auras.BEAM),
            (pose, vc) -> {
               float[] a = new float[3];
               float[] b = new float[3];

               for (int i = 0; i < n; i++) {
                  int c = i % 2 == 0 ? p[1] : p[2];

                  for (int s = 0; s < 34; s++) {
                     float f = s / 34.0F;
                     float g = (s + 1) / 34.0F;
                     float w0 = (core ? 0.5F : 2.1F) * (float)Math.pow(1.0F - f, 0.9F);
                     float w1 = (core ? 0.5F : 2.1F) * (float)Math.pow(1.0F - g, 0.9F);
                     comet(i, t - f * 0.85F, a);
                     comet(i, t - g * 0.85F, b);
                     int c0 = Auras.lit(core ? Auras.mix(p[0], c, f) : Auras.mix(c, p[2], f), (float)Math.pow(1.0F - f, 1.4F) * behind(f) * k);
                     int c1 = Auras.lit(core ? Auras.mix(p[0], c, g) : Auras.mix(c, p[2], g), (float)Math.pow(1.0F - g, 1.4F) * behind(g) * k);
                     Auras.quad(
                        vc, pose, a[0], a[1] - w0, a[2], a[0], a[1] + w0, a[2], b[0], b[1] + w1, b[2], b[0], b[1] - w1, b[2], 0.0F, 0.0F, 1.0F, 1.0F, c0, c1
                     );
                     float ra = 1.0F / Mth.sqrt(a[0] * a[0] + a[2] * a[2]);
                     float rb = 1.0F / Mth.sqrt(b[0] * b[0] + b[2] * b[2]);
                     Auras.quad(
                        vc,
                        pose,
                        a[0] * (1.0F - w0 * ra),
                        a[1],
                        a[2] * (1.0F - w0 * ra),
                        a[0] * (1.0F + w0 * ra),
                        a[1],
                        a[2] * (1.0F + w0 * ra),
                        b[0] * (1.0F + w1 * rb),
                        b[1],
                        b[2] * (1.0F + w1 * rb),
                        b[0] * (1.0F - w1 * rb),
                        b[1],
                        b[2] * (1.0F - w1 * rb),
                        0.0F,
                        0.0F,
                        1.0F,
                        1.0F,
                        c0,
                        c1
                     );
                  }
               }
            }
         );
      }

      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < n; i++) {
            comet(i, t, a);
            Auras.billboard(vc, pose, a[0], a[1], a[2], 5.0F, Auras.lit(i % 2 == 0 ? p[1] : p[2], 0.3F * k));
         }
      });
      float solid = Mth.clamp(k, 0.0F, 1.0F);
      sink.draw(m, Auras.glass(STAR5), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < n; i++) {
            comet(i, t, a);
            int c = i % 2 == 0 ? p[1] : p[2];
            star(vc, pose, a, 3.5F, t * 3.0F + i, Auras.tint(Auras.mix(c, -15724480, 0.35F), solid));
            a[0] *= 1.012F;
            a[2] *= 1.012F;
            star(vc, pose, a, 2.5F, t * 3.0F + i, Auras.tint(Auras.mix(p[0], c, 0.12F), solid));
            a[0] *= 0.976F;
            a[2] *= 0.976F;
            star(vc, pose, a, 2.5F, t * 3.0F + i, Auras.tint(Auras.mix(p[0], c, 0.12F), solid));
         }
      });
      sink.draw(
         m,
         Auras.light(CapeFx.starTexture()),
         (pose, vc) -> {
            float[] a = new float[3];

            for (int i = 0; i < 60; i++) {
               float life = 1.0F + 0.8F * Auras.hash(i, 1, 501);
               float pr = t / life + Auras.hash(i, 2, 501) * 3.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               comet(i % n, t - f * life, a);
               float s = (0.7F + 0.8F * Auras.hash(i, 3, 501)) * (1.0F - f);
               Auras.cross(
                  vc,
                  pose,
                  a[0] + (Auras.hash(i, round, 502) - 0.5F) * 3.4F,
                  a[1] + (Auras.hash(i, round, 503) - 0.5F) * 3.4F + f * 2.0F,
                  a[2] + (Auras.hash(i, round, 504) - 0.5F) * 3.4F,
                  s,
                  Auras.lit(Auras.mix(p[0], i % 2 == 0 ? p[1] : p[2], 0.4F * f), (1.0F - f) * k)
               );
            }
         }
      );
   }

   private static float behind(float f) {
      return 0.25F + 0.75F * Mth.clamp(f / 0.12F, 0.0F, 1.0F);
   }

   private static void comet(int i, float t, float[] out) {
      float a = (i % 2 == 0 ? 1.0F : -1.0F) * t * (1.9F + 0.25F * i) + i * 2.5F;
      float r = 14.5F + 0.9F * i;
      float lean = 0.5F - 0.12F * i;
      float dir = i * 1.9F;
      out[0] = Mth.cos(a) * r;
      out[2] = Mth.sin(a) * r;
      out[1] = -8.0F + 5.5F * i * 0.9F + Mth.sin(a - dir) * r * lean;
      out[1] = Math.min(out[1], 17.0F);
   }

   private static void dragon(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      int n = 46;
      float solid = Mth.clamp(k, 0.0F, 1.0F);
      sink.draw(
         m,
         Auras.light(Auras.BEAM),
         (pose, vc) -> {
            float[] a = new float[3];
            float[] b = new float[3];

            for (int s = 0; s < n; s++) {
               float f = (float)s / n;
               float g = (float)(s + 1) / n;
               body(f, t, a);
               body(g, t, b);
               float w = 5.2F * thick(f);
               float v = 5.2F * thick(g);
               Auras.quad(
                  vc,
                  pose,
                  a[0],
                  a[1] - w,
                  a[2],
                  a[0],
                  a[1] + w,
                  a[2],
                  b[0],
                  b[1] + v,
                  b[2],
                  b[0],
                  b[1] - v,
                  b[2],
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  Auras.lit(Auras.mix(p[1], p[2], f), 0.6F * k),
                  Auras.lit(Auras.mix(p[1], p[2], g), 0.6F * k)
               );
            }
         }
      );
      sink.draw(
         m,
         Auras.glass(AuraExtras.solid()),
         (pose, vc) -> {
            float[] a = new float[3];
            float[] b = new float[3];
            float[] c = new float[3];
            float[][] axis = new float[3][3];

            for (int s = n - 1; s >= 1; s--) {
               float f = (s + 0.5F) / n;
               float w = 1.75F * thick(f);
               body((float)s / n, t, a);
               body((s + 1.0F) / n, t, b);
               body(f, t, c);
               float len = along(a, b, axis);
               float shine = (float)Math.pow(0.5F + 0.5F * Mth.sin(f * 14.0F - t * 5.0F), 4.0);
               int col = Auras.mix(Auras.mix(p[1], p[2], 0.15F + 0.75F * f), p[0], 0.55F * shine);
               if (s % 2 == 0) {
                  col = Auras.mix(col, p[2], 0.35F);
               }

               AuraExtras.box(vc, pose, c[0], c[1], c[2], axis, w, w, len * 0.56F, col, solid);
               AuraExtras.box(
                  vc,
                  pose,
                  c[0] + axis[1][0] * w * 0.55F,
                  c[1] + axis[1][1] * w * 0.55F,
                  c[2] + axis[1][2] * w * 0.55F,
                  axis,
                  w * 0.7F,
                  w * 0.55F,
                  len * 0.5F,
                  Auras.mix(p[0], p[1], 0.25F),
                  solid
               );
               if (s % 2 == 1 && f < 0.93F) {
                  float h = w * 0.75F;
                  AuraExtras.box(
                     vc,
                     pose,
                     c[0] - axis[1][0] * (w + h * 0.6F),
                     c[1] - axis[1][1] * (w + h * 0.6F),
                     c[2] - axis[1][2] * (w + h * 0.6F),
                     axis,
                     w * 0.22F,
                     h,
                     len * 0.3F,
                     p[0],
                     solid
                  );
               }
            }

            head(vc, pose, t, p, solid);
         }
      );
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         float[][] axis = new float[3][3];
         float[] h = new float[3];
         headAt(t, h, axis);

         for (int side = -1; side <= 1; side += 2) {
            float[] e = part(h, axis, side * 2.3F, -1.05F, 1.2F);
            Auras.billboard(vc, pose, e[0], e[1], e[2], 1.1F, Auras.lit(p[0], 0.75F * k));
         }

         Auras.billboard(vc, pose, h[0], h[1], h[2], 7.5F, Auras.lit(p[1], 0.14F * k));
      });
      sink.draw(
         m,
         Auras.light(Auras.SPARK),
         (pose, vc) -> {
            float[] a = new float[3];

            for (int i = 0; i < 44; i++) {
               float life = 1.0F + 0.9F * Auras.hash(i, 1, 511);
               float pr = t / life + Auras.hash(i, 2, 511) * 3.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               body(Auras.hash(i, round, 512), t - f * life, a);
               Auras.cross(
                  vc,
                  pose,
                  a[0] + (Auras.hash(i, round, 513) - 0.5F) * 5.0F,
                  a[1] + (Auras.hash(i, round, 514) - 0.5F) * 5.0F - f * 3.0F,
                  a[2] + (Auras.hash(i, round, 515) - 0.5F) * 5.0F,
                  0.65F * (1.0F - 0.5F * f),
                  Auras.lit(Auras.mix(p[0], p[1], f), (1.0F - f) * k)
               );
            }
         }
      );
   }

   private static void body(float f, float t, float[] out) {
      float go = t * 1.15F - f * 9.2F;
      float r = 15.0F + 1.6F * Mth.sin(go * 0.9F + 1.0F);
      out[0] = Mth.cos(go) * r;
      out[2] = Mth.sin(go) * r;
      out[1] = 1.0F + 10.5F * Mth.sin(go * 0.42F) + 1.4F * Mth.sin(go * 3.1F);
   }

   private static float thick(float f) {
      return Math.min(1.0F, 0.72F + f * 4.0F) * (float)Math.pow(1.0F - f, 0.55F) * 1.05F;
   }

   private static float along(float[] a, float[] b, float[][] axis) {
      float x = a[0] - b[0];
      float y = a[1] - b[1];
      float z = a[2] - b[2];
      float len = Math.max(1.0E-4F, Mth.sqrt(x * x + y * y + z * z));
      float flat = Math.max(1.0E-4F, Mth.sqrt(x * x + z * z));
      axis[2][0] = x / len;
      axis[2][1] = y / len;
      axis[2][2] = z / len;
      axis[0][0] = z / flat;
      axis[0][1] = 0.0F;
      axis[0][2] = -x / flat;
      float dx = axis[2][1] * axis[0][2];
      float dy = axis[2][2] * axis[0][0] - axis[2][0] * axis[0][2];
      float dz = -axis[2][1] * axis[0][0];
      float s = dy < 0.0F ? -1.0F : 1.0F;
      axis[1][0] = dx * s;
      axis[1][1] = dy * s;
      axis[1][2] = dz * s;
      return len;
   }

   private static void headAt(float t, float[] at, float[][] axis) {
      float[] a = new float[3];
      float[] b = new float[3];
      body(-0.012F, t, a);
      body(0.02F, t, b);
      along(a, b, axis);
      System.arraycopy(a, 0, at, 0, 3);
   }

   private static float[] part(float[] h, float[][] axis, float x, float y, float z) {
      return new float[]{
         h[0] + axis[0][0] * x + axis[1][0] * y + axis[2][0] * z,
         h[1] + axis[0][1] * x + axis[1][1] * y + axis[2][1] * z,
         h[2] + axis[0][2] * x + axis[1][2] * y + axis[2][2] * z
      };
   }

   private static void head(VertexConsumer vc, Pose pose, float t, int[] p, float alpha) {
      float[] h = new float[3];
      float[][] axis = new float[3][3];
      headAt(t, h, axis);
      int skin = Auras.mix(p[1], p[2], 0.12F);
      int dark = Auras.mix(p[1], p[2], 0.75F);
      float jaw = 0.5F + 0.5F * Mth.sin(t * 1.6F);
      Object[][] parts = new Object[][]{
         {0.0F, 0.0F, 0.0F, 2.1F, 1.8F, 2.1F, skin},
         {0.0F, 0.35F, 3.1F, 1.45F, 0.95F, 1.7F, skin},
         {0.0F, 1.75F + 0.5F * jaw, 2.5F, 1.25F, 0.4F, 1.9F, dark},
         {0.0F, -0.75F, 4.3F, 1.15F, 0.35F, 0.45F, p[0]},
         {1.5F, -1.75F, 0.9F, 0.75F, 0.4F, 1.1F, p[0]},
         {-1.5F, -1.75F, 0.9F, 0.75F, 0.4F, 1.1F, p[0]},
         {1.35F, -2.7F, -1.2F, 0.45F, 1.2F, 0.45F, p[0]},
         {-1.35F, -2.7F, -1.2F, 0.45F, 1.2F, 0.45F, p[0]},
         {1.5F, -3.9F, -2.2F, 0.36F, 0.5F, 1.3F, p[0]},
         {-1.5F, -3.9F, -2.2F, 0.36F, 0.5F, 1.3F, p[0]},
         {2.4F, -0.3F, -1.7F, 0.4F, 1.5F, 0.9F, dark},
         {-2.4F, -0.3F, -1.7F, 0.4F, 1.5F, 0.9F, dark},
         {0.0F, -2.2F, -2.0F, 0.4F, 1.1F, 1.2F, dark},
         {0.0F, 2.9F + 0.5F * jaw, 1.6F, 0.3F, 1.0F, 0.4F, p[0]},
         {1.82F, -1.05F, 1.2F, 0.4F, 0.5F, 0.6F, -1},
         {-1.82F, -1.05F, 1.2F, 0.4F, 0.5F, 0.6F, -1}
      };

      for (Object[] b : parts) {
         float[] c = part(h, axis, (Float)b[0], (Float)b[1], (Float)b[2]);
         AuraExtras.box(vc, pose, c[0], c[1], c[2], axis, (Float)b[3], (Float)b[4], (Float)b[5], (Integer)b[6], alpha);
      }

      for (int side = -1; side <= 1; side += 2) {
         for (int s = 0; s < 6; s++) {
            float[] c = part(h, axis, side * (1.6F + 0.75F * s), 0.4F + 0.7F * Mth.sin(t * 4.0F - s * 0.8F), 3.6F - 1.15F * s);
            AuraExtras.box(vc, pose, c[0], c[1], c[2], axis, 0.42F, 0.24F - 0.02F * s, 0.68F, p[0], alpha);
         }
      }
   }

   private static void kaiser(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      float pulse = 0.85F + 0.15F * Mth.sin(t * 1.7F);
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> Auras.uprightDisc(vc, pose, 0.0F, -3.0F, 10.6F, 17.0F, 0.0F, Auras.lit(p[1], 0.35F * pulse * k)));
      sink.draw(m, Auras.light(RAYS), (pose, vc) -> {
         Auras.uprightDisc(vc, pose, 0.0F, -3.0F, 10.4F, 19.0F, t * 0.16F, Auras.lit(p[1], 0.8F * pulse * k));
         Auras.uprightDisc(vc, pose, 0.0F, -3.0F, 10.2F, 14.0F, -t * 0.22F, Auras.lit(p[0], 0.55F * k));
      });
      rising(m, t, k, p[1], p[0], 34, 0.75F, 361, sink);
      sink.draw(
         m,
         Auras.light(CapeFx.starTexture()),
         (pose, vc) -> {
            for (int i = 0; i < 8; i++) {
               float a = -t * 0.8F + i * (float) (Math.PI * 2) / 8.0F;
               float y = 3.0F + 4.0F * Mth.sin(t * 0.9F + i * 1.6F);
               Auras.cross(
                  vc,
                  pose,
                  Mth.cos(a) * 14.0F,
                  y,
                  Mth.sin(a) * 14.0F,
                  2.3F + 0.5F * Mth.sin(t * 4.0F + i),
                  Auras.lit(i % 2 == 0 ? p[2] : p[0], 0.95F * k)
               );
            }
         }
      );
   }

   private static void daemon(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> Auras.uprightDisc(vc, pose, 0.0F, 2.0F, 10.6F, 16.0F, 0.0F, Auras.lit(p[2], 0.5F * k)));
      sink.draw(m, Auras.light(Auras.RUNES), (pose, vc) -> {
         Auras.uprightDisc(vc, pose, 0.0F, 2.0F, 10.4F, 15.5F, t * 0.35F, Auras.lit(p[1], (0.75F + 0.2F * Mth.sin(t * 2.2F)) * k));
         Auras.uprightDisc(vc, pose, 0.0F, 2.0F, 10.2F, 7.5F, -t * 0.6F, Auras.lit(p[0], 0.5F * k));
      });
      sink.draw(
         m,
         Auras.light(FLAME),
         (pose, vc) -> {
            for (int i = 0; i < 26; i++) {
               float life = 0.8F + 0.6F * Auras.hash(i, 1, 371);
               float pr = t / life + Auras.hash(i, 2, 371) * 4.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               float a = (i + 0.7F * Auras.hash(i, round, 372)) / 26.0F * (float) (Math.PI * 2);
               float r = 11.0F + 3.0F * Auras.hash(i, round, 373) - f * 2.0F;
               float y = Mth.lerp(Auras.hash(i, round, 374), 18.0F, 4.0F) - f * 15.0F;
               float h = (4.5F + 4.0F * Auras.hash(i, round, 375)) * (0.6F + 0.6F * f);
               float w = (2.4F + 1.4F * Auras.hash(i, 3, 371)) * (1.0F - 0.55F * f);
               float x = Mth.cos(a) * r;
               float z = Mth.sin(a) * r;
               float tx = -Mth.sin(a);
               float tz = Mth.cos(a);
               float lean = Mth.sin(t * 6.0F + i) * 1.1F;
               float s = Mth.clamp(Mth.sin(f * (float) Math.PI) * 1.4F, 0.0F, 1.0F) * k;
               int lo = Auras.lit(Auras.mix(p[0], p[1], f), s);
               int hi = Auras.lit(Auras.mix(p[1], p[2], f), s);
               Auras.quad(
                  vc,
                  pose,
                  x + tx * (lean - w),
                  y - h,
                  z + tz * (lean - w),
                  x + tx * (lean + w),
                  y - h,
                  z + tz * (lean + w),
                  x + tx * w,
                  y + h,
                  z + tz * w,
                  x - tx * w,
                  y + h,
                  z - tz * w,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  hi,
                  lo
               );
            }
         }
      );
      rising(m, t * 1.3F, k, p[1], p[0], 30, 0.7F, 376, sink);
   }

   private static void galaxie(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      float[][] o = new float[][]{
         {12.5F, 6.0F, 0.35F, 0.4F, 1.5F, 1.5F},
         {15.5F, 1.0F, -0.3F, 1.9F, 1.05F, 2.5F},
         {18.0F, 10.0F, 0.25F, 3.4F, 0.75F, 1.9F},
         {20.5F, -3.0F, 0.2F, 5.1F, 0.55F, 3.2F}
      };
      int[][] col = new int[][]{{-9816, -5222342}, {p[0], p[1]}, {-4655873, -13728040}, {-8016, -3638560}};
      sink.draw(m, Auras.light(Auras.BEAM), (pose, vc) -> {
         float[] a = new float[3];
         float[] b = new float[3];

         for (int i = 0; i < 4; i++) {
            for (int s = 0; s < 40; s++) {
               float f = s / 40.0F;
               float th = t * o[i][4] + i * 1.7F;
               orbit(o[i], th - f * 4.6F, a);
               orbit(o[i], th - (f + 0.025F) * 4.6F, b);
               int c = Auras.lit(Auras.mix(p[1], p[2], f), (float)Math.pow(1.0F - f, 1.2F) * 0.55F * k);
               float w = 0.55F * (1.0F - 0.6F * f);
               Auras.quad(vc, pose, a[0], a[1] - w, a[2], a[0], a[1] + w, a[2], b[0], b[1] + w, b[2], b[0], b[1] - w, b[2], 0.0F, 0.0F, 1.0F, 1.0F, c, c);
            }
         }
      });
      sink.draw(m, Auras.glass(PLANET), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < 4; i++) {
            orbit(o[i], t * o[i][4] + i * 1.7F, a);
            sphere(vc, pose, a[0], a[1], a[2], o[i][5], t * 1.2F + i, col[i][0], col[i][1], Mth.clamp(k, 0.0F, 1.0F));
         }
      });
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         float[] a = new float[3];

         for (int i = 0; i < 4; i++) {
            orbit(o[i], t * o[i][4] + i * 1.7F, a);
            Auras.billboard(vc, pose, a[0], a[1], a[2], o[i][5] * 2.0F, Auras.lit(col[i][1], 0.4F * k));
         }
      });
      sink.draw(
         m,
         Auras.glass(Auras.RING),
         (pose, vc) -> {
            float[] a = new float[3];
            orbit(o[3], t * o[3][4] + 5.1000004F, a);

            for (int q = 0; q < 2; q++) {
               float r = o[3][5] * (1.95F + 0.4F * q);
               Auras.quad(
                  vc,
                  pose,
                  a[0] - r,
                  a[1] - r * 0.3F,
                  a[2] - r,
                  a[0] + r,
                  a[1] + r * 0.3F,
                  a[2] - r,
                  a[0] + r,
                  a[1] + r * 0.3F,
                  a[2] + r,
                  a[0] - r,
                  a[1] - r * 0.3F,
                  a[2] + r,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  Auras.tint(-6464, 0.8F * k),
                  Auras.tint(-6464, 0.8F * k)
               );
            }
         }
      );
      sink.draw(
         m,
         Auras.light(CapeFx.starTexture()),
         (pose, vc) -> {
            for (int i = 0; i < 26; i++) {
               float life = 1.6F + 1.4F * Auras.hash(i, 1, 381);
               float pr = t / life + Auras.hash(i, 2, 381) * 5.0F;
               float s = Mth.sin(CapeFx.frac(pr) * (float) Math.PI);
               int round = (int)Math.floor(pr);
               float a = Auras.hash(i, round, 382) * (float) (Math.PI * 2);
               float r = 9.0F + 12.0F * Auras.hash(i, round, 383);
               Auras.cross(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  Mth.lerp(Auras.hash(i, round, 384), -18.0F, 17.0F),
                  Mth.sin(a) * r,
                  (0.8F + 1.1F * Auras.hash(i, 4, 381)) * s,
                  Auras.lit(p[0], s * 0.9F * k)
               );
            }
         }
      );
   }

   private static void orbit(float[] o, float a, float[] out) {
      out[0] = Mth.cos(a) * o[0];
      out[2] = Mth.sin(a) * o[0];
      out[1] = o[1] + Mth.sin(a - o[3]) * o[0] * o[2];
   }

   private static void eis(PoseStack m, float t, float k, int[] p, Auras.Sink sink) {
      int n = 9;
      sink.draw(
         m,
         Auras.glass(SOLID),
         (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float a = t * 0.7F + i * (float) (Math.PI * 2) / n;
               float r = 14.0F + 2.0F * Mth.sin(i * 2.4F);
               float y = 3.0F + 5.0F * Mth.sin(t * 0.8F + i * 1.9F);
               shard(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  y,
                  Mth.sin(a) * r,
                  1.15F + 0.45F * (i % 3),
                  4.2F + 1.5F * (i % 3),
                  t * 1.1F + i,
                  0.35F * Mth.sin(i * 3.1F),
                  p,
                  Mth.clamp(k, 0.0F, 1.0F)
               );
            }
         }
      );
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         for (int i = 0; i < n; i++) {
            float a = t * 0.7F + i * (float) (Math.PI * 2) / n;
            float r = 14.0F + 2.0F * Mth.sin(i * 2.4F);
            float y = 3.0F + 5.0F * Mth.sin(t * 0.8F + i * 1.9F);
            Auras.billboard(vc, pose, Mth.cos(a) * r, y, Mth.sin(a) * r, 4.2F, Auras.lit(p[2], 0.35F * k));
         }
      });
      sink.draw(m, Auras.glass(Auras.SNOW), (pose, vc) -> Auras.flakes(vc, pose, t, k, 34, 1.2F, 1.1F, -1, Auras.mix(p[1], -1, 0.5F), 0.7F, 0.8F, 391));
      sink.draw(
         m,
         Auras.light(CapeFx.starTexture()),
         (pose, vc) -> {
            for (int i = 0; i < 18; i++) {
               float life = 1.2F + Auras.hash(i, 1, 392);
               float pr = t / life + Auras.hash(i, 2, 392) * 5.0F;
               float s = Mth.sin(CapeFx.frac(pr) * (float) Math.PI);
               int round = (int)Math.floor(pr);
               float a = Auras.hash(i, round, 393) * (float) (Math.PI * 2);
               float r = 9.0F + 9.0F * Auras.hash(i, round, 394);
               Auras.cross(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  Mth.lerp(Auras.hash(i, round, 395), -16.0F, 18.0F),
                  Mth.sin(a) * r,
                  (1.0F + Auras.hash(i, 4, 392)) * s,
                  Auras.lit(p[1], s * k)
               );
            }
         }
      );
   }

   private static void rising(PoseStack m, float t, float k, int dark, int bright, int n, float size, int seed, Auras.Sink sink) {
      sink.draw(
         m,
         Auras.light(Auras.SPARK),
         (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float life = 1.8F + 1.4F * Auras.hash(i, 1, seed);
               float pr = t / life + Auras.hash(i, 2, seed) * 4.0F;
               float f = CapeFx.frac(pr);
               int round = (int)Math.floor(pr);
               float a = Auras.hash(i, round, seed + 1) * (float) (Math.PI * 2) + f * 0.9F;
               float r = 9.0F + 8.0F * Auras.hash(i, round, seed + 2);
               float y = Mth.lerp(f, 18.0F - 8.0F * Auras.hash(i, round, seed + 3), -20.0F);
               float s = Mth.sin(f * (float) Math.PI);
               float w = size * (0.6F + 0.8F * Auras.hash(i, 3, seed));
               Auras.cross(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  y,
                  Mth.sin(a) * r,
                  w,
                  Auras.lit(Auras.mix(dark, bright, Auras.hash(i, 4, seed)), s * k)
               );
            }
         }
      );
   }

   private static void sphere(VertexConsumer vc, Pose pose, float cx, float cy, float cz, float r, float spin, int lightCol, int darkCol, float alpha) {
      int n = 12;
      int h = 7;

      for (int y = 0; y < h; y++) {
         float a0 = (float) Math.PI * y / h;
         float a1 = (float) Math.PI * (y + 1) / h;

         for (int x = 0; x < n; x++) {
            float b0 = (float) (Math.PI * 2) * x / n;
            float b1 = (float) (Math.PI * 2) * (x + 1) / n;
            float[][] q = new float[][]{{b0, a0}, {b1, a0}, {b1, a1}, {b0, a1}};

            for (float[] e : q) {
               float nx = Mth.sin(e[1]) * Mth.cos(e[0]);
               float ny = -Mth.cos(e[1]);
               float nz = Mth.sin(e[1]) * Mth.sin(e[0]);
               float day = Mth.clamp(0.62F - 0.55F * ny + 0.35F * nx, 0.15F, 1.0F);
               int c = Auras.mix(Auras.mix(-16120300, darkCol, Math.min(1.0F, day * 1.5F)), lightCol, Mth.clamp(day * 1.4F - 0.5F, 0.0F, 1.0F));
               vc.addVertex(pose, cx + nx * r, cy + ny * r, cz + nz * r)
                  .setColor(Auras.tint(c, alpha))
                  .setUv((e[0] + spin) / (float) (Math.PI * 2), e[1] / (float) Math.PI)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(15728880)
                  .setNormal(pose, nx, ny, nz);
            }
         }
      }
   }

   private static void shard(VertexConsumer vc, Pose pose, float cx, float cy, float cz, float w, float h, float spin, float lean, int[] p, float alpha) {
      float[] shade = new float[]{0.0F, 0.55F, 0.85F, 0.3F};

      for (int i = 0; i < 4; i++) {
         float a = spin + i * (float) (Math.PI / 2);
         float b = a + (float) (Math.PI / 2);
         float ax = Mth.cos(a) * w;
         float az = Mth.sin(a) * w;
         float bx = Mth.cos(b) * w;
         float bz = Mth.sin(b) * w;
         int c = Auras.mix(p[0], p[2], shade[i] * 0.8F);
         int tip = Auras.mix(-1, p[1], shade[i] * 0.6F);

         for (int s = -1; s <= 1; s += 2) {
            float ty = cy + s * h * (s < 0 ? 1.0F : 0.7F);
            float tx = cx + lean * s * -h * 0.4F;
            Auras.quad(
               vc,
               pose,
               tx,
               ty,
               cz,
               tx,
               ty,
               cz,
               cx + bx,
               cy,
               cz + bz,
               cx + ax,
               cy,
               cz + az,
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               Auras.tint(tip, 0.95F * alpha),
               Auras.tint(c, 0.82F * alpha)
            );
         }
      }
   }

   private static void textures() {
      if (!ready) {
         ready = true;
         TextureManager tm = Minecraft.getInstance().getTextureManager();
         tm.register(STAR5, Compat.smoothTexture("aura star5", gray(128, g -> {
            for (int ix = 8; ix >= 0; ix--) {
               g.setColor(ix == 0 ? Color.WHITE : new Color(255, 255, 255, 14));
               Path2D s = CapeArt.star(64.0, 66.0, 40.0, 18.0, 5, 0.0);
               if (ix > 0) {
                  g.setStroke(new BasicStroke(ix * 4.0F, 1, 1));
                  g.draw(s);
               } else {
                  g.fill(s);
               }
            }
         })));
         tm.register(RAYS, Compat.smoothTexture("aura rays", shade(256, (x, y) -> {
            double r = Math.hypot(x, y);
            double a = Math.atan2(y, x);
            if (r >= 1.0) {
               return 0.0;
            } else {
               double wave = 0.5 + 0.5 * Math.cos(a * 24.0);
               double big = 0.5 + 0.5 * Math.cos(a * 8.0);
               double reach = 0.62 + 0.36 * Math.pow(big, 3.0);
               double ray = Math.pow(wave, 7.0 + 10.0 * r) * Math.max(0.0, 1.0 - r / reach) * 1.5;
               double band = Math.exp(-Math.pow((r - 0.3) / 0.014, 2.0)) + 0.55 * Math.exp(-Math.pow((r - 0.35) / 0.008, 2.0));
               return (r < 0.3 ? 0.0 : Math.min(1.0, ray)) + band;
            }
         })));
         NativeImage planet = new NativeImage(64, 32, false);

         for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
               double n = ArtCapes.fbm(8.0 + 2.2 * Math.cos(x * Math.PI / 32.0), 8.0 + 2.2 * Math.sin(x * Math.PI / 32.0) + y * 0.12, 398);
               int v = (int)Mth.clamp(215.0 + 40.0 * Math.sin(y * 0.8 + n * 7.0) + 60.0 * (n - 0.5), 120.0, 255.0);
               planet.setPixel(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
         }

         tm.register(PLANET, Compat.smoothTexture("aura planet", planet));
         tm.register(FLAME, Compat.smoothTexture("aura flame", shade(64, (x, y) -> {
            double h = (1.0 - y) / 2.0;
            double w = 0.8 * Math.sqrt(Math.max(0.0, h)) * Math.pow(Math.max(0.0, 1.0 - h), 0.8) * 1.7;
            double d = w <= 0.02 ? 9.0 : Math.abs(x + 0.12 * Math.sin(h * 6.0)) / w;
            return d >= 1.0 ? 0.0 : Math.pow(1.0 - d, 0.9) * Math.min(1.0, h * 7.0) * (1.0 - 0.45 * h);
         })));
         NativeImage solid = new NativeImage(4, 4, false);

         for (int i = 0; i < 16; i++) {
            solid.setPixel(i % 4, i / 4, -1);
         }

         tm.register(SOLID, Compat.smoothTexture("aura solid", solid));
      }
   }

   private static NativeImage shade(int n, VipAuras.Field f) {
      NativeImage img = new NativeImage(n, n, false);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            int c = (int)Math.round(255.0 * Math.max(0.0, Math.min(1.0, f.at((x + 0.5) / n * 2.0 - 1.0, (y + 0.5) / n * 2.0 - 1.0))));
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   private static NativeImage gray(int n, Consumer<Graphics2D> paint) {
      BufferedImage b = new BufferedImage(n, n, 2);
      Graphics2D g = b.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      paint.accept(g);
      g.dispose();
      NativeImage img = new NativeImage(n, n, false);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            int c = b.getRGB(x, y) >>> 24;
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   private interface Field {
      double at(double var1, double var3);
   }
}
