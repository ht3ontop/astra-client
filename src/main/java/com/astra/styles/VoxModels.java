package com.astra.styles;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class VoxModels {
    private static final Map<String, Model> LOADED = new HashMap<String, Model>();
    private static final int RAYS = 14;
    private static final float[] RING = new float[]{0.0f, 0.3f, 0.62f, 1.0f};
    private static final float[] POWER = new float[]{1.0f, 0.5f, 0.15f, 0.0f};

    private VoxModels() {
    }

    public static Model get(String name) {
        if (LOADED.containsKey(name)) {
            return LOADED.get(name);
        }
        Model model = null;
        try (InputStream raw = VoxModels.class.getResourceAsStream("/assets/astra/styles/models/" + name + ".bvm");){
            if (raw != null) {
                model = VoxModels.read(name, new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw))));
            }
        }
        catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("[Cosmetics] model {} could not be loaded: {}", (Object)name, (Object)e.toString());
        }
        LOADED.put(name, model);
        return model;
    }

    private static Model read(String name, DataInputStream in) throws IOException {
        float size = in.readInt();
        byte[] png = new byte[in.readInt()];
        in.readFully(png);
        HashMap<String, Part> parts = new HashMap<String, Part>();
        int partCount = in.readInt();
        for (int p = 0; p < partCount; ++p) {
            String part = in.readUTF();
            ArrayList solid = new ArrayList();
            ArrayList<float[]> glow = new ArrayList<float[]>();
            int quads = in.readInt();
            for (int i = 0; i < quads; ++i) {
                boolean glows = in.readByte() != 0;
                float[] q = new float[19];
                for (int k = 0; k < 15; ++k) {
                    q[k] = in.readFloat();
                }
                q[15] = ((float)in.readShort() + 0.02f) / size;
                q[16] = ((float)in.readShort() + 0.02f) / size;
                q[17] = ((float)in.readShort() - 0.02f) / size;
                q[18] = ((float)in.readShort() - 0.02f) / size;
                (glows ? glow : solid).add(q);
            }
            float[][] spots = new float[in.readInt()][];
            for (int i = 0; i < spots.length; ++i) {
                float x = in.readFloat();
                float y = in.readFloat();
                float z = in.readFloat();
                float s = in.readFloat();
                int rgb = in.readInt();
                spots[i] = new float[]{x, y, z, s, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, in.readFloat()};
            }
            parts.put(part, new Part((float[][])solid.toArray(new float[0][]), (float[][])glow.toArray(new float[0][]), spots));
        }
        NativeImage image = NativeImage.read((byte[])png);
        Identifier id = Identifier.fromNamespaceAndPath((String)"astra", (String)("cosmetics/model_" + name));
        Minecraft.getInstance().getTextureManager().register(id, (AbstractTexture)new DynamicTexture(() -> ((Identifier)id).toString(), image));
        return new Model(id, parts);
    }

    public static void quads(PoseStack.Pose e, VertexConsumer vc, float[][] quads, float scale, int color, int light) {
        org.joml.Matrix4f m = e.pose();
        org.joml.Vector3f n = com.astra.FastVerts.nrm();
        for (float[] q : quads) {
            // the normal once per quad and no new vectors per vertex (same maths as addVertex(e, ...) / setNormal(e, ...))
            com.astra.FastVerts.normal(e, q[12], q[13], q[14], n);
            float nx = n.x, ny = n.y, nz = n.z;
            for (int i = 0; i < 4; ++i) {
                com.astra.FastVerts.vertex(vc, m, q[i * 3] * scale, q[i * 3 + 1] * scale, q[i * 3 + 2] * scale, color, i == 0 || i == 3 ? q[15] : q[17], i < 2 ? q[16] : q[18], OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
            }
        }
    }

    public static void glow(PoseStack.Pose e, VertexConsumer vc, float[][] quads, float scale, int color) {
        for (float[] q : quads) {
            for (int i = 0; i < 4; ++i) {
                com.astra.FastVerts.vertex(vc, e.pose(), q[i * 3] * scale, q[i * 3 + 1] * scale, q[i * 3 + 2] * scale, color, i == 0 || i == 3 ? q[15] : q[17], i < 2 ? q[16] : q[18], OverlayTexture.NO_OVERLAY, 0xF000F0, 0.0f, 1.0f, 0.0f);
            }
        }
    }

    public static void spot(PoseStack.Pose e, VertexConsumer vc, float half, int color) {
        int rgb = color & 0xFFFFFF;
        int alpha = color >>> 24;
        for (int r = 0; r < 3; ++r) {
            float in = RING[r] * half;
            float out = RING[r + 1] * half;
            int inner = (int)((float)alpha * POWER[r]) << 24 | rgb;
            int outer = (int)((float)alpha * POWER[r + 1]) << 24 | rgb;
            for (int i = 0; i < 14; ++i) {
                double a0 = Math.PI * 2 * (double)i / 14.0;
                double a1 = Math.PI * 2 * (double)(i + 1) / 14.0;
                float c0 = (float)Math.cos(a0);
                float s0 = (float)Math.sin(a0);
                float c1 = (float)Math.cos(a1);
                float s1 = (float)Math.sin(a1);
                com.astra.FastVerts.pos(vc, e.pose(), c0 * in, s0 * in, 0.0f).setColor(inner);
                com.astra.FastVerts.pos(vc, e.pose(), c0 * out, s0 * out, 0.0f).setColor(outer);
                com.astra.FastVerts.pos(vc, e.pose(), c1 * out, s1 * out, 0.0f).setColor(outer);
                com.astra.FastVerts.pos(vc, e.pose(), c0 * in, s0 * in, 0.0f).setColor(inner);
                com.astra.FastVerts.pos(vc, e.pose(), c1 * out, s1 * out, 0.0f).setColor(outer);
                com.astra.FastVerts.pos(vc, e.pose(), c1 * in, s1 * in, 0.0f).setColor(inner);
            }
        }
    }

    public static int spotColor(float[] spot, float strength) {
        return Math.round(Math.min(1.0f, spot[7] * strength) * 255.0f) << 24 | (int)spot[4] << 16 | (int)spot[5] << 8 | (int)spot[6];
    }

    public record Model(Identifier texture, Map<String, Part> parts) {
        public Part part(String name) {
            return this.parts.get(name);
        }
    }

    public record Part(float[][] solid, float[][] glow, float[][] spots) {
    }
}
