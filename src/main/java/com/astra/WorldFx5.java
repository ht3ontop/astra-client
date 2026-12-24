package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Two effects from the "noble" drafts that need more than one render type, so they draw themselves:
 * Obsidian Cut (kill effect: the victim turns to dark glass, one gold line cuts through, big calm slabs
 * drift apart and fade) and Moonfall (mace smash: a crescent of moonlight drops behind the slam, closes
 * into one flat ring and the floor tiles ripple). The tiles are drawn copies with the block's own
 * texture: real blocks are never touched. Same space as WorldFx: y up, origin at the feet / the smash.
 */
public final class WorldFx5 {
   private static final Identifier SHEEN = Identifier.fromNamespaceAndPath("astra", "textures/fx/obsidian_sheen.png");
   private static final int FULL = Companions.FULL;

   private WorldFx5() {
   }

   /** Draws the effect if it is one of ours; false = WorldFx draws it the usual way. */
   static boolean drawFx(WorldRenderContext ctx, PoseStack ms, WorldFx.Fx f, float t, float secs) {
      switch (f.kind()) {
         case "obsidian_cut" -> {
            obsidian(ctx, ms, f, t);
            return true;
         }
         case "mace_moonfall" -> {
            moonfall(ctx, ms, f, t);
            return true;
         }
         default -> {
            return false;
         }
      }
   }

   // --- small maths ------------------------------------------------------------------------------

   private static float clamp(float x) {
      return Math.max(0.0F, Math.min(1.0F, x));
   }

