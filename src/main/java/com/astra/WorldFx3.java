package com.astra;

import static com.astra.WorldFx.alpha;
import static com.astra.WorldFx.bar;
import static com.astra.WorldFx.cube;
import static com.astra.WorldFx.rnd;
import static com.astra.WorldFx.sphere;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * More kill effects: Drone, Stone Statue, Withering, Soul, Angel Wings, Glitch, Ashes, Anvil.
 * Same space as WorldFx: y up, origin at the victim's feet.
 */
final class WorldFx3 {
   private static final int FULL = WorldFx.FULL;
   private static final Quaternionf NONE = new Quaternionf();

   private WorldFx3() {
   }

   static void draw(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      switch (f.kind()) {
         case "drone" -> drone(f, t, s, m, e, vc);
         case "stone_statue" -> statue(f, t, s, m, e, vc);
         case "withering" -> withering(f, t, s, m, e, vc);
         case "soul" -> soul(f, t, s, m, e, vc);
         case "wings" -> wings(f, t, s, m, e, vc);
         case "glitch" -> glitch(f, t, s, m, e, vc);
         case "ashes" -> ashes(f, t, s, m, e, vc);
         case "anvil" -> anvil(f, t, s, m, e, vc);
         default -> WorldFx4.draw(f, t, s, m, e, vc);
      }
   }

   private static void box(Matrix4f g, PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
      Companions.box(g, e, vc, NONE, x0, y0, z0, x1, y1, z1, argb, FULL);
   }

   private static float smooth(float s, float a, float b) {
      float k = Math.max(0.0F, Math.min(1.0F, (s - a) / (b - a)));
      return k * k * (3.0F - 2.0F * k);
   }

   /** A blocky standing humanoid (feet at y=0), tinted. */
   private static void body(Matrix4f g, PoseStack.Pose e, VertexConsumer vc, int main, int skin, float a) {
      int c = alpha(main, a);
      int sk = alpha(skin, a);
      box(g, e, vc, -0.25F, 0.0F, -0.125F, 0.0F, 0.75F, 0.125F, c);
      box(g, e, vc, 0.0F, 0.0F, -0.125F, 0.25F, 0.75F, 0.125F, c);
      box(g, e, vc, -0.25F, 0.75F, -0.125F, 0.25F, 1.5F, 0.125F, c);
      box(g, e, vc, -0.5F, 0.75F, -0.125F, -0.25F, 1.5F, 0.125F, c);
      box(g, e, vc, 0.25F, 0.75F, -0.125F, 0.5F, 1.5F, 0.125F, c);
      box(g, e, vc, -0.25F, 1.5F, -0.25F, 0.25F, 2.0F, 0.25F, sk);
   }

   /** A drone hovers over them and abducts them in a beam; they shrink away upwards. */
   private static void drone(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float arrive = smooth(s, 0.0F, 0.6F);
      float lift = smooth(s, 0.9F, 2.4F);
      float leave = smooth(s, 2.5F, 3.2F);
      float dy = 6.0F - arrive * 3.4F + leave * 8.0F;
      float bob = (float)Math.sin(s * 5.0F) * 0.06F;
      Matrix4f d = new Matrix4f(m).translate(0.0F, dy + bob, 0.0F).rotateY(s * 0.8F);
      int hull = 0xFF2A2D35;
      box(d, e, vc, -0.35F, -0.1F, -0.35F, 0.35F, 0.12F, 0.35F, hull);
      box(d, e, vc, -0.2F, 0.12F, -0.2F, 0.2F, 0.22F, 0.2F, 0xFF3C4150);
      box(d, e, vc, -0.07F, -0.16F, -0.07F, 0.07F, -0.1F, 0.07F, alpha(0xFF6CFFB0, 0.9F));
      for (int i = 0; i < 4; i++) {
         double ang = Math.PI / 4 + i * Math.PI / 2;
         float ax = (float)Math.cos(ang) * 0.62F;
         float az = (float)Math.sin(ang) * 0.62F;
         bar(d, e, vc, new Vector3f(0, 0.02F, 0), new Vector3f(ax, 0.02F, az), 0.03F, hull);
         Matrix4f rot = new Matrix4f(d).translate(ax, 0.1F, az).rotateY(s * 60.0F + i);
         box(rot, e, vc, -0.3F, 0.0F, -0.025F, 0.3F, 0.012F, 0.025F, alpha(0xFFB8BEC8, 0.7F));
         box(rot, e, vc, -0.025F, 0.0F, -0.3F, 0.025F, 0.012F, 0.3F, alpha(0xFFB8BEC8, 0.7F));
         cube(d, e, vc, NONE, ax, -0.02F, az, 0.03F, alpha(i % 2 == 0 ? 0xFFFF4040 : 0xFF40FF70, 0.9F + 0.1F * (float)Math.sin(s * 14.0F)));
      }

      // Beam, widening to the ground.
      float beam = Math.min(1.0F, Math.max(0.0F, (s - 0.5F) / 0.3F)) * (1.0F - leave);
      if (beam > 0.01F) {
         Companions.cone(m, e, vc, 0.18F, 0.62F, dy - 0.16F, 0.02F, alpha(0xFF6CFFB0, 0.22F * beam));
         Companions.cone(m, e, vc, 0.1F, 0.4F, dy - 0.16F, 0.02F, alpha(0xFFE6FFF2, 0.2F * beam));
         Companions.ring(m, e, vc, 0.0F, 0.75F, alpha(0xFF6CFFB0, 0.35F * beam), 0.02F);
      }

      // The victim, floating up and shrinking.
      float sc = 1.0F - lift * 0.85F;
      if (sc > 0.16F) {
         float y = lift * (dy - 0.9F);
         Matrix4f g = new Matrix4f(m).translate(0.0F, y, 0.0F).rotateY(lift * 5.0F).scale(sc);
         body(g, e, vc, 0xFF7D8696, 0xFFD9B79A, 0.85F - 0.3F * lift);
      }
   }

