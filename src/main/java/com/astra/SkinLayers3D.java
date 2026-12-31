package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * 3D Skin Layers: the outer layer of a skin (hat, jacket, sleeves, trousers) is built from little
 * blocks, one per pixel, so it really stands off the body instead of being a flat sheet. Only for
 * players close by; further away (and under armour) the normal flat layer stays.
 */
public class SkinLayers3D extends RenderLayer<AvatarRenderState, PlayerModel> {
   // What we take over per state (bits: hat, jacket, left/right sleeve, left/right trousers): AstraRenderState.astra$skinTake.
   /** Meshes per skin texture, wide and slim arms apart (no key string built per call). */
   private static final Map<Identifier, Mesh[]> MESHES = new HashMap<>();
   private static final Map<Identifier, Mesh[]> MESHES_SLIM = new HashMap<>();
   /** Skins that couldn't be read: not tried again every frame, only once the texture object changes or after 1 s. */
   private static final Map<Identifier, Object[]> FAILED = new HashMap<>();
   private static final int HAT = 1;
   private static final int JACKET = 2;
   private static final int LEFT_SLEEVE = 4;
   private static final int RIGHT_SLEEVE = 8;
   private static final int LEFT_PANTS = 16;
   private static final int RIGHT_PANTS = 32;

   public SkinLayers3D(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   /** After the game filled in a player's render state: take over the outer layer parts we draw in 3D. */
   public static void extracted(AvatarRenderState s) {
      int want = (s.showHat ? HAT : 0) | (s.showJacket ? JACKET : 0) | (s.showLeftSleeve ? LEFT_SLEEVE : 0) | (s.showRightSleeve ? RIGHT_SLEEVE : 0)
         | (s.showLeftPants ? LEFT_PANTS : 0) | (s.showRightPants ? RIGHT_PANTS : 0);
      double range = Effects.skinLayersRange;
      if (!Effects.skinLayers3d || s.isInvisible || s.skin == null || s.distanceToCameraSq > range * range || mesh(s) == null) {
         ((AstraRenderState)s).astra$setSkinTake(0);
         return;
      }

      int take = want;
      if (!s.headEquipment.isEmpty()) {
         take &= ~HAT;
      }

      if (!s.chestEquipment.isEmpty()) {
         take &= ~(JACKET | LEFT_SLEEVE | RIGHT_SLEEVE);
      }

      if (!s.legsEquipment.isEmpty() || !s.feetEquipment.isEmpty()) {
         take &= ~(LEFT_PANTS | RIGHT_PANTS);
      }

      ((AstraRenderState)s).astra$setSkinTake(take);
      s.showHat &= (take & HAT) == 0;
      s.showJacket &= (take & JACKET) == 0;
      s.showLeftSleeve &= (take & LEFT_SLEEVE) == 0;
      s.showRightSleeve &= (take & RIGHT_SLEEVE) == 0;
      s.showLeftPants &= (take & LEFT_PANTS) == 0;
      s.showRightPants &= (take & RIGHT_PANTS) == 0;
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState s, float yaw, float pitch) {
      int take = ((AstraRenderState)s).astra$skinTake();
      if (take == 0) {
         return;
      }

      Mesh[] m = mesh(s);
      if (m == null) {
         return;
      }

      Identifier tex = s.skin.body().texturePath();
      int overlay = LivingEntityRenderer.getOverlayCoords(s, 0.0F);
      PlayerModel model = this.getParentModel();
      part(matrices, queue, tex, light, overlay, model.head, m[0], take & HAT);
      part(matrices, queue, tex, light, overlay, model.body, m[1], take & JACKET);
      part(matrices, queue, tex, light, overlay, model.rightArm, m[2], take & RIGHT_SLEEVE);
      part(matrices, queue, tex, light, overlay, model.leftArm, m[3], take & LEFT_SLEEVE);
      part(matrices, queue, tex, light, overlay, model.rightLeg, m[4], take & RIGHT_PANTS);
      part(matrices, queue, tex, light, overlay, model.leftLeg, m[5], take & LEFT_PANTS);
   }

   private static void part(PoseStack matrices, SubmitNodeCollector queue, Identifier tex, int light, int overlay, ModelPart p, Mesh mesh, int on) {
      if (on == 0 || mesh.quads.isEmpty() || !p.visible) {
         return;
      }

      matrices.pushPose();
      p.translateAndRotate(matrices);
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(tex), (e, vc) -> mesh.draw(e, vc, light, overlay));
      matrices.popPose();
   }

   // --- building the voxel meshes ---------------------------------------------------------------

   static final class Mesh {
      final List<float[]> quads = new ArrayList<>();

      void draw(PoseStack.Pose e, VertexConsumer vc, int light, int overlay) {
         org.joml.Matrix4f m = e.pose();
         org.joml.Vector3f n = FastVerts.nrm();
         for (float[] q : this.quads) {
            // one normal per quad, no new vectors per vertex (same result as addVertex(e, ...) / setNormal(e, ...))
            FastVerts.normal(e, q[12], q[13], q[14], n);
            float nx = n.x, ny = n.y, nz = n.z;
            for (int i = 0; i < 4; i++) {
               FastVerts.vertex(vc, m, q[i * 3], q[i * 3 + 1], q[i * 3 + 2], -1, q[15], q[16], overlay, light, nx, ny, nz);
            }
         }
      }
   }

