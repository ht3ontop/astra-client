package com.astra.gui;

import com.astra.Cosmetics;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * A little moving picture of an aura or trail for the cosmetics menu: a grey stand-in player with
 * the real particle sprites flying around it in the cosmetic's shape and colour.
 */
final class ParticlePreview {
   private ParticlePreview() {
   }

   private record Dot(double x, double y, double z, double size, int color) {
   }

   /** Sprite (from the particle atlas) and tint for one of the cosmetics' particles. */
   private static TextureAtlasSprite sprite(String particle, double t, int i) {
      int frame = (int)(t * 6.0 + i) % 8;
      String name = switch (particle) {
         case "flame" -> "flame";
         case "soul_fire_flame" -> "soul_fire_flame";
         case "note" -> "note";
         case "end_rod" -> "glitter_" + frame;
         case "witch" -> "spell_" + frame;
         case "cherry_leaves" -> "cherry_" + (i % 12);
         case "electric_spark" -> "glow";
         default -> "generic_" + (7 - frame);
      };
      return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.withDefaultNamespace(name));
   }

   private static int baseColor(Cosmetics.Cosmetic c, String particle) {
      if (particle.equals("dust")) {
         return Cosmetics.color(c) & 0xFFFFFF;
      }

      return switch (particle) {
         case "portal" -> 0xB25CFF;
         case "witch" -> 0xC060E0;
         case "cloud" -> 0xF2F2F2;
         case "electric_spark" -> 0xB8F4FF;
         default -> 0xFFFFFF;
      };
   }

   private static int hue(double h) {
      return java.awt.Color.HSBtoRGB((float)(h - Math.floor(h)), 0.75F, 1.0F) & 0xFFFFFF;
   }

   static void draw(GuiGraphics ctx, Cosmetics.Cosmetic c, int cx, int top, int height, double t) {
      if (c.data().has("model3d") || c.data().has("render") || c.data().has("geo")) {
         // Model auras (Crow Flock ...) have no particles: the card shows the figure wearing them instead.
         return;
      }
      String kind = c.kind();
      String shape = c.data().has("shape") ? c.data().get("shape").getAsString() : kind.equals("trail") ? "sparkle" : "orbit";
      String particle = c.data().has("particle") ? c.data().get("particle").getAsString() : "end_rod";
      boolean rainbow = Cosmetics.rainbow(c);
      int base = baseColor(c, particle);
      double s = height / 2.7; // pixels per block
      int feet = top + height - 2;
      List<Dot> dots = new ArrayList<>();
      double spin = t * 1.6;
      switch (shape) {
         case "crown", "halo" -> {
            int n = shape.equals("crown") ? 10 : 12;
            double r = shape.equals("crown") ? 0.36 : 0.3;
            for (int i = 0; i < n; i++) {
               double a = spin + i * Math.PI * 2 / n;
               double bob = shape.equals("crown") && i % 2 == 0 ? 0.12 : 0.0;
               dots.add(new Dot(Math.cos(a) * r, 2.15 + bob, Math.sin(a) * r, 0.9, base));
            }
         }
         case "ring" -> {
            for (int i = 0; i < 14; i++) {
               double a = spin + i * Math.PI * 2 / 14;
               dots.add(new Dot(Math.cos(a) * 0.75, 1.0 + Math.sin(t * 2) * 0.15, Math.sin(a) * 0.75, 1.0, base));
            }
         }
         case "helix", "spiral" -> {
            int strands = shape.equals("helix") ? 2 : 1;
            for (int k = 0; k < strands; k++) {
               for (int i = 0; i < 9; i++) {
                  double h = ((i / 9.0 + t * 0.35) % 1.0) * 2.1;
                  double a = h * 3.2 + spin + k * Math.PI;
                  dots.add(new Dot(Math.cos(a) * 0.62, h, Math.sin(a) * 0.62, 0.9, base));
               }
            }
         }
         case "tornado" -> {
            for (int i = 0; i < 18; i++) {
               double h = ((i / 18.0 + t * 0.3) % 1.0) * 2.3;
               double a = h * 5.0 + spin * 2;
               double r = 0.15 + h * 0.38;
               dots.add(new Dot(Math.cos(a) * r, h, Math.sin(a) * r, 0.8, base));
            }
         }
         case "rain" -> {
            for (int i = 0; i < 8; i++) {
               double a = i * Math.PI * 2 / 8 + spin * 0.3;
               dots.add(new Dot(Math.cos(a) * 0.45, 2.45, Math.sin(a) * 0.45, 1.1, 0xE8E8E8));
            }

            for (int i = 0; i < 8; i++) {
               double a = i * 2.39;
               double fall = (t * 1.3 + i * 0.37) % 1.0;
               dots.add(new Dot(Math.cos(a) * 0.4, 2.35 - fall * 2.3, Math.sin(a) * 0.4, 0.7, base));
            }
         }
         case "heart" -> {
            double pulse = 1.0 + Math.sin(t * 5) * 0.08;
            for (int i = 0; i < 16; i++) {
               double a = i * Math.PI * 2 / 16;
               double hx = 16 * Math.pow(Math.sin(a), 3);
               double hy = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
               dots.add(new Dot(hx * 0.04 * pulse, 1.35 + hy * 0.04 * pulse, -0.45, 0.85, base));
            }
         }
         case "wings" -> {
            double flap = Math.sin(t * 3) * 0.25;
            for (int side = -1; side <= 1; side += 2) {
               for (int i = 0; i < 9; i++) {
                  double u = (i % 3 + 1) / 3.0;
                  double v = i / 3 / 2.0;
                  double x = side * (0.2 + u * 0.75);
                  double y = 1.55 + u * 0.35 - v * (0.4 + u * 0.3);
                  dots.add(new Dot(x, y, -0.3 - u * (0.3 + flap), 0.85, base));
               }
            }
         }
         case "footsteps" -> {
            for (int i = 0; i < 6; i++) {
               double age = (i + (t * 2.0) % 1.0) / 6.0;
               double side = i % 2 == 0 ? -0.14 : 0.14;
               dots.add(new Dot(-(0.35 + age * 1.5), 0.03, side, 0.8 * (1.0 - age * 0.6), base));
            }
         }
         case "double" -> {
            for (int k = -1; k <= 1; k += 2) {
               for (int i = 0; i < 7; i++) {
                  double age = (i + (t * 2.0) % 1.0) / 7.0;
                  dots.add(new Dot(-(0.3 + age * 1.5), 0.55 + k * 0.3, 0.0, 0.9 * (1.0 - age * 0.5), base));
               }
            }
         }
         default -> {
            // Trail: particles left behind as the player moves, slowly sinking and shrinking.
            for (int i = 0; i < 12; i++) {
               double age = (i + (t * 3.0) % 1.0) / 12.0;
               double wob = Math.sin(i * 1.7 + t) * 0.18;
               dots.add(new Dot(-(0.3 + age * 1.5), 0.6 + Math.cos(i * 2.3) * 0.35 - age * 0.35, wob, 0.95 * (1.0 - age * 0.55), base));
            }
         }
      }

      // Seen a little from the side and above, slowly turning, so depth reads.
      // Trails are seen from the side (the player walks to the right, the trail stays behind).
      double view = kind.equals("trail") ? 0.15 : Math.sin(t * 0.4) * 0.5 + 0.6;
      double cv = Math.cos(view);
      double sv = Math.sin(view);
      dots.sort((a, b) -> Double.compare(-(a.x * sv + a.z * cv), -(b.x * sv + b.z * cv)));
      // Back half of the particles first, then the player, then the front half.
      List<Dot> front = new ArrayList<>();
      for (int i = 0; i < dots.size(); i++) {
         Dot d = dots.get(i);
         double depth = d.x * sv + d.z * cv;
         if (depth > 0.0) {
            front.add(d);
         } else {
            dot(ctx, d, i, cx, feet, s, cv, sv, t, particle, rainbow);
         }
      }

      player(ctx, cx, feet, s);
      for (int i = 0; i < front.size(); i++) {
         dot(ctx, front.get(i), i + 50, cx, feet, s, cv, sv, t, particle, rainbow);
      }
   }

   private static void dot(GuiGraphics ctx, Dot d, int i, int cx, int feet, double s, double cv, double sv, double t, String particle, boolean rainbow) {
      double sx = d.x * cv - d.z * sv;
      double depth = d.x * sv + d.z * cv;
      int px = (int)Math.round(cx + sx * s);
      int py = (int)Math.round(feet - d.y * s + depth * s * 0.15);
      int size = Math.max(3, (int)Math.round(d.size * (1.0 + depth * 0.25) * s * 0.28));
      int color = rainbow ? hue(t * 0.3 + i * 0.07) : d.color;
      TextureAtlasSprite sprite = sprite(particle, t, i);
      ctx.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, px - size / 2, py - size / 2, size, size, 0xFF000000 | color);
   }

   private static void player(GuiGraphics ctx, int cx, int feet, double s) {
      int w = (int)Math.max(4, s * 0.5);
      int head = (int)Math.max(4, s * 0.5);
      int body = (int)(s * 0.75);
      int legs = (int)(s * 0.75);
      int col = 0x50FFFFFF;
      ctx.fill(cx - w / 2, feet - legs, cx + w / 2, feet, col);
      ctx.fill(cx - w / 2 - w / 2, feet - legs - body, cx + w / 2 + w / 2, feet - legs, col);
      ctx.fill(cx - head / 2, feet - legs - body - head, cx + head / 2, feet - legs - body, 0x60FFFFFF);
   }
}
