package com.astra.gui;

import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws textured Minecraft-style boxes in 3D inside a menu. Each box face is a parallelogram on
 * screen (straight-on projection), so it can be drawn as one texture region with a skewed 2D
 * transform. Faces turned away are skipped and the rest are drawn back to front.
 */
final class Box3D {
   private record Face(float depth, float ox, float oy, float ax, float ay, float bx, float by, int u, int v, int rw, int rh, Identifier tex, int texW, int texH) {
   }

   private final List<Face> faces = new ArrayList<>();
   private Identifier tex;
   private int texW;
   private int texH;
   private final Matrix4f view;
   private final float scale;
   private final float cx;
   private final float cy;

   /** pitch/yaw in radians; scale = screen pixels per model unit; (cx, cy) = where model origin lands. */
   Box3D(Identifier tex, int texW, int texH, float pitch, float yaw, float scale, float cx, float cy) {
      this.tex = tex;
      this.texW = texW;
      this.texH = texH;
      this.view = new Matrix4f().rotateX(pitch).rotateY(yaw);
      this.scale = scale;
      this.cx = cx;
      this.cy = cy;
   }

   /** Boxes added from now on use this texture (e.g. a cape next to the skin), sorted together with the rest. */
   void texture(Identifier tex, int texW, int texH) {
      this.tex = tex;
      this.texW = texW;
      this.texH = texH;
   }

   /**
    * A box from (x0,y0,z0) to (x1,y1,z1) in model space (y up, front = +z), moved by `model`,
    * textured with the usual Minecraft box layout at (u, v) for a w x h x d box.
    */
   void box(Matrix4f model, float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d) {
      Matrix4f m = new Matrix4f(this.view).mul(model == null ? new Matrix4f() : model);
      // front / back / right (x0 side) / left (x1 side) / top / bottom: origin, u edge end, v edge end.
      this.face(m, x0, y1, z1, x1, y1, z1, x0, y0, z1, u + d, v + d, w, h);
      this.face(m, x1, y1, z0, x0, y1, z0, x1, y0, z0, u + d + w + d, v + d, w, h);
      this.face(m, x0, y1, z0, x0, y1, z1, x0, y0, z0, u, v + d, d, h);
      this.face(m, x1, y1, z1, x1, y1, z0, x1, y0, z1, u + d + w, v + d, d, h);
      this.face(m, x0, y1, z0, x1, y1, z0, x0, y1, z1, u + d, v, w, d);
      this.face(m, x0, y0, z1, x1, y0, z1, x0, y0, z0, u + d + w, v, w, d);
   }

   private void face(Matrix4f m, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz, int tu, int tv, int rw, int rh) {
      Vector3f o = m.transformPosition(new Vector3f(ox, oy, oz));
      Vector3f a = m.transformPosition(new Vector3f(ux, uy, uz)).sub(o);
      Vector3f b = m.transformPosition(new Vector3f(vx, vy, vz)).sub(o);
      // Screen: x right, y down.
      float sax = a.x * this.scale;
      float say = -a.y * this.scale;
      float sbx = b.x * this.scale;
      float sby = -b.y * this.scale;
      float cross = sax * sby - say * sbx;
      if (cross <= 0.01F) {
         return; // turned away (or edge-on)
      }

      float depth = o.z + (a.z + b.z) * 0.5F;
      this.faces.add(new Face(depth, this.cx + o.x * this.scale, this.cy - o.y * this.scale, sax, say, sbx, sby, tu, tv, rw, rh, this.tex, this.texW, this.texH));
   }

   /**
    * The same picture drawn into an image instead of the screen (once, for a still preview):
    * every face is filled pixel by pixel from the texture, back to front. k = texture pixels per
    * model pixel (HD packs).
    */
   void raster(com.mojang.blaze3d.platform.NativeImage out, com.mojang.blaze3d.platform.NativeImage src, int k) {
      this.faces.sort((p, q) -> Float.compare(p.depth, q.depth));
      int ow = out.getWidth();
      int oh = out.getHeight();
      for (Face f : this.faces) {
         float det = f.ax * f.by - f.ay * f.bx;
         if (Math.abs(det) < 1.0E-4F) {
            continue;
         }

         float minX = Math.min(Math.min(f.ox, f.ox + f.ax), Math.min(f.ox + f.bx, f.ox + f.ax + f.bx));
         float maxX = Math.max(Math.max(f.ox, f.ox + f.ax), Math.max(f.ox + f.bx, f.ox + f.ax + f.bx));
         float minY = Math.min(Math.min(f.oy, f.oy + f.ay), Math.min(f.oy + f.by, f.oy + f.ay + f.by));
         float maxY = Math.max(Math.max(f.oy, f.oy + f.ay), Math.max(f.oy + f.by, f.oy + f.ay + f.by));
         for (int y = Math.max(0, (int)Math.floor(minY)); y < Math.min(oh, (int)Math.ceil(maxY)); y++) {
            for (int x = Math.max(0, (int)Math.floor(minX)); x < Math.min(ow, (int)Math.ceil(maxX)); x++) {
               float px = x + 0.5F - f.ox;
               float py = y + 0.5F - f.oy;
               float s = (px * f.by - py * f.bx) / det;
               float t = (f.ax * py - f.ay * px) / det;
               if (s < 0 || s >= 1 || t < 0 || t >= 1) {
                  continue;
               }

               int tx = (int)((f.u + s * f.rw) * k);
               int ty = (int)((f.v + t * f.rh) * k);
               if (tx < 0 || ty < 0 || tx >= src.getWidth() || ty >= src.getHeight()) {
                  continue;
               }

               int c = Gui.px(src, tx, ty);
               int a = c >>> 24;
               if (a == 0) {
                  continue;
               }

               if (a < 255) {
                  int d = Gui.px(out, x, y);
                  float fa = a / 255.0F;
                  int r = (int)((c >> 16 & 255) * fa + (d >> 16 & 255) * (1 - fa));
                  int g = (int)((c >> 8 & 255) * fa + (d >> 8 & 255) * (1 - fa));
                  int b = (int)((c & 255) * fa + (d & 255) * (1 - fa));
                  int da = Math.min(255, a + (d >>> 24));
                  c = da << 24 | r << 16 | g << 8 | b;
               }

               Gui.setPx(out, x, y, c);
            }
         }
      }

      this.faces.clear();
   }

   void draw(GuiGraphics ctx) {
      this.faces.sort((p, q) -> Float.compare(p.depth, q.depth));
      for (Face f : this.faces) {
         Gui.push(ctx);
         ctx.pose().mul(new Matrix3x2f(f.ax / f.rw, f.ay / f.rw, f.bx / f.rh, f.by / f.rh, f.ox, f.oy));
         Gui.region(ctx, f.tex, 0, 0, f.rw, f.rh, f.u, f.v, f.rw, f.rh, f.texW, f.texH);
         Gui.pop(ctx);
      }

      this.faces.clear();
   }
}
