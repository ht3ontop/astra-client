package com.astra.studio.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.AdditiveGlow;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class Sculpt {
   private static final Logger LOGGER = LoggerFactory.getLogger("astra-styles");
   private static final float FAR = 9.0F;
   private static final float NEAREST = 3.2F;
   private static float far = 9.0F;
   private static final int BUDGET = 26000;
   private static final int LEVELS = 3;
   private static final float FAR_BOOST = 6.0F;
   private static final float NEAREST_BOOST = 2.2F;
   private static final int BUDGET_BOOST = 9000;
   private static long drawn;
   private static final int KEEP = 40;
   private static final Map<String, Sculpt.Entry> CACHE = new HashMap<>();
   private static final Map<String, Sculpt.Entry> LAST = new HashMap<>();
   private static final Set<String> BROKEN = new HashSet<>();
   private static int nextId;
   private static long lastUpload;
   private static final ExecutorService WORKER = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "Astra Cosmetics");
      t.setDaemon(true);
      t.setPriority(1);
      return t;
   });
   private static final Map<String, Sculpt.Wing> WINGS = new HashMap<>();
   static boolean boxesForTest;
   private static int ticks;
   static int perFrameForTest;
   static int maxLevelForTest = 3;
   static final int GX = 24;
   static final int GY = 32;

   static void countQuad() {
      drawn++;
   }

   static int auraLevel(PoseStack m) {
      Matrix4f p = m.last().pose();
      float d = p.m30() * p.m30() + p.m31() * p.m31() + p.m32() * p.m32();
      float f = far * 1.1F;
      return d > 4.0F * f * f ? 2 : (d > f * f ? 1 : 0);
   }

   private Sculpt() {
   }

   private static void wing(String id, RealWings w, boolean lit) {
      WINGS.put(id, new Sculpt.Wing(w, lit));
   }

   static boolean has(Cosmetics.Def def) {
      String id = def.id();
      return !boxesForTest && !BROKEN.contains(id) && (WINGS.containsKey(id) || "vip_wings_own".equals(id) || OwnWings.isRemote(id));
   }

   private static Sculpt.Made make(Cosmetics.Def def, String plan, Integer dye, int light, int coarse) {
      return plan != null
         ? OwnWings.sculpt(plan, light, coarse)
         : WINGS.get(def.id()).wings.make(dye, def.group("left").boxes().get(0).mat().base(), light, WINGS.get(def.id()).lit, coarse);
   }

   private static Sculpt.Entry get(Cosmetics.Def def, int level) {
      String id = def.id();
      String plan = "vip_wings_own".equals(id) ? OwnWings.plan() : (OwnWings.isRemote(id) ? OwnWings.planOf(id) : null);
      Integer dye = plan != null ? null : Cosmetics.color(def);
      String base = id + "|" + (plan != null ? plan : (dye == null ? "o" : Integer.toHexString(dye & 16777215)));
      if (level == 0) {
         return fetch(def, base, plan, dye, 0);
      } else {
         Sculpt.Entry e = fetch(def, base + "|far" + level, plan, dye, level);
         if (e != null) {
            return e;
         } else {
            for (int step = 1; step <= 3; step++) {
               for (int l : new int[]{level - step, level + step}) {
                  if (l >= 0 && l <= 3) {
                     Sculpt.Entry other = CACHE.get(l == 0 ? base : base + "|far" + l);
                     if (other != null && other.texture != null) {
                        return touch(other);
                     }
                  }
               }
            }

            return null;
         }
      }
   }

   private static Sculpt.Entry touch(Sculpt.Entry e) {
      e.used = System.nanoTime();
      return e;
   }

   private static Sculpt.Entry fetch(Cosmetics.Def def, String key, String plan, Integer dye, int coarse) {
      Sculpt.Entry e = CACHE.get(key);
      if (e == null) {
         Sculpt.Entry job = e = new Sculpt.Entry();
         CACHE.put(key, e);
         int light = CapeFx.lightOf(def.id());
         WORKER.execute(() -> {
            try {
               Sculpt.Made made = make(def, plan, dye, light, coarse);
               made.model.parts().forEach(p -> wind(p.v()));
               job.img = image(made.model, made.model.px(), false);
               if (made.light != null) {
                  job.mask = image(made.model, made.light, true);
               }

               job.made = made.model.parts();
            } catch (Throwable var7x) {
               LOGGER.error("Cosmetic {} laesst sich nicht formen, nehme die Wuerfel", def.id(), var7x);
               job.failed = true;
            }
         });
      }

      touch(e);
      if (e.failed) {
         if (BROKEN.add(def.id())) {
            Cosmetics.rebake(def.id());
         }

         return null;
      } else {
         if (e.texture == null && e.made != null) {
            upload(def, e);
         }

         boolean own = Cosmetics.drawing == null;
         if (e.texture != null) {
            if (own) {
               LAST.put(def.id(), e);
            }

            return e;
         } else {
            Sculpt.Entry old = own ? LAST.get(def.id()) : null;
            return old != null && old.texture != null ? touch(old) : null;
         }
      }
   }

   private static void wind(float[] v) {
      int s = 9;
      float[] keep = new float[s];

      for (int i = 0; i < v.length; i += 4 * s) {
         int b = i + s;
         int c = i + 2 * s;
         int d = i + 3 * s;
         float px = v[c] - v[i];
         float py = v[c + 1] - v[i + 1];
         float pz = v[c + 2] - v[i + 2];
         float qx = v[d] - v[b];
         float qy = v[d + 1] - v[b + 1];
         float qz = v[d + 2] - v[b + 2];
         float nx = v[i + 5] + v[b + 5] + v[c + 5] + v[d + 5];
         float ny = v[i + 6] + v[b + 6] + v[c + 6] + v[d + 6];
         float nz = v[i + 7] + v[b + 7] + v[c + 7] + v[d + 7];
         if (!((py * qz - pz * qy) * nx + (pz * qx - px * qz) * ny + (px * qy - py * qx) * nz >= 0.0F)) {
            System.arraycopy(v, i, keep, 0, s);
            System.arraycopy(v, d, v, i, s);
            System.arraycopy(keep, 0, v, d, s);
            System.arraycopy(v, b, keep, 0, s);
            System.arraycopy(v, c, v, b, s);
            System.arraycopy(keep, 0, v, c, s);
         }
      }
   }

   private static NativeImage image(Mold.Model m, int[] px, boolean light) {
      NativeImage img = new NativeImage(m.w(), m.h(), false);

      for (int y = 0; y < m.h(); y++) {
         for (int x = 0; x < m.w(); x++) {
            int c = px[y * m.w() + x];
            if (light) {
               int v = c & 0xFF;
               c = AdditiveGlow.additive() ? v << 24 | v << 16 | v << 8 | v : v << 24 | 16777215;
            }

            img.setPixel(x, y, c);
         }
      }

      return img;
   }

   private static void upload(Cosmetics.Def def, Sculpt.Entry e) {
      long now = System.nanoTime();
      if (now - lastUpload >= 3000000L) {
         lastUpload = now;
         int nr = nextId++;
         TextureManager textures = Minecraft.getInstance().getTextureManager();
         Identifier tex = Identifier.fromNamespaceAndPath("astrax", "cosmetic/3d/" + nr);
         textures.register(tex, Compat.previewTexture("cosmetic 3d " + def.id(), e.img));
         if (e.mask != null) {
            e.light = Identifier.fromNamespaceAndPath("astrax", "cosmetic/3d/" + nr + "_light");
            textures.register(e.light, Compat.clampTexture("cosmetic 3d light " + def.id(), e.mask));
         }

         e.img = e.mask = null;
         e.parts = e.made;
         e.chains = new String[e.parts.size()][];

         for (int i = 0; i < e.chains.length; i++) {
            List<String> c = new ArrayList<>();

            for (Cosmetics.Group g = def.group(e.parts.get(i).group()); g != null; g = g.parent() == null ? null : def.group(g.parent())) {
               c.add(0, g.name());
            }

            e.chains[i] = c.toArray(new String[0]);
         }

         e.texture = tex;
      }
   }

   static void tick() {
      double frames = Math.max(1.0, Minecraft.getInstance().getFps() / 20.0);
      double each = drawn / frames;
      drawn = 0L;
      perFrameForTest = (int)each;
      boolean boost = ModConfig.get().fpsBooster;
      float top = boost ? 6.0F : 9.0F;
      int budget = boost ? 9000 : 26000;
      if (each > budget) {
         far = Math.max(boost ? 2.2F : 3.2F, far * 0.94F);
      } else if (each < budget * 0.6) {
         far = Math.min(top, far * 1.02F);
      }

      if (far > top) {
         far = top;
      }

      if (++ticks % 40 == 0 && CACHE.size() > 40) {
         long now = System.nanoTime();
         List<Map.Entry<String, Sculpt.Entry>> all = new ArrayList<>(CACHE.entrySet());
         all.sort((a, b) -> Long.compare(a.getValue().used, b.getValue().used));

         for (Map.Entry<String, Sculpt.Entry> x : all) {
            Sculpt.Entry e = x.getValue();
            if (CACHE.size() <= 40 || now - e.used < 5000000000L) {
               break;
            }

            if (e.texture != null || e.failed || e.made != null) {
               CACHE.remove(x.getKey());
               release(e);
            }
         }

         LAST.values().removeIf(ex -> ex.texture == null);
      }
   }

   private static void release(Sculpt.Entry e) {
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      if (e.texture != null) {
         textures.release(e.texture);
      }

      if (e.light != null) {
         textures.release(e.light);
      }

      if (e.img != null) {
         e.img.close();
      }

      if (e.mask != null) {
         e.mask.close();
      }

      e.texture = e.light = null;
      e.img = e.mask = null;
   }

   static String perFrameForTest() {
      return perFrameForTest + " Vierecke je Bild, Grenze " + Math.round(far * 10.0F) / 10.0F;
   }

   static String stateForTest() {
      int ready = 0;
      int quads = 0;
      StringBuilder list = new StringBuilder();

      for (Map.Entry<String, Sculpt.Entry> x : CACHE.entrySet()) {
         Sculpt.Entry e = x.getValue();
         if (e.texture != null) {
            ready++;
            int one = 0;

            for (Mold.Part p : e.parts) {
               one += p.v().length / 9 / 4;
            }

            quads += one;
            list.append(' ').append(x.getKey()).append('=').append(one);
         }
      }

      return "Grenze " + far + ", " + ready + " fertig, " + (CACHE.size() - ready) + " in Arbeit, " + quads + " Vierecke, kaputt: " + BROKEN + list;
   }

   static void draw(Cosmetics.Def def, Cosmetics.Baked b, PoseStack m, int light, boolean preview, Sculpt.Out out) {
      int level = 0;
      boolean others = Cosmetics.drawing != null && !preview;
      if (others) {
         Matrix4f p = m.last().pose();
         float d = p.m30() * p.m30() + p.m31() * p.m31() + p.m32() * p.m32();
         level = Math.min(maxLevelForTest, d > 9.0F * far * far ? 3 : (d > 4.0F * far * far ? 2 : (d > far * far ? 1 : 0)));
      }

      b.level = level;
      Sculpt.Entry e = get(def, level);
      if (e != null) {
         List<Mold.Part> parts = e.parts;
         int n = parts.size();
         Matrix4f[] pos = new Matrix4f[n];
         Matrix3f[] nor = new Matrix3f[n];
         Map<String, Integer> seen = new HashMap<>();
         boolean any = false;

         for (int i = 0; i < n; i++) {
            if (level <= 0 || !parts.get(i).hair()) {
               if (others) {
                  drawn = drawn + parts.get(i).v().length / 9 / 4;
               }

               Integer same = seen.putIfAbsent(parts.get(i).group(), i);
               if (same != null) {
                  pos[i] = pos[same];
                  nor[i] = nor[same];
               } else {
                  m.pushPose();
                  if (place(b, e.chains[i], m)) {
                     pos[i] = new Matrix4f(m.last().pose());
                     nor[i] = new Matrix3f(m.last().normal());
                     any = true;
                  }

                  m.popPose();
               }
            }
         }

         if (any) {
            float amp = def.wings() ? b.flapAmp : 0.0F;
            float sin = (float)Math.sin(b.flapPhase);
            float cos = (float)Math.cos(b.flapPhase);
            float[][] bends = amp == 0.0F ? null : bends(e);
            out.draw(
               m,
               e.texture,
               (pose, vc) -> {
                  for (int ix = 0; ix < n; ix++) {
                     if (pos[ix] != null) {
                        Mold.Part p = parts.get(ix);
                        emit(
                           vc,
                           pos[ix],
                           nor[ix],
                           p.v(),
                           p.glow() ? 15728880 : light,
                           bends == null ? null : bends[ix],
                           amp * sin,
                           amp * cos,
                           p.closed() && others,
                           p.glow() && p.group().equals("flame")
                        );
                     }
                  }
               }
            );
         }
      }
   }

   private static float[][] bends(Sculpt.Entry e) {
      if (e.bends != null) {
         return e.bends;
      } else {
         float[][] all = new float[e.parts.size()][];

         for (int k = 0; k < all.length; k++) {
            float[] v = e.parts.get(k).v();
            float[] out = new float[v.length / 9 * 2];
            int i = 0;

            for (int j = 0; i < v.length; j += 2) {
               float w = v[i + 8];
               float f = Math.abs(v[i]) * w * 1.3F;
               float q = 1.1F * w;
               out[j] = f * ((float)Math.cos(q) - 1.0F);
               out[j + 1] = -f * (float)Math.sin(q);
               i += 9;
            }

            all[k] = out;
         }

         return e.bends = all;
      }
   }

   private static boolean place(Cosmetics.Baked b, String[] chain, PoseStack m) {
      if (!b.normal.visible) {
         return false;
      } else {
         b.normal.translateAndRotate(m);

         for (String name : chain) {
            ModelPart p = b.parts.get(name);
            if (p != null) {
               if (!p.visible || p.xScale == 0.0F || p.yScale == 0.0F || p.zScale == 0.0F) {
                  return false;
               }

               p.translateAndRotate(m);
            }
         }

         return true;
      }
   }

   private static float bend(float[] bend, int i, float as, float ac) {
      if (bend == null) {
         return 0.0F;
      } else {
         int j = i / 9 * 2;
         return as * bend[j] + ac * bend[j + 1];
      }
   }

   private static void emit(VertexConsumer vc, Matrix4f p, Matrix3f n, float[] v, int light, float[] bend, float as, float ac, boolean cull, boolean fire) {
      float a00 = p.m00() / 16.0F;
      float a01 = p.m01() / 16.0F;
      float a02 = p.m02() / 16.0F;
      float a10 = p.m10() / 16.0F;
      float a11 = p.m11() / 16.0F;
      float a12 = p.m12() / 16.0F;
      float a20 = p.m20() / 16.0F;
      float a21 = p.m21() / 16.0F;
      float a22 = p.m22() / 16.0F;
      float tx = p.m30();
      float ty = p.m31();
      float tz = p.m32();
      float n00 = n.m00();
      float n01 = n.m01();
      float n02 = n.m02();
      float n10 = n.m10();
      float n11 = n.m11();
      float n12 = n.m12();
      float n20 = n.m20();
      float n21 = n.m21();
      float n22 = n.m22();
      float cx = 0.0F;
      float cy = 0.0F;
      float cz = 0.0F;
      if (cull) {
         Vector3f cam = new Matrix4f(p).invertAffine().transformPosition(new Vector3f()).mul(16.0F);
         cx = cam.x;
         cy = cam.y;
         cz = cam.z;
      }

      for (int i = 0; i < v.length; i += 9) {
         if (cull && i % 36 == 0 && away(v, i, cx, cy, cz)) {
            i += 27;
         } else {
            float x = v[i];
            float y = v[i + 1];
            float z = v[i + 2] + bend(bend, i, as, ac);
            float a = v[i + 5];
            float b = v[i + 6];
            float c = v[i + 7];
            float nx = n00 * a + n10 * b + n20 * c;
            float ny = n01 * a + n11 * b + n21 * c;
            float nz = n02 * a + n12 * b + n22 * c;
            float l = nx * nx + ny * ny + nz * nz;
            if (l > 1.0002F || l < 0.9998F) {
               l = 1.0F / (float)Math.sqrt(Math.max(1.0E-12F, l));
               nx *= l;
               ny *= l;
               nz *= l;
            }

            if (fire) {
               nx = 0.0F;
               ny = 1.0F;
               nz = 0.0F;
            }

            vc.addVertex(
               a00 * x + a10 * y + a20 * z + tx,
               a01 * x + a11 * y + a21 * z + ty,
               a02 * x + a12 * y + a22 * z + tz,
               -1,
               v[i + 3],
               v[i + 4],
               OverlayTexture.NO_OVERLAY,
               light,
               nx,
               ny,
               nz
            );
         }
      }
   }

   private static boolean away(float[] v, int a, float cx, float cy, float cz) {
      int s = 9;
      return behind(v, a, a + s, a + 2 * s, cx, cy, cz) && behind(v, a + 2 * s, a + 3 * s, a, cx, cy, cz);
   }

   private static boolean behind(float[] v, int a, int b, int c, float cx, float cy, float cz) {
      float px = v[b] - v[a];
      float py = v[b + 1] - v[a + 1];
      float pz = v[b + 2] - v[a + 2];
      float qx = v[c] - v[a];
      float qy = v[c + 1] - v[a + 1];
      float qz = v[c + 2] - v[a + 2];
      return (py * qz - pz * qy) * (cx - v[a]) + (pz * qx - px * qz) * (cy - v[a + 1]) + (px * qy - py * qx) * (cz - v[a + 2]) <= 0.0F;
   }

   static void shine(Cosmetics.Def def, Cosmetics.Baked b, PoseStack m, String side, int[] colors, Auras.Sink sink) {
      Sculpt.Entry e = get(def, b.level);
      if (e != null && e.light != null) {
         m.pushPose();
         Matrix4f p = place(b, new String[]{side}, m) ? new Matrix4f(m.last().pose()) : null;
         m.popPose();
         if (p != null) {
            List<Mold.Part> parts = e.parts;
            float amp = b.flapAmp;
            float as = amp * (float)Math.sin(b.flapPhase);
            float ac = amp * (float)Math.cos(b.flapPhase);
            float[][] bends = amp == 0.0F ? null : bends(e);
            sink.draw(
               m,
               Auras.light(e.light),
               (pose, vc) -> {
                  int[] c = new int[4];

                  for (int pi = 0; pi < parts.size(); pi++) {
                     Mold.Part part = parts.get(pi);
                     if (part.group().equals(side)) {
                        float[] v = part.v();
                        float[] bend = bends == null ? null : bends[pi];

                        for (int i = 0; i < v.length; i += 36) {
                           boolean on = false;

                           for (int k = 0; k < 4; k++) {
                              int o = i + k * 9;
                              int gx = Math.max(0, Math.min(24, Math.round(Math.abs(v[o]) / 18.0F * 24.0F)));
                              int gy = Math.max(0, Math.min(32, Math.round((v[o + 1] - -13.0F) / 23.0F * 32.0F)));
                              c[k] = colors[gy * 25 + gx];
                              on |= !CapeFx.dark(c[k]);
                           }

                           if (on) {
                              for (int k = 0; k < 4; k++) {
                                 int o = i + k * 9;
                                 float x = v[o] / 16.0F;
                                 float y = v[o + 1] / 16.0F;
                                 float z = (v[o + 2] + bend(bend, o, as, ac)) / 16.0F;
                                 vc.addVertex(
                                       p.m00() * x + p.m10() * y + p.m20() * z + p.m30(),
                                       p.m01() * x + p.m11() * y + p.m21() * z + p.m31(),
                                       p.m02() * x + p.m12() * y + p.m22() * z + p.m32()
                                    )
                                    .setColor(c[k])
                                    .setUv(v[o + 3], v[o + 4])
                                    .setOverlay(OverlayTexture.NO_OVERLAY)
                                    .setLight(15728880)
                                    .setNormal(0.0F, 1.0F, 0.0F);
                              }
                           }
                        }
                     }
                  }
               }
            );
         }
      }
   }

   static {
      wing("angel_wings", RealWings.angel(), false);
      wing("golden_wings", RealWings.gold(true), false);
      wing("phoenix_wings", RealWings.phoenix(), true);
      wing("shadow_wings", RealWings.raven(-9807160, -12936512, false), false);
      wing("cosmic_wings", RealWings.cosmos(-15462340, -5219073, -12932865, false, 81), true);
      wing("rainbow_wings", RealWings.rainbow(), false);
      wing("leaf_wings", RealWings.leaves(), false);
      wing("sakura_wings", RealWings.sakura(), false);
      wing("dragon_wings", RealWings.drake(-10872168, -4952848, -12969384), false);
      wing("frost_dragon_wings", RealWings.frostDrake(), false);
      wing("demon_wings", RealWings.demon(), false);
      wing("butterfly_wings", RealWings.monarch(-20434, -2072550, -15462386, -1), false);
      wing("fairy_wings", RealWings.fairy(-4201217, -11891480, -721921, -8032), false);
      wing("lightning_wings", RealWings.lightning(), true);
      wing("crystal_wings", RealWings.crystal(-9445121, -2032641, -14782552, 11), false);
      wing("mecha_wings", RealWings.mecha(), false);
      wing("media_wings", RealWings.music(), true);
      wing("prem_wings_angel", RealWings.gold(false), false);
      wing("prem_wings_dragon", RealWings.ember(-15396851, -12570594, -3632076, -22994, 721), false);
      wing("prem_wings_shadow", RealWings.raven(-7712528, -4161281, true), false);
      wing("vip_wings", RealWings.crystal(-868018, -2872, -6661616, 23), false);
      wing("vip_kaiser_wings", RealWings.emperor(), false);
      wing("vip_daemon_wings", RealWings.ember(-14547190, -9825770, -10868186, -42466, 731), false);
      wing("vip_galaxie_wings", RealWings.cosmos(-15988178, -2077953, -11875329, true, 161), false);
      wing("vip_eis_wings", RealWings.glacier(), false);
   }

   private static final class Entry {
      volatile List<Mold.Part> made;
      volatile NativeImage img;
      volatile NativeImage mask;
      volatile boolean failed;
      List<Mold.Part> parts;
      String[][] chains;
      Identifier texture;
      Identifier light;
      long used = System.nanoTime();
      float[][] bends;
   }

   record Made(Mold.Model model, int[] light) {
   }

   interface Out {
      void draw(PoseStack var1, Identifier var2, BiConsumer<Pose, VertexConsumer> var3);
   }

   private record Wing(RealWings wings, boolean lit) {
   }
}
