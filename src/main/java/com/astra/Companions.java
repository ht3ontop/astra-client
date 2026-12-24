package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Little companions that fly around you, built from shaded boxes (no texture needed): a UFO that
 * circles over your head with chasing rim lights and a tractor beam, a quadcopter drone with spinning
 * rotors and blinking LEDs, a glowing fairy orb with a halo, and a mini planet with a ring and moon.
 * Drawn in the body's space of the player model (y points down there, 1 = one block).
 */
public final class Companions {
   static final int FULL = 0xF000F0;
   /** The colour picked for the cosmetic being drawn right now (-1 = its own colours). */
   static int TINT = -1;
   /** Thin things (petals) lit like a top face from both sides: their side faces came out half dark. */
   static boolean UP_NORMALS;
   /**
    * Kill effects in the Minecraft look: round shapes are built from little cubes, every face shows
    * a small block texture (WorldFx binds it) and is shaded like a block (top bright, bottom dark).
    */
   static boolean BLOCKY;
   private static final Quaternionf NO_TURN = new Quaternionf();
   private static final float[] U = {0.0F, 1.0F, 1.0F, 0.0F};
   private static final float[] V = {0.0F, 0.0F, 1.0F, 1.0F};
   private static int curTint = -1;

   private Companions() {
   }

   public static boolean has(Cosmetics.Cosmetic c) {
      return c.data().has("model");
   }

   private static float size = 1.0F;

   /** t: seconds; seed: per player, so two companions don't move in sync. speed/size: the owner's settings. */
   public static void draw(String model, PoseStack matrices, SubmitNodeCollector queue, Identifier white, int light, double t, int seed) {
      draw(model, matrices, queue, white, light, t, seed, 1.0F, 1.0F, null, -1);
   }

   public static void draw(String model, PoseStack matrices, SubmitNodeCollector queue, Identifier white, int light, double t, int seed, float speed, float scale, Identifier headSkin) {
      draw(model, matrices, queue, white, light, t, seed, speed, scale, headSkin, -1);
   }

   public static void draw(String model, PoseStack matrices, SubmitNodeCollector queue, Identifier white, int light, double t, int seed, float speed, float scale, Identifier headSkin, int tintColor) {
      t = t * speed + (seed & 255) * 0.11;
      size = scale;
      curTint = tintColor;
      matrices.pushPose();
      switch (model) {
         case "ufo" -> ufo(matrices, queue, white, light, t);
         case "drone" -> drone(matrices, queue, white, light, t);
         case "orb" -> orb(matrices, queue, white, t);
         case "planet" -> planet(matrices, queue, white, light, t);
         case "head" -> head(matrices, queue, headSkin, light, t);
         case "ghost" -> ghost(matrices, queue, white, light, t);
         case "jelly" -> jelly(matrices, queue, white, t);
         case "lantern" -> lantern(matrices, queue, white, light, t);
         case "comet" -> comet(matrices, queue, white, t);
         case "cube" -> cube(matrices, queue, white, light, t);
         default -> {
         }
      }

      matrices.popPose();
   }

   /** On a Wardrobe card: the companion stays in the middle instead of flying around you. */
   public static boolean onCard;

   /** Where a companion flies (around you), or the middle of the card. */
   private static void place(PoseStack m, float x, float y, float z) {
      if (onCard) {
         return;
      }

      m.translate(x, y, z);
   }

   private static void sized(PoseStack m) {
      if (size != 1.0F) {
         m.scale(size, size, size);
      }
   }

   /**
    * A player head (any Minecraft name's skin, with its hat layer) that floats around you, bobbing,
    * slowly spinning to look around and tilting as it flies.
    */
   private static void head(PoseStack m, SubmitNodeCollector q, Identifier skin, int light, double t) {
      if (skin == null) {
         return;
      }

      double a = t * 0.6;
      place(m, (float)Math.cos(a) * 0.85F, -0.9F + (float)Math.sin(t * 2.1) * 0.08F, (float)Math.sin(a) * 0.85F);
      sized(m);
      m.mulPose(new Quaternionf().rotateY((float)(-a + Math.PI / 2 + Math.sin(t * 0.7) * 0.6)).rotateZ((float)Math.sin(t * 1.3) * 0.12F).rotateX((float)Math.sin(t * 0.9) * 0.1F));
      q.submitCustomGeometry(m, RenderTypes.entityTranslucent(skin), (entry, vc) -> {
         Matrix4f mt = entry.pose();
         skinBox(mt, entry, vc, 0.16F, 0, 0, light);
         skinBox(mt, entry, vc, 0.175F, 32, 0, light);
      });
   }

