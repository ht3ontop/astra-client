package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The world effects of {@link StunSlamStreak}. Every level keeps what the one before had and adds one thing:
 * 1 a shield of light breaks in two over a ring on the floor, 2 splinters, 3 a blade of light from above, 4 glowing
 * cracks in the floor, 5 a circle of blades, 6 a black sun behind the target. Drawn as glowing geometry, no particles.
 */
final class StunSlamFx {
   private static final int FULL = Companions.FULL;
   private static final float[] SECONDS = {0.8F, 0.95F, 1.05F, 1.4F, 1.6F, 2.1F};
   /** Second colour of each level: light parts lean to white, level 6 to ember. */
   private static final int[] EDGE = {0x7F92B8, 0x2F7DE0, 0x5A28E0, 0xB00A28, 0xE07A10, 0xFF8A3D};
   /** Half of a heater shield, top middle to tip (x, y), about one block wide. */
   private static final float[][] SHIELD = {{0.0F, 0.62F}, {0.22F, 0.55F}, {0.46F, 0.55F}, {0.46F, 0.1F}, {0.38F, -0.22F}, {0.22F, -0.48F}, {0.0F, -0.66F}};
   /** The break, from the upper right to the lower left edge. */
   private static final float[][] BREAK = {{0.46F, 0.42F}, {0.16F, 0.26F}, {0.24F, 0.08F}, {-0.1F, -0.02F}, {-0.02F, -0.2F}, {-0.36F, -0.27F}};

   private record Fx(int level, double x, double y, double z, float height, long start, float size, long seed) {
      float seconds() {
         return SECONDS[this.level - 1];
      }
   }

   private static final List<Fx> ACTIVE = new ArrayList<>();
   /** Game tests: every effect shows this moment (seconds since it started); below 0 = real time. */
   static double testSeconds = -1.0;

   private StunSlamFx() {
   }

   static void register() {
      SafeTick.afterEntities(StunSlamFx::render);
   }

   static void clear() {
      ACTIVE.clear();
   }

   static void add(int level, int count, Vec3 at, float height) {
      if (ACTIVE.size() >= 4) {
         ACTIVE.remove(0);
      }

      // Past the last level it still grows a little with every slam.
      float size = StunSlamStreak.size / 100.0F * (1.0F + Math.min(0.25F, Math.max(0, count - 10) * 0.02F));
      ACTIVE.add(new Fx(level, at.x, floor(at), at.z, height, System.nanoTime(), size, System.nanoTime()));
   }

   /** The floor under the target (it may be in the air), at most four blocks down. */
   private static double floor(Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      for (int i = 0; mc.level != null && i < 5; i++) {
         BlockPos p = BlockPos.containing(at.x, at.y + 0.01 - i, at.z);
         VoxelShape shape = mc.level.getBlockState(p).getCollisionShape(mc.level, p);
         if (!shape.isEmpty()) {
            double top = p.getY() + shape.max(Direction.Axis.Y);
            if (top <= at.y + 0.5) {
               return top;
            }
         }
      }

      return at.y;
   }