   /** The meshes for this player's skin (null while the skin isn't readable yet). */
   static Mesh[] mesh(AvatarRenderState s) {
      Identifier tex = s.skin.body().texturePath();
      boolean slim = s.skin.model() == PlayerModelType.SLIM;
      Map<Identifier, Mesh[]> cache = slim ? MESHES_SLIM : MESHES;
      Mesh[] have = cache.get(tex);
      if (have != null) {
         return have;
      }

      Minecraft mc = Minecraft.getInstance();
      AbstractTexture t = mc.getTextureManager().getTexture(tex);
      Object[] failed = FAILED.get(tex);
      if (failed != null && failed[0] == t && System.currentTimeMillis() < (Long)failed[1]) {
         return null;
      }

      boolean own = false;
      NativeImage img = null;
      if (t instanceof DynamicTexture d && d.getPixels() != null) {
         img = d.getPixels();
      } else {
         try (InputStream in = mc.getResourceManager().open(tex)) {
            img = NativeImage.read(in);
            own = true;
         } catch (Exception ignored) {
            img = null;
         }
      }

      try {
         if (img == null || img.getHeight() < 64) {
            FAILED.put(tex, new Object[]{t, System.currentTimeMillis() + 1000L});
            return null;
         }

         FAILED.remove(tex);
         int aw = slim ? 3 : 4;
         Mesh[] m = new Mesh[]{
            build(img, 32, 0, 8, 8, 8, -4, -8, -4),
            build(img, 16, 32, 8, 12, 4, -4, 0, -2),
            build(img, 40, 32, aw, 12, 4, slim ? -2 : -3, -2, -2),
            build(img, 48, 48, aw, 12, 4, -1, -2, -2),
            build(img, 0, 32, 4, 12, 4, -2, 0, -2),
            build(img, 0, 48, 4, 12, 4, -2, 0, -2)
         };
         cache.put(tex, m);
         return m;
      } finally {
         if (own && img != null) {
            // read from the resources only to build the meshes: free its memory (it used to stay allocated)
            img.close();
         }
      }
   }

   /** Thickness of a pixel block and how far it floats off the body (in pixels). */
   private static final float LIFT = 0.05F;

   /**
    * One cube's outer layer. Box at (x0,y0,z0) size (w,h,d) in pixels, texture at (u,v) with the
    * standard layout: right side, front, left side, back in one row, top and bottom above front.
    */
   private static Mesh build(NativeImage img, int u, int v, int w, int h, int d, float x0, float y0, float z0) {
      Mesh mesh = new Mesh();
      float t = Math.max(0.5F, Effects.skinLayersThickness / 10.0F);
      // front (-z)
      face(mesh, img, u + d, v + d, w, h, (i, j) -> new float[]{x0 + i, y0 + j, z0}, new float[]{0, 0, -1}, t);
      // back (+z)
      face(mesh, img, u + d + w + d, v + d, w, h, (i, j) -> new float[]{x0 + w - 1 - i, y0 + j, z0 + d}, new float[]{0, 0, 1}, t);
      // right side of the player (-x)
      face(mesh, img, u, v + d, d, h, (i, j) -> new float[]{x0, y0 + j, z0 + d - 1 - i}, new float[]{-1, 0, 0}, t);
      // left side (+x)
      face(mesh, img, u + d + w, v + d, d, h, (i, j) -> new float[]{x0 + w, y0 + j, z0 + i}, new float[]{1, 0, 0}, t);
      // top (-y)
      face(mesh, img, u + d, v, w, d, (i, j) -> new float[]{x0 + i, y0, z0 + d - 1 - j}, new float[]{0, -1, 0}, t);
      // bottom (+y)
      face(mesh, img, u + d + w, v, w, d, (i, j) -> new float[]{x0 + i, y0 + h, z0 + d - 1 - j}, new float[]{0, 1, 0}, t);
      return mesh;
   }

   interface Place {
      float[] at(int i, int j);
   }

   private static boolean solid(NativeImage img, int x, int y, int fx, int fy, int fw, int fh) {
      if (x < fx || y < fy || x >= fx + fw || y >= fy + fh) {
         return false;
      }

      return (img.getPixel(x, y) >>> 24) > 16;
   }

