package com.astra;

import static com.astra.WorldFx.alpha;
import static com.astra.WorldFx.bar;
import static com.astra.WorldFx.cube;
import static com.astra.WorldFx.fade;
import static com.astra.WorldFx.lighter;
import static com.astra.WorldFx.rnd;
import static com.astra.WorldFx.sphere;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Trails page extras, drawn as glowing geometry like the other world effects: four more kill effects
 * (Kill Popup, Snap, Rocket, Tornado) and six more mace smash styles (Crater, Anime, Gravity, Shatter,
 * Impact, Damage). Same space as WorldFx: y up, the origin at the feet / where the mace landed.
 */
final class WorldFx4 {
   private static final Quaternionf NONE = new Quaternionf();
   private static final Vector3f TMP = new Vector3f();
   private static int streak;
   private static long lastKill;

   private WorldFx4() {
   }

   /** Kill streak for the Kill Popup: kills within ten seconds of each other count up. */
   static int nextStreak() {
      long now = System.currentTimeMillis();
      streak = now - lastKill < 10_000L ? streak + 1 : 1;
      lastKill = now;
      return streak;
   }

   static void draw(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      switch (f.kind()) {
         case "popup" -> popup(f, t, s, m, e, vc);
         case "snap" -> snap(f, t, s, m, e, vc);
         case "rocket" -> rocket(f, t, s, m, e, vc);
         case "tornado" -> tornado(f, t, s, m, e, vc);
         case "mace_crater" -> crater(f, t, s, m, e, vc);
         case "mace_anime" -> anime(f, t, s, m, e, vc);
         case "mace_gravity" -> gravity(f, t, s, m, e, vc);
         case "mace_shatter" -> shatter(f, t, s, m, e, vc);
         case "mace_impact" -> impact(f, t, s, m, e, vc);
         case "mace_damage" -> damage(f, t, s, m, e, vc);
         default -> BeamKillFx.draw(f, t, s, m, e, vc);
      }
   }

   private static float size(WorldFx.Fx f) {
      return (f.height() > 0.5F ? 1.5F : 1.0F) * Effects.maceSize / 100.0F;
   }

   private static float smooth(float s, float a, float b) {
      float k = Math.max(0.0F, Math.min(1.0F, (s - a) / (b - a)));
      return k * k * (3.0F - 2.0F * k);
   }

   private static void box(Matrix4f g, PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
      Companions.box(g, e, vc, NONE, x0, y0, z0, x1, y1, z1, argb, Companions.FULL);
   }

   /** Turns the effect to face the camera (horizontally). */
   private static float faceCamera() {
      var cam = Minecraft.getInstance().gameRenderer.getLevelRenderState().cameraRenderState;
      cam.orientation.transform(0.0F, 0.0F, -1.0F, TMP);
      return (float)Math.atan2(-TMP.x, -TMP.z);
   }

   // --- stroke font (digits, K I L + x) ----------------------------------------------------------

   private static String glyph(char c) {
      return switch (c) {
         case '0' -> "0020202424040400";
         case '1' -> "1014";
         case '2' -> "04242422220202000020";
         case '3' -> "042424200222" + "0020";
         case '4' -> "04020222" + "2420";
         case '5' -> "24040402" + "0222" + "2220" + "2000";
         case '6' -> "24040400" + "0222" + "2220" + "0020";
         case '7' -> "04242420";
         case '8' -> "0020202424040400" + "0222";
         case '9' -> "0424" + "0402" + "2420" + "0222" + "0020";
         case 'K' -> "00042402" + "0220";
         case 'I' -> "04241014" + "0020";
         case 'L' -> "04000020";
         case '+' -> "02221113";
         case 'x' -> "00240420";
         default -> "";
      };
   }

