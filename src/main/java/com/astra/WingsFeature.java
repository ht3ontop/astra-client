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

      Cosmetics.Cosmetic wings = Cosmetics.WINGS_WORN.get(state);
      if (wings == null) {
         return;
      }

      java.util.UUID wingOwner = Emotes.STATE_OWNER.get(state);
      int wingTint = wingOwner == null ? -1 : Extras.tintOf(wingOwner, "wings");
      Identifier tex = wingTint >= 0 ? Cosmetics.tintedTexture(wings, wingTint) : Cosmetics.imageTexture(wings);
      if (tex == null) {
         return;
      }

      WingMotion.Pose pose = WingMotion.POSE.get(state);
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
         Vector3f[][] p = new Vector3f[COLS + 1][ROWS + 1];
         for (int i = 0; i <= COLS; i++) {
            float u = i / (float)COLS;
            for (int j = 0; j <= ROWS; j++) {
               float v = j / (float)ROWS;
               p[i][j] = point(u, v, hinge, elbowU, wristU, rigid, pose, time, s);
            }
         }

         Vector3f[][] n = normals(p);
         // Two layers a little apart, so the wing has real thickness from the side (the back layer a
         // touch darker, like the underside of feathers).
         Vector3f[][] front = shifted(p, n, 0.012F);
         Vector3f[][] back = shifted(p, n, -0.012F);
         queue.submitCustomGeometry(matrices, RenderTypes.entityCutout(tex), (entry, vc) -> {
            mesh(entry, vc, front, n, light, s, 1.0F, split);
            mesh(entry, vc, back, n, light, s, 0.82F, split);
         });
         matrices.popPose();
      }

      matrices.popPose();
   }

   /** Where one point of the wing picture ends up, for the right wing, then mirrored for the left. */
   private static Vector3f point(float u, float v, float hinge, float elbowU, float wristU, boolean rigid, WingMotion.Pose pose, double time, int side) {
      float x = SPAN * u;
      float y = HEIGHT * (v - hinge);
      // Cupped: the middle of the chord bulges back, less so towards the tip.
      float chord = (float)Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, v)));
      float z = pose.camber() * 0.07F * chord * (1.0F - 0.55F * u) * Math.min(1.0F, u * 6.0F);
      // Air shivers along the trailing edge and the tips.
      float edge = v * v * (0.3F + 0.7F * u);
      z += pose.flutter() * 0.025F * edge * (float)Math.sin(time * 23.0 + u * 11.0 + v * 4.0 + side);
      Vector3f q = new Vector3f(x, y, z);
      if (!rigid) {
         // Twist grows towards the tip (leading edge up = positive), around the span line.
         float tw = (float)Math.toRadians(pose.twist()) * smooth(0.1F, 1.0F, u);
         q.rotateX(-tw);
         // Wrist first (it rides on the forearm), then the elbow; each blends in over a short stretch
         // so the bend is a smooth curve rather than a crease.
         bend(q, SPAN * wristU, smooth(wristU - 0.04F, wristU + 0.04F, u), pose.wrist(), pose.tipLift());
         bend(q, SPAN * elbowU, smooth(elbowU - 0.05F, elbowU + 0.05F, u), pose.elbow(), 0.0F);
      }

      q.x *= side;
      return q;
   }

   private static void bend(Vector3f q, float pivotX, float amount, float foldDeg, float liftDeg) {
      if (amount <= 0.0F) {
         return;
      }

      q.x -= pivotX;
      new Quaternionf().rotateY(-(float)Math.toRadians(foldDeg) * amount).rotateZ(-(float)Math.toRadians(liftDeg) * amount).transform(q);
      q.x += pivotX;
   }

   private static float smooth(float a, float b, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - a) / (b - a)));
      return t * t * (3.0F - 2.0F * t);
   }

   private static Vector3f[][] shifted(Vector3f[][] p, Vector3f[][] n, float d) {
      Vector3f[][] out = new Vector3f[p.length][];
      for (int i = 0; i < p.length; i++) {
         out[i] = new Vector3f[p[i].length];
         for (int j = 0; j < p[i].length; j++) {
            out[i][j] = new Vector3f(n[i][j]).mul(d).add(p[i][j]);
         }
      }

      return out;
   }

   /** Smooth normals from the neighbouring grid points. */
   private static Vector3f[][] normals(Vector3f[][] p) {
      Vector3f[][] n = new Vector3f[COLS + 1][ROWS + 1];
      for (int i = 0; i <= COLS; i++) {
         for (int j = 0; j <= ROWS; j++) {
            Vector3f du = new Vector3f(p[Math.min(COLS, i + 1)][j]).sub(p[Math.max(0, i - 1)][j]);
            Vector3f dv = new Vector3f(p[i][Math.min(ROWS, j + 1)]).sub(p[i][Math.max(0, j - 1)]);
            Vector3f c = dv.cross(du);
            n[i][j] = c.lengthSquared() < 1.0E-10F ? new Vector3f(0.0F, 0.0F, 1.0F) : c.normalize();
         }
      }

      return n;
   }

   private static void mesh(PoseStack.Pose entry, VertexConsumer vc, Vector3f[][] p, Vector3f[][] n, int light, int side, float shade, boolean split) {
      Matrix4f m = entry.pose();
      for (int i = 0; i < COLS; i++) {
         float u0 = i / (float)COLS;
         float u1 = (i + 1) / (float)COLS;
         for (int j = 0; j < ROWS; j++) {
            float v0 = j / (float)ROWS;
            float v1 = (j + 1) / (float)ROWS;
            int[][] c = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
            float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            // Which way this winding faces; its normal must point the same way.
            Vector3f a = p[c[0][0]][c[0][1]];
            Vector3f face = new Vector3f(p[c[1][0]][c[1][1]]).sub(a).cross(new Vector3f(p[c[2][0]][c[2][1]]).sub(a));
            for (int pass = 0; pass < 2; pass++) {
               for (int k = 0; k < 4; k++) {
                  int idx = pass == 0 ? k : 3 - k;
                  Vector3f pt = p[c[idx][0]][c[idx][1]];
                  Vector3f nn = new Vector3f(n[c[idx][0]][c[idx][1]]);
                  if (nn.dot(face) < 0.0F) {
                     nn.negate();
                  }

                  if (pass == 1) {
                     nn.negate();
                  }

                  // Tilt the light a bit towards "up" (model y points down), so wings folded along
                  // the back don't go dull grey.
                  nn.y -= 0.45F;
                  nn.normalize();

                  vc.addVertex(m, pt.x, pt.y, pt.z)
                     .setColor(shade, shade, shade, 1.0F)
                     .setUv(split ? (side > 0 ? 0.5F : 0.0F) + uv[idx][0] * 0.5F : uv[idx][0], uv[idx][1])
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(light)
                     .setNormal(entry, nn.x, nn.y, nn.z);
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
