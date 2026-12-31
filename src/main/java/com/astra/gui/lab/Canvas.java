package com.astra.gui.lab;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
//#if MC < 26.2
import com.mojang.blaze3d.vertex.VertexFormatElement;
//#endif
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * Draws in real screen pixels, independent of the GUI scale. Everything is collected in drawing order
 * and handed to the game as one mesh per clip area, so the whole menu costs only a few draw calls.
 */
public final class Canvas {
   /** The menu kit's shader is built (26.3 builds it only with the game's first resource load). */
   public static boolean compiled() {
      //#if MC >= 26.3
      //$$ try {
      //$$    return com.mojang.blaze3d.systems.RenderSystem.getCompiledPipelineNullable(PIPELINE) != null;
      //$$ } catch (Throwable e) {
      //$$    return false;
      //$$ }
      //#else
      return true;
      //#endif
   }

    //#if MC >= 26.2
    //$$ private static final VertexFormat FORMAT = VertexFormat.builder(0)
    //$$     .addAttribute("Position", com.mojang.blaze3d.GpuFormat.RGB32_FLOAT)
    //$$     .addAttribute("Color", com.mojang.blaze3d.GpuFormat.RGBA8_UNORM)
    //$$     .addAttribute("UV0", com.mojang.blaze3d.GpuFormat.RG32_FLOAT)
    //$$     .addAttribute("UV1", com.mojang.blaze3d.GpuFormat.RG16_SINT)
    //$$     .addAttribute("UV2", com.mojang.blaze3d.GpuFormat.RG16_SINT)
    //$$     .addAttribute("LineWidth", com.mojang.blaze3d.GpuFormat.R32_FLOAT)
    //$$     .build();
    //#else
    private static final VertexFormat FORMAT = VertexFormat.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV1", VertexFormatElement.UV1)
        .add("UV2", VertexFormatElement.UV2)
        .add("LineWidth", VertexFormatElement.LINE_WIDTH)
        .build();
    //#endif

