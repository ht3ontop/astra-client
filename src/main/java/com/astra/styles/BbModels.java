package com.astra.styles;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BbModels {
    private static final float PX = 0.0625f;
    private static final Map<String, Model> LOADED = new HashMap<String, Model>();

    private BbModels() {
    }

    public static boolean has(String key) {
        return BbModels.model(key) != null;
    }

    public static void draw(PoseStack matrices, SubmitNodeCollector queue, int light, String key) {
        Model m = BbModels.model(key);
        if (m == null) {
            return;
        }
        for (int t = 0; t < m.textures().size(); ++t) {
            int tex = t;
            queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)m.textures().get(t)), (entry, vc) -> {
                for (Quad q : m.quads()) {
                    if (q.texture() != tex) continue;
                    for (int i = 0; i < 4; ++i) {
                        vc.addVertex(entry, q.pos()[i * 3] * 0.0625f, q.pos()[i * 3 + 1] * 0.0625f, q.pos()[i * 3 + 2] * 0.0625f).setColor(-1).setUv(q.uv()[i * 2], q.uv()[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(entry, q.nx(), q.ny(), q.nz());
                    }
                }
            });
        }
    }

    private static Model model(String key) {
        if (LOADED.containsKey(key)) {
            return LOADED.get(key);
        }
        Model m = null;
        try (InputStream in = BbModels.class.getResourceAsStream("/assets/astra/styles/heads/" + key + ".bbmodel");){
            if (in != null) {
                m = BbModels.load(key, JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            }
        }
        catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("[Cosmetics] hat {} could not be loaded: {}", (Object)key, (Object)e.toString());
        }
        LOADED.put(key, m);
        return m;
    }

    private static Model load(String key, JsonObject o) throws Exception {
        JsonArray texArr = o.getAsJsonArray("textures");
        ArrayList<Identifier> textures = new ArrayList<Identifier>();
        ArrayList<float[]> uvSize = new ArrayList<float[]>();
        JsonObject meta = o.has("meta") ? o.getAsJsonObject("meta") : null;
        JsonObject res = o.has("resolution") ? o.getAsJsonObject("resolution") : null;
        boolean javaBlock = meta != null && meta.has("model_format") && "java_block".equals(meta.get("model_format").getAsString());
        for (int i = 0; i < texArr.size(); ++i) {
            JsonObject t = texArr.get(i).getAsJsonObject();
            String src = t.get("source").getAsString();
            byte[] png = Base64.getDecoder().decode(src.substring(src.indexOf(44) + 1));
            NativeImage image = NativeImage.read((byte[])png);
            Identifier id = Identifier.fromNamespaceAndPath((String)"astra", (String)("cosmetics/hat_" + key + "_" + i));
            Minecraft.getInstance().getTextureManager().register(id, (AbstractTexture)new DynamicTexture(() -> "hat " + key, image));
            textures.add(id);
            float uw = javaBlock && res != null ? res.get("width").getAsFloat() : (t.has("uv_width") ? t.get("uv_width").getAsFloat() : (float)image.getWidth());
            float uh = javaBlock && res != null ? res.get("height").getAsFloat() : (t.has("uv_height") ? t.get("uv_height").getAsFloat() : (float)image.getHeight());
            uvSize.add(new float[]{uw, uh});
        }
        ArrayList<Quad> quads = new ArrayList<Quad>();
        for (JsonElement el : o.getAsJsonArray("elements")) {
            float[] fArray;
            float[] fArray2;
            JsonObject e = el.getAsJsonObject();
            if (e.has("visibility") && !e.get("visibility").getAsBoolean()) continue;
            float[] from = BbModels.vec(e.getAsJsonArray("from"));
            float[] to = BbModels.vec(e.getAsJsonArray("to"));
            if (e.has("origin")) {
                fArray2 = BbModels.vec(e.getAsJsonArray("origin"));
            } else {
                float[] fArray3 = new float[3];
                fArray3[0] = 8.0f;
                fArray3[1] = 8.0f;
                fArray2 = fArray3;
                fArray3[2] = 8.0f;
            }
            float[] origin = fArray2;
            if (e.has("rotation")) {
                fArray = BbModels.vec(e.getAsJsonArray("rotation"));
            } else {
                float[] fArray4 = new float[3];
                fArray4[0] = 0.0f;
                fArray4[1] = 0.0f;
                fArray = fArray4;
                fArray4[2] = 0.0f;
            }
            float[] rot = fArray;
            Matrix4f turn = new Matrix4f().translate(origin[0], origin[1], origin[2]).rotateZ((float)Math.toRadians(rot[2])).rotateY((float)Math.toRadians(rot[1])).rotateX((float)Math.toRadians(rot[0])).translate(-origin[0], -origin[1], -origin[2]);
            JsonObject faces = e.getAsJsonObject("faces");
            for (String side : new String[]{"north", "south", "west", "east", "up", "down"}) {
                float[] corners;
                int tex;
                JsonObject f;
                if (faces == null || !faces.has(side) || faces.get(side).isJsonNull() || !(f = faces.getAsJsonObject(side)).has("texture") || f.get("texture").isJsonNull() || (tex = f.get("texture").getAsInt()) < 0 || tex >= textures.size() || (corners = BbModels.corners(side, from, to)) == null) continue;
                float[] uvBox = BbModels.vec(f.getAsJsonArray("uv"));
                float[] size = (float[])uvSize.get(tex);
                float u1 = uvBox[0] / size[0];
                float v1 = uvBox[1] / size[1];
                float u2 = uvBox[2] / size[0];
                float v2 = uvBox[3] / size[1];
                float[] cornerUv = new float[]{u1, v1, u2, v1, u2, v2, u1, v2};
                int steps = f.has("rotation") ? Math.floorMod(f.get("rotation").getAsInt() / 90, 4) : 0;
                float[] uv = new float[8];
                float[] pos = new float[12];
                for (int i = 0; i < 4; ++i) {
                    int from4 = Math.floorMod(i - steps, 4);
                    uv[i * 2] = cornerUv[from4 * 2];
                    uv[i * 2 + 1] = cornerUv[from4 * 2 + 1];
                    Vector3f p = turn.transformPosition(new Vector3f(corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2]));
                    pos[i * 3] = p.x - 8.0f;
                    pos[i * 3 + 1] = -8.0f - p.y;
                    pos[i * 3 + 2] = p.z - 8.0f;
                }
                Vector3f n = turn.transformDirection(BbModels.normal(side));
                quads.add(new Quad(tex, pos, uv, n.x, -n.y, n.z));
            }
        }
        com.astra.AstraClient.LOGGER.info("[Cosmetics] hat {}: {} faces, {} textures", key, quads.size(), textures.size());
        return new Model(textures, quads);
    }

    private static float[] corners(String side, float[] a, float[] b) {
        float[] fArray;
        float x1 = a[0];
        float y1 = a[1];
        float z1 = a[2];
        float x2 = b[0];
        float y2 = b[1];
        float z2 = b[2];
        switch (side) {
            case "north": {
                float[] fArray2 = new float[12];
                fArray2[0] = x2;
                fArray2[1] = y2;
                fArray2[2] = z1;
                fArray2[3] = x1;
                fArray2[4] = y2;
                fArray2[5] = z1;
                fArray2[6] = x1;
                fArray2[7] = y1;
                fArray2[8] = z1;
                fArray2[9] = x2;
                fArray2[10] = y1;
                fArray = fArray2;
                fArray2[11] = z1;
                break;
            }
            case "south": {
                float[] fArray3 = new float[12];
                fArray3[0] = x1;
                fArray3[1] = y2;
                fArray3[2] = z2;
                fArray3[3] = x2;
                fArray3[4] = y2;
                fArray3[5] = z2;
                fArray3[6] = x2;
                fArray3[7] = y1;
                fArray3[8] = z2;
                fArray3[9] = x1;
                fArray3[10] = y1;
                fArray = fArray3;
                fArray3[11] = z2;
                break;
            }
            case "west": {
                float[] fArray4 = new float[12];
                fArray4[0] = x1;
                fArray4[1] = y2;
                fArray4[2] = z1;
                fArray4[3] = x1;
                fArray4[4] = y2;
                fArray4[5] = z2;
                fArray4[6] = x1;
                fArray4[7] = y1;
                fArray4[8] = z2;
                fArray4[9] = x1;
                fArray4[10] = y1;
                fArray = fArray4;
                fArray4[11] = z1;
                break;
            }
            case "east": {
                float[] fArray5 = new float[12];
                fArray5[0] = x2;
                fArray5[1] = y2;
                fArray5[2] = z2;
                fArray5[3] = x2;
                fArray5[4] = y2;
                fArray5[5] = z1;
                fArray5[6] = x2;
                fArray5[7] = y1;
                fArray5[8] = z1;
                fArray5[9] = x2;
                fArray5[10] = y1;
                fArray = fArray5;
                fArray5[11] = z2;
                break;
            }
            case "up": {
                float[] fArray6 = new float[12];
                fArray6[0] = x1;
                fArray6[1] = y2;
                fArray6[2] = z1;
                fArray6[3] = x2;
                fArray6[4] = y2;
                fArray6[5] = z1;
                fArray6[6] = x2;
                fArray6[7] = y2;
                fArray6[8] = z2;
                fArray6[9] = x1;
                fArray6[10] = y2;
                fArray = fArray6;
                fArray6[11] = z2;
                break;
            }
            case "down": {
                float[] fArray7 = new float[12];
                fArray7[0] = x1;
                fArray7[1] = y1;
                fArray7[2] = z2;
                fArray7[3] = x2;
                fArray7[4] = y1;
                fArray7[5] = z2;
                fArray7[6] = x2;
                fArray7[7] = y1;
                fArray7[8] = z1;
                fArray7[9] = x1;
                fArray7[10] = y1;
                fArray = fArray7;
                fArray7[11] = z1;
                break;
            }
            default: {
                fArray = null;
            }
        }
        return fArray;
    }

    private static Vector3f normal(String side) {
        return switch (side) {
            case "north" -> new Vector3f(0.0f, 0.0f, -1.0f);
            case "south" -> new Vector3f(0.0f, 0.0f, 1.0f);
            case "west" -> new Vector3f(-1.0f, 0.0f, 0.0f);
            case "east" -> new Vector3f(1.0f, 0.0f, 0.0f);
            case "up" -> new Vector3f(0.0f, 1.0f, 0.0f);
            default -> new Vector3f(0.0f, -1.0f, 0.0f);
        };
    }

    private static float[] vec(JsonArray a) {
        float[] v = new float[a.size()];
        for (int i = 0; i < v.length; ++i) {
            v[i] = a.get(i).getAsFloat();
        }
        return v;
    }

    private record Model(List<Identifier> textures, List<Quad> quads) {
    }

    private record Quad(int texture, float[] pos, float[] uv, float nx, float ny, float nz) {
    }
}