   private static float ease(float x) {
      x = clamp(x);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float mix(float a, float b, float k) {
      return a + (b - a) * k;
   }

   private static int argb(int rgb, float a) {
      return (int)(clamp(a) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int lightAt(double x, double y, double z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return FULL;
      }

      BlockPos p = BlockPos.containing(x, y, z);
      return LightTexture.pack(mc.level.getBrightness(LightLayer.BLOCK, p), mc.level.getBrightness(LightLayer.SKY, p));
   }

   /** Horizontal turn so local +z points at the camera. */
   private static float faceCamera() {
      var cam = Minecraft.getInstance().gameRenderer.getLevelRenderState().cameraRenderState;
      Vector3f fwd = cam.orientation.transform(new Vector3f(0.0F, 0.0F, -1.0F));
      return (float)Math.atan2(-fwd.x, -fwd.z);
   }

   private static void vert(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, Vector3f p, int argb, float u, float v, int light, Vector3f n) {
      vc.addVertex(m, p.x, p.y, p.z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, n.x, n.y, n.z);
   }

   /** A convex polygon as a triangle fan made of quads (the last vertex repeated for odd counts). */
   private static void poly(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, Vector3f[] p, float[] u, float[] v, int argb, int light) {
      Vector3f n = new Vector3f(p[1]).sub(p[0]).cross(new Vector3f(p[2]).sub(p[0]));
      if (n.lengthSquared() < 1.0E-12F) {
         return;
      }

      n.normalize();
      for (int j = 1; j < p.length - 1; j += 2) {
         int k = Math.min(j + 2, p.length - 1);
         vert(vc, m, e, p[0], argb, u[0], v[0], light, n);
         vert(vc, m, e, p[j], argb, u[j], v[j], light, n);
         vert(vc, m, e, p[j + 1], argb, u[j + 1], v[j + 1], light, n);
         vert(vc, m, e, p[k], argb, u[k], v[k], light, n);
      }
   }

   /** A square tube from a to b, half side r (the glass edges and the gold cut). */
   private static void strip(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, Vector3f a, Vector3f b, float r, int argb, int light) {
      Vector3f d = new Vector3f(b).sub(a);
      if (d.lengthSquared() < 1.0E-10F) {
         return;
      }

      d.normalize();
      Vector3f u = new Vector3f(d).cross(Math.abs(d.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0)).normalize().mul(r);
      Vector3f w = new Vector3f(d).cross(u);
      Vector3f[] c = {new Vector3f(u).add(w), new Vector3f(u).sub(w), new Vector3f(u).negate().sub(w), new Vector3f(w).sub(u)};
      float[] uv = {0.5F, 0.5F, 0.5F, 0.5F};
      for (int i = 0; i < 4; i++) {
         int j = (i + 1) % 4;
         poly(vc, m, e, new Vector3f[]{new Vector3f(a).add(c[i]), new Vector3f(b).add(c[i]), new Vector3f(b).add(c[j]), new Vector3f(a).add(c[j])}, uv, uv, argb, light);
      }
   }

   /** Soft round light facing the camera (additive): bright centre, clear edge. */
   private static void glow(VertexConsumer vc, Matrix4f m, Vector3f at, float radius, int rgb, float a) {
      if (a < 0.01F) {
         return;
      }

      var cam = Minecraft.getInstance().gameRenderer.getLevelRenderState().cameraRenderState;
      Vector3f r = cam.orientation.transform(new Vector3f(1, 0, 0));
      Vector3f up = cam.orientation.transform(new Vector3f(0, 1, 0));
      int in = argb(rgb, a);
      int mid = argb(rgb, a * 0.3F);
      int out = argb(rgb, 0.0F);
      int sides = 16;
      for (int i = 0; i < sides; i++) {
         double a0 = i * Math.PI * 2 / sides;
         double a1 = (i + 1) * Math.PI * 2 / sides;
         Vector3f d0 = new Vector3f(r).mul((float)Math.cos(a0)).add(new Vector3f(up).mul((float)Math.sin(a0)));
         Vector3f d1 = new Vector3f(r).mul((float)Math.cos(a1)).add(new Vector3f(up).mul((float)Math.sin(a1)));
         float k = 0.3F;
         add(vc, m, at, in);
         add(vc, m, at, in);
         add(vc, m, new Vector3f(d1).mul(radius * k).add(at), mid);
         add(vc, m, new Vector3f(d0).mul(radius * k).add(at), mid);
         add(vc, m, new Vector3f(d0).mul(radius * k).add(at), mid);
         add(vc, m, new Vector3f(d1).mul(radius * k).add(at), mid);
         add(vc, m, new Vector3f(d1).mul(radius).add(at), out);
         add(vc, m, new Vector3f(d0).mul(radius).add(at), out);
      }
   }

   private static void add(VertexConsumer vc, Matrix4f m, Vector3f p, int argb) {
      vc.addVertex(m, p.x, p.y, p.z).setColor(argb);
   }

   // --- Obsidian Cut -----------------------------------------------------------------------------

   private record Face(Vector3f[] p, boolean cut) {
   }

   private record Plane(Vector3f n, float d) {
      static Plane of(float nx, float ny, float nz, float x, float y, float z) {
         Vector3f n = new Vector3f(nx, ny, nz).normalize();
         return new Plane(n, -n.dot(x, y, z));
      }

      float dist(Vector3f p) {
         return this.n.dot(p) + this.d;
      }

      boolean on(Vector3f a, Vector3f b) {
         return Math.abs(this.dist(a)) < 0.02F && Math.abs(this.dist(b)) < 0.02F;
      }
   }

   /** A node of the cut tree: the plane, how far the halves part, the positive and the negative side. */
   private record Cut(Plane plane, float part, Cut pos, Cut neg) {
   }

   /** One slab: its faces (around its centre m), the edge tubes, where it drifts and how it turns. */
   private record Shard(List<Face> faces, List<Vector3f[]> gold, List<Vector3f[]> lines, List<Vector3f[]> rim, Vector3f m, Vector3f off, float k, float late) {
   }

   private static List<Shard> shards;
   private static List<List<Face>> body;
   private static List<Vector3f[]> crack;
   private static Plane main;

   private static List<Face> cube(float w, float h, float d, Matrix4f at) {
      Vector3f[] q = new Vector3f[8];
      for (int i = 0; i < 8; i++) {
         q[i] = at.transformPosition(new Vector3f(((i & 1) != 0 ? 0.5F : -0.5F) * w, ((i & 2) != 0 ? 0.5F : -0.5F) * h, ((i & 4) != 0 ? 0.5F : -0.5F) * d));
      }

      int[][] fs = {{4, 5, 7, 6}, {1, 0, 2, 3}, {5, 1, 3, 7}, {0, 4, 6, 2}, {6, 7, 3, 2}, {0, 1, 5, 4}};
      List<Face> out = new ArrayList<>();
      for (int[] f : fs) {
         out.add(new Face(new Vector3f[]{new Vector3f(q[f[0]]), new Vector3f(q[f[1]]), new Vector3f(q[f[2]]), new Vector3f(q[f[3]])}, false));
      }

      return out;
   }

   /** Cuts a convex solid along a plane and closes both halves with a cap face: [positive, negative]. */
   @SuppressWarnings("unchecked")
   private static List<Face>[] split(List<Face> faces, Plane pl) {
      List<Face> A = new ArrayList<>();
      List<Face> B = new ArrayList<>();
      List<Vector3f> cap = new ArrayList<>();
      for (Face f : faces) {
         List<Vector3f> a = new ArrayList<>();
         List<Vector3f> b = new ArrayList<>();
         for (int i = 0; i < f.p.length; i++) {
            Vector3f p = f.p[i];
            Vector3f q = f.p[(i + 1) % f.p.length];
            float d = pl.dist(p);
            float e = pl.dist(q);
            (d >= 0 ? a : b).add(p);
            if (d >= 0 != e >= 0) {
               Vector3f mid = new Vector3f(p).lerp(q, d / (d - e));
               a.add(mid);
               b.add(mid);
               cap.add(mid);
            }
         }

         if (a.size() > 2) {
            A.add(new Face(a.toArray(new Vector3f[0]), f.cut));
         }

         if (b.size() > 2) {
            B.add(new Face(b.toArray(new Vector3f[0]), f.cut));
         }
      }

      if (cap.size() < 3) {
         return !A.isEmpty() ? new List[]{A, null} : new List[]{null, B};
      }

      Vector3f c = new Vector3f();
      cap.forEach(c::add);
      c.mul(1.0F / cap.size());
      Vector3f u = new Vector3f(cap.get(0)).sub(c).normalize();
      Vector3f w = new Vector3f(pl.n).cross(u);
      cap.sort((p, q) -> {
         Vector3f P = new Vector3f(p).sub(c);
         Vector3f Q = new Vector3f(q).sub(c);
         return Double.compare(Math.atan2(P.dot(w), P.dot(u)), Math.atan2(Q.dot(w), Q.dot(u)));
      });
      List<Vector3f> r = new ArrayList<>();
      for (int i = 0; i < cap.size(); i++) {
         if (cap.get(i).distance(cap.get((i + 1) % cap.size())) > 0.01F) {
            r.add(cap.get(i));
         }
      }

      if (r.size() > 2) {
         B.add(new Face(r.toArray(new Vector3f[0]), true));
         List<Vector3f> rev = new ArrayList<>(r);
         java.util.Collections.reverse(rev);
         A.add(new Face(rev.toArray(new Vector3f[0]), true));
      }

      return new List[]{A, B};
   }

   private static void cutUp(List<List<Face>> list, Cut n, Vector3f off, List<Object[]> cells) {
      if (n == null) {
         if (!list.isEmpty()) {
            cells.add(new Object[]{list, off});
         }

         return;
      }

      List<List<Face>> a = new ArrayList<>();
      List<List<Face>> b = new ArrayList<>();
      for (List<Face> f : list) {
         List<Face>[] pq = split(f, n.plane);
         if (pq[0] != null) {
            a.add(pq[0]);
         }

         if (pq[1] != null) {
            b.add(pq[1]);
         }
      }

      cutUp(a, n.pos, new Vector3f(off).add(new Vector3f(n.plane.n).mul(n.part)), cells);
      cutUp(b, n.neg, new Vector3f(off).sub(new Vector3f(n.plane.n).mul(n.part)), cells);
   }

   private static void walk(Cut n, List<Plane> out) {
      if (n != null) {
         out.add(n.plane);
         walk(n.pos, out);
         walk(n.neg, out);
      }
   }

   /** Builds the figure (in skin pixels, facing +z, feet at 0) and its pre-cut slabs once. */
   private static void build() {
      if (shards != null) {
         return;
      }

      // The pose of the draft: a slight lean, head back, arms a little out.
      Matrix4f g = new Matrix4f().rotateY(0.12F);
      Matrix4f up = new Matrix4f(g).translate(0, 12, 0).rotateXYZ(-0.13F, 0.16F, 0);
      Matrix4f head = new Matrix4f(up).translate(0, 12, 0).rotateXYZ(-0.26F, 0.1F, 0.06F);
      Matrix4f aL = new Matrix4f(up).translate(6, 10, 0).rotateXYZ(-0.35F, 0, 0.62F);
      Matrix4f aR = new Matrix4f(up).translate(-6, 10, 0).rotateXYZ(0.3F, 0, -0.5F);
      Matrix4f lL = new Matrix4f(g).translate(2, 12, 0).rotateXYZ(-0.22F, 0, 0.06F);
      Matrix4f lR = new Matrix4f(g).translate(-2, 12, 0).rotateXYZ(0.2F, 0, -0.05F);
      body = List.of(
         cube(8.6F, 8.6F, 8.6F, new Matrix4f(head).translate(0, 4, 0)),
         cube(8.3F, 12, 4.3F, new Matrix4f(up).translate(0, 6, 0)),
         cube(4.2F, 12.2F, 4.2F, new Matrix4f(aL).translate(0, -4, 0)),
         cube(4.2F, 12.2F, 4.2F, new Matrix4f(aR).translate(0, -4, 0)),
         cube(4.15F, 12, 4.15F, new Matrix4f(lL).translate(0, -6, 0)),
         cube(4.15F, 12, 4.15F, new Matrix4f(lR).translate(0, -6, 0))
      );
      main = Plane.of(-0.78F, 1, 0.16F, 0, 17.5F, 0);
      Cut tree = new Cut(main, 3.1F,
         new Cut(Plane.of(1, 0.5F, -0.2F, 1, 25, 0), 2,
            new Cut(Plane.of(0.35F, -1, 0.2F, 3, 28, 0), 1.5F, null, null),
            new Cut(Plane.of(0.25F, 1, 0.3F, -4, 22, 0), 1.7F, null, new Cut(Plane.of(1, 0.35F, 0, -6, 19, 0), 1.4F, null, null))),
         new Cut(Plane.of(0.3F, 1, -0.2F, 0, 10.6F, 0), 1.9F,
            new Cut(Plane.of(1, 0.25F, 0.2F, 2.6F, 15, 0), 2,
               new Cut(Plane.of(0.2F, 1, 0.3F, 7, 17, 0), 1.2F, null, null),
               new Cut(Plane.of(-0.8F, 1, 0, -1, 14, 0), 1.3F, null, null)),
            new Cut(Plane.of(1, 0.05F, 0, 0, 6, 0), 1.7F,
               new Cut(Plane.of(-0.5F, 1, 0.2F, 2, 6, 0), 1.5F, null, null),
               new Cut(Plane.of(0.6F, 1, -0.1F, -2, 5, 0), 1.5F, null, null))));
      List<Plane> planes = new ArrayList<>();
      walk(tree, planes);
      List<Object[]> cells = new ArrayList<>();
      cutUp(new ArrayList<>(body), tree, new Vector3f(), cells);
      List<Shard> out = new ArrayList<>();
      int i = 0;
      for (Object[] c : cells) {
         @SuppressWarnings("unchecked")
         List<List<Face>> solids = (List<List<Face>>)c[0];
         List<Face> faces = new ArrayList<>();
         for (List<Face> s : solids) {
            Vector3f lo = new Vector3f(1e9F);
            Vector3f hi = new Vector3f(-1e9F);
            s.forEach(f -> {
               for (Vector3f p : f.p) {
                  lo.min(p);
                  hi.max(p);
               }
            });
            if (new Vector3f(hi).sub(lo).length() > 4.5F) {
               faces.addAll(s);
            }
         }

         if (faces.isEmpty()) {
            continue;
         }

         Vector3f m = new Vector3f();
         int n = 0;
         for (Face f : faces) {
            for (Vector3f p : f.p) {
               m.add(p);
               n++;
            }
         }

         m.mul(1.0F / n);
         List<Vector3f[]> gold = new ArrayList<>();
         List<Vector3f[]> lines = new ArrayList<>();
         List<Vector3f[]> rim = new ArrayList<>();
         List<Face> local = new ArrayList<>();
         for (Face f : faces) {
            Vector3f[] lp = new Vector3f[f.p.length];
            for (int j = 0; j < f.p.length; j++) {
               lp[j] = new Vector3f(f.p[j]).sub(m);
            }

            local.add(new Face(lp, f.cut));
            for (int j = 0; j < f.p.length; j++) {
               Vector3f p = f.p[j];
               Vector3f e = f.p[(j + 1) % f.p.length];
               Vector3f[] seg = {lp[j], lp[(j + 1) % f.p.length]};
               if (f.cut) {
                  (main.on(p, e) ? gold : lines).add(seg);
               } else if (planes.stream().noneMatch(l -> l.on(p, e))) {
                  rim.add(seg);
               }
            }
         }

         Vector3f off = new Vector3f((Vector3f)c[1]).mul(1.15F, 0.74F, 1.0F);
         out.add(new Shard(local, gold, lines, rim, m, off, i * 2.4F, clamp(m.y / 34.0F)));
         i++;
      }

      // The crack while the statue still stands: the outline of the main cut, drawn from high to low.
      List<Vector3f[]> edges = new ArrayList<>();
      for (List<Face> f : body) {
         List<Face> r = split(f, main)[1];
         if (r == null) {
            continue;
         }

         for (Face q : r) {
            if (!q.cut || Math.abs(main.dist(q.p[0])) >= 0.02F) {
               continue;
            }

            for (int j = 0; j < q.p.length; j++) {
               Vector3f p = q.p[j];
               Vector3f e = q.p[(j + 1) % q.p.length];
               for (int s = 0; s < 6; s++) {
                  edges.add(new Vector3f[]{new Vector3f(p).lerp(e, s / 6.0F), new Vector3f(p).lerp(e, (s + 1) / 6.0F)});
               }
            }
         }
      }

      edges.sort((a, b) -> Float.compare(Math.max(b[0].x, b[1].x), Math.max(a[0].x, a[1].x)));
      crack = edges;
      shards = out;
   }

   private static final int GLASS = 0xDCE4F6;
   private static final int CAP = 0x6E7CA0;
   private static final int LINE = 0xAEBFE6;
   private static final int GOLD = 0xF3C873;
   private static final int RIM = 0x8FA3CF;
   private static final int CRACK = 0xFFD98C;
   /** Edge thickness in skin pixels (the draft's hairlines, a bit thicker so they read in game). */
   private static final float R_GOLD = 0.3F;
   private static final float R_LINE = 0.15F;
   private static final float R_RIM = 0.11F;

   /** The draft's timeline in seconds: freeze, crack runs, break, slabs gone (about 1.9 s). */
   private static float cutTime(WorldFx.Fx f, float t) {
      return t * 2.2F;
   }

   private static Matrix4f figure(WorldFx.Fx f, Matrix4f m) {
      float s = Math.max(0.6F, f.height()) / 1.8F * 0.9375F / 16.0F;
      return new Matrix4f(m).rotateY((float)Math.toRadians(-f.yaw())).scale(s);
   }

   private static void glassFace(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, Vector3f[] p, Vector3f world, int argb, int light) {
      float[] u = new float[p.length];
      float[] v = new float[p.length];
      for (int i = 0; i < p.length; i++) {
         float x = p[i].x + world.x;
         float y = p[i].y + world.y;
         float z = p[i].z + world.z;
         u[i] = (x + z * 0.6F) / 22.0F + 0.5F;
         v[i] = 1.0F - y / 33.0F;
      }

      poly(vc, m, e, p, u, v, argb, light);
   }

   private static void obsidian(WorldRenderContext ctx, PoseStack ms, WorldFx.Fx f, float t) {
      build();
      float u = cutTime(f, t);
      float br = u - 0.65F;
      int light = lightAt(f.x(), f.y() + 1.0, f.z());
      var q = ctx.commandQueue();
      // Glass faces (with the painted sheen).
      q.submitCustomGeometry(ms, RenderTypes.entityTranslucent(SHEEN), (e, vc) -> {
         Matrix4f fig = figure(f, e.pose());
         if (br <= 0) {
            int c = argb(GLASS, 0.95F * ease(u / 0.1F));
            for (List<Face> s : body) {
               for (Face fc : s) {
                  glassFace(vc, fig, e, fc.p, new Vector3f(), c, light);
               }
            }

            return;
         }

         for (Shard h : shards) {
            float a = shardAlpha(h, br);
            if (a <= 0.01F) {
               continue;
            }

            Matrix4f at = shardPose(fig, h, br);
            for (Face fc : h.faces) {
               if (!fc.cut) {
                  glassFace(vc, at, e, fc.p, h.m, argb(GLASS, a * 0.93F), light);
               }
            }
         }
      });
      // Cut faces and the edges (plain colours).
      q.submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> {
         Matrix4f fig = figure(f, e.pose());
         float[] uv = new float[8];
         java.util.Arrays.fill(uv, 0.5F);
         if (br <= 0) {
            float a = ease(u / 0.1F);
            for (List<Face> s : body) {
               for (Face fc : s) {
                  for (int j = 0; j < fc.p.length; j++) {
                     strip(vc, fig, e, fc.p[j], fc.p[(j + 1) % fc.p.length], R_RIM, argb(RIM, 0.75F * a), light);
                  }
               }
            }

            float run = ease((u - 0.2F) / 0.36F);
            int n = (int)(crack.size() * run);
            for (int j = 0; j < n; j++) {
               Vector3f[] c = crack.get(j);
               strip(vc, fig, e, c[0], c[1], R_GOLD * 1.25F, argb(CRACK, 1.0F), FULL);
            }

            return;
         }

         for (Shard h : shards) {
            float a = shardAlpha(h, br);
            if (a <= 0.01F) {
               continue;
            }

            Matrix4f at = shardPose(fig, h, br);
            for (Face fc : h.faces) {
               if (fc.cut) {
                  float[] uu = new float[fc.p.length];
                  java.util.Arrays.fill(uu, 0.5F);
                  poly(vc, at, e, fc.p, uu, uu, argb(CAP, a * 0.95F), light);
               }
            }

            for (Vector3f[] s : h.lines) {
               strip(vc, at, e, s[0], s[1], R_LINE, argb(LINE, a * 0.8F), FULL);
            }

            for (Vector3f[] s : h.rim) {
               strip(vc, at, e, s[0], s[1], R_RIM, argb(RIM, a * 0.75F), light);
            }

            for (Vector3f[] s : h.gold) {
               strip(vc, at, e, s[0], s[1], R_GOLD, argb(GOLD, a), FULL);
            }
         }
      });
      // Light: the running tip of the cut, then a warm flash when it opens.
      q.submitCustomGeometry(ms, RenderTypes.lightning(), (e, vc) -> {
         Matrix4f fig = figure(f, e.pose());
         if (br <= 0) {
            float run = ease((u - 0.2F) / 0.36F);
            if (run > 0 && run < 0.995F && !crack.isEmpty()) {
               Vector3f[] c = crack.get(Math.min(crack.size() - 1, (int)(crack.size() * run)));
               Vector3f tip = c[0].x > c[1].x ? c[0] : c[1];
               glow(vc, fig, tip, 4.5F, 0xFFCF7A, 0.9F);
            }
         } else {
            float x = br;
            float fl = (float)Math.exp(-x * 2.6F) * (1.0F - ease((x - 0.7F) / 0.5F));
            glow(vc, fig, new Vector3f(0, 18, 0), 24.0F, 0xE9A94E, fl * 0.45F);
         }
      });
   }

   private static float shardAlpha(Shard h, float br) {
      return 1.0F - ease((br - 0.62F - h.late * 0.22F) / 0.42F);
   }

   private static Matrix4f shardPose(Matrix4f fig, Shard h, float x) {
      float open = (1.0F - (float)Math.exp(-x * 6.0F)) * 0.72F + x * 0.32F;
      Vector3f p = new Vector3f(h.m).add(new Vector3f(h.off).mul(open));
      p.y = Math.max(1.6F, p.y + x * 0.9F);
      return new Matrix4f(fig).translate(p).rotateXYZ((float)Math.sin(h.k) * 0.2F * open, (float)Math.cos(h.k * 1.7F) * 0.26F * open, (float)Math.sin(h.k * 2.3F) * 0.13F * open);
   }

   /** Entity culling hook: the dying body under a running Obsidian Cut is hidden (the glass figure replaces it). */
   public static boolean hides(Entity e) {
      if (!(e instanceof LivingEntity le) || !le.isDeadOrDying()) {
         return false;
      }

      long now = System.nanoTime();
      for (WorldFx.Fx f : WorldFx.running()) {
         if (!f.kind().equals("obsidian_cut")) {
            continue;
         }

         float t = WorldFx.secs(f, now) / f.seconds();
         if (cutTime(f, t) < 0.1F) {
            continue;
         }

         double dx = e.getX() - f.x();
         double dz = e.getZ() - f.z();
         if (dx * dx + dz * dz < 2.25 && Math.abs(e.getY() - f.y()) < 2.5) {
            return true;
         }
      }

      return false;
   }

   // --- Moonfall ---------------------------------------------------------------------------------

   private static final int N = 96;

   private record Tile(BlockPos pos, TextureAtlasSprite top, int topTint, TextureAtlasSprite side, int sideTint, float d, float k, int light) {
   }

   private static final Map<Long, List<Tile>> TILES = new HashMap<>();

   private static float moonSize(WorldFx.Fx f) {
      return Effects.maceSize / 55.0F * (f.height() > 0.5F ? 1.15F : 1.0F);
   }

   /**
    * One ribbon of the crescent: o = 0 a crescent standing up, o = 1 a closed ring lying flat.
    * Writes the two edges (inner, outer) of every step into out[i][0/1].
    */
   private static void shape(Vector3f[][] out, float rad, float wd, float o, float cy, float cz, float tilt, float inset, float grow) {
      float span = mix((float)Math.PI * 1.22F, (float)Math.PI * 2.0F, o);
      float mid = (float)(-Math.PI / 2) - 0.38F * (1 - o);
      float ct = (float)Math.cos(tilt);
      float st = (float)Math.sin(tilt);
      for (int i = 0; i <= N; i++) {
         float fr = i / (float)N;
         float q = mid + (fr - 0.5F) * span;
         float e = (float)Math.sin(fr * Math.PI);
         float w0 = mix(wd * (float)Math.pow(e, 1.25), 1.15F * wd / 6.4F, o);
         float R = rad - inset;
         float G = mix(grow * e, grow, o);
         for (int j = 0; j < 2; j++) {
            float l = G > 0 ? (j == 1 ? R + G : R) : G < 0 ? (j == 1 ? R - w0 + G : R - w0) : j == 1 ? R : R - w0;
            float y = (float)Math.sin(q) * l;
            out[i][j] = new Vector3f((float)Math.cos(q) * l, cy + y * ct, cz - y * st);
         }
      }
   }

   /** Draws a ribbon as additive quads; aIn / aOut = opacity at edge 0 / edge 1. */
   private static void ribbon(VertexConsumer vc, Matrix4f m, Vector3f[][] r, int rgb, float a0, float a1) {
      int c0 = argb(rgb, a0);
      int c1 = argb(rgb, a1);
      for (int i = 0; i < N; i++) {
         add(vc, m, r[i][0], c0);
         add(vc, m, r[i][1], c1);
         add(vc, m, r[i + 1][1], c1);
         add(vc, m, r[i + 1][0], c0);
      }
   }

   private static void moonfall(WorldRenderContext ctx, PoseStack ms, WorldFx.Fx f, float t) {
      float h = t * 2.0F;
      float sz = moonSize(f);
      tiles(ctx, ms, f, h, sz);
      if (h >= 1.95F) {
         return;
      }

      float dr = 1.0F - (float)Math.pow(1.0F - clamp(h / 0.26F), 3);
      float o = ease((h - 0.4F) / 0.42F);
      float thin = 1.0F - ease((h - 1.25F) / 0.65F);
      float rad = mix(25, 31, o);
      float tl = o * (float)Math.PI / 2;
      float cy = rad * (float)Math.cos(tl) + mix(34 * (1 - dr), 0, o) + 1.2F;
      float cz = mix(-15, 0, o);
      float wd = 6.4F * Math.min(1.0F, h / 0.1F) * thin;
      float lift = o > 0 ? 3.4F * (float)Math.sin(clamp((h - 0.34F) / 0.65F) * Math.PI) * 0.7F : 0.0F;
      float yaw = faceCamera();
      Vector3f[][] moon = new Vector3f[N + 1][2];
      Vector3f[][] halo = new Vector3f[N + 1][2];
      Vector3f[][] halo2 = new Vector3f[N + 1][2];
      Vector3f[][] hair = new Vector3f[N + 1][2];
      shape(moon, rad, wd, o, cy, cz, tl, 0, 0);
      shape(halo, rad, wd, o, cy - 0.05F, cz - 0.3F, tl, 0, 5 * thin);
      shape(halo2, rad, wd, o, cy - 0.05F, cz - 0.3F, tl, 0, -4 * thin);
      shape(hair, rad, 0.8F * thin * o, o, cy, cz, tl, 3.4F, 0);
      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.lightning(), (e, vc) -> {
         Matrix4f m = new Matrix4f(e.pose()).rotateY(yaw).scale(sz / 16.0F).translate(0, lift, 0);
         float in = Math.min(1.0F, h / 0.12F);
         ribbon(vc, m, halo, 0x6F93DD, 0.55F * in * thin, 0.0F);
         ribbon(vc, m, halo2, 0x6F93DD, 0.0F, 0.4F * in * thin);
         ribbon(vc, m, moon, 0xF3F4EE, in, in);
         if (o > 0.02F) {
            ribbon(vc, m, hair, 0xB9CBF2, 0.7F * thin, 0.7F * thin);
         }

         // The pool of moonlight on the floor inside the ring.
         float pa = 0.5F * o * thin;
         if (pa > 0.01F) {
            Matrix4f pm = new Matrix4f(e.pose()).scale(sz / 16.0F).translate(0, 0.5F + 2.5F * (float)Math.sin(clamp((h - 0.34F) / 0.65F) * Math.PI), 0);
            float[] rs = {0, 0.8F * rad, rad};
            float[] as = {0.13F, 0.53F, 0.0F};
            for (int ring = 0; ring < 2; ring++) {
               for (int i = 0; i < 32; i++) {
                  double a0 = i * Math.PI * 2 / 32;
                  double a1 = (i + 1) * Math.PI * 2 / 32;
                  int ci = argb(0x86A6EA, as[ring] * pa);
                  int co = argb(0x86A6EA, as[ring + 1] * pa);
                  add(vc, pm, new Vector3f((float)Math.cos(a0) * rs[ring], 0, (float)Math.sin(a0) * rs[ring]), ci);
                  add(vc, pm, new Vector3f((float)Math.cos(a0) * rs[ring + 1], 0, (float)Math.sin(a0) * rs[ring + 1]), co);
                  add(vc, pm, new Vector3f((float)Math.cos(a1) * rs[ring + 1], 0, (float)Math.sin(a1) * rs[ring + 1]), co);
                  add(vc, pm, new Vector3f((float)Math.cos(a1) * rs[ring], 0, (float)Math.sin(a1) * rs[ring]), ci);
               }
            }
         }
      });
   }

