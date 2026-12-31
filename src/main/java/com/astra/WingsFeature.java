package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws a "wings" cosmetic as a bendable, curved surface instead of flat boards: each wing is a grid
 * over the texture (hinge on the left edge, tip on the right; the left wing mirrors it) that bends
 * smoothly at an elbow and a wrist, twists towards the tip, is cupped like a real wing and shivers at
 * the trailing edge in the wind. Normals follow the curved surface, so the wings catch the light;
 * front and back are drawn separately so both sides are lit correctly. Posed by {@link WingMotion}.
 */
public class WingsFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final float SPAN = 1.45F;
   private static final float HEIGHT = 1.3F;
   private static final int COLS = 22;
   private static final int ROWS = 8;

   public WingsFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      Cosmetics.Cosmetic wings = com.astra.AstraRenderState.wings(state);
      if (wings == null) {
         return;
      }

      java.util.UUID wingOwner = com.astra.AstraRenderState.owner(state);
      int wingTint = wingOwner == null ? -1 : Extras.tintOf(wingOwner, "wings");
      Identifier tex = wingTint >= 0 ? Cosmetics.tintedTexture(wings, wingTint) : Cosmetics.imageTexture(wings);
      if (tex == null) {
         return;
      }

      WingMotion.Pose pose = com.astra.AstraRenderState.wingPose(state);
      if (pose == null) {
         return;
      }

      float scale = Cosmetics.hatScale(wings) * Extras.wingSizeOf(wingOwner);
      float hinge = Cosmetics.wingHinge(wings);
      String type = type(wings);
      float elbowU = data(wings, "elbow", type.equals("bat") ? 0.26F : 0.2F);
      float wristU = data(wings, "wrist", type.equals("bat") ? 0.55F : 0.43F);
      boolean rigid = type.equals("insect");
      // Yin-Yang Wings and the like: one picture per side, side by side in the image.
      boolean split = wings.data().has("split") && wings.data().get("split").getAsBoolean();
      double time = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9;
      matrices.pushPose();
      this.getParentModel().body.translateAndRotate(matrices);
      // The wing's middle sits at chest height (the body is 0.75 long from the neck down); the joint
      // moves up or down with where it is in the picture, but stays on the back.
      double joint = Math.max(0.3, Math.min(0.62, 0.42 - (0.5 - hinge) * HEIGHT * scale));
      matrices.translate(0.0, joint, 0.17);
      // The wings lag behind the body (and drift in the wind): swing the whole pair a little, and
      // sweep / bank each wing at the shoulder on top of its own beat.
      CosmeticPhysics.Motion motion = wingOwner == null ? null : CosmeticPhysics.of(wingOwner);
      float lagSweep = motion == null ? 0.0F : motion.pitch * 18.0F;
      float lagBank = motion == null ? 0.0F : motion.roll * 12.0F;
      if (motion != null) {
         CosmeticPhysics.swing(matrices, motion, 0.25F);
         matrices.translate(0.0F, motion.dragY * 0.3F, 0.0F);
      }

      matrices.scale(scale, scale, scale);
      for (int side = -1; side <= 1; side += 2) {
         int s = side;
         float lift = pose.lift() + s * (pose.bank() + lagBank);
         matrices.pushPose();
         // Shoulder: the whole wing swings back/forward and up/down.
         matrices.mulPose(new Quaternionf().rotateY(-s * (float)Math.toRadians(pose.sweep() + lagSweep)).rotateZ(-s * (float)Math.toRadians(lift)));
         // The grid as flat x,y,z arrays (one small array each instead of hundreds of vectors per wing and frame).
         float[] p = new float[PTS * 3];
         Vector3f q = new Vector3f();
         Quaternionf rot = new Quaternionf();
         for (int i = 0; i <= COLS; i++) {
            float u = i / (float)COLS;
            for (int j = 0; j <= ROWS; j++) {
               float v = j / (float)ROWS;
               point(q, rot, u, v, hinge, elbowU, wristU, rigid, pose, time, s);
               int o = at(i, j);
               p[o] = q.x;
               p[o + 1] = q.y;
               p[o + 2] = q.z;
            }
         }

         float[] n = normals(p);
         // Two layers a little apart, so the wing has real thickness from the side (the back layer a
         // touch darker, like the underside of feathers).
         float[] front = shifted(p, n, 0.012F);
         float[] back = shifted(p, n, -0.012F);
         queue.submitCustomGeometry(matrices, RenderTypes.entityCutout(tex), (entry, vc) -> {
            mesh(entry, vc, front, n, light, s, 1.0F, split);
            mesh(entry, vc, back, n, light, s, 0.82F, split);
         });
         matrices.popPose();
      }

      matrices.popPose();
   }

   /** Where one point of the wing picture ends up, for the right wing, then mirrored for the left. */
   private static int at(int i, int j) {
      return (i * (ROWS + 1) + j) * 3;
   }

   private static void point(Vector3f q, Quaternionf rot, float u, float v, float hinge, float elbowU, float wristU, boolean rigid, WingMotion.Pose pose, double time, int side) {
      float x = SPAN * u;
      float y = HEIGHT * (v - hinge);
      // Cupped: the middle of the chord bulges back, less so towards the tip.
      float chord = (float)Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, v)));
      float z = pose.camber() * 0.07F * chord * (1.0F - 0.55F * u) * Math.min(1.0F, u * 6.0F);
      // Air shivers along the trailing edge and the tips.
      float edge = v * v * (0.3F + 0.7F * u);
      z += pose.flutter() * 0.025F * edge * (float)Math.sin(time * 23.0 + u * 11.0 + v * 4.0 + side);
      q.set(x, y, z);
      if (!rigid) {
         // Twist grows towards the tip (leading edge up = positive), around the span line.
         float tw = (float)Math.toRadians(pose.twist()) * smooth(0.1F, 1.0F, u);
         q.rotateX(-tw);
         // Wrist first (it rides on the forearm), then the elbow; each blends in over a short stretch
         // so the bend is a smooth curve rather than a crease.
         bend(q, rot, SPAN * wristU, smooth(wristU - 0.04F, wristU + 0.04F, u), pose.wrist(), pose.tipLift());
         bend(q, rot, SPAN * elbowU, smooth(elbowU - 0.05F, elbowU + 0.05F, u), pose.elbow(), 0.0F);
      }

      q.x *= side;
   }

   private static void bend(Vector3f q, Quaternionf rot, float pivotX, float amount, float foldDeg, float liftDeg) {
      if (amount <= 0.0F) {
         return;
      }

      q.x -= pivotX;
      rot.identity().rotateY(-(float)Math.toRadians(foldDeg) * amount).rotateZ(-(float)Math.toRadians(liftDeg) * amount).transform(q);
      q.x += pivotX;
   }

   private static float smooth(float a, float b, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - a) / (b - a)));
      return t * t * (3.0F - 2.0F * t);
   }

   private static float[] shifted(float[] p, float[] n, float d) {
      float[] out = new float[p.length];
      Vector3f t = new Vector3f();
      for (int o = 0; o < p.length; o += 3) {
         t.set(n[o], n[o + 1], n[o + 2]).mul(d).add(p[o], p[o + 1], p[o + 2]);
         out[o] = t.x;
         out[o + 1] = t.y;
         out[o + 2] = t.z;
      }

      return out;
   }

   /** Smooth normals from the neighbouring grid points. */
   private static float[] normals(float[] p) {
      float[] n = new float[PTS * 3];
      Vector3f du = new Vector3f();
      Vector3f dv = new Vector3f();
      for (int i = 0; i <= COLS; i++) {
         for (int j = 0; j <= ROWS; j++) {
            int a = at(Math.min(COLS, i + 1), j);
            int b = at(Math.max(0, i - 1), j);
            du.set(p[a], p[a + 1], p[a + 2]).sub(p[b], p[b + 1], p[b + 2]);
            a = at(i, Math.min(ROWS, j + 1));
            b = at(i, Math.max(0, j - 1));
            dv.set(p[a], p[a + 1], p[a + 2]).sub(p[b], p[b + 1], p[b + 2]);
            Vector3f c = dv.cross(du);
            if (c.lengthSquared() < 1.0E-10F) {
               c.set(0.0F, 0.0F, 1.0F);
            } else {
               c.normalize();
            }

            int o = at(i, j);
            n[o] = c.x;
            n[o + 1] = c.y;
            n[o + 2] = c.z;
         }
      }

      return n;
   }

   private static final int PTS = (COLS + 1) * (ROWS + 1);
   private static final float[] SCRATCH_POS = new float[PTS * 3];
   private static final float[] SCRATCH_NP = new float[PTS * 3];
   private static final float[] SCRATCH_NN = new float[PTS * 3];

   /**
    * Both layers' quads. Every grid point is shared by up to four cells (and two windings), so its position and both
    * possible normals (facing either way) are worked out once here instead of per vertex, and nothing is allocated
    * per vertex; the vertices are exactly the ones the old per-vertex code made.
    */
   private static void mesh(PoseStack.Pose entry, VertexConsumer vc, float[] p, float[] n, int light, int side, float shade, boolean split) {
      Matrix4f m = entry.pose();
      boolean rt = com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread();
      float[] pos = rt ? SCRATCH_POS : new float[PTS * 3];
      float[] np = rt ? SCRATCH_NP : new float[PTS * 3];
      float[] nn = rt ? SCRATCH_NN : new float[PTS * 3];
      Vector3f t = new Vector3f();
      Vector3f v = new Vector3f();
      for (int i = 0; i <= COLS; i++) {
         for (int j = 0; j <= ROWS; j++) {
            int o = at(i, j);
            m.transformPosition(p[o], p[o + 1], p[o + 2], t);
            pos[o] = t.x;
            pos[o + 1] = t.y;
            pos[o + 2] = t.z;
            for (int sgn = 0; sgn < 2; sgn++) {
               float f = sgn == 0 ? 1.0F : -1.0F;
               // Tilt the light a bit towards "up" (model y points down), so wings folded along
               // the back don't go dull grey.
               v.set(n[o] * f, n[o + 1] * f - 0.45F, n[o + 2] * f).normalize();
               entry.transformNormal(v.x, v.y, v.z, t);
               float[] dst = sgn == 0 ? np : nn;
               dst[o] = t.x;
               dst[o + 1] = t.y;
               dst[o + 2] = t.z;
            }
         }
      }

      int c255 = (int)(shade * 255.0F);
      int color = 255 << 24 | c255 << 16 | c255 << 8 | c255;
      int[] ci = new int[4];
      int[] cj = new int[4];
      for (int i = 0; i < COLS; i++) {
         float u0 = i / (float)COLS;
         float u1 = (i + 1) / (float)COLS;
         for (int j = 0; j < ROWS; j++) {
            float v0 = j / (float)ROWS;
            float v1 = (j + 1) / (float)ROWS;
            ci[0] = i; cj[0] = j;
            ci[1] = i; cj[1] = j + 1;
            ci[2] = i + 1; cj[2] = j + 1;
            ci[3] = i + 1; cj[3] = j;
            // Which way this winding faces; its normal must point the same way.
            int a = at(i, j);
            int b = at(i, j + 1);
            int c = at(i + 1, j + 1);
            float bx = p[b] - p[a], by = p[b + 1] - p[a + 1], bz = p[b + 2] - p[a + 2];
            float cx = p[c] - p[a], cy = p[c + 1] - p[a + 1], cz = p[c + 2] - p[a + 2];
            float fx = by * cz - bz * cy;
            float fy = bz * cx - bx * cz;
            float fz = bx * cy - by * cx;
            for (int pass = 0; pass < 2; pass++) {
               for (int k = 0; k < 4; k++) {
                  int idx = pass == 0 ? k : 3 - k;
                  int gi = ci[idx];
                  int gj = cj[idx];
                  int o = at(gi, gj);
                  boolean flip = n[o] * fx + n[o + 1] * fy + n[o + 2] * fz < 0.0F;
                  if (pass == 1) {
                     flip = !flip;
                  }

                  float[] nv = flip ? nn : np;
                  float uu = idx < 2 ? u0 : u1;
                  float vv = idx == 0 || idx == 3 ? v0 : v1;
                  vc.addVertex(pos[o], pos[o + 1], pos[o + 2], color, split ? (side > 0 ? 0.5F : 0.0F) + uu * 0.5F : uu, vv,
                     OverlayTexture.NO_OVERLAY, light, nv[o], nv[o + 1], nv[o + 2]);
               }
            }
         }
      }
   }

   private static String type(Cosmetics.Cosmetic c) {
      if (c.data().has("type")) {
         return c.data().get("type").getAsString();
      }

      String name = c.name() == null ? "" : c.name().toLowerCase();
      if (name.contains("butterfly") || name.contains("moth") || name.contains("fairy") || name.contains("morpho")) {
         return "insect";
      } else if (name.contains("demon") || name.contains("dragon") || name.contains("galaxy") || name.contains("bat")) {
         return "bat";
      } else {
         return "feather";
      }
   }

   public static boolean insect(Cosmetics.Cosmetic c) {
      return type(c).equals("insect");
   }

   private static float data(Cosmetics.Cosmetic c, String key, float def) {
      return c.data().has(key) ? c.data().get(key).getAsFloat() : def;
   }
}