   private static void render(WorldRenderContext ctx) {
      if (ACTIVE.isEmpty()) {
         return;
      }

      long now = System.nanoTime();
      ACTIVE.removeIf(f -> testSeconds < 0.0 && (now - f.start) / 1.0E9 > f.seconds());
      var camera = ctx.worldState().cameraRenderState;
      Vec3 cam = camera.pos;
      Vector3f fwd = camera.orientation.transform(new Vector3f(0.0F, 0.0F, -1.0F));
      float yaw = (float)Math.atan2(-fwd.x, -fwd.z);
      PoseStack ms = ctx.matrices();
      for (Fx f : ACTIVE) {
         float h = testSeconds >= 0.0 ? (float)testSeconds : (float)((now - f.start) / 1.0E9);
         // Close to you the parts in front of the target get smaller and fainter, so you still see who you fight.
         float near = Math.max(0.42F, clamp((float)(cam.distanceTo(new Vec3(f.x, f.y + 1.2, f.z)) - 0.6) / 3.4F));
         ms.pushPose();
         ms.translate(f.x - cam.x, f.y - cam.y, f.z - cam.z);
         if (f.level >= 6) {
            ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> sunDisc(f, h, yaw, e, vc));
         }

         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.lightning(), (e, vc) -> glow(f, h, yaw, near, new Matrix4f(e.pose()).scale(f.size), vc));
         ms.popPose();
      }
   }

   // --- the parts --------------------------------------------------------------------------------

   private static void glow(Fx f, float h, float yaw, float near, Matrix4f m, VertexConsumer vc) {
      int main = StunSlamStreak.COLOURS[f.level - 1];
      int edge = EDGE[f.level - 1];
      rings(f, h, m, vc, main, edge);
      brokenShield(f, h, near, new Matrix4f(m).translate(0, f.height * 0.58F / f.size, 0).rotateY(yaw).translate(0, 0, 0.5F), vc, main, edge);
      if (f.level >= 2) {
         splinters(f, h, m, vc, main, edge);
      }

      if (f.level >= 3) {
         strike(f, h, near, new Matrix4f(m).rotateY(yaw), vc, main, edge);
      }

      if (f.level >= 4) {
         cracks(f, h, m, vc, main, edge);
      }

      if (f.level >= 5) {
         blades(f, h, m, vc, main, edge);
      }

      if (f.level >= 6) {
         corona(f, h, sun(f, h, yaw, m), vc);
      }
   }

   private static void rings(Fx f, float h, Matrix4f m, VertexConsumer vc, int main, int edge) {
      int n = f.level >= 5 ? 3 : f.level >= 2 ? 2 : 1;
      for (int i = 0; i < n; i++) {
         float p = clamp((h - i * 0.11F) / 0.62F);
         if (p <= 0.0F || p >= 1.0F) {
            continue;
         }

         float r = 0.35F + out(p) * (1.55F + 0.22F * f.level) * (1.0F - i * 0.2F);
         float a = (1.0F - p) * (1.0F - p) * (i == 0 ? 1.0F : 0.6F);
         float y = 0.03F + i * 0.006F;
         band(m, vc, y, r * 0.62F, r * 0.96F, argb(edge, 0.0F), argb(edge, a * 0.55F));
         band(m, vc, y + 0.002F, r * 0.96F, r, argb(main, a), argb(main, a));
         band(m, vc, y, r, r * 1.12F, argb(edge, a * 0.5F), argb(edge, 0.0F));
      }
   }

   /** A shield outline of light splits along the break and its halves fall apart. */
   private static void brokenShield(Fx f, float h, float near, Matrix4f m, VertexConsumer vc, int main, int edge) {
      float p = clamp(h / 0.6F);
      if (p >= 1.0F) {
         return;
      }

      float a = Math.min(1.0F, h / 0.04F) * (1.0F - ease(p)) * (0.4F + 0.6F * near);
      float s = (1.05F + 0.05F * f.level) * near;
      float gap = 0.03F + 0.42F * out(p);
      for (int half = 0; half < 2; half++) {
         float sign = half == 0 ? 1.0F : -1.0F;
         // Upper left half goes up and left, the lower right one down and right.
         Matrix4f k = new Matrix4f(m).scale(s).translate(-sign * gap * 0.6F, sign * gap * 0.55F - 0.3F * p * p, 0.0F).rotateZ(sign * 0.35F * p);
         List<float[]> line = half(half == 0);
         for (int i = 0; i + 1 < line.size(); i++) {
            float[] u = line.get(i);
            float[] v = line.get(i + 1);
            boolean cut = i >= line.size() - BREAK.length;
            line(k, vc, u, v, 0.012F, cut ? 0.035F : 0.024F, argb(cut ? 0xFFFFFF : main, a), false);
            line(k, vc, u, v, 0.0F, 0.11F, argb(edge, a * 0.55F), true);
         }
      }
   }

   /** One half of the shield as a line: the outline first, the break last. */
   private static List<float[]> half(boolean upper) {
      List<float[]> out = new ArrayList<>();
      int n = SHIELD.length;
      if (upper) {
         // lower left end of the break, up the left side, over the top to the upper right end
         out.add(BREAK[BREAK.length - 1]);
         for (int i = 3; i >= 0; i--) {
            out.add(new float[]{-SHIELD[i][0], SHIELD[i][1]});
         }

         out.add(SHIELD[1]);
         out.add(SHIELD[2]);
         for (float[] b : BREAK) {
            out.add(b);
         }
      } else {
         for (int i = 3; i < n; i++) {
            out.add(SHIELD[i]);
         }

         out.add(0, BREAK[0]);
         for (int i = n - 2; i >= 4; i--) {
            out.add(new float[]{-SHIELD[i][0], SHIELD[i][1]});
         }

         for (int i = BREAK.length - 1; i >= 0; i--) {
            out.add(BREAK[i]);
         }
      }

      return out;
   }

   private static void splinters(Fx f, float h, Matrix4f m, VertexConsumer vc, int main, int edge) {
      int n = 6 + f.level * 4;
      float life = 0.75F + 0.06F * f.level;
      float p = clamp(h / life);
      if (p >= 1.0F) {
         return;
      }

      float cy = f.height * 0.6F / f.size;
      for (int i = 0; i < n; i++) {
         double ang = (i + WorldFx.rnd(f.seed, i, 0)) * Math.PI * 2 / n;
         float speed = 1.6F + 2.2F * WorldFx.rnd(f.seed, i, 1);
         float up = 0.6F + 3.0F * WorldFx.rnd(f.seed, i, 2);
         float d = speed * h * (1.0F - 0.35F * p);
         float y = cy + up * h - 4.2F * h * h;
         if (y < 0.05F) {
            continue;
         }

         float len = (0.1F + 0.16F * WorldFx.rnd(f.seed, i, 3)) * (1.0F - 0.6F * p);
         Matrix4f k = new Matrix4f(m).translate((float)Math.cos(ang) * d, y, (float)Math.sin(ang) * d)
            .rotateXYZ(h * (4 + i % 5) + i, h * (3 + i % 4), i);
         int c = i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? main : edge;
         diamond(k, vc, len, len * 0.28F, argb(c, 0.95F * (1.0F - p * p)));
      }
   }

   /** A slender blade of light comes down through the shield, then thins out. */
   private static void strike(Fx f, float h, float near, Matrix4f m, VertexConsumer vc, int main, int edge) {
      float p = clamp(h / 0.6F);
      if (p >= 1.0F) {
         return;
      }

      float drop = 1.0F - out(clamp(h / 0.1F));
      float top = 3.6F + 0.35F * f.level;
      float thin = 1.0F - ease(p);
      float w = 0.09F * thin * near;
      Matrix4f k = new Matrix4f(m).translate(0, drop * 4.0F, 0);
      for (int i = 0; i < 2; i++) {
         Matrix4f q = i == 0 ? k : new Matrix4f(k).rotateY((float)Math.PI / 2);
         core(q, vc, top, 0.35F, w, argb(main, thin), argb(0xFFFFFF, thin));
         blade(q, vc, 0.0F, top, 0.35F, w * 4.0F, argb(edge, 0.0F), argb(edge, 0.55F * thin));
      }
   }

   private static void cracks(Fx f, float h, Matrix4f m, VertexConsumer vc, int main, int edge) {
      float len = f.seconds();
      float grow = out(clamp((h - 0.04F) / 0.22F));
      float a = 1.0F - ease((h - 0.35F) / (len - 0.35F));
      if (grow <= 0.0F || a <= 0.0F) {
         return;
      }

      int rays = 5 + f.level;
      for (int i = 0; i < rays; i++) {
         double ang = (i + 0.7 * WorldFx.rnd(f.seed, i, 5)) * Math.PI * 2 / rays;
         float reach = (1.5F + 1.2F * WorldFx.rnd(f.seed, i, 6)) * grow;
         float px = 0.0F;
         float pz = 0.0F;
         int steps = 6;
         for (int s = 1; s <= steps; s++) {
            double turn = ang + (WorldFx.rnd(f.seed, i * 16 + s, 7) - 0.5) * 0.75;
            float r = reach * s / steps;
            float nx = (float)Math.cos(turn) * r;
            float nz = (float)Math.sin(turn) * r;
            float w = 0.05F * (1.0F - (s - 1) / (float)steps) * (0.4F + 0.6F * a);
            float w1 = 0.05F * (1.0F - s / (float)steps) * (0.4F + 0.6F * a);
            floorLine(m, vc, px, pz, nx, nz, 0.024F, w * 4.5F, w1 * 4.5F, argb(edge, 0.4F * a));
            floorLine(m, vc, px, pz, nx, nz, 0.028F, w, w1, argb(main, a));
            px = nx;
            pz = nz;
         }
      }
   }

   /** Blades of light stand up out of the floor in a circle and sink back. */
   private static void blades(Fx f, float h, Matrix4f m, VertexConsumer vc, int main, int edge) {
      int n = f.level >= 6 ? 14 : 11;
      float len = f.seconds();
      for (int i = 0; i < n; i++) {
         float d = h - 0.1F - 0.012F * i;
         float up = out(clamp(d / 0.18F)) * (1.0F - ease((h - len * 0.5F) / (len * 0.42F)));
         if (up <= 0.01F) {
            continue;
         }

         double ang = i * Math.PI * 2 / n;
         float r = 1.95F;
         float tall = (0.9F + 0.45F * WorldFx.rnd(f.seed, i, 9)) * up;
         // Leaning outwards like a crown.
         Matrix4f k = new Matrix4f(m).rotateY((float)-ang).translate(r, 0, 0).rotateZ(-0.24F).rotateY((float)Math.PI / 2);
         core(k, vc, tall, 0.3F, 0.065F, argb(main, 0.9F * up), argb(0xFFFFFF, up));
         blade(k, vc, 0.0F, tall, 0.3F, 0.2F, argb(edge, 0.0F), argb(edge, 0.5F * up));
      }
   }

   // --- the black sun ----------------------------------------------------------------------------

   private static float sunSize(Fx f, float h) {
      return out(clamp((h - 0.08F) / 0.3F)) * (1.0F - ease((h - 1.55F) / 0.45F));
   }

   private static Matrix4f sun(Fx f, float h, float yaw, Matrix4f m) {
      return new Matrix4f(m).translate(0, 1.95F, 0).rotateY(yaw).translate(0, 0, -0.95F).scale(Math.max(0.001F, sunSize(f, h)));
   }

   private static final float SUN = 1.2F;

   private static void sunDisc(Fx f, float h, float yaw, PoseStack.Pose e, VertexConsumer vc) {
      float k = sunSize(f, h);
      if (k <= 0.01F) {
         return;
      }

      Matrix4f m = sun(f, h, yaw, new Matrix4f(e.pose()).scale(f.size));
      int black = argb(0x050407, 0.97F * Math.min(1.0F, k * 2.0F));
      int n = 48;
      for (int i = 0; i < n; i += 2) {
         float[] a = point(i, n, SUN);
         float[] b = point(i + 1, n, SUN);
         float[] c = point(i + 2, n, SUN);
         solid(vc, m, e, 0, 0, black);
         solid(vc, m, e, a[0], a[1], black);
         solid(vc, m, e, b[0], b[1], black);
         solid(vc, m, e, c[0], c[1], black);
      }
   }

   private static void corona(Fx f, float h, Matrix4f m, VertexConsumer vc) {
      float k = sunSize(f, h);
      if (k <= 0.01F) {
         return;
      }

      int n = 72;
      for (int i = 0; i < n; i++) {
         float[] a = point(i, n, 1.0F);
         float[] b = point(i + 1, n, 1.0F);
         // Uneven rays that breathe slowly.
         float ra = SUN * (1.38F + ray(f, i % n, h));
         float rb = SUN * (1.38F + ray(f, (i + 1) % n, h));
         quad(vc, m, a[0] * SUN, a[1] * SUN, 0, b[0] * SUN, b[1] * SUN, 0, b[0] * SUN * 1.05F, b[1] * SUN * 1.05F, 0, a[0] * SUN * 1.05F, a[1] * SUN * 1.05F, 0,
            argb(0xFFF6E2, k), argb(0xFFF1D0, k * 0.95F));
         quad(vc, m, a[0] * SUN * 1.05F, a[1] * SUN * 1.05F, 0, b[0] * SUN * 1.05F, b[1] * SUN * 1.05F, 0, b[0] * rb, b[1] * rb, 0, a[0] * ra, a[1] * ra, 0,
            argb(0xFF9A4A, k * 0.75F), argb(0xFF6A1E, 0.0F));
      }
   }

   private static float ray(Fx f, int i, float h) {
      float base = WorldFx.rnd(f.seed, i / 2, 11);
      return (i % 2 == 0 ? 0.55F : 0.12F) * base * (0.85F + 0.15F * (float)Math.sin(h * 5.0F + i));
   }

   private static float[] point(int i, int n, float r) {
      double a = i * Math.PI * 2 / n;
      return new float[]{(float)Math.cos(a) * r, (float)Math.sin(a) * r};
   }

   // --- drawing ----------------------------------------------------------------------------------

   /** A flat ring on the floor from r0 to r1 with a colour at each edge. */
   private static void band(Matrix4f m, VertexConsumer vc, float y, float r0, float r1, int c0, int c1) {
      int n = 56;
      for (int i = 0; i < n; i++) {
         float[] a = point(i, n, 1.0F);
         float[] b = point(i + 1, n, 1.0F);
         quad(vc, m, a[0] * r0, y, a[1] * r0, b[0] * r0, y, b[1] * r0, b[0] * r1, y, b[1] * r1, a[0] * r1, y, a[1] * r1, c0, c1);
      }
   }

   /** A line in the x/y plane; soft: bright in the middle, gone at the sides. */
   private static void line(Matrix4f m, VertexConsumer vc, float[] a, float[] b, float z, float w, int argb, boolean soft) {
      float dx = b[0] - a[0];
      float dy = b[1] - a[1];
      float l = (float)Math.sqrt(dx * dx + dy * dy);
      if (l < 1.0E-4F) {
         return;
      }

      float nx = -dy / l * w;
      float ny = dx / l * w;
      int side = soft ? argb & 0xFFFFFF : argb;
      quad(vc, m, a[0], a[1], z, b[0], b[1], z, b[0] + nx, b[1] + ny, z, a[0] + nx, a[1] + ny, z, argb, side);
      quad(vc, m, a[0], a[1], z, b[0], b[1], z, b[0] - nx, b[1] - ny, z, a[0] - nx, a[1] - ny, z, argb, side);
   }

   private static void floorLine(Matrix4f m, VertexConsumer vc, float x0, float z0, float x1, float z1, float y, float w0, float w1, int argb) {
      float dx = x1 - x0;
      float dz = z1 - z0;
      float l = (float)Math.sqrt(dx * dx + dz * dz);
      if (l < 1.0E-4F) {
         return;
      }

      float nx = -dz / l;
      float nz = dx / l;
      int side = argb & 0xFFFFFF;
      quad(vc, m, x0, y, z0, x1, y, z1, x1 + nx * w1, y, z1 + nz * w1, x0 + nx * w0, y, z0 + nz * w0, argb, side);
      quad(vc, m, x0, y, z0, x1, y, z1, x1 - nx * w1, y, z1 - nz * w1, x0 - nx * w0, y, z0 - nz * w0, argb, side);
   }

   /** An upright blade in the x/y plane: widest at a share of its height, pointed at both ends. */
   private static void blade(Matrix4f m, VertexConsumer vc, float y0, float y1, float belly, float w, int side, int middle) {
      float yb = y0 + (y1 - y0) * belly;
      for (int s = -1; s <= 1; s += 2) {
         vertex2(vc, m, 0, y0, middle, 0, y1, middle, s * w, yb, side);
      }
   }

   /** The bright middle of a blade, a hair in front of its glow on both sides (in the same plane they would flicker). */
   private static void core(Matrix4f m, VertexConsumer vc, float y1, float belly, float w, int side, int middle) {
      blade(new Matrix4f(m).translate(0, 0, 0.01F), vc, 0.0F, y1, belly, w, side, middle);
      blade(new Matrix4f(m).translate(0, 0, -0.01F), vc, 0.0F, y1, belly, w, side, middle);
   }

   private static void diamond(Matrix4f m, VertexConsumer vc, float l, float w, int argb) {
      quad(vc, m, 0, -l, 0, w, 0, 0, 0, l, 0, -w, 0, 0, argb, argb);
   }

   /** A triangle, as a quad with its last corner twice, seen from both sides. */
   private static void vertex2(VertexConsumer vc, Matrix4f m, float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
      add(vc, m, x0, y0, 0, c0);
      add(vc, m, x1, y1, 0, c1);
      add(vc, m, x2, y2, 0, c2);
      add(vc, m, x2, y2, 0, c2);
      add(vc, m, x2, y2, 0, c2);
      add(vc, m, x2, y2, 0, c2);
      add(vc, m, x1, y1, 0, c1);
      add(vc, m, x0, y0, 0, c0);
   }

   /** Corners a, b (colour c0) and c, d (colour c1); the render type hides back faces, so both sides are drawn. */
   private static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
      float dx, float dy, float dz, int c0, int c1) {
      add(vc, m, ax, ay, az, c0);
      add(vc, m, bx, by, bz, c0);
      add(vc, m, cx, cy, cz, c1);
      add(vc, m, dx, dy, dz, c1);
      add(vc, m, dx, dy, dz, c1);
      add(vc, m, cx, cy, cz, c1);
      add(vc, m, bx, by, bz, c0);
      add(vc, m, ax, ay, az, c0);
   }

   private static void add(VertexConsumer vc, Matrix4f m, float x, float y, float z, int argb) {
      vc.addVertex(m, x, y, z).setColor(argb);
   }

   private static void solid(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, float x, float y, int argb) {
      vc.addVertex(m, x, y, 0).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(e, 0, 1, 0);
   }

   private static int argb(int rgb, float a) {
      return (int)(clamp(a * StunSlamStreak.strength / 100.0F) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static float clamp(float x) {
      return Math.max(0.0F, Math.min(1.0F, x));
   }

   private static float ease(float x) {
      x = clamp(x);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float out(float x) {
      return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
   }
}