   /** Every visible pixel of one face becomes a little block standing out along n. */
   private static void face(Mesh mesh, NativeImage img, int fx, int fy, int fw, int fh, Place place, float[] n, float t) {
      for (int j = 0; j < fh; j++) {
         for (int i = 0; i < fw; i++) {
            if (!solid(img, fx + i, fy + j, fx, fy, fw, fh)) {
               continue;
            }

            float[] p = place.at(i, j);
            // the pixel's square on the body surface, then pushed outwards
            float ax = p[0];
            float ay = p[1];
            float az = p[2];
            float bx = ax + (n[0] != 0 ? 0 : 1);
            float by = ay + (n[1] != 0 ? 0 : 1);
            float bz = az + (n[2] != 0 ? 0 : 1);
            float o0 = LIFT;
            float o1 = LIFT + t;
            float[] lo = {ax + n[0] * o0, ay + n[1] * o0, az + n[2] * o0};
            float[] hi = {bx + n[0] * o1, by + n[1] * o1, bz + n[2] * o1};
            float cu = (fx + i + 0.5F) / img.getWidth();
            float cv = (fy + j + 0.5F) / img.getHeight();
            boolean left = !solid(img, fx + i - 1, fy + j, fx, fy, fw, fh);
            boolean right = !solid(img, fx + i + 1, fy + j, fx, fy, fw, fh);
            boolean up = !solid(img, fx + i, fy + j - 1, fx, fy, fw, fh);
            boolean down = !solid(img, fx + i, fy + j + 1, fx, fy, fw, fh);
            boolean edge = left || right || up || down;
            // Side walls of an edge pixel: a wall against a neighbouring block is inside the shape and never seen when both
            // pixels are fully opaque, so only those are left out (fewer vertices every frame, same picture).
            boolean[] open = {true, true, true, true, true, true};
            if (edge && opaque(img, fx + i, fy + j)) {
               int[][] nb = {{i - 1, j}, {i + 1, j}, {i, j - 1}, {i, j + 1}};
               for (int[] q : nb) {
                  int gx = fx + q[0];
                  int gy = fy + q[1];
                  if (solid(img, gx, gy, fx, fy, fw, fh) && opaque(img, gx, gy)) {
                     float[] o = place.at(q[0], q[1]);
                     int side = side(o[0] - p[0], o[1] - p[1], o[2] - p[2]);
                     if (side >= 0) {
                        open[side] = false;
                     }
                  }
               }
            }

            box(mesh, Math.min(lo[0], hi[0]), Math.min(lo[1], hi[1]), Math.min(lo[2], hi[2]), Math.max(lo[0], hi[0]), Math.max(lo[1], hi[1]), Math.max(lo[2], hi[2]), n, edge, open, cu, cv);
         }
      }
   }

   private static boolean opaque(NativeImage img, int x, int y) {
      return (img.getPixel(x, y) >>> 24) == 255;
   }

   /** -x, +x, -y, +y, -z, +z as 0..5 for a step to a neighbouring pixel (-1 if it isn't one axis step). */
   private static int side(float dx, float dy, float dz) {
      if (dx != 0 && dy == 0 && dz == 0) {
         return dx < 0 ? 0 : 1;
      } else if (dy != 0 && dx == 0 && dz == 0) {
         return dy < 0 ? 2 : 3;
      } else if (dz != 0 && dx == 0 && dy == 0) {
         return dz < 0 ? 4 : 5;
      }

      return -1;
   }

   /** A cube in pixels: always the outer face; the sides only at the edge of a shape (inside ones are hidden). */
   private static void box(Mesh mesh, float x0, float y0, float z0, float x1, float y1, float z1, float[] n, boolean edge, boolean[] open, float cu, float cv) {
      float s = 1.0F / 16.0F;
      x0 *= s; y0 *= s; z0 *= s; x1 *= s; y1 *= s; z1 *= s;
      // -x / +x
      if (n[0] < 0 || edge && open[0]) quad(mesh, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, -1, 0, 0, cu, cv, n[0] < 0 || n[0] == 0);
      if (n[0] > 0 || edge && open[1]) quad(mesh, x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, 1, 0, 0, cu, cv, n[0] > 0 || n[0] == 0);
      if (n[1] < 0 || edge && open[2]) quad(mesh, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, cu, cv, n[1] < 0 || n[1] == 0);
      if (n[1] > 0 || edge && open[3]) quad(mesh, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, cu, cv, n[1] > 0 || n[1] == 0);
      if (n[2] < 0 || edge && open[4]) quad(mesh, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0, 0, -1, cu, cv, n[2] < 0 || n[2] == 0);
      if (n[2] > 0 || edge && open[5]) quad(mesh, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0, 0, 1, cu, cv, n[2] > 0 || n[2] == 0);
   }

   private static void quad(Mesh mesh, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
      float nx, float ny, float nz, float u, float v, boolean keep) {
      if (!keep) {
         return;
      }

      mesh.quads.add(new float[]{ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, u, v});
   }

   /** Settings changed (thickness): rebuild. */
   public static void clear() {
      MESHES.clear();
      MESHES_SLIM.clear();
      FAILED.clear();
   }

   public static int meshCountForTest() {
      int n = 0;
      for (Map<Identifier, Mesh[]> cache : List.of(MESHES, MESHES_SLIM)) {
         for (Mesh[] m : cache.values()) {
            for (Mesh x : m) {
               n += x.quads.size();
            }
         }
      }

      return n;
   }
}
