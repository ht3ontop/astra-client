package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.AdditiveGlow;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class Auras {
   private static final float RADIUS = 12.5F;
   public static final Map<String, Auras.Aura> ALL = new LinkedHashMap<>();
   static final Identifier GLOW = Identifier.fromNamespaceAndPath("astrax", "aura/glow");
   static final Identifier SPARK = Identifier.fromNamespaceAndPath("astrax", "aura/spark");
   static final Identifier RING = Identifier.fromNamespaceAndPath("astrax", "aura/ring");
   static final Identifier BEAM = Identifier.fromNamespaceAndPath("astrax", "aura/beam");
   static final Identifier SNOW = Identifier.fromNamespaceAndPath("astrax", "aura/snow");
   private static final Identifier YINYANG = Identifier.fromNamespaceAndPath("astrax", "aura/yinyang");
   static final Identifier RUNES = Identifier.fromNamespaceAndPath("astrax", "aura/runes");
   private static final Identifier GALAXY = Identifier.fromNamespaceAndPath("astrax", "aura/galaxy");
   private static final Identifier PETAL = Identifier.fromNamespaceAndPath("astrax", "aura/petal");
   private static boolean ready;
   private static boolean inMenu;
   static int lod;
   private static boolean others;
   private static boolean front;
   private static final int PAINT_LIGHT = 0;
   private static final int PAINT_TINT = 1;
   private static final int PAINT_DARK = 2;
   private static final int PAINT_CORE = 3;

   private static void add(Auras.Aura a) {
      ALL.put(a.id(), a);
   }

   static void register() {
      for (Auras.Aura a : ALL.values()) {
         Cosmetics.auraDef(a.id(), a.en(), a.de());
      }
   }

   static void ensureTextures() {
      if (!ready) {
         ready = true;
         TextureManager tm = Minecraft.getInstance().getTextureManager();
         tm.register(GLOW, Compat.smoothTexture("aura glow", radial(64, 0.0F, 1.0F, 1.6F)));
         tm.register(SPARK, Compat.smoothTexture("aura spark", radial(16, 0.0F, 1.0F, 2.2F)));
         tm.register(RING, Compat.smoothTexture("aura ring", ring()));
         tm.register(BEAM, Compat.smoothTexture("aura beam", beam()));
         tm.register(SNOW, Compat.smoothTexture("aura snow", AuraArt.snowflake()));
         tm.register(YINYANG, Compat.smoothTexture("aura yinyang", AuraArt.yinYang()));
         tm.register(RUNES, Compat.smoothTexture("aura runes", AuraArt.runes()));
         tm.register(GALAXY, Compat.smoothTexture("aura galaxy", AuraArt.galaxy()));
         tm.register(PETAL, Compat.smoothTexture("aura petal", AuraArt.petal()));
      }
   }

   private static NativeImage radial(int size, float inner, float outer, float power) {
      NativeImage img = new NativeImage(size, size, false);
      float r = size / 2.0F;

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            float d = (float)Math.hypot(x + 0.5F - r, y + 0.5F - r) / r;
            float v = d <= inner ? 1.0F : (d >= outer ? 0.0F : (float)Math.pow(1.0F - (d - inner) / (outer - inner), power));
            int c = Math.round(v * 255.0F);
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   private static NativeImage ring() {
      int size = 64;
      NativeImage img = new NativeImage(size, size, false);
      float r = size / 2.0F;

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            float d = (float)Math.hypot(x + 0.5F - r, y + 0.5F - r) / r;
            float v = (float)Math.exp(-Math.pow((d - 0.78F) / 0.07F, 2.0)) + 0.25F * (float)Math.exp(-Math.pow((d - 0.78F) / 0.2F, 2.0));
            int c = Math.round(Math.min(1.0F, v) * 255.0F);
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   private static NativeImage beam() {
      int size = 32;
      NativeImage img = new NativeImage(size, size, false);

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            float d = (x + 0.5F - size / 2.0F) / (size / 2.0F);
            float v = (float)Math.exp(-d * d * 6.0F) * 0.7F + (float)Math.exp(-d * d * 50.0F) * 0.3F;
            int c = Math.round(Math.min(1.0F, v) * 255.0F);
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   static float hash(int x, int y, int seed) {
      int h = x * 374761393 + y * 668265263 + seed * 1442695041;
      h = (h ^ h >>> 13) * 1274126177;
      return ((h ^ h >>> 16) & 16777215) / 1.6777215E7F;
   }

   public static RenderType light(Identifier texture) {
      return AdditiveGlow.soft(texture);
   }

   static RenderType glass(Identifier texture) {
      return Compat.glow(texture);
   }

   public static int lit(int c, float s) {
      s = Mth.clamp(s, 0.0F, 1.0F);
      if (!AdditiveGlow.additive()) {
         return Math.round(s * 255.0F) << 24 | c & 16777215;
      } else {
         int r = Math.round((c >> 16 & 0xFF) * s);
         int g = Math.round((c >> 8 & 0xFF) * s);
         int b = Math.round((c & 0xFF) * s);
         int a = inMenu ? Math.round(Mth.clamp(s * 1.6F, 0.12F, 1.0F) * 255.0F) : 255;
         return a << 24 | r << 16 | g << 8 | b;
      }
   }

   public static BiConsumer<Pose, VertexConsumer> menu(BiConsumer<Pose, VertexConsumer> geo) {
      return (pose, vc) -> {
         inMenu = true;

         try {
            geo.accept(pose, vc);
         } finally {
            inMenu = false;
         }
      };
   }

   static int tint(int c, float a) {
      return Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F) << 24 | c & 16777215;
   }

   private static int color(Auras.Aura a, float t, float f) {
      if (a.rainbow()) {
         int c = Color.HSBtoRGB(((t * 0.15F + f * 0.3F) % 1.0F + 1.0F) % 1.0F, 0.85F, 1.0F);
         return mix(-1, c, 0.4F + 0.6F * Math.min(1.0F, f * 2.0F));
      } else {
         return mix(a.core(), a.edge(), Math.min(1.0F, 0.15F + f * 1.1F));
      }
   }

   public static int mix(int a, int b, float t) {
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   public static Auras.Sink far(Auras.Sink sink, int level) {
      return (m, type, geo) -> {
         boolean f = AdditiveGlow.culls(type);
         sink.draw(m, type, (pose, vc) -> {
            int ol = lod;
            boolean oo = others;
            boolean of = front;
            lod = level;
            others = true;
            front = f;

            try {
               geo.accept(pose, vc);
            } finally {
               lod = ol;
               others = oo;
               front = of;
            }
         });
      };
   }

   public static void render(String id, PoseStack matrices, float age, Auras.Sink sink) {
      if (VipAuras.has(id)) {
         ensureTextures();
         matrices.pushPose();
         matrices.scale(0.0625F, 0.0625F, 0.0625F);
         VipAuras.render(id, matrices, age / 20.0F, ModConfig.get().auraIntensity, sink);
         matrices.popPose();
      } else {
         Auras.Aura a = ALL.get(id);
         if (a != null) {
            ensureTextures();
            float k = ModConfig.get().auraIntensity;
            float t = age / 20.0F;
            matrices.pushPose();
            matrices.scale(0.0625F, 0.0625F, 0.0625F);
            String sw0 = a.emblem();
            switch (sw0) {
               case "runes":
                  sink.draw(matrices, light(RUNES), (pose, vc) -> disc(vc, pose, -12.0F, 7.0F, t * 0.9F, lit(color(a, t, 0.6F), 0.75F * k)));
                  break;
               case "galaxy":
                  sink.draw(matrices, light(GLOW), (pose, vc) -> uprightDisc(vc, pose, 0.0F, 4.0F, 7.4F, 12.0F, 0.0F, lit(a.edge(), 0.22F * k)));
                  sink.draw(matrices, light(GALAXY), (pose, vc) -> {
                     uprightDisc(vc, pose, 0.0F, 4.0F, 7.2F, 11.0F, t * 0.4F, lit(color(a, t, 0.75F), 0.55F * k));
                     uprightDisc(vc, pose, 0.0F, 4.0F, 7.1F, 6.5F, -t * 0.7F + 1.3F, lit(color(a, t, 0.5F), 0.2F * k));
                  });
                  break;
               case "yinyang":
                  float bob = 0.5F * Mth.sin(t * 1.6F);
                  sink.draw(matrices, light(GLOW), (pose, vc) -> uprightDisc(vc, pose, 0.0F, 4.0F + bob, 7.2F, 10.5F, 0.0F, lit(-1, 0.35F * k)));
                  sink.draw(matrices, glass(YINYANG), (pose, vc) -> uprightDisc(vc, pose, 0.0F, 4.0F + bob, 7.0F, 7.0F, t * 0.7F, tint(-1, 0.97F * k)));
            }

            int n = a.streaks();
            if (n > 0) {
               if (a.extra().startsWith("smoke")) {
                  sink.draw(matrices, glass(BEAM), (pose, vc) -> streaks(vc, pose, a, t, k, n, 2));
               }

               sink.draw(matrices, glass(BEAM), (pose, vc) -> streaks(vc, pose, a, t, k, n, 1));
               sink.draw(matrices, light(BEAM), (pose, vc) -> {
                  streaks(vc, pose, a, t, k, n, 0);
                  streaks(vc, pose, a, t, k, n, 3);
               });
               sink.draw(matrices, light(SPARK), (pose, vc) -> {
                  heads(vc, pose, a, t, k, n);
                  dust(vc, pose, a, t, k, n);
               });
            }

            if (a.sparks() > 0) {
               sink.draw(matrices, light(SPARK), (pose, vc) -> sparks(vc, pose, a, t, k));
            }

            for (String extra : a.extras()) {
               extra(extra, a, matrices, t, k, sink);
            }

            matrices.popPose();
         }
      }
   }

   private static void extra(String extra, Auras.Aura a, PoseStack matrices, float t, float k, Auras.Sink sink) {
      switch (extra) {
         case "bolts":
            sink.draw(matrices, light(BEAM), (pose, vc) -> bolts(vc, pose, a, t, k));
            break;
         case "snow":
            sink.draw(matrices, glass(SNOW), (pose, vc) -> flakes(vc, pose, t, k, 30, 1.5F, 1.0F, -1, -2690561, 0.5F, 0.6F, 31));
            break;
         case "petals":
            sink.draw(matrices, glass(PETAL), (pose, vc) -> flakes(vc, pose, t, k, 46, 1.6F, 1.1F, a.edge(), mix(a.core(), a.edge(), 0.45F), 0.9F, 1.0F, 0));
            break;
         case "bubbles":
            sink.draw(matrices, light(RING), (pose, vc) -> bubbles(vc, pose, a, t, k));
            break;
         case "halo":
            sink.draw(matrices, light(RING), (pose, vc) -> {
               float pulse = 0.8F + 0.2F * Mth.sin(t * 2.4F);
               disc(vc, pose, -11.0F + 0.4F * Mth.sin(t * 1.5F), 5.0F, t * 0.6F, lit(color(a, t, 0.1F), pulse * k));
            });
            break;
         case "orbs":
            orbs(matrices, sink, t, k);
            break;
         default:
            AuraExtras.draw(extra, a, matrices, t, k, sink);
      }
   }

   private static void streakAt(int i, int n, Auras.Aura a, float t, float f, float[] out) {
      float r = 11.5F + 4.5F * hash(i, 1, 71);
      float yc = -7.0F + 23.0F * (i + 0.5F) / n + 1.5F * Mth.sin(t * 0.8F + i * 2.0F);
      float tilt = (hash(i, 2, 73) - 0.5F) * 1.1F + 0.15F * Mth.sin(t * 0.5F + i);
      float phi = hash(i, 3, 79) * (float) (Math.PI * 2) + t * 0.25F;
      float dir = hash(i, 9, 107) < 0.3F ? -1.0F : 1.0F;
      float omega = (1.8F + 1.4F * hash(i, 4, 83)) * (0.55F + 0.45F * a.speed());
      float head = hash(i, 5, 89) * (float) (Math.PI * 2) + t * omega * dir;
      float len = 1.4F + 1.0F * hash(i, 6, 97);
      float th = head - dir * len * f;
      float ca = Mth.cos(tilt);
      float sa = Mth.sin(tilt);
      float cp = Mth.cos(phi);
      float sp = Mth.sin(phi);
      float x = r * Mth.cos(th);
      float yl = -r * Mth.sin(th) * sa;
      float z = r * Mth.sin(th) * ca;
      float px = x * cp + z * sp;
      float pz = -x * sp + z * cp;
      out[0] = px;
      out[1] = yl + yc;
      out[2] = pz;
      out[3] = sa * sp;
      out[4] = ca;
      out[5] = sa * cp;
      out[6] = px / r;
      out[7] = yl / r;
      out[8] = pz / r;
   }

   private static float width(float f) {
      float g = 1.0F - f;
      return (float)Math.pow(g, 0.8F) * (1.0F + 0.5F * g * g * g * g * g * g);
   }

   private static float soft(float f) {
      float x = Mth.clamp(f / 0.38F, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float tip(float f) {
      return 0.25F + 0.75F * Mth.sqrt(Mth.clamp(f / 0.15F, 0.0F, 1.0F));
   }

   private static void streaks(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, int n, int paint) {
      float[] p0 = new float[9];
      float[] p1 = new float[9];
      int segs = lod == 0 ? 18 : (lod == 1 ? 10 : 6);
      int dark = mix(-16449016, a.edge(), 0.15F);

      for (int i = 0; i < n; i++) {
         float w = 1.1F + 0.5F * hash(i, 7, 101);
         if (paint == 1) {
            w *= 2.0F;
         } else if (paint == 2) {
            w *= 2.5F;
         } else if (paint == 3) {
            w *= 0.34F;
         }

         float tc = a.rainbow() ? t + i * 1.4F : t;
         float flick = a.flicker() > 0.0F && paint == 0 && hash((int)(t * 16.0F), i, 5) < 0.25F ? 1.0F - a.flicker() * 0.7F : 1.0F;
         streakAt(i, n, a, t, 0.0F, p1);

         for (int s = 0; s < segs; s++) {
            float f0 = (float)s / segs;
            float f1 = (float)(s + 1) / segs;
            float[] swap = p0;
            p0 = p1;
            p1 = swap;
            streakAt(i, n, a, t, f1, swap);
            float w0 = w * width(f0);
            float w1 = w * width(f1);
            float tip0 = 1.0F;
            float tip1 = 1.0F;
            if (paint == 0 || paint == 1) {
               tip0 = tip(f0);
               tip1 = tip(f1);
               w0 *= tip0;
               w1 *= tip1;
            } else if (paint == 2) {
               w0 *= 0.3F + 0.7F * soft(f0);
               w1 *= 0.3F + 0.7F * soft(f1);
            }

            int c0;
            int c1;
            if (paint == 0) {
               c0 = lit(color(a, tc, 0.3F + 0.7F * f0), (float)Math.pow(1.0F - f0, 1.3F) * k * flick);
               c1 = lit(color(a, tc, 0.3F + 0.7F * f1), (float)Math.pow(1.0F - f1, 1.3F) * k * flick);
            } else if (paint == 3) {
               c0 = lit(mix(color(a, tc, 0.0F), -1, 0.65F), (float)Math.pow(1.0F - f0, 2.2F) * 0.9F * k);
               c1 = lit(mix(color(a, tc, 0.0F), -1, 0.65F), (float)Math.pow(1.0F - f1, 2.2F) * 0.9F * k);
            } else if (paint == 1) {
               c0 = tint(color(a, tc, 0.85F), (float)Math.pow(1.0F - f0, 1.2F) * 0.42F * tip0 * k);
               c1 = tint(color(a, tc, 0.85F), (float)Math.pow(1.0F - f1, 1.2F) * 0.42F * tip1 * k);
            } else {
               c0 = tint(dark, (1.0F - f0) * soft(f0) * 0.68F * k);
               c1 = tint(dark, (1.0F - f1) * soft(f1) * 0.68F * k);
            }

            ribbon(vc, pose, p0, swap, 3, w0, w1, c0, c1);
            ribbon(vc, pose, p0, swap, 6, w0, w1, c0, c1);
         }
      }
   }

   private static void heads(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, int n) {
      float[] p = new float[9];

      for (int i = 0; i < n; i++) {
         streakAt(i, n, a, t, 0.0F, p);
         float tc = a.rainbow() ? t + i * 1.4F : t;
         float flick = a.flicker() > 0.0F && hash((int)(t * 16.0F), i, 5) < 0.25F ? 1.0F - a.flicker() * 0.7F : 1.0F;
         billboard(vc, pose, p[0], p[1], p[2], 2.2F, lit(color(a, tc, 0.3F), 0.55F * k * flick));
         billboard(vc, pose, p[0], p[1], p[2], 1.0F, lit(mix(color(a, tc, 0.0F), -1, 0.6F), 0.95F * k * flick));
      }
   }

   private static void dust(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k, int n) {
      float[] p = new float[9];

      for (int i = 0; i < n; i++) {
         float tc = a.rainbow() ? t + i * 1.4F : t;
         int j = 0;

         for (int dusts = lod == 0 ? 9 : (lod == 1 ? 4 : 0); j < dusts; j++) {
            float life = 0.8F + 0.5F * hash(i, j, 111);
            float pr = t / life + hash(j, i, 113);
            float f = pr - (float)Math.floor(pr);
            int round = (int)Math.floor(pr);
            streakAt(i, n, a, t - f * life, 0.05F, p);
            float s = (0.35F + 0.35F * hash(i, j + round, 117)) * (1.0F - 0.6F * f);
            cross(
               vc,
               pose,
               p[0] + (hash(round, j, 119) - 0.5F) * 1.8F,
               p[1] + (hash(round, i, 121) - 0.5F) * 1.8F + f * 1.5F,
               p[2] + (hash(round, j + i, 123) - 0.5F) * 1.8F,
               s,
               lit(mix(color(a, tc, 0.2F), -1, 0.25F), (1.0F - f) * 0.85F * k)
            );
         }
      }
   }

   private static void ribbon(VertexConsumer vc, Pose pose, float[] p0, float[] p1, int o, float w0, float w1, int c0, int c1) {
      quad(
         vc,
         pose,
         p0[0] - p0[o] * w0,
         p0[1] - p0[o + 1] * w0,
         p0[2] - p0[o + 2] * w0,
         p0[0] + p0[o] * w0,
         p0[1] + p0[o + 1] * w0,
         p0[2] + p0[o + 2] * w0,
         p1[0] + p1[o] * w1,
         p1[1] + p1[o + 1] * w1,
         p1[2] + p1[o + 2] * w1,
         p1[0] - p1[o] * w1,
         p1[1] - p1[o + 1] * w1,
         p1[2] - p1[o + 2] * w1,
         0.0F,
         0.0F,
         1.0F,
         1.0F,
         c0,
         c1
      );
   }

   private static void sparks(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k) {
      int n = lod == 0 ? a.sparks() : (lod == 1 ? (a.sparks() + 1) / 2 : (a.sparks() + 2) / 3);

      for (int i = 0; i < n; i++) {
         float life = 1.4F + hash(i, 3, 11) * 1.2F;
         float p = (t * a.speed() * 0.8F + hash(i, 5, 17) * life) % life / life;
         float ang = hash(i, 9, 23) * (float) (Math.PI * 2) + p * a.swirl() * 4.0F;
         float r = 9.5F + hash(i, 4, 7) * 8.0F + p * 2.0F;
         float y = Mth.lerp(p, 18.0F - hash(i, 10, 4) * 10.0F, -18.0F - hash(i, 8, 2) * 6.0F);
         float x = Mth.cos(ang) * r + Mth.sin(t * 3.0F + i) * 0.6F;
         float z = Mth.sin(ang) * r;
         float size = (0.7F + hash(i, 6, 3) * 0.9F) * (1.0F - p * 0.5F);
         float alpha = Mth.sin(p * (float) Math.PI) * k;
         if (a.flicker() > 0.5F && hash((int)(t * 25.0F), i, 1) < 0.3F) {
            alpha *= 0.2F;
         }

         float tc = a.rainbow() ? t + i * 0.9F : t;
         cross(vc, pose, x, y, z, size, lit(color(a, tc, 0.2F + p * 0.4F), alpha));
         if (lod < 2) {
            cross(vc, pose, x, y, z, size * 0.45F, lit(mix(color(a, tc, 0.0F), -1, 0.5F), alpha));
         }
      }
   }

   static void flakes(
      VertexConsumer vc, Pose pose, float t, float k, int n, float size, float sizeVar, int colA, int colB, float alphaMax, float fall, int seed
   ) {
      for (int i = 0; i < n; i++) {
         float life = (3.0F + hash(i, 3, 11 + seed) * 2.5F) / fall;
         float p = (t + hash(i, 5, 17 + seed) * life) % life / life;
         float ang = hash(i, 9, 23 + seed) * (float) (Math.PI * 2) + t * 0.35F + Mth.sin(t + i) * 0.2F;
         float r = 10.5F + hash(i, 4, 7 + seed) * 9.0F;
         float y = Mth.lerp(p, -22.0F, 18.0F);
         float x = Mth.cos(ang) * r + Mth.sin(t * 1.7F + i) * 1.5F;
         float z = Mth.sin(ang) * r;
         float s = size + hash(i, 6, 3 + seed) * sizeVar;
         float spin = t * (1.2F + hash(i, 1, 1 + seed) * 1.8F) * fall + i;
         float cs = Mth.cos(spin) * s;
         float sn = Mth.sin(spin) * s;
         float tilt = Mth.sin(spin * 0.7F) * s;
         float alpha = Mth.clamp(Mth.sin(p * (float) Math.PI) * 1.8F, 0.0F, 1.0F)
            * Mth.clamp(k, 0.0F, 1.0F)
            * alphaMax;
         int col = tint(hash(i, 2, 2 + seed) < 0.45F ? colA : colB, alpha);
         quad(
            vc, pose, x - cs, y - sn, z - tilt, x + sn, y - cs, z + tilt, x + cs, y + sn, z + tilt, x - sn, y + cs, z - tilt, 0.0F, 0.0F, 1.0F, 1.0F, col, col
         );
      }
   }

   private static void bubbles(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k) {
      int n = 14;

      for (int i = 0; i < n; i++) {
         float life = 2.0F + hash(i, 3, 211) * 1.5F;
         float p = (t * 0.8F + hash(i, 5, 213) * life) % life / life;
         float ang = hash(i, 9, 217) * (float) (Math.PI * 2) + t * 0.3F;
         float r = 8.5F + hash(i, 4, 219) * 8.0F;
         float y = Mth.lerp(p, 16.0F - hash(i, 7, 223) * 8.0F, -16.0F);
         float x = Mth.cos(ang) * r + Mth.sin(t * 2.5F + i) * 0.8F;
         float z = Mth.sin(ang) * r;
         float s = (0.9F + hash(i, 6, 227) * 0.9F) * (0.7F + 0.3F * p);
         float alpha = Mth.clamp(Mth.sin(p * (float) Math.PI) * 1.5F, 0.0F, 1.0F) * k * 0.9F;
         AuraExtras.bubble(vc, pose, x, y, z, s * 1.2F, lit(color(a, t, 0.75F), alpha));
      }
   }

   private static void bolts(VertexConsumer vc, Pose pose, Auras.Aura a, float t, float k) {
      int tick = (int)(t * 9.0F);
      int segs = 12;
      float[] xs = new float[segs + 1];
      float[] ys = new float[segs + 1];
      float[] zs = new float[segs + 1];

      for (int b = 0; b < 4; b++) {
         if (!(hash(tick, b, 41) < 0.25F)) {
            float ang = hash(tick, b, 43) * (float) (Math.PI * 2);
            float r = 10.5F + hash(tick, b, 47) * 4.0F;
            float y0 = 16.0F - hash(tick, b, 53) * 6.0F;
            float y1 = -14.0F + hash(tick, b, 59) * 10.0F;

            for (int s = 0; s <= segs; s++) {
               float f = (float)s / segs;
               float ja = ang + (s == 0 ? 0.0F : (hash(tick, b * 13 + s, 61) - 0.5F) * 0.42F);
               float jr = r + (s == 0 ? 0.0F : (hash(tick, b * 17 + s, 67) - 0.5F) * 3.4F);
               xs[s] = Mth.cos(ja) * jr;
               ys[s] = Mth.lerp(f, y0, y1);
               zs[s] = Mth.sin(ja) * jr;
            }

            for (int s = 0; s < segs; s++) {
               bolt(vc, pose, xs[s], ys[s], zs[s], xs[s + 1], ys[s + 1], zs[s + 1], a, k);
            }

            int from = 5;
            float bx = xs[from];
            float by = ys[from];
            float bz = zs[from];
            float side = hash(tick, b, 71) < 0.5F ? -1.0F : 1.0F;

            for (int s = 1; s <= 3; s++) {
               float ja = ang + side * 0.12F * s + (hash(tick, b * 19 + s, 73) - 0.5F) * 0.3F;
               float jr = r + 1.5F * s;
               float nx = Mth.cos(ja) * jr;
               float ny = by - 1.6F - 1.6F * hash(tick, b * 23 + s, 79);
               float nz = Mth.sin(ja) * jr;
               bolt(vc, pose, bx, by, bz, nx, ny, nz, a, k * 0.75F);
               bx = nx;
               by = ny;
               bz = nz;
            }
         }
      }
   }

   private static void bolt(VertexConsumer vc, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, Auras.Aura a, float k) {
      segment(vc, pose, x0, y0, z0, x1, y1, z1, 2.6F, lit(a.edge(), 0.35F * k));
      segment(vc, pose, x0, y0, z0, x1, y1, z1, 1.2F, lit(a.edge(), 0.85F * k));
      segment(vc, pose, x0, y0, z0, x1, y1, z1, 0.4F, lit(-1, k));
   }

   static void segment(VertexConsumer vc, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float w, int c) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float rl = Mth.sqrt(x0 * x0 + z0 * z0);
      float rx = rl > 0.001F ? x0 / rl : 1.0F;
      float rz = rl > 0.001F ? z0 / rl : 0.0F;
      float sx = dy * rz;
      float sy = dz * rx - dx * rz;
      float sz = -dy * rx;
      float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(sl < 1.0E-4F)) {
         sx = sx / sl * w;
         sy = sy / sl * w;
         sz = sz / sl * w;
         quad(
            vc, pose, x0 - sx, y0 - sy, z0 - sz, x0 + sx, y0 + sy, z0 + sz, x1 + sx, y1 + sy, z1 + sz, x1 - sx, y1 - sy, z1 - sz, 0.0F, 0.0F, 1.0F, 1.0F, c, c
         );
      }
   }

   private static void orbs(PoseStack matrices, Auras.Sink sink, float t, float k) {
      float ang = t * 1.5F;
      float r = 16.0F;
      float ox = Mth.cos(ang) * r;
      float oz = Mth.sin(ang) * r;
      float oy = 6.0F + 3.0F * Mth.sin(t * 2.0F);
      float dx = -ox;
      float dz = -oz;
      float dy = 9.0F - 3.0F * Mth.sin(t * 2.0F);
      sink.draw(
         matrices,
         light(GLOW),
         (pose, vc) -> {
            billboard(vc, pose, ox, oy, oz, 4.5F, lit(-1, 0.7F * k));
            billboard(vc, pose, ox, oy, oz, 2.0F, lit(-1, 1.0F * k));
            billboard(vc, pose, dx, dy, dz, 4.2F, lit(-2235137, 0.45F * k));

            for (int s = 1; s < 12; s++) {
               float back = ang - s * 0.1F;
               float f = 1.0F - s / 12.0F;
               billboard(
                  vc,
                  pose,
                  Mth.cos(back) * r,
                  6.0F + 3.0F * Mth.sin((t - s * 0.067F) * 2.0F),
                  Mth.sin(back) * r,
                  2.2F * f,
                  lit(-1, 0.4F * f * k)
               );
               billboard(
                  vc,
                  pose,
                  -Mth.cos(back) * r,
                  9.0F - 3.0F * Mth.sin((t - s * 0.067F) * 2.0F),
                  -Mth.sin(back) * r,
                  2.2F * f,
                  lit(-7563576, 0.35F * f * k)
               );
            }
         }
      );
      sink.draw(matrices, glass(GLOW), (pose, vc) -> billboard(vc, pose, dx, dy, dz, 2.6F, tint(-16448248, Mth.clamp(k, 0.0F, 1.0F))));
   }

   public static void cross(VertexConsumer vc, Pose pose, float x, float y, float z, float s, int c) {
      quad(vc, pose, x - s, y - s, z, x + s, y - s, z, x + s, y + s, z, x - s, y + s, z, 0.0F, 0.0F, 1.0F, 1.0F, c, c);
      quad(vc, pose, x, y - s, z - s, x, y - s, z + s, x, y + s, z + s, x, y + s, z - s, 0.0F, 0.0F, 1.0F, 1.0F, c, c);
   }

   static void billboard(VertexConsumer vc, Pose pose, float x, float y, float z, float s, int c) {
      cross(vc, pose, x, y, z, s, c);
      quad(vc, pose, x - s, y, z - s, x + s, y, z - s, x + s, y, z + s, x - s, y, z + s, 0.0F, 0.0F, 1.0F, 1.0F, c, c);
   }

   static void disc(VertexConsumer vc, Pose pose, float y, float r, float ang, int color) {
      float[] xs = new float[4];
      float[] zs = new float[4];

      for (int i = 0; i < 4; i++) {
         float a = ang + (float) (Math.PI / 2) * i + (float) (Math.PI / 4);
         xs[i] = Mth.cos(a) * r * Mth.SQRT_OF_TWO;
         zs[i] = Mth.sin(a) * r * Mth.SQRT_OF_TWO;
      }

      quad(vc, pose, xs[0], y, zs[0], xs[1], y, zs[1], xs[2], y, zs[2], xs[3], y, zs[3], 0.0F, 0.0F, 1.0F, 1.0F, color, color);
   }

   static void uprightDisc(VertexConsumer vc, Pose pose, float x, float y, float z, float r, float ang, int color) {
      float[] xs = new float[4];
      float[] ys = new float[4];

      for (int i = 0; i < 4; i++) {
         float a = ang + (float) (Math.PI / 2) * i + (float) (Math.PI / 4);
         xs[i] = x + Mth.cos(a) * r * Mth.SQRT_OF_TWO;
         ys[i] = y + Mth.sin(a) * r * Mth.SQRT_OF_TWO;
      }

      quad(vc, pose, xs[0], ys[0], z, xs[1], ys[1], z, xs[2], ys[2], z, xs[3], ys[3], z, 0.0F, 0.0F, 1.0F, 1.0F, color, color);
   }

   static void quad(
      VertexConsumer vc,
      Pose pose,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float u0,
      float v0,
      float u1,
      float v1,
      int c0,
      int c1
   ) {
      Matrix4f m = pose.pose();
      float a0 = m.m00() * x0 + m.m10() * y0 + m.m20() * z0 + m.m30();
      float b0 = m.m01() * x0 + m.m11() * y0 + m.m21() * z0 + m.m31();
      float d0 = m.m02() * x0 + m.m12() * y0 + m.m22() * z0 + m.m32();
      float a1 = m.m00() * x1 + m.m10() * y1 + m.m20() * z1 + m.m30();
      float b1 = m.m01() * x1 + m.m11() * y1 + m.m21() * z1 + m.m31();
      float d1 = m.m02() * x1 + m.m12() * y1 + m.m22() * z1 + m.m32();
      float a2 = m.m00() * x2 + m.m10() * y2 + m.m20() * z2 + m.m30();
      float b2 = m.m01() * x2 + m.m11() * y2 + m.m21() * z2 + m.m31();
      float d2 = m.m02() * x2 + m.m12() * y2 + m.m22() * z2 + m.m32();
      float a3 = m.m00() * x3 + m.m10() * y3 + m.m20() * z3 + m.m30();
      float b3 = m.m01() * x3 + m.m11() * y3 + m.m21() * z3 + m.m31();
      float d3 = m.m02() * x3 + m.m12() * y3 + m.m22() * z3 + m.m32();
      Matrix3f nm = pose.normal();
      float nx = nm.m10();
      float ny = nm.m11();
      float nz = nm.m12();
      float nl = nx * nx + ny * ny + nz * nz;
      if (nl > 1.0002F || nl < 0.9998F) {
         nl = 1.0F / (float)Math.sqrt(Math.max(1.0E-12F, nl));
         nx *= nl;
         ny *= nl;
         nz *= nl;
      }

      boolean one = true;
      boolean two = true;
      if (others) {
         Sculpt.countQuad();
      }

      if (front) {
         float s1 = facing(a0, b0, d0, a1, b1, d1, a2, b2, d2);
         float s2 = facing(a2, b2, d2, a3, b3, d3, a0, b0, d0);
         if (s1 > 0.0F && s2 > 0.0F) {
            two = false;
         } else if (s1 < 0.0F && s2 < 0.0F) {
            one = false;
         }
      }

      int ov = OverlayTexture.NO_OVERLAY;
      int li = 15728880;
      if (one) {
         vc.addVertex(a0, b0, d0, c0, u0, v0, ov, li, nx, ny, nz);
         vc.addVertex(a1, b1, d1, c0, u1, v0, ov, li, nx, ny, nz);
         vc.addVertex(a2, b2, d2, c1, u1, v1, ov, li, nx, ny, nz);
         vc.addVertex(a3, b3, d3, c1, u0, v1, ov, li, nx, ny, nz);
      }

      if (two) {
         vc.addVertex(a3, b3, d3, c1, u0, v1, ov, li, nx, ny, nz);
         vc.addVertex(a2, b2, d2, c1, u1, v1, ov, li, nx, ny, nz);
         vc.addVertex(a1, b1, d1, c0, u1, v0, ov, li, nx, ny, nz);
         vc.addVertex(a0, b0, d0, c0, u0, v0, ov, li, nx, ny, nz);
      }
   }

   private static float facing(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz) {
      float px = bx - ax;
      float py = by - ay;
      float pz = bz - az;
      float qx = cx - ax;
      float qy = cy - ay;
      float qz = cz - az;
      return -((py * qz - pz * qy) * ax + (pz * qx - px * qz) * ay + (px * qy - py * qx) * az);
   }

   private Auras() {
   }

   static {
      add(new Auras.Aura("aura_flame", "Flame Aura", "Flammen-Aura", -8054, -46576, 1.25F, 0.05F, 0.1F, 26, false, 5, "", "flames"));
      add(new Auras.Aura("aura_frost", "Frost Aura", "Frost-Aura", -852737, -12928769, 0.55F, 0.15F, 0.0F, 8, false, 5, "", "snow"));
      add(new Auras.Aura("aura_void", "Void Aura", "Void-Aura", -1591041, -9825576, 0.8F, 0.6F, 0.05F, 12, false, 5, "", "smoke+holes"));
      add(new Auras.Aura("aura_holy", "Holy Aura", "Heilige Aura", -26, -15814, 0.7F, 0.0F, 0.0F, 18, false, 4, "", "halo+feathers"));
      add(new Auras.Aura("aura_electric", "Electric Aura", "Blitz-Aura", -852993, -13665281, 1.6F, 0.2F, 0.85F, 14, false, 3, "", "bolts"));
      add(new Auras.Aura("aura_toxic", "Toxic Aura", "Gift-Aura", -983120, -12857046, 0.9F, 0.25F, 0.1F, 8, false, 5, "", "bubbles"));
      add(new Auras.Aura("aura_blood", "Blood Aura", "Blut-Aura", -20304, -3667426, 0.85F, 0.1F, 0.05F, 10, false, 5, "", "drops"));
      add(new Auras.Aura("aura_astra", "Astra Aura", "Astra-Aura", -10507, -5745161, 1.0F, 0.3F, 0.05F, 16, false, 5, "", "digits"));
      add(new Auras.Aura("aura_rainbow", "Rainbow Aura", "Regenbogen-Aura", -1, -49088, 1.0F, 0.3F, 0.0F, 22, true, 7, "", ""));
      add(new Auras.Aura("aura_yinyang", "Yin & Yang Aura", "Yin-Yang-Aura", -1, -3616544, 0.55F, 0.35F, 0.0F, 0, false, 0, "yinyang", "orbs"));
      add(new Auras.Aura("aura_arcane", "Magic Circle Aura", "Magiekreis-Aura", -2231041, -11567873, 0.7F, 0.3F, 0.0F, 16, false, 3, "runes", "glyphs"));
      add(new Auras.Aura("aura_inferno", "Hell Circle Aura", "Höllenkreis-Aura", -8054, -50672, 1.2F, 0.1F, 0.1F, 18, false, 3, "runes", "glyphs+flames"));
      add(new Auras.Aura("aura_galaxy", "Galaxy Aura", "Galaxie-Aura", -796161, -9815064, 0.5F, 0.5F, 0.0F, 34, false, 4, "galaxy", ""));
      add(new Auras.Aura("aura_sakura", "Sakura Aura", "Sakura-Aura", -3336, -29504, 0.5F, 0.2F, 0.0F, 0, false, 0, "", "petals+blossoms"));
      add(new Auras.Aura("aura_butterfly", "Butterfly Aura", "Schmetterlings-Aura", -1, -7550721, 0.5F, 0.2F, 0.0F, 0, false, 0, "", "butterflies"));
      add(new Auras.Aura("aura_firefly", "Firefly Aura", "Glühwürmchen-Aura", -131128, -4788166, 0.4F, 0.2F, 0.0F, 0, false, 0, "", "fireflies"));
      add(new Auras.Aura("aura_autumn", "Autumn Aura", "Herbst-Aura", -8032, -1547234, 0.5F, 0.2F, 0.0F, 0, false, 0, "", "leaves"));
      add(new Auras.Aura("aura_music", "Music Aura", "Musik-Aura", -1, -4952833, 0.7F, 0.2F, 0.0F, 0, false, 0, "", "notes"));
      add(new Auras.Aura("aura_pixel", "Pixel Aura", "Pixel-Aura", -1, -7578625, 0.7F, 0.2F, 0.0F, 0, false, 0, "", "cubes"));
      add(new Auras.Aura("aura_water", "Water Aura", "Wasser-Aura", -1771009, -13722625, 0.6F, 0.2F, 0.0F, 0, false, 0, "", "water"));
      add(new Auras.Aura("aura_ghost", "Ghost Aura", "Geister-Aura", -1049601, -7350017, 0.5F, 0.2F, 0.0F, 8, false, 0, "", "ghosts"));
   }

   public record Aura(
      String id,
      String en,
      String de,
      int core,
      int edge,
      float speed,
      float swirl,
      float flicker,
      int sparks,
      boolean rainbow,
      int streaks,
      String emblem,
      String extra,
      String[] extras
   ) {
      Aura(
         String id,
         String en,
         String de,
         int core,
         int edge,
         float speed,
         float swirl,
         float flicker,
         int sparks,
         boolean rainbow,
         int streaks,
         String emblem,
         String extra
      ) {
         this(id, en, de, core, edge, speed, swirl, flicker, sparks, rainbow, streaks, emblem, extra, extra.isEmpty() ? new String[0] : extra.split("\\+"));
      }
   }

   public interface Sink {
      void draw(PoseStack var1, RenderType var2, BiConsumer<Pose, VertexConsumer> var3);
   }
}