   /** A head box (half size h) with Minecraft skin UVs; ox/oy: where the 32×16 head block starts. */
   private static void skinBox(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float h, int ox, int oy, int light) {
      // Faces as (u, v, w, hgt) on the 64×64 skin; model y points down, -z is the face.
      float[][] uv = {{8, 0, 8, 8}, {16, 0, 8, 8}, {8, 8, 8, 8}, {24, 8, 8, 8}, {16, 8, 8, 8}, {0, 8, 8, 8}};
      org.joml.Vector3f[][] faces = {
         {v(-h, -h, -h), v(h, -h, -h), v(h, -h, h), v(-h, -h, h)},
         {v(-h, h, h), v(h, h, h), v(h, h, -h), v(-h, h, -h)},
         {v(h, -h, -h), v(-h, -h, -h), v(-h, h, -h), v(h, h, -h)},
         {v(-h, -h, h), v(h, -h, h), v(h, h, h), v(-h, h, h)},
         {v(-h, -h, -h), v(-h, -h, h), v(-h, h, h), v(-h, h, -h)},
         {v(h, -h, h), v(h, -h, -h), v(h, h, -h), v(h, h, h)}
      };
      float[] shade = {1.0F, 0.55F, 0.85F, 0.75F, 0.8F, 0.7F};
      for (int f = 0; f < 6; f++) {
         float u0 = (ox + uv[f][0]) / 64.0F;
         float v0 = (oy + uv[f][1]) / 64.0F;
         float u1 = u0 + uv[f][2] / 64.0F;
         float v1 = v0 + uv[f][3] / 64.0F;
         float[][] t = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
         org.joml.Vector3f n = new org.joml.Vector3f(faces[f][1]).sub(faces[f][0]).cross(new org.joml.Vector3f(faces[f][2]).sub(faces[f][0])).normalize();
         for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < 4; k++) {
               int i = pass == 0 ? k : 3 - k;
               org.joml.Vector3f p = faces[f][i];
               float sh = shade[f];
               vc.addVertex(m, p.x, p.y, p.z).setColor(sh, sh, sh, 1.0F).setUv(t[i][0], t[i][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                  .setNormal(e, pass == 0 ? n.x : -n.x, pass == 0 ? n.y : -n.y, pass == 0 ? n.z : -n.z);
            }
         }
      }
   }

   private static org.joml.Vector3f v(float x, float y, float z) {
      return new org.joml.Vector3f(x, y, z);
   }

   // --- the models -----------------------------------------------------------------------------

