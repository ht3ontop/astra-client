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
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Winter Update's world effects: eight kill effects (Ice Statue, Blizzard, Gift, Meteor,
 * Gravestone, Ice Spikes, Starfall, Balloon) and four mace smash styles (Frost, Thunder, Void, Lava).
 * Same space as WorldFx: y up, the origin at the feet / where the mace landed.
 */
final class WorldFx2 {
   private static final int FULL = WorldFx.FULL;
   private static final int ICE = 0xFFA8E6FF;
   private static final int SNOW = 0xFFF4F8FF;
   private static final Quaternionf NONE = new Quaternionf();

   private WorldFx2() {
   }

   static void draw(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      switch (f.kind()) {
         case "ice_statue" -> iceStatue(f, t, s, m, e, vc);
         case "blizzard" -> blizzard(f, t, s, m, e, vc);
         case "gift" -> gift(f, t, s, m, e, vc);
         case "meteor" -> meteor(f, t, s, m, e, vc);
         case "gravestone" -> gravestone(f, t, s, m, e, vc);
         case "ice_spikes" -> iceSpikes(f, t, s, m, e, vc);
         case "starfall" -> starfall(f, t, s, m, e, vc);
         case "balloon" -> balloon(f, t, s, m, e, vc);
         case "vampire" -> vampire(f, t, s, m, e, vc);
         case "mace_frost" -> maceFrost(f, t, s, m, e, vc);
         case "mace_thunder" -> maceThunder(f, t, s, m, e, vc);
         case "mace_void" -> maceVoid(f, t, s, m, e, vc);
         case "mace_lava" -> maceLava(f, t, s, m, e, vc);
         default -> WorldFx3.draw(f, t, s, m, e, vc);
      }
   }

   // --- kill effects -----------------------------------------------------------------------------

   private static final Quaternionf FLAT = new Quaternionf();

   private static void part(Matrix4f g, PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
      Companions.box(g, e, vc, FLAT, x0, y0, z0, x1, y1, z1, argb, Companions.FULL);
   }