   /** Writes the text centred on the origin in the x/y plane (one cell = `cell` blocks). */
   private static void text(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, String str, float cell, int argb) {
      float total = str.length() * 3 * cell - cell;
      float x0 = -total / 2.0F;
      for (int i = 0; i < str.length(); i++) {
         String g = glyph(str.charAt(i));
         float ox = x0 + i * 3 * cell;
         for (int k = 0; k + 3 < g.length(); k += 4) {
            float ax = ox + (g.charAt(k) - '0') * cell;
            float ay = (g.charAt(k + 1) - '0') * cell - 2 * cell;
            float bx = ox + (g.charAt(k + 2) - '0') * cell;
            float by = (g.charAt(k + 3) - '0') * cell - 2 * cell;
            bar(m, e, vc, new Vector3f(ax, ay, 0), new Vector3f(bx, by, 0), cell * 0.32F, argb);
         }
      }
   }

   /** The text with a dark drop shadow behind it. */
   private static void label(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, String str, float cell, int argb, float a) {
      text(new Matrix4f(m).translate(cell * 0.18F, -cell * 0.18F, -cell * 0.4F), e, vc, str, cell, alpha(0xFF0A0A12, a * 0.8F));
      text(m, e, vc, str, cell, alpha(argb, a));
   }

   // --- kill effects -----------------------------------------------------------------------------

