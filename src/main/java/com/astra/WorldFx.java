package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Short effects drawn as glowing geometry in the world (like the rendered auras), not particles: the
 * 3D kill effects, the mace smash ring and the heavy smash boom. World space here: y points up, the
 * origin is where the effect started (a player's feet or where the mace landed).
 */
public final class WorldFx {
   static final int FULL = Companions.FULL;

   record Fx(String kind, double x, double y, double z, long start, float seconds, int col, float height, long seed, float yaw) {
   }

   private static final List<Fx> ACTIVE = new CopyOnWriteArrayList<>();

   /** Game tests: every effect shows this moment (seconds since it started); below 0 = real time. */
   public static double testSeconds = -1.0;

   static float secs(Fx f, long now) {
      return testSeconds >= 0.0 ? (float)Math.min(testSeconds, f.seconds * 0.999) : (float)((now - f.start) / 1.0E9);
   }

   /** The running effects (WorldFx5 hides the body under an Obsidian Cut). */
   static List<Fx> running() {
      return ACTIVE;
   }

   private WorldFx() {
   }

   /** The little block face every cube of a kill effect shows (tinted with the effect's colours). */
   private static final net.minecraft.resources.Identifier VOXEL = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "textures/fx/voxel.png");
   /** The drawn kill effects (Minecraft look); mace, jump circles and pop chams stay smooth. */
   private static final java.util.Set<String> KILLS = java.util.Arrays.stream(Effects.KillEffect.values())
      .map(k -> k.render).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toUnmodifiableSet());

   public static void register() {
      com.astra.SafeTick.afterEntities(WorldFx::render);
   }

   /** Starts an effect; seconds = how long it lasts, height = the body's height (kill effects). */
   public static void add(String kind, Vec3 at, float seconds, int col, float height) {
      add(kind, at, seconds, col, height, 0.0F);
   }

   /** yaw: which way it faces (the pop chams ghost looks where the player looked). */
   public static void add(String kind, Vec3 at, float seconds, int col, float height, float yaw) {
      if (ACTIVE.size() > 40) {
         ACTIVE.remove(0);
      }

      ACTIVE.add(new Fx(kind, at.x, at.y, at.z, System.nanoTime(), seconds * (float)Trails.fxLength, 0xFF000000 | col, height, System.nanoTime() ^ kind.hashCode(), yaw));
   }

   public static void clear() {
      ACTIVE.clear();
   }

   /** Gametest: an effect of this kind is running. */
   public static boolean activeForTest(String kind) {
      return ACTIVE.stream().anyMatch(f -> f.kind.equals(kind));
   }

   private static void render(WorldRenderContext ctx) {
      if (ACTIVE.isEmpty()) {
         return;
      }

      long now = System.nanoTime();
      ACTIVE.removeIf(f -> secs(f, now) > f.seconds);
      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      for (Fx f : ACTIVE) {
         float secs = secs(f, now);
         float t = Math.min(1.0F, secs / f.seconds);
         ms.pushPose();
         ms.translate(f.x - cam.x, f.y - cam.y, f.z - cam.z);
         if (WorldFx5.drawFx(ctx, ms, f, t, secs)) {
            ms.popPose();
            continue;
         }

         boolean blocky = KILLS.contains(f.kind);
         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(blocky ? VOXEL : SongPanel.white()), (e, vc) -> {
            Companions.BLOCKY = blocky;
            try {
               draw(f, t, secs, e.pose(), e, vc);
            } finally {
               Companions.BLOCKY = false;
            }
         });
         ms.popPose();
      }
   }

   private static void draw(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      switch (f.kind) {
         case "rune_seal" -> runeSeal(f, t, s, m, e, vc);
         case "light_pillar" -> lightPillar(f, t, s, m, e, vc);
         case "shatter" -> shatter(f, t, s, m, e, vc);
         case "shockwave" -> shockwave(f, t, m, e, vc, 1.0F);
         case "black_hole" -> blackHole(f, t, s, m, e, vc);
         case "ascension" -> ascension(f, t, s, m, e, vc);
         case "pixel_burst" -> pixelBurst(f, s, t, m, e, vc);
         case "flame_crown" -> flameCrown(f, t, s, m, e, vc);
         case "mace" -> mace(f, t, s, m, e, vc, false);
         case "mace_heavy" -> mace(f, t, s, m, e, vc, true);
         case "boom" -> boom(f, t, m, e, vc);
         case "jump" -> jump(f, t, m, e, vc);
         default -> WorldFx2.draw(f, t, s, m, e, vc);
      }
   }

   // --- helpers ----------------------------------------------------------------------------------

   static int alpha(int col, float a) {
      return (int)(Math.max(0, Math.min(1, a)) * 255) << 24 | col & 0xFFFFFF;
   }

   static int lighter(int col, float k) {
      int r = (int)((col >> 16 & 255) + (255 - (col >> 16 & 255)) * k);
      int g = (int)((col >> 8 & 255) + (255 - (col >> 8 & 255)) * k);
      int b = (int)((col & 255) + (255 - (col & 255)) * k);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   /** Fades in quickly, holds, then fades out over the last part. */
   static float fade(float t, float in, float out) {
      return Math.min(Math.min(1.0F, t / in), Math.min(1.0F, (1.0F - t) / out));
   }

   static float rnd(long seed, int i, int k) {
      long h = seed * 6364136223846793005L + i * 1442695040888963407L + k * 0x9E3779B97F4A7C15L;
      h ^= h >>> 33;
      h *= 0xff51afd7ed558ccdL;
      h ^= h >>> 33;
      return (h >>> 40) / (float)(1L << 24);
   }

   static void cube(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, Quaternionf rot, float x, float y, float z, float r, int argb) {
      Matrix4f at = new Matrix4f(m).translate(x, y, z);
      Companions.box(at, e, vc, rot, -r, -r, -r, r, r, r, argb, FULL);
   }

   /** A sphere from stacked frustums (see-through when the colour is). */
   static void sphere(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float cy, float radius, int argb) {
      int bands = 10;
      for (int i = 0; i < bands; i++) {
         double a0 = Math.PI * i / bands;
         double a1 = Math.PI * (i + 1) / bands;
         Companions.cone(m, e, vc, (float)Math.sin(a0) * radius, (float)Math.sin(a1) * radius, cy + (float)Math.cos(a0) * radius, cy + (float)Math.cos(a1) * radius, argb);
      }
   }

   /** A see-through ball around the origin (crystal glow). */
   static void orb(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float radius, int argb) {
      sphere(m, e, vc, 0.0F, radius, argb);
   }

   /** A thin bar from a to b (square cross-section). */
   static void bar(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, Vector3f a, Vector3f b, float w, int argb) {
      Vector3f d = new Vector3f(b).sub(a);
      float len = d.length();
      if (len < 1.0E-4F) {
         return;
      }

      Quaternionf rot = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), d.normalize());
      Matrix4f at = new Matrix4f(m).translate(new Vector3f(a).add(b).mul(0.5F));
      Companions.box(at, e, vc, rot, -w, -len / 2, -w, w, len / 2, w, argb, FULL);
   }

   // --- kill effects -----------------------------------------------------------------------------

   private static void runeSeal(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.08F, 0.35F);
      float grow = Math.min(1.0F, s / 0.35F);
      float r = 1.5F * (1 - (1 - grow) * (1 - grow));
      Matrix4f g = new Matrix4f(m).translate(0, 0.03F, 0).rotateY(s * 1.2F);
      Companions.ring(g, e, vc, r * 0.94F, r, alpha(f.col, a), 0);
      Companions.ring(g, e, vc, r * 0.7F, r * 0.73F, alpha(f.col, a * 0.85F), 0.002F);
      Companions.ring(g, e, vc, 0, r, alpha(f.col, a * 0.12F), -0.002F);
      for (int i = 0; i < 12; i++) {
         double ang = i * Math.PI * 2 / 12;
         Matrix4f k = new Matrix4f(g).translate((float)Math.cos(ang) * r * 0.835F, 0.003F, (float)Math.sin(ang) * r * 0.835F).rotateY((float)-ang);
         Companions.box(k, e, vc, new Quaternionf().rotateY(i % 2 == 0 ? 0.7F : -0.7F), -0.09F * r, 0, -0.015F, 0.09F * r, 0.004F, 0.015F, alpha(f.col, a), FULL);
      }

      // Hexagram turning the other way.
      Matrix4f in = new Matrix4f(m).translate(0, 0.035F, 0).rotateY(-s * 1.8F);
      for (int tri = 0; tri < 2; tri++) {
         for (int i = 0; i < 3; i++) {
            double a0 = i * Math.PI * 2 / 3 + tri * Math.PI / 3;
            double a1 = (i + 1) * Math.PI * 2 / 3 + tri * Math.PI / 3;
            bar(in, e, vc, new Vector3f((float)Math.cos(a0) * r * 0.68F, 0, (float)Math.sin(a0) * r * 0.68F),
               new Vector3f((float)Math.cos(a1) * r * 0.68F, 0, (float)Math.sin(a1) * r * 0.68F), 0.012F, alpha(f.col, a * 0.9F));
         }
      }

      // The seal closes: a column of light shoots up, then thins out.
      if (s > 0.3F) {
         float c = Math.min(1.0F, (s - 0.3F) / 0.25F);
         float h = 6.0F * c;
         float w = 0.55F * (1.0F - t * 0.6F);
         Companions.cone(m, e, vc, w, w * 0.6F, 0, h, alpha(lighter(f.col, 0.4F), a * 0.45F));
         Companions.cone(m, e, vc, w * 0.4F, w * 0.25F, 0, h, alpha(lighter(f.col, 0.8F), a * 0.8F));
      }

      for (int i = 0; i < 14; i++) {
         float life = (s * 0.8F + rnd(f.seed, i, 0)) % 1.0F;
         double ang = rnd(f.seed, i, 1) * Math.PI * 2;
         float rr = r * (0.3F + 0.6F * rnd(f.seed, i, 2));
         cube(m, e, vc, new Quaternionf().rotateY(s * 3 + i), (float)Math.cos(ang) * rr, life * 2.5F, (float)Math.sin(ang) * rr, 0.04F, alpha(lighter(f.col, 0.5F), a * (1 - life)));
      }
   }

   private static void lightPillar(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.05F, 0.5F);
      float flash = Math.max(0, 1.0F - s / 0.25F);
      float w = 0.35F + 0.5F * flash;
      Companions.cone(m, e, vc, w, w * 0.8F, 0, 40, alpha(f.col, a * 0.35F));
      Companions.cone(m, e, vc, w * 0.45F, w * 0.35F, 0, 40, alpha(lighter(f.col, 0.85F), a * 0.85F));
      for (int i = 0; i < 3; i++) {
         float p = Math.min(1.0F, (s - i * 0.15F) / 0.7F);
         if (p > 0 && p < 1) {
            float r = 0.4F + p * 2.6F;
            Companions.ring(m, e, vc, r * 0.9F, r, alpha(f.col, (1 - p) * 0.9F), 0.03F + i * 0.002F);
         }
      }

      // Light motes spiralling up the beam.
      for (int i = 0; i < 16; i++) {
         float life = (s * 0.6F + i / 16.0F) % 1.0F;
         double ang = i * 2.4 + s * 3.0;
         float rr = w + 0.15F;
         cube(m, e, vc, new Quaternionf(), (float)Math.cos(ang) * rr, life * 7.0F, (float)Math.sin(ang) * rr, 0.035F, alpha(lighter(f.col, 0.7F), a * (1 - life)));
      }
   }

   private static void shatter(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.02F, 0.4F);
      float cy = f.height * 0.55F;
      // A crystal flash where the body was.
      if (s < 0.35F) {
         float k = s / 0.35F;
         sphere(m, e, vc, cy, 0.4F + k * 0.6F, alpha(lighter(f.col, 0.6F), (1 - k) * 0.6F));
      }

      for (int i = 0; i < 26; i++) {
         float vx = (rnd(f.seed, i, 0) - 0.5F) * 6.0F;
         float vz = (rnd(f.seed, i, 1) - 0.5F) * 6.0F;
         float vy = 2.0F + rnd(f.seed, i, 2) * 4.0F;
         float x = vx * s;
         float z = vz * s;
         float y = cy + vy * s - 4.9F * s * s;
         if (y < 0.05F) {
            y = 0.05F;
         }

         float len = 0.12F + rnd(f.seed, i, 3) * 0.2F;
         Quaternionf rot = new Quaternionf().rotateXYZ(s * (3 + i % 5), s * (2 + i % 3), i);
         Matrix4f at = new Matrix4f(m).translate(x, y, z);
         int c = i % 3 == 0 ? lighter(f.col, 0.6F) : f.col;
         Companions.box(at, e, vc, rot, -0.025F, -len, -0.025F, 0.025F, len, 0.025F, alpha(c, a * 0.9F), FULL);
      }
   }

   static void shockwave(Fx f, float t, Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float size) {
      for (int i = 0; i < 3; i++) {
         float p = Math.min(1.0F, Math.max(0, (t - i * 0.12F) / 0.75F));
         if (p <= 0 || p >= 1) {
            continue;
         }

         float r = (0.3F + p * 3.2F) * size;
         Companions.ring(m, e, vc, r * 0.88F, r, alpha(i == 0 ? lighter(f.col, 0.5F) : f.col, (1 - p) * 0.95F), 0.04F + i * 0.002F);
      }

      float p = Math.min(1.0F, t / 0.6F);
      if (p < 1) {
         Matrix4f d = new Matrix4f(m).scale(1, 0.55F, 1);
         sphere(d, e, vc, 0, (0.4F + p * 2.6F) * size, alpha(f.col, (1 - p) * 0.35F));
      }
   }

   private static void blackHole(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float cy = f.height * 0.6F;
      float size = t < 0.7F ? Math.min(1.0F, t / 0.2F) : Math.max(0, 1.0F - (t - 0.7F) / 0.3F);
      float r = 0.55F * size;
      sphere(m, e, vc, cy, r, 0xF0050208);
      sphere(m, e, vc, cy, r * 1.25F, alpha(f.col, 0.25F * size));
      Matrix4f disc = new Matrix4f(m).translate(0, cy, 0).rotateX(0.35F).rotateY(s * 4.0F);
      Companions.ring(disc, e, vc, r * 1.3F, r * 2.4F, alpha(f.col, 0.55F * size), 0);
      Companions.ring(disc, e, vc, r * 1.25F, r * 1.45F, alpha(lighter(f.col, 0.7F), 0.9F * size), 0.002F);
      // Streaks pulled in.
      for (int i = 0; i < 18; i++) {
         float life = (s * 1.2F + rnd(f.seed, i, 0)) % 1.0F;
         double ang = rnd(f.seed, i, 1) * Math.PI * 2 + s * 2;
         float dist = 2.6F * (1 - life) + r;
         float yy = cy + (rnd(f.seed, i, 2) - 0.5F) * 1.2F * (1 - life);
         Vector3f p0 = new Vector3f((float)Math.cos(ang) * dist, yy, (float)Math.sin(ang) * dist);
         Vector3f p1 = new Vector3f((float)Math.cos(ang + 0.25) * (dist + 0.5F), yy, (float)Math.sin(ang + 0.25) * (dist + 0.5F));
         bar(m, e, vc, p0, p1, 0.012F, alpha(lighter(f.col, 0.4F), size * life));
      }
   }

   private static void ascension(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.1F, 0.35F);
      float rise = f.height + 0.3F + t * t * 3.5F;
      int gold = lighter(f.col, 0.35F);
      Matrix4f halo = new Matrix4f(m).translate(0, rise, 0).rotateY(s * 2.0F);
      Companions.ring(halo, e, vc, 0.28F, 0.36F, alpha(gold, a), 0);
      Companions.ring(halo, e, vc, 0.22F, 0.42F, alpha(gold, a * 0.25F), -0.002F);
      // Soft beam from the sky.
      Companions.cone(m, e, vc, 0.32F, 0.1F, 0, 12, alpha(f.col, a * 0.1F));
      Companions.cone(m, e, vc, 0.12F, 0.04F, 0, 12, alpha(lighter(f.col, 0.8F), a * 0.3F));
      // Two light wings behind the halo, opening.
      float open = Math.min(1.0F, s / 0.6F);
      for (int side = -1; side <= 1; side += 2) {
         for (int k = 0; k < 5; k++) {
            float ang = (0.25F + k * 0.22F) * open;
            float len = 0.9F - k * 0.12F;
            Vector3f root = new Vector3f(side * 0.1F, rise - 0.5F, 0.15F);
            Vector3f tip = new Vector3f(root).add(side * (float)Math.cos(ang) * len, (float)Math.sin(ang) * len * 0.8F - 0.1F * k, 0.1F);
            bar(m, e, vc, root, tip, 0.03F - k * 0.003F, alpha(lighter(f.col, 0.6F), a * 0.8F));
         }
      }

      for (int i = 0; i < 12; i++) {
         float life = (s * 0.5F + rnd(f.seed, i, 0)) % 1.0F;
         float x = (rnd(f.seed, i, 1) - 0.5F) * 2.0F;
         float z = (rnd(f.seed, i, 2) - 0.5F) * 2.0F;
         float y = rise + 0.5F - life * 3.0F;
         Quaternionf rot = new Quaternionf().rotateZ((float)Math.sin(s * 3 + i) * 0.6F);
         Matrix4f at = new Matrix4f(m).translate(x + (float)Math.sin(s * 2 + i) * 0.2F, y, z);
         Companions.box(at, e, vc, rot, -0.06F, -0.005F, -0.02F, 0.06F, 0.005F, 0.02F, alpha(0xFFFFFF, a * (1 - life)), FULL);
      }
   }

   private static void pixelBurst(Fx f, float s, float t, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.02F, 0.3F);
      float cy = f.height * 0.5F;
      for (int i = 0; i < 44; i++) {
         float vx = (rnd(f.seed, i, 0) - 0.5F) * 5.0F;
         float vz = (rnd(f.seed, i, 1) - 0.5F) * 5.0F;
         float vy = 1.5F + rnd(f.seed, i, 2) * 4.5F;
         float y = cy + vy * s - 6.0F * s * s;
         float x = vx * s;
         float z = vz * s;
         if (y < 0.06F) {
            // A little bounce on the ground.
            float tg = (vy + (float)Math.sqrt(vy * vy + 24.0F * cy)) / 12.0F;
            float after = s - tg;
            y = 0.06F + Math.max(0, vy * 0.3F * after - 6.0F * after * after);
            x = vx * (tg + after * 0.4F);
            z = vz * (tg + after * 0.4F);
         }

         float size = 0.06F * (1 - t * 0.6F);
         int c = i % 4 == 0 ? 0xFFFFFFFF : i % 4 == 1 ? lighter(f.col, 0.5F) : f.col;
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 4 + i, s * 3, 0), x, y, z, size, alpha(c, a));
      }

      if (s < 0.25F) {
         float k = s / 0.25F;
         sphere(m, e, vc, cy, 0.3F + k * 0.7F, alpha(0xFFFFFF, (1 - k) * 0.5F));
      }
   }

   private static void flameCrown(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float a = fade(t, 0.1F, 0.35F);
      int hot = 0xFFFFD25C;
      for (int i = 0; i < 12; i++) {
         double ang = i * Math.PI * 2 / 12 + s * (1.0 + t * 2.0);
         float r = 0.75F + 0.25F * (float)Math.sin(s * 3 + i);
         float base = t * 2.2F;
         float flick = 0.7F + 0.3F * (float)Math.sin(s * 14 + i * 1.7);
         float h = (0.7F + 0.5F * rnd(f.seed, i, 0)) * flick * (1 - t * 0.5F);
         Matrix4f at = new Matrix4f(m).translate((float)Math.cos(ang) * r, base, (float)Math.sin(ang) * r);
         Companions.cone(at, e, vc, 0.16F, 0.0F, 0, h, alpha(f.col, a * 0.75F));
         Companions.cone(at, e, vc, 0.08F, 0.0F, 0, h * 0.7F, alpha(hot, a * 0.9F));
      }

      Companions.ring(m, e, vc, 0.6F, 1.05F, alpha(f.col, a * 0.35F), 0.03F + t * 2.2F);
      for (int i = 0; i < 16; i++) {
         float life = (s * 1.3F + rnd(f.seed, i, 1)) % 1.0F;
         double ang = rnd(f.seed, i, 2) * Math.PI * 2;
         cube(m, e, vc, new Quaternionf(), (float)Math.cos(ang) * 0.8F, t * 2.2F + life * 1.8F, (float)Math.sin(ang) * 0.8F, 0.03F, alpha(hot, a * (1 - life)));
      }
   }

   // --- mace -------------------------------------------------------------------------------------

   private static void mace(Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc, boolean heavy) {
      float size = (heavy ? 1.5F : 1.0F) * Effects.maceSize / 100.0F;
      float p = 1 - (1 - t) * (1 - t);
      float r = (0.3F + p * 2.4F) * size;
      float a = 1 - t;
      Companions.ring(m, e, vc, r * 0.86F, r, alpha(lighter(f.col, 0.4F), a), 0.05F);
      Companions.ring(m, e, vc, r * 0.55F, r * 0.62F, alpha(f.col, a * 0.7F), 0.052F);
      Companions.ring(m, e, vc, 0, r * 0.86F, alpha(f.col, a * 0.15F), 0.048F);
      // Cracks running out from the impact.
      int cracks = heavy ? 10 : 7;
      for (int i = 0; i < cracks; i++) {
         double ang = i * Math.PI * 2 / cracks + rnd(f.seed, i, 0) * 0.4;
         float len = Math.min(1.0F, s / 0.15F) * (0.8F + rnd(f.seed, i, 1) * 0.8F) * size;
         Vector3f mid = new Vector3f((float)Math.cos(ang + 0.15) * len * 0.5F, 0.055F, (float)Math.sin(ang + 0.15) * len * 0.5F);
         Vector3f end = new Vector3f((float)Math.cos(ang) * len, 0.055F, (float)Math.sin(ang) * len);
         bar(m, e, vc, new Vector3f(0, 0.055F, 0), mid, 0.012F, alpha(lighter(f.col, 0.6F), a));
         bar(m, e, vc, mid, end, 0.008F, alpha(lighter(f.col, 0.6F), a));
      }

      // Debris thrown up.
      int n = heavy ? 12 : 7;
      for (int i = 0; i < n; i++) {
         double ang = rnd(f.seed, i, 2) * Math.PI * 2;
         float sp = (1.2F + rnd(f.seed, i, 3) * 1.8F) * size;
         float vy = (2.5F + rnd(f.seed, i, 4) * 2.5F) * (heavy ? 1.3F : 1.0F);
         float y = Math.max(0.06F, vy * s - 7.0F * s * s);
         float k = Effects.maceSize / 100.0F;
         cube(m, e, vc, new Quaternionf().rotateXYZ(s * 6 + i, s * 4, 0), (float)Math.cos(ang) * sp * s, y * Math.max(0.5F, k), (float)Math.sin(ang) * sp * s, 0.035F * (1 - t * 0.5F),
            alpha(i % 3 == 0 ? f.col : 0xFF4A4A52, a));
      }
   }

   /** Jump Circles: a thin ring and a soft fill spreading out from your feet. */
   private static void jump(Fx f, float t, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float p = 1 - (1 - t) * (1 - t);
      float r = 0.25F + p * 0.95F;
      float a = 1 - t;
      Companions.ring(m, e, vc, r * 0.9F, r, alpha(lighter(f.col, 0.3F), a), 0.03F);
      Companions.ring(m, e, vc, r * 0.55F, r * 0.9F, alpha(f.col, a * 0.18F), 0.028F);
   }

   /** The heavy smash boom: a flash, a tall shock dome and a ring of dust kicked up. */
   private static void boom(Fx f, float t, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      m = new Matrix4f(m).scale(Effects.maceSize / 100.0F);
      if (t < 0.25F) {
         float k = t / 0.25F;
         sphere(m, e, vc, 0.3F, 0.5F + k * 1.2F, alpha(0xFFFFFF, (1 - k) * 0.7F));
      }

      float p = Math.min(1.0F, t / 0.8F);
      if (p < 1) {
         sphere(m, e, vc, 0, 0.6F + p * 4.5F, alpha(f.col, (1 - p) * 0.3F));
         Companions.ring(m, e, vc, (0.6F + p * 4.5F) * 0.9F, 0.6F + p * 4.5F, alpha(lighter(f.col, 0.5F), (1 - p)), 0.06F);
      }

      // Dust wall rising at the edge.
      float q = Math.min(1.0F, t / 0.6F);
      float rr = 0.8F + q * 3.0F;
      Companions.cone(m, e, vc, rr, rr * 1.15F, 0.05F, 0.05F + 1.1F * (1 - q), alpha(0xFF8C8478, (1 - t) * 0.3F));
   }
}
