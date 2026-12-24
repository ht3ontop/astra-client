package com.astra.styles;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderPipelines;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

final class SkyGpu {
    private static RenderPipeline solid;
    private static RenderPipeline light;
    private static boolean broken;
    private static Object iris;
    private static Method shaders;

    private SkyGpu() {
    }

    static boolean usable() {
        //#if MC >= 26.1
        //$$ if (true) {
        //$$     return false; // 26.x: the sky effects use the normal (submitted) way
        //$$ }
        //#endif
        if (broken) {
            return false;
        }
        try {
            return iris == null || (Boolean)shaders.invoke(iris, new Object[0]) == false;
        }
        catch (Throwable t) {
            broken = true;
            return false;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean draw(Shape shape, Matrix4f m, boolean glow, float bright) {
        //#if MC >= 26.1
        //$$ return false;
        //#else
        if (shape.quads == 0) {
            return true;
        }
        try {
            GpuBuffer vertices = shape.buffer;
            RenderSystem.AutoStorageIndexBuffer order = RenderSystem.getSequentialBuffer((VertexFormat.Mode)VertexFormat.Mode.QUADS);
            int count = shape.quads * 6;
            GpuBuffer indices = order.getBuffer(count);
            GpuTextureView color = Minecraft.getInstance().getMainRenderTarget().getColorTextureView();
            GpuTextureView depth = Minecraft.getInstance().getMainRenderTarget().getDepthTextureView();
            Matrix4fStack mv = RenderSystem.getModelViewStack();
            mv.pushMatrix();
            try {
                mv.mul((Matrix4fc)m);
                GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform((Matrix4fc)mv, (Vector4fc)new Vector4f(bright, bright, bright, 1.0f), (Vector3fc)new Vector3f(), (Matrix4fc)new Matrix4f());
                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Astra sky effect", color, OptionalInt.empty(), depth, OptionalDouble.empty());){
                    pass.setPipeline(SkyGpu.pipeline(glow));
                    RenderSystem.bindDefaultUniforms((RenderPass)pass);
                    pass.setUniform("DynamicTransforms", transforms);
                    pass.setVertexBuffer(0, vertices);
                    pass.setIndexBuffer(indices, order.type());
                    pass.drawIndexed(0, 0, count, 1);
                }
            }
            finally {
                mv.popMatrix();
            }
            return true;
        }
        catch (Throwable t) {
            broken = true;
            com.astra.AstraClient.LOGGER.warn("Sky effects: the fast way does not work here, using the normal one: {}", (Object)t.toString());
            return false;
        }
        //#endif
    }

    private static RenderPipeline pipeline(boolean glow) {
        RenderPipeline p;
        RenderPipeline renderPipeline = p = glow ? light : solid;
        if (p == null) {
            p = RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET}).withLocation(Identifier.fromNamespaceAndPath((String)"astra", (String)(glow ? "pipeline/sky_glow" : "pipeline/sky_solid"))).withVertexShader("core/rendertype_lightning").withFragmentShader("core/rendertype_lightning").withBlend(glow ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT).withCull(false).withDepthWrite(false).withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).build();
            if (glow) {
                light = p;
            } else {
                solid = p;
            }
        }
        return p;
    }

    static {
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
                shaders = api.getMethod("isShaderPackInUse", new Class[0]);
            }
            catch (Throwable t) {
                broken = true;
            }
        }
    }

    static final class Shape {
        private GpuBuffer buffer;
        private int quads;

        Shape() {
        }

        void upload(float[] pos, int[] col, int n) {
            if (this.buffer != null) {
                this.buffer.close();
                this.buffer = null;
            }
            this.quads = n;
            if (n == 0) {
                return;
            }
            ByteBuffer data = ByteBuffer.allocateDirect(n * 4 * 16).order(ByteOrder.nativeOrder());
            for (int i = 0; i < n * 4; ++i) {
                int c = col[i];
                data.putFloat(pos[i * 3]).putFloat(pos[i * 3 + 1]).putFloat(pos[i * 3 + 2]).putInt(c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16);
            }
            data.flip();
            this.buffer = RenderSystem.getDevice().createBuffer(() -> "Astra sky effect", 32, data);
        }
    }
}
