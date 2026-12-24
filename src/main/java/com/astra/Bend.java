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

   private record V(float x, float y, float z, float u, float v, int side) {
   }

   /** Draws the part's boxes bent by `angle` at their middle (replaces ModelPart's own drawing). */
   public static void compile(List<ModelPart.Cube> cuboids, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color, float angle) {
      Matrix4f pose = entry.pose();
      for (ModelPart.Cube c : cuboids) {
         float joint = (c.minY + c.maxY) / 2.0F;
         float zc = (c.minZ + c.maxZ) / 2.0F;
         for (ModelPart.Polygon poly : c.polygons) {
            ModelPart.Vertex[] vs = poly.vertices();
            // Split the face at the joint plane (Sutherland-Hodgman on y = joint).
            List<V> upper = new ArrayList<>();
            List<V> lower = new ArrayList<>();
            for (int i = 0; i < vs.length; i++) {
               ModelPart.Vertex a = vs[i];
               ModelPart.Vertex b = vs[(i + 1) % vs.length];
               boolean aUp = a.y() <= joint;
               boolean bUp = b.y() <= joint;
               V va = new V(a.x(), a.y(), a.z(), a.u(), a.v(), aUp ? 0 : 2);
               (aUp ? upper : lower).add(va);
               if (aUp != bUp) {
                  float t = (joint - a.y()) / (b.y() - a.y());
                  V mid = new V(
                     a.x() + (b.x() - a.x()) * t,
                     joint,
                     a.z() + (b.z() - a.z()) * t,
                     a.u() + (b.u() - a.u()) * t,
                     a.v() + (b.v() - a.v()) * t,
                     1
                  );
                  upper.add(mid);
                  lower.add(mid);
               }
            }

            emit(upper, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
            emit(lower, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
         }
      }
   }

   private static void emit(
      List<V> quad, ModelPart.Polygon poly, Matrix4f pose, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color, float angle, float joint, float zc
   ) {
      if (quad.size() < 3) {
         return;
      }

      // The joint line turns by half the angle, everything below it by the whole angle.
      float sides = 0.0F;
      for (V v : quad) {
         sides += v.side;
      }

      float normalTurn = angle * (sides / quad.size()) / 2.0F;
      Vector3f n = new Vector3f(poly.normal()).rotateX(normalTurn);
      Vector3f normal = entry.transformNormal(n, new Vector3f());
      // Entity render types draw quads: a 3-point piece repeats its last point.
      int count = quad.size() >= 4 ? 4 : 3;
      for (int i = 0; i < 4; i++) {
         V v = quad.get(Math.min(i, count - 1));
         float a = angle * v.side / 2.0F;
         float dy = v.y - joint;
         float dz = v.z - zc;
         float cos = (float)Math.cos(a);
         float sin = (float)Math.sin(a);
         float y = joint + dy * cos - dz * sin;
         float z = zc + dy * sin + dz * cos;
         Vector3f p = pose.transformPosition(v.x / 16.0F, y / 16.0F, z / 16.0F, new Vector3f());
         vc.addVertex(p.x, p.y, p.z, color, v.u, v.v, overlay, light, normal.x, normal.y, normal.z);
      }

      // A face cut into 5+ corners (doesn't happen for boxes cut once) would need a second quad.
      if (quad.size() > 4) {
         List<V> rest = new ArrayList<>();
         rest.add(quad.get(0));
         rest.addAll(quad.subList(3, quad.size()));
         emit(rest, poly, pose, entry, vc, light, overlay, color, angle, joint, zc);
      }
   }
}
