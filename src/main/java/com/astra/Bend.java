package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Bendable limbs for emotes (like Lunar Client / Emotecraft): an arm, leg or the body is drawn as
 * two halves with a joint in the middle (elbow, knee, waist). Every face of the box is cut at the
 * joint; the upper half stays, the cut line turns by half the angle and the lower half by the whole
 * angle, so the skin bends smoothly instead of the limb staying one stiff block.
 */
public final class Bend {
   /** Bend angle (radians, around the part's x axis like xRot: negative = forwards) per model part. */
   private static final Map<ModelPart, Float> ANGLES = new WeakHashMap<>();
   /** Height of the elbow / knee in the limb (px below the pivot): the middle of the 12 px box that starts 2 px above it (arms) or at it (legs: 6). */
   public static final float ELBOW = 4.0F;
   public static final float KNEE = 6.0F;
   /** Any part bent at all: checked first by every model part drawn (WeakHashMap.isEmpty cleans up each call). */
   private static volatile boolean any;

   private Bend() {
   }

   public static void set(ModelPart part, float angle) {
      if (Math.abs(angle) < 0.01F) {
         ANGLES.remove(part);
      } else {
         ANGLES.put(part, angle);
      }

      any = !ANGLES.isEmpty();
   }

   public static void clear(ModelPart... parts) {
      for (ModelPart p : parts) {
         ANGLES.remove(p);
      }

      any = !ANGLES.isEmpty();
   }

   public static Float angle(ModelPart part) {
      return any ? ANGLES.get(part) : null;
   }

   /** One corner: x, y, z, u, v, side (0 above the joint, 1 on it, 2 below). */
   private static final int F = 6;

   /** Scratch space for one compile() call: the corners of the upper and lower half of a face, and the vectors. */
   private static final class Scratch {
      float[] upper = new float[8 * F];
      float[] lower = new float[8 * F];
      int[] order = new int[16];
      final Vector3f n = new Vector3f();
      final Vector3f normal = new Vector3f();
      final Vector3f p = new Vector3f();

      float[] grow(float[] a, int corners) {
         return corners * F <= a.length ? a : java.util.Arrays.copyOf(a, Math.max(a.length * 2, corners * F));
      }
   }

   private static void put(float[] buf, int at, float x, float y, float z, float u, float v, int side) {
      int o = at * F;
      buf[o] = x;
      buf[o + 1] = y;
      buf[o + 2] = z;
      buf[o + 3] = u;
      buf[o + 4] = v;
      buf[o + 5] = side;
   }

   /** Draws the part's boxes bent by `angle` at their middle (replaces ModelPart's own drawing). */
   public static void compile(List<ModelPart.Cube> cuboids, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color, float angle) {
      Matrix4f pose = entry.pose();
      // one set of scratch arrays per call instead of new lists, records and vectors for every face
      Scratch sc = new Scratch();
      for (ModelPart.Cube c : cuboids) {
         float joint = (c.minY + c.maxY) / 2.0F;
         float zc = (c.minZ + c.maxZ) / 2.0F;
         for (ModelPart.Polygon poly : c.polygons) {
            ModelPart.Vertex[] vs = poly.vertices();
            sc.upper = sc.grow(sc.upper, vs.length * 2);
            sc.lower = sc.grow(sc.lower, vs.length * 2);
            float[] upper = sc.upper;
            float[] lower = sc.lower;
            int nu = 0;
            int nl = 0;
            // Split the face at the joint plane (Sutherland-Hodgman on y = joint).
            for (int i = 0; i < vs.length; i++) {
               ModelPart.Vertex a = vs[i];
               ModelPart.Vertex b = vs[(i + 1) % vs.length];
               boolean aUp = a.y() <= joint;
               boolean bUp = b.y() <= joint;
               if (aUp) {
                  put(upper, nu++, a.x(), a.y(), a.z(), a.u(), a.v(), 0);
               } else {
                  put(lower, nl++, a.x(), a.y(), a.z(), a.u(), a.v(), 2);
               }

               if (aUp != bUp) {
                  float t = (joint - a.y()) / (b.y() - a.y());
                  float mx = a.x() + (b.x() - a.x()) * t;
                  float mz = a.z() + (b.z() - a.z()) * t;
                  float mu = a.u() + (b.u() - a.u()) * t;
                  float mv = a.v() + (b.v() - a.v()) * t;
                  put(upper, nu++, mx, joint, mz, mu, mv, 1);
                  put(lower, nl++, mx, joint, mz, mu, mv, 1);
               }
            }

            emit(sc, upper, nu, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
            emit(sc, lower, nl, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
         }
      }
   }

   private static void emit(
      Scratch sc, float[] buf, int size, ModelPart.Polygon poly, Matrix4f pose, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color, float angle,
      float joint, float zc
   ) {
      if (size > sc.order.length) {
         sc.order = new int[size * 2];
      }

      for (int i = 0; i < size; i++) {
         sc.order[i] = i;
      }

      emit(sc, buf, sc.order, size, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
   }

   /** Draws the corners buf[order[0..size)] as one quad (and the rest as more quads, like before). */
   private static void emit(
      Scratch sc, float[] buf, int[] order, int size, ModelPart.Polygon poly, Matrix4f pose, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color,
      float angle, float joint, float zc
   ) {
      if (size < 3) {
         return;
      }

      // The joint line turns by half the angle, everything below it by the whole angle.
      float sides = 0.0F;
      for (int i = 0; i < size; i++) {
         sides += (int)buf[order[i] * F + 5];
      }

      float normalTurn = angle * (sides / size) / 2.0F;
      Vector3f n = sc.n.set(poly.normal()).rotateX(normalTurn);
      Vector3f normal = entry.transformNormal(n, sc.normal);
      // Entity render types draw quads: a 3-point piece repeats its last point.
      int count = size >= 4 ? 4 : 3;
      for (int i = 0; i < 4; i++) {
         int o = order[Math.min(i, count - 1)] * F;
         float vx = buf[o];
         float vy = buf[o + 1];
         float vz = buf[o + 2];
         float vu = buf[o + 3];
         float vv = buf[o + 4];
         int side = (int)buf[o + 5];
         float a = angle * side / 2.0F;
         float dy = vy - joint;
         float dz = vz - zc;
         float cos = (float)Math.cos(a);
         float sin = (float)Math.sin(a);
         float y = joint + dy * cos - dz * sin;
         float z = zc + dy * sin + dz * cos;
         Vector3f p = pose.transformPosition(vx / 16.0F, y / 16.0F, z / 16.0F, sc.p);
         vc.addVertex(p.x, p.y, p.z, color, vu, vv, overlay, light, normal.x, normal.y, normal.z);
      }

      // A face cut into 5+ corners (doesn't happen for boxes cut once) would need a second quad.
      if (size > 4) {
         int[] rest = new int[size - 2];
         rest[0] = order[0];
         for (int i = 3; i < size; i++) {
            rest[i - 2] = order[i];
         }

         emit(sc, buf, rest, size - 2, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
      }
   }
}
