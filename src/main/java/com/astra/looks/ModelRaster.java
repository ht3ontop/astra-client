package com.astra.looks;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class ModelRaster {
    private static final int RES = 16;
    private static final int SIZE = 256;
    private static final String[] DIRS = new String[]{"north", "south", "east", "west", "up", "down"};

    private ModelRaster() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static NativeImage render(Source src, String modelRef) throws IOException {
        String[] id;
        String json;
        JsonArray elements = null;
        JsonObject gui = null;
        HashMap<String, String> textures = new HashMap<String, String>();
        String ref = modelRef;
        for (int depth = 0; ref != null && depth < 8 && !ref.contains("builtin/") && (json = src.text("assets/" + (id = ModelRaster.split(ref))[0] + "/models/" + id[1] + ".json")) != null; ++depth) {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (elements == null && o.has("elements")) {
                elements = o.getAsJsonArray("elements");
            }
            if (gui == null && o.has("display") && o.getAsJsonObject("display").has("gui")) {
                gui = o.getAsJsonObject("display").getAsJsonObject("gui");
            }
            if (o.has("textures")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("textures").entrySet()) {
                    if (!e.getValue().isJsonPrimitive()) continue;
                    textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
                }
            }
            ref = o.has("parent") ? o.get("parent").getAsString() : null;
        }
        if (elements == null || elements.isEmpty()) {
            return null;
        }
        Matrix4f display = new Matrix4f();
        if (gui != null) {
            float[] t = ModelRaster.vec(gui, "translation", 0.0f);
            float[] r = ModelRaster.vec(gui, "rotation", 0.0f);
            float[] s = ModelRaster.vec(gui, "scale", 1.0f);
            display.translate(ModelRaster.clamp(t[0], 80.0f), ModelRaster.clamp(t[1], 80.0f), ModelRaster.clamp(t[2], 80.0f)).rotateXYZ((float)Math.toRadians(r[0]), (float)Math.toRadians(r[1]), (float)Math.toRadians(r[2])).scale(ModelRaster.clamp(s[0], 4.0f), ModelRaster.clamp(s[1], 4.0f), ModelRaster.clamp(s[2], 4.0f));
        }
        NativeImage out = new NativeImage(256, 256, true);
        float[] depthBuf = new float[65536];
        Arrays.fill(depthBuf, Float.NEGATIVE_INFINITY);
        HashMap<String, NativeImage> texCache = new HashMap<String, NativeImage>();
        boolean drawn = false;
        try {
            for (JsonElement je : elements) {
                JsonObject el = je.getAsJsonObject();
                if (!el.has("from") || !el.has("to") || !el.has("faces")) continue;
                float[] from = ModelRaster.vec(el, "from", 0.0f);
                float[] to = ModelRaster.vec(el, "to", 0.0f);
                Matrix4f m = new Matrix4f((Matrix4fc)display).translate(-8.0f, -8.0f, -8.0f).mul((Matrix4fc)ModelRaster.elementRotation(el));
                JsonObject faces = el.getAsJsonObject("faces");
                for (String dir : DIRS) {
                    JsonObject face;
                    NativeImage tex;
                    if (!faces.has(dir) || (tex = ModelRaster.texture(src, textures, face = faces.getAsJsonObject(dir), texCache)) == null) continue;
                    drawn |= ModelRaster.drawFace(out, depthBuf, m, dir, from, to, face, tex);
                }
            }
        }
        finally {
            for (NativeImage t : texCache.values()) {
                if (t == null) continue;
                t.close();
            }
        }
        if (!drawn) {
            out.close();
            return null;
        }
        return ModelRaster.crop(out);
    }

    private static Matrix4f elementRotation(JsonObject el) {
        String axis;
        float angle;
        Matrix4f m = new Matrix4f();
        if (!el.has("rotation") || !el.get("rotation").isJsonObject()) {
            return m;
        }
        JsonObject r = el.getAsJsonObject("rotation");
        float f = angle = r.has("angle") ? r.get("angle").getAsFloat() : 0.0f;
        if (angle == 0.0f) {
            return m;
        }
        float[] o = ModelRaster.vec(r, "origin", 8.0f);
        String string = axis = r.has("axis") ? r.get("axis").getAsString() : "y";
        Vector3f ax = axis.equals("x") ? new Vector3f(1.0f, 0.0f, 0.0f) : (axis.equals("z") ? new Vector3f(0.0f, 0.0f, 1.0f) : new Vector3f(0.0f, 1.0f, 0.0f));
        float rad = (float)Math.toRadians(angle);
        m.translate(o[0], o[1], o[2]);
        if (r.has("rescale") && r.get("rescale").getAsBoolean()) {
            float k = 1.0f / (float)Math.cos(rad);
            m.scale(ax.x == 1.0f ? 1.0f : k, ax.y == 1.0f ? 1.0f : k, ax.z == 1.0f ? 1.0f : k);
        }
        m.rotate(rad, (Vector3fc)ax).translate(-o[0], -o[1], -o[2]);
        return m;
    }

    private static NativeImage texture(Source src, Map<String, String> textures, JsonObject face, Map<String, NativeImage> cache) throws IOException {
        String ref = face.has("texture") ? face.get("texture").getAsString() : null;
        for (int i = 0; ref != null && ref.startsWith("#") && i < 6; ++i) {
            ref = textures.get(ref.substring(1));
        }
        if (ref == null || ref.startsWith("#")) {
            return null;
        }
        String[] id = ModelRaster.split(ref);
        String path = "assets/" + id[0] + "/textures/" + id[1] + ".png";
        if (!cache.containsKey(path)) {
            cache.put(path, src.image(path));
        }
        return cache.get(path);
    }

    private static boolean drawFace(NativeImage out, float[] depthBuf, Matrix4f m, String dir, float[] f, float[] t, JsonObject face, NativeImage tex) {
        float[][] c;
        float x1 = f[0];
        float y1 = f[1];
        float z1 = f[2];
        float x2 = t[0];
        float y2 = t[1];
        float z2 = t[2];
        float[] uv = switch (dir) {
            case "north" -> {
                c = new float[][]{{x2, y2, z1}, {x1, y2, z1}, {x1, y1, z1}, {x2, y1, z1}};
                yield new float[]{16.0f - x2, 16.0f - y2, 16.0f - x1, 16.0f - y1};
            }
            case "south" -> {
                c = new float[][]{{x1, y2, z2}, {x2, y2, z2}, {x2, y1, z2}, {x1, y1, z2}};
                yield new float[]{x1, 16.0f - y2, x2, 16.0f - y1};
            }
            case "east" -> {
                c = new float[][]{{x2, y2, z2}, {x2, y2, z1}, {x2, y1, z1}, {x2, y1, z2}};
                yield new float[]{16.0f - z2, 16.0f - y2, 16.0f - z1, 16.0f - y1};
            }
            case "west" -> {
                c = new float[][]{{x1, y2, z1}, {x1, y2, z2}, {x1, y1, z2}, {x1, y1, z1}};
                yield new float[]{z1, 16.0f - y2, z2, 16.0f - y1};
            }
            case "up" -> {
                c = new float[][]{{x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
                yield new float[]{x1, z1, x2, z2};
            }
            default -> {
                c = new float[][]{{x1, y1, z2}, {x2, y1, z2}, {x2, y1, z1}, {x1, y1, z1}};
                yield new float[]{x1, 16.0f - z2, x2, 16.0f - z1};
            }
        };
        if (face.has("uv") && face.getAsJsonArray("uv").size() == 4) {
            JsonArray a = face.getAsJsonArray("uv");
            uv = new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()};
        }
        float[][] cornerUv = new float[][]{{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
        int rot = face.has("rotation") ? Math.floorMod(face.get("rotation").getAsInt() / 90, 4) : 0;
        float[][] sx = new float[4][];
        for (int i = 0; i < 4; ++i) {
            Vector3f p = m.transformPosition(new Vector3f(c[i][0], c[i][1], c[i][2]));
            float[] q = cornerUv[(i + 4 - rot) % 4];
            sx[i] = new float[]{(8.0f + p.x) * 16.0f, (8.0f - p.y) * 16.0f, p.z, q[0], q[1]};
        }
        float area = (sx[1][0] - sx[0][0]) * (sx[2][1] - sx[0][1]) - (sx[1][1] - sx[0][1]) * (sx[2][0] - sx[0][0]);
        if (area <= 0.0f) {
            return false;
        }
        float shade = switch (dir) {
            case "up" -> 1.0f;
            case "down" -> 0.5f;
            case "north", "south" -> 0.8f;
            default -> 0.6f;
        };
        int texW = tex.getWidth();
        int frameH = tex.getHeight() > texW && tex.getHeight() % texW == 0 ? texW : tex.getHeight();
        boolean a = ModelRaster.triangle(out, depthBuf, sx[0], sx[1], sx[2], tex, texW, frameH, shade);
        boolean b = ModelRaster.triangle(out, depthBuf, sx[0], sx[2], sx[3], tex, texW, frameH, shade);
        return a || b;
    }

    private static boolean triangle(NativeImage out, float[] depthBuf, float[] p0, float[] p1, float[] p2, NativeImage tex, int texW, int frameH, float shade) {
        float det = (p1[1] - p2[1]) * (p0[0] - p2[0]) + (p2[0] - p1[0]) * (p0[1] - p2[1]);
        if (Math.abs(det) < 1.0E-6f) {
            return false;
        }
        int minX = Math.max(0, (int)Math.floor(Math.min(p0[0], Math.min(p1[0], p2[0]))));
        int maxX = Math.min(255, (int)Math.ceil(Math.max(p0[0], Math.max(p1[0], p2[0]))));
        int minY = Math.max(0, (int)Math.floor(Math.min(p0[1], Math.min(p1[1], p2[1]))));
        int maxY = Math.min(255, (int)Math.ceil(Math.max(p0[1], Math.max(p1[1], p2[1]))));
        boolean drawn = false;
        for (int y = minY; y <= maxY; ++y) {
            float py = (float)y + 0.5f;
            for (int x = minX; x <= maxX; ++x) {
                int ty;
                int idx;
                float z;
                float px = (float)x + 0.5f;
                float w0 = ((p1[1] - p2[1]) * (px - p2[0]) + (p2[0] - p1[0]) * (py - p2[1])) / det;
                float w1 = ((p2[1] - p0[1]) * (px - p2[0]) + (p0[0] - p2[0]) * (py - p2[1])) / det;
                float w2 = 1.0f - w0 - w1;
                if (w0 < -1.0E-4f || w1 < -1.0E-4f || w2 < -1.0E-4f || (z = w0 * p0[2] + w1 * p1[2] + w2 * p2[2]) <= depthBuf[idx = y * 256 + x]) continue;
                float u = w0 * p0[3] + w1 * p1[3] + w2 * p2[3];
                float v = w0 * p0[4] + w1 * p1[4] + w2 * p2[4];
                int tx = Math.min(texW - 1, Math.max(0, (int)Math.floor(u / 16.0f * (float)texW)));
                int argb = tex.getPixel(tx, ty = Math.min(frameH - 1, Math.max(0, (int)Math.floor(v / 16.0f * (float)frameH))));
                int alpha = argb >>> 24;
                if (alpha < 26) continue;
                int r = (int)((float)(argb >> 16 & 0xFF) * shade);
                int g = (int)((float)(argb >> 8 & 0xFF) * shade);
                int b = (int)((float)(argb & 0xFF) * shade);
                out.setPixel(x, y, alpha << 24 | r << 16 | g << 8 | b);
                depthBuf[idx] = z;
                drawn = true;
            }
        }
        return drawn;
    }

    private static NativeImage crop(NativeImage img) {
        int minX = 256;
        int minY = 256;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < 256; ++y) {
            for (int x = 0; x < 256; ++x) {
                if (img.getPixel(x, y) >>> 24 == 0) continue;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        int side = Math.max(maxX - minX, maxY - minY) + 1 + 32;
        int ox = (minX + maxX + 1) / 2 - side / 2;
        int oy = (minY + maxY + 1) / 2 - side / 2;
        NativeImage out = new NativeImage(side, side, true);
        for (int y = 0; y < side; ++y) {
            for (int x = 0; x < side; ++x) {
                int sx = ox + x;
                int sy = oy + y;
                out.setPixel(x, y, sx >= 0 && sy >= 0 && sx < 256 && sy < 256 ? img.getPixel(sx, sy) : 0);
            }
        }
        img.close();
        return out;
    }

    private static float[] vec(JsonObject o, String key, float fallback) {
        float[] v = new float[]{fallback, fallback, fallback};
        if (o.has(key) && o.get(key).isJsonArray()) {
            JsonArray a = o.getAsJsonArray(key);
            for (int i = 0; i < 3 && i < a.size(); ++i) {
                v[i] = a.get(i).getAsFloat();
            }
        }
        return v;
    }

    private static float clamp(float v, float limit) {
        return Math.max(-limit, Math.min(limit, v));
    }

    private static String[] split(String ref) {
        String[] stringArray;
        int colon = ref.indexOf(58);
        if (colon < 0) {
            String[] stringArray2 = new String[2];
            stringArray2[0] = "minecraft";
            stringArray = stringArray2;
            stringArray2[1] = ref;
        } else {
            String[] stringArray3 = new String[2];
            stringArray3[0] = ref.substring(0, colon);
            stringArray = stringArray3;
            stringArray3[1] = ref.substring(colon + 1);
        }
        return stringArray;
    }

    static interface Source {
        public String text(String var1) throws IOException;

        public NativeImage image(String var1) throws IOException;
    }
}