   /**
    * Vampire: steps out of the dark behind the fallen player, leans over their shoulder and bites
    * into the neck (drops of blood), straightens up and bursts into three bats that fly off.
    * Built like a player model (1/16 block pixels), facing the victim's back.
    */
   private static void vampire(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float total = f.seconds();
      float appear = Math.min(1.0F, s / 0.35F);
      float lean = smooth(s, 0.35F, 0.8F) - smooth(s, 1.9F, 2.3F);
      float gone = smooth(s, 2.35F, 2.6F);
      float a = appear * (1.0F - gone);
      // Facing the way the victim looked; the vampire stands half a block behind them.
      Matrix4f g = new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw())).translate(0.0F, 0.0F, -0.62F);
      if (a > 0.01F) {
         int suit = WorldFx.alpha(0xFF17131C, a);
         int cape = WorldFx.alpha(0xFF0E0B12, a);
         int lining = WorldFx.alpha(0xFF9A1723, a);
         int skin = WorldFx.alpha(0xFFD9D3E2, a);
         int hair = WorldFx.alpha(0xFF141016, a);
         int eye = WorldFx.alpha(0xFFFF2A2A, a);
         int fang = WorldFx.alpha(0xFFFFFFFF, a);
         // Rising out of the ground a little while appearing.
         Matrix4f body = new Matrix4f(g).translate(0.0F, (appear - 1.0F) * 0.4F, 0.0F);
         // Legs.
         part(body, e, vc, -0.25F, 0.0F, -0.125F, 0.0F, 0.75F, 0.125F, suit);
         part(body, e, vc, 0.0F, 0.0F, -0.125F, 0.25F, 0.75F, 0.125F, suit);
         // Upper body leans forward from the hips over the victim's shoulder.
         Matrix4f up = new Matrix4f(body).translate(0.0F, 0.75F, 0.0F).rotateX((float)Math.toRadians(32.0F * lean)).translate(0.0F, -0.75F, 0.0F);
         part(up, e, vc, -0.25F, 0.75F, -0.125F, 0.25F, 1.5F, 0.125F, suit);
         part(up, e, vc, -0.06F, 0.95F, 0.126F, 0.06F, 1.45F, 0.14F, lining);
         // Cape: black outside, red inside, high collar beside the head.
         part(up, e, vc, -0.36F, 0.08F, -0.2F, 0.36F, 1.5F, -0.15F, cape);
         part(up, e, vc, -0.34F, 0.1F, -0.15F, 0.34F, 1.48F, -0.135F, lining);
         part(up, e, vc, -0.38F, 1.45F, -0.2F, -0.26F, 1.8F, 0.05F, cape);
         part(up, e, vc, 0.26F, 1.45F, -0.2F, 0.38F, 1.8F, 0.05F, cape);
         // Arms reach for the victim's shoulders while biting.
         float reach = (float)Math.toRadians(-70.0F * lean);
         Matrix4f la = new Matrix4f(up).translate(-0.375F, 1.4F, 0.0F).rotateX(reach).translate(0.375F, -1.4F, 0.0F);
         part(la, e, vc, -0.5F, 0.75F, -0.125F, -0.25F, 1.5F, 0.125F, suit);
         part(la, e, vc, -0.5F, 0.75F, -0.125F, -0.25F, 0.88F, 0.125F, skin);
         Matrix4f ra = new Matrix4f(up).translate(0.375F, 1.4F, 0.0F).rotateX(reach).translate(-0.375F, -1.4F, 0.0F);
         part(ra, e, vc, 0.25F, 0.75F, -0.125F, 0.5F, 1.5F, 0.125F, suit);
         part(ra, e, vc, 0.25F, 0.75F, -0.125F, 0.5F, 0.88F, 0.125F, skin);
         // Head: bends down and turns to the side of the victim's neck.
         Matrix4f head = new Matrix4f(up).translate(0.0F, 1.5F, 0.0F)
            .rotateY((float)Math.toRadians(-28.0F * lean)).rotateX((float)Math.toRadians(30.0F * lean))
            .translate(0.0F, -1.5F, 0.0F);
         part(head, e, vc, -0.25F, 1.5F, -0.25F, 0.25F, 2.0F, 0.25F, skin);
         part(head, e, vc, -0.26F, 1.86F, -0.26F, 0.26F, 2.01F, 0.26F, hair);
         part(head, e, vc, -0.26F, 1.6F, -0.26F, 0.26F, 1.86F, -0.12F, hair);
         part(head, e, vc, -0.04F, 1.8F, 0.25F, 0.04F, 1.87F, 0.262F, hair);
         part(head, e, vc, -0.17F, 1.72F, 0.25F, -0.08F, 1.78F, 0.262F, eye);
         part(head, e, vc, 0.08F, 1.72F, 0.25F, 0.17F, 1.78F, 0.262F, eye);
         part(head, e, vc, -0.09F, 1.55F, 0.25F, -0.05F, 1.6F, 0.262F, fang);
         part(head, e, vc, 0.05F, 1.55F, 0.25F, 0.09F, 1.6F, 0.262F, fang);
      }

      // Drops of blood from the bite, falling while it lasts.
      if (s > 0.8F && s < 2.4F) {
         for (int i = 0; i < 7; i++) {
            float born = 0.8F + i * 0.17F;
            float age = s - born;
            if (age < 0.0F || age > 0.7F) {
               continue;
            }

            float dx = (WorldFx.rnd(f.seed(), i, 0) - 0.5F) * 0.12F;
            float dz = (WorldFx.rnd(f.seed(), i, 1) - 0.5F) * 0.12F;
            float y = 1.42F - 4.5F * age * age;
            float r = 0.025F + WorldFx.rnd(f.seed(), i, 2) * 0.015F;
            int col = WorldFx.alpha(i % 2 == 0 ? 0xFFB3121E : 0xFF7A0A12, 1.0F - age / 0.7F);
            part(g, e, vc, 0.14F + dx - r, y - r, 0.5F + dz - r, 0.14F + dx + r, y + r, 0.5F + dz + r, col);
         }
      }

      // Three bats fly off where the vampire stood.
      if (gone > 0.0F && s < total) {
         float k = s - 2.35F;
         float fade = 1.0F - Math.max(0.0F, (s - (total - 0.4F)) / 0.4F);
         for (int i = 0; i < 3; i++) {
            double dir = i * 2.1 + WorldFx.rnd(f.seed(), i, 3);
            float x = (float)Math.cos(dir) * k * 1.6F;
            float z = (float)Math.sin(dir) * k * 1.6F;
            float y = 1.2F + i * 0.25F + k * 1.5F;
            float flap = (float)Math.sin(s * 28.0F + i) * 0.5F;
            Matrix4f bat = new Matrix4f(g).translate(x, y, z).rotateY((float)-dir + (float)Math.PI / 2);
            int black = WorldFx.alpha(0xFF1A1420, fade);
            part(bat, e, vc, -0.07F, -0.06F, -0.09F, 0.07F, 0.06F, 0.09F, black);
            part(bat, e, vc, -0.025F, -0.02F, 0.09F, -0.005F, 0.0F, 0.1F, WorldFx.alpha(0xFFFF2A2A, fade));
            part(bat, e, vc, 0.005F, -0.02F, 0.09F, 0.025F, 0.0F, 0.1F, WorldFx.alpha(0xFFFF2A2A, fade));
            Matrix4f lw = new Matrix4f(bat).translate(-0.07F, 0.03F, 0.0F).rotateZ(flap);
            part(lw, e, vc, -0.26F, -0.01F, -0.07F, 0.0F, 0.01F, 0.06F, black);
            Matrix4f rw = new Matrix4f(bat).translate(0.07F, 0.03F, 0.0F).rotateZ(-flap);
            part(rw, e, vc, 0.0F, -0.01F, -0.07F, 0.26F, 0.01F, 0.06F, black);
         }
      }
   }

   /** 0 before a, 1 after b, eased in between. */
   private static float smooth(float s, float a, float b) {
      float k = Math.max(0.0F, Math.min(1.0F, (s - a) / (b - a)));
      return k * k * (3.0F - 2.0F * k);
   }

   /** Frost creeps up the body into a block of ice, cracks run through it, then it bursts into shards. */
   private static void iceStatue(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float h = Math.max(1.0F, f.height()) + 0.15F;
      float burst = 1.55F;
      if (s < burst) {
         float grow = Math.min(1.0F, s / 0.45F);
         float top = h * (1.0F - (1.0F - grow) * (1.0F - grow));
         Companions.box(m, e, vc, NONE, -0.42F, 0.0F, -0.42F, 0.42F, top, 0.42F, alpha(ICE, 0.45F), FULL);
         Companions.box(m, e, vc, NONE, -0.44F, 0.0F, -0.44F, 0.44F, top + 0.02F, 0.44F, alpha(SNOW, 0.18F), FULL);
         // Frost ring on the ground.
         Companions.ring(m, e, vc, 0.0F, 0.75F * grow, alpha(SNOW, 0.5F), 0.02F);
         if (s > 0.8F) {
            float c = Math.min(1.0F, (s - 0.8F) / 0.6F);
            for (int i = 0; i < 6; i++) {
               float side = i % 2 == 0 ? 0.425F : -0.425F;
               float y0 = h * rnd(f.seed(), i, 0);
               Vector3f a = new Vector3f((rnd(f.seed(), i, 1) - 0.5F) * 0.8F, y0, side);
               Vector3f b = new Vector3f(a).add((rnd(f.seed(), i, 2) - 0.5F) * 0.5F * c, (rnd(f.seed(), i, 3) - 0.3F) * 0.7F * c, 0.0F);
               bar(m, e, vc, a, b, 0.01F, alpha(0xFFFFFFFF, 0.9F));
            }
         }
         return;
      }

      float k = s - burst;
      float a = Math.max(0.0F, 1.0F - k / (f.seconds() - burst));
      for (int i = 0; i < 30; i++) {
         float vx = (rnd(f.seed(), i, 4) - 0.5F) * 5.0F;
         float vz = (rnd(f.seed(), i, 5) - 0.5F) * 5.0F;
         float vy = 1.5F + rnd(f.seed(), i, 6) * 3.5F;
         float y = Math.max(0.05F, h * rnd(f.seed(), i, 7) + vy * k - 4.9F * k * k);
         float r = 0.05F + rnd(f.seed(), i, 8) * 0.07F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(k * (4 + i % 5), k * 3, i), vx * k, y, vz * k, r, alpha(i % 3 == 0 ? SNOW : ICE, a * 0.85F));
      }
      if (k < 0.25F) {
         sphere(m, e, vc, h * 0.5F, 0.5F + k * 3.0F, alpha(SNOW, (1.0F - k / 0.25F) * 0.5F));
      }
   }

   /** A short snowstorm whirling round where they stood. */
   private static void blizzard(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.1F, 0.35F);
      for (int i = 0; i < 70; i++) {
         float life = (s * (0.6F + rnd(f.seed(), i, 0) * 0.6F) + rnd(f.seed(), i, 1)) % 1.0F;
         float y = life * 3.2F;
         float r = 0.35F + y * 0.35F + rnd(f.seed(), i, 2) * 0.3F;
         double ang = rnd(f.seed(), i, 3) * Math.PI * 2 + s * (5.0 - y * 0.8);
         float size = 0.025F + rnd(f.seed(), i, 4) * 0.035F;
         cube(m, e, vc, new Quaternionf().rotateY(s * 4 + i), (float)Math.cos(ang) * r, y, (float)Math.sin(ang) * r, size,
            alpha(i % 4 == 0 ? ICE : SNOW, a * (1.0F - life * 0.6F)));
      }
      // Wind bands.
      for (int b = 0; b < 3; b++) {
         float y = 0.4F + b * 0.9F;
         Matrix4f g = new Matrix4f(m).translate(0, y, 0).rotateY(s * (3.0F + b)).rotateX(0.15F * (b - 1));
         float r = 0.55F + b * 0.3F;
         Companions.ring(g, e, vc, r * 0.92F, r, alpha(SNOW, a * 0.3F), 0.0F);
      }
      Companions.ring(m, e, vc, 0.0F, 1.2F * Math.min(1.0F, s / 0.5F), alpha(SNOW, a * 0.35F), 0.02F);
   }

   /** A present pops up, wobbles, and bursts open: lid off, confetti everywhere. */
   private static void gift(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      int box = f.col();
      int ribbon = 0xFFFFE27A;
      float open = 1.0F;
      if (s < open) {
         float pop = Math.min(1.0F, s / 0.3F);
         float sc = pop < 1.0F ? pop * 1.15F : 1.0F + 0.15F * (float)Math.cos((s - 0.3F) * 12.0F) * Math.max(0.0F, 1.0F - (s - 0.3F) * 3.0F);
         float shake = s > 0.55F ? (float)Math.sin(s * 60.0F) * 0.12F * (s - 0.55F) * 2.2F : 0.0F;
         Matrix4f g = new Matrix4f(m).rotateZ(shake).scale(sc);
         float w = 0.38F;
         Companions.box(g, e, vc, NONE, -w, 0.0F, -w, w, 0.7F, w, alpha(box, 1.0F), FULL);
         Companions.box(g, e, vc, NONE, -0.08F, 0.0F, -w - 0.01F, 0.08F, 0.71F, w + 0.01F, alpha(ribbon, 1.0F), FULL);
         Companions.box(g, e, vc, NONE, -w - 0.01F, 0.0F, -0.08F, w + 0.01F, 0.71F, 0.08F, alpha(ribbon, 1.0F), FULL);
         lid(g, e, vc, 0.7F, 0.0F, box, ribbon, 1.0F);
         return;
      }

      float k = s - open;
      float a = Math.max(0.0F, 1.0F - k / (f.seconds() - open));
      float w = 0.38F;
      Companions.box(m, e, vc, NONE, -w, 0.0F, -w, w, 0.7F, w, alpha(box, a), FULL);
      Companions.box(m, e, vc, NONE, -0.08F, 0.0F, -w - 0.01F, 0.08F, 0.71F, w + 0.01F, alpha(ribbon, a), FULL);
      // The lid flies off, spinning.
      Matrix4f lidM = new Matrix4f(m).translate(0.6F * k, 0.7F + 4.0F * k - 6.0F * k * k, 0.2F * k).rotateZ(-k * 6.0F);
      lid(lidM, e, vc, 0.0F, 0.0F, box, ribbon, a);
      int[] cols = {0xFFFF4D6D, 0xFFFFD60A, 0xFF3A86FF, 0xFF8AC926, 0xFFB5179E, 0xFFFFFFFF};
      for (int i = 0; i < 46; i++) {
         float vx = (rnd(f.seed(), i, 0) - 0.5F) * 3.0F;
         float vz = (rnd(f.seed(), i, 1) - 0.5F) * 3.0F;
         float vy = 3.0F + rnd(f.seed(), i, 2) * 3.0F;
         float y = Math.max(0.04F, 0.7F + vy * k - 3.5F * k * k);
         Matrix4f at = new Matrix4f(m).translate(vx * k, y, vz * k);
         Companions.box(at, e, vc, new Quaternionf().rotateXYZ(k * 8 + i, k * 5, i), -0.05F, -0.004F, -0.03F, 0.05F, 0.004F, 0.03F, alpha(cols[i % cols.length], a), FULL);
      }
   }

   private static void lid(Matrix4f g, PoseStack.Pose e, VertexConsumer vc, float y, float tilt, int box, int ribbon, float a) {
      float w = 0.42F;
      Companions.box(g, e, vc, NONE, -w, y, -w, w, y + 0.14F, w, alpha(lighter(box, 0.1F), a), FULL);
      Companions.box(g, e, vc, NONE, -0.09F, y, -w - 0.01F, 0.09F, y + 0.15F, w + 0.01F, alpha(ribbon, a), FULL);
      Companions.box(g, e, vc, NONE, -w - 0.01F, y, -0.09F, w + 0.01F, y + 0.15F, 0.09F, alpha(ribbon, a), FULL);
      // Bow: two loops.
      for (int sd = -1; sd <= 1; sd += 2) {
         Matrix4f b = new Matrix4f(g).translate(sd * 0.12F, y + 0.24F, 0.0F);
         Companions.box(b, e, vc, new Quaternionf().rotateZ(sd * 0.6F), -0.1F, -0.05F, -0.04F, 0.1F, 0.05F, 0.04F, alpha(ribbon, a), FULL);
      }
   }

   /** A burning rock comes down from the sky and slams into the spot. */
   private static void meteor(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float fall = 0.6F;
      int hot = 0xFFFFB347;
      if (s < fall) {
         float k = s / fall;
         float d = (1.0F - k * k) * 14.0F;
         Vector3f at = new Vector3f(d * 0.45F, d, d * 0.2F);
         Quaternionf spin = new Quaternionf().rotateXYZ(s * 7, s * 5, 0);
         cube(m, e, vc, spin, at.x, at.y, at.z, 0.32F, 0xFF5A4636);
         cube(m, e, vc, spin, at.x, at.y, at.z, 0.42F, alpha(hot, 0.45F));
         // Fiery tail back along the path.
         Vector3f back = new Vector3f(at).add(0.45F * 2.5F, 2.5F, 0.2F * 2.5F);
         bar(m, e, vc, at, back, 0.22F, alpha(0xFFFF6A2A, 0.5F));
         bar(m, e, vc, at, new Vector3f(at).lerp(back, 0.6F), 0.12F, alpha(0xFFFFE08A, 0.8F));
         return;
      }

      float k = s - fall;
      float a = Math.max(0.0F, 1.0F - k / (f.seconds() - fall));
      if (k < 0.3F) {
         sphere(m, e, vc, 0.4F, 0.6F + k * 5.0F, alpha(0xFFFFF0C0, (1.0F - k / 0.3F) * 0.7F));
      }
      float p = Math.min(1.0F, k / 0.7F);
      if (p < 1.0F) {
         float r = 0.5F + p * 3.5F;
         Companions.ring(m, e, vc, r * 0.88F, r, alpha(hot, 1.0F - p), 0.04F);
      }
      Companions.ring(m, e, vc, 0.0F, 1.1F, alpha(0xFF201510, a * 0.7F), 0.03F);
      cube(m, e, vc, new Quaternionf().rotateXYZ(0.4F, 0.7F, 0.2F), 0.0F, 0.15F, 0.0F, 0.3F, alpha(0xFF5A4636, a));
      cube(m, e, vc, new Quaternionf().rotateXYZ(0.4F, 0.7F, 0.2F), 0.0F, 0.15F, 0.0F, 0.34F, alpha(hot, a * 0.35F * (1.0F - p * 0.5F)));
      for (int i = 0; i < 18; i++) {
         double ang = rnd(f.seed(), i, 0) * Math.PI * 2;
         float sp = 1.5F + rnd(f.seed(), i, 1) * 2.5F;
         float vy = 3.0F + rnd(f.seed(), i, 2) * 3.0F;
         float y = Math.max(0.06F, vy * k - 7.0F * k * k);
         cube(m, e, vc, new Quaternionf().rotateXYZ(k * 6 + i, k * 4, 0), (float)Math.cos(ang) * sp * k, y, (float)Math.sin(ang) * sp * k, 0.05F,
            alpha(i % 3 == 0 ? hot : 0xFF4A3A30, a));
      }
   }

   /** A gravestone pushes up out of the ground and a little ghost floats off it. */
   private static void gravestone(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.05F, 0.25F);
      float rise = Math.min(1.0F, s / 0.5F);
      float y = -1.0F + rise * 1.0F;
      float wob = rise < 1.0F ? (float)Math.sin(s * 40.0F) * 0.04F : 0.0F;
      Matrix4f g = new Matrix4f(m).translate(wob, 0.0F, 0.0F);
      int stone = 0xFF8A8D93;
      Companions.box(g, e, vc, NONE, -0.35F, Math.max(0.0F, y), -0.1F, 0.35F, Math.max(0.0F, y + 0.85F), 0.1F, alpha(stone, a), FULL);
      if (y + 0.85F > 0.0F) {
         Companions.box(g, e, vc, NONE, -0.27F, Math.max(0.0F, y + 0.85F), -0.1F, 0.27F, Math.max(0.0F, y + 1.0F), 0.1F, alpha(stone, a), FULL);
      }
      if (rise >= 1.0F) {
         // Cross carved in.
         Companions.box(g, e, vc, NONE, -0.03F, 0.35F, -0.105F, 0.03F, 0.75F, -0.1F, alpha(0xFF55585E, a), FULL);
         Companions.box(g, e, vc, NONE, -0.13F, 0.58F, -0.105F, 0.13F, 0.64F, -0.1F, alpha(0xFF55585E, a), FULL);
      }
      // Dirt mound.
      Companions.cone(m, e, vc, 0.6F, 0.35F, 0.0F, 0.12F * rise, alpha(0xFF5B4030, a));
      if (s > 0.6F) {
         float k = Math.min(1.0F, (s - 0.6F) / (f.seconds() - 0.8F));
         float gy = 0.6F + k * 2.4F;
         float gx = (float)Math.sin(s * 2.5F) * 0.25F;
         float ga = a * (1.0F - k) * 0.7F;
         sphere(m, e, vc, gy, 0.22F, alpha(SNOW, ga));
         Companions.cone(new Matrix4f(m).translate(gx * 0.6F, 0, 0), e, vc, 0.0F, 0.22F, gy - 0.5F, gy, alpha(SNOW, ga * 0.8F));
         cube(m, e, vc, NONE, -0.07F, gy + 0.03F, -0.2F, 0.03F, alpha(0xFF101018, ga));
         cube(m, e, vc, NONE, 0.07F, gy + 0.03F, -0.2F, 0.03F, alpha(0xFF101018, ga));
      }
   }

   /** Spikes of ice shoot out of the ground in a ring, then sink back. */
   private static void iceSpikes(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.02F, 0.3F);
      int n = 14;
      for (int i = 0; i < n; i++) {
         double ang = i * Math.PI * 2 / n + rnd(f.seed(), i, 0) * 0.3;
         float r = 0.9F + rnd(f.seed(), i, 1) * 0.7F;
         float start = i * 0.025F;
         float k = Math.max(0.0F, Math.min(1.0F, (s - start) / 0.18F));
         float sink = Math.max(0.0F, (t - 0.7F) / 0.3F);
         float h = (0.9F + rnd(f.seed(), i, 2) * 1.1F) * (1.0F - (1.0F - k) * (1.0F - k)) * (1.0F - sink);
         float lean = 0.35F;
         Matrix4f at = new Matrix4f(m).translate((float)Math.cos(ang) * r, 0, (float)Math.sin(ang) * r)
            .rotate(lean, new Vector3f((float)Math.sin(ang), 0, -(float)Math.cos(ang)));
         Companions.cone(at, e, vc, 0.16F, 0.0F, 0.0F, h, alpha(ICE, a * 0.75F));
         Companions.cone(at, e, vc, 0.07F, 0.0F, 0.0F, h * 0.85F, alpha(SNOW, a * 0.9F));
      }
      Companions.ring(m, e, vc, 0.0F, 1.7F * Math.min(1.0F, s / 0.3F), alpha(SNOW, a * 0.3F), 0.02F);
   }

   /** Stars rain down on the spot, each leaving a short glowing trail and a sparkle. */
   private static void starfall(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.05F, 0.3F);
      int gold = lighter(f.col(), 0.35F);
      for (int i = 0; i < 12; i++) {
         float start = rnd(f.seed(), i, 0) * 1.2F;
         float k = (s - start) / 0.55F;
         if (k < 0.0F) {
            continue;
         }
         float x0 = (rnd(f.seed(), i, 1) - 0.5F) * 2.2F;
         float z0 = (rnd(f.seed(), i, 2) - 0.5F) * 2.2F;
         if (k < 1.0F) {
            float y = 9.0F * (1.0F - k) + 0.1F;
            float x = x0 + (1.0F - k) * 2.5F;
            Vector3f p = new Vector3f(x, y, z0);
            star(m, e, vc, p, 0.16F, s * 5 + i, alpha(gold, a));
            bar(m, e, vc, p, new Vector3f(x + 1.2F, y + 4.3F, z0), 0.03F, alpha(gold, a * 0.35F));
         } else if (k < 1.8F) {
            float q = (k - 1.0F) / 0.8F;
            star(m, e, vc, new Vector3f(x0, 0.15F + q * 0.4F, z0), 0.16F + q * 0.25F, s * 5 + i, alpha(0xFFFFFFFF, a * (1.0F - q)));
            Companions.ring(new Matrix4f(m).translate(x0, 0, z0), e, vc, q * 0.5F, q * 0.6F, alpha(gold, a * (1.0F - q)), 0.03F);
         }
      }
   }

   /** A four-pointed star of two crossed thin bars, turning. */
   private static void star(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, Vector3f p, float r, float turn, int argb) {
      Matrix4f at = new Matrix4f(m).translate(p);
      Quaternionf q = new Quaternionf().rotateY(turn);
      Companions.box(at, e, vc, q, -r, -0.025F, -0.025F, r, 0.025F, 0.025F, argb, FULL);
      Companions.box(at, e, vc, q, -0.025F, -r, -0.025F, 0.025F, r, 0.025F, argb, FULL);
      Companions.box(at, e, vc, new Quaternionf(q).rotateZ(0.785F), -r * 0.5F, -0.02F, -0.02F, r * 0.5F, 0.02F, 0.02F, argb, FULL);
      Companions.box(at, e, vc, new Quaternionf(q).rotateZ(-0.785F), -r * 0.5F, -0.02F, -0.02F, r * 0.5F, 0.02F, 0.02F, argb, FULL);
   }

   /** A balloon carries a little soul up and away, swaying. */
   private static void balloon(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.08F, 0.25F);
      float up = f.height() * 0.6F + s * s * 0.6F + s * 0.8F;
      float sway = (float)Math.sin(s * 2.2F) * 0.25F;
      float bx = sway;
      float by = up + 1.1F;
      Matrix4f bm = new Matrix4f(m).translate(bx, by, 0).scale(1.0F, 1.2F, 1.0F);
      sphere(bm, e, vc, 0.0F, 0.32F, alpha(f.col(), a * 0.95F));
      sphere(new Matrix4f(bm).translate(-0.1F, 0.12F, -0.12F), e, vc, 0.0F, 0.07F, alpha(0xFFFFFFFF, a * 0.6F));
      Companions.cone(m, e, vc, 0.0F, 0.06F, by - 0.42F, by - 0.36F, alpha(f.col(), a));
      Vector3f soul = new Vector3f(sway * 0.4F, up, 0);
      bar(m, e, vc, soul, new Vector3f(bx, by - 0.4F, 0), 0.006F, alpha(0xFFEFEFEF, a));
      sphere(m, e, vc, up - 0.05F, 0.15F, alpha(0xFFBFF3FF, a * 0.7F));
      Companions.cone(new Matrix4f(m).translate(soul.x * 0.5F, 0, 0), e, vc, 0.0F, 0.15F, up - 0.45F, up - 0.05F, alpha(0xFFBFF3FF, a * 0.5F));
   }

   // --- mace styles ------------------------------------------------------------------------------

   private static float maceSize(WorldFx.Fx f) {
      return (f.height() > 0.5F ? 1.5F : 1.0F) * Effects.maceSize / 100.0F;
   }

   /** Frost: icy ring, frost cracks and ice shards jutting out round the impact. */
   private static void maceFrost(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = maceSize(f);
      float p = 1 - (1 - t) * (1 - t);
      float r = (0.3F + p * 2.4F) * size;
      float a = 1 - t;
      Companions.ring(m, e, vc, r * 0.86F, r, alpha(SNOW, a), 0.05F);
      Companions.ring(m, e, vc, 0, r * 0.86F, alpha(ICE, a * 0.22F), 0.048F);
      int n = f.height() > 0.5F ? 12 : 8;
      for (int i = 0; i < n; i++) {
         double ang = i * Math.PI * 2 / n + rnd(f.seed(), i, 0) * 0.3;
         float rr = (0.6F + rnd(f.seed(), i, 1) * 0.6F) * size;
         float k = Math.min(1.0F, s / 0.12F);
         float h = (0.5F + rnd(f.seed(), i, 2) * 0.6F) * size * k * (1.0F - Math.max(0.0F, (t - 0.6F) / 0.4F));
         Matrix4f at = new Matrix4f(m).translate((float)Math.cos(ang) * rr, 0, (float)Math.sin(ang) * rr)
            .rotate(0.55F, new Vector3f((float)Math.sin(ang), 0, -(float)Math.cos(ang)));
         Companions.cone(at, e, vc, 0.1F * size, 0.0F, 0, h, alpha(ICE, a * 0.8F));
         Vector3f end = new Vector3f((float)Math.cos(ang + 0.2) * rr * 1.6F, 0.055F, (float)Math.sin(ang + 0.2) * rr * 1.6F);
         bar(m, e, vc, new Vector3f(0, 0.055F, 0), end, 0.01F, alpha(SNOW, a));
      }
      for (int i = 0; i < 10; i++) {
         double ang = rnd(f.seed(), i, 3) * Math.PI * 2;
         float sp = (1.0F + rnd(f.seed(), i, 4) * 1.5F) * size;
         float vy = 2.5F + rnd(f.seed(), i, 5) * 2.0F;
         float y = Math.max(0.06F, vy * s - 7.0F * s * s);
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 6 + i, s * 4, 0), (float)Math.cos(ang) * sp * s, y, (float)Math.sin(ang) * sp * s, 0.03F, alpha(SNOW, a));
      }
   }

   /** Thunder: bolts strike down onto the impact and leave a scorched ring. */
   private static void maceThunder(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = maceSize(f);
      float a = 1 - t;
      int bolt = 0xFFE8F0FF;
      int glow = 0xFF9FB8FF;
      if (s < 0.35F) {
         float flick = (int)(s * 30) % 2 == 0 ? 1.0F : 0.55F;
         int bolts = f.height() > 0.5F ? 4 : 3;
         for (int b = 0; b < bolts; b++) {
            double ang = b * Math.PI * 2 / bolts + rnd(f.seed(), b, 0);
            Vector3f ground = new Vector3f((float)Math.cos(ang) * 0.6F * size * b / bolts, 0.05F, (float)Math.sin(ang) * 0.6F * size * b / bolts);
            Vector3f prev = new Vector3f(ground).add(0, 9.0F, 0);
            for (int k = 1; k <= 8; k++) {
               Vector3f next = new Vector3f(ground).add((rnd(f.seed(), b * 10 + k, 1) - 0.5F) * 0.9F * (8 - k) / 8.0F, 9.0F * (1.0F - k / 8.0F),
                  (rnd(f.seed(), b * 10 + k, 2) - 0.5F) * 0.9F * (8 - k) / 8.0F);
               bar(m, e, vc, prev, next, 0.05F, alpha(glow, 0.45F * flick));
               bar(m, e, vc, prev, next, 0.02F, alpha(bolt, flick));
               prev = next;
            }
         }
         sphere(m, e, vc, 0.2F, 0.8F * size, alpha(bolt, 0.4F * (1.0F - s / 0.35F)));
      }
      float p = 1 - (1 - t) * (1 - t);
      float r = (0.3F + p * 2.6F) * size;
      Companions.ring(m, e, vc, r * 0.88F, r, alpha(0xFFFFE066, a), 0.05F);
      Companions.ring(m, e, vc, 0, 1.1F * size, alpha(0xFF15120E, a * 0.7F), 0.045F);
      for (int i = 0; i < 9; i++) {
         double ang = rnd(f.seed(), i, 3) * Math.PI * 2;
         float len = (0.6F + rnd(f.seed(), i, 4) * 0.9F) * size;
         Vector3f mid = new Vector3f((float)Math.cos(ang + 0.3) * len * 0.5F, 0.055F, (float)Math.sin(ang + 0.3) * len * 0.5F);
         Vector3f end = new Vector3f((float)Math.cos(ang) * len, 0.055F, (float)Math.sin(ang) * len);
         bar(m, e, vc, new Vector3f(0, 0.055F, 0), mid, 0.012F, alpha(glow, a));
         bar(m, e, vc, mid, end, 0.008F, alpha(glow, a));
      }
   }

   /** Void: a dark purple implosion pulls everything in, then snaps out in a ring. */
   private static void maceVoid(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = maceSize(f);
      int purple = 0xFFA24DFF;
      float pull = 0.55F;
      if (t < pull) {
         float k = t / pull;
         float r = (1.6F - k * 1.4F) * size;
         sphere(m, e, vc, 0.3F, r, alpha(0xFF0A0412, 0.5F * (1.0F - k * 0.3F)));
         sphere(m, e, vc, 0.3F, r * 1.15F, alpha(purple, 0.25F));
         for (int i = 0; i < 16; i++) {
            float life = (s * 1.8F + rnd(f.seed(), i, 0)) % 1.0F;
            double ang = rnd(f.seed(), i, 1) * Math.PI * 2 + s * 3;
            float dist = (2.8F * (1 - life) + 0.2F) * size;
            float yy = 0.3F + (rnd(f.seed(), i, 2) - 0.3F) * 1.4F * (1 - life);
            Vector3f p0 = new Vector3f((float)Math.cos(ang) * dist, yy, (float)Math.sin(ang) * dist);
            Vector3f p1 = new Vector3f((float)Math.cos(ang + 0.3) * (dist + 0.5F), yy, (float)Math.sin(ang + 0.3) * (dist + 0.5F));
            bar(m, e, vc, p0, p1, 0.014F, alpha(lighter(purple, 0.4F), life));
         }
         return;
      }
      float k = (t - pull) / (1.0F - pull);
      float r = (0.2F + k * 3.2F) * size;
      Companions.ring(m, e, vc, r * 0.85F, r, alpha(lighter(purple, 0.3F), 1.0F - k), 0.05F);
      Companions.ring(m, e, vc, r * 0.5F, r * 0.56F, alpha(purple, (1.0F - k) * 0.7F), 0.052F);
      if (k < 0.3F) {
         sphere(m, e, vc, 0.3F, 0.3F + k * 3.0F, alpha(0xFFE8D0FF, (1.0F - k / 0.3F) * 0.55F));
      }
   }

   /** Lava: glowing magma cracks spread out, the ground glows and sparks fly. */
   private static void maceLava(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float size = maceSize(f);
      float a = 1 - t * t;
      int magma = 0xFFFF6A1A;
      int hot = 0xFFFFD25C;
      Companions.ring(m, e, vc, 0, 0.9F * size, alpha(magma, a * 0.45F), 0.046F);
      Companions.ring(m, e, vc, 0, 0.45F * size, alpha(hot, a * 0.6F), 0.048F);
      int n = f.height() > 0.5F ? 11 : 8;
      for (int i = 0; i < n; i++) {
         double ang = i * Math.PI * 2 / n + rnd(f.seed(), i, 0) * 0.4;
         float grow = Math.min(1.0F, s / 0.25F);
         float len = (1.2F + rnd(f.seed(), i, 1) * 1.2F) * size * grow;
         Vector3f p0 = new Vector3f(0, 0.055F, 0);
         Vector3f p1 = new Vector3f((float)Math.cos(ang + 0.2) * len * 0.45F, 0.055F, (float)Math.sin(ang + 0.2) * len * 0.45F);
         Vector3f p2 = new Vector3f((float)Math.cos(ang - 0.1) * len, 0.055F, (float)Math.sin(ang - 0.1) * len);
         bar(m, e, vc, p0, p1, 0.035F, alpha(magma, a * 0.8F));
         bar(m, e, vc, p1, p2, 0.022F, alpha(magma, a * 0.8F));
         bar(m, e, vc, p0, p1, 0.015F, alpha(hot, a));
         // Side branch.
         Vector3f b = new Vector3f(p1).add((float)Math.cos(ang + 1.0) * len * 0.3F, 0, (float)Math.sin(ang + 1.0) * len * 0.3F);
         bar(m, e, vc, p1, b, 0.014F, alpha(magma, a * 0.7F));
      }
      for (int i = 0; i < 16; i++) {
         float life = (s * 1.4F + rnd(f.seed(), i, 2)) % 1.0F;
         double ang = rnd(f.seed(), i, 3) * Math.PI * 2;
         float rr = rnd(f.seed(), i, 4) * 1.2F * size;
         cube(m, e, vc, NONE, (float)Math.cos(ang) * rr, life * 1.6F, (float)Math.sin(ang) * rr, 0.025F, alpha(i % 2 == 0 ? hot : magma, a * (1.0F - life)));
      }
   }
}
