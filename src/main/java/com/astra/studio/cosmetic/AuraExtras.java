package com.astra.studio.cosmetic;

import java.awt.Color;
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
import org.joml.Vector3f;

final class AuraExtras {
   private static final Identifier FLAME = id("flame");
   private static final Identifier DROP = id("drop");
   private static final Identifier FEATHER = id("feather");
   private static final Identifier DIGITS = id("digits");
   private static final Identifier GLYPHS = id("glyphs");
   private static final Identifier BLOSSOM = id("blossom");
   private static final Identifier WING = id("wing");
   private static final Identifier LEAF = id("leaf");
   private static final Identifier NOTES = id("notes");
   private static final Identifier GHOST = id("ghost");
   private static final Identifier SOLID = id("solid");
   private static boolean ready;

   private AuraExtras() {
   }

   private static Identifier id(String name) {
      return Identifier.fromNamespaceAndPath("astrax", "fx/auraextra/" + name);
   }

   static void draw(String extra, Auras.Aura a, PoseStack m, float t, float k, Auras.Sink sink) {
      textures();
      float solid = Mth.clamp(k, 0.0F, 1.0F);
      switch (extra) {
         case "flames":
            sink.draw(m, Auras.light(FLAME), (pose, vc) -> flames(vc, pose, a, t, k));
            break;
         case "drops":
            sink.draw(
               m,
               Auras.glass(DROP),
               (pose, vc) -> drops(vc, pose, t, 18, 401, Auras.mix(a.edge(), -16777216, 0.25F), Auras.mix(a.edge(), a.core(), 0.25F), solid, true)
            );
            sink.draw(m, Auras.light(DROP), (pose, vc) -> drops(vc, pose, t, 18, 401, a.edge(), a.core(), 0.35F * k, false));
            break;
         case "feathers":
            sink.draw(m, Auras.glass(FEATHER), (pose, vc) -> feathers(vc, pose, a, t, solid));
            break;
         case "digits":
            sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> digits(vc, pose, a, t, k, true));
            sink.draw(m, Auras.glass(DIGITS), (pose, vc) -> digits(vc, pose, a, t, solid, false));
            break;
         case "glyphs":
            sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> glyphs(vc, pose, a, t, k, true));
            sink.draw(m, Auras.light(GLYPHS), (pose, vc) -> glyphs(vc, pose, a, t, k, false));
            break;
         case "holes":
            holes(m, a, t, k, sink);
            break;
         case "blossoms":
            sink.draw(m, Auras.glass(BLOSSOM), (pose, vc) -> Auras.flakes(vc, pose, t, k, 9, 2.1F, 0.8F, -1, -7184, 0.95F, 0.75F, 433));
            break;
         case "butterflies":
            butterflies(m, a, t, k, sink);
            break;
         case "fireflies":
            fireflies(m, a, t, k, sink);
            break;
         case "leaves":
            sink.draw(m, Auras.glass(LEAF), (pose, vc) -> Auras.flakes(vc, pose, t, k, 20, 1.9F, 1.0F, -1547234, -3592166, 0.95F, 0.85F, 441));
            sink.draw(m, Auras.glass(LEAF), (pose, vc) -> Auras.flakes(vc, pose, t, k, 18, 1.7F, 1.0F, -871638, -6526428, 0.95F, 0.7F, 467));
            break;
         case "notes":
            sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> notes(vc, pose, t, 0.4F * k, true));
            sink.draw(m, Auras.glass(NOTES), (pose, vc) -> notes(vc, pose, t, solid, false));
            break;
         case "cubes":
            sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> cubes(vc, pose, a, t, 0.3F * k, true));
            sink.draw(m, Auras.glass(SOLID), (pose, vc) -> cubes(vc, pose, a, t, solid, false));
            break;
         case "water":
            water(m, a, t, k, sink);
            break;
         case "ghosts":
            ghosts(m, a, t, k, sink);
      }
   }

   private static void flames(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k) {
      int n = 16;

      for (int i = 0; i < n; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, 405, t, 0.8F, 0.5F);
         float ang = (i + 0.8F * Auras.hash(i, l.round, 406)) / n * (float) (Math.PI * 2);
         float r = 11.0F + 2.5F * Auras.hash(i, l.round, 407) - 1.5F * l.f;
         float y = Mth.lerp(Auras.hash(i, l.round, 408), 15.0F, 2.0F) - l.f * 12.0F;
         float h = (3.4F + 2.6F * Auras.hash(i, l.round, 409)) * (0.6F + 0.6F * l.f);
         float w = (2.6F + 1.2F * Auras.hash(i, 3, 405)) * (1.0F - 0.5F * l.f);
         float x = Mth.cos(ang) * r;
         float z = Mth.sin(ang) * r;
         float tx = -Mth.sin(ang);
         float tz = Mth.cos(ang);
         float lean = Mth.sin(t * 6.0F + i * 1.7F) * 1.2F;
         float s = l.show() * 0.95F * k;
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
            Auras.lit(a.edge(), s),
            Auras.lit(Auras.mix(a.core(), a.edge(), 0.25F + 0.5F * l.f), s)
         );
      }
   }

   private static void drops(VertexConsumer vc, Pose pose, float t, int n, int seed, int dark, int bright, float k, boolean cover) {
      for (int i = 0; i < n; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, seed, t, 1.5F, 0.9F);
         float ang = Auras.hash(i, l.round, seed + 1) * (float) (Math.PI * 2) + t * 0.2F;
         float r = 9.5F + 7.0F * Auras.hash(i, l.round, seed + 2);
         float fall = Math.max(0.0F, l.f - 0.3F) / 0.7F;
         float y = Mth.lerp(Auras.hash(i, l.round, seed + 3), -14.0F, 4.0F) + fall * fall * 15.0F;
         float s = (0.7F + 0.6F * Auras.hash(i, 4, seed)) * Math.min(1.0F, l.f / 0.3F) * (l.f > 0.85F ? (1.0F - l.f) / 0.15F : 1.0F);
         int c = Auras.mix(dark, bright, Auras.hash(i, 5, seed));
         sign(
            vc,
            pose,
            Mth.cos(ang) * r,
            y,
            Mth.sin(ang) * r,
            s,
            s * (1.3F + 0.9F * fall),
            0.0F,
            cover ? Auras.tint(c, k) : Auras.lit(c, k),
            0.0F,
            1.0F
         );
      }
   }

   private static void feathers(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k) {
      for (int i = 0; i < 11; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, 411, t, 5.0F, 2.5F);
         float swing = Mth.sin(t * 1.5F + i * 2.1F);
         float ang = Auras.hash(i, l.round, 412) * (float) (Math.PI * 2) + swing * 0.22F + t * 0.12F;
         float r = 11.0F + 6.0F * Auras.hash(i, l.round, 413);
         float y = Mth.lerp(l.f, -19.0F, 15.0F) + Math.abs(swing) * 1.2F;
         float s = 1.5F + 0.8F * Auras.hash(i, 4, 411);
         sign(
            vc,
            pose,
            Mth.cos(ang) * r,
            y,
            Mth.sin(ang) * r,
            s,
            s * 1.9F,
            1.2F + swing * 0.75F,
            Auras.tint(Auras.mix(-1, a.edge(), 0.12F * (i % 3)), 0.95F * l.show() * k),
            0.0F,
            1.0F
         );
      }
   }

   private static void digits(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, boolean glow) {
      for (int i = 0; i < 9; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, 415, t, 3.2F, 1.6F);
         float ang = Auras.hash(i, l.round, 416) * (float) (Math.PI * 2) + t * 0.45F;
         float r = 12.0F + 4.5F * Auras.hash(i, l.round, 417);
         float y = Mth.lerp(l.f, 13.0F, -19.0F);
         float s = 1.7F + 0.9F * Auras.hash(i, 4, 415);
         float x = Mth.cos(ang) * r;
         float z = Mth.sin(ang) * r;
         int c = Auras.mix(a.edge(), i % 3 == 0 ? -38187 : (i % 3 == 1 ? -8738561 : a.edge()), 0.7F);
         if (glow) {
            Auras.billboard(vc, pose, x, y, z, s * 1.9F, Auras.lit(c, 0.32F * l.show() * k));
         } else {
            boolean turn = inside(pose, x, y, z);
            sign(
               vc,
               pose,
               x,
               y,
               z,
               s * 1.35F,
               s,
               Mth.sin(t * 1.3F + i) * 0.22F,
               Auras.tint(Auras.mix(c, -1, 0.3F), l.show() * k),
               turn ? 1.0F : 0.0F,
               turn ? 0.0F : 1.0F
            );
         }
      }
   }

   private static void glyphs(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, boolean glow) {
      int n = 9;

      for (int i = 0; i < n; i++) {
         float ang = t * 0.42F + i * (float) (Math.PI * 2) / n;
         float r = 13.5F + 1.5F * Mth.sin(i * 2.3F);
         float y = -1.0F + 8.0F * Mth.sin(i * 2.39F + 0.5F) + 1.3F * Mth.sin(t * 1.4F + i);
         float bright = 0.45F + 0.55F * (float)Math.pow(0.5F + 0.5F * Mth.sin(t * 1.9F + i * 1.3F), 2.0);
         float x = Mth.cos(ang) * r;
         float z = Mth.sin(ang) * r;
         if (glow) {
            Auras.billboard(vc, pose, x, y, z, 4.0F, Auras.lit(a.edge(), 0.4F * bright * k));
         } else {
            sign(
               vc,
               pose,
               x,
               y,
               z,
               2.1F,
               2.1F,
               0.0F,
               Auras.lit(Auras.mix(a.core(), a.edge(), 0.45F * (1.0F - bright)), bright * k),
               i % 8 / 8.0F,
               (i % 8 + 1) / 8.0F
            );
         }
      }
   }

   private static void holes(PoseStack m, Auras.Aura a, float t, float k, Auras.Sink sink) {
      float[][] at = new float[3][];

      for (int i = 0; i < 3; i++) {
         float ang = -t * 0.75F + i * (float) (Math.PI * 2) / 3.0F;
         at[i] = new float[]{
            Mth.cos(ang) * 15.0F, 3.0F + 7.0F * Mth.sin(t * 0.7F + i * 2.2F), Mth.sin(ang) * 15.0F
         };
      }

      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         for (float[] p : at) {
            sign(vc, pose, p[0], p[1], p[2], 5.2F, 5.2F, 0.0F, Auras.lit(a.edge(), 0.75F * k), 0.0F, 1.0F);
         }
      });
      sink.draw(m, Auras.glass(Auras.GLOW), (pose, vc) -> {
         for (float[] p : at) {
            for (int q = 0; q < 2; q++) {
               sign(vc, pose, p[0], p[1], p[2], 2.3F, 2.3F, 0.0F, Auras.tint(-16514808, Mth.clamp(k, 0.0F, 1.0F)), 0.0F, 1.0F);
            }
         }
      });
      sink.draw(
         m,
         Auras.light(Auras.RING),
         (pose, vc) -> {
            for (int ix = 0; ix < 3; ix++) {
               sign(
                  vc,
                  pose,
                  at[ix][0] * 1.02F,
                  at[ix][1],
                  at[ix][2] * 1.02F,
                  2.7F,
                  2.7F,
                  0.0F,
                  Auras.lit(Auras.mix(a.core(), a.edge(), 0.3F), 0.95F * k),
                  0.0F,
                  1.0F
               );
            }
         }
      );
      sink.draw(
         m,
         Auras.light(Auras.SPARK),
         (pose, vc) -> {
            for (int ix = 0; ix < 24; ix++) {
               float f = CapeFx.frac(t * (0.5F + 0.3F * Auras.hash(ix, 1, 421)) + Auras.hash(ix, 2, 421));
               float turn = ix * 2.4F + f * 5.0F;
               float r = 5.5F * (1.0F - f);
               float[] p = at[ix % 3];
               float len = Mth.sqrt(p[0] * p[0] + p[2] * p[2]);
               float tx = -p[2] / len;
               float tz = p[0] / len;
               Auras.cross(
                  vc,
                  pose,
                  p[0] + tx * Mth.cos(turn) * r,
                  p[1] + Mth.sin(turn) * r,
                  p[2] + tz * Mth.cos(turn) * r,
                  0.55F,
                  Auras.lit(a.core(), Math.min(1.0F, f * 3.0F) * k)
               );
            }
         }
      );
   }

   private static void butterflies(PoseStack m, Auras.Aura a, float t, float k, Auras.Sink sink) {
      int[] colors = new int[]{-11556609, -34104, -19142, -6591233, -12200012, -38310, -597158, -8399873};
      sink.draw(m, Auras.light(Auras.GLOW), (pose, vc) -> {
         float[] p = new float[4];

         for (int i = 0; i < colors.length; i++) {
            flight(i, t, p);
            Auras.billboard(vc, pose, p[0], p[1], p[2], 3.6F, Auras.lit(colors[i], 0.28F * k));
         }
      });
      sink.draw(
         m,
         Auras.glass(WING),
         (pose, vc) -> {
            float[] p = new float[4];
            float[] q = new float[4];

            for (int i = 0; i < colors.length; i++) {
               flight(i, t, p);
               flight(i, t + 0.06F, q);
               float fx = q[0] - p[0];
               float fy = (q[1] - p[1]) * 0.6F;
               float fz = q[2] - p[2];
               float len = Math.max(1.0E-4F, Mth.sqrt(fx * fx + fy * fy + fz * fz));
               fx /= len;
               fy /= len;
               fz /= len;
               float sl = Math.max(1.0E-4F, Mth.sqrt(fx * fx + fz * fz));
               float sx = -fz / sl;
               float sz = fx / sl;
               float ux = fy * sz;
               float uy = fz * sx - fx * sz;
               float uz = -fy * sx;
               if (uy > 0.0F) {
                  ux = -ux;
                  uy = -uy;
                  uz = -uz;
               }

               float flap = 0.35F + 0.95F * Mth.sin(t * (11.0F + 2.0F * Auras.hash(i, 1, 451)) + i * 1.9F);
               float size = 2.2F + 0.7F * Auras.hash(i, 2, 451);
               int c = Auras.tint(colors[i], 0.97F * Mth.clamp(k, 0.0F, 1.0F));

               for (int side = -1; side <= 1; side += 2) {
                  float wx = (sx * side * Mth.cos(flap) + ux * Mth.sin(flap)) * size;
                  float wy = uy * Mth.sin(flap) * size;
                  float wz = (sz * side * Mth.cos(flap) + uz * Mth.sin(flap)) * size;
                  float bx = fx * size;
                  float by = fy * size;
                  float bz = fz * size;
                  Auras.quad(
                     vc,
                     pose,
                     p[0] + bx,
                     p[1] + by,
                     p[2] + bz,
                     p[0] + bx + wx * 1.25F,
                     p[1] + by + wy * 1.25F,
                     p[2] + bz + wz * 1.25F,
                     p[0] - bx + wx * 1.25F,
                     p[1] - by + wy * 1.25F,
                     p[2] - bz + wz * 1.25F,
                     p[0] - bx,
                     p[1] - by,
                     p[2] - bz,
                     0.0F,
                     0.0F,
                     1.0F,
                     1.0F,
                     c,
                     c
                  );
               }
            }
         }
      );
      sink.draw(
         m,
         Auras.light(Auras.SPARK),
         (pose, vc) -> {
            float[] p = new float[4];

            for (int i = 0; i < 32; i++) {
               float f = CapeFx.frac(t * 0.8F + Auras.hash(i, 3, 452));
               flight(i % colors.length, t - f * 1.1F, p);
               float s = 0.45F * (1.0F - f);
               Auras.cross(
                  vc,
                  pose,
                  p[0] + (Auras.hash(i, 4, 452) - 0.5F) * 1.6F,
                  p[1] + f * 2.5F,
                  p[2] + (Auras.hash(i, 5, 452) - 0.5F) * 1.6F,
                  s,
                  Auras.lit(Auras.mix(colors[i % colors.length], -1, 0.4F), (1.0F - f) * 0.8F * k)
               );
            }
         }
      );
   }

   private static void flight(int i, float t, float[] out) {
      float dir = i % 3 == 0 ? -1.0F : 1.0F;
      float ang = dir * t * (0.55F + 0.25F * Auras.hash(i, 1, 453)) + i * 2.4F + 0.35F * Mth.sin(t * 1.1F + i);
      float r = 13.0F + 2.8F * Mth.sin(t * 0.8F + i * 1.7F);
      out[0] = Mth.cos(ang) * r;
      out[1] = -2.0F
         + 10.0F * Mth.sin(i * 2.6F)
         + 2.4F * Mth.sin(t * 1.3F + i * 2.1F)
         + 0.7F * Mth.sin(t * 5.0F + i);
      out[2] = Mth.sin(ang) * r;
   }

   private static void fireflies(PoseStack m, Auras.Aura a, float t, float k, Auras.Sink sink) {
      int n = 22;

      for (int layer = 0; layer < 2; layer++) {
         boolean glow = layer == 0;
         sink.draw(m, Auras.light(glow ? Auras.GLOW : Auras.SPARK), (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float u = t * (0.25F + 0.2F * Auras.hash(i, 1, 455));
               float ang = i * 2.4F + 1.3F * Mth.sin(u + i) + 0.6F * Mth.sin(u * 2.3F + i * 3.0F);
               float r = 12.5F + 4.5F * Mth.sin(u * 1.7F + i * 1.1F);
               float y = -1.0F + 14.0F * Mth.sin(i * 1.9F + 0.4F * Mth.sin(u)) + 2.5F * Mth.sin(u * 2.9F + i);
               float beat = (float)Math.pow(0.5F + 0.5F * Mth.sin(t * (1.1F + 0.8F * Auras.hash(i, 2, 455)) + i * 2.7F), 1.8F);
               float x = Mth.cos(ang) * r;
               float z = Mth.sin(ang) * r;
               if (glow) {
                  Auras.billboard(vc, pose, x, y, z, 2.6F + 1.2F * beat, Auras.lit(a.edge(), 0.6F * beat * k));
               } else {
                  Auras.billboard(vc, pose, x, y, z, 0.95F, Auras.lit(a.edge(), (0.25F + 0.75F * beat) * k));
                  Auras.billboard(vc, pose, x, y, z, 0.55F, Auras.lit(a.core(), (0.2F + 0.8F * beat) * k));
               }
            }
         });
      }
   }

   private static void notes(VertexConsumer vc, Pose pose, float t, float k, boolean glow) {
      for (int i = 0; i < 15; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, 461, t, 2.8F, 1.2F);
         float ang = Auras.hash(i, l.round, 462) * (float) (Math.PI * 2) + t * 0.3F + 0.2F * Mth.sin(t * 2.0F + i);
         float r = 11.5F + 5.0F * Auras.hash(i, l.round, 463);
         float hop = Math.abs(Mth.sin(t * 2.0F * (float) Math.PI + i % 2 * (float) (Math.PI / 2)));
         float y = Mth.lerp(l.f, 13.0F, -19.0F) - 1.1F * hop;
         float s = (1.9F + 0.7F * Auras.hash(i, 4, 461)) * (0.5F + 0.5F * l.show());
         int c = 0xFF000000 | Color.HSBtoRGB(CapeFx.frac(Auras.hash(i, l.round, 464)), 0.72F, 1.0F);
         float x = Mth.cos(ang) * r;
         float z = Mth.sin(ang) * r;
         if (glow) {
            Auras.billboard(vc, pose, x, y, z, s * 1.7F, Auras.lit(c, l.show() * k));
         } else {
            boolean turn = inside(pose, x, y, z);
            float u = i % 2 * 0.5F;
            sign(
               vc,
               pose,
               x,
               y,
               z,
               s,
               s,
               0.25F * Mth.sin(t * 2.0F * (float) Math.PI + i),
               Auras.tint(c, l.show() * k),
               turn ? u + 0.5F : u,
               turn ? u : u + 0.5F
            );
         }
      }
   }

   private static void cubes(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, boolean glow) {
      int[] colors = new int[]{-12984065, -7578625, -45128, -10682470, -10166};
      float[][] axis = new float[3][3];

      for (int i = 0; i < 30; i++) {
         AuraExtras.Life l = AuraExtras.Life.of(i, 471, t, 2.6F, 1.8F);
         float ang = Auras.hash(i, l.round, 472) * (float) (Math.PI * 2) + l.f * 1.9F;
         float r = 10.5F + 6.0F * Auras.hash(i, l.round, 473);
         float y = Mth.lerp(l.f, 15.0F - 7.0F * Auras.hash(i, l.round, 474), -18.0F);
         float s = (0.5F + 0.85F * Auras.hash(i, 4, 471)) * Math.min(1.0F, Math.min(l.f, 1.0F - l.f) * 5.0F);
         float x = Mth.cos(ang) * r;
         float z = Mth.sin(ang) * r;
         int c = colors[(int)(Auras.hash(i, l.round, 475) * 4.99F)];
         if (glow) {
            Auras.billboard(vc, pose, x, y, z, s * 3.0F, Auras.lit(c, k));
         } else {
            turned(axis, t * (0.8F + Auras.hash(i, 5, 471)) + i, 0.5F + 0.5F * Mth.sin(t * 0.7F + i));
            box(vc, pose, x, y, z, axis, s, s, s, c, k);
         }
      }
   }

   private static void water(PoseStack m, Auras.Aura a, float t, float k, Auras.Sink sink) {
      for (int layer = 0; layer < 3; layer++) {
         int which = layer;
         sink.draw(
            m,
            layer == 0 ? Auras.glass(Auras.BEAM) : Auras.light(Auras.BEAM),
            (pose, vc) -> {
               float[] p = new float[3];
               float[] q = new float[3];
               int segs = 54;

               for (int band = 0; band < 2; band++) {
                  for (int s = 0; s < segs; s++) {
                     float f0 = (float)s / segs;
                     float f1 = (float)(s + 1) / segs;
                     stream(band, f0, t, p);
                     stream(band, f1, t, q);
                     float w0 = band(f0) * (2.3F + 0.6F * Mth.sin(f0 * 26.0F - t * 7.0F));
                     float w1 = band(f1) * (2.3F + 0.6F * Mth.sin(f1 * 26.0F - t * 7.0F));
                     float up = 0.0F;
                     int c0;
                     int c1;
                     if (which == 0) {
                        c0 = Auras.tint(Auras.mix(a.edge(), -15974488, 0.35F), 0.85F * Math.min(1.0F, band(f0) * 1.5F) * Mth.clamp(k, 0.0F, 1.0F));
                        c1 = Auras.tint(Auras.mix(a.edge(), -15974488, 0.35F), 0.85F * Math.min(1.0F, band(f1) * 1.5F) * Mth.clamp(k, 0.0F, 1.0F));
                     } else if (which == 1) {
                        c0 = Auras.lit(a.edge(), 0.4F * band(f0) * k);
                        c1 = Auras.lit(a.edge(), 0.4F * band(f1) * k);
                     } else {
                        float g0 = (float)Math.pow(0.5F + 0.5F * Mth.sin(f0 * 21.0F - t * 6.0F + band), 3.0);
                        float g1 = (float)Math.pow(0.5F + 0.5F * Mth.sin(f1 * 21.0F - t * 6.0F + band), 3.0);
                        c0 = Auras.lit(a.core(), (0.2F + 0.8F * g0) * band(f0) * k);
                        c1 = Auras.lit(a.core(), (0.2F + 0.8F * g1) * band(f1) * k);
                        up = 0.3F;
                        w0 *= 0.28F;
                        w1 *= 0.28F;
                     }

                     float o = which == 2 ? 1.015F : 1.0F;
                     Auras.quad(
                        vc,
                        pose,
                        p[0] * o,
                        p[1] - w0 - up * w0 * 3.0F,
                        p[2] * o,
                        p[0] * o,
                        p[1] + w0 - up * w0 * 3.0F,
                        p[2] * o,
                        q[0] * o,
                        q[1] + w1 - up * w1 * 3.0F,
                        q[2] * o,
                        q[0] * o,
                        q[1] - w1 - up * w1 * 3.0F,
                        q[2] * o,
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

      sink.draw(m, Auras.glass(DROP), (pose, vc) -> drops(vc, pose, t, 12, 481, a.edge(), a.core(), 0.9F * Mth.clamp(k, 0.0F, 1.0F), true));
      sink.draw(
         m,
         Auras.light(Auras.RING),
         (pose, vc) -> {
            for (int i = 0; i < 10; i++) {
               AuraExtras.Life l = AuraExtras.Life.of(i, 485, t, 2.2F, 1.4F);
               float ang = Auras.hash(i, l.round, 486) * (float) (Math.PI * 2) + t * 0.3F;
               float r = 10.0F + 6.0F * Auras.hash(i, l.round, 487);
               bubble(
                  vc,
                  pose,
                  Mth.cos(ang) * r + Mth.sin(t * 2.4F + i) * 0.7F,
                  Mth.lerp(l.f, 14.0F, -15.0F),
                  Mth.sin(ang) * r,
                  0.9F + 0.8F * Auras.hash(i, 4, 485),
                  Auras.lit(a.core(), 0.8F * l.show() * k)
               );
            }
         }
      );
   }

   private static void stream(int b, float f, float t, float[] out) {
      float ang = (b == 0 ? 1.0F : -1.0F) * (f * (float) (Math.PI * 2) * 1.35F + t * 1.1F) + b * 2.2F;
      float r = 13.0F + 1.4F * Mth.sin(f * 9.0F + t * 2.0F + b) + b;
      out[0] = Mth.cos(ang) * r;
      out[1] = (b == 0 ? Mth.lerp(f, 14.0F, -10.0F) : Mth.lerp(f, 9.0F, -3.0F))
         + 2.2F * Mth.sin(f * 11.0F - t * 2.4F + b * 2.0F);
      out[2] = Mth.sin(ang) * r;
   }

   private static float band(float f) {
      return Mth.clamp(Mth.sin(f * (float) Math.PI) * 1.5F, 0.0F, 1.0F);
   }

   private static void ghosts(PoseStack m, Auras.Aura a, float t, float k, Auras.Sink sink) {
      int n = 5;
      sink.draw(
         m,
         Auras.light(Auras.GLOW),
         (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float ang = t * 0.5F + i * (float) (Math.PI * 2) / n;
               float y = -1.0F + 7.0F * Mth.sin(i * 2.5F) + 2.0F * Mth.sin(t * 1.5F + i * 1.3F);
               Auras.billboard(vc, pose, Mth.cos(ang) * 15.0F, y, Mth.sin(ang) * 15.0F, 6.0F, Auras.lit(a.edge(), 0.4F * k));

               for (int s = 1; s < 7; s++) {
                  float back = ang - s * 0.075F;
                  Auras.billboard(
                     vc,
                     pose,
                     Mth.cos(back) * 15.0F,
                     y + 0.5F * s,
                     Mth.sin(back) * 15.0F,
                     2.6F - 0.3F * s,
                     Auras.lit(a.edge(), 0.3F * (1.0F - s / 7.0F) * k)
                  );
               }
            }
         }
      );
      sink.draw(
         m,
         Auras.glass(GHOST),
         (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float ang = t * 0.5F + i * (float) (Math.PI * 2) / n;
               float y = -1.0F + 7.0F * Mth.sin(i * 2.5F) + 2.0F * Mth.sin(t * 1.5F + i * 1.3F);
               float s = 3.3F + 0.5F * Mth.sin(i * 4.0F);
               boolean shut = CapeFx.frac(t * 0.31F + i * 0.37F) < 0.05F;
               float tall = 1.0F + 0.06F * Mth.sin(t * 3.0F + i);
               sign(
                  vc,
                  pose,
                  Mth.cos(ang) * 15.4F,
                  y,
                  Mth.sin(ang) * 15.4F,
                  s / tall,
                  s * tall,
                  0.12F * Mth.sin(t * 1.5F + i * 1.3F + 1.0F),
                  Auras.tint(Auras.mix(a.core(), -1, 0.5F), 0.9F * Mth.clamp(k, 0.0F, 1.0F)),
                  shut ? 0.5F : 0.0F,
                  shut ? 1.0F : 0.5F
               );
            }
         }
      );
   }

   static void bubble(VertexConsumer vc, Pose pose, float x, float y, float z, float s, int c) {
      sign(vc, pose, x, y, z, s, s, 0.0F, c, 0.0F, 1.0F);
      float r = Math.max(0.01F, Mth.sqrt(x * x + z * z));
      float side = -0.36F * s;
      sign(vc, pose, x * 1.01F - z / r * side, y - 0.36F * s, z * 1.01F + x / r * side, s * 0.22F, s * 0.22F, 0.0F, c, 0.0F, 1.0F);
   }

   private static boolean inside(Pose pose, float x, float y, float z) {
      Vector3f at = pose.pose().transformPosition(new Vector3f(x, y, z));
      Vector3f out = pose.pose().transformDirection(new Vector3f(x, 0.0F, z));
      return out.length() > 3.0F * Mth.sqrt(x * x + z * z) ? out.z < 0.0F : out.dot(at) > 0.0F;
   }

   static void sign(VertexConsumer vc, Pose pose, float x, float y, float z, float w, float h, float spin, int c, float u0, float u1) {
      float r = Math.max(0.01F, Mth.sqrt(x * x + z * z));
      float tx = -z / r;
      float tz = x / r;
      float cs = Mth.cos(spin);
      float sn = Mth.sin(spin);
      float[] px = new float[4];
      float[] py = new float[4];
      float[][] e = new float[][]{{-w, -h}, {w, -h}, {w, h}, {-w, h}};

      for (int i = 0; i < 4; i++) {
         px[i] = e[i][0] * cs - e[i][1] * sn;
         py[i] = e[i][0] * sn + e[i][1] * cs;
      }

      float[] u = new float[]{u0, u1, u1, u0};
      float[] v = new float[]{0.0F, 0.0F, 1.0F, 1.0F};

      for (int side = 0; side < 2; side++) {
         for (int q = 0; q < 4; q++) {
            int i = side == 0 ? q : 3 - q;
            vc.addVertex(pose, x + tx * px[i], y + py[i], z + tz * px[i])
               .setColor(c)
               .setUv(u[i], v[i])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(pose, 0.0F, 1.0F, 0.0F);
         }
      }
   }

   static void turned(float[][] axis, float yaw, float pitch) {
      float cy = Mth.cos(yaw);
      float sy = Mth.sin(yaw);
      float cp = Mth.cos(pitch);
      float sp = Mth.sin(pitch);
      axis[0][0] = cy;
      axis[0][1] = 0.0F;
      axis[0][2] = -sy;
      axis[1][0] = sy * sp;
      axis[1][1] = cp;
      axis[1][2] = cy * sp;
      axis[2][0] = sy * cp;
      axis[2][1] = -sp;
      axis[2][2] = cy * cp;
   }

   static void box(VertexConsumer vc, Pose pose, float x, float y, float z, float[][] axis, float a, float b, float c, int color, float alpha) {
      float[] half = new float[]{a, b, c};

      for (int f = 0; f < 3; f++) {
         float[] n = axis[f];
         float[] u = axis[(f + 1) % 3];
         float[] v = axis[(f + 2) % 3];
         float hn = half[f];
         float hu = half[(f + 1) % 3];
         float hv = half[(f + 2) % 3];

         for (int s = -1; s <= 1; s += 2) {
            float shade = -n[1] * s * 0.3F + Math.abs(n[0]) * 0.1F - 0.04F;
            int col = shade >= 0.0F ? Auras.mix(color, -1, Math.min(1.0F, shade)) : Auras.mix(color, -16777216, Math.min(1.0F, -shade * 0.9F));
            float cx = x + n[0] * hn * s;
            float cy = y + n[1] * hn * s;
            float cz = z + n[2] * hn * s;
            float ux = u[0] * hu;
            float uy = u[1] * hu;
            float uz = u[2] * hu;
            float vx = v[0] * hv;
            float vy = v[1] * hv;
            float vz = v[2] * hv;
            int k = Auras.tint(col, alpha);
            Auras.quad(
               vc,
               pose,
               cx - ux - vx,
               cy - uy - vy,
               cz - uz - vz,
               cx + ux - vx,
               cy + uy - vy,
               cz + uz - vz,
               cx + ux + vx,
               cy + uy + vy,
               cz + uz + vz,
               cx - ux + vx,
               cy - uy + vy,
               cz - uz + vz,
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               k,
               k
            );
         }
      }
   }

   private static void textures() {
      if (!ready) {
         ready = true;
         TextureManager tm = Minecraft.getInstance().getTextureManager();
         tm.register(FLAME, Compat.smoothTexture("aura2 flame", AuraArt.flame()));
         tm.register(DROP, Compat.smoothTexture("aura2 drop", AuraArt.drop()));
         tm.register(FEATHER, Compat.smoothTexture("aura2 feather", AuraArt.feather()));
         tm.register(DIGITS, Compat.smoothTexture("aura2 digits", AuraArt.digits()));
         tm.register(GLYPHS, Compat.smoothTexture("aura2 glyphs", AuraArt.glyphs()));
         tm.register(BLOSSOM, Compat.smoothTexture("aura2 blossom", AuraArt.blossom()));
         tm.register(WING, Compat.smoothTexture("aura2 wing", AuraArt.wing()));
         tm.register(LEAF, Compat.smoothTexture("aura2 leaf", AuraArt.leaf()));
         tm.register(NOTES, Compat.smoothTexture("aura2 notes", AuraArt.notes()));
         tm.register(GHOST, Compat.smoothTexture("aura2 ghost", AuraArt.ghost()));
         NativeImage solid = new NativeImage(4, 4, false);

         for (int i = 0; i < 16; i++) {
            solid.setPixel(i % 4, i / 4, -1);
         }

         tm.register(SOLID, Compat.smoothTexture("aura2 solid", solid));
      }
   }

   static Identifier solid() {
      textures();
      return SOLID;
   }

   private record Life(float f, int round) {
      static AuraExtras.Life of(int i, int seed, float t, float base, float more) {
         float pr = t / (base + more * Auras.hash(i, 1, seed)) + Auras.hash(i, 2, seed) * 7.0F;
         return new AuraExtras.Life(CapeFx.frac(pr), (int)Math.floor(pr));
      }

      float show() {
         return Mth.clamp(Mth.sin(this.f * (float) Math.PI) * 1.7F, 0.0F, 1.0F);
      }
   }
}