   private static void ufo(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      double a = t * 0.7;
      float r = 0.95F;
      float x = (float)Math.cos(a) * r;
      float z = (float)Math.sin(a) * r;
      float y = -1.25F + (float)Math.sin(t * 1.9) * 0.08F;
      place(m, x, y, z);
      sized(m);
      // Leans into the direction it flies (tangent of the circle), wobbles a little.
      m.mulPose(new Quaternionf().rotateY((float)-a).rotateZ(0.22F + (float)Math.sin(t * 3.1) * 0.05F));
      float spin = (float)(t * 2.4);
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf sp = new Quaternionf().rotateY(spin);
         // Hull: stacked plates make a round saucer.
         box(mt, entry, vc, sp, -0.30F, -0.02F, -0.30F, 0.30F, 0.04F, 0.30F, 0xFFA7B0BA, light);
         box(mt, entry, vc, sp, -0.38F, 0.0F, -0.20F, 0.38F, 0.03F, 0.20F, 0xFF98A1AB, light);
         box(mt, entry, vc, sp, -0.20F, 0.0F, -0.38F, 0.20F, 0.03F, 0.38F, 0xFF98A1AB, light);
         box(mt, entry, vc, sp, -0.20F, 0.04F, -0.20F, 0.20F, 0.08F, 0.20F, 0xFF6C747E, light);
         box(mt, entry, vc, sp, -0.10F, 0.08F, -0.10F, 0.10F, 0.10F, 0.10F, 0xFF4B5159, light);
         // Little pilot under the dome.
         box(mt, entry, vc, sp, -0.04F, -0.10F, -0.04F, 0.04F, -0.02F, 0.04F, 0xFF6BE36B, light);
         box(mt, entry, vc, sp, -0.05F, -0.14F, -0.05F, 0.05F, -0.08F, 0.05F, 0xFF7BF07B, light);
         // Rim lights chasing round in rainbow colours.
         for (int i = 0; i < 10; i++) {
            double ang = i / 10.0 * Math.PI * 2;
            float lx = (float)Math.cos(ang) * 0.33F;
            float lz = (float)Math.sin(ang) * 0.33F;
            boolean on = (int)(t * 8 + i) % 10 < 4;
            int col = on ? 0xFF000000 | hsv((i / 10.0 + t * 0.2) % 1.0) : 0xFF3A3F45;
            box(mt, entry, vc, sp, lx - 0.025F, -0.005F, lz - 0.025F, lx + 0.025F, 0.035F, lz + 0.025F, col, on ? FULL : light);
         }
      });
      // Glass dome (see-through) and the tractor beam down to your head.
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf sp = new Quaternionf().rotateY(spin);
         box(mt, entry, vc, sp, -0.13F, -0.17F, -0.13F, 0.13F, -0.02F, 0.13F, 0x7096E8FF, FULL);
         box(mt, entry, vc, sp, -0.08F, -0.21F, -0.08F, 0.08F, -0.17F, 0.08F, 0x7096E8FF, FULL);
         float flick = 0.75F + 0.25F * (float)Math.sin(t * 13.0);
         int beam = ((int)(60 * flick) << 24) | 0x9CFFB0;
         cone(mt, entry, vc, 0.06F, 0.36F, 0.10F, 0.95F, beam);
      });
   }

   private static void drone(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      // Hovers next to your shoulder and slowly swings around to the front and back.
      double a = Math.sin(t * 0.35) * 1.2;
      place(m, (float)Math.cos(a) * 0.75F, -0.75F + (float)Math.sin(t * 2.3) * 0.05F, (float)Math.sin(a) * 0.75F);
      sized(m);
      m.mulPose(new Quaternionf().rotateY((float)-a + 1.57F).rotateX((float)Math.sin(t * 1.7) * 0.08F));
      float rot = (float)(t * 40.0);
      boolean blink = (int)(t * 2.0) % 2 == 0;
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf id = new Quaternionf();
         box(mt, entry, vc, id, -0.09F, -0.04F, -0.12F, 0.09F, 0.03F, 0.12F, 0xFF2B2F36, light);
         box(mt, entry, vc, id, -0.06F, -0.06F, -0.08F, 0.06F, -0.04F, 0.08F, 0xFF3A3F47, light);
         box(mt, entry, vc, id, -0.03F, 0.01F, -0.14F, 0.03F, 0.05F, -0.10F, 0xFF101114, light);
         box(mt, entry, vc, id, -0.015F, 0.02F, -0.145F, 0.015F, 0.04F, -0.14F, 0xFF3FA9FF, FULL);
         for (int i = 0; i < 4; i++) {
            float sx = (i % 2 == 0 ? -1 : 1) * 0.2F;
            float sz = (i < 2 ? -1 : 1) * 0.2F;
            Quaternionf arm = new Quaternionf().rotateY((float)Math.atan2(-sz, sx));
            box(mt, entry, vc, arm, 0.0F, -0.015F, -0.012F, 0.283F, 0.015F, 0.012F, 0xFF22252B, light);
            Quaternionf id2 = new Quaternionf();
            box(mt, entry, vc, id2, sx - 0.025F, -0.05F, sz - 0.025F, sx + 0.025F, 0.0F, sz + 0.025F, 0xFF1A1C20, light);
            int led = i < 2 ? (blink ? 0xFFFF3B3B : 0xFF501010) : (blink ? 0xFF501010 : 0xFF3BFF6A);
            box(mt, entry, vc, id2, sx - 0.012F, 0.0F, sz - 0.012F, sx + 0.012F, 0.025F, sz + 0.012F, led, FULL);
         }
      });
      // Rotor blur discs (see-through, spinning).
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         for (int i = 0; i < 4; i++) {
            float sx = (i % 2 == 0 ? -1 : 1) * 0.2F;
            float sz = (i < 2 ? -1 : 1) * 0.2F;
            Matrix4f r = new Matrix4f(mt).translate(sx, -0.055F, sz).rotateY(rot * (i % 2 == 0 ? 1 : -1));
            box(r, entry, vc, new Quaternionf(), -0.11F, -0.004F, -0.015F, 0.11F, 0.0F, 0.015F, 0xB0D0D4DA, light);
            box(r, entry, vc, new Quaternionf(), -0.015F, -0.004F, -0.11F, 0.015F, 0.0F, 0.11F, 0xB0D0D4DA, light);
            disc(r, entry, vc, 0.11F, -0.006F, 0x30C8CED6);
         }
      });
   }

   private static void orb(PoseStack m, SubmitNodeCollector q, Identifier white, double t) {
      // A fairy light dancing around you in a figure eight.
      double a = t * 0.9;
      place(m, (float)Math.sin(a) * 0.8F, -0.55F + (float)Math.sin(a * 2.0) * 0.18F, (float)Math.sin(a * 2.0) * 0.45F);
      sized(m);
      float pulse = 1.0F + 0.12F * (float)Math.sin(t * 5.0);
      int core = 0xFF000000 | hsv((t * 0.05) % 1.0);
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf spin = new Quaternionf().rotateY((float)(t * 2.0)).rotateX((float)(t * 1.3));
         float s = 0.06F * pulse;
         box(mt, entry, vc, spin, -s, -s, -s, s, s, s, 0xFFFFFFFF, FULL);
         Quaternionf spin2 = new Quaternionf().rotateY((float)(-t * 1.4)).rotateZ((float)(t * 0.9));
         float h = 0.11F * pulse;
         box(mt, entry, vc, spin2, -h, -h, -h, h, h, h, (0x70 << 24) | core & 0xFFFFFF, FULL);
         float g = 0.17F * pulse;
         box(mt, entry, vc, spin, -g, -g, -g, g, g, g, (0x28 << 24) | core & 0xFFFFFF, FULL);
         // Tiny sparks trailing behind.
         for (int i = 1; i <= 5; i++) {
            double b = a - i * 0.12;
            float px = (float)Math.sin(b) * 0.8F - (float)Math.sin(a) * 0.8F;
            float py = (float)Math.sin(b * 2.0) * 0.18F - (float)Math.sin(a * 2.0) * 0.18F;
            float pz = (float)Math.sin(b * 2.0) * 0.45F - (float)Math.sin(a * 2.0) * 0.45F;
            float ss = 0.025F * (1.0F - i / 6.0F);
            box(mt, entry, vc, new Quaternionf(), px - ss, py - ss, pz - ss, px + ss, py + ss, pz + ss, ((200 - i * 32) << 24) | core & 0xFFFFFF, FULL);
         }
      });
   }

   private static void planet(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      double a = t * 0.4;
      place(m, (float)Math.cos(a) * 0.85F, -1.15F + (float)Math.sin(t) * 0.05F, (float)Math.sin(a) * 0.85F);
      sized(m);
      m.mulPose(new Quaternionf().rotateZ(0.35F));
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf spin = new Quaternionf().rotateY((float)(t * 0.8));
         // Planet: a cube with "continents" (smaller boxes) peeking out, like a voxel globe.
         box(mt, entry, vc, spin, -0.13F, -0.13F, -0.13F, 0.13F, 0.13F, 0.13F, 0xFF2F6FD6, light);
         box(mt, entry, vc, spin, -0.135F, -0.05F, -0.08F, 0.02F, 0.06F, 0.135F, 0xFF3FAE52, light);
         box(mt, entry, vc, spin, 0.02F, -0.135F, -0.12F, 0.135F, 0.0F, 0.03F, 0xFF4DBA5C, light);
         box(mt, entry, vc, spin, -0.07F, -0.14F, -0.07F, 0.07F, -0.128F, 0.07F, 0xFFEFF6FF, light);
         box(mt, entry, vc, spin, -0.07F, 0.128F, -0.07F, 0.07F, 0.14F, 0.07F, 0xFFEFF6FF, light);
         // Moon on its own orbit.
         double mo = t * 1.6;
         float mx = (float)Math.cos(mo) * 0.3F;
         float mz = (float)Math.sin(mo) * 0.3F;
         box(mt, entry, vc, new Quaternionf(), mx - 0.035F, -0.035F, mz - 0.035F, mx + 0.035F, 0.035F, mz + 0.035F, 0xFFC9CCD2, light);
      });
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = new Matrix4f(entry.pose()).rotateY((float)(t * 0.3));
         ring(mt, entry, vc, 0.2F, 0.27F, 0xA0E8C98A);
      });
   }

   /** A little ghost floating behind your shoulder: round top, wavy skirt, blinking eyes. */
   private static void ghost(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      double a = Math.sin(t * 0.45) * 0.9 + Math.PI * 0.5;
      place(m, (float)Math.cos(a) * 0.8F, -0.85F + (float)Math.sin(t * 1.8) * 0.09F, (float)Math.sin(a) * 0.8F);
      sized(m);
      m.mulPose(new Quaternionf().rotateY((float)(-a + Math.PI / 2)).rotateZ((float)Math.sin(t * 1.2) * 0.1F));
      boolean blink = (t % 4.0) < 0.12;
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf id = new Quaternionf();
         int body = 0xD8F4F7FF;
         // head dome: three stacked boxes make it round
         box(mt, entry, vc, id, -0.10F, -0.22F, -0.10F, 0.10F, -0.18F, 0.10F, body, FULL);
         box(mt, entry, vc, id, -0.14F, -0.18F, -0.13F, 0.14F, 0.02F, 0.13F, body, FULL);
         // wavy skirt: four flaps that wave
         for (int i = 0; i < 4; i++) {
            float x0 = -0.14F + i * 0.07F;
            float len = 0.06F + 0.035F * (float)Math.sin(t * 5.0 + i * 1.6);
            box(mt, entry, vc, id, x0, 0.02F, -0.12F, x0 + 0.07F, 0.02F + len, 0.12F, body, FULL);
         }
         // eyes and a small mouth on the front (-z)
         float eh = blink ? 0.008F : 0.035F;
         box(mt, entry, vc, id, -0.075F, -0.11F - eh / 2, -0.135F, -0.035F, -0.11F + eh / 2, -0.128F, 0xFF1B1D2A, FULL);
         box(mt, entry, vc, id, 0.035F, -0.11F - eh / 2, -0.135F, 0.075F, -0.11F + eh / 2, -0.128F, 0xFF1B1D2A, FULL);
         box(mt, entry, vc, id, -0.02F, -0.05F, -0.135F, 0.02F, -0.03F, -0.128F, 0xFF3A2C44, FULL);
         box(mt, entry, vc, id, -0.11F, -0.07F, -0.134F, -0.075F, -0.055F, -0.129F, 0x90FF8FB4, FULL);
         box(mt, entry, vc, id, 0.075F, -0.07F, -0.134F, 0.11F, -0.055F, -0.129F, 0x90FF8FB4, FULL);
      });
   }

   /** A glowing jellyfish drifting over your head, pulsing and trailing its tentacles. */
   private static void jelly(PoseStack m, SubmitNodeCollector q, Identifier white, double t) {
      double a = t * 0.35;
      float pulse = (float)Math.max(0.0, Math.sin(t * 2.4));
      place(m, (float)Math.cos(a) * 0.7F, -1.3F - pulse * 0.06F + (float)Math.sin(t * 0.7) * 0.05F, (float)Math.sin(a) * 0.7F);
      sized(m);
      int hue = 0xFF000000 | hsv((0.78 + 0.08 * Math.sin(t * 0.3)) % 1.0);
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf spin = new Quaternionf().rotateY((float)(t * 0.4));
         float w = 0.16F * (1.0F - pulse * 0.18F);
         float h = 0.10F * (1.0F + pulse * 0.2F);
         box(mt, entry, vc, spin, -w * 0.6F, -h - 0.05F, -w * 0.6F, w * 0.6F, -h, w * 0.6F, (0xB0 << 24) | hue & 0xFFFFFF, FULL);
         box(mt, entry, vc, spin, -w, -h, -w, w, 0.0F, w, (0x90 << 24) | hue & 0xFFFFFF, FULL);
         box(mt, entry, vc, spin, -w * 0.45F, -h * 0.7F, -w * 0.45F, w * 0.45F, -0.01F, w * 0.45F, 0xE0FFFFFF, FULL);
         // tentacles: chains of small boxes that sway behind the bell
         for (int k = 0; k < 6; k++) {
            double ang = k / 6.0 * Math.PI * 2;
            float bx = (float)Math.cos(ang) * w * 0.7F;
            float bz = (float)Math.sin(ang) * w * 0.7F;
            for (int j = 0; j < 6; j++) {
               float sway = (float)Math.sin(t * 2.0 - j * 0.6 + k) * 0.025F * j;
               float y = 0.02F + j * 0.05F;
               int al = 200 - j * 28;
               box(mt, entry, vc, spin, bx + sway - 0.008F, y, bz - 0.008F, bx + sway + 0.008F, y + 0.045F, bz + 0.008F, (al << 24) | hue & 0xFFFFFF, FULL);
            }
         }
      });
   }

   /** A small lantern bobbing next to you with a flickering flame inside and a little handle. */
   private static void lantern(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      double a = Math.sin(t * 0.3) * 0.7 - 0.6;
      place(m, (float)Math.cos(a) * 0.72F, -0.7F + (float)Math.sin(t * 1.6) * 0.06F, (float)Math.sin(a) * 0.72F);
      sized(m);
      m.mulPose(new Quaternionf().rotateZ((float)Math.sin(t * 1.9) * 0.12F).rotateX((float)Math.cos(t * 1.4) * 0.08F));
      float flick = 0.8F + 0.2F * (float)Math.sin(t * 17.0) * (float)Math.sin(t * 7.3);
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf id = new Quaternionf();
         int metal = 0xFF2E3138;
         box(mt, entry, vc, id, -0.08F, -0.10F, -0.08F, 0.08F, -0.08F, 0.08F, metal, light);
         box(mt, entry, vc, id, -0.08F, 0.08F, -0.08F, 0.08F, 0.10F, 0.08F, metal, light);
         box(mt, entry, vc, id, -0.05F, -0.13F, -0.05F, 0.05F, -0.10F, 0.05F, metal, light);
         for (int i = 0; i < 4; i++) {
            float sx = i % 2 == 0 ? -0.075F : 0.065F;
            float sz = i < 2 ? -0.075F : 0.065F;
            box(mt, entry, vc, id, sx, -0.08F, sz, sx + 0.01F, 0.08F, sz + 0.01F, metal, light);
         }
         // handle
         box(mt, entry, vc, id, -0.04F, -0.20F, -0.008F, 0.04F, -0.185F, 0.008F, metal, light);
         box(mt, entry, vc, id, -0.04F, -0.20F, -0.008F, -0.028F, -0.13F, 0.008F, metal, light);
         box(mt, entry, vc, id, 0.028F, -0.20F, -0.008F, 0.04F, -0.13F, 0.008F, metal, light);
         // flame
         float f = 0.03F * flick;
         box(mt, entry, vc, new Quaternionf().rotateY((float)(t * 3.0)), -f, -0.02F - f * 1.6F, -f, f, 0.05F, f, 0xFFFFD25A, FULL);
         box(mt, entry, vc, id, -f * 0.5F, -0.01F - f, -f * 0.5F, f * 0.5F, 0.04F, f * 0.5F, 0xFFFFFFFF, FULL);
      });
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         Quaternionf id = new Quaternionf();
         box(mt, entry, vc, id, -0.072F, -0.08F, -0.072F, 0.072F, 0.08F, 0.072F, (int)(0x50 * flick) << 24 | 0xFFC25A, FULL);
      });
   }

   /** A comet circling you: a bright head with a fading tail of sparks behind it. */
   private static void comet(PoseStack m, SubmitNodeCollector q, Identifier white, double t) {
      int col = 0xFF000000 | hsv((t * 0.03) % 1.0);
      // read now: the geometry callback runs later, when onCard is already false again
      boolean card = onCard;
      float sz = size;
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = entry.pose();
         for (int i = 0; i < 14; i++) {
            double a = t * 1.1 - i * 0.07;
            // On a Wardrobe card it circles the middle of the card (it ignored onCard and flew outside: empty card).
            float r = card ? 0.2F : 0.95F;
            float x = (float)Math.cos(a) * r;
            float z = (float)Math.sin(a) * r;
            float y = (card ? 0.0F : -1.0F) + (float)Math.sin(a * 2.0) * (card ? 0.06F : 0.25F);
            float s = (i == 0 ? 0.06F : 0.045F * (1.0F - i / 15.0F)) * sz;
            int al = i == 0 ? 255 : 220 - i * 15;
            int c = i == 0 ? 0xFFFFFF : col & 0xFFFFFF;
            Quaternionf spin = new Quaternionf().rotateY((float)(t * 3 + i)).rotateX((float)(t * 2));
            Matrix4f at = new Matrix4f(mt).translate(x, y, z);
            box(at, entry, vc, spin, -s, -s, -s, s, s, s, (al << 24) | c, FULL);
            if (i == 0) {
               float g = s * 1.5F;
               box(at, entry, vc, spin, -g, -g, -g, g, g, g, (0x30 << 24) | col & 0xFFFFFF, FULL);
            }
         }
      });
   }

   /** A tiny robot cube that hops along next to you, with a screen face that blinks. */
   private static void cube(PoseStack m, SubmitNodeCollector q, Identifier white, int light, double t) {
      double hop = Math.abs(Math.sin(t * 2.6));
      place(m, 0.62F, 0.62F - (float)hop * 0.22F, -0.05F);
      sized(m);
      m.mulPose(new Quaternionf().rotateY(0.35F + (float)Math.sin(t * 0.5) * 0.3F));
      float squash = hop < 0.15 ? 0.85F : 1.0F;
      boolean blink = (t % 3.3) < 0.1;
      boxes(m, q, white, (entry, vc) -> {
         Matrix4f mt = new Matrix4f(entry.pose()).scale(1.0F, squash, 1.0F);
         Quaternionf id = new Quaternionf();
         box(mt, entry, vc, id, -0.11F, -0.22F, -0.11F, 0.11F, 0.0F, 0.11F, 0xFFE9ECF2, light);
         box(mt, entry, vc, id, -0.085F, -0.19F, -0.115F, 0.085F, -0.06F, -0.11F, 0xFF151821, light);
         float eh = blink ? 0.005F : 0.03F;
         box(mt, entry, vc, id, -0.06F, -0.14F - eh / 2, -0.118F, -0.03F, -0.14F + eh / 2, -0.115F, 0xFF4CF3FF, FULL);
         box(mt, entry, vc, id, 0.03F, -0.14F - eh / 2, -0.118F, 0.06F, -0.14F + eh / 2, -0.115F, 0xFF4CF3FF, FULL);
         box(mt, entry, vc, id, -0.025F, -0.095F, -0.118F, 0.025F, -0.085F, -0.115F, 0xFF4CF3FF, FULL);
         // antenna with a blinking tip
         box(mt, entry, vc, id, -0.006F, -0.30F, -0.006F, 0.006F, -0.22F, 0.006F, 0xFF8A919E, light);
         boolean on = (int)(t * 2.0) % 2 == 0;
         box(mt, entry, vc, id, -0.018F, -0.33F, -0.018F, 0.018F, -0.297F, 0.018F, on ? 0xFFFF4D6A : 0xFF5A1A24, on ? FULL : light);
         // feet
         box(mt, entry, vc, id, -0.09F, 0.0F, -0.05F, -0.03F, 0.03F, 0.06F, 0xFF8A919E, light);
         box(mt, entry, vc, id, 0.03F, 0.0F, -0.05F, 0.09F, 0.03F, 0.06F, 0xFF8A919E, light);
      });
   }

   // --- drawing helpers --------------------------------------------------------------------------

   private interface Geometry {
      void draw(PoseStack.Pose entry, VertexConsumer vc);
   }

   private static void boxes(PoseStack m, SubmitNodeCollector q, Identifier white, Geometry g) {
      int tint = curTint;
      q.submitCustomGeometry(m, RenderTypes.entityTranslucent(white), (e, vc) -> tinted(tint, () -> g.draw(e, vc)));
   }

   /** Runs a drawing callback with a tint (the callbacks run later, when the frame is drawn). */
   static void tinted(int tint, Runnable draw) {
      TINT = tint;
      try {
         draw.run();
      } finally {
         TINT = -1;
      }
   }

   static int hsv(double h) {
      return java.awt.Color.HSBtoRGB((float)h, 0.75F, 1.0F) & 0xFFFFFF;
   }

   /** A box (rotated by rot around the origin), faces shaded like daylight: top bright, bottom dark. */
   static void box(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, Quaternionf rot, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light) {
      float[][] c = {
         {x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
         {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}
      };
      org.joml.Vector3f[] v = new org.joml.Vector3f[8];
      for (int i = 0; i < 8; i++) {
         v[i] = rot.transform(new org.joml.Vector3f(c[i][0], c[i][1], c[i][2]));
      }

      // Model y points down: the face at y0 is the top.
      int[][] faces = {{0, 1, 5, 4}, {3, 7, 6, 2}, {0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}};
      float[] shade = {1.0F, 0.55F, 0.8F, 0.8F, 0.7F, 0.7F};
      for (int f = 0; f < 6; f++) {
         quad(m, e, vc, v[faces[f][0]], v[faces[f][1]], v[faces[f][2]], v[faces[f][3]], argb, (light == FULL || UP_NORMALS) && !BLOCKY ? 1.0F : shade[f], light);
      }
   }

   static void quad(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, org.joml.Vector3f a, org.joml.Vector3f b, org.joml.Vector3f c, org.joml.Vector3f d, int argb, float shade, int light) {
      if (TINT >= 0) {
         argb = Extras.colorize(argb, TINT);
      }

      float r = (argb >> 16 & 255) / 255.0F * shade;
      float g = (argb >> 8 & 255) / 255.0F * shade;
      float bl = (argb & 255) / 255.0F * shade;
      float al = (argb >>> 24) / 255.0F;
      org.joml.Vector3f n = new org.joml.Vector3f(b).sub(a).cross(new org.joml.Vector3f(c).sub(a));
      if (n.lengthSquared() > 0) {
         n.normalize();
      }

      if (UP_NORMALS) {
         n.set(0.0F, 1.0F, 0.0F);
      }

      org.joml.Vector3f[] pts = {a, b, c, d};
      for (int pass = 0; pass < 2; pass++) {
         for (int k = 0; k < 4; k++) {
            org.joml.Vector3f p = pts[pass == 0 ? k : 3 - k];
            int corner = pass == 0 ? k : 3 - k;
            vc.addVertex(m, p.x, p.y, p.z).setColor(r, g, bl, al).setUv(BLOCKY ? U[corner] : 0.5F, BLOCKY ? V[corner] : 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
               .setNormal(e, pass == 0 || UP_NORMALS ? n.x : -n.x, pass == 0 || UP_NORMALS ? n.y : -n.y, pass == 0 || UP_NORMALS ? n.z : -n.z);
         }
      }
   }

   /** A see-through frustum from (0, y0) down to (0, y1): the tractor beam. */
   static void cone(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float r0, float r1, float y0, float y1, int argb) {
      if (BLOCKY) {
         // Stacked square slabs, one pixel (1/16 block) finer at a time, like a staircase pyramid.
         float h = y1 - y0;
         int steps = Math.max(1, Math.min(32, Math.round(Math.abs(h) / 0.125F)));
         for (int i = 0; i < steps; i++) {
            float ya = y0 + h * i / steps;
            float yb = y0 + h * (i + 1) / steps;
            float r = Math.max(1.0F / 32.0F, Math.round((r0 + (r1 - r0) * (i + 0.5F) / steps) * 16.0F) / 16.0F);
            box(m, e, vc, NO_TURN, -r, Math.min(ya, yb), -r, r, Math.max(ya, yb), r, argb, FULL);
         }

         return;
      }

      int sides = 12;
      for (int i = 0; i < sides; i++) {
         double a0 = i / (double)sides * Math.PI * 2;
         double a1 = (i + 1) / (double)sides * Math.PI * 2;
         org.joml.Vector3f p0 = new org.joml.Vector3f((float)Math.cos(a0) * r0, y0, (float)Math.sin(a0) * r0);
         org.joml.Vector3f p1 = new org.joml.Vector3f((float)Math.cos(a1) * r0, y0, (float)Math.sin(a1) * r0);
         org.joml.Vector3f p2 = new org.joml.Vector3f((float)Math.cos(a1) * r1, y1, (float)Math.sin(a1) * r1);
         org.joml.Vector3f p3 = new org.joml.Vector3f((float)Math.cos(a0) * r1, y1, (float)Math.sin(a0) * r1);
         quad(m, e, vc, p0, p1, p2, p3, argb, 1.0F, FULL);
      }
   }

   private static void disc(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float r, float y, int argb) {
      ring(m, e, vc, 0.0F, r, argb, y);
   }

   private static void ring(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float r0, float r1, int argb) {
      ring(m, e, vc, r0, r1, argb, 0.0F);
   }

   static void ring(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float r0, float r1, int argb, float y) {
      if (BLOCKY) {
         // Flat tiles on a grid (whole 1/16 steps) wherever the ring lies: a pixelated circle.
         float g = Math.max(1.0F, Math.round(r1 / 10.0F * 16.0F)) / 16.0F;
         int n = (int)Math.ceil(r1 / g);
         for (int ix = -n; ix <= n; ix++) {
            for (int iz = -n; iz <= n; iz++) {
               float x = ix * g;
               float z = iz * g;
               float d = (float)Math.sqrt(x * x + z * z);
               if (d <= r1 + g * 0.5F && d >= r0 - g * 0.5F) {
                  box(m, e, vc, NO_TURN, x - g / 2, y, z - g / 2, x + g / 2, y + g * 0.35F, z + g / 2, argb, FULL);
               }
            }
         }

         return;
      }

      int sides = 20;
      for (int i = 0; i < sides; i++) {
         double a0 = i / (double)sides * Math.PI * 2;
         double a1 = (i + 1) / (double)sides * Math.PI * 2;
         org.joml.Vector3f p0 = new org.joml.Vector3f((float)Math.cos(a0) * r0, y, (float)Math.sin(a0) * r0);
         org.joml.Vector3f p1 = new org.joml.Vector3f((float)Math.cos(a1) * r0, y, (float)Math.sin(a1) * r0);
         org.joml.Vector3f p2 = new org.joml.Vector3f((float)Math.cos(a1) * r1, y, (float)Math.sin(a1) * r1);
         org.joml.Vector3f p3 = new org.joml.Vector3f((float)Math.cos(a0) * r1, y, (float)Math.sin(a0) * r1);
         quad(m, e, vc, p0, p1, p2, p3, argb, 1.0F, FULL);
      }
   }
}
