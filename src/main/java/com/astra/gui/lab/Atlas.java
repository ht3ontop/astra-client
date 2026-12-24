package com.astra.gui.lab;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** One texture holding every glyph and icon at the exact pixel size it is drawn at. */
public final class Atlas implements AutoCloseable {
    record Sprite(float u0, float v0, float u1, float v1, int offX, int offY, int w, int h) {}

    private record GlyphKey(Face face, int px, int codepoint, int sub) {}

    private record IconKey(Icon icon, int px, int stroke) {}

    static final int SUBPIXELS = 4;

    private final int size;
    private final DynamicTexture texture;
    private final Map<GlyphKey, Sprite> glyphs = new HashMap<>();
    private final Map<IconKey, Sprite> icons = new HashMap<>();
    private int penX = 1, penY = 1, rowH;
    private boolean dirty, full;

    Atlas(int size) {
        this.size = size;
        this.texture = new DynamicTexture(() -> "Astra menu atlas", size, size, true);
        this.dirty = true;
    }

    DynamicTexture texture() {
        return texture;
    }

    boolean isFull() {
        return full;
    }

    void uploadIfDirty() {
        if (dirty) texture.upload();
        dirty = false;
    }

    /** Glyphs by (face, px, codepoint, subpixel) packed in a long: a lookup per drawn letter allocates nothing. */
    private final LongMap<Sprite> glyphsFast = new LongMap<>();
    private static final Sprite NONE = new Sprite(0, 0, 0, 0, 0, 0, 0, 0);

    Sprite glyph(Face face, int px, int codepoint, int sub) {
        long key = (long) face.id << 48 | (long) (px & 0xFFFF) << 32 | (long) (codepoint & 0x1FFFFF) << 8 | (sub & 0xFF);
        Sprite s = glyphsFast.get(key);
        if (s == null) {
            s = glyphs.computeIfAbsent(new GlyphKey(face, px, codepoint, sub), k -> bakeGlyph(k));
            // a full atlas gives null: not remembered, so a bigger atlas can try again
            if (s == null && full) return null;
            glyphsFast.put(key, s == null ? NONE : s);
        }
        return s == NONE ? null : s;
    }

    private final Map<Integer, Sprite[]> logos = new HashMap<>();
    private static int[] logoSrc;
    private static int logoN;

    /** The Astra logo at px x px: three masks (left blade, diamond, right blade) to tint in three shades. */
    Sprite[] logo(int px) {
        return logos.computeIfAbsent(px, this::bakeLogo);
    }

    private Sprite[] bakeLogo(int px) {
        if (logoSrc == null) {
            try (InputStream in = Atlas.class.getResourceAsStream("/assets/astra/textures/ui/logo_white.png");
                 NativeImage img = NativeImage.read(in)) {
                logoN = img.getWidth();
                logoSrc = new int[logoN * logoN];
                for (int y = 0; y < logoN; y++) {
                    for (int x = 0; x < logoN; x++) logoSrc[y * logoN + x] = img.getPixel(x, y);
                }
            } catch (IOException | RuntimeException e) {
                logoSrc = new int[0];
                logoN = 0;
            }
        }
        Sprite[] out = new Sprite[3];
        if (logoN == 0) return out;
        int[] shades = {0xFF, 0xDB, 0xB2};
        float f = (float) logoN / px;
        for (int s = 0; s < 3; s++) {
            byte[] a = new byte[px * px];
            for (int y = 0; y < px; y++) {
                for (int x = 0; x < px; x++) {
                    int sx0 = (int) (x * f), sx1 = Math.max(sx0 + 1, (int) ((x + 1) * f));
                    int sy0 = (int) (y * f), sy1 = Math.max(sy0 + 1, (int) ((y + 1) * f));
                    long sum = 0;
                    int n = 0;
                    for (int yy = sy0; yy < sy1 && yy < logoN; yy++) {
                        for (int xx = sx0; xx < sx1 && xx < logoN; xx++) {
                            int p = logoSrc[yy * logoN + xx], al = p >>> 24 & 0xFF, grey = p >> 8 & 0xFF;
                            n++;
                            if (al > 0 && Math.abs(grey - shades[s]) < 20) sum += al;
                        }
                    }
                    a[y * px + x] = (byte) (n == 0 ? 0 : sum / n);
                }
            }
            out[s] = store(a, px, px, 0, 0);
        }
        return out;
    }

    Sprite icon(Icon icon, int px, float stroke) {
        return icons.computeIfAbsent(new IconKey(icon, px, Math.round(stroke * 100)),
            k -> store(icon.rasterize(px, stroke), px, px, 0, 0));
    }

