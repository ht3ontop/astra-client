package com.astra.studio.view;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.zoom.Zoom;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class RealSky {
   private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("astrax", "realsky_atlas");
   private static final int AW = 512;
   private static final int AH = 256;
   private static final int MAX_STARS = 3200;
   private static final int MILKY_STARS = 1600;
   private static final int MILKY_GLOW = 1100;
   private static final int DUST = 70;
   private static final int RAYS = 16;
   private static final float TOP = 0.5F;
   private static final float DOT_U = 0.125F;
   private static final int AZ = 48;
   private static final int CLOUD_GRID = 28;
   private static final int CLOUD_TEX = 256;
   private static final float[] ELEV = new float[]{
      -0.07F, -0.02F, 0.02F, 0.06F, 0.11F, 0.17F, 0.24F, 0.32F, 0.42F, 0.54F, 0.68F, 0.84F, 1.02F, 1.22F, 1.4F, 1.5708F
   };
   private static float[][] stars;
   private static float[][] glow;
   private static float[][] dust;
   private static int[] starRgb;
   private static int[] glowRgb;
   private static boolean textureReady;
   private static float fade;
   private static long lastFrame;
   private static float[] cloudNoise;
   private static DynamicTexture atlasTexture;
   private static float cloudAmountBuilt = -1.0F;
   private static final float[] SUN = new float[]{0.0F, 1.0F, 0.0F};
   private static float sDay;
   private static float sTwilight;
   private static float sNight;
   private static float sDist = 100.0F;
   private static float sMoonLit = 1.0F;
   private static float[][][] domeDir;
   private static int[][] domeCol;
   private static float[][] domeAlpha;
   private static boolean[][] domeFlip;
   private static float domeAngle = Float.NaN;
   private static float domeDay;
   private static float domeTwilight;
   private static final float BEHIND = -0.25F;
   static float viewX;
   static float viewY = 0.0F;
   static float viewZ = 1.0F;
   static float cullStar = -0.25F;
   static float cullGlow = -0.25F;
   static float cullQuad = -0.25F;
   public static boolean coneCullForTest = true;
   public static long frozenMillisForTest = -1L;
   private static float[][] starQuad;
   private static float[][] starHaloQuad;
   private static float[][] glowQuad;
   static float NX;
   static float NY = 1.0F;
   static float NZ;
   public static boolean sortedForTest;
   private static Matrix4f mat = new Matrix4f();
   private static final Vector3f TMP = new Vector3f();
   private static final float[] SIN = new float[1024];
   private static float[] cloudAl;
   private static int[] cloudCol;
   private static boolean[] cloudBehind;
   private static float nightRain;
   private static float nightMoon;
   private static int nightCloud;
   private static final float[][] BB_P;
   private static final float[][] BB_UV;
   private static final float[] DUST_DIR;
   private static final int[] BB_RGB;
   private static final float[] BB_ALPHA;

   public static boolean active() {
      return ModConfig.get().realSkyOn && AccessControl.isAllowed() && !FpsSaver.off("realsky");
   }

   private static boolean inOverworld() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null && normalSky(mc.level);
   }

   public static boolean normalSky(Level level) {
      return level.dimensionType().skybox() == Skybox.OVERWORLD;
   }

   public static boolean hideVanillaClouds() {
      ModConfig c = ModConfig.get();
      return active() && (c.realSkyClouds || c.realSkyAutoClouds) && inOverworld();
   }

   public static boolean replaceSun() {
      return ModConfig.get().realSkySun && active() && inOverworld();
   }

   public static boolean replaceMoon() {
      return ModConfig.get().realSkyMoon && active() && inOverworld();
   }

   public static boolean replaceStars() {
      return active() && inOverworld();
   }

   public static boolean replaceColors() {
      return ModConfig.get().realSkyColors && active() && inOverworld();
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      Minecraft mc = Minecraft.getInstance();
      long now = Util.getMillis();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.25F, (float)(now - lastFrame) / 1000.0F);
      lastFrame = now;
      boolean on = active() && inOverworld();
      float goal = on ? 1.0F - 0.92F * rain(mc) : 0.0F;
      fade = fade + (goal - fade) * Math.min(1.0F, dt * 1.5F);
      if (goal == 0.0F && fade < 0.01F) {
         fade = 0.0F;
      }

      if (on) {
         ensureData(mc);
         boolean aurora = Aurora.prepare(mc);
         ModConfig c = ModConfig.get();
         float time = (float)(animMillis() % 3600000L) / 1000.0F;
         int chunks = mc.options.getEffectiveRenderDistance();
         float dist = Math.max(24.0F, Math.min(240.0F, chunks * 16.0F * 0.82F));
         long dayTime = dayTime(mc);
         float angle = sunAngle(dayTime);
         float sinA = (float)Math.sin(angle);
         float cosA = (float)Math.cos(angle);
         float[] sun = new float[]{-sinA, cosA, 0.0F};
         float sunY = sun[1];
         float day = smooth((sunY + 0.05F) / 0.35F);
         float twilight = sunY > -0.35F ? (float)Math.exp(-(sunY / 0.15F) * (sunY / 0.15F)) : 0.0F;
         float night = 1.0F - smooth((sunY + 0.18F) / 0.28F);
         int phase = (int)Math.floorMod(Math.floorDiv(dayTime, 24000L), 8L);
         System.arraycopy(sun, 0, SUN, 0, 3);
         sDay = day;
         sTwilight = twilight;
         sNight = night;
         sDist = dist;
         sMoonLit = 1.0F - Math.abs(phase - 4) / 4.0F;
         if (!(fade <= 0.003F) || aurora || ModConfig.get().realSkyClouds) {
            float starBright = Math.max(0.1F, Math.min(1.5F, c.realSkyBrightness)) * night * fade;
            int count = Math.round(Math.max(0.2F, Math.min(2.0F, c.realSkyStars)) / 2.0F * 3200.0F);
            boolean colors = c.realSkyColors;
            boolean clouds = c.realSkyClouds;
            float[] cloudArgs = clouds ? cloudArgs(mc, c, dist) : null;
            updateView(mc);
            float lx = viewX;
            float ly = viewY;
            float lz = viewZ;
            float cStar = cullStar;
            float cGlow = cullGlow;
            collector.submitCustomGeometry(matrices, sortedForTest ? Compat.glow(ATLAS) : Compat.glowInOrder(ATLAS), (pose, vc) -> {
               upNormal(pose);
               if (colors) {
                  dome(vc, pose, dist, sun, angle, day, twilight, fade, lx, ly, lz);
               }

               if (c.realSkyMilkyWay && starBright > 0.01F) {
                  for (int i = 0; i < glow.length; i++) {
                     float[] g = glow[i];
                     float py = g[0] * sinA + g[1] * cosA;
                     float hz = horizon(py);
                     if (!(hz <= 0.0F)) {
                        float px = g[0] * cosA - g[1] * sinA;
                        if (!(px * lx + py * ly + g[2] * lz < cGlow)) {
                           emitDot(vc, pose, glowQuad[i], sinA, cosA, dist, argb(glowRgb[i], g[4] * starBright * hz));
                        }
                     }
                  }

                  if (colors) {
                     float d3 = dist * 0.982F;
                     float[] p = DUST_DIR;

                     for (float[] g : dust) {
                        p[0] = g[0] * cosA - g[1] * sinA;
                        p[1] = g[0] * sinA + g[1] * cosA;
                        p[2] = g[2];
                        float hz = horizon(p[1]);
                        if (!(hz <= 0.0F) && !(p[0] * lx + p[1] * ly + p[2] * lz < cGlow)) {
                           billboard(vc, pose, p, d3, g[3] * dist, skyColor(p, sun, day, twilight), Math.min(1.0F, g[4] * night * fade * hz), false);
                        }
                     }
                  }
               }

               if (starBright > 0.01F) {
                  for (int ix = 0; ix < stars.length; ix++) {
                     float[] s = stars[ix];
                     boolean milky = ix >= 3200;
                     if ((milky || ix < count) && (!milky || c.realSkyMilkyWay)) {
                        float py = s[0] * sinA + s[1] * cosA;
                        float hz = horizon(py);
                        if (!(hz <= 0.0F)) {
                           float px = s[0] * cosA - s[1] * sinA;
                           if (!(px * lx + py * ly + s[2] * lz < cStar)) {
                              float depth = 0.25F + 0.35F * (1.0F - Math.min(1.0F, py / 0.5F));
                              float tw = c.realSkyTwinkle ? 1.0F - depth + depth * (0.5F + 0.5F * fastSin(time * s[5] + s[6])) : 1.0F;
                              float a = s[4] * tw * starBright * hz;
                              if (!(a < 0.02F)) {
                                 emitDot(vc, pose, starQuad[ix], sinA, cosA, dist, argb(starRgb[ix], a));
                                 if (starHaloQuad[ix] != null) {
                                    emitDot(vc, pose, starHaloQuad[ix], sinA, cosA, dist, argb(starRgb[ix], a * 0.22F));
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               if (c.realSkySun && !OwnSky.sun()) {
                  sun(vc, pose, sun, dist * 0.95F, twilight, time, fade);
               }

               if (c.realSkyMoon && !OwnSky.moon()) {
                  moon(vc, pose, new float[]{-sun[0], -sun[1], 0.0F}, dist * 0.95F, phase, night, sun, day, twilight, fade);
               }

               if (aurora) {
                  Aurora.draw(vc, pose);
               }

               if (clouds) {
                  drawClouds(vc, pose, cloudArgs, lx, ly, lz);
               }
            });
         }
      }
   }

   private static float rain(Minecraft mc) {
      return mc.level == null ? 0.0F : Math.max(0.0F, Math.min(1.0F, mc.level.getRainLevel(1.0F)));
   }

   public static long dayTime(Minecraft mc) {
      long fixed = WorldTweaks.fixedTime();
      return fixed >= 0L ? fixed : mc.level.getDayTime();
   }

   static float sunAngle(long t) {
      double d = (t / 24000.0 - 0.25) % 1.0;
      if (d < 0.0) {
         d++;
      }

      double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
      return (float)((d * 2.0 + e) / 3.0 * Math.PI * 2.0);
   }

   static float nightAt(long dayTime) {
      float sunY = (float)Math.cos(sunAngle(dayTime));
      return 1.0F - smooth((sunY + 0.18F) / 0.28F);
   }

   private static float[] rotate(float[] v, float sinA, float cosA) {
      return new float[]{v[0] * cosA - v[1] * sinA, v[0] * sinA + v[1] * cosA, v[2]};
   }

   private static float horizon(float y) {
      return smooth((y + 0.03F) / 0.18F);
   }

   private static void dome(
      VertexConsumer vc, Pose pose, float dist, float[] sun, float angle, float day, float twilight, float fade, float lx, float ly, float lz
   ) {
      if (domeDir == null) {
         domeDir = new float[ELEV.length][49][];
         domeCol = new int[ELEV.length][49];
         domeAlpha = new float[ELEV.length][49];

         for (int e = 0; e < ELEV.length; e++) {
            float ce = (float)Math.cos(ELEV[e]);
            float se = (float)Math.sin(ELEV[e]);

            for (int a = 0; a <= 48; a++) {
               double az = a / 48.0 * Math.PI * 2.0;
               float[] d = new float[]{(float)Math.cos(az) * ce, se, (float)Math.sin(az) * ce};
               domeDir[e][a] = d;
               domeAlpha[e][a] = smooth((d[1] + 0.06F) / 0.14F);
            }
         }

         domeFlip = new boolean[ELEV.length - 1][48];

         for (int e = 0; e < ELEV.length - 1; e++) {
            for (int a = 0; a < 48; a++) {
               float[] p0 = domeDir[e][a];
               float[] p1 = domeDir[e][a + 1];
               float[] p2 = domeDir[e + 1][a + 1];
               float ax = p1[0] - p0[0];
               float ay = p1[1] - p0[1];
               float az = p1[2] - p0[2];
               float bx = p2[0] - p0[0];
               float by = p2[1] - p0[1];
               float bz = p2[2] - p0[2];
               float nx = ay * bz - az * by;
               float ny = az * bx - ax * bz;
               float nz = ax * by - ay * bx;
               domeFlip[e][a] = nx * (p0[0] + p2[0]) + ny * (p0[1] + p2[1]) + nz * (p0[2] + p2[2]) > 0.0F;
            }
         }
      }

      if (!(Math.abs(angle - domeAngle) < 0.002F) || !(Math.abs(day - domeDay) < 0.004F) || !(Math.abs(twilight - domeTwilight) < 0.004F)) {
         for (int e = 0; e < ELEV.length; e++) {
            for (int a = 0; a <= 48; a++) {
               domeCol[e][a] = skyColor(domeDir[e][a], sun, day, twilight);
            }
         }

         domeAngle = angle;
         domeDay = day;
         domeTwilight = twilight;
      }

      float u = 0.125F;
      float v = 0.25F;

      for (int e = 0; e < ELEV.length - 1; e++) {
         for (int a = 0; a < 48; a++) {
            if (!behind(domeDir[e][a], lx, ly, lz)
               || !behind(domeDir[e][a + 1], lx, ly, lz)
               || !behind(domeDir[e + 1][a + 1], lx, ly, lz)
               || !behind(domeDir[e + 1][a], lx, ly, lz)) {
               boolean flip = domeFlip[e][a];

               for (int k = 0; k < 4; k++) {
                  int idx = flip ? 3 - k : k;
                  int ee = idx >= 2 ? e + 1 : e;
                  int aa = idx != 1 && idx != 2 ? a : a + 1;
                  float[] d = domeDir[ee][aa];
                  put(vc, d[0] * dist, d[1] * dist, d[2] * dist, argb(domeCol[ee][aa], fade * domeAlpha[ee][aa]), u, v);
               }
            }
         }
      }
   }

   static long animMillis() {
      return frozenMillisForTest >= 0L ? frozenMillisForTest : Util.getMillis();
   }

   static void updateView(Minecraft mc) {
      Vector3fc look = mc.gameRenderer.getMainCamera().forwardVector();
      viewX = look.x();
      viewY = look.y();
      viewZ = look.z();
      cullQuad = -0.25F;
      cullGlow = -0.25F;
      cullStar = -0.25F;
      if (coneCullForTest && mc.player != null) {
         float fov = Zoom.worldFov();
         int w = mc.getWindow().getWidth();
         int h = mc.getWindow().getHeight();
         if (!(fov < 5.0F) && !(fov > 160.0F) && w > 0 && h > 0) {
            if (!(mc.player.portalEffectIntensity > 0.0F) && !(mc.player.oPortalEffectIntensity > 0.0F) && !mc.player.hasEffect(MobEffects.NAUSEA)) {
               double aspect = (double)w / h;
               double corner = Math.atan(Math.tan(Math.toRadians(fov) / 2.0) * Math.sqrt(1.0 + aspect * aspect));
               cullStar = cone(corner + Math.toRadians(8.0));
               cullGlow = cone(corner + Math.toRadians(18.0));
               cullQuad = cone(Math.max(corner + Math.toRadians(8.0), Math.toRadians(75.0)));
            }
         }
      }
   }

   public static String cullForTest() {
      return String.format(Locale.ROOT, "fov=%.1f star=%.3f glow=%.3f quad=%.3f", Zoom.worldFov(), cullStar, cullGlow, cullQuad);
   }

   private static float cone(double halfAngle) {
      return Math.max(-0.25F, (float)Math.cos(Math.min(Math.PI, halfAngle)));
   }

   private static float[] dotCorners(float[] dir, float d, float size) {
      float[] r = right(dir);
      float[] u = up(dir, r);
      float s = size * 0.5F;
      float x = dir[0] * d;
      float y = dir[1] * d;
      float z = dir[2] * d;
      return new float[]{
         x - r[0] * s - u[0] * s,
         y - r[1] * s - u[1] * s,
         z - r[2] * s - u[2] * s,
         x + r[0] * s - u[0] * s,
         y + r[1] * s - u[1] * s,
         z + r[2] * s - u[2] * s,
         x + r[0] * s + u[0] * s,
         y + r[1] * s + u[1] * s,
         z + r[2] * s + u[2] * s,
         x - r[0] * s + u[0] * s,
         y - r[1] * s + u[1] * s,
         z - r[2] * s + u[2] * s
      };
   }

   private static void emitDot(VertexConsumer vc, Pose pose, float[] q, float sinA, float cosA, float dist, int argb) {
      for (int k = 0; k < 4; k++) {
         float x = q[k * 3];
         float y = q[k * 3 + 1];
         float z = q[k * 3 + 2];
         put(vc, (x * cosA - y * sinA) * dist, (x * sinA + y * cosA) * dist, z * dist, argb, k != 0 && k != 3 ? 0.25F : 0.0F, k < 2 ? 0.5F : 0.0F);
      }
   }

   static void put(VertexConsumer vc, float x, float y, float z, int argb, float u, float v) {
      Vector3f p = mat.transformPosition(x, y, z, TMP);
      vc.addVertex(p.x, p.y, p.z, argb, u, v, OverlayTexture.NO_OVERLAY, 15728880, NX, NY, NZ);
   }

   static void upNormal(Pose pose) {
      mat = pose.pose();
      Vector3f n = pose.transformNormal(0.0F, 1.0F, 0.0F, new Vector3f());
      NX = n.x();
      NY = n.y();
      NZ = n.z();
   }

   private static int argb(int rgb, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | rgb & 16777215;
   }

   static float fastSin(float x) {
      float f = x * (SIN.length / (float) (Math.PI * 2));
      int i = (int)Math.floor(f);
      float t = f - i;
      int a = i & SIN.length - 1;
      return SIN[a] + (SIN[a + 1 & SIN.length - 1] - SIN[a]) * t;
   }

   private static int skyColor(float[] d, float[] sun, float day, float twilight) {
      float h = Math.max(0.0F, d[1]);
      float grad = (float)Math.pow(1.0F - h, 2.6);
      float[] dayC = mix(new float[]{0.16F, 0.38F, 0.85F}, new float[]{0.7F, 0.82F, 0.96F}, grad);
      float[] nightC = mix(new float[]{0.03F, 0.046F, 0.11F}, new float[]{0.048F, 0.068F, 0.14F}, grad);
      float[] c = mix(nightC, dayC, day);
      float hx = d[0];
      float hz = d[2];
      float hl = (float)Math.sqrt(hx * hx + hz * hz);
      float sx = sun[0];
      float sz = sun[2];
      float sl = (float)Math.sqrt(sx * sx + sz * sz);
      float toward = hl > 1.0E-4F && sl > 1.0E-4F ? (hx * sx + hz * sz) / (hl * sl) : 0.0F;
      float sunward = (float)Math.pow((toward + 1.0F) / 2.0F, 4.0);
      float tw = twilight * grad;
      c[0] += tw * (sunward * 0.95F + (1.0F - sunward) * 0.16F);
      c[1] += tw * (sunward * 0.4F + (1.0F - sunward) * 0.08F);
      c[2] += tw * (sunward * 0.12F + (1.0F - sunward) * 0.2F);
      float band = twilight * (float)Math.pow(grad, 6.0) * sunward;
      c[0] += band * 0.25F;
      c[1] -= band * 0.06F;
      c[0] += twilight * (1.0F - grad) * 0.03F;
      c[1] += twilight * (1.0F - grad) * 0.05F;
      c[2] += twilight * (1.0F - grad) * 0.16F;
      float cosS = d[0] * sun[0] + d[1] * sun[1] + d[2] * sun[2];
      float near = (float)Math.pow(Math.max(0.0F, cosS), 6.0) * (day + twilight * 0.5F);
      c[0] += near * 0.3F;
      c[1] += near * 0.26F;
      c[2] += near * 0.16F;
      return rgb(c);
   }

   private static void sun(VertexConsumer vc, Pose pose, float[] sun, float d, float twilight, float time, float fade) {
      float vis = smooth((sun[1] + 0.08F) / 0.1F) * fade;
      if (!(vis <= 0.01F)) {
         float low = 1.0F - smooth(sun[1] / 0.35F);
         int core = rgb(new float[]{1.0F, 1.0F - 0.35F * low, 0.92F - 0.65F * low});
         int halo = rgb(new float[]{1.0F, 0.85F - 0.4F * low, 0.6F - 0.45F * low});
         billboard(vc, pose, sun, d * 1.006F, 0.9F * d, halo, Math.min(1.0F, (0.14F + 0.22F * twilight) * vis), false);
         rays(vc, pose, sun, d * 1.004F, halo, time, vis * (0.6F + 0.4F * low));
         billboard(vc, pose, sun, d * 1.002F, 0.24F * d, halo, Math.min(1.0F, (0.35F + 0.2F * twilight) * vis), false);
         billboard(vc, pose, sun, d, 0.075F * d, core, vis, false);
      }
   }

   private static void rays(VertexConsumer vc, Pose pose, float[] sun, float d, int rgb, float time, float vis) {
      float[] r = right(sun);
      float[] u = up(sun, r);
      float cx = sun[0] * d;
      float cy = sun[1] * d;
      float cz = sun[2] * d;

      for (int i = 0; i < 16; i++) {
         float ang = i * (float) (Math.PI / 8) + time * 0.01F + i % 3 * 0.13F;
         float len = d * (0.22F + 0.16F * (float)Math.abs(Math.sin(i * 2.7F + time * 0.05F)));
         float width = d * (0.006F + 0.004F * (i % 2));
         float a = vis * (0.07F + 0.05F * (float)Math.sin(time * 0.4F + i * 1.9F));
         if (!(a <= 0.005F)) {
            float ca = (float)Math.cos(ang);
            float sa = (float)Math.sin(ang);
            float dx = r[0] * ca + u[0] * sa;
            float dy = r[1] * ca + u[1] * sa;
            float dz = r[2] * ca + u[2] * sa;
            float wx = -r[0] * sa + u[0] * ca;
            float wy = -r[1] * sa + u[1] * ca;
            float wz = -r[2] * sa + u[2] * ca;
            float s0 = d * 0.03F;
            float[][] p = new float[][]{
               {cx + dx * s0 - wx * width, cy + dy * s0 - wy * width, cz + dz * s0 - wz * width},
               {cx + dx * len - wx * width * 0.2F, cy + dy * len - wy * width * 0.2F, cz + dz * len - wz * width * 0.2F},
               {cx + dx * len + wx * width * 0.2F, cy + dy * len + wy * width * 0.2F, cz + dz * len + wz * width * 0.2F},
               {cx + dx * s0 + wx * width, cy + dy * s0 + wy * width, cz + dz * s0 + wz * width}
            };
            quad(
               vc,
               pose,
               p,
               new float[][]{{0.125F, 0.1F}, {0.125F, 0.1F}, {0.125F, 0.4F}, {0.125F, 0.4F}},
               new int[]{rgb, rgb, rgb, rgb},
               new float[]{a, 0.0F, 0.0F, a}
            );
         }
      }
   }

   private static void moon(VertexConsumer vc, Pose pose, float[] m, float d, int phase, float night, float[] sun, float day, float twilight, float fade) {
      float vis = smooth((m[1] + 0.06F) / 0.1F) * fade * (0.35F + 0.65F * night);
      if (!(vis <= 0.01F)) {
         float size = 0.075F * d;
         float lit = 1.0F - Math.abs(phase - 4) / 4.0F;
         billboard(vc, pose, m, d * 1.006F, size * 7.0F, rgb(new float[]{0.62F, 0.72F, 1.0F}), Math.min(1.0F, 0.07F * vis * lit * night), false);
         billboard(vc, pose, m, d * 1.004F, size * 2.6F, rgb(new float[]{0.8F, 0.86F, 1.0F}), Math.min(1.0F, 0.14F * vis * lit), false);
         billboard(vc, pose, m, d * 1.002F, size, rgb(new float[]{1.0F, 0.99F, 0.95F}), vis, true);
         if (phase != 0) {
            float k = phase <= 4 ? (4 - phase) / 4.0F : (phase - 4) / 4.0F;
            float side = phase < 4 ? 1.0F : -1.0F;
            float off = 1.02F * size * k * 2.0F * side;
            float[] r = right(m);
            float[] dir = norm(m[0] * d + r[0] * off, m[1] * d + r[1] * off, m[2] * d + r[2] * off);
            billboard(vc, pose, dir, d, size * 1.06F, skyColor(m, sun, day, twilight), Math.min(1.0F, fade * 0.97F), true);
         }
      }
   }

   private static float[] cloudArgs(Minecraft mc, ModConfig c, float dist) {
      ensureClouds(mc, c.realSkyCloudAmount);
      Vec3 cam = mc.gameRenderer.getMainCamera().position();
      double t = animMillis() % 36000000L / 1000.0;
      float sizeTex = dist * 1.6F;
      double baseU = cam.x * 0.25 / sizeTex + t * 0.0045;
      double baseV = cam.z * 0.25 / sizeTex + t * 0.0015;
      double hiU = cam.x * 0.15 / sizeTex + t * 0.007;
      double hiV = cam.z * 0.15 / sizeTex - t * 0.002;
      return new float[]{
         dist,
         sizeTex,
         (float)(baseU - Math.floor(baseU)),
         (float)(baseV - Math.floor(baseV)),
         (float)(hiU - Math.floor(hiU)),
         (float)(hiV - Math.floor(hiV)),
         rain(mc)
      };
   }

   private static void drawClouds(VertexConsumer vc, Pose pose, float[] a, float lx, float ly, float lz) {
      float dist = a[0];
      float tex = a[1];
      float rain = a[6];
      float thin = 1.0F - 0.4F * sNight * (1.0F - rain);
      cloudLayer(vc, pose, dist, dist * 0.3F, tex * 1.4F, a[4], a[5], 0.5F, 2.2F, 0.32F * (1.0F - rain * 0.7F) * thin, rain, lx, ly, lz);
      cloudLayer(vc, pose, dist, dist * 0.16F, tex, a[2], a[3], 1.0F, 1.0F, 0.95F * thin, rain, lx, ly, lz);
   }

   private static void cloudLayer(
      VertexConsumer vc,
      Pose pose,
      float radius,
      float height,
      float tex,
      float uOff,
      float vOff,
      float uScale,
      float vScale,
      float strength,
      float rain,
      float lx,
      float ly,
      float lz
   ) {
      float[] xs = cuts(radius, uOff, tex / uScale);
      float[] zs = cuts(radius, vOff, tex / vScale);
      int nx = xs.length;
      int nz = zs.length;
      if (cloudAl.length < nx * nz) {
         cloudAl = new float[nx * nz];
         cloudCol = new int[nx * nz];
         cloudBehind = new boolean[nx * nz];
      }

      float[] al = cloudAl;
      int[] col = cloudCol;
      boolean[] back = cloudBehind;

      for (int i = 0; i < nx; i++) {
         for (int j = 0; j < nz; j++) {
            float x = xs[i];
            float z = zs[j];
            float r = (float)Math.sqrt(x * x + z * z) / radius;
            al[i * nz + j] = strength * (1.0F - smooth((r - 0.45F) / 0.55F));
            float l = (float)Math.sqrt(x * x + height * height + z * z);
            back[i * nz + j] = (x * lx + height * ly + z * lz) / l < cullQuad;
            col[i * nz + j] = -1;
         }
      }

      for (int i = 0; i < nx - 1; i++) {
         float uA = uOff + xs[i] / tex * uScale;
         float uB = uOff + xs[i + 1] / tex * uScale;
         float tileU = (float)Math.floor((uA + uB) * 0.5F);
         float cu0 = cloudU(uA - tileU);
         float cu1 = cloudU(uB - tileU);

         for (int j = 0; j < nz - 1; j++) {
            int k00 = i * nz + j;
            int k10 = (i + 1) * nz + j;
            int k11 = (i + 1) * nz + j + 1;
            int k01 = i * nz + j + 1;
            if ((!(al[k00] <= 0.002F) || !(al[k10] <= 0.002F) || !(al[k11] <= 0.002F) || !(al[k01] <= 0.002F))
               && (!back[k00] || !back[k10] || !back[k11] || !back[k01])) {
               if (col[k00] < 0) {
                  col[k00] = cloudColorAt(xs[i], height, zs[j], rain);
               }

               if (col[k10] < 0) {
                  col[k10] = cloudColorAt(xs[i + 1], height, zs[j], rain);
               }

               if (col[k11] < 0) {
                  col[k11] = cloudColorAt(xs[i + 1], height, zs[j + 1], rain);
               }

               if (col[k01] < 0) {
                  col[k01] = cloudColorAt(xs[i], height, zs[j + 1], rain);
               }

               float vA = vOff + zs[j] / tex * vScale;
               float vB = vOff + zs[j + 1] / tex * vScale;
               float tileV = (float)Math.floor((vA + vB) * 0.5F);
               float cv0 = cloudV(vA - tileV);
               float cv1 = cloudV(vB - tileV);
               cloudVertex(vc, pose, xs[i], height, zs[j], cu0, cv0, col[k00], al[k00]);
               cloudVertex(vc, pose, xs[i + 1], height, zs[j], cu1, cv0, col[k10], al[k10]);
               cloudVertex(vc, pose, xs[i + 1], height, zs[j + 1], cu1, cv1, col[k11], al[k11]);
               cloudVertex(vc, pose, xs[i], height, zs[j + 1], cu0, cv1, col[k01], al[k01]);
            }
         }
      }
   }

   private static int cloudColorAt(float x, float y, float z, float rain) {
      if (sDay == 0.0F && sTwilight == 0.0F) {
         return cloudColor(0.0F, 1.0F, 0.0F, rain);
      } else {
         float l = (float)Math.sqrt(x * x + y * y + z * z);
         return cloudColor(x / l, y / l, z / l, rain);
      }
   }

   private static boolean behind(float[] d, float lx, float ly, float lz) {
      return d[0] * lx + d[1] * ly + d[2] * lz < cullQuad;
   }

   private static void cloudVertex(VertexConsumer vc, Pose pose, float x, float y, float z, float u, float v, int rgb, float alpha) {
      put(vc, x, y, z, argb(rgb, alpha), u, v);
   }

   private static float[] cuts(float radius, float off, float size) {
      int k0 = (int)Math.floor(off - radius / size) - 1;
      int k1 = (int)Math.ceil(off + radius / size) + 1;
      float[] all = new float[29 + Math.max(0, k1 - k0 + 1)];
      int n = 0;

      for (int i = 0; i <= 28; i++) {
         all[n++] = (i / 28.0F * 2.0F - 1.0F) * radius;
      }

      for (int k = k0; k <= k1; k++) {
         float x = (k - off) * size;
         if (x > -radius && x < radius) {
            all[n++] = x;
         }
      }

      Arrays.sort(all, 0, n);
      int m = 0;
      float last = Float.NEGATIVE_INFINITY;

      for (int i = 0; i < n; i++) {
         if (!(all[i] - last < 0.001F)) {
            all[m++] = all[i];
            last = all[i];
         }
      }

      return Arrays.copyOf(all, m);
   }

   private static float cloudU(float u) {
      return (256.5F + Math.max(0.0F, Math.min(1.0F, u)) * 255.0F) / 512.0F;
   }

   private static float cloudV(float v) {
      return (0.5F + Math.max(0.0F, Math.min(1.0F, v)) * 255.0F) / 256.0F;
   }

   private static int cloudColor(float dx, float dy, float dz, float rain) {
      if (sDay == 0.0F && sTwilight == 0.0F) {
         if (rain != nightRain || sMoonLit != nightMoon) {
            nightRain = rain;
            nightMoon = sMoonLit;
            nightCloud = cloudMix(0.15F + 0.07F * sMoonLit, 0.17F + 0.07F * sMoonLit, 0.25F + 0.08F * sMoonLit, rain);
         }

         return nightCloud;
      } else {
         float cosS = Math.max(0.0F, dx * SUN[0] + dy * SUN[1] + dz * SUN[2]);
         float sunLight = 0.78F + 0.22F * cosS * cosS;
         float nr = 0.15F + 0.07F * sMoonLit;
         float ng = 0.17F + 0.07F * sMoonLit;
         float nb = 0.25F + 0.08F * sMoonLit;
         float r = nr + (0.97F * sunLight - nr) * sDay;
         float g = ng + (0.97F * sunLight - ng) * sDay;
         float b = nb + (sunLight - nb) * sDay;
         float hl = (float)Math.sqrt(dx * dx + dz * dz);
         float sl = (float)Math.sqrt(SUN[0] * SUN[0] + SUN[2] * SUN[2]);
         float toward = hl > 1.0E-4F && sl > 1.0E-4F ? (dx * SUN[0] + dz * SUN[2]) / (hl * sl) : 0.0F;
         float sunward = (toward + 1.0F) / 2.0F;
         float s2 = sunward * sunward;
         float tr = 0.62F + 0.38F * s2;
         float tg = 0.48F + 0.1F * s2;
         float tb = 0.62F - 0.26F * s2;
         float k = sTwilight * 0.85F;
         r += (tr - r) * k;
         g += (tg - g) * k;
         b += (tb - b) * k;
         return cloudMix(r, g, b, rain);
      }
   }

   private static int cloudMix(float r, float g, float b, float rain) {
      float gray = (r + g + b) / 3.0F;
      float dark = 1.0F - 0.45F * rain;
      int ri = Math.round(Math.max(0.0F, Math.min(1.0F, (r + (gray - r) * rain) * dark)) * 255.0F);
      int gi = Math.round(Math.max(0.0F, Math.min(1.0F, (g + (gray - g) * rain) * dark)) * 255.0F);
      int bi = Math.round(Math.max(0.0F, Math.min(1.0F, (b + (gray - b) * rain) * dark)) * 255.0F);
      return ri << 16 | gi << 8 | bi;
   }

   private static void ensureClouds(Minecraft mc, float amount) {
      atlas(mc);
      if (cloudNoise == null) {
         cloudNoise = tileNoise(256, 790741L);
      }

      amount = Math.max(0.0F, Math.min(1.0F, amount));
      if (!(Math.abs(amount - cloudAmountBuilt) < 0.01F)) {
         float cov = 0.78F - amount * 0.42F;
         NativeImage img = atlasTexture.getPixels();
         if (img != null) {
            for (int y = 0; y < 256; y++) {
               for (int x = 0; x < 256; x++) {
                  float n = cloudNoise[y * 256 + x];
                  float a = smooth((n - cov) / 0.22F);
                  float thick = smooth((n - cov) / 0.5F);
                  int g = Math.round(255.0F * (1.0F - 0.32F * thick));
                  img.setPixel(256 + x, y, Math.round(a * 255.0F) << 24 | g << 16 | g << 8 | g);
               }
            }

            atlasTexture.upload();
            cloudAmountBuilt = amount;
         }
      }
   }

   private static float[] tileNoise(int size, long seed) {
      float[] out = new float[size * size];
      float total = 0.0F;
      int[] cells = new int[]{4, 8, 16, 32, 64};
      float[] amps = new float[]{1.0F, 0.55F, 0.3F, 0.16F, 0.08F};
      Random r = new Random(seed);

      for (int o = 0; o < cells.length; o++) {
         int cn = cells[o];
         float[] lat = new float[cn * cn];

         for (int i = 0; i < lat.length; i++) {
            lat[i] = r.nextFloat();
         }

         for (int y = 0; y < size; y++) {
            float fy = (float)y / size * cn;
            int y0 = (int)fy;
            float ty = smooth(fy - y0);

            for (int x = 0; x < size; x++) {
               float fx = (float)x / size * cn;
               int x0 = (int)fx;
               float tx = smooth(fx - x0);
               int x1 = (x0 + 1) % cn;
               int y1 = (y0 + 1) % cn;
               float a = lat[y0 * cn + x0] + (lat[y0 * cn + x1] - lat[y0 * cn + x0]) * tx;
               float b = lat[y1 * cn + x0] + (lat[y1 * cn + x1] - lat[y1 * cn + x0]) * tx;
               out[y * size + x] = out[y * size + x] + (a + (b - a) * ty) * amps[o];
            }
         }

         total += amps[o];
      }

      float min = Float.MAX_VALUE;
      float max = -Float.MAX_VALUE;

      for (float v : out) {
         min = Math.min(min, v);
         max = Math.max(max, v);
      }

      for (int i = 0; i < out.length; i++) {
         out[i] = (out[i] - min) / Math.max(1.0E-4F, max - min);
      }

      return out;
   }

   public static void renderLighting(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      ModConfig c = ModConfig.get();
      if (c.realSkyLighting && active() && inOverworld() && mc.player != null && !(fade <= 0.01F)) {
         float sky = mc.level.getBrightness(LightLayer.SKY, mc.player.blockPosition()) / 15.0F;
         if (!(sky <= 0.05F)) {
            float warm = sTwilight * smooth((SUN[1] + 0.12F) / 0.2F) * 0.11F;
            float cool = sNight * (0.1F + 0.05F * sMoonLit);
            float s = sky * fade;
            int w = ctx.guiWidth();
            int h = ctx.guiHeight();
            if (warm * s > 0.004F) {
               ctx.fill(0, 0, w, h, Math.round(warm * s * 255.0F) << 24 | 16752720);
            }

            if (cool * s > 0.004F) {
               ctx.fill(0, 0, w, h, Math.round(cool * s * 255.0F) << 24 | 2901630);
            }
         }
      }
   }

   private static float[] right(float[] dir) {
      float rx = -dir[2];
      float rz = dir[0];
      float rl = (float)Math.sqrt(rx * rx + rz * rz);
      return rl < 1.0E-4F ? new float[]{1.0F, 0.0F, 0.0F} : new float[]{rx / rl, 0.0F, rz / rl};
   }

   private static float[] up(float[] dir, float[] r) {
      return new float[]{r[1] * dir[2] - r[2] * dir[1], r[2] * dir[0] - r[0] * dir[2], r[0] * dir[1] - r[1] * dir[0]};
   }

   private static void billboard(VertexConsumer vc, Pose pose, float[] dir, float d, float size, int rgb, float alpha, boolean moon) {
      float[] r = right(dir);
      float[] u = up(dir, r);
      float x = dir[0] * d;
      float y = dir[1] * d;
      float z = dir[2] * d;
      float s = size * 0.5F;
      float u0 = moon ? 0.25F : 0.0F;
      float u1 = moon ? 0.5F : 0.25F;
      float[][] p = BB_P;
      float[][] uv = BB_UV;
      setV(p[0], x - r[0] * s - u[0] * s, y - r[1] * s - u[1] * s, z - r[2] * s - u[2] * s);
      setV(p[1], x + r[0] * s - u[0] * s, y + r[1] * s - u[1] * s, z + r[2] * s - u[2] * s);
      setV(p[2], x + r[0] * s + u[0] * s, y + r[1] * s + u[1] * s, z + r[2] * s + u[2] * s);
      setV(p[3], x - r[0] * s + u[0] * s, y - r[1] * s + u[1] * s, z - r[2] * s + u[2] * s);
      uv[0][0] = u0;
      uv[0][1] = 0.5F;
      uv[1][0] = u1;
      uv[1][1] = 0.5F;
      uv[2][0] = u1;
      uv[2][1] = 0.0F;
      uv[3][0] = u0;
      uv[3][1] = 0.0F;
      Arrays.fill(BB_RGB, rgb);
      Arrays.fill(BB_ALPHA, alpha);
      quad(vc, pose, p, uv, BB_RGB, BB_ALPHA);
   }

   private static void setV(float[] v, float x, float y, float z) {
      v[0] = x;
      v[1] = y;
      v[2] = z;
   }

   private static void quad(VertexConsumer vc, Pose pose, float[][] p, float[][] uv, int[] rgb, float[] alpha) {
      float ax = p[1][0] - p[0][0];
      float ay = p[1][1] - p[0][1];
      float az = p[1][2] - p[0][2];
      float bx = p[2][0] - p[0][0];
      float by = p[2][1] - p[0][1];
      float bz = p[2][2] - p[0][2];
      float nx = ay * bz - az * by;
      float ny = az * bx - ax * bz;
      float nz = ax * by - ay * bx;
      float cx = p[0][0] + p[2][0];
      float cy = p[0][1] + p[2][1];
      float cz = p[0][2] + p[2][2];
      boolean flip = nx * cx + ny * cy + nz * cz > 0.0F;

      for (int k = 0; k < 4; k++) {
         int i = flip ? 3 - k : k;
         int a = Math.max(0, Math.min(255, Math.round(alpha[i] * 255.0F)));
         put(vc, p[i][0], p[i][1], p[i][2], a << 24 | rgb[i] & 16777215, uv[i][0], uv[i][1]);
      }
   }

   public static Identifier atlas(Minecraft mc) {
      if (!textureReady) {
         atlasTexture = (DynamicTexture)Compat.smoothTexture("realsky", atlas());
         mc.getTextureManager().register(ATLAS, atlasTexture);
         textureReady = true;
      }

      return ATLAS;
   }

   public static boolean drawsAurora() {
      return active() && inOverworld();
   }

   public static float auroraV(float v) {
      return (128.5F + Math.max(0.0F, Math.min(1.0F, v)) * 63.0F) / 256.0F;
   }

   public static float auroraU(float u) {
      return (0.5F + Math.max(0.0F, Math.min(1.0F, u)) * 255.0F) / 512.0F;
   }

   private static void ensureData(Minecraft mc) {
      atlas(mc);
      if (stars == null) {
         Random r = new Random(38617432L);
         int[] tints = new int[]{16777215, 16777215, 16777215, 15002879, 13622527, 12570879, 16774886, 16771524, 16766624, 16760458, 16753274};
         stars = new float[4800][];
         starRgb = new int[stars.length];

         for (int i = 0; i < 3200; i++) {
            float[] d = randomDir(r);
            double m = Math.pow(r.nextDouble(), 3.2);
            float size = (float)(0.0055 + 0.016 * m);
            float bright = (float)(0.4 + 0.6 * Math.pow(r.nextDouble(), 1.4) * (0.5 + 0.5 * m));
            stars[i] = star(d, size, bright, r);
            starRgb[i] = tints[r.nextInt(tints.length)];
         }

         float[] a = norm(0.92F, 0.12F, -0.37F);
         float[] n = norm(0.25F, 0.62F, 0.74F);
         float[] b = cross(n, a);

         for (int i = 0; i < 1600; i++) {
            float[] d = milkyDir(r, a, b, n, 0.09F);
            float size = (float)(0.0042 + 0.006 * Math.pow(r.nextDouble(), 3.0));
            float bright = (float)(0.3 + 0.45 * r.nextDouble());
            stars[3200 + i] = star(d, size, bright, r);
            starRgb[3200 + i] = r.nextInt(3) == 0 ? 16773338 : 15265535;
         }

         glow = new float[1100][];
         glowRgb = new int[1100];

         for (int i = 0; i < 1100; i++) {
            float[] d = milkyDir(r, a, b, n, 0.055F);
            double th = Math.atan2(d[0] * b[0] + d[1] * b[1] + d[2] * b[2], d[0] * a[0] + d[1] * a[1] + d[2] * a[2]);
            float core = (float)Math.exp(-Math.pow((th - 0.9) / 0.7, 2.0));
            float size = (float)(0.09 + 0.09 * r.nextDouble() + 0.06 * core);
            float bright = (float)(0.028 + 0.03 * r.nextDouble() + 0.045 * core);
            glow[i] = star(d, size, bright, r);
            glowRgb[i] = core > 0.5F && r.nextBoolean() ? 16769726 : (r.nextInt(3) == 0 ? 13161727 : 15132916);
         }

         dust = new float[70][];

         for (int i = 0; i < 70; i++) {
            double th = 0.2 + r.nextDouble() * 1.6;
            float off = (float)(r.nextGaussian() * 0.012);
            float[] d = norm(
               (float)(a[0] * Math.cos(th) + b[0] * Math.sin(th)) + n[0] * off,
               (float)(a[1] * Math.cos(th) + b[1] * Math.sin(th)) + n[1] * off,
               (float)(a[2] * Math.cos(th) + b[2] * Math.sin(th)) + n[2] * off
            );
            dust[i] = star(d, (float)(0.05 + 0.05 * r.nextDouble()), (float)(0.25 + 0.2 * r.nextDouble()), r);
         }

         starQuad = new float[stars.length][];
         starHaloQuad = new float[stars.length][];

         for (int i = 0; i < stars.length; i++) {
            float[] s = stars[i];
            starQuad[i] = dotCorners(s, 0.97F, s[3]);
            if (s[4] > 0.8F && i < 3200) {
               starHaloQuad[i] = dotCorners(s, 0.97194F, s[3] * 3.2F);
            }
         }

         glowQuad = new float[glow.length][];

         for (int ix = 0; ix < glow.length; ix++) {
            glowQuad[ix] = dotCorners(glow[ix], 0.985F, glow[ix][3]);
         }
      }
   }

   private static NativeImage atlas() {
      int s = 128;
      NativeImage img = new NativeImage(512, 256, false);
      img.fillRect(0, 0, 512, 256, 0);
      Random r = new Random(77L);
      float[] maria = tileNoise(s, 5066575L);
      float[] fine = tileNoise(s, 24229L);
      int nCr = 90;
      double[][] craters = new double[nCr][];

      for (int i = 0; i < nCr; i++) {
         double rad = i < 8 ? 0.08 + r.nextDouble() * 0.12 : 0.015 + Math.pow(r.nextDouble(), 2.0) * 0.07;
         craters[i] = new double[]{r.nextDouble() * 1.8 - 0.9, r.nextDouble() * 1.8 - 0.9, rad};
      }

      double rayX = -0.25;
      double rayY = 0.45;

      for (int y = 0; y < s; y++) {
         for (int x = 0; x < s; x++) {
            double dx = (x + 0.5) / (s / 2.0) - 1.0;
            double dy = (y + 0.5) / (s / 2.0) - 1.0;
            double d = Math.sqrt(dx * dx + dy * dy);
            double core = Math.max(0.0, 1.0 - d / 0.3);
            double halo = Math.max(0.0, 1.0 - d) * Math.max(0.0, 1.0 - d);
            double a = Math.min(1.0, core * 1.2 + halo * 0.5);
            if (d < 0.12) {
               a = 1.0;
            }

            img.setPixel(x, y, (int)Math.round(a * 255.0) << 24 | 16777215);
            double md = d / 0.95;
            double edge = Math.max(0.0, Math.min(1.0, (1.0 - md) * s * 0.4));
            double shade = 0.88;
            float m = maria[y * s + x];
            shade -= 0.3 * smooth((m - 0.48F) / 0.2F);
            shade += (fine[y * s + x] - 0.5) * 0.1;

            for (double[] c : craters) {
               double cd = Math.hypot(dx - c[0], dy - c[1]) / c[2];
               if (cd < 0.85) {
                  shade -= 0.1 * (1.0 - cd / 0.85);
               } else if (cd < 1.15) {
                  shade += 0.12 * (1.0 - Math.abs(cd - 1.0) / 0.15) * (dx - c[0] < 0.0 ? 1.0 : 0.5);
               }
            }

            double rd = Math.hypot(dx - rayX, dy - rayY);
            if (rd < 0.06) {
               shade += 0.2;
            } else if (rd < 0.9) {
               double ang = Math.atan2(dy - rayY, dx - rayX);
               double ray = Math.pow(Math.abs(Math.sin(ang * 7.0 + 0.3)), 30.0) * (1.0 - rd / 0.9);
               shade += 0.14 * ray;
            }

            shade *= 1.0 - 0.3 * Math.pow(md, 4.0);
            int g = (int)Math.round(Math.max(0.0, Math.min(1.0, shade)) * 255.0);
            int gb = (int)Math.round(Math.max(0.0, Math.min(1.0, shade * 0.97)) * 255.0);
            img.setPixel(s + x, y, (int)Math.round(edge * 255.0) << 24 | g << 16 | g << 8 | gb);
         }
      }

      for (int x = 0; x < 256; x++) {
         double u = x / 256.0 * Math.PI * 2.0;
         double rays = 0.55
            + 0.2 * Math.sin(u * 7.0 + 0.4)
            + 0.13 * Math.sin(u * 19.0 + 1.7)
            + 0.08 * Math.sin(u * 41.0 + 2.9)
            + 0.05 * Math.sin(u * 83.0 + 0.3);
         rays = Math.max(0.15, Math.min(1.0, rays));

         for (int y = 0; y < 64; y++) {
            double v = y / 63.0;
            double rise = Math.pow(v, 1.6);
            double edge = Math.min(1.0, (1.0 - v) / 0.06);
            double glowB = v > 0.82 ? 1.0 + 0.6 * (v - 0.82) / 0.18 : 1.0;
            double ax = Math.max(0.0, Math.min(1.0, rise * edge * glowB * (0.35 + 0.65 * rays)));
            img.setPixel(x, 128 + y, (int)Math.round(ax * 255.0) << 24 | 16777215);
         }
      }

      return img;
   }

   private static float[] star(float[] d, float size, float bright, Random r) {
      return new float[]{d[0], d[1], d[2], size, bright, 0.8F + r.nextFloat() * 3.2F, r.nextFloat() * 6.283F};
   }

   private static float[] randomDir(Random r) {
      float x;
      float y;
      float z;
      float l;
      do {
         x = r.nextFloat() * 2.0F - 1.0F;
         y = r.nextFloat() * 2.0F - 1.0F;
         z = r.nextFloat() * 2.0F - 1.0F;
         l = x * x + y * y + z * z;
      } while (l > 1.0F || l < 1.0E-4F);

      return norm(x, y, z);
   }

   private static float[] milkyDir(Random r, float[] a, float[] b, float[] n, float spread) {
      double th = r.nextDouble() * Math.PI * 2.0;
      float off = (float)(r.nextGaussian() * spread);
      return norm(
         (float)(a[0] * Math.cos(th) + b[0] * Math.sin(th)) + n[0] * off,
         (float)(a[1] * Math.cos(th) + b[1] * Math.sin(th)) + n[1] * off,
         (float)(a[2] * Math.cos(th) + b[2] * Math.sin(th)) + n[2] * off
      );
   }

   private static float[] mix(float[] a, float[] b, float t) {
      return new float[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
   }

   private static int rgb(float[] c) {
      int r = Math.round(Math.max(0.0F, Math.min(1.0F, c[0])) * 255.0F);
      int g = Math.round(Math.max(0.0F, Math.min(1.0F, c[1])) * 255.0F);
      int b = Math.round(Math.max(0.0F, Math.min(1.0F, c[2])) * 255.0F);
      return r << 16 | g << 8 | b;
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static double smooth(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }

   private static float[] norm(float x, float y, float z) {
      float l = (float)Math.sqrt(x * x + y * y + z * z);
      return new float[]{x / l, y / l, z / l};
   }

   private static float[] cross(float[] p, float[] q) {
      return norm(p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]);
   }

   private RealSky() {
   }

   static {
      for (int i = 0; i < SIN.length; i++) {
         SIN[i] = (float)Math.sin(i * Math.PI * 2.0 / SIN.length);
      }

      cloudAl = new float[0];
      cloudCol = new int[0];
      cloudBehind = new boolean[0];
      nightRain = Float.NaN;
      nightMoon = Float.NaN;
      BB_P = new float[4][3];
      BB_UV = new float[4][2];
      DUST_DIR = new float[3];
      BB_RGB = new int[4];
      BB_ALPHA = new float[4];
   }
}
