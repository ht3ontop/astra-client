package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Vertices without garbage. VertexConsumer.addVertex(pose, x, y, z) and setNormal(pose, x, y, z) each make a new
 * Vector3f for every vertex; with wings, 3D skin layers and 3D cosmetics on ten players that was gigabytes of
 * short-lived objects a minute (the biggest cause of GC stutter in the benchmark). These do the same maths into a
 * scratch vector (shared on the render thread; any other thread gets its own).
 */
public final class FastVerts {
   private static final Vector3f POS = new Vector3f();
   private static final Vector3f NRM = new Vector3f();

   private FastVerts() {
   }

   /** Like addVertex(pose, x, y, z): the position moved by the pose, then the vertex started at it. */
   public static VertexConsumer pos(VertexConsumer vc, Matrix4f m, float x, float y, float z) {
      Vector3f p = m.transformPosition(x, y, z, scratch());
      return vc.addVertex(p.x, p.y, p.z);
   }

   /** Like setNormal(pose, x, y, z), written to out (no new vector). */
   public static Vector3f normal(PoseStack.Pose e, float x, float y, float z, Vector3f out) {
      return e.transformNormal(x, y, z, out);
   }

   /** A whole entity-format vertex; the normal is used as it is (transform it once per quad with normal()). */
   public static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
      Vector3f p = m.transformPosition(x, y, z, scratch());
      vc.addVertex(p.x, p.y, p.z, color, u, v, overlay, light, nx, ny, nz);
   }

   private static Vector3f scratch() {
      return com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? POS : new Vector3f();
   }

   /** A scratch vector for normals (the shared one on the render thread). */
   public static Vector3f nrm() {
      return com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? NRM : new Vector3f();
   }
}