    private Sprite bakeGlyph(GlyphKey k) {
        float scale = k.face.scale(k.px), shift = k.sub / (float) SUBPIXELS;
        int glyph = k.face.glyph(k.codepoint);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x0 = stack.mallocInt(1), y0 = stack.mallocInt(1), x1 = stack.mallocInt(1), y1 = stack.mallocInt(1);
            STBTruetype.stbtt_GetGlyphBitmapBoxSubpixel(k.face.info, glyph, scale, scale, shift, 0, x0, y0, x1, y1);
            int w = x1.get(0) - x0.get(0), h = y1.get(0) - y0.get(0);
            if (w <= 0 || h <= 0) return null;
            ByteBuffer out = MemoryUtil.memCalloc(w * h);
            try {
                STBTruetype.stbtt_MakeGlyphBitmapSubpixel(k.face.info, out, w, h, w, scale, scale, shift, 0, glyph);
                byte[] alpha = new byte[w * h];
                out.get(0, alpha);
                return store(alpha, w, h, x0.get(0), y0.get(0));
            } finally {
                MemoryUtil.memFree(out);
            }
        }
    }

    private Sprite store(byte[] alpha, int w, int h, int offX, int offY) {
        if (penX + w + 1 > size) {
            penX = 1;
            penY += rowH + 1;
            rowH = 0;
        }
        if (penY + h + 1 > size) {
            full = true;
            return null;
        }
        NativeImage image = texture.getPixels();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) image.setPixel(penX + x, penY + y, (alpha[y * w + x] & 0xFF) << 24 | 0xFFFFFF);
        }
        float s = size;
        Sprite sprite = new Sprite(penX / s, penY / s, (penX + w) / s, (penY + h) / s, offX, offY, w, h);
        penX += w + 1;
        rowH = Math.max(rowH, h);
        dirty = true;
        return sprite;
    }

    @Override
    public void close() {
        texture.close();
    }

    /** A font file. Loaded once and kept for the whole game session. */
    static final class Face {
        private static final Map<String, Face> LOADED = new HashMap<>();

        private static int nextId;
        final int id = nextId++;
        final STBTTFontinfo info = STBTTFontinfo.create();
        private final ByteBuffer data; // STB reads from this buffer, so it has to stay reachable
        private final Map<Integer, Integer> glyphIds = new HashMap<>();
        /** Advance + kerning in font units per (codepoint, next): STB's kerning lookup was the menu's top cost. */
        private final LongMap<int[]> advances = new LongMap<>();
        private final float[] scales = new float[256];
        private int capUnits = Integer.MIN_VALUE;

        static Face load(String name) {
            return LOADED.computeIfAbsent(name, Face::new);
        }

        private Face(String name) {
            String path = "/assets/astra/fonts/" + name + ".ttf";
            try (InputStream in = Face.class.getResourceAsStream(path)) {
                if (in == null) throw new IllegalStateException("Missing font " + path);
                byte[] bytes = in.readAllBytes();
                data = MemoryUtil.memAlloc(bytes.length);
                data.put(0, bytes);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            if (!STBTruetype.stbtt_InitFont(info, data)) throw new IllegalStateException("Broken font " + path);
        }

        float scale(int px) {
            if (px <= 0 || px >= scales.length) return STBTruetype.stbtt_ScaleForMappingEmToPixels(info, px);
            float f = scales[px];
            if (f == 0f) scales[px] = f = STBTruetype.stbtt_ScaleForMappingEmToPixels(info, px);
            return f;
        }

        int glyph(int codepoint) {
            return glyphIds.computeIfAbsent(codepoint, c -> STBTruetype.stbtt_FindGlyphIndex(info, c));
        }

        float advance(int px, int codepoint, int next) {
            long key = (long) codepoint << 32 | (next & 0xFFFFFFFFL);
            int[] units = advances.get(key);
            if (units == null) {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer adv = stack.mallocInt(1), lsb = stack.mallocInt(1);
                    STBTruetype.stbtt_GetGlyphHMetrics(info, glyph(codepoint), adv, lsb);
                    int u = adv.get(0);
                    if (next != 0) u += STBTruetype.stbtt_GetGlyphKernAdvance(info, glyph(codepoint), glyph(next));
                    units = new int[]{u};
                }
                advances.put(key, units);
            }
            return units[0] * scale(px);
        }

        float capHeight(int px) {
            if (capUnits == Integer.MIN_VALUE) {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer x0 = stack.mallocInt(1), y0 = stack.mallocInt(1), x1 = stack.mallocInt(1), y1 = stack.mallocInt(1);
                    STBTruetype.stbtt_GetGlyphBox(info, glyph('H'), x0, y0, x1, y1);
                    capUnits = y1.get(0);
                }
            }
            return capUnits * scale(px);
        }
    }

    /** A small open-addressing long -> object map (no boxing on lookups). Render thread only. */
    static final class LongMap<V> {
        private long[] keys = new long[256];
        private Object[] vals = new Object[256];
        private int size;

        LongMap() {
            java.util.Arrays.fill(keys, -1L);
        }

        private static int slot(long k, int mask) {
            long h = k * 0x9E3779B97F4A7C15L;
            return (int) (h ^ h >>> 32) & mask;
        }

        @SuppressWarnings("unchecked")
        V get(long k) {
            int mask = keys.length - 1;
            for (int i = slot(k, mask); ; i = i + 1 & mask) {
                long x = keys[i];
                if (x == k) return (V) vals[i];
                if (x == -1L) return null;
            }
        }

        void put(long k, V v) {
            if ((size + 1) * 2 > keys.length) grow();
            int mask = keys.length - 1;
            for (int i = slot(k, mask); ; i = i + 1 & mask) {
                long x = keys[i];
                if (x == k) {
                    vals[i] = v;
                    return;
                }
                if (x == -1L) {
                    keys[i] = k;
                    vals[i] = v;
                    size++;
                    return;
                }
            }
        }

        @SuppressWarnings("unchecked")
        private void grow() {
            long[] ok = keys;
            Object[] ov = vals;
            keys = new long[ok.length * 2];
            vals = new Object[ok.length * 2];
            java.util.Arrays.fill(keys, -1L);
            size = 0;
            for (int i = 0; i < ok.length; i++) {
                if (ok[i] != -1L) put(ok[i], (V) ov[i]);
            }
        }
    }
}