   /** "KILL" pops up over the spot, bounces in, floats up and fades; "xN" below it on a streak. */
   private static void popup(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.06F, 0.3F);
      float pop = smooth(s, 0.0F, 0.18F);
      float over = 1.0F + 0.25F * (float)Math.sin(Math.min(1.0F, s / 0.35F) * Math.PI);
      float rise = f.height() + 0.45F + s * 0.35F;
      Matrix4f g = new Matrix4f(m).translate(0, rise, 0).rotateY(faceCamera()).scale(pop * over);
      label(g, e, vc, "KILL", 0.13F, lighter(f.col(), 0.6F), a);
      int n = Math.round(f.yaw());
      if (n >= 2) {
         label(new Matrix4f(g).translate(0, -0.55F, 0), e, vc, "x" + n, 0.09F, 0xFFFFFFFF, a);
      }
   }

   /** The body breaks into blocks that drift away like dust. */
   private static void snap(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float h = Math.max(1.0F, f.height());
      float c = 0.15F;
      float yaw = (float)Math.toRadians(-f.yaw());
      Matrix4f g = new Matrix4f(m).rotateY(yaw);
      int idx = 0;
      for (float y = c / 2; y < h; y += c) {
         float yy = y / h;
         float x0;
         float x1;
         float z;
         if (yy > 0.82F) {
            x0 = -0.25F;
            x1 = 0.25F;
            z = 0.25F;
         } else if (yy > 0.42F) {
            x0 = yy > 0.5F ? -0.5F : -0.25F;
            x1 = yy > 0.5F ? 0.5F : 0.25F;
            z = 0.125F;
         } else {
            x0 = -0.25F;
            x1 = 0.25F;
            z = 0.125F;
         }

         for (float x = x0 + c / 2; x < x1; x += c) {
            if (yy <= 0.42F && Math.abs(x) < 0.02F) {
               continue;
            }

            for (float zz = -z + c / 2; zz < z; zz += c) {
               idx++;
               float delay = 0.35F + (x + 0.5F) * 0.5F + (y / h) * 0.25F + rnd(f.seed(), idx, 0) * 0.4F;
               float k = Math.max(0.0F, Math.min(1.0F, (s - delay) / 1.0F));
               float ease = k * k;
               float px = x + (1.6F + rnd(f.seed(), idx, 1)) * ease;
               float py = y + (0.4F + rnd(f.seed(), idx, 2) * 0.9F) * ease;
               float pz = zz + (rnd(f.seed(), idx, 3) - 0.5F) * 1.2F * ease;
               float sz = c * 0.5F * (1.0F - k * 0.6F);
               float al = (1.0F - k * k) * fade(t, 0.02F, 0.1F);
               int col = idx % 5 == 0 ? lighter(f.col(), 0.5F) : f.col();
               cube(g, e, vc, new Quaternionf().rotateXYZ(k * 4 + idx, k * 3, 0), px, py, pz, sz, alpha(col, al));
            }
         }
      }
   }

   /** A rocket shakes, then takes off with a fiery tail and a trail of smoke. */
   private static void rocket(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.03F, 0.2F);
      float launch = Math.max(0.0F, s - 0.35F);
      float y = 0.05F + launch * launch * 9.0F;
      float shake = s < 0.35F ? (float)Math.sin(s * 90.0F) * 0.02F : 0.0F;
      Matrix4f g = new Matrix4f(m).translate(shake, y, 0);
      int body = f.col();
      Companions.cone(g, e, vc, 0.17F, 0.17F, 0.0F, 0.75F, alpha(body, a));
      Companions.cone(g, e, vc, 0.17F, 0.0F, 0.75F, 1.15F, alpha(0xFFFFFFFF, a));
      Companions.cone(g, e, vc, 0.18F, 0.18F, 0.45F, 0.55F, alpha(0xFF202028, a));
      for (int i = 0; i < 4; i++) {
         Matrix4f fin = new Matrix4f(g).rotateY(i * 1.5708F);
         box(fin, e, vc, 0.15F, -0.08F, -0.02F, 0.38F, 0.28F, 0.02F, alpha(lighter(body, 0.3F), a));
      }

      if (launch > 0.0F) {
         float fl = 0.6F + 0.4F * (int)(s * 30 % 2);
         Companions.cone(g, e, vc, 0.14F, 0.0F, 0.0F, -0.9F * fl - launch * 0.8F, alpha(0xFFFF9A2A, a * 0.9F));
         Companions.cone(g, e, vc, 0.08F, 0.0F, 0.0F, -0.6F * fl - launch * 0.5F, alpha(0xFFFFF0A0, a));
         for (int i = 1; i < 18; i++) {
            float py = y - i * 0.55F;
            if (py < 0.05F) {
               break;
            }

            float sx = (rnd(f.seed(), i, 0) - 0.5F) * 0.25F * i * 0.3F;
            float sz = (rnd(f.seed(), i, 1) - 0.5F) * 0.25F * i * 0.3F;
            float fadeSmoke = 1.0F - i / 18.0F;
            cube(m, e, vc, NONE, sx, py, sz, 0.12F + i * 0.015F, alpha(i < 5 ? 0xFFFFB347 : 0xFFD8D8DE, a * fadeSmoke * 0.7F));
         }
      }

      if (s < 0.4F) {
         Companions.ring(m, e, vc, 0.2F, 0.5F + s * 1.5F, alpha(0xFFE8E8EE, (0.4F - s) * 1.2F), 0.02F);
      }
   }

   /** A spinning funnel of blocks that grows, whirls and thins out. */
   private static void tornado(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.15F, 0.3F);
      float grow = smooth(s, 0.0F, 0.6F);
      int layers = 16;
      for (int i = 0; i < layers; i++) {
         float y = i * 0.3F * grow;
         float r = (0.2F + i * 0.1F) * grow;
         float spin = s * 7.0F - i * 0.45F;
         for (int k = 0; k < 5; k++) {
            float ang = spin + k * 1.2566F;
            float px = (float)Math.cos(ang) * r + (float)Math.sin(s * 1.5F) * 0.15F * i / layers;
            float pz = (float)Math.sin(ang) * r;
            int col = (i + k) % 3 == 0 ? lighter(f.col(), 0.55F) : f.col();
            cube(m, e, vc, new Quaternionf().rotateY(ang), px, y + 0.1F, pz, 0.07F + i * 0.006F, alpha(col, a * (1.0F - i / (layers + 4.0F))));
         }
      }

      for (int i = 0; i < 10; i++) {
         float ang = s * 5.0F + i * 0.63F;
         float r = 0.6F + rnd(f.seed(), i, 0) * 1.2F;
         float y = (s * 1.4F + rnd(f.seed(), i, 1) * 3.0F) % 4.0F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 5 + i, s * 3, 0), (float)Math.cos(ang) * r, y, (float)Math.sin(ang) * r, 0.05F, alpha(0xFF8A7A66, a));
      }

      Companions.ring(m, e, vc, 0.0F, 0.9F * grow, alpha(f.col(), a * 0.3F), 0.03F);
   }

   // --- mace styles ------------------------------------------------------------------------------

   /** Crater: a dark pit with a raised rim, chunks of ground flying up and a ring of dust. */
   private static void crater(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float a = 1 - t;
      float grow = 1 - (1 - Math.min(1.0F, s / 0.18F)) * (1 - Math.min(1.0F, s / 0.18F));
      Companions.ring(m, e, vc, 0.0F, 0.95F * size * grow, alpha(0xFF1E140E, 0.75F * Math.min(1.0F, a * 2.0F)), 0.02F);
      Companions.ring(m, e, vc, 0.95F * size * grow, 1.25F * size * grow, alpha(f.col(), a * 0.7F), 0.04F);
      for (int i = 0; i < 10; i++) {
         double ang = i * Math.PI * 2 / 10 + rnd(f.seed(), i, 0) * 0.3;
         float rr = 1.1F * size * grow;
         Matrix4f at = new Matrix4f(m).translate((float)Math.cos(ang) * rr, 0, (float)Math.sin(ang) * rr)
            .rotate(0.45F, new Vector3f((float)Math.sin(ang), 0, -(float)Math.cos(ang)));
         Companions.cone(at, e, vc, 0.16F * size, 0.0F, 0, 0.35F * size * grow, alpha(0xFF5B4030, a));
      }

      for (int i = 0; i < 14; i++) {
         double ang = rnd(f.seed(), i, 1) * Math.PI * 2;
         float sp = (0.8F + rnd(f.seed(), i, 2) * 1.6F) * size;
         float vy = 3.0F + rnd(f.seed(), i, 3) * 3.0F;
         float y = Math.max(0.06F, vy * s - 9.0F * s * s);
         int col = i % 3 == 0 ? 0xFF7A5A3E : 0xFF4E3A2A;
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 7 + i, s * 5, 0), (float)Math.cos(ang) * sp * s, y, (float)Math.sin(ang) * sp * s, 0.06F + rnd(f.seed(), i, 4) * 0.05F, alpha(col, a));
      }

      Companions.ring(m, e, vc, 1.3F * size * grow, 1.9F * size * grow + s, alpha(0xFFB8B0A8, a * 0.25F), 0.1F);
   }

   /** Anime impact: a white flash, speed lines shooting out in all directions and a crack of rings. */
   private static void anime(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float a = 1 - t;
      if (s < 0.14F) {
         float k = 1.0F - s / 0.14F;
         sphere(m, e, vc, 0.5F * size, (0.5F + (1 - k) * 0.8F) * size, alpha(0xFFFFFFFF, k * 0.8F));
      }

      float r0 = (0.3F + t * 1.0F) * size;
      float r1 = (0.9F + t * 3.2F) * size;
      for (int i = 0; i < 22; i++) {
         double yaw = i * Math.PI * 2 / 22 + rnd(f.seed(), i, 0) * 0.2;
         double pitch = (rnd(f.seed(), i, 1) - 0.25) * 1.2;
         float len = 0.5F + rnd(f.seed(), i, 2) * 0.9F;
         Vector3f d = new Vector3f((float)(Math.cos(yaw) * Math.cos(pitch)), (float)Math.sin(pitch) * 0.8F + 0.1F, (float)(Math.sin(yaw) * Math.cos(pitch)));
         Vector3f p0 = new Vector3f(d).mul(r0).add(0, 0.4F * size, 0);
         Vector3f p1 = new Vector3f(d).mul(Math.min(r1, r0 + len * size * 1.6F)).add(0, 0.4F * size, 0);
         bar(m, e, vc, p0, p1, 0.025F * size, alpha(0xFFFFFFFF, a));
         bar(m, e, vc, p0, p1, 0.06F * size, alpha(f.col(), a * 0.35F));
      }

      float p = 1 - (1 - t) * (1 - t);
      Companions.ring(m, e, vc, (0.2F + p * 2.2F) * size, (0.3F + p * 2.4F) * size, alpha(0xFFFFFFFF, a * 0.9F), 0.05F);
      Companions.ring(m, e, vc, (0.1F + p * 1.4F) * size, (0.2F + p * 1.5F) * size, alpha(f.col(), a * 0.7F), 0.06F);
      for (int i = 0; i < 6; i++) {
         double ang = i * Math.PI / 3 + rnd(f.seed(), i, 3) * 0.5;
         Vector3f end = new Vector3f((float)Math.cos(ang), 0.0F, (float)Math.sin(ang)).mul((0.8F + p * 1.8F) * size).add(0, 0.05F, 0);
         bar(m, e, vc, new Vector3f(0, 0.05F, 0), end, 0.02F, alpha(0xFF15151C, a));
      }
   }

   /** Gravity pulse: rings squeeze in, then burst out; blocks are sucked up and thrown. */
   private static void gravity(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float a = 1 - t * t;
      float in = Math.min(1.0F, t / 0.45F);
      float out = Math.max(0.0F, (t - 0.45F) / 0.55F);
      for (int i = 0; i < 3; i++) {
         float base = (2.6F - i * 0.55F) * size;
         float r = out > 0 ? (0.4F + out * (2.4F + i * 0.5F)) * size : base * (1 - in) + 0.4F * size * in;
         Companions.ring(m, e, vc, r * 0.9F, r, alpha(i == 0 ? 0xFFFFFFFF : f.col(), a * (0.8F - i * 0.2F)), 0.04F + i * 0.1F);
      }

      Companions.ring(m, e, vc, 0, (0.6F + 0.3F * (float)Math.sin(s * 14)) * size * (1 - out), alpha(0xFF0A0614, 0.7F * a), 0.03F);
      for (int i = 0; i < 16; i++) {
         float ang = rnd(f.seed(), i, 0) * 6.2832F + s * 3.0F;
         float r0 = (1.2F + rnd(f.seed(), i, 1) * 1.6F) * size;
         float r = out > 0 ? 0.3F * size + out * r0 * 1.6F : r0 * (1 - in) + 0.3F * size * in;
         float y = 0.15F + (out > 0 ? out * 1.6F * (1 - out) * 2.0F : in * 1.2F);
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 5 + i, s * 3, 0), (float)Math.cos(ang) * r, y, (float)Math.sin(ang) * r, 0.05F, alpha(i % 2 == 0 ? lighter(f.col(), 0.4F) : f.col(), a));
      }
   }

   /** Glass shatter: translucent shards burst out over a cracked, glowing disc. */
   private static void shatter(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float a = 1 - t;
      int glass = lighter(f.col(), 0.55F);
      Companions.ring(m, e, vc, 0, 1.3F * size, alpha(f.col(), a * 0.18F), 0.02F);
      for (int i = 0; i < 9; i++) {
         double ang = i * Math.PI * 2 / 9 + rnd(f.seed(), i, 0) * 0.4;
         float len = (0.8F + rnd(f.seed(), i, 1) * 1.1F) * size * Math.min(1.0F, s / 0.12F);
         bar(m, e, vc, new Vector3f(0, 0.03F, 0), new Vector3f((float)Math.cos(ang) * len, 0.03F, (float)Math.sin(ang) * len), 0.012F, alpha(0xFFFFFFFF, a));
      }

      for (int i = 0; i < 18; i++) {
         double ang = rnd(f.seed(), i, 2) * Math.PI * 2;
         float sp = (0.9F + rnd(f.seed(), i, 3) * 1.8F) * size;
         float vy = 2.0F + rnd(f.seed(), i, 4) * 3.2F;
         float y = Math.max(0.05F, vy * s - 7.5F * s * s);
         float w = 0.07F + rnd(f.seed(), i, 5) * 0.1F;
         Matrix4f at = new Matrix4f(m).translate((float)Math.cos(ang) * sp * s, y, (float)Math.sin(ang) * sp * s);
         Quaternionf q = new Quaternionf().rotateXYZ(s * (6 + i % 4), s * 4 + i, s * 3);
         Companions.box(at, e, vc, q, -w, -0.012F, -w * 0.7F, w, 0.012F, w * 0.7F, alpha(i % 3 == 0 ? 0xFFFFFFFF : glass, a * 0.75F), Companions.FULL);
      }
   }

   /** Impact: a fiery rock slams down, then a fireball and a smoke column rise. */
   private static void impact(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float hit = 0.28F;
      if (s < hit) {
         float k = s / hit;
         float y = 7.0F * (1 - k * k);
         sphere(m, e, vc, y + 0.4F, 0.4F * size, alpha(0xFFFF7A1A, 1.0F));
         sphere(m, e, vc, y + 0.4F, 0.26F * size, alpha(0xFFFFE08A, 1.0F));
         for (int i = 1; i < 7; i++) {
            sphere(m, e, vc, y + 0.4F + i * 0.55F, (0.34F - i * 0.04F) * size, alpha(0xFFFF9A2A, (1 - i / 7.0F) * 0.6F));
         }

         return;
      }

      float q = (s - hit) / (f.seconds() - hit);
      float a = 1 - q;
      float p = 1 - (1 - q) * (1 - q);
      sphere(m, e, vc, 0.0F, (0.4F + p * 1.6F) * size, alpha(0xFFFF8A1F, a * 0.45F));
      sphere(m, e, vc, 0.0F, (0.2F + p * 0.9F) * size, alpha(0xFFFFEAA0, a * 0.7F));
      Companions.ring(m, e, vc, p * 2.3F * size, (0.2F + p * 2.5F) * size, alpha(f.col(), a * 0.8F), 0.05F);
      for (int i = 0; i < 6; i++) {
         float y = 0.3F + p * (0.8F + i * 0.45F);
         Companions.cone(m, e, vc, (0.3F + i * 0.05F) * size, (0.38F + i * 0.06F) * size, y, y + 0.28F, alpha(0xFF3A3A40, a * 0.45F));
      }

      for (int i = 0; i < 12; i++) {
         double ang = rnd(f.seed(), i, 0) * Math.PI * 2;
         float sp = (0.8F + rnd(f.seed(), i, 1) * 1.6F) * size;
         float vy = 3.0F + rnd(f.seed(), i, 2) * 3.0F;
         float ss = s - hit;
         float y = Math.max(0.05F, vy * ss - 9.0F * ss * ss);
         cube(m, e, vc, new Quaternionf().rotateXYZ(ss * 6 + i, ss * 4, 0), (float)Math.cos(ang) * sp * ss, y, (float)Math.sin(ang) * sp * ss, 0.05F, alpha(i % 2 == 0 ? 0xFFFF8A1F : 0xFF3A3A40, a));
      }
   }

   /** Damage number: a big number pops over the impact, floats up and fades. */
   private static void damage(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = size(f);
      float a = fade(t, 0.06F, 0.35F);
      float pop = smooth(s, 0.0F, 0.15F) * (1.0F + 0.3F * (float)Math.sin(Math.min(1.0F, s / 0.3F) * Math.PI));
      Matrix4f g = new Matrix4f(m).translate(0, 1.1F + s * 0.9F, 0).rotateY(faceCamera()).scale(pop * size);
      label(g, e, vc, String.valueOf(Math.max(1, Math.round(f.yaw()))), 0.17F, f.height() > 0.5F ? lighter(f.col(), 0.3F) : 0xFFFFFFFF, a);
   }
}
