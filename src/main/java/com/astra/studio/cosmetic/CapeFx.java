package com.astra.studio.cosmetic;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.astra.studio.compat.Compat;
import com.astra.studio.glow.AdditiveGlow;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class CapeFx {
   static final int NONE = 0;
   static final int GLOW = 1;
   static final int BRIGHT = 2;
   static final int FULL = 3;
   private static final Map<String, CapeFx.Fx> ALL = new HashMap<>();
   private static final Map<String, Identifier> MASKS = new HashMap<>();
   private static final Identifier STAR = Identifier.fromNamespaceAndPath("astrax", "fx/twinkle");
   private static boolean starReady;

   static int lightOf(String id) {
      CapeFx.Fx fx = ALL.get(id);
      return fx != null && !fx.layers().isEmpty() ? fx.layers().get(0).wing() : 0;
   }

   private CapeFx() {
   }

   static void add(String id, int base, int[] pal, List<CapeFx.Layer> layers, CapeFx.Dust... dust) {
      ALL.put(id, new CapeFx.Fx(base, pal, layers, List.of(dust)));
   }

   static void forget(String id) {
      CapeFx.Fx old = ALL.remove(id);
      if (old != null) {
         for (int l = 0; l < old.layers().size(); l++) {
            Identifier tex = MASKS.remove(id + "_" + l);
            if (tex != null) {
               Minecraft.getInstance().getTextureManager().release(tex);
            }
         }
      }
   }

   static boolean has(String id) {
      return ALL.containsKey(id);
   }

   public static void render(Cosmetics.Def def, Cosmetics.Baked baked, PoseStack m, float age, Auras.Sink sink) {
      CapeFx.Fx fx = ALL.get(def.id());
      if (fx != null) {
         Auras.ensureTextures();
         star();
         Integer dye = Cosmetics.color(def);
         int[] pal = fx.pal();
         if (dye != null) {
            pal = new int[fx.pal().length];

            for (int i = 0; i < pal.length; i++) {
               pal[i] = recolor(fx.pal()[i], fx.base(), dye);
            }
         }

         float t = age / 20.0F;
         if (def.group("cape") != null) {
            m.pushPose();
            part(baked.normal, m);

            for (int k = 0; k < Cosmetics.CAPE_PARTS.length; k++) {
               ModelPart p = baked.parts.get(Cosmetics.CAPE_PARTS[k]);
               if (p == null) {
                  break;
               }

               part(p, m);
               plane(def, fx, m, t, pal, sink, 5.0F, -10.0F, 0.0F, 4.0F, k / 4.0F, 0.25F, 1.09F, false);
            }

            m.popPose();
         } else if (def.wings() && Sculpt.has(def)) {
            for (int side = 0; side < 2; side++) {
               String name = side == 0 ? "left" : "right";
               ModelPart p = baked.parts.get(name);
               if (p != null) {
                  float ts = t + side * 0.35F;
                  if (!fx.layers().isEmpty()) {
                     CapeFx.Shade shade = fx.layers().get(0).shade();
                     int[] colors = new int[825];
                     float[] uv = new float[2];

                     for (int i = 0; i < colors.length; i++) {
                        colors[i] = shade.at(i % 25 / 24.0F, i / 25 / 32.0F, ts, pal, uv);
                     }

                     Sculpt.shine(def, baked, m, name, colors, sink);
                  }

                  m.pushPose();
                  part(baked.normal, m);
                  part(p, m);
                  float w = side == 0 ? 16.0F : -16.0F;
                  dust(fx, m, ts, pal, sink, 0.0F, w, -12.0F, 21.0F, 0.0F, 1.0F, 2.3F);
                  dust(fx, m, ts, pal, sink, 0.0F, w, -12.0F, 21.0F, 0.0F, 1.0F, -0.7F);
                  m.popPose();
               }
            }
         } else if (def.wings()) {
            for (int sidex = 0; sidex < 2; sidex++) {
               ModelPart p = baked.parts.get(sidex == 0 ? "left" : "right");
               if (p != null) {
                  m.pushPose();
                  part(baked.normal, m);
                  part(p, m);
                  float w = sidex == 0 ? 14.0F : -14.0F;
                  plane(def, fx, m, t + sidex * 0.35F, pal, sink, 0.0F, w, -10.0F, 20.0F, 0.0F, 1.0F, 1.19F, sidex == 0);
                  plane(def, fx, m, t + sidex * 0.35F, pal, sink, 0.0F, w, -10.0F, 20.0F, 0.0F, 1.0F, -0.09F, sidex == 1);
                  m.popPose();
               }
            }
         }
      }
   }

   private static void part(ModelPart p, PoseStack m) {
      p.translateAndRotate(m);
   }

   static int recolor(int c, int base, int dye) {
      int r = c >> 16 & 0xFF;
      int g = c >> 8 & 0xFF;
      int b = c & 0xFF;
      return Math.min(r, Math.min(g, b)) > 215 ? c : Cosmetics.dyePixel(c, base, dye);
   }

   private static void plane(
      Cosmetics.Def def,
      CapeFx.Fx fx,
      PoseStack m,
      float t,
      int[] pal,
      Auras.Sink sink,
      float x0,
      float w,
      float y0,
      float h,
      float v0,
      float vh,
      float z,
      boolean flip
   ) {
      boolean cape = vh < 1.0F;

      for (int l = 0; l < fx.layers().size(); l++) {
         CapeFx.Layer layer = fx.layers().get(l);
         int nx = !cape ? 16 : (layer.square() ? 30 : 14);
         int ny = !cape ? 20 : (layer.square() ? 12 : 6);
         Identifier tex = mask(def.id(), l, layer, cape);
         float lift = (z > 0.0F ? 0.015F : -0.015F) * l;
         sink.draw(m, Auras.light(tex), (pose, vc) -> {
            int row = nx + 1;
            float[] us = new float[row * (ny + 1)];
            float[] vs = new float[row * (ny + 1)];
            float[] uv = new float[2];
            int[] cs = new int[row * (ny + 1)];

            for (int y = 0; y <= ny; y++) {
               for (int x = 0; x <= nx; x++) {
                  float u = (float)x / nx;
                  float v = v0 + vh * y / ny;
                  uv[0] = u;
                  uv[1] = v;
                  int i = y * row + x;
                  cs[i] = layer.shade().at(u, v, t, pal, uv);
                  us[i] = uv[0];
                  vs[i] = uv[1];
               }
            }

            for (int y = 0; y < ny; y++) {
               for (int x = 0; x < nx; x++) {
                  int a = y * row + x;
                  int b = a + 1;
                  int c = b + row;
                  int d = a + row;
                  if (!dark(cs[a]) || !dark(cs[b]) || !dark(cs[c]) || !dark(cs[d])) {
                     int[] order = flip ? new int[]{a, b, c, d} : new int[]{b, a, d, c};

                     for (int i : order) {
                        float px = x0 + w * (i % row) / nx;
                        float py = y0 + h * (i / row) / ny;
                        vertex(vc, pose, px, py, z + lift, us[i], vs[i], cs[i]);
                     }
                  }
               }
            }
         });
      }

      dust(fx, m, t, pal, sink, x0, w, y0, h, v0, vh, z);
   }

   private static void dust(CapeFx.Fx fx, PoseStack m, float t, int[] pal, Auras.Sink sink, float x0, float w, float y0, float h, float v0, float vh, float z) {
      for (CapeFx.Dust d : fx.dust()) {
         sink.draw(m, Auras.light(d.star() ? STAR : Auras.SPARK), (pose, vc) -> d.emit().run(t, pal, (u, v, hw, hh, ang, color) -> {
            if (!dark(color) && !(u < 0.0F) && !(u > 1.0F) && !(v < v0) && !(v >= v0 + vh) && !(v > 1.0F)) {
               float cx = x0 + w * u;
               float cy = y0 + h * (v - v0) / vh;
               float zz = z > 0.0F ? z + 0.16F : z - 0.16F;
               float ca = Mth.cos(ang);
               float sa = Mth.sin(ang);
               float[][] q = new float[][]{{-hw, -hh, 0.0F, 0.0F}, {hw, -hh, 1.0F, 0.0F}, {hw, hh, 1.0F, 1.0F}, {-hw, hh, 0.0F, 1.0F}};

               for (int i = 0; i < 4; i++) {
                  float[] p = q[z > 0.0F ? i : 3 - i];
                  vertex(vc, pose, cx + p[0] * ca - p[1] * sa, cy + p[0] * sa + p[1] * ca, zz, p[2], p[3], color);
               }
            }
         }));
      }
   }

   static boolean dark(int c) {
      return AdditiveGlow.additive() ? (c & 16777215) == 0 : c >>> 24 == 0;
   }

   private static void vertex(VertexConsumer vc, Pose pose, float x, float y, float z, float u, float v, int c) {
      vc.addVertex(pose, x / 16.0F, y / 16.0F, z / 16.0F)
         .setColor(c)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(pose, 0.0F, 0.0F, 1.0F);
   }

   private static Identifier mask(String id, int l, CapeFx.Layer layer, boolean cape) {
      String key = id + "_" + l;
      Identifier tex = MASKS.get(key);
      if (tex != null) {
         return tex;
      } else {
         tex = Identifier.fromNamespaceAndPath("astrax", "fx/cape/" + key);
         MASKS.put(key, tex);
         ArtCapes.Canvas c;
         if (layer.square()) {
            c = ArtCapes.Canvas.design(256, 256);
         } else if (cape) {
            c = ArtCapes.Canvas.design(160, 256);
         } else {
            c = new ArtCapes.Canvas(336, 480);
         }

         layer.mask().paint(c);
         NativeImage img = new NativeImage(c.w, c.h, false);

         for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
               int p = c.px[y * c.w + x];
               int v = p >>> 24 == 0 ? 0 : Math.max(p >> 16 & 0xFF, Math.max(p >> 8 & 0xFF, p & 0xFF));
               img.setPixel(x, y, AdditiveGlow.additive() ? v << 24 | v << 16 | v << 8 | v : v << 24 | 16777215);
            }
         }

         Minecraft.getInstance().getTextureManager().register(tex, Compat.smoothTexture("cape fx " + key, img));
         return tex;
      }
   }

   private static void star() {
      if (!starReady) {
         starReady = true;
         int n = 64;
         NativeImage img = new NativeImage(n, n, false);

         for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
               double dx = Math.abs(x + 0.5 - n / 2.0) / (n / 2.0);
               double dy = Math.abs(y + 0.5 - n / 2.0) / (n / 2.0);
               double r = Math.hypot(dx, dy);
               double rays = Math.exp(-dy * 26.0) * Math.max(0.0, 1.0 - dx) + Math.exp(-dx * 26.0) * Math.max(0.0, 1.0 - dy);
               double v = Math.min(1.0, rays * 0.95 + Math.exp(-r * r * 26.0) * 0.9);
               int c = r >= 1.0 ? 0 : (int)Math.round(v * 255.0);
               img.setPixel(x, y, AdditiveGlow.additive() ? c << 24 | c << 16 | c << 8 | c : c << 24 | 16777215);
            }
         }

         Minecraft.getInstance().getTextureManager().register(STAR, Compat.smoothTexture("fx twinkle", img));
      }
   }

   public static Identifier starTexture() {
      star();
      return STAR;
   }

   static float frac(float x) {
      return x - (float)Math.floor(x);
   }

   static float sweep(float pos, float t, float period, float run, float width) {
      float p = frac(t / period) * period / run;
      if (p > 1.0F) {
         return 0.0F;
      } else {
         float d = (pos - (-0.2F + 1.4F * p)) / width;
         return (float)Math.exp(-d * d);
      }
   }

   static float blob(float u, float v, float t) {
      float a = Mth.sin(u * 6.1F + t * 0.9F + 2.0F * Mth.sin(v * 5.0F - t * 0.6F));
      float b = Mth.sin(v * 8.3F - t * 1.3F + 1.7F * Mth.sin(u * 7.0F + t * 0.5F));
      return 0.5F + 0.25F * (a + b);
   }

   static CapeFx.Dust twinkle(int n, int seed, float size, float yFrom, float yTo, int color) {
      return new CapeFx.Dust(true, (t, pal, out) -> {
         for (int i = 0; i < n; i++) {
            float life = 1.4F + 1.8F * Auras.hash(i, 1, seed);
            float p = t / life + Auras.hash(i, 2, seed) * 7.0F;
            int round = (int)Math.floor(p);
            float s = Mth.sin(frac(p) * (float) Math.PI);
            s *= s;
            float u = 0.06F + 0.88F * Auras.hash(i * 31 + round, 3, seed);
            float v = yFrom + (yTo - yFrom) * Auras.hash(i * 17 + round, 4, seed);
            float r = size * (0.5F + 0.7F * Auras.hash(i, 5, seed)) * (0.4F + 0.6F * s);
            out.put(u, v, r, r, 0.0F, Auras.lit(Auras.mix(pal[color], -1, 0.45F), s));
         }
      });
   }

   static CapeFx.Dust drift(int n, int seed, float size, float up, float sway, int colA, int colB, float bright) {
      return new CapeFx.Dust(false, (t, pal, out) -> {
         for (int i = 0; i < n; i++) {
            float speed = Math.abs(up) * (0.6F + 0.8F * Auras.hash(i, 1, seed));
            float p = t * speed + Auras.hash(i, 2, seed) * 5.0F;
            int round = (int)Math.floor(p);
            p = frac(p);
            float u = Auras.hash(i * 13 + round, 3, seed) + sway * Mth.sin(t * (1.2F + Auras.hash(i, 4, seed)) + i);
            float v = up > 0.0F ? 1.0F - p : p;
            float s = Mth.clamp(Mth.sin(p * (float) Math.PI) * 1.6F, 0.0F, 1.0F);
            if (up > 0.0F) {
               s *= 0.75F + 0.25F * Mth.sin(t * 9.0F + i * 2.0F);
            }

            float r = size * (0.5F + 0.8F * Auras.hash(i, 5, seed));
            out.put(u, v, r, r, 0.0F, Auras.lit(Auras.mix(pal[colA], pal[colB], up > 0.0F ? p : Auras.hash(i, 6, seed)), s * bright));
         }
      });
   }

   static CapeFx.Dust shooting(float period, int color) {
      return new CapeFx.Dust(false, (t, pal, out) -> {
         float p = frac(t / period) * period / 0.9F;
         if (!(p > 1.0F)) {
            int round = (int)Math.floor(t / period);
            float u0 = 0.05F + 0.4F * Auras.hash(round, 1, 77);
            float v0 = 0.04F + 0.25F * Auras.hash(round, 2, 77);

            for (int i = 0; i < 12; i++) {
               float q = p - i * 0.028F;
               if (q < 0.0F) {
                  break;
               }

               float s = (1.0F - i / 12.0F) * Mth.sin(p * (float) Math.PI);
               float r = 0.75F * (1.0F - i / 14.0F);
               out.put(u0 + q * 0.6F, v0 + q * 0.42F, r, r, 0.0F, Auras.lit(Auras.mix(pal[color], -1, 1.0F - i / 12.0F), s));
            }
         }
      });
   }

   static ArtCapes.Art bright(ArtCapes.Art art, double from, double power) {
      return c -> {
         art.paint(c);

         for (int i = 0; i < c.px.length; i++) {
            int p = c.px[i];
            if (p != 0) {
               double v = Math.max(p >> 16 & 0xFF, Math.max(p >> 8 & 0xFF, p & 0xFF)) / 255.0;
               int g = (int)Math.round(255.0 * Math.pow(Math.max(0.0, (v - from) / (1.0 - from)), power));
               c.px[i] = 0xFF000000 | g << 16 | g << 8 | g;
            }
         }
      };
   }

   record Dust(boolean star, CapeFx.Emit emit) {
   }

   interface Emit {
      void run(float var1, int[] var2, CapeFx.Put var3);
   }

   record Fx(int base, int[] pal, List<CapeFx.Layer> layers, List<CapeFx.Dust> dust) {
   }

   record Layer(ArtCapes.Art mask, boolean square, CapeFx.Shade shade, int wing) {
      Layer(ArtCapes.Art mask, boolean square, CapeFx.Shade shade) {
         this(mask, square, shade, 1);
      }
   }

   interface Put {
      void put(float var1, float var2, float var3, float var4, float var5, int var6);
   }

   interface Shade {
      int at(float var1, float var2, float var3, int[] var4, float[] var5);
   }
}