    private static final Identifier SHADER = Identifier.fromNamespaceAndPath("astra", "core/lab_ui");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("astra", "pipeline/lab_ui"))
        .withVertexShader(SHADER)
        .withFragmentShader(SHADER)
        .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
        .withUniform("Projection", UniformType.UNIFORM_BUFFER)
        .withSampler("Sampler0")
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false)
        .withCull(false)
        .withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
        .build();

    private static final float GLYPH = -1, SHADOW = -2, SHADOW_OUTSIDE = -3;
    private static final int STRIDE = 13;

    private final GuiGraphics graphics;
    private final Atlas atlas;
    private final Matrix3x2f pose;
    private final int guiScale;
    private float[] data = new float[STRIDE * 256];
    private int[] colors = new int[2 * 256];
    private int count;
    private ScreenRectangle clip;
    float alpha = 1;

    Canvas(GuiGraphics graphics, Atlas atlas, int guiScale, float zoom, float cx, float cy) {
        this.graphics = graphics;
        this.atlas = atlas;
        this.guiScale = guiScale;
        this.pose = new Matrix3x2f(graphics.pose()).scale(1f / guiScale).translate(cx, cy).scale(zoom).translate(-cx, -cy);
    }

    // ---- shapes ----

    void rect(float x, float y, float w, float h, float r, int color) {
        rect(x, y, w, h, r, color, color);
    }

    void rect(float x, float y, float w, float h, float r, int top, int bottom) {
        box(x, y, w, h, r, 0, 0, 1, top, bottom);
    }

    void border(float x, float y, float w, float h, float r, float width, int top, int bottom) {
        box(x, y, w, h, r, 0, width, 1, top, bottom);
    }

    void shadow(float x, float y, float w, float h, float r, float blur, int color, boolean outsideOnly) {
        box(x, y, w, h, r, blur, outsideOnly ? SHADOW_OUTSIDE : SHADOW, blur, color, color);
    }

    private void box(float x, float y, float w, float h, float r, float soft, float mode, float grow, int top, int bottom) {
        float hw = w / 2, hh = h / 2;
        quad(x - grow, y - grow, x + w + grow, y + h + grow, -hw - grow, -hh - grow, hw + grow, hh + grow, hw, hh, r, soft, mode, top, bottom);
    }

    // ---- icons and text ----

    void icon(Icon icon, float cx, float cy, int px, float stroke, int color) {
        Atlas.Sprite s = atlas.icon(icon, px, stroke);
        if (s != null) sprite(s, Math.round(cx - px / 2f), Math.round(cy - px / 2f), color);
    }

    /** The Astra logo, its three parts in three shades of color. */
    void logo(float cx, float cy, int px, int color) {
        Atlas.Sprite[] parts = atlas.logo(px);
        float[] dark = {0f, 0.14f, 0.30f};
        for (int i = 0; i < 3; i++) {
            if (parts[i] == null) continue;
            int c = Colors.mix(color, color & 0xFF000000, dark[i]);
            sprite(parts[i], Math.round(cx - px / 2f), Math.round(cy - px / 2f), c);
        }
    }

    /** Draws text with its capital letters centered on cy. Returns the x position after the text. */
    float text(Atlas.Face face, int px, String text, float x, float cy, int color) {
        int baseline = Math.round(cy + face.capHeight(px) / 2);
        for (int i = 0; i < text.length(); i++) {
            float snapped = Math.round(x * Atlas.SUBPIXELS) / (float) Atlas.SUBPIXELS;
            int whole = (int) Math.floor(snapped);
            char c = text.charAt(i);
            Atlas.Sprite s = atlas.glyph(face, px, c, (int) ((snapped - whole) * Atlas.SUBPIXELS));
            if (s != null) sprite(s, whole + s.offX(), baseline + s.offY(), color);
            x += face.advance(px, c, i + 1 < text.length() ? text.charAt(i + 1) : 0);
        }
        return x;
    }

    static float width(Atlas.Face face, int px, String text) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) w += face.advance(px, text.charAt(i), i + 1 < text.length() ? text.charAt(i + 1) : 0);
        return w;
    }

    private void sprite(Atlas.Sprite s, float x, float y, int color) {
        quad(x, y, x + s.w(), y + s.h(), s.u0(), s.v0(), s.u1(), s.v1(), 0, 0, 0, 0, GLYPH, color, color);
    }

    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                      float hw, float hh, float r, float soft, float mode, int top, int bottom) {
        if (((top | bottom) >>> 24) == 0) return;
        if ((count + 1) * STRIDE > data.length) {
            data = Arrays.copyOf(data, data.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        int o = count * STRIDE;
        float[] d = data;
        d[o] = x0; d[o + 1] = y0; d[o + 2] = x1; d[o + 3] = y1;
        d[o + 4] = u0; d[o + 5] = v0; d[o + 6] = u1; d[o + 7] = v1;
        d[o + 8] = hw; d[o + 9] = hh; d[o + 10] = r; d[o + 11] = soft; d[o + 12] = mode;
        colors[count * 2] = Colors.fade(top, alpha);
        colors[count * 2 + 1] = Colors.fade(bottom, alpha);
        count++;
    }

    // ---- clipping and submitting ----

    void clip(float x, float y, float w, float h) {
        flush();
        int x0 = (int) Math.floor(x / guiScale), y0 = (int) Math.ceil(y / guiScale);
        int x1 = (int) Math.ceil((x + w) / guiScale), y1 = (int) Math.floor((y + h) / guiScale);
        clip = new ScreenRectangle(x0, y0, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
    }

    /** Clips to an area already in GUI units (e.g. the scissor that is active around this drawing). */
    void clipGui(ScreenRectangle area) {
        flush();
        clip = area;
    }

    void unclip() {
        flush();
        clip = null;
    }

    void flush() {
        if (count == 0) return;
        //#if MC >= 26.3
        //$$ // Not built yet (before the first resource load, or during a reload): drawing it would ask the game for a
        //$$ // pipeline that doesn't exist and crash. Drop this batch instead.
        //$$ if (!compiled()) {
        //$$     count = 0;
        //$$     return;
        //$$ }
        //#endif
        atlas.uploadIfDirty();
        TextureSetup texture = TextureSetup.singleTexture(
            atlas.texture().getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        ScreenRectangle bounds = clip != null ? clip : new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight());
        graphics.guiRenderState.submitGuiElement(new Mesh(pose, data, colors, count, texture, clip, bounds));
        data = new float[STRIDE * 256];
        colors = new int[2 * 256];
        count = 0;
    }

    private record Mesh(Matrix3x2f pose, float[] data, int[] colors, int count, TextureSetup textureSetup,
                        ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return PIPELINE;
        }

        @Override
        public void buildVertices(VertexConsumer out) {
            for (int i = 0; i < count; i++) {
                int o = i * STRIDE;
                vertex(out, o, data[o], data[o + 1], data[o + 4], data[o + 5], colors[i * 2]);
                vertex(out, o, data[o], data[o + 3], data[o + 4], data[o + 7], colors[i * 2 + 1]);
                vertex(out, o, data[o + 2], data[o + 3], data[o + 6], data[o + 7], colors[i * 2 + 1]);
                vertex(out, o, data[o + 2], data[o + 1], data[o + 6], data[o + 5], colors[i * 2]);
            }
        }

        private void vertex(VertexConsumer out, int o, float x, float y, float u, float v, int color) {
            out.addVertexWith2DPose(pose, x, y).setColor(color).setUv(u, v)
                .setUv1(Math.round(data[o + 8] * 8), Math.round(data[o + 9] * 8))
                .setUv2(Math.round(data[o + 10] * 16), Math.round(data[o + 11] * 16))
                .setLineWidth(data[o + 12]);
        }
    }
}