   /** The floor around the slam: copies of the top blocks ripple once, outwards with the ring. */
   private static void tiles(WorldRenderContext ctx, PoseStack ms, WorldFx.Fx f, float h, float sz) {
      List<Tile> list = TILES.computeIfAbsent(f.seed(), k -> findTiles(f, sz));
      if (TILES.size() > 8) {
         TILES.keySet().removeIf(k -> WorldFx.running().stream().noneMatch(x -> x.seed() == k));
      }

      if (list.isEmpty() || h > 1.4F) {
         return;
      }

      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (e, vc) -> {
         for (Tile tl : list) {
            float w = h - 0.34F - tl.d * 0.0062F / sz;
            float k = w > 0 && w < 0.42F ? (float)Math.sin(w / 0.42F * Math.PI) : 0.0F;
            if (k <= 0.002F) {
               continue;
            }

            float amp = 2.3F * (1 - tl.d / 75.0F / sz);
            float lift = k * amp / 16.0F;
            float rot = k * amp * 0.016F;
            Matrix4f m = new Matrix4f(e.pose())
               .translate((float)(tl.pos.getX() + 0.5 - f.x()), (float)(tl.pos.getY() + 0.5 - f.y()) + lift, (float)(tl.pos.getZ() + 0.5 - f.z()))
               .rotateXYZ(rot * (float)Math.sin(tl.k), 0, rot * (float)Math.cos(tl.k));
            block(vc, m, e, tl);
         }
      });
   }

   private static void block(VertexConsumer vc, Matrix4f m, PoseStack.Pose e, Tile tl) {
      float r = 0.501F;
      Vector3f[] c = new Vector3f[8];
      for (int i = 0; i < 8; i++) {
         c[i] = new Vector3f((i & 1) != 0 ? r : -r, (i & 2) != 0 ? r : -r, (i & 4) != 0 ? r : -r);
      }

      // top, then the four sides (bottom is never seen)
      int[][] fs = {{2, 6, 7, 3}, {0, 2, 3, 1}, {5, 7, 6, 4}, {4, 6, 2, 0}, {1, 3, 7, 5}};
      for (int i = 0; i < fs.length; i++) {
         TextureAtlasSprite s = i == 0 ? tl.top : tl.side;
         int tint = i == 0 ? tl.topTint : tl.sideTint;
         float shade = i == 0 ? 1.0F : i < 3 ? 0.8F : 0.6F;
         int col = 0xFF000000 | ((int)((tint >> 16 & 255) * shade) << 16) | ((int)((tint >> 8 & 255) * shade) << 8) | (int)((tint & 255) * shade);
         Vector3f[] p = {c[fs[i][0]], c[fs[i][1]], c[fs[i][2]], c[fs[i][3]]};
         // sides: the texture's top edge at the block's top
         float[] u = i == 0 ? new float[]{s.getU0(), s.getU0(), s.getU1(), s.getU1()} : new float[]{s.getU1(), s.getU1(), s.getU0(), s.getU0()};
         float[] v = i == 0 ? new float[]{s.getV0(), s.getV1(), s.getV1(), s.getV0()} : new float[]{s.getV1(), s.getV0(), s.getV0(), s.getV1()};
         poly(vc, m, e, p, u, v, col, tl.light);
      }
   }

   private static List<Tile> findTiles(WorldFx.Fx f, float sz) {
      List<Tile> out = new ArrayList<>();
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return out;
      }

      int y = (int)Math.floor(f.y() + 0.01) - 1;
      int R = (int)Math.ceil(3.9F * sz);
      int bx = (int)Math.floor(f.x());
      int bz = (int)Math.floor(f.z());
      for (int dx = -R; dx <= R; dx++) {
         for (int dz = -R; dz <= R; dz++) {
            BlockPos p = new BlockPos(bx + dx, y, bz + dz);
            float d = (float)Math.hypot(p.getX() + 0.5 - f.x(), p.getZ() + 0.5 - f.z()) * 16.0F;
            if (d >= 62.0F * sz) {
               continue;
            }

            BlockState st = mc.level.getBlockState(p);
            BlockState above = mc.level.getBlockState(p.above());
            if (st.isAir() || !st.isCollisionShapeFullBlock(mc.level, p) || above.isCollisionShapeFullBlock(mc.level, p.above())) {
               continue;
            }

            Object[] top = sprite(mc, st, Direction.UP);
            Object[] side = sprite(mc, st, Direction.NORTH);
            if (top == null || side == null) {
               continue;
            }

            int grass = net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(mc.level, p);
            int topTint = (int)top[1] >= 0 ? grass : 0xFFFFFF;
            int sideTint = (int)side[1] >= 0 ? grass : 0xFFFFFF;
            float k = (p.getX() - bx) * 3.1F + (p.getZ() - bz) * 1.7F;
            int light = LightTexture.pack(mc.level.getBrightness(LightLayer.BLOCK, p.above()), mc.level.getBrightness(LightLayer.SKY, p.above()));
            out.add(new Tile(p, (TextureAtlasSprite)top[0], topTint, (TextureAtlasSprite)side[0], sideTint, d, k, light));
         }
      }

      return out;
   }

   /** The block model's first quad on that side: {sprite, tint index}, or the particle sprite. */
   private static Object[] sprite(Minecraft mc, BlockState st, Direction dir) {
      try {
         //#if MC >= 26.1
         //$$ var model = mc.getModelManager().getBlockStateModelSet().get(st);
         //$$ java.util.List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = new java.util.ArrayList<>();
         //$$ model.collectParts(net.minecraft.util.RandomSource.create(42L), parts);
         //$$ for (var part : parts) {
         //$$    for (var q : part.getQuads(dir)) {
         //$$       return new Object[]{q.materialInfo().sprite(), q.materialInfo().tintIndex()};
         //$$    }
         //$$ }
         //$$ return new Object[]{mc.getModelManager().getBlockStateModelSet().getParticleMaterial(st).sprite(), -1};
         //#else
         var model = mc.getBlockRenderer().getBlockModel(st);
         for (var part : model.collectParts(net.minecraft.util.RandomSource.create(42L))) {
            for (var q : part.getQuads(dir)) {
               return new Object[]{q.sprite(), q.tintIndex()};
            }
         }

         return new Object[]{model.particleIcon(), -1};
         //#endif
      } catch (RuntimeException e) {
         return null;
      }
   }
}
