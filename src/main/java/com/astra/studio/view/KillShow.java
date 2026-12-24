package com.astra.studio.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.emote.EmoteProps;
import com.astra.studio.fun.KillEffects;
import com.astra.studio.hit.HitColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class KillShow {
   private static final Identifier DOT = Identifier.fromNamespaceAndPath("astrax", "fx/dot");
   private static boolean dotReady;
   private static final int PURPLE = 10628095;
   private static final int PINK = 16732120;
   private static final int WHITE = 16049919;
   private static final int[] GLASS = new int[]{11816191, 16736210, 5941503, 5042400, 16766042, 15261951};
   private static final float BOLT_TIME = 0.95F;
   private static final float HOLE_TIME = 2.1F;
   private static final float GLASS_TIME = 2.2F;
   private static final float RAIN_TIME = 2.8F;
   private static final float CROWN_TIME = 2.5F;
   private static final float ROCKET_TIME = 2.9F;
   private static final float NOVA_TIME = 2.4F;
   private static final float RIFT_TIME = 2.1F;
   private static final float METEOR_TIME = 2.3F;
   private static final float TWISTER_TIME = 2.5F;
   private static final float BEAM_TIME = 2.1F;
   private static final float ICE_TIME = 2.3F;
   private static final float PIXEL_TIME = 2.2F;
   private static final float PHOENIX_TIME = 2.7F;
   private static final float SWORDS_TIME = 2.8F;
   private static final int MAX = 12;
   private static final List<KillShow.Show> SHOWS = new ArrayList<>();
   private static int paint;
   private static final int GOLD = 16761404;
   private static final int GOLD_LIGHT = 16773816;
   private static final int[] ROCKETS = new int[]{16761404, 16732072, 5944575, 11558143, 6094748};
   private static final int SKY = 5952255;
   private static final int ICE = 14546943;
   private static final int VIOLET = 9067775;
   private static final int CYAN = 5042400;
   private static final int FIRE = 16742940;
   private static final int FIRE_LIGHT = 16765514;
   private static final int EMBER = 16726554;
   private static final KillShow.V EX = new KillShow.V(1.0F, 0.0F, 0.0F);
   private static final KillShow.V EZ = new KillShow.V(0.0F, 0.0F, 1.0F);
   private static final KillShow.V UP = new KillShow.V(0.0F, 1.0F, 0.0F);
   private static final int BEAM = 16774872;
   private static final int FROST = 10478847;
   private static final int[] PIXELS = new int[]{10628095, 16732120, 5952255, 5042400, 16049919};
   public static int pixelsForTest;
   private static final float GRAVE_TIME = 3.2F;
   private static final float STORM_TIME = 2.8F;
   private static final float FLOWER_TIME = 2.8F;
   private static final float LAVA_TIME = 2.6F;
   private static final float HEART_TIME = 2.4F;
   private static final float FLY_TIME = 2.6F;
   private static final float GHOST_TIME = 2.9F;
   private static final float STARS_TIME = 3.0F;
   private static final int STONE = 13817565;
   private static final int LAVA = 16734746;
   private static final int LAVA_LIGHT = 16769162;
   private static final int RED = 16724821;
   private static final int STAR_LINE = 7317759;
   private static final int[] PETALS = new int[]{16736168, 16766042, 11816191, 5941503, 16777215, 16742970};
   private static final int[] WINGS = new int[]{11816191, 16736210, 5941503, 16766042, 5042400};
   private static final Map<Character, String[]> FONT = new HashMap<>();

   public static float lifeOf(String kind) {
      return switch (kind) {
         case "neonbolt" -> 0.95F;
         case "blackhole" -> 2.1F;
         case "prem_goldrain" -> 2.8F;
         case "prem_krone" -> 2.5F;
         case "prem_firework" -> 2.9F;
         case "prem_supernova" -> 2.4F;
         case "prem_riss" -> 2.1F;
         case "prem_meteor" -> 2.3F;
         case "prem_wirbel" -> 2.5F;
         case "lightbeam" -> 2.1F;
         case "icecrystal" -> 2.3F;
         case "pixel" -> 2.2F;
         case "prem_phoenix" -> 2.7F;
         case "prem_schwerter" -> 2.8F;
         case "grave" -> 3.2F;
         case "storm" -> 2.8F;
         case "flowers" -> 2.8F;
         case "lavacrack" -> 2.6F;
         case "heartbreak" -> 2.4F;
         case "butterflies" -> 2.6F;
         case "prem_geisterdrache" -> 2.9F;
         case "prem_sternbild" -> 3.0F;
         default -> 2.2F;
      };
   }

   public static void start(String kind, double x, double y, double z, float height, int victim) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         double floor = GroundFx.ground(mc.level, x, y + 0.3, z, 6.0);
         if (SHOWS.size() >= 12) {
            SHOWS.remove(0);
         }

         long now = Util.getMillis();
         Entity who = victim == 0 ? null : mc.level.getEntity(victim);
         String name = who != null && !KillEffects.isPreview(who)
            ? who.getName().getString()
            : (mc.player == null ? "?" : mc.player.getName().getString());
         SHOWS.add(
            new KillShow.Show(
               kind, new Vec3(x, y, z), Math.max(0.5F, height), Double.isNaN(floor) ? y - 6.0 : floor, victim, now, now * 31L + victim, name
            )
         );
      }
   }

   public static boolean hides(LivingEntity e) {
      if (!SHOWS.isEmpty() && (e.isDeadOrDying() || KillEffects.isPreview(e))) {
         long now = Util.getMillis();

         for (KillShow.Show s : SHOWS) {
            if (s.victim == e.getId()) {
               String var7 = s.kind;

               long after = switch (var7) {
                  case "glass" -> 0L;
                  case "blackhole" -> 450L;
                  case "prem_supernova" -> 300L;
                  case "prem_riss" -> 650L;
                  case "prem_meteor" -> 700L;
                  case "prem_wirbel" -> 500L;
                  case "lightbeam" -> 900L;
                  case "icecrystal" -> 950L;
                  case "pixel" -> 200L;
                  case "prem_phoenix" -> 400L;
                  case "grave" -> 450L;
                  case "lavacrack" -> 900L;
                  case "butterflies" -> 150L;
                  case "prem_geisterdrache" -> 1750L;
                  case "prem_sternbild" -> 300L;
                  default -> -1L;
               };
               if (after >= 0L) {
                  return now - s.start > after;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int countForTest() {
      return SHOWS.size();
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (!SHOWS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            SHOWS.clear();
         } else {
            dot(mc);
            long now = Util.getMillis();
            SHOWS.removeIf(sx -> (float)(now - sx.start) > sx.life() * 1000.0F);
            Vec3 cam = mc.gameRenderer.getMainCamera().position();

            for (KillShow.Show s : SHOWS) {
               float t = (float)(now - s.start) / 1000.0F;
               paint = paintFor(s.kind, now);
               KillShow.V at = new KillShow.V(
                  (float)(s.at.x - cam.x), (float)(s.at.y - cam.y), (float)(s.at.z - cam.z)
               );
               float floor = (float)(s.floor - cam.y) + 0.03F;
               float size = size();
               if (size != 1.0F) {
                  matrices.pushPose();
                  matrices.translate(at.x, floor, at.z);
                  matrices.scale(size, size, size);
                  matrices.translate(-at.x, -floor, -at.z);
               }

               String var12 = s.kind;
               switch (var12) {
                  case "neonbolt":
                     bolt(matrices, collector, s, at, floor, t);
                     break;
                  case "blackhole":
                     hole(matrices, collector, s, at, t);
                     break;
                  case "prem_goldrain":
                     goldRain(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_krone":
                     crown(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_firework":
                     rockets(matrices, collector, s, at, t);
                     break;
                  case "prem_supernova":
                     supernova(matrices, collector, s, at, t);
                     break;
                  case "prem_riss":
                     rift(matrices, collector, s, at, t);
                     break;
                  case "prem_meteor":
                     meteor(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_wirbel":
                     twister(matrices, collector, s, at, floor, t);
                     break;
                  case "lightbeam":
                     beam(matrices, collector, s, at, floor, t);
                     break;
                  case "icecrystal":
                     iceCrystal(matrices, collector, s, at, floor, t);
                     break;
                  case "pixel":
                     pixels(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_phoenix":
                     phoenix(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_schwerter":
                     swords(matrices, collector, s, at, floor, t);
                     break;
                  case "grave":
                     grave(matrices, collector, s, at, floor, t);
                     break;
                  case "storm":
                     storm(matrices, collector, s, at, floor, t);
                     break;
                  case "flowers":
                     flowers(matrices, collector, s, at, floor, t);
                     break;
                  case "lavacrack":
                     lavaCrack(matrices, collector, s, at, floor, t);
                     break;
                  case "heartbreak":
                     heart(matrices, collector, s, at, floor, t);
                     break;
                  case "butterflies":
                     butterflies(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_geisterdrache":
                     ghostDragon(matrices, collector, s, at, floor, t);
                     break;
                  case "prem_sternbild":
                     constellation(matrices, collector, s, at, floor, t);
                     break;
                  default:
                     glass(matrices, collector, s, at, floor, t);
               }

               if (size != 1.0F) {
                  matrices.popPose();
               }
            }
         }
      }
   }

   private static float size() {
      ModConfig c = ModConfig.get();
      return c.killEffectSized ? Math.max(0.5F, Math.min(2.0F, c.killEffectSize)) : 1.0F;
   }

   private static int paintFor(String kind, long now) {
      ModConfig c = ModConfig.get();
      if (c.killEffectTint
         && !kind.equals("prem_goldrain")
         && !kind.equals("prem_krone")
         && !kind.equals("prem_firework")
         && !kind.equals("grave")
         && !kind.equals("flowers")
         && !kind.equals("butterflies")) {
         int rgb = c.killEffectRainbow ? HitColor.rainbow((float)now / 1000.0F) : c.killEffectColor;
         return (rgb & 16777215) == 0 ? 65793 : rgb & 16777215;
      } else {
         return 0;
      }
   }

   private static int argb(int rgb, float alpha) {
      return GroundFx.argb(paint == 0 ? rgb : recolor(rgb), alpha);
   }

   private static int recolor(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      int max = Math.max(r, Math.max(g, b));
      int min = Math.min(r, Math.min(g, b));
      float sat = max == 0 ? 0.0F : (float)(max - min) / max;
      float lum = (0.3F * r + 0.59F * g + 0.11F * b) / 255.0F;
      if (sat < 0.25F) {
         return GroundFx.mix(paint, 16777215, 0.5F + 0.3F * lum);
      } else {
         float k = lum - 0.45F;
         return k > 0.0F ? GroundFx.mix(paint, 16777215, Math.min(0.55F, k * 1.2F)) : GroundFx.mix(paint, 0, Math.min(0.45F, -k));
      }
   }

   private static void bolt(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      int form = t < 0.16F ? 0 : (t < 0.34F ? 1 : 2);
      float down = clamp(t / 0.07F);
      float fade = t < 0.45F ? 1.0F : 1.0F - (t - 0.45F) / 0.5F;
      float since = t - (form == 0 ? 0.0F : (form == 1 ? 0.16F : 0.34F));
      float power = fade * (form > 0 && since < 0.035F ? 0.25F : 1.0F) * (0.86F + 0.14F * (float)Math.sin(t * 95.0F));
      Random r = new Random(s.seed * 7L + form);
      KillShow.V foot = new KillShow.V(at.x, Math.max(floor, at.y - 0.2F), at.z);
      List<KillShow.V[]> main = new ArrayList<>();
      List<KillShow.V[]> thin = new ArrayList<>();
      path(r, new KillShow.V(foot.x + gauss(r, 1.6F), foot.y + 17.0F, foot.z + gauss(r, 1.6F)), foot, 17, 0.85F, down, main);

      for (int i = 0; i < 6; i++) {
         KillShow.V from = main.get(Math.min(main.size() - 1, 2 + r.nextInt(12)))[0];
         double a = r.nextDouble() * Math.PI * 2.0;
         float len = 1.6F + r.nextFloat() * 2.8F;
         path(r, from, new KillShow.V(from.x + (float)Math.cos(a) * len, from.y - len * 0.9F, from.z + (float)Math.sin(a) * len), 6, 0.4F, down, thin);
      }

      if (down >= 1.0F) {
         for (int i = 0; i < 7; i++) {
            double a = (i + r.nextDouble()) / 7.0 * Math.PI * 2.0;
            float len = (1.1F + r.nextFloat() * 1.5F) * clamp((t - 0.07F) / 0.15F);
            path(
               r,
               new KillShow.V(foot.x, floor + 0.05F, foot.z),
               new KillShow.V(foot.x + (float)Math.cos(a) * len, floor + 0.05F, foot.z + (float)Math.sin(a) * len),
               6,
               0.28F,
               1.0F,
               thin
            );
         }
      }

      c.submitCustomGeometry(
         m,
         Compat.glow(GroundFx.soft()),
         (pose, vc) -> {
            chain(vc, pose, main, 1.3F, argb(10628095, power * 0.32F));
            chain(vc, pose, main, 0.6F, argb(10628095, power * 0.85F));
            chain(vc, pose, thin, 0.34F, argb(10628095, power * 0.8F));
            if (t > 0.05F) {
               float q = clamp((t - 0.06F) / 0.6F);
               float left = 1.0F - q;
               ring(
                  vc,
                  pose,
                  new KillShow.V(foot.x, floor + 0.06F, foot.z),
                  new KillShow.V(1.0F, 0.0F, 0.0F),
                  new KillShow.V(0.0F, 0.0F, 1.0F),
                  0.3F + 3.4F * (1.0F - left * left * left),
                  0.42F,
                  argb(10628095, left * 0.9F)
               );
            }
         }
      );
      c.order(1).submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         chain(vc, pose, main, 0.24F, argb(16049919, power));
         chain(vc, pose, thin, 0.11F, argb(16049919, power * 0.9F));
      });
      if (t > 0.05F) {
         float hit = clamp((t - 0.05F) / 0.12F);
         float g = 1.8F + 1.9F * hit;
         c.submitCustomGeometry(
            m,
            Compat.glow(DOT),
            (pose, vc) -> {
               GroundFx.flat(
                  vc,
                  pose,
                  foot.x - g,
                  foot.z - g,
                  foot.x + g,
                  foot.z - g,
                  foot.x + g,
                  foot.z + g,
                  foot.x - g,
                  foot.z + g,
                  floor + 0.02F,
                  argb(10628095, power * 0.9F)
               );
               face(vc, pose, new KillShow.V(foot.x, foot.y + 0.4F, foot.z), 2.1F * (1.0F - 0.35F * hit), argb(16049919, power * (1.0F - 0.55F * hit)));
            }
         );
      }
   }

   private static void chain(VertexConsumer vc, Pose pose, List<KillShow.V[]> segments, float w, int color) {
      int n = segments.size();
      KillShow.V[] own = new KillShow.V[n];

      for (int i = 0; i < n; i++) {
         own[i] = side(segments.get(i)[0], segments.get(i)[1]);
      }

      for (int i = 0; i < n; i++) {
         KillShow.V[] p = segments.get(i);
         KillShow.V s0 = i > 0 && ((KillShow.V[])segments.get(i - 1))[1] == p[0] ? joint(own[i - 1], own[i]) : own[i];
         KillShow.V s1 = i + 1 < n && ((KillShow.V[])segments.get(i + 1))[0] == p[1] ? joint(own[i], own[i + 1]) : own[i];
         strip(vc, pose, p[0], s0, p[1], s1, w, color);
      }
   }

   private static KillShow.V joint(KillShow.V a, KillShow.V b) {
      KillShow.V sum = new KillShow.V(a.x + b.x, a.y + b.y, a.z + b.z);
      return sum.len() < 0.3F ? b : sum.norm();
   }

   private static void path(Random r, KillShow.V a, KillShow.V b, int steps, float wild, float shown, List<KillShow.V[]> out) {
      KillShow.V last = a;

      for (int i = 1; i <= steps; i++) {
         float f = (float)i / steps;
         float w = i == steps ? 0.0F : wild;
         KillShow.V next = new KillShow.V(
            a.x + (b.x - a.x) * f + gauss(r, w), a.y + (b.y - a.y) * f + (wild > 0.5F ? gauss(r, w * 0.4F) : 0.0F), a.z + (b.z - a.z) * f + gauss(r, w)
         );
         if (f - 1.0F / steps < shown || out.isEmpty()) {
            out.add(new KillShow.V[]{last, next});
         }

         last = next;
      }
   }

   private static void hole(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float t) {
      float pull = 1.35F;
      float crash = 1.5F;
      KillShow.V mid = new KillShow.V(at.x, at.y + Math.max(0.9F, s.height * 0.6F), at.z);
      float size = t < 1.35F ? 0.78F * ease(clamp(t / 0.55F)) * (1.0F + 0.03F * (float)Math.sin(t * 22.0F)) : 0.78F * clamp(1.0F - (t - 1.35F) / 0.14999998F);
      float on = t < 1.35F ? clamp(t / 0.35F) : clamp(1.0F - (t - 1.35F) / 0.14999998F);
      KillShow.V side = cross(mid, new KillShow.V(0.0F, 1.0F, 0.0F)).norm();
      KillShow.V up = cross(side, mid).norm();
      KillShow.V view = mid.norm();
      KillShow.V ex = new KillShow.V(side.x * 0.96F + up.x * 0.28F, side.y * 0.96F + up.y * 0.28F, side.z * 0.96F + up.z * 0.28F);
      KillShow.V ez = cross(
            new KillShow.V(
               up.x * 0.92F - side.x * 0.27F - view.x * 0.34F, up.y * 0.92F - side.y * 0.27F - view.y * 0.34F, up.z * 0.92F - side.z * 0.27F - view.z * 0.34F
            ),
            ex
         )
         .norm();
      RenderType glow = Compat.glow(GroundFx.soft());
      if (size > 0.01F) {
         c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> face(vc, pose, mid, size * 4.0F, argb(10628095, on * 0.6F)));
         c.submitCustomGeometry(m, glow, (pose, vc) -> disk(vc, pose, mid, ex, ez, size, t, on, false));
         c.order(1).submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> disc(vc, pose, mid, size, -16645884));
         c.order(2).submitCustomGeometry(m, glow, (pose, vc) -> {
            ring(vc, pose, mid.toCamera(0.05F), side, up, size * 1.03F, size * 0.34F, argb(16732120, on * 0.9F));
            ring(vc, pose, mid.toCamera(0.06F), side, up, size * 1.01F, size * 0.12F, argb(16049919, on));
            disk(vc, pose, mid, ex, ez, size, t, on, true);
            Random r = new Random(s.seed);

            for (int i = 0; i < 46; i++) {
               float speed = 0.5F + r.nextFloat() * 0.45F;
               float shift = r.nextFloat();
               float far = 1.9F + r.nextFloat() * 1.9F;
               double a0 = r.nextDouble() * Math.PI * 2.0;
               float tilt = gauss(r, 0.5F);
               int color = r.nextInt(3) == 0 ? 16732120 : (r.nextInt(3) == 0 ? 16049919 : 10628095);
               float qx = (t / speed + shift) % 1.0F;
               if (!(t - qx * speed < -0.02F) || !(t < speed)) {
                  KillShow.V a = spiral(mid, a0, far, tilt, qx);
                  KillShow.V b = spiral(mid, a0, far, tilt, Math.max(0.0F, qx - 0.07F));
                  if (!behind(a, mid, size)) {
                     line(vc, pose, a, b, 0.07F + 0.05F * (1.0F - qx), argb(color, on * clamp(qx * 5.0F) * clamp(a.len() / 2.0F - 0.5F) * 0.95F));
                  }
               }
            }
         });
      }

      if (t > 1.44F) {
         float q = clamp((t - 1.5F + 0.06F) / 0.6599999F);
         float left = 1.0F - q;
         float big = 1.0F - left * left * left;
         c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
            face(vc, pose, mid, 1.6F + 4.2F * big, argb(10628095, left * 0.9F));
            face(vc, pose, mid, 1.0F + 1.8F * big, argb(16049919, left * left));
         });
         c.submitCustomGeometry(m, glow, (pose, vc) -> {
            ring(vc, pose, mid, ex, ez, 0.3F + 2.7F * big, 0.75F * left + 0.1F, argb(16732120, left * 0.6F));
            ring(vc, pose, mid, ex, ez, 0.3F + 2.7F * big, 0.2F, argb(16049919, left));
            Random r = new Random(s.seed + 5L);

            for (int i = 0; i < 26; i++) {
               KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 0.8F), gauss(r, 1.0F)).norm();
               float len = (2.0F + r.nextFloat() * 3.0F) * big;
               line(vc, pose, mid.add(d, len), mid.add(d, len * 0.62F), 0.12F, argb(i % 2 == 0 ? 16732120 : 10628095, left));
            }
         });
      }
   }

   private static KillShow.V spiral(KillShow.V mid, double a0, float far, float tilt, float q) {
      float left = 1.0F - q;
      float r = far * left * left + 0.25F * left;
      double a = a0 + q * q * 5.5;
      return new KillShow.V(mid.x + (float)Math.cos(a) * r, mid.y + tilt * r, mid.z + (float)Math.sin(a) * r);
   }

   private static boolean behind(KillShow.V p, KillShow.V mid, float size) {
      KillShow.V d = mid.norm();
      float along = p.x * d.x + p.y * d.y + p.z * d.z;
      if (along < 0.05F) {
         return false;
      } else {
         float k = mid.len() / along;
         return new KillShow.V(p.x * k - mid.x, p.y * k - mid.y, p.z * k - mid.z).len() < size * 1.04F;
      }
   }

   private static void disk(VertexConsumer vc, Pose pose, KillShow.V mid, KillShow.V ex, KillShow.V ez, float size, float t, float on, boolean front) {
      int n = 64;

      for (int band = 0; band < 3; band++) {
         float r = size * (1.45F + band * 0.42F);
         float w = size * (0.75F - band * 0.12F);
         int rgb = band == 0 ? 16049919 : (band == 1 ? 16732120 : 10628095);

         for (int i = 0; i < n; i++) {
            double a0 = (Math.PI * 2) * i / n;
            double a1 = (Math.PI * 2) * (i + 1) / n;
            KillShow.V p0 = on(mid, ex, ez, a0, r);
            KillShow.V p1 = on(mid, ex, ez, a1, r);
            if (p0.len() < mid.len() == front) {
               float arms = 0.55F + 0.45F * (float)Math.sin(a0 * 3.0 + t * (11.0F - band * 2.5F) + band);
               int color = argb(rgb, on * arms * (band == 0 ? 0.75F : 0.8F));
               quad(
                  vc,
                  pose,
                  on(mid, ex, ez, a0, r - w / 2.0F),
                  on(mid, ex, ez, a1, r - w / 2.0F),
                  on(mid, ex, ez, a1, r + w / 2.0F),
                  on(mid, ex, ez, a0, r + w / 2.0F),
                  color
               );
            }
         }
      }
   }

   private static void glass(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.2F - t) / 0.7F);
      float go = Math.max(0.0F, t - 0.09F);
      int n = 110;
      KillShow.V[][] tri = new KillShow.V[n][];
      int[] color = new int[n];
      float[] shine = new float[n];
      Random r = new Random(s.seed);
      KillShow.V sun = new KillShow.V(0.4F, 0.8F, 0.45F).norm();

      for (int i = 0; i < n; i++) {
         float h = r.nextFloat();
         float half = h > 0.75F ? 0.25F : 0.3F;
         KillShow.V o = new KillShow.V((r.nextFloat() * 2.0F - 1.0F) * half, h * s.height, (r.nextFloat() * 2.0F - 1.0F) * half * 0.7F);
         float vx = o.x * 6.5F + gauss(r, 1.5F);
         float vz = o.z * 8.0F + gauss(r, 1.5F);
         float vy = 1.6F + r.nextFloat() * 3.4F;
         float drag = (1.0F - (float)Math.exp(-go * 1.5F)) / 1.5F;
         float px = at.x + o.x + vx * drag;
         float pz = at.z + o.z + vz * drag;
         float y0 = at.y + o.y - floor;
         float g = 11.0F;
         float hit = (vy + (float)Math.sqrt(vy * vy + 2.0F * g * Math.max(0.0F, y0))) / g;
         float turn = go;
         float py;
         if (go < hit) {
            py = y0 + vy * go - g * go * go / 2.0F;
         } else {
            float v2 = (g * hit - vy) * 0.32F;
            float b = go - hit;
            float hop = 2.0F * v2 / g;
            py = b < hop ? v2 * b - g * b * b / 2.0F : 0.0F;
            turn = hit + Math.min(b, hop) * 0.6F;
         }

         float size = 0.09F + r.nextFloat() * 0.15F;
         KillShow.V axis = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)).norm();
         float angle = r.nextFloat() * 6.28F + turn * (4.0F + r.nextFloat() * 9.0F);
         KillShow.V e1 = turn(new KillShow.V(1.0F, 0.0F, 0.0F), axis, angle);
         KillShow.V e2 = turn(new KillShow.V(0.0F, 1.0F, 0.0F), axis, angle);
         KillShow.V mid = new KillShow.V(px, floor + 0.03F + Math.max(0.0F, py), pz);
         double a = r.nextDouble() * 6.28;
         tri[i] = new KillShow.V[3];

         for (int k = 0; k < 3; k++) {
            double q = a + k * 2.094 + gauss(r, 0.35F);
            float d = size * (0.75F + r.nextFloat() * 0.6F);
            tri[i][k] = mid.add(e1, (float)Math.cos(q) * d).add(e2, (float)Math.sin(q) * d);
         }

         color[i] = GLASS[r.nextInt(GLASS.length)];
         KillShow.V normal = cross(e1, e2);
         shine[i] = (float)Math.pow(Math.abs(normal.x * sun.x + normal.y * sun.y + normal.z * sun.z), 6.0);
      }

      c.submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> {
         for (int i = 0; i < n; i++) {
            int col = argb(GroundFx.mix(color[i], 16777215, 0.04F + 0.8F * shine[i]), fade * (0.66F + 0.32F * shine[i]));
            quad(vc, pose, tri[i][0], tri[i][1], tri[i][2], tri[i][2], col);
         }
      });
      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         for (int i = 0; i < n; i++) {
            int col = argb(GroundFx.mix(color[i], 16777215, 0.5F), fade * 0.8F);

            for (int k = 0; k < 3; k++) {
               line(vc, pose, tri[i][k], tri[i][(k + 1) % 3], 0.035F, col);
            }
         }
      });
      float flash = clamp(1.0F - t / 0.28F);
      if (flash > 0.0F) {
         KillShow.V mid = new KillShow.V(at.x, at.y + s.height * 0.55F, at.z);
         c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> face(vc, pose, mid, 1.6F + 1.8F * (1.0F - flash), argb(16049919, flash * 0.9F)));
      }
   }

   private static void goldRain(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.8F - t) / 0.5F);
      float beam = clamp(t / 0.15F) * clamp((1.7F - t) / 0.6F);
      Random r = new Random(s.seed);

      for (int i = 0; i < 90; i++) {
         float wait = r.nextFloat() * 1.15F;
         float x = gauss(r, 1.1F);
         float z = gauss(r, 1.1F);
         float h = 4.2F + r.nextFloat() * 1.2F;
         float spin = 5.0F + r.nextFloat() * 9.0F;
         float side = r.nextFloat() * 6.28F;
         float size = 0.75F + r.nextFloat() * 0.5F;
         float f = t - wait;
         if (!(f < 0.0F)) {
            float g = 13.0F;
            float hit = (float)Math.sqrt(2.0F * h / g);
            float y;
            float turn;
            if (f < hit) {
               y = h - g * f * f / 2.0F;
               turn = f * spin;
            } else {
               float v = g * hit * 0.3F;
               float b = f - hit;
               float hop = 2.0F * v / g;
               y = b < hop ? v * b - g * b * b / 2.0F : 0.0F;
               turn = b < hop ? hit * spin + b * spin * 0.5F : 0.0F;
               float out = Math.min(b, hop) * 1.3F;
               x += (float)Math.cos(side) * out;
               z += (float)Math.sin(side) * out;
            }

            float big = size * fade * clamp(f / 0.08F) / 16.0F * 1.35F;
            if (!(big <= 0.0F)) {
               m.pushPose();
               m.translate(at.x + x, floor + 0.02F + y, at.z + z);
               m.mulPose(Axis.YP.rotation(side));
               m.mulPose(Axis.XP.rotation(turn));
               m.scale(big, big, big);
               c.submitCustomGeometry(m, Compat.entityCutoutNoCull(DeathGhost.white()), (pose, vc) -> EmoteProps.coin(vc, pose));
               m.popPose();
            }
         }
      }

      c.submitCustomGeometry(
         m,
         Compat.glow(GroundFx.soft()),
         (pose, vc) -> {
            line(vc, pose, new KillShow.V(at.x, floor, at.z), new KillShow.V(at.x, floor + 5.4F, at.z), 2.6F, argb(16761404, beam * 0.45F));
            line(vc, pose, new KillShow.V(at.x, floor, at.z), new KillShow.V(at.x, floor + 5.4F, at.z), 1.2F, argb(16773816, beam * 0.35F));
            float q = clamp(t / 0.7F);
            float left = 1.0F - q;
            ring(
               vc,
               pose,
               new KillShow.V(at.x, floor + 0.04F, at.z),
               new KillShow.V(1.0F, 0.0F, 0.0F),
               new KillShow.V(0.0F, 0.0F, 1.0F),
               0.3F + 2.4F * (1.0F - left * left * left),
               0.4F,
               argb(16761404, left)
            );
         }
      );
      c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
         Random q = new Random(s.seed + 3L);

         for (int ix = 0; ix < 40; ix++) {
            float life = 0.5F + q.nextFloat() * 0.5F;
            float waitx = q.nextFloat() * 2.0F;
            float fx = (t - waitx) / life;
            KillShow.V p = new KillShow.V(at.x + gauss(q, 1.6F), floor + q.nextFloat() * 2.6F, at.z + gauss(q, 1.6F));
            if (fx > 0.0F && fx < 1.0F) {
               face(vc, pose, p, 0.1F, argb(ix % 2 == 0 ? 16773816 : 16761404, fade * (float)Math.sin(fx * Math.PI)));
            }
         }
      });
   }

   private static void crown(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float burst = 1.65F;
      float in = ease(clamp(t / 0.9F));
      float y = at.y + s.height + 0.35F + 2.6F * (1.0F - in) + 0.06F * (float)Math.sin(t * 5.0F);
      KillShow.V mid = new KillShow.V(at.x, y, at.z);
      float shake = clamp((t - 1.65F + 0.3F) / 0.3F);
      float size = t < 1.65F ? clamp(t / 0.25F) * (1.0F + 0.18F * shake * shake) : 0.0F;
      if (size > 0.0F) {
         float big = size * 2.1F / 16.0F;
         m.pushPose();
         m.translate(mid.x, mid.y, mid.z);
         m.mulPose(Axis.YP.rotation(6.5F * in + t * 0.7F));
         m.scale(big, big, big);
         c.submitCustomGeometry(m, Compat.entityCutoutNoCull(DeathGhost.white()), (pose, vc) -> EmoteProps.crownModel(vc, pose));
         m.popPose();
         c.submitCustomGeometry(
            m,
            Compat.glow(GroundFx.soft()),
            (pose, vc) -> {
               KillShow.V foot = new KillShow.V(at.x, floor, at.z);
               line(vc, pose, foot, new KillShow.V(mid.x, mid.y + 0.3F, mid.z), 1.9F, argb(16761404, size * 0.35F));

               for (int i = 0; i < 3; i++) {
                  float qx = (t * 0.9F + i / 3.0F) % 1.0F;
                  ring(
                     vc,
                     pose,
                     new KillShow.V(at.x, floor + 0.05F + (mid.y - floor) * qx, at.z),
                     new KillShow.V(1.0F, 0.0F, 0.0F),
                     new KillShow.V(0.0F, 0.0F, 1.0F),
                     0.85F,
                     0.16F,
                     argb(16761404, size * 0.9F * (float)Math.sin(qx * Math.PI))
                  );
               }
            }
         );
         c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> face(vc, pose, mid, 1.5F, argb(16761404, size * (0.35F + 0.4F * shake))));
      } else {
         float q = clamp((t - 1.65F) / 0.85F);
         float left = 1.0F - q;
         float go = 1.0F - left * left * left;
         c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
            face(vc, pose, mid, 1.2F + 2.6F * go, argb(16761404, left * left));
            face(vc, pose, mid, 0.8F + go, argb(16773816, left * left * left));
         });
         c.submitCustomGeometry(
            m,
            Compat.glow(GroundFx.soft()),
            (pose, vc) -> {
               ring(
                  vc,
                  pose,
                  mid,
                  new KillShow.V(1.0F, 0.0F, 0.0F),
                  new KillShow.V(0.0F, 0.0F, 1.0F),
                  0.4F + 2.8F * go,
                  0.45F * left + 0.05F,
                  argb(16761404, left)
               );
               Random r = new Random(s.seed);

               for (int i = 0; i < 60; i++) {
                  KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 0.9F) + 0.2F, gauss(r, 1.0F)).norm();
                  float len = (1.2F + r.nextFloat() * 2.0F) * go;
                  float drop = 1.7F * q * q;
                  KillShow.V a = mid.add(d, len);
                  KillShow.V b = mid.add(d, len * 0.8F);
                  line(
                     vc,
                     pose,
                     new KillShow.V(a.x, a.y - drop, a.z),
                     new KillShow.V(b.x, b.y - drop * 0.75F, b.z),
                     0.09F,
                     argb(i % 3 == 0 ? 16773816 : 16761404, left)
                  );
               }
            }
         );
      }
   }

   private static float[] rocket(KillShow.Show s, int i) {
      Random r = new Random(s.seed + i * 101L);
      double a = (i + r.nextDouble() * 0.6) / 5.0 * Math.PI * 2.0;
      float far = i == 0 ? 0.0F : 1.5F + r.nextFloat() * 1.1F;
      return new float[]{0.42F + i * 0.2F, (float)Math.cos(a) * far, 3.6F + r.nextFloat() * 1.6F, (float)Math.sin(a) * far};
   }

   private static void rockets(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float t) {
      for (int i = 0; i < 5; i++) {
         float[] w = rocket(s, i);
         int rgb = ROCKETS[i];
         KillShow.V top = new KillShow.V(at.x + w[1], at.y + w[2], at.z + w[3]);
         float up = t - (w[0] - 0.42F);
         if (!(up < 0.0F)) {
            if (t < w[0]) {
               float f = ease(up / 0.42F);
               float g = ease(Math.max(0.0F, up / 0.42F - 0.3F));
               KillShow.V a = new KillShow.V(at.x + w[1] * f, at.y + 0.4F + (w[2] - 0.4F) * f, at.z + w[3] * f);
               KillShow.V b = new KillShow.V(at.x + w[1] * g, at.y + 0.4F + (w[2] - 0.4F) * g, at.z + w[3] * g);
               c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> line(vc, pose, a, b, 0.2F, argb(16761404, 0.9F)));
               c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> face(vc, pose, a, 0.28F, argb(16773816, 1.0F)));
            } else {
               float q = (t - w[0]) / 1.5F;
               if (!(q >= 1.0F)) {
                  float left = 1.0F - q;
                  float go = 1.0F - left * left * left * left;
                  float back = Math.max(0.0F, q - 0.07F);
                  float lb = 1.0F - back;
                  float goBack = 1.0F - lb * lb * lb * lb;
                  List<KillShow.V[]> sparks = new ArrayList<>();
                  Random r = new Random(s.seed + i * 31L);

                  for (int k = 0; k < 74; k++) {
                     KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)).norm();
                     float len = 1.5F + r.nextFloat() * 0.6F;
                     KillShow.V a = top.add(d, len * go);
                     KillShow.V b = top.add(d, len * goBack);
                     sparks.add(new KillShow.V[]{new KillShow.V(a.x, a.y - 1.5F * q * q, a.z), new KillShow.V(b.x, b.y - 1.5F * back * back, b.z)});
                  }

                  c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
                     for (int kx = 0; kx < sparks.size(); kx++) {
                        float flicker = q < 0.5F ? 1.0F : 0.55F + 0.45F * (float)Math.sin(t * 40.0F + kx * 2.4F);
                        line(vc, pose, sparks.get(kx)[0], sparks.get(kx)[1], 0.13F, argb(kx % 5 == 0 ? 16761404 : rgb, left * flicker));
                     }
                  });
                  c.order(1).submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
                     for (int kx = 0; kx < sparks.size(); kx += 2) {
                        face(vc, pose, sparks.get(kx)[0], 0.07F, argb(16049919, left));
                     }

                     float flash = clamp(1.0F - q / 0.18F);
                     if (flash > 0.0F) {
                        face(vc, pose, top, 1.1F + 1.2F * (1.0F - flash), argb(GroundFx.mix(rgb, 16777215, 0.5F), flash));
                     }
                  });
               }
            }
         }
      }
   }

   private static void supernova(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float t) {
      float boom = 0.75F;
      KillShow.V mid = new KillShow.V(at.x, at.y + s.height * 0.55F, at.z);
      RenderType soft = Compat.glow(GroundFx.soft());
      RenderType dot = Compat.glow(DOT);
      if (t < 0.75F) {
         float q = t / 0.75F;
         float pulse = 0.82F + 0.18F * (float)Math.sin(t * (40.0F + 50.0F * q));
         float size = (1.3F - 1.05F * q * q) * clamp(t / 0.12F);
         c.submitCustomGeometry(m, dot, (pose, vc) -> {
            face(vc, pose, mid, size * 2.8F, argb(9067775, 0.5F * pulse));
            face(vc, pose, mid, size * 1.4F, argb(5952255, 0.85F * pulse));
            face(vc, pose, mid, size * 0.6F, argb(14546943, pulse));
         });
         c.submitCustomGeometry(
            m,
            soft,
            (pose, vc) -> {
               Random r = new Random(s.seed);

               for (int i = 0; i < 44; i++) {
                  KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)).norm();
                  float speed = 0.3F + r.nextFloat() * 0.3F;
                  float f = (t + r.nextFloat() * speed) % speed / speed;
                  float far = (2.4F + r.nextFloat() * 1.6F) * (1.0F - f);
                  line(
                     vc,
                     pose,
                     mid.add(d, far + 0.15F),
                     mid.add(d, far + 0.6F + 0.5F * (1.0F - f)),
                     0.06F,
                     argb(i % 3 == 0 ? 14546943 : 5952255, f * clamp(t / 0.2F) * 0.9F)
                  );
               }
            }
         );
      } else {
         float q = clamp((t - 0.75F) / 1.6500001F);
         float left = 1.0F - q;
         float go = 1.0F - left * left * left * left;
         float flash = clamp(1.0F - (t - 0.75F) / 0.22F);
         c.submitCustomGeometry(m, dot, (pose, vc) -> {
            face(vc, pose, mid, 1.4F + 5.5F * go, argb(9067775, left * left * 0.7F));
            face(vc, pose, mid, 1.0F + 3.0F * go, argb(5952255, left * left * 0.9F));
            face(vc, pose, mid, 0.6F + 1.2F * go, argb(14546943, left * left * left));
            if (flash > 0.0F) {
               face(vc, pose, mid, 2.5F + 5.0F * (1.0F - flash), argb(16777215, flash));
            }

            Random r = new Random(s.seed + 9L);

            for (int i = 0; i < 60; i++) {
               KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)).norm();
               float tw = 0.5F + 0.5F * (float)Math.sin(t * 30.0F + i * 1.7F);
               face(vc, pose, mid.add(d, (1.5F + r.nextFloat() * 3.5F) * go), 0.09F, argb(i % 2 == 0 ? 14546943 : 5952255, left * tw));
            }
         });
         c.submitCustomGeometry(m, soft, (pose, vc) -> {
            float rad = 0.4F + 4.6F * go;
            float w = 0.6F * left + 0.1F;
            ring(vc, pose, mid, new KillShow.V(1.0F, 0.0F, 0.0F), new KillShow.V(0.0F, 0.0F, 1.0F), rad, w, argb(5952255, left));
            ring(vc, pose, mid, new KillShow.V(1.0F, 0.0F, 0.0F), new KillShow.V(0.0F, 0.5F, 0.866F), rad * 0.85F, w * 0.8F, argb(9067775, left));
            ring(vc, pose, mid, new KillShow.V(0.0F, 0.0F, 1.0F), new KillShow.V(0.866F, 0.5F, 0.0F), rad * 0.75F, w * 0.7F, argb(14546943, left * 0.9F));
            Random r = new Random(s.seed + 3L);

            for (int i = 0; i < 80; i++) {
               KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)).norm();
               float len = (2.2F + r.nextFloat() * 3.0F) * go;
               line(vc, pose, mid.add(d, len), mid.add(d, len * 0.55F), 0.1F, argb(i % 3 == 0 ? 14546943 : (i % 3 == 1 ? 5952255 : 9067775), left));
            }
         });
      }
   }

   private static void rift(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float t) {
      float close = 1.5F;
      KillShow.V mid = new KillShow.V(at.x, at.y + s.height * 0.55F, at.z);
      KillShow.V side = cross(mid, new KillShow.V(0.0F, 1.0F, 0.0F)).norm();
      KillShow.V up = cross(side, mid).norm();
      float open = t < 1.5F ? ease(clamp(t / 0.35F)) : clamp(1.0F - (t - 1.5F) / 0.16F);
      float tall = 0.85F + s.height * 0.35F;
      RenderType soft = Compat.glow(GroundFx.soft());
      RenderType dot = Compat.glow(DOT);
      if (open > 0.005F) {
         int n = 16;
         KillShow.V[] l = new KillShow.V[n + 1];
         KillShow.V[] rr = new KillShow.V[n + 1];
         KillShow.V[] mids = new KillShow.V[n + 1];
         Random r = new Random(s.seed);
         float[] kink = new float[n / 4 + 2];

         for (int k = 0; k < kink.length; k++) {
            kink[k] = gauss(r, 0.35F);
         }

         for (int k = 0; k <= n; k++) {
            float f = (float)k / n;
            float bulge = (float)Math.pow(Math.sin(f * Math.PI), 0.7);
            float width = open * 0.42F * bulge * (0.85F + 0.3F * (float)Math.sin(k * 1.9F + t * 6.0F)) + 0.01F;
            float kf = k / 4.0F;
            float kw = kf - (float)Math.floor(kf);
            float sm = kw * kw * (3.0F - 2.0F * kw);
            float shift = kink[(int)kf] + (kink[Math.min(kink.length - 1, (int)kf + 1)] - kink[(int)kf]) * sm;
            KillShow.V centre = mid.add(up, (f * 2.0F - 1.0F) * tall * (0.6F + 0.4F * open)).add(side, shift * bulge);
            mids[k] = centre;
            l[k] = centre.add(side, -width);
            rr[k] = centre.add(side, width);
         }

         c.submitCustomGeometry(m, dot, (pose, vc) -> face(vc, pose, mid, tall * 1.6F, argb(9067775, open * 0.45F)));
         c.order(1).submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> {
            for (int kx = 0; kx < n; kx++) {
               quad(vc, pose, l[kx], rr[kx], rr[kx + 1], l[kx + 1], -16515064);
            }
         });
         c.order(2).submitCustomGeometry(m, dot, (pose, vc) -> {
            Random qx = new Random(s.seed + 7L);

            for (int i = 0; i < 26; i++) {
               int kx = qx.nextInt(n);
               float fx = 0.2F + 0.6F * qx.nextFloat();
               float tw = 0.5F + 0.5F * (float)Math.sin(t * 9.0F + i);
               KillShow.V a = l[kx];
               KillShow.V b = rr[kx];
               KillShow.V p = new KillShow.V(a.x + (b.x - a.x) * fx, a.y + (b.y - a.y) * fx, a.z + (b.z - a.z) * fx).toCamera(0.02F);
               face(vc, pose, p, 0.06F + 0.05F * qx.nextFloat(), argb(i % 2 == 0 ? 5042400 : 16732120, open * tw));
            }
         });
         c.order(2).submitCustomGeometry(m, soft, (pose, vc) -> {
            for (int kx = 0; kx < n; kx++) {
               float flick = 0.8F + 0.2F * (float)Math.sin(t * 25.0F + kx);
               line(vc, pose, l[kx].toCamera(0.02F), l[kx + 1].toCamera(0.02F), 0.7F, argb(9067775, open * 0.35F));
               line(vc, pose, rr[kx].toCamera(0.02F), rr[kx + 1].toCamera(0.02F), 0.7F, argb(9067775, open * 0.35F));
               line(vc, pose, l[kx].toCamera(0.03F), l[kx + 1].toCamera(0.03F), 0.26F, argb(16732120, open * 0.8F * flick));
               line(vc, pose, rr[kx].toCamera(0.03F), rr[kx + 1].toCamera(0.03F), 0.26F, argb(5042400, open * 0.8F * flick));
               line(vc, pose, l[kx].toCamera(0.04F), l[kx + 1].toCamera(0.04F), 0.08F, argb(16049919, open));
               line(vc, pose, rr[kx].toCamera(0.04F), rr[kx + 1].toCamera(0.04F), 0.08F, argb(16049919, open));
            }

            Random qx = new Random(s.seed + 2L);

            for (int i = 0; i < 36 && t < 1.5F; i++) {
               KillShow.V d = new KillShow.V(gauss(qx, 1.0F), gauss(qx, 1.2F), gauss(qx, 1.0F)).norm();
               float speed = 0.4F + qx.nextFloat() * 0.3F;
               float fx = (t + qx.nextFloat() * speed) % speed / speed;
               float far = (1.4F + qx.nextFloat() * 2.2F) * (1.0F - fx * fx);
               KillShow.V target = mids[1 + qx.nextInt(n - 1)];
               line(vc, pose, target.add(d, far + 0.05F), target.add(d, far + 0.45F), 0.07F, argb(i % 2 == 0 ? 16732120 : 5042400, open * fx * 0.9F));
            }
         });
      }

      if (t > 1.46F) {
         float q = clamp((t - 1.5F + 0.04F) / 0.6399999F);
         float left = 1.0F - q;
         float go = 1.0F - left * left * left;
         c.submitCustomGeometry(m, dot, (pose, vc) -> {
            face(vc, pose, mid, 0.8F + 3.2F * go, argb(16732120, left * left * 0.8F));
            face(vc, pose, mid, 0.5F + 1.2F * go, argb(16049919, left * left * left));
         });
         c.submitCustomGeometry(m, soft, (pose, vc) -> {
            line(vc, pose, mid.add(up, -tall * (1.0F + 0.6F * go)), mid.add(up, tall * (1.0F + 0.6F * go)), 0.7F * left + 0.05F, argb(16732120, left * 0.7F));
            line(vc, pose, mid.add(up, -tall * (1.0F + 0.6F * go)), mid.add(up, tall * (1.0F + 0.6F * go)), 0.25F * left + 0.03F, argb(16049919, left));
            ring(vc, pose, mid, side, up, 0.3F + 2.8F * go, 0.35F * left + 0.05F, argb(5042400, left * 0.9F));
            Random rx = new Random(s.seed + 5L);

            for (int i = 0; i < 30; i++) {
               KillShow.V d = new KillShow.V(gauss(rx, 1.0F), gauss(rx, 1.0F), gauss(rx, 1.0F)).norm();
               float len = (1.5F + rx.nextFloat() * 2.5F) * go;
               line(vc, pose, mid.add(d, len), mid.add(d, len * 0.7F), 0.1F, argb(i % 2 == 0 ? 16732120 : 5042400, left));
            }
         });
      }
   }

   private static void meteor(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fall = 0.7F;
      KillShow.V hit = new KillShow.V(at.x, floor + 0.15F, at.z);
      KillShow.V across = cross(hit, new KillShow.V(0.0F, 1.0F, 0.0F)).norm();
      float sideways = new Random(s.seed).nextBoolean() ? 4.5F : -4.5F;
      KillShow.V from = new KillShow.V(hit.x + across.x * sideways, floor + 9.5F, hit.z + across.z * sideways);
      RenderType soft = Compat.glow(GroundFx.soft());
      RenderType dot = Compat.glow(DOT);
      if (t < 0.7F) {
         float g = t / 0.7F * (0.35F + 0.65F * t / 0.7F);
         KillShow.V p = lerp(from, hit, g);
         KillShow.V tail = lerp(from, hit, Math.max(0.0F, g - 0.3F));
         c.submitCustomGeometry(m, soft, (pose, vc) -> {
            line(vc, pose, p, tail, 1.0F, argb(16726554, 0.5F));
            line(vc, pose, p, lerp(from, hit, Math.max(0.0F, g - 0.18F)), 0.5F, argb(16742940, 0.85F));
            line(vc, pose, p, lerp(from, hit, Math.max(0.0F, g - 0.08F)), 0.2F, argb(16765514, 1.0F));
         });
         c.submitCustomGeometry(m, dot, (pose, vc) -> {
            face(vc, pose, p, 2.2F, argb(16726554, 0.5F));
            face(vc, pose, p, 1.4F, argb(16742940, 0.85F));
            face(vc, pose, p, 0.7F, argb(16765514, 1.0F));
            face(vc, pose, new KillShow.V(hit.x, hit.y + 0.3F, hit.z), 0.6F + 1.4F * g, argb(16742940, 0.4F * g));
            Random r = new Random(s.seed + 4L);

            for (int i = 0; i < 24; i++) {
               float back = r.nextFloat() * 0.3F;
               KillShow.V e = lerp(from, hit, Math.max(0.0F, g - back)).add(new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F), gauss(r, 1.0F)), 0.25F + back);
               face(vc, pose, e, 0.08F + 0.06F * r.nextFloat(), argb(i % 2 == 0 ? 16765514 : 16742940, 1.0F - back / 0.3F));
            }
         });
         c.order(1).submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> disc(vc, pose, p.toCamera(0.2F), 0.3F, -14019574));
      } else {
         float q = clamp((t - 0.7F) / 1.5999999F);
         float left = 1.0F - q;
         float go = 1.0F - left * left * left;
         float flash = clamp(1.0F - (t - 0.7F) / 0.2F);
         KillShow.V glow = new KillShow.V(hit.x, hit.y + 0.5F, hit.z);
         c.submitCustomGeometry(m, dot, (pose, vc) -> {
            face(vc, pose, glow, 2.5F + 6.0F * go, argb(16726554, left * left * 0.6F));
            face(vc, pose, glow, 1.6F + 4.0F * go, argb(16742940, left * left * 0.95F));
            face(vc, pose, glow, 1.0F + 1.8F * go, argb(16765514, left * left * left));
            if (flash > 0.0F) {
               face(vc, pose, glow, 4.0F + 6.0F * (1.0F - flash), argb(16774360, flash));
            }

            Random r = new Random(s.seed + 11L);
            float tq = t - 0.7F;

            for (int i = 0; i < 40; i++) {
               double a = r.nextDouble() * Math.PI * 2.0;
               KillShow.V p = ballistic(hit, a, 1.5F + r.nextFloat() * 3.0F, 4.0F + r.nextFloat() * 5.0F, 14.0F, tq);
               if (p.y > floor) {
                  face(vc, pose, p, 0.12F + 0.08F * r.nextFloat(), argb(i % 2 == 0 ? 16765514 : 16742940, left));
               }
            }
         });
         c.submitCustomGeometry(
            m,
            soft,
            (pose, vc) -> {
               ring(
                  vc,
                  pose,
                  new KillShow.V(hit.x, floor + 0.05F, hit.z),
                  new KillShow.V(1.0F, 0.0F, 0.0F),
                  new KillShow.V(0.0F, 0.0F, 1.0F),
                  0.4F + 4.4F * go,
                  0.8F * left + 0.1F,
                  argb(16742940, left)
               );
               ring(
                  vc,
                  pose,
                  new KillShow.V(hit.x, floor + 0.06F, hit.z),
                  new KillShow.V(1.0F, 0.0F, 0.0F),
                  new KillShow.V(0.0F, 0.0F, 1.0F),
                  0.3F + 3.6F * go,
                  0.25F * left + 0.05F,
                  argb(16765514, left)
               );
               line(vc, pose, hit, new KillShow.V(hit.x, hit.y + 4.2F * go, hit.z), 2.0F * left + 0.1F, argb(16742940, left * 0.5F));
               line(vc, pose, hit, new KillShow.V(hit.x, hit.y + 3.4F * go, hit.z), 0.7F * left + 0.05F, argb(16765514, left * 0.7F));
               Random r = new Random(s.seed + 8L);
               float tq = t - 0.7F;

               for (int i = 0; i < 56; i++) {
                  double a = r.nextDouble() * Math.PI * 2.0;
                  float out = 2.5F + r.nextFloat() * 4.0F;
                  float upv = 3.0F + r.nextFloat() * 6.0F;
                  float g = 14.0F;
                  KillShow.V p0 = ballistic(hit, a, out, upv, g, tq);
                  KillShow.V p1 = ballistic(hit, a, out, upv, g, Math.max(0.0F, tq - 0.06F));
                  if (!(p0.y < floor)) {
                     line(vc, pose, p0, p1, 0.13F, argb(i % 3 == 0 ? 16765514 : (i % 3 == 1 ? 16742940 : 16726554), left));
                  }
               }
            }
         );
      }
   }

   private static KillShow.V ballistic(KillShow.V from, double a, float out, float up, float g, float t) {
      return new KillShow.V(from.x + (float)Math.cos(a) * out * t, from.y + up * t - g * t * t / 2.0F, from.z + (float)Math.sin(a) * out * t);
   }

   private static KillShow.V lerp(KillShow.V a, KillShow.V b, float f) {
      return new KillShow.V(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f, a.z + (b.z - a.z) * f);
   }

   private static void twister(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float on = clamp(t / 0.25F) * clamp((2.5F - t) / 0.6F);
      float top = 5.4F * ease(clamp(t / 0.5F));
      float spread = 1.0F + 2.2F * Math.max(0.0F, t - 1.6F);
      RenderType soft = Compat.glow(GroundFx.soft());
      RenderType dot = Compat.glow(DOT);
      c.submitCustomGeometry(
         m,
         soft,
         (pose, vc) -> {
            Random r = new Random(s.seed);

            for (int i = 0; i < 80; i++) {
               float speed = 0.9F + r.nextFloat() * 0.6F;
               float shift = r.nextFloat();
               double a0 = r.nextDouble() * Math.PI * 2.0;
               int color = i % 3 == 0 ? 16049919 : (i % 3 == 1 ? 5042400 : 9067775);
               float f = (t * speed + shift) % 1.0F;
               float w = 0.06F + 0.06F * r.nextFloat();
               KillShow.V prev = null;

               for (int k = 0; k < 6; k++) {
                  float fk = Math.max(0.0F, f - k * 0.012F);
                  float y = fk * top;
                  float rad = (0.28F + 1.7F * (float)Math.pow(fk, 1.3F)) * spread;
                  double a = a0 + t * 7.5F + fk * 5.0F - k * 0.16F;
                  float sway = 0.35F * (float)Math.sin(y * 1.1F + t * 3.0F);
                  KillShow.V p = new KillShow.V(at.x + sway + (float)Math.cos(a) * rad, floor + 0.1F + y, at.z + (float)Math.sin(a) * rad);
                  if (prev != null) {
                     line(vc, pose, prev, p, w, argb(color, on * (float)Math.sin(f * Math.PI) * (1.0F - k / 7.0F)));
                  }

                  prev = p;
               }
            }

            ring(
               vc,
               pose,
               new KillShow.V(at.x, floor + 0.05F, at.z),
               new KillShow.V(1.0F, 0.0F, 0.0F),
               new KillShow.V(0.0F, 0.0F, 1.0F),
               1.1F * spread,
               0.6F,
               argb(5042400, on * 0.4F)
            );
         }
      );
      c.submitCustomGeometry(
         m,
         dot,
         (pose, vc) -> {
            Random r = new Random(s.seed + 6L);

            for (int i = 0; i < 30; i++) {
               float f = (t * (0.5F + r.nextFloat() * 0.4F) + r.nextFloat()) % 1.0F;
               float y = f * top * 0.9F;
               double a = r.nextDouble() * 6.28 + t * 6.0F;
               float rad = (0.3F + 1.3F * f) * spread;
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x + (float)Math.cos(a) * rad, floor + 0.2F + y, at.z + (float)Math.sin(a) * rad),
                  0.1F,
                  argb(i % 2 == 0 ? 16049919 : 5042400, on * (float)Math.sin(f * Math.PI))
               );
            }

            face(vc, pose, new KillShow.V(at.x, floor + top * 0.5F, at.z), 2.6F, argb(9067775, on * 0.3F));
         }
      );
   }

   private static void beam(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float grow = ease(clamp(t / 0.25F));
      float on = clamp((2.1F - t) / 0.7F);
      float top = floor + 14.0F;
      float bottom = top - (top - floor) * grow;
      float pulse = 0.85F + 0.15F * (float)Math.sin(t * 22.0F);
      float land = ease(clamp((t - 0.25F) / 0.55F));
      KillShow.V a = new KillShow.V(at.x, top, at.z);
      KillShow.V b = new KillShow.V(at.x, bottom, at.z);
      c.submitCustomGeometry(
         m,
         Compat.glow(GroundFx.soft()),
         (pose, vc) -> {
            line(vc, pose, a, b, 1.7F * on + 0.2F, argb(16773816, 0.35F * on));
            line(vc, pose, a, b, 0.75F, argb(16774872, 0.75F * on * pulse));
            line(vc, pose, a, b, 0.22F, argb(16777215, on));
            if (!(grow < 1.0F)) {
               for (int i = 0; i < 5; i++) {
                  float f = (t * 0.7F + i / 5.0F) % 1.0F;
                  ring(
                     vc,
                     pose,
                     new KillShow.V(at.x, floor + 0.1F + f * 4.5F, at.z),
                     EX,
                     EZ,
                     1.1F - 0.6F * f,
                     0.12F,
                     argb(i % 2 == 0 ? 16773816 : 16774872, on * (1.0F - f) * 0.9F)
                  );
               }

               ring(
                  vc,
                  pose,
                  new KillShow.V(at.x, floor + 0.04F, at.z),
                  EX,
                  EZ,
                  0.6F + 1.9F * land,
                  0.5F * (1.0F - land) + 0.1F,
                  argb(16773816, on * (1.0F - land))
               );
            }
         }
      );
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            if (grow >= 1.0F) {
               face(vc, pose, new KillShow.V(at.x, floor + 0.3F, at.z), 1.9F, argb(16773816, 0.5F * on));
            }

            float flash = clamp(1.0F - (t - 0.25F) / 0.3F);
            if (t > 0.25F && flash > 0.0F) {
               face(vc, pose, new KillShow.V(at.x, at.y + s.height * 0.5F, at.z), 2.2F, argb(16777215, flash * 0.9F));
            }

            Random r = new Random(s.seed);

            for (int i = 0; i < 36; i++) {
               float f = (t * (0.4F + r.nextFloat() * 0.4F) + r.nextFloat()) % 1.0F;
               double ang = r.nextDouble() * 6.28;
               float rad = 0.2F + r.nextFloat() * 0.7F;
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x + (float)Math.cos(ang) * rad, floor + 0.2F + f * 5.0F, at.z + (float)Math.sin(ang) * rad),
                  0.07F,
                  argb(i % 2 == 0 ? 16777215 : 16773816, on * grow * (float)Math.sin(f * Math.PI))
               );
            }
         }
      );
   }

   private static void iceCrystal(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float burst = 0.95F;
      int n = 9;
      Random r = new Random(s.seed);
      KillShow.V[] base = new KillShow.V[n];
      KillShow.V[] tip = new KillShow.V[n];
      float[] w = new float[n];

      for (int i = 0; i < n; i++) {
         double a = (Math.PI * 2) * i / n + gauss(r, 0.3F);
         float out = 0.75F + r.nextFloat() * 0.25F;
         float in = 0.15F + r.nextFloat() * 0.15F;
         float h = s.height * (1.0F + r.nextFloat() * 0.35F);
         base[i] = new KillShow.V(at.x + (float)Math.cos(a) * out, floor, at.z + (float)Math.sin(a) * out);
         tip[i] = new KillShow.V(at.x + (float)Math.cos(a + 0.3) * in, floor + h, at.z + (float)Math.sin(a + 0.3) * in);
         w[i] = 0.09F + r.nextFloat() * 0.06F;
      }

      if (t < 0.95F) {
         float g = ease(clamp(t / 0.7F));
         float shine = 0.75F + 0.25F * (float)Math.sin(t * 18.0F);
         c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
            for (int i = 0; i < n; i++) {
               float gi = clamp(g * 1.3F - i * 0.03F);
               KillShow.V end = base[i].add(new KillShow.V(tip[i].x - base[i].x, tip[i].y - base[i].y, tip[i].z - base[i].z), gi);
               line(vc, pose, base[i], end, w[i] * 2.2F, argb(10478847, 0.3F));
               line(vc, pose, base[i], end, w[i], argb(14546943, 0.9F * shine));
               line(vc, pose, base[i], end, w[i] * 0.3F, argb(16777215, 0.9F));
            }

            ring(vc, pose, new KillShow.V(at.x, floor + 0.04F, at.z), EX, EZ, 1.0F + 0.2F * g, 0.7F, argb(10478847, 0.5F * g));
         });
         c.submitCustomGeometry(
            m, Compat.glow(DOT), (pose, vc) -> face(vc, pose, new KillShow.V(at.x, floor + s.height * 0.5F, at.z), 1.6F * g, argb(10478847, 0.35F * g))
         );
      } else {
         float go = t - 0.95F;
         float fade = clamp((2.3F - t) / 0.6F);
         float flash = clamp(1.0F - go / 0.25F);
         c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
            Random q = new Random(s.seed + 5L);

            for (int i = 0; i < 70; i++) {
               int k = q.nextInt(n);
               float along = q.nextFloat();
               KillShow.V start = base[k].add(new KillShow.V(tip[k].x - base[k].x, tip[k].y - base[k].y, tip[k].z - base[k].z), along);
               KillShow.V dir = new KillShow.V(start.x - at.x + gauss(q, 0.6F), 0.0F, start.z - at.z + gauss(q, 0.6F)).norm();
               float speed = 2.5F + q.nextFloat() * 3.0F;
               float vy = 1.5F + q.nextFloat() * 3.0F;
               float y = Math.max(floor + 0.03F, start.y + vy * go - 9.0F * go * go);
               KillShow.V p = new KillShow.V(start.x + dir.x * speed * go, y, start.z + dir.z * speed * go);
               KillShow.V d = new KillShow.V(gauss(q, 1.0F), gauss(q, 1.0F), gauss(q, 1.0F)).norm();
               float len = 0.12F + q.nextFloat() * 0.18F;
               line(vc, pose, p.add(d, -len), p.add(d, len), 0.07F, argb(q.nextBoolean() ? 14546943 : 10478847, fade));
            }

            float g = ease(clamp(go / 0.5F));
            ring(vc, pose, new KillShow.V(at.x, floor + 0.04F, at.z), EX, EZ, 1.2F + 2.3F * g, 0.5F * (1.0F - g) + 0.1F, argb(14546943, fade * (1.0F - g)));
         });
         if (flash > 0.0F) {
            c.submitCustomGeometry(
               m,
               Compat.glow(DOT),
               (pose, vc) -> face(vc, pose, new KillShow.V(at.x, floor + s.height * 0.55F, at.z), 2.0F + 1.5F * (1.0F - flash), argb(16777215, flash))
            );
         }
      }
   }

   private static void pixels(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.2F - t) / 0.8F);
      float scan = clamp(t / 0.35F);
      int n = 150;
      Random r = new Random(s.seed);
      c.submitCustomGeometry(
         m,
         Compat.translucent(DeathGhost.white()),
         (pose, vc) -> {
            Random q = new Random(s.seed);

            for (int i = 0; i < n; i++) {
               float h = q.nextFloat();
               float ox = (q.nextFloat() * 2.0F - 1.0F) * 0.3F;
               float oz = (q.nextFloat() * 2.0F - 1.0F) * 0.22F;
               float delay = h * 0.3F;
               float go = Math.max(0.0F, t - delay);
               float vy = 0.6F + q.nextFloat() * 0.9F;
               float size = 0.05F + q.nextFloat() * 0.05F;
               float sway = 0.25F * (float)Math.sin(go * 3.0F + i);
               KillShow.V p = new KillShow.V(
                  at.x + ox * (1.0F + go * 1.5F) + sway, at.y + h * s.height + vy * go * go * 0.9F + vy * go * 0.4F, at.z + oz * (1.0F + go * 1.5F)
               );
               float blink = (i * 7 + (int)(t * 12.0F)) % 9 == 0 ? 0.35F : 1.0F;
               int col = PIXELS[q.nextInt(PIXELS.length)];
               if (!(t < delay)) {
                  square(vc, pose, p, size, argb(col, fade * blink));
                  pixelsForTest++;
               }
            }
         }
      );
      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         if (scan < 1.0F) {
            ring(vc, pose, new KillShow.V(at.x, at.y + scan * s.height, at.z), EX, EZ, 0.5F, 0.12F, argb(5952255, 1.0F - scan * 0.5F));
         }

         ring(vc, pose, new KillShow.V(at.x, floor + 0.04F, at.z), EX, EZ, 0.6F + 0.6F * scan, 0.25F, argb(10628095, fade * 0.6F));
      });
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            for (int i = 0; i < 40; i++) {
               float f = (t * (0.5F + r.nextFloat() * 0.5F) + r.nextFloat()) % 1.0F;
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x + gauss(r, 0.8F), at.y + s.height * (0.3F + f * 1.6F), at.z + gauss(r, 0.8F)),
                  0.08F,
                  argb(PIXELS[i % PIXELS.length], fade * (float)Math.sin(f * Math.PI))
               );
            }
         }
      );
   }

   private static void square(VertexConsumer vc, Pose pose, KillShow.V mid, float r, int color) {
      KillShow.V side = cross(mid, UP).norm();
      KillShow.V up = cross(side, mid).norm();
      quad(vc, pose, mid.add(side, -r).add(up, -r), mid.add(side, r).add(up, -r), mid.add(side, r).add(up, r), mid.add(side, -r).add(up, r), color);
   }

   private static void phoenix(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.7F - t) / 0.6F);
      float born = ease(clamp((t - 0.25F) / 0.3F));
      Random seed = new Random(s.seed);
      float drift = 0.6F + seed.nextFloat() * 0.6F;
      float dir = (float)(seed.nextDouble() * Math.PI * 2.0);
      Function<Float, KillShow.V> at2 = time -> {
         float q = clamp((time - 0.3F) / 2.3F);
         float k = q * q * (3.0F - 2.0F * q);
         return new KillShow.V(at.x + (float)Math.cos(dir) * drift * k, at.y + s.height * 0.75F + 4.2F * k, at.z + (float)Math.sin(dir) * drift * k);
      };
      KillShow.V body = at2.apply(t);
      float flap = (float)Math.sin(t * 10.0F);
      float size = 0.6F + 0.9F * born;
      c.submitCustomGeometry(
         m,
         Compat.glow(GroundFx.soft()),
         (pose, vc) -> {
            float g = ease(clamp(t / 0.5F));
            ring(vc, pose, new KillShow.V(at.x, floor + 0.04F, at.z), EX, EZ, 0.5F + 1.6F * g, 0.45F, argb(16742940, fade * (1.0F - g * 0.7F)));
            if (!(born <= 0.0F)) {
               for (int side = -1; side <= 1; side += 2) {
                  for (int j = 0; j < 7; j++) {
                     float reach = (0.35F + j * 0.17F) * size;
                     float lift = flap * (0.08F + j * 0.06F) * size + j * 0.03F * size;
                     KillShow.V tipp = new KillShow.V(body.x + side * reach, body.y + lift, body.z - j * 0.05F * size);
                     KillShow.V root = new KillShow.V(body.x + side * 0.08F * size, body.y + 0.02F, body.z);
                     int col = j < 2 ? 16765514 : (j < 5 ? 16742940 : 16726554);
                     line(vc, pose, root, tipp, 0.16F * size, argb(col, fade * born));
                     line(vc, pose, root, tipp, 0.45F * size, argb(16742940, fade * born * 0.25F));
                  }
               }

               line(
                  vc,
                  pose,
                  new KillShow.V(body.x, body.y - 0.35F * size, body.z),
                  new KillShow.V(body.x, body.y + 0.35F * size, body.z),
                  0.26F * size,
                  argb(16765514, fade * born)
               );

               for (int j = 0; j < 5; j++) {
                  float sway = (float)Math.sin(t * 6.0F + j) * 0.12F;
                  line(
                     vc,
                     pose,
                     new KillShow.V(body.x, body.y - 0.3F * size, body.z),
                     new KillShow.V(body.x + (j - 2) * 0.14F * size + sway, body.y - (0.9F + 0.15F * (2 - Math.abs(j - 2))) * size, body.z + 0.1F),
                     0.1F * size,
                     argb(j % 2 == 0 ? 16742940 : 16726554, fade * born * 0.9F)
                  );
               }
            }
         }
      );
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            if (born > 0.0F) {
               face(vc, pose, body, 1.6F * size, argb(16742940, 0.45F * fade * born));
               face(vc, pose, new KillShow.V(body.x, body.y + 0.45F * size, body.z), 0.2F * size, argb(16777215, fade * born));
            }

            for (int k = 1; k < 26; k++) {
               float back = t - k * 0.045F;
               if (back < 0.3F) {
                  break;
               }

               KillShow.V p = at2.apply(back);
               face(
                  vc,
                  pose,
                  new KillShow.V(p.x + gauss(seed, 0.15F), p.y - 0.3F, p.z + gauss(seed, 0.15F)),
                  0.3F * (1.0F - k / 26.0F) + 0.05F,
                  argb(k < 8 ? 16765514 : 16742940, fade * (1.0F - k / 26.0F))
               );
            }

            Random r = new Random(s.seed + 2L);

            for (int i = 0; i < 30; i++) {
               float f = (t * (0.6F + r.nextFloat() * 0.6F) + r.nextFloat()) % 1.0F;
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x + gauss(r, 1.2F), floor + 0.1F + f * 2.2F, at.z + gauss(r, 1.2F)),
                  0.08F,
                  argb(i % 2 == 0 ? 16765514 : 16726554, fade * (float)Math.sin(f * Math.PI))
               );
            }
         }
      );
   }

   private static void swords(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.8F - t) / 0.6F);
      float glowAll = clamp((t - 1.65F) / 0.15F) * clamp(1.0F - (t - 1.8F) / 0.6F);
      int n = 8;
      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         Random r = new Random(s.seed);

         for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2) * i / n + gauss(r, 0.15F);
            float land = 0.38F + i * 0.09F;
            float fall = clamp((t - (land - 0.3F)) / 0.3F);
            if (!(fall <= 0.0F)) {
               float drop = 9.0F * (1.0F - fall) * (1.0F - fall);
               float rad = 1.35F + r.nextFloat() * 0.2F;
               float lean = 0.18F;
               KillShow.V tip = new KillShow.V(at.x + (float)Math.cos(a) * rad, floor - 0.25F + drop, at.z + (float)Math.sin(a) * rad);
               KillShow.V up = new KillShow.V(-((float)Math.cos(a)) * lean, 1.0F, -((float)Math.sin(a)) * lean).norm();
               KillShow.V across = new KillShow.V(-((float)Math.sin(a)), 0.0F, (float)Math.cos(a));
               KillShow.V guard = tip.add(up, 1.25F);
               KillShow.V grip = guard.add(up, 0.32F);
               float bright = 0.75F + 0.25F * glowAll;
               line(vc, pose, tip, guard, 0.42F, argb(5952255, fade * 0.3F * bright));
               line(vc, pose, tip, guard, 0.14F, argb(14546943, fade * bright));
               line(vc, pose, tip.add(up, 0.05F), guard, 0.04F, argb(16777215, fade));
               line(vc, pose, guard.add(across, -0.24F), guard.add(across, 0.24F), 0.09F, argb(16761404, fade));
               line(vc, pose, guard, grip, 0.08F, argb(9067775, fade));
               float hit = t - land;
               if (hit > 0.0F && hit < 0.4F) {
                  float g = hit / 0.4F;
                  ring(vc, pose, new KillShow.V(tip.x, floor + 0.05F, tip.z), EX, EZ, 0.15F + 0.6F * g, 0.12F, argb(14546943, fade * (1.0F - g)));
               }
            }
         }

         if (glowAll > 0.0F) {
            ring(vc, pose, new KillShow.V(at.x, floor + 0.05F, at.z), EX, EZ, 1.45F, 0.35F, argb(5952255, fade * glowAll));
         }
      });
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            Random r = new Random(s.seed);

            for (int i = 0; i < n; i++) {
               double a = (Math.PI * 2) * i / n + gauss(r, 0.15F);
               float land = 0.38F + i * 0.09F;
               float rad = 1.35F + r.nextFloat() * 0.2F;
               if (t > land) {
                  face(
                     vc,
                     pose,
                     new KillShow.V(at.x + (float)Math.cos(a) * rad, floor + 0.15F, at.z + (float)Math.sin(a) * rad),
                     0.5F,
                     argb(5952255, fade * (0.35F + 0.4F * glowAll))
                  );
               }
            }

            if (glowAll > 0.0F) {
               face(vc, pose, new KillShow.V(at.x, floor + s.height * 0.6F, at.z), 2.6F, argb(14546943, glowAll * 0.6F * fade));
            }
         }
      );
   }

   private static String graveName(String raw) {
      StringBuilder b = new StringBuilder();

      for (char ch : (raw == null ? "" : raw).toUpperCase(Locale.ROOT).toCharArray()) {
         if (FONT.containsKey(ch) && b.length() < 16) {
            b.append(ch);
         }
      }

      return b.length() == 0 ? "?" : b.toString();
   }

   private static int textCols(String text) {
      int n = 0;

      for (char ch : text.toCharArray()) {
         String[] g = FONT.get(ch);
         if (g != null) {
            n += g[0].length() + 1;
         }
      }

      return Math.max(1, n - 1);
   }

   private static void pixelText(VertexConsumer vc, Pose pose, String text, KillShow.V mid, KillShow.V ex, float px, int color) {
      KillShow.V o = mid.add(ex, -textCols(text) * px / 2.0F);
      int col = 0;

      for (char ch : text.toCharArray()) {
         String[] g = FONT.get(ch);
         if (g != null) {
            for (int ry = 0; ry < g.length; ry++) {
               for (int rx = 0; rx < g[ry].length(); rx++) {
                  if (g[ry].charAt(rx) == '#') {
                     KillShow.V a = o.add(ex, (col + rx) * px).add(UP, -ry * px);
                     quad(vc, pose, a, a.add(ex, px), a.add(ex, px).add(UP, -px), a.add(UP, -px), color);
                  }
               }
            }

            col += g[0].length() + 1;
         }
      }
   }

   private static void block(VertexConsumer vc, Pose pose, KillShow.V base, KillShow.V ex, KillShow.V ez, float w, float h, float d, int rgb, float alpha) {
      KillShow.V[] p = new KillShow.V[8];

      for (int i = 0; i < 8; i++) {
         p[i] = base.add(ex, (i & 1) == 0 ? -w / 2.0F : w / 2.0F).add(UP, (i & 2) == 0 ? 0.0F : h).add(ez, (i & 4) == 0 ? -d / 2.0F : d / 2.0F);
      }

      int[][] f = new int[][]{{4, 5, 7, 6}, {0, 2, 3, 1}, {0, 4, 6, 2}, {1, 3, 7, 5}, {2, 6, 7, 3}};
      float[] shade = new float[]{1.0F, 0.6F, 0.75F, 0.75F, 0.9F};

      for (int i = 0; i < f.length; i++) {
         quad(vc, pose, p[f[i][0]], p[f[i][1]], p[f[i][2]], p[f[i][3]], argb(GroundFx.mix(rgb, 0, 1.0F - shade[i]), alpha));
      }
   }

   private static void grave(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float rise = ease(clamp(t / 0.5F));
      float sink = clamp((t - 2.6F) / 0.6F);
      float up = rise - sink * sink;
      KillShow.V toCam = new KillShow.V(-at.x, 0.0F, -at.z).norm();
      KillShow.V ex = cross(UP, toCam).norm();
      KillShow.V base = new KillShow.V(at.x, floor - 1.45F * (1.0F - up), at.z);
      String name = graveName(s.name());
      c.submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> {
         block(vc, pose, base, ex, toCam, 0.9F, 1.1F, 0.22F, 13817565, 1.0F);
         block(vc, pose, base.add(UP, 1.1F), ex, toCam, 0.7F, 0.14F, 0.22F, 13817565, 1.0F);
         block(vc, pose, base.add(UP, 1.24F), ex, toCam, 0.42F, 0.08F, 0.22F, 13817565, 1.0F);
         block(vc, pose, base.add(toCam, 0.05F), ex, toCam, 1.1F, 0.12F, 0.36F, GroundFx.mix(13817565, 0, 0.2F), 1.0F);
         KillShow.V front = base.add(toCam, 0.115F);
         pixelText(vc, pose, "R.I.P.", front.add(UP, 1.0F), ex, 0.045F, argb(1052948, 1.0F));
         pixelText(vc, pose, name, front.add(UP, 0.6F), ex, Math.min(0.04F, 0.78F / textCols(name)), argb(1052948, 1.0F));
      });
      float dust = clamp(1.0F - t / 0.7F);
      if (dust > 0.0F) {
         c.submitCustomGeometry(
            m,
            Compat.translucent(DOT),
            (pose, vc) -> {
               Random r = new Random(s.seed);

               for (int i = 0; i < 18; i++) {
                  double a = r.nextDouble() * 6.28;
                  float rad = 0.5F + 0.8F * (1.0F - dust) + r.nextFloat() * 0.3F;
                  face(
                     vc,
                     pose,
                     new KillShow.V(at.x + (float)Math.cos(a) * rad, floor + 0.15F + (1.0F - dust) * 0.4F, at.z + (float)Math.sin(a) * rad),
                     0.22F,
                     argb(8022616, dust * 0.6F)
                  );
               }
            }
         );
      }
   }

   private static void storm(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float on = clamp(t / 0.3F) * clamp((2.8F - t) / 0.5F);
      KillShow.V cloud = new KillShow.V(at.x, at.y + s.height + 1.5F, at.z);
      c.submitCustomGeometry(m, Compat.translucent(DOT), (pose, vc) -> {
         Random r = new Random(s.seed);

         for (int i = 0; i < 34; i++) {
            KillShow.V p = new KillShow.V(cloud.x + gauss(r, 2.6F), cloud.y + gauss(r, 0.35F) + (i % 4 == 0 ? 0.25F : 0.0F), cloud.z + gauss(r, 2.6F));
            float breathe = 1.0F + 0.06F * (float)Math.sin(t * 3.0F + i);
            face(vc, pose, p, (0.55F + r.nextFloat() * 0.35F) * breathe, argb(i % 3 == 0 ? 3949134 : 6186354, on * 0.55F));
         }
      });
      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         Random r = new Random(s.seed + 1L);

         for (int i = 0; i < 70; i++) {
            float x = cloud.x + gauss(r, 2.0F);
            float z = cloud.z + gauss(r, 2.0F);
            float speed = 7.0F + r.nextFloat() * 3.0F;
            float span = cloud.y - 0.4F - floor;
            float f = (t * speed / span + r.nextFloat()) % 1.0F;
            float y = cloud.y - 0.4F - f * span;
            line(vc, pose, new KillShow.V(x, y, z), new KillShow.V(x, y - 0.35F, z), 0.025F, argb(10470655, on * 0.6F));
         }

         float[] when = new float[]{0.5F, 1.2F, 1.9F};

         for (int k = 0; k < when.length; k++) {
            float d = t - when[k];
            if (!(d < 0.0F) && !(d > 0.32F)) {
               Random br = new Random(s.seed + 10L + k);
               KillShow.V hit = k == 0 ? new KillShow.V(at.x, floor, at.z) : new KillShow.V(at.x + gauss(br, 2.0F), floor, at.z + gauss(br, 2.0F));
               List<KillShow.V[]> seg = new ArrayList<>();
               path(br, new KillShow.V(hit.x + gauss(br, 0.6F), cloud.y - 0.3F, hit.z + gauss(br, 0.6F)), hit, 10, 0.5F, 1.0F, seg);
               float a = d < 0.1F ? 1.0F : 1.0F - (d - 0.1F) / 0.22F;
               chain(vc, pose, seg, 0.45F, argb(10466559, a * 0.6F));
               chain(vc, pose, seg, 0.12F, argb(16777215, a));
            }
         }
      });
      c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
         float[] when = new float[]{0.5F, 1.2F, 1.9F};

         for (float w : when) {
            float d = t - w;
            if (d >= 0.0F && d < 0.35F) {
               face(vc, pose, cloud, 3.2F, argb(13161727, (1.0F - d / 0.35F) * 0.7F));
            }
         }
      });
   }

   private static void flowers(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.8F - t) / 0.6F);
      int n = 16;
      c.submitCustomGeometry(
         m,
         Compat.translucent(DeathGhost.white()),
         (pose, vc) -> {
            Random r = new Random(s.seed);

            for (int i = 0; i < n; i++) {
               double a = (Math.PI * 2) * i / n + gauss(r, 0.2F);
               float rad = 1.0F + r.nextFloat() * 0.5F;
               float h = 0.5F + r.nextFloat() * 0.35F;
               float g = ease(clamp((t - i * 0.04F) / 0.45F)) * fade;
               KillShow.V root = new KillShow.V(at.x + (float)Math.cos(a) * rad, floor, at.z + (float)Math.sin(a) * rad);
               line(vc, pose, root, root.add(UP, h * g), 0.05F, argb(5620835, 1.0F));
               line(
                  vc,
                  pose,
                  root.add(UP, h * 0.4F * g),
                  root.add(UP, h * 0.4F * g).add(new KillShow.V((float)Math.cos(a), 0.6F, (float)Math.sin(a)).norm(), 0.12F * g),
                  0.05F,
                  argb(5226332, 1.0F)
               );
            }
         }
      );
      c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
         Random r = new Random(s.seed);

         for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2) * i / n + gauss(r, 0.2F);
            float rad = 1.0F + r.nextFloat() * 0.5F;
            float h = 0.5F + r.nextFloat() * 0.35F;
            float g = ease(clamp((t - i * 0.04F) / 0.45F)) * fade;
            float open = ease(clamp((t - 0.35F - i * 0.04F) / 0.4F)) * fade;
            KillShow.V head = new KillShow.V(at.x + (float)Math.cos(a) * rad, floor + h * g, at.z + (float)Math.sin(a) * rad);
            KillShow.V side = cross(head, UP).norm();
            KillShow.V up = cross(side, head).norm();
            int col = PETALS[i % PETALS.length];

            for (int k = 0; k < 5; k++) {
               double q = (Math.PI * 2) * k / 5.0 + t * 0.5F;
               face(vc, pose, on(head, side, up, q, 0.12F * open), 0.11F * (0.4F + 0.6F * open), argb(col, fade));
            }

            face(vc, pose, head, 0.07F * (0.3F + open), argb(16769354, fade));
         }
      });
   }

   private static void lavaCrack(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float grow = ease(clamp(t / 0.6F));
      float fade = clamp((2.6F - t) / 0.7F);
      float pulse = 0.8F + 0.2F * (float)Math.sin(t * 9.0F);
      float y = floor + 0.035F;
      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         Random r = new Random(s.seed);

         for (int b = 0; b < 8; b++) {
            double a = (Math.PI * 2) * b / 8.0 + gauss(r, 0.3F);
            KillShow.V p = new KillShow.V(at.x, y, at.z);
            int steps = 7;

            for (int k = 0; k < steps; k++) {
               a += gauss(r, 0.7F);
               float len = 0.28F + r.nextFloat() * 0.12F;
               float shown = clamp(grow * steps - k);
               KillShow.V q = new KillShow.V(p.x + (float)Math.cos(a) * len * shown, y, p.z + (float)Math.sin(a) * len * shown);
               KillShow.V sideV = new KillShow.V(-((float)Math.sin(a)), 0.0F, (float)Math.cos(a));
               float w = 0.16F * (1.0F - (float)k / steps) + 0.03F;
               if (shown > 0.0F) {
                  strip(vc, pose, p, sideV, q, sideV, w * 3.0F, argb(16734746, fade * 0.5F * pulse));
                  strip(vc, pose, p, sideV, q, sideV, w, argb(16769162, fade * pulse));
               }

               if (shown < 1.0F) {
                  break;
               }

               p = q;
            }
         }
      });
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            face(vc, pose, new KillShow.V(at.x, y + 0.1F, at.z), 1.2F * grow, argb(16734746, fade * 0.7F * pulse));
            Random r = new Random(s.seed + 4L);

            for (int i = 0; i < 40; i++) {
               float f = (t * (0.6F + r.nextFloat() * 0.6F) + r.nextFloat()) % 1.0F;
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x + gauss(r, 1.4F) * grow, y + f * 2.4F, at.z + gauss(r, 1.4F) * grow),
                  0.06F,
                  argb(i % 2 == 0 ? 16769162 : 16734746, fade * (float)Math.sin(f * Math.PI))
               );
            }
         }
      );
   }

   private static float[] heartAt(double q) {
      double sq = Math.sin(q);
      return new float[]{(float)(16.0 * sq * sq * sq), (float)(13.0 * Math.cos(q) - 5.0 * Math.cos(2.0 * q) - 2.0 * Math.cos(3.0 * q) - Math.cos(4.0 * q))};
   }

   private static void heart(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float crack = 0.75F;
      float fade = clamp((2.4F - t) / 0.6F);
      float born = ease(clamp(t / 0.25F));
      float beat = 1.0F + 0.12F * (float)Math.max(0.0, Math.sin(Math.min(t, 0.75F) * Math.PI * 2.0 / 0.37F));
      float unit = 0.032F * born * beat;
      KillShow.V mid = new KillShow.V(at.x, at.y + s.height + 0.55F, at.z);
      KillShow.V side = cross(mid, UP).norm();
      KillShow.V up = UP;
      float go = Math.max(0.0F, t - 0.75F);

      for (int half = 0; half < 2; half++) {
         int sgn = half == 0 ? 1 : -1;
         List<float[]> pts = new ArrayList<>();

         for (int k = 0; k <= 24; k++) {
            float[] p = heartAt(Math.PI * k / 24.0);
            pts.add(new float[]{p[0] * sgn, p[1]});
         }

         for (int k = 1; k < 6; k++) {
            pts.add(new float[]{(k % 2 == 0 ? 1.4F : -1.4F) * (t > 0.75F ? 1.0F : 0.2F), -17.0F + 22 * k / 6.0F});
         }

         float cx = 6.0F * sgn;
         float cy = -4.0F;
         float rot = sgn * 0.6F * go * go;
         float dx = sgn * 0.6F * ease(clamp(go / 0.6F));
         float dy = -0.9F * go * go;
         KillShow.V center = mid.add(side, cx * unit + dx).add(up, cy * unit + dy);
         List<KillShow.V> world = new ArrayList<>();

         for (float[] p : pts) {
            float px = p[0] - cx;
            float py = p[1] - cy;
            float cos = (float)Math.cos(rot);
            float sin = (float)Math.sin(rot);
            world.add(center.add(side, (px * cos - py * sin) * unit).add(up, (px * sin + py * cos) * unit));
         }

         c.submitCustomGeometry(m, Compat.translucent(DeathGhost.white()), (pose, vc) -> {
            for (int k = 0; k < world.size(); k++) {
               KillShow.V a = world.get(k);
               KillShow.V b = world.get((k + 1) % world.size());
               quad(vc, pose, center, a, b, b, argb(16724821, fade * 0.92F));
            }
         });
         c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
            for (int k = 0; k < world.size(); k++) {
               line(vc, pose, world.get(k), world.get((k + 1) % world.size()), 0.06F, argb(16751280, fade));
            }
         });
      }

      c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
         face(vc, pose, mid.add(up, -5.0F * unit), 1.3F * born, argb(16724821, 0.4F * fade));
         float flash = clamp(1.0F - go / 0.25F);
         if (t > 0.75F && flash > 0.0F) {
            face(vc, pose, mid.add(up, -5.0F * unit), 1.6F, argb(16777215, flash));
         }
      });
   }

   private static void butterflies(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float fade = clamp((2.6F - t) / 0.7F);
      c.submitCustomGeometry(
         m,
         Compat.translucent(DeathGhost.white()),
         (pose, vc) -> {
            Random r = new Random(s.seed);

            for (int i = 0; i < 34; i++) {
               float h = r.nextFloat();
               float delay = h * 0.25F;
               float go = Math.max(0.0F, t - delay);
               double a = r.nextDouble() * Math.PI * 2.0;
               float speed = 0.8F + r.nextFloat() * 1.2F;
               float rise = 0.6F + r.nextFloat() * 0.9F;
               KillShow.V dir = new KillShow.V((float)Math.cos(a), 0.0F, (float)Math.sin(a));
               float wob = 0.25F * (float)Math.sin(go * 5.0F + i);
               KillShow.V b = new KillShow.V(
                  at.x + (r.nextFloat() - 0.5F) * 0.5F + dir.x * speed * go + dir.z * wob,
                  at.y + h * s.height + rise * go + 0.15F * (float)Math.sin(go * 7.0F + i),
                  at.z + (r.nextFloat() - 0.5F) * 0.4F + dir.z * speed * go - dir.x * wob
               );
               int col = WINGS[r.nextInt(WINGS.length)];
               if (!(t < delay)) {
                  float flap = (float)Math.sin(t * 26.0F + i * 1.3F) * 1.1F;
                  float size = 1.3F + 0.4F * fade;
                  KillShow.V sideV = new KillShow.V(-dir.z, 0.0F, dir.x);

                  for (int w = -1; w <= 1; w += 2) {
                     KillShow.V wv = new KillShow.V(sideV.x * w * (float)Math.cos(flap), (float)Math.sin(flap), sideV.z * w * (float)Math.cos(flap));
                     KillShow.V front = b.add(wv, 0.13F * size).add(dir, 0.06F * size);
                     KillShow.V back = b.add(wv, 0.11F * size).add(dir, -0.07F * size);
                     quad(vc, pose, b.add(dir, 0.03F * size), front, back, b.add(dir, -0.03F * size), argb(col, fade * 0.95F));
                  }

                  line(vc, pose, b.add(dir, -0.04F), b.add(dir, 0.05F), 0.02F, argb(2760752, fade));
               }
            }
         }
      );
   }

   private static KillShow.V ghostHead(KillShow.Show s, KillShow.V at, float floor, float time) {
      float dive = 1.4F;
      float tt = Math.min(time, 1.4F);
      float ang = tt * 4.2F;
      float rad = 1.9F - 0.3F * tt;
      KillShow.V p = new KillShow.V(at.x + (float)Math.cos(ang) * rad, floor + 0.6F + tt * 1.3F, at.z + (float)Math.sin(ang) * rad);
      if (time <= 1.4F) {
         return p;
      } else {
         float q = ease(clamp((time - 1.4F) / 0.35F));
         KillShow.V target = new KillShow.V(at.x, at.y + s.height * 0.5F, at.z);
         return new KillShow.V(p.x + (target.x - p.x) * q, p.y + (target.y - p.y) * q, p.z + (target.z - p.z) * q);
      }
   }

   private static void ghostDragon(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float in = clamp(t / 0.25F);
      float gone = clamp((t - 1.75F) / 0.5F);
      float fade = clamp((2.9F - t) / 0.5F);
      float body = in * (1.0F - gone);
      int n = 24;
      KillShow.V[] pts = new KillShow.V[n];

      for (int k = 0; k < n; k++) {
         pts[k] = ghostHead(s, at, floor, Math.max(0.0F, t - k * 0.055F));
      }

      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         if (body > 0.0F) {
            for (int kx = 0; kx < n - 1; kx++) {
               float w = 0.5F * (1.0F - (float)kx / n) + 0.08F;
               float a = body * (1.0F - (float)kx / (n + 4));
               line(vc, pose, pts[kx], pts[kx + 1], w * 2.2F, argb(5042400, a * 0.3F));
               line(vc, pose, pts[kx], pts[kx + 1], w, argb(5952255, a * 0.8F));
               line(vc, pose, pts[kx], pts[kx + 1], w * 0.3F, argb(16777215, a));
            }

            KillShow.V head = pts[0];
            KillShow.V dir = new KillShow.V(pts[0].x - pts[1].x, pts[0].y - pts[1].y, pts[0].z - pts[1].z).norm();
            KillShow.V sideV = cross(dir, UP).norm();

            for (int sgn = -1; sgn <= 1; sgn += 2) {
               line(vc, pose, head.add(sideV, 0.12F * sgn), head.add(sideV, 0.22F * sgn).add(UP, 0.3F).add(dir, -0.25F), 0.05F, argb(14546943, body));
            }
         }

         if (gone > 0.0F) {
            float g = ease(gone);
            KillShow.V mid = new KillShow.V(at.x, at.y + s.height * 0.5F, at.z);
            ring(vc, pose, mid, EX, EZ, 0.4F + 2.8F * g, 0.4F * (1.0F - g) + 0.05F, argb(5952255, fade * (1.0F - g)));
            ring(vc, pose, mid, EX, new KillShow.V(0.0F, 0.6F, 0.8F), 0.3F + 2.2F * g, 0.3F * (1.0F - g) + 0.05F, argb(5042400, fade * (1.0F - g)));
         }
      });
      c.submitCustomGeometry(
         m,
         Compat.glow(DOT),
         (pose, vc) -> {
            if (body > 0.0F) {
               KillShow.V head = pts[0];
               KillShow.V dir = new KillShow.V(pts[0].x - pts[1].x, pts[0].y - pts[1].y, pts[0].z - pts[1].z).norm();
               KillShow.V sideV = cross(dir, UP).norm();
               face(vc, pose, head, 0.75F, argb(5042400, body * 0.7F));

               for (int sgn = -1; sgn <= 1; sgn += 2) {
                  face(vc, pose, head.add(sideV, 0.09F * sgn).add(UP, 0.07F).add(dir, 0.08F), 0.06F, argb(16777215, body));
               }

               for (int kx = 2; kx < n; kx += 3) {
                  face(vc, pose, pts[kx], 0.3F * (1.0F - (float)kx / n), argb(14546943, body * 0.5F));
               }
            }

            float flash = clamp(1.0F - Math.abs(t - 1.75F) / 0.2F);
            if (flash > 0.0F) {
               face(vc, pose, new KillShow.V(at.x, at.y + s.height * 0.5F, at.z), 2.4F, argb(16777215, flash));
            }

            Random r = new Random(s.seed + 7L);

            for (int i = 0; i < 30 && gone > 0.0F; i++) {
               KillShow.V d = new KillShow.V(gauss(r, 1.0F), gauss(r, 1.0F) + 0.4F, gauss(r, 1.0F)).norm();
               face(
                  vc,
                  pose,
                  new KillShow.V(at.x, at.y + s.height * 0.5F, at.z).add(d, 0.4F + 2.4F * ease(gone)),
                  0.1F,
                  argb(i % 2 == 0 ? 14546943 : 5952255, fade * (1.0F - gone))
               );
            }
         }
      );
   }

   private static void constellation(PoseStack m, SubmitNodeCollector c, KillShow.Show s, KillShow.V at, float floor, float t) {
      float h = s.height * 1.3F;
      float fade = clamp((3.0F - t) / 0.6F);
      float lift = ease(clamp((t - 1.7F) / 1.2F));
      float[][] p = new float[][]{
         {0.0F, 0.92F},
         {0.0F, 0.76F},
         {-0.2F, 0.73F},
         {0.2F, 0.73F},
         {-0.3F, 0.5F},
         {0.3F, 0.5F},
         {0.0F, 0.47F},
         {-0.11F, 0.45F},
         {0.11F, 0.45F},
         {-0.13F, 0.24F},
         {0.13F, 0.24F},
         {-0.15F, 0.02F},
         {0.15F, 0.02F}
      };
      int[][] e = new int[][]{{0, 1}, {1, 2}, {1, 3}, {2, 4}, {3, 5}, {1, 6}, {6, 7}, {6, 8}, {7, 9}, {9, 11}, {8, 10}, {10, 12}};
      KillShow.V side = cross(at, UP).norm();
      KillShow.V[] star = new KillShow.V[p.length];
      float shrink = 1.0F - 0.4F * lift;

      for (int i = 0; i < p.length; i++) {
         star[i] = new KillShow.V(at.x, at.y + 1.5F * lift + h * 0.47F, at.z).add(side, p[i][0] * h * shrink).add(UP, (p[i][1] - 0.47F) * h * shrink);
      }

      c.submitCustomGeometry(m, Compat.glow(GroundFx.soft()), (pose, vc) -> {
         for (int[] k : e) {
            float shown = clamp((t - 0.2F - Math.max(k[0], k[1]) * 0.08F) / 0.25F);
            if (!(shown <= 0.0F)) {
               KillShow.V a = star[k[0]];
               KillShow.V b = star[k[1]];
               KillShow.V e2 = a.add(new KillShow.V(b.x - a.x, b.y - a.y, b.z - a.z), shown);
               line(vc, pose, a, e2, 0.16F, argb(7317759, fade * 0.45F));
               line(vc, pose, a, e2, 0.05F, argb(16777215, fade));
            }
         }
      });
      c.submitCustomGeometry(m, Compat.glow(DOT), (pose, vc) -> {
         for (int ixx = 0; ixx < star.length; ixx++) {
            float b = clamp((t - ixx * 0.08F) / 0.15F);
            float tw = 0.75F + 0.25F * (float)Math.sin(t * 12.0F + ixx * 2.0F);
            if (!(b <= 0.0F)) {
               face(vc, pose, star[ixx], 0.42F * b * tw, argb(16767083, fade * 0.8F));
               face(vc, pose, star[ixx], 0.13F * b, argb(16777215, fade));
            }
         }

         Random r = new Random(s.seed);

         for (int ix = 0; ix < 40; ix++) {
            KillShow.V q = new KillShow.V(at.x, at.y + h * 0.5F + 1.5F * lift, at.z).add(side, gauss(r, 3.0F)).add(UP, gauss(r, 2.4F));
            float tw = 0.5F + 0.5F * (float)Math.sin(t * (3.0F + r.nextFloat() * 4.0F) + ix);
            face(vc, pose, q, 0.09F, argb(16773296, fade * clamp(t / 0.6F) * tw));
         }
      });
   }

   private static KillShow.V cross(KillShow.V a, KillShow.V b) {
      return new KillShow.V(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x);
   }

   private static KillShow.V turn(KillShow.V v, KillShow.V k, float angle) {
      float cos = (float)Math.cos(angle);
      float sin = (float)Math.sin(angle);
      float dot = (v.x * k.x + v.y * k.y + v.z * k.z) * (1.0F - cos);
      KillShow.V x = cross(k, v);
      return new KillShow.V(v.x * cos + x.x * sin + k.x * dot, v.y * cos + x.y * sin + k.y * dot, v.z * cos + x.z * sin + k.z * dot);
   }

   private static KillShow.V on(KillShow.V mid, KillShow.V ex, KillShow.V ez, double a, float r) {
      return mid.add(ex, (float)Math.cos(a) * r).add(ez, (float)Math.sin(a) * r);
   }

   private static void line(VertexConsumer vc, Pose pose, KillShow.V a, KillShow.V b, float w, int color) {
      KillShow.V side = side(a, b);
      strip(vc, pose, a, side, b, side, w, color);
   }

   private static KillShow.V side(KillShow.V a, KillShow.V b) {
      return cross(new KillShow.V(b.x - a.x, b.y - a.y, b.z - a.z), a).norm();
   }

   private static void strip(VertexConsumer vc, Pose pose, KillShow.V a, KillShow.V sa, KillShow.V b, KillShow.V sb, float w, int color) {
      KillShow.V a0 = a.add(sa, -w / 2.0F);
      KillShow.V a1 = a.add(sa, w / 2.0F);
      KillShow.V b0 = b.add(sb, -w / 2.0F);
      KillShow.V b1 = b.add(sb, w / 2.0F);

      for (int s = 0; s < 2; s++) {
         KillShow.V p0 = s == 0 ? a0 : a1;
         KillShow.V p1 = s == 0 ? a1 : a0;
         KillShow.V p2 = s == 0 ? b1 : b0;
         KillShow.V p3 = s == 0 ? b0 : b1;
         put(vc, pose, p0, s, 0.5F, color);
         put(vc, pose, p1, 1 - s, 0.5F, color);
         put(vc, pose, p2, 1 - s, 0.5F, color);
         put(vc, pose, p3, s, 0.5F, color);
      }
   }

   private static void face(VertexConsumer vc, Pose pose, KillShow.V mid, float r, int color) {
      KillShow.V side = cross(mid, new KillShow.V(0.0F, 1.0F, 0.0F)).norm();
      KillShow.V up = cross(side, mid).norm();
      KillShow.V a = mid.add(side, -r).add(up, -r);
      KillShow.V b = mid.add(side, r).add(up, -r);
      KillShow.V c = mid.add(side, r).add(up, r);
      KillShow.V d = mid.add(side, -r).add(up, r);
      put(vc, pose, a, 0.0F, 1.0F, color);
      put(vc, pose, b, 1.0F, 1.0F, color);
      put(vc, pose, c, 1.0F, 0.0F, color);
      put(vc, pose, d, 0.0F, 0.0F, color);
      put(vc, pose, d, 0.0F, 0.0F, color);
      put(vc, pose, c, 1.0F, 0.0F, color);
      put(vc, pose, b, 1.0F, 1.0F, color);
      put(vc, pose, a, 0.0F, 1.0F, color);
   }

   private static void disc(VertexConsumer vc, Pose pose, KillShow.V mid, float r, int color) {
      KillShow.V side = cross(mid, new KillShow.V(0.0F, 1.0F, 0.0F)).norm();
      KillShow.V up = cross(side, mid).norm();
      int n = 40;

      for (int i = 0; i < n; i += 2) {
         quad(
            vc,
            pose,
            mid,
            on(mid, side, up, (Math.PI * 2) * i / n, r),
            on(mid, side, up, (Math.PI * 2) * (i + 1) / n, r),
            on(mid, side, up, (Math.PI * 2) * (i + 2) / n, r),
            color
         );
      }
   }

   private static void ring(VertexConsumer vc, Pose pose, KillShow.V mid, KillShow.V ex, KillShow.V ez, float r, float w, int color) {
      int n = 64;
      float in = Math.max(0.0F, r - w / 2.0F);
      float out = r + w / 2.0F;

      for (int i = 0; i < n; i++) {
         double a0 = (Math.PI * 2) * i / n;
         double a1 = (Math.PI * 2) * (i + 1) / n;
         quad(vc, pose, on(mid, ex, ez, a0, in), on(mid, ex, ez, a1, in), on(mid, ex, ez, a1, out), on(mid, ex, ez, a0, out), color);
      }
   }

   private static void quad(VertexConsumer vc, Pose pose, KillShow.V p0, KillShow.V p1, KillShow.V p2, KillShow.V p3, int color) {
      put(vc, pose, p0, 0.0F, 0.5F, color);
      put(vc, pose, p1, 0.0F, 0.5F, color);
      put(vc, pose, p2, 1.0F, 0.5F, color);
      put(vc, pose, p3, 1.0F, 0.5F, color);
      put(vc, pose, p3, 1.0F, 0.5F, color);
      put(vc, pose, p2, 1.0F, 0.5F, color);
      put(vc, pose, p1, 0.0F, 0.5F, color);
      put(vc, pose, p0, 0.0F, 0.5F, color);
   }

   private static void put(VertexConsumer vc, Pose pose, KillShow.V p, float u, float v, int color) {
      GroundFx.vertex(vc, pose, p.x, p.y, p.z, u, v, color);
   }

   private static void dot(Minecraft mc) {
      if (!dotReady) {
         dotReady = true;
         int n = 64;
         NativeImage img = new NativeImage(n, n, false);

         for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
               double d = Math.min(1.0, Math.hypot(x + 0.5 - n / 2.0, y + 0.5 - n / 2.0) / (n / 2.0 - 1.0));
               int a = (int)Math.round(255.0 * Math.pow(1.0 - d, 2.0) * (1.0 + 0.6 * d));
               img.setPixel(x, y, a << 24 | a << 16 | a << 8 | a);
            }
         }

         mc.getTextureManager().register(DOT, Compat.smoothTexture("fx dot", img));
      }
   }

   private static float gauss(Random r, float s) {
      return (float)Math.max(-2.2, Math.min(2.2, r.nextGaussian())) * s * 0.5F;
   }

   private static float ease(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private KillShow() {
   }

   static {
      String[] g = new String[]{
         "A.#./#.#/###/#.#/#.#",
         "B##./#.#/##./#.#/##.",
         "C.##/#../#../#../.##",
         "D##./#.#/#.#/#.#/##.",
         "E###/#../##./#../###",
         "F###/#../##./#../#..",
         "G.##/#../#.#/#.#/.##",
         "H#.#/#.#/###/#.#/#.#",
         "I###/.#./.#./.#./###",
         "J..#/..#/..#/#.#/.#.",
         "K#.#/#.#/##./#.#/#.#",
         "L#../#../#../#../###",
         "M#.#/###/###/#.#/#.#",
         "N##./#.#/#.#/#.#/#.#",
         "O.#./#.#/#.#/#.#/.#.",
         "P##./#.#/##./#../#..",
         "Q.#./#.#/#.#/##./.##",
         "R##./#.#/##./#.#/#.#",
         "S.##/#../.#./..#/##.",
         "T###/.#./.#./.#./.#.",
         "U#.#/#.#/#.#/#.#/###",
         "V#.#/#.#/#.#/#.#/.#.",
         "W#.#/#.#/###/###/#.#",
         "X#.#/#.#/.#./#.#/#.#",
         "Y#.#/#.#/.#./.#./.#.",
         "Z###/..#/.#./#../###",
         "0###/#.#/#.#/#.#/###",
         "1.#./##./.#./.#./###",
         "2##./..#/.#./#../###",
         "3##./..#/.#./..#/##.",
         "4#.#/#.#/###/..#/..#",
         "5###/#../##./..#/##.",
         "6.##/#../###/#.#/###",
         "7###/..#/.#./.#./.#.",
         "8###/#.#/###/#.#/###",
         "9###/#.#/###/..#/##.",
         "_.../.../.../.../###",
         ".././././#"
      };

      for (String s : g) {
         FONT.put(s.charAt(0), s.substring(1).split("/"));
      }
   }

   private record Show(String kind, Vec3 at, float height, double floor, int victim, long start, long seed, String name) {
      float life() {
         return KillShow.lifeOf(this.kind);
      }
   }

   private record V(float x, float y, float z) {
      float len() {
         return (float)Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }

      KillShow.V norm() {
         float l = Math.max(1.0E-5F, this.len());
         return new KillShow.V(this.x / l, this.y / l, this.z / l);
      }

      KillShow.V add(KillShow.V d, float f) {
         return new KillShow.V(this.x + d.x * f, this.y + d.y * f, this.z + d.z * f);
      }

      KillShow.V toCamera(float by) {
         return this.add(this.norm(), -by);
      }
   }
}