   /** Turns to grey stone, cracks run over it, then it crumbles into rubble. */
   private static void statue(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float crumble = 1.9F;
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw()));
      if (s < crumble) {
         float grow = Math.min(1.0F, s / 0.7F);
         float shake = s > 1.3F ? (float)Math.sin(s * 70.0F) * 0.025F * (s - 1.3F) * 1.7F : 0.0F;
         Matrix4f b = new Matrix4f(g).translate(shake, 0, 0);
         body(b, e, vc, 0xFF8A8D93, 0xFF9A9DA3, 0.5F + 0.5F * grow);
         box(b, e, vc, -0.26F, 0.0F, -0.126F, 0.26F, 0.75F * grow, 0.126F, alpha(0xFF6E7178, 0.9F));
         if (s > 0.9F) {
            float c = Math.min(1.0F, (s - 0.9F) / 0.8F);
            for (int i = 0; i < 9; i++) {
               float y0 = 2.0F * rnd(f.seed(), i, 0);
               float x0 = (rnd(f.seed(), i, 1) - 0.5F) * 0.7F;
               Vector3f a = new Vector3f(x0, y0, 0.27F);
               Vector3f bb = new Vector3f(x0 + (rnd(f.seed(), i, 2) - 0.5F) * 0.5F * c, y0 - rnd(f.seed(), i, 3) * 0.5F * c, 0.27F);
               bar(b, e, vc, a, bb, 0.012F, alpha(0xFF2B2D31, 0.95F));
            }
         }

         return;
      }

      float k = s - crumble;
      float a = Math.max(0.0F, 1.0F - k / (f.seconds() - crumble));
      for (int i = 0; i < 40; i++) {
         float x0 = (rnd(f.seed(), i, 0) - 0.5F) * 0.7F;
         float z0 = (rnd(f.seed(), i, 1) - 0.5F) * 0.4F;
         float y0 = 2.0F * rnd(f.seed(), i, 2);
         float y = Math.max(0.05F, y0 - 4.9F * k * k * (0.5F + rnd(f.seed(), i, 3)));
         float r = 0.05F + rnd(f.seed(), i, 4) * 0.08F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(k * 2 * i % 3, k, i), x0 + (rnd(f.seed(), i, 5) - 0.5F) * k * 1.2F, y, z0, r,
            alpha(i % 3 == 0 ? 0xFF6E7178 : 0xFF9A9DA3, a));
      }
      Companions.ring(m, e, vc, 0.0F, 0.7F * Math.min(1.0F, k * 3), alpha(0xFFB0B2B8, a * 0.3F * (1.0F - Math.min(1.0F, k))), 0.02F);
   }

   /** The body greys, shrivels and blows away as dust. */
   private static void withering(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw()));
      float rot = smooth(s, 0.0F, 1.0F);
      float gone = smooth(s, 1.0F, 2.2F);
      if (gone < 0.98F) {
         float sag = 1.0F - 0.25F * rot;
         Matrix4f b = new Matrix4f(g).scale(1.0F - 0.1F * rot, sag, 1.0F - 0.1F * rot);
         int col = Effects.mix(0xFF8D7B5E, 0xFF2B2622, rot);
         body(b, e, vc, col, Effects.mix(0xFFC9B79A, 0xFF4A4036, rot), 1.0F - gone);
      }

      // Dust flakes peel off and drift away.
      float a = Math.max(0.0F, 1.0F - Math.max(0.0F, s - 1.6F) / (f.seconds() - 1.6F));
      for (int i = 0; i < 60; i++) {
         float start = 0.3F + rnd(f.seed(), i, 0) * 1.5F;
         float k = s - start;
         if (k < 0.0F) {
            continue;
         }

         float y0 = 0.1F + 1.9F * rnd(f.seed(), i, 1);
         float x0 = (rnd(f.seed(), i, 2) - 0.5F) * 0.6F;
         float z0 = (rnd(f.seed(), i, 3) - 0.5F) * 0.3F;
         float px = x0 + k * (0.6F + rnd(f.seed(), i, 4));
         float py = y0 + k * 0.5F + (float)Math.sin(k * 4 + i) * 0.05F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(k * 3, k * 2, i), px, py, z0 + (float)Math.cos(k * 3 + i) * 0.1F, 0.035F, alpha(i % 2 == 0 ? 0xFF6B6050 : 0xFF3A332B, a * (1.0F - k / 1.8F)));
      }
   }

   /** A pale soul with a halo leaves the body and rises while it sways. */
   private static void soul(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = Math.min(1.0F, s / 0.4F) * Math.max(0.0F, 1.0F - Math.max(0.0F, s - 2.0F) / (f.seconds() - 2.0F));
      float rise = s * 0.9F + s * s * 0.25F;
      float sway = (float)Math.sin(s * 3.0F) * 0.18F;
      Matrix4f g = new Matrix4f(m).translate(sway, rise, 0.0F).rotateY(s * 0.6F);
      int soul = 0xFFBFF3FF;
      body(g, e, vc, soul, 0xFFE6FBFF, 0.4F * a);
      box(g, e, vc, -0.16F, 1.66F, 0.24F, -0.06F, 1.74F, 0.26F, alpha(0xFF0A0F18, a));
      box(g, e, vc, 0.06F, 1.66F, 0.24F, 0.16F, 1.74F, 0.26F, alpha(0xFF0A0F18, a));
      Matrix4f halo = new Matrix4f(g).translate(0.0F, 2.25F, 0.0F);
      Companions.ring(halo, e, vc, 0.2F, 0.3F, alpha(0xFFFFE27A, a * 0.9F), 0.0F);
      // Wisp tail and sparkles.
      Companions.cone(new Matrix4f(m).translate(sway * 0.5F, 0, 0), e, vc, 0.0F, 0.3F, 0.0F, rise + 0.2F, alpha(soul, a * 0.12F));
      for (int i = 0; i < 14; i++) {
         float life = (s * 0.7F + rnd(f.seed(), i, 0)) % 1.0F;
         double ang = rnd(f.seed(), i, 1) * Math.PI * 2 + s;
         float r = 0.2F + rnd(f.seed(), i, 2) * 0.5F;
         cube(m, e, vc, NONE, (float)Math.cos(ang) * r, life * (rise + 2.0F), (float)Math.sin(ang) * r, 0.03F, alpha(soul, a * (1.0F - life)));
      }
   }

   /** White wings unfold behind a glowing figure that is lifted up on a light. */
   private static void wings(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = Math.min(1.0F, s / 0.3F) * Math.max(0.0F, 1.0F - Math.max(0.0F, s - 2.0F) / (f.seconds() - 2.0F));
      float open = smooth(s, 0.2F, 0.9F);
      float lift = smooth(s, 0.8F, 2.6F) * 4.0F;
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw())).translate(0.0F, lift, 0.0F);
      body(g, e, vc, 0xFFF4F0E4, 0xFFFFE8CC, 0.7F * a);
      Companions.ring(new Matrix4f(g).translate(0.0F, 2.2F, 0.0F), e, vc, 0.2F, 0.3F, alpha(0xFFFFE27A, a), 0.0F);
      float flap = (float)Math.sin(s * 7.0F) * 0.12F;
      for (int sd = -1; sd <= 1; sd += 2) {
         Matrix4f w = new Matrix4f(g).translate(sd * 0.15F, 1.3F, 0.15F).rotateY(sd * (0.2F + open * 0.9F)).rotateZ(sd * flap);
         for (int i = 0; i < 5; i++) {
            float len = (1.3F - i * 0.17F) * open;
            Matrix4f fe = new Matrix4f(w).rotateZ(sd * (0.15F + i * 0.18F));
            box(fe, e, vc, sd > 0 ? 0.0F : -len, -0.05F, 0.0F, sd > 0 ? len : 0.0F, 0.05F, 0.05F, alpha(i % 2 == 0 ? 0xFFFFFFFF : 0xFFEFF6FF, a * 0.85F));
         }
      }
      Companions.cone(m, e, vc, 0.5F, 0.55F, 0.0F, 7.0F, alpha(0xFFFFF2C0, a * 0.1F));
      Companions.ring(m, e, vc, 0.0F, 0.9F, alpha(0xFFFFF2C0, a * 0.3F), 0.02F);
      for (int i = 0; i < 16; i++) {
         float life = (s * 0.5F + rnd(f.seed(), i, 0)) % 1.0F;
         double ang = rnd(f.seed(), i, 1) * Math.PI * 2;
         float fall = rnd(f.seed(), i, 2) * 0.4F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(life * 5, i, 0), (float)Math.cos(ang) * 0.7F * rnd(f.seed(), i, 3) + 0.2F * (float)Math.sin(s * 3 + i),
            lift * 0.5F + 1.5F - life * 2.5F - fall, (float)Math.sin(ang) * 0.7F * rnd(f.seed(), i, 4), 0.03F, alpha(0xFFFFFFFF, a * (1.0F - life)));
      }
   }

   /** The body glitches: stripes slide sideways, flicker, and it dissolves into RGB blocks. */
   private static void glitch(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw()));
      float end = f.seconds() - 0.4F;
      int[] cols = {0xFFFF2A6D, 0xFF05D9E8, 0xFFF9F871, 0xFFFFFFFF};
      if (s < end) {
         int frame = (int)(s * 18.0F);
         for (int i = 0; i < 14; i++) {
            float y0 = i * (2.0F / 14.0F);
            float shift = rnd(f.seed(), frame * 31 + i, 0) < 0.35F ? (rnd(f.seed(), frame * 31 + i, 1) - 0.5F) * 0.9F * Math.min(1.0F, s) : 0.0F;
            float vis = rnd(f.seed(), frame, i);
            if (vis > 0.15F + s / end * 0.75F) {
               int col = rnd(f.seed(), frame * 7 + i, 2) < 0.3F ? cols[(frame + i) % 3] : 0xFFCFD6E0;
               float w = y0 < 0.75F ? 0.25F : (y0 < 1.5F ? 0.5F : 0.25F);
               box(g, e, vc, -w + shift, y0, -0.15F, w + shift, y0 + 2.0F / 14.0F - 0.01F, 0.15F, alpha(col, 0.85F));
            }
         }
      }

      for (int i = 0; i < 40; i++) {
         float k = s - 0.3F - rnd(f.seed(), i, 3) * 0.8F;
         if (k < 0.0F || s > f.seconds()) {
            continue;
         }

         float x0 = (rnd(f.seed(), i, 4) - 0.5F) * 0.8F;
         float y0 = 2.0F * rnd(f.seed(), i, 5);
         int snap = (int)(k * 12.0F);
         float jx = (rnd(f.seed(), i * 13 + snap, 6) - 0.5F) * 0.3F;
         float jy = (rnd(f.seed(), i * 13 + snap, 7) - 0.5F) * 0.3F;
         float r = 0.04F + rnd(f.seed(), i, 8) * 0.06F;
         float al = Math.max(0.0F, 1.0F - k / 1.2F);
         cube(m, e, vc, NONE, x0 + jx, y0 + jy - k * 0.3F, (rnd(f.seed(), i, 9) - 0.5F) * 0.4F, r, alpha(cols[i % 3], al));
      }
   }

   /** Charred black, glowing embers along the edges, then it falls apart into grey ash that rises on the heat. */
   private static void ashes(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw()));
      float burn = smooth(s, 0.0F, 1.3F);
      float fall = smooth(s, 1.3F, 2.0F);
      if (fall < 0.95F) {
         int col = Effects.mix(0xFFB8643A, 0xFF1A1816, burn);
         Matrix4f b = new Matrix4f(g).scale(1.0F, 1.0F - fall * 0.8F, 1.0F);
         body(b, e, vc, col, Effects.mix(0xFFE0A070, 0xFF24201C, burn), 1.0F - fall);
         float glow = (1.0F - fall) * (0.5F + 0.5F * (float)Math.sin(s * 14.0F));
         box(b, e, vc, -0.26F, 0.75F, -0.13F, 0.26F, 1.5F, 0.13F, alpha(0xFFFF7A1A, 0.35F * glow * burn));
      }

      float a = Math.max(0.0F, 1.0F - Math.max(0.0F, s - 1.8F) / (f.seconds() - 1.8F));
      for (int i = 0; i < 55; i++) {
         float k = s - 0.2F - rnd(f.seed(), i, 0) * 1.4F;
         if (k < 0.0F) {
            continue;
         }

         float x0 = (rnd(f.seed(), i, 1) - 0.5F) * 0.6F;
         float z0 = (rnd(f.seed(), i, 2) - 0.5F) * 0.3F;
         float y0 = 2.0F * rnd(f.seed(), i, 3);
         boolean ember = i % 3 == 0;
         float py = y0 + k * (ember ? 1.4F : 0.35F);
         cube(m, e, vc, new Quaternionf().rotateXYZ(k * 3, k, i), x0 + (float)Math.sin(k * 3 + i) * 0.15F, py, z0, ember ? 0.025F : 0.04F,
            alpha(ember ? 0xFFFF8A2A : 0xFF55524E, a * (1.0F - k / 1.8F)));
      }
   }

   /** An anvil drops on them from above and flattens them with a dust ring. */
   private static void anvil(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float fall = 0.45F;
      float a = Math.max(0.0F, 1.0F - Math.max(0.0F, s - 2.0F) / (f.seconds() - 2.0F));
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw()));
      float h;
      if (s < fall) {
         float k = s / fall;
         h = 12.0F * (1.0F - k * k);
         body(g, e, vc, 0xFF5B7FA8, 0xFFD9B79A, 1.0F);
      } else {
         h = 0.0F;
         float k = s - fall;
         float squash = 1.0F - 0.88F * (float)Math.min(1.0F, k / 0.08F);
         Matrix4f b = new Matrix4f(g).scale(1.0F + (1.0F - squash) * 0.7F, squash, 1.0F + (1.0F - squash) * 0.7F);
         body(b, e, vc, 0xFF5B7FA8, 0xFFD9B79A, a);
         float r = 0.6F + k * 2.6F;
         if (k < 0.8F) {
            Companions.ring(m, e, vc, r * 0.8F, r, alpha(0xFFC8C0B0, (1.0F - k / 0.8F) * 0.8F), 0.03F);
         }

         for (int i = 0; i < 16; i++) {
            double ang = rnd(f.seed(), i, 0) * Math.PI * 2;
            float sp = 1.0F + rnd(f.seed(), i, 1) * 2.0F;
            float y = Math.max(0.05F, (2.0F + rnd(f.seed(), i, 2) * 2.0F) * k - 7.0F * k * k);
            cube(m, e, vc, NONE, (float)Math.cos(ang) * sp * k, y, (float)Math.sin(ang) * sp * k, 0.05F, alpha(0xFFB8B0A0, a * (1.0F - k / 1.5F)));
         }
      }

      int iron = 0xFF3B3E44;
      Matrix4f an = new Matrix4f(m).translate(0.0F, h, 0.0F);
      float y0 = s < fall ? 2.1F : 0.18F + 1.92F * Math.max(0.0F, 1.0F - (s - fall) / 0.08F);
      Matrix4f an2 = new Matrix4f(an).translate(0.0F, y0, 0.0F);
      box(an2, e, vc, -0.4F, 0.0F, -0.4F, 0.4F, 0.18F, 0.4F, alpha(iron, s < fall ? 1.0F : a));
      box(an2, e, vc, -0.25F, 0.18F, -0.18F, 0.25F, 0.5F, 0.18F, alpha(0xFF2F3237, s < fall ? 1.0F : a));
      box(an2, e, vc, -0.45F, 0.5F, -0.3F, 0.45F, 0.8F, 0.3F, alpha(0xFF4A4E56, s < fall ? 1.0F : a));
   }
}
