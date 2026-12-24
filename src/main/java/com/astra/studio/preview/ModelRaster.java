package com.astra.studio.preview;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import com.mojang.blaze3d.platform.NativeImage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class ModelRaster {
   private static final int RES = 16;
   private static final int SIZE = 256;
   private static final String[] DIRS = new String[]{"north", "south", "east", "west", "up", "down"};

   private ModelRaster() {
   }

   static NativeImage render(ModelRaster.Source src, String modelRef) throws IOException {
      JsonArray elements = null;
      JsonObject gui = null;
      Map<String, String> textures = new HashMap<>();
      String ref = modelRef;

      for (int depth = 0; ref != null && depth < 8 && !ref.contains("builtin/"); depth++) {
         String[] id = split(ref);
         String json = src.text("assets/" + id[0] + "/models/" + id[1] + ".json");
         if (json == null) {
            break;
         }

         JsonObject o = JsonParser.parseString(json).getAsJsonObject();
         if (elements == null && o.has("elements")) {
            elements = o.getAsJsonArray("elements");
         }

         if (gui == null && o.has("display") && o.getAsJsonObject("display").has("gui")) {
            gui = o.getAsJsonObject("display").getAsJsonObject("gui");
         }

         if (o.has("textures")) {
            for (Entry<String, JsonElement> e : o.getAsJsonObject("textures").entrySet()) {
               if (e.getValue().isJsonPrimitive()) {
                  textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
               }
            }
         }

         ref = o.has("parent") ? o.get("parent").getAsString() : null;
      }

      if (elements != null && !elements.isEmpty()) {
         Matrix4f display = new Matrix4f();
         if (gui != null) {
            float[] t = vec(gui, "translation", 0.0F);
            float[] r = vec(gui, "rotation", 0.0F);
            float[] s = vec(gui, "scale", 1.0F);
            display.translate(clamp(t[0], 80.0F), clamp(t[1], 80.0F), clamp(t[2], 80.0F))
               .rotateXYZ((float)Math.toRadians(r[0]), (float)Math.toRadians(r[1]), (float)Math.toRadians(r[2]))
               .scale(clamp(s[0], 4.0F), clamp(s[1], 4.0F), clamp(s[2], 4.0F));
         }

         NativeImage out = new NativeImage(256, 256, true);
         float[] depthBuf = new float[65536];
         Arrays.fill(depthBuf, Float.NEGATIVE_INFINITY);
         Map<String, NativeImage> texCache = new HashMap<>();
         boolean drawn = false;

         try {
            for (JsonElement je : elements) {
               JsonObject el = je.getAsJsonObject();
               if (el.has("from") && el.has("to") && el.has("faces")) {
                  float[] from = vec(el, "from", 0.0F);
                  float[] to = vec(el, "to", 0.0F);
                  Matrix4f m = new Matrix4f(display).translate(-8.0F, -8.0F, -8.0F).mul(elementRotation(el));
                  JsonObject faces = el.getAsJsonObject("faces");

                  for (String dir : DIRS) {
                     if (faces.has(dir)) {
                        JsonObject face = faces.getAsJsonObject(dir);
                        NativeImage tex = texture(src, textures, face, texCache);
                        if (tex != null) {
                           drawn |= drawFace(out, depthBuf, m, dir, from, to, face, tex);
                        }
                     }
                  }
               }
            }
         } finally {
            for (NativeImage t : texCache.values()) {
               if (t != null) {
                  t.close();
               }
            }
         }

         if (!drawn) {
            out.close();
            return null;
         } else {
            return crop(out);
         }
      } else {
         return null;
      }
   }

   private static Matrix4f elementRotation(JsonObject el) {
      Matrix4f m = new Matrix4f();
      if (el.has("rotation") && el.get("rotation").isJsonObject()) {
         JsonObject r = el.getAsJsonObject("rotation");
         float angle = r.has("angle") ? r.get("angle").getAsFloat() : 0.0F;
         if (angle == 0.0F) {
            return m;
         } else {
            float[] o = vec(r, "origin", 8.0F);
            String axis = r.has("axis") ? r.get("axis").getAsString() : "y";
            Vector3f ax = axis.equals("x")
               ? new Vector3f(1.0F, 0.0F, 0.0F)
               : (axis.equals("z") ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(0.0F, 1.0F, 0.0F));
            float rad = (float)Math.toRadians(angle);
            m.translate(o[0], o[1], o[2]);
            if (r.has("rescale") && r.get("rescale").getAsBoolean()) {
               float k = 1.0F / (float)Math.cos(rad);
               m.scale(ax.x == 1.0F ? 1.0F : k, ax.y == 1.0F ? 1.0F : k, ax.z == 1.0F ? 1.0F : k);
            }

            m.rotate(rad, ax).translate(-o[0], -o[1], -o[2]);
            return m;
         }
      } else {
         return m;
      }
   }

   private static NativeImage texture(ModelRaster.Source src, Map<String, String> textures, JsonObject face, Map<String, NativeImage> cache) throws IOException {
      String ref = face.has("texture") ? face.get("texture").getAsString() : null;

      for (int i = 0; ref != null && ref.startsWith("#") && i < 6; i++) {
         ref = textures.get(ref.substring(1));
      }

      if (ref != null && !ref.startsWith("#")) {
         String[] id = split(ref);
         String path = "assets/" + id[0] + "/textures/" + id[1] + ".png";
         if (!cache.containsKey(path)) {
            cache.put(path, src.image(path));
         }

         return cache.get(path);
      } else {
         return null;
      }
   }

   private static boolean drawFace(NativeImage out, float[] depthBuf, Matrix4f m, String dir, float[] f, float[] t, JsonObject face, NativeImage tex) {
      float x1 = f[0];
      float y1 = f[1];
      float z1 = f[2];
      float x2 = t[0];
      float y2 = t[1];
      float z2 = t[2];
      float[][] c;
      float[] uv;
      switch (dir) {
         case "north":
            c = new float[][]{{x2, y2, z1}, {x1, y2, z1}, {x1, y1, z1}, {x2, y1, z1}};
            uv = new float[]{16.0F - x2, 16.0F - y2, 16.0F - x1, 16.0F - y1};
            break;
         case "south":
            c = new float[][]{{x1, y2, z2}, {x2, y2, z2}, {x2, y1, z2}, {x1, y1, z2}};
            uv = new float[]{x1, 16.0F - y2, x2, 16.0F - y1};
            break;
         case "east":
            c = new float[][]{{x2, y2, z2}, {x2, y2, z1}, {x2, y1, z1}, {x2, y1, z2}};
            uv = new float[]{16.0F - z2, 16.0F - y2, 16.0F - z1, 16.0F - y1};
            break;
         case "west":
            c = new float[][]{{x1, y2, z1}, {x1, y2, z2}, {x1, y1, z2}, {x1, y1, z1}};
            uv = new float[]{z1, 16.0F - y2, z2, 16.0F - y1};
            break;
         case "up":
            c = new float[][]{{x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
            uv = new float[]{x1, z1, x2, z2};
            break;
         default:
            c = new float[][]{{x1, y1, z2}, {x2, y1, z2}, {x2, y1, z1}, {x1, y1, z1}};
            uv = new float[]{x1, 16.0F - z2, x2, 16.0F - z1};
      }

      if (face.has("uv") && face.getAsJsonArray("uv").size() == 4) {
         JsonArray a = face.getAsJsonArray("uv");
         uv = new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()};
      }

      float[][] cornerUv = new float[][]{{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
      int rot = face.has("rotation") ? Math.floorMod(face.get("rotation").getAsInt() / 90, 4) : 0;
      float[][] sx = new float[4][];

      for (int i = 0; i < 4; i++) {
         Vector3f p = m.transformPosition(new Vector3f(c[i][0], c[i][1], c[i][2]));
         float[] q = cornerUv[(i + 4 - rot) % 4];
         sx[i] = new float[]{(8.0F + p.x) * 16.0F, (8.0F - p.y) * 16.0F, p.z, q[0], q[1]};
      }

      float area = (sx[1][0] - sx[0][0]) * (sx[2][1] - sx[0][1]) - (sx[1][1] - sx[0][1]) * (sx[2][0] - sx[0][0]);
      if (area <= 0.0F) {
         return false;
      } else {
         float shade = switch (dir) {
            case "up" -> 1.0F;
            case "down" -> 0.5F;
            case "north", "south" -> 0.8F;
            default -> 0.6F;
         };
         int texW = tex.getWidth();
         int frameH = tex.getHeight() > texW && tex.getHeight() % texW == 0 ? texW : tex.getHeight();
         boolean a = triangle(out, depthBuf, sx[0], sx[1], sx[2], tex, texW, frameH, shade);
         boolean b = triangle(out, depthBuf, sx[0], sx[2], sx[3], tex, texW, frameH, shade);
         return a || b;
      }
   }

   private static boolean triangle(NativeImage out, float[] depthBuf, float[] p0, float[] p1, float[] p2, NativeImage tex, int texW, int frameH, float shade) {
      float det = (p1[1] - p2[1]) * (p0[0] - p2[0]) + (p2[0] - p1[0]) * (p0[1] - p2[1]);
      if (Math.abs(det) < 1.0E-6F) {
         return false;
      } else {
         int minX = Math.max(0, (int)Math.floor(Math.min(p0[0], Math.min(p1[0], p2[0]))));
         int maxX = Math.min(255, (int)Math.ceil(Math.max(p0[0], Math.max(p1[0], p2[0]))));
         int minY = Math.max(0, (int)Math.floor(Math.min(p0[1], Math.min(p1[1], p2[1]))));
         int maxY = Math.min(255, (int)Math.ceil(Math.max(p0[1], Math.max(p1[1], p2[1]))));
         boolean drawn = false;

         for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5F;

            for (int x = minX; x <= maxX; x++) {
               float px = x + 0.5F;
               float w0 = ((p1[1] - p2[1]) * (px - p2[0]) + (p2[0] - p1[0]) * (py - p2[1])) / det;
               float w1 = ((p2[1] - p0[1]) * (px - p2[0]) + (p0[0] - p2[0]) * (py - p2[1])) / det;
               float w2 = 1.0F - w0 - w1;
               if (!(w0 < -1.0E-4F) && !(w1 < -1.0E-4F) && !(w2 < -1.0E-4F)) {
                  float z = w0 * p0[2] + w1 * p1[2] + w2 * p2[2];
                  int idx = y * 256 + x;
                  if (!(z <= depthBuf[idx])) {
                     float u = w0 * p0[3] + w1 * p1[3] + w2 * p2[3];
                     float v = w0 * p0[4] + w1 * p1[4] + w2 * p2[4];
                     int tx = Math.min(texW - 1, Math.max(0, (int)Math.floor(u / 16.0F * texW)));
                     int ty = Math.min(frameH - 1, Math.max(0, (int)Math.floor(v / 16.0F * frameH)));
                     int argb = tex.getPixel(tx, ty);
                     int alpha = argb >>> 24;
                     if (alpha >= 26) {
                        int r = (int)((argb >> 16 & 0xFF) * shade);
                        int g = (int)((argb >> 8 & 0xFF) * shade);
                        int b = (int)((argb & 0xFF) * shade);
                        out.setPixel(x, y, alpha << 24 | r << 16 | g << 8 | b);
                        depthBuf[idx] = z;
                        drawn = true;
                     }
                  }
               }
            }
         }

         return drawn;
      }
   }

   private static NativeImage crop(NativeImage img) {
      int minX = 256;
      int minY = 256;
      int maxX = -1;
      int maxY = -1;

      for (int y = 0; y < 256; y++) {
         for (int x = 0; x < 256; x++) {
            if (img.getPixel(x, y) >>> 24 != 0) {
               minX = Math.min(minX, x);
               maxX = Math.max(maxX, x);
               minY = Math.min(minY, y);
               maxY = Math.max(maxY, y);
            }
         }
      }

      int side = Math.max(maxX - minX, maxY - minY) + 1 + 32;
      int ox = (minX + maxX + 1) / 2 - side / 2;
      int oy = (minY + maxY + 1) / 2 - side / 2;
      NativeImage out = new NativeImage(side, side, true);

      for (int y = 0; y < side; y++) {
         for (int xx = 0; xx < side; xx++) {
            int sx = ox + xx;
            int sy = oy + y;
            out.setPixel(xx, y, sx >= 0 && sy >= 0 && sx < 256 && sy < 256 ? img.getPixel(sx, sy) : 0);
         }
      }

      img.close();
      return out;
   }

   private static float[] vec(JsonObject o, String key, float fallback) {
      float[] v = new float[]{fallback, fallback, fallback};
      if (o.has(key) && o.get(key).isJsonArray()) {
         JsonArray a = o.getAsJsonArray(key);

         for (int i = 0; i < 3 && i < a.size(); i++) {
            v[i] = a.get(i).getAsFloat();
         }
      }

      return v;
   }

   private static float clamp(float v, float limit) {
      return Math.max(-limit, Math.min(limit, v));
   }

   private static String[] split(String ref) {
      int colon = ref.indexOf(58);
      return colon < 0 ? new String[]{"minecraft", ref} : new String[]{ref.substring(0, colon), ref.substring(colon + 1)};
   }

   interface Source {
      String text(String var1) throws IOException;

      NativeImage image(String var1) throws IOException;
   }
}
