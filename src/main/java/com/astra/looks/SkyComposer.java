package com.astra.looks;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Stream;
import com.mojang.blaze3d.platform.NativeImage;

final class SkyComposer {
    static final int SIZE = 128;

    static NativeImage compose(Path root) throws IOException {
        List<Layer> layers = SkyComposer.fabricSkyboxes(root);
        if (layers.isEmpty()) {
            layers = SkyComposer.optifine(root, root.resolve("assets/minecraft/optifine/sky/world0"));
        }
        if (layers.isEmpty()) {
            layers = SkyComposer.optifine(root, root.resolve("assets/minecraft/mcpatcher/sky/world0"));
        }
        if (layers.isEmpty()) {
            return null;
        }
        layers.sort(Comparator.comparingInt(Layer::priority).thenComparingInt(Layer::order));
        Phase[] phases = Phase.values();
        float[][] base = new float[phases.length][];
        for (int p = 0; p < phases.length; ++p) {
            base[p] = SkyComposer.background(phases[p]);
        }
        HashMap<Path, float[]> crops = new HashMap<Path, float[]>();
        boolean any = false;
        for (Layer layer : layers) {
            float[] src;
            float[] fArray = src = layer.texture() == null ? SkyComposer.solid(layer.color()) : crops.computeIfAbsent(layer.texture(), SkyComposer::loadCrop);
            if (src == null) continue;
            any = true;
            for (int p = 0; p < phases.length; ++p) {
                float strength = SkyComposer.fade(layer.fade(), phases[p].time) * layer.maxAlpha();
                if (!(strength > 0.001f)) continue;
                SkyComposer.blend(base[p], src, layer.blend(), strength);
            }
        }
        if (!any) {
            return null;
        }
        NativeImage out = new NativeImage(128 * phases.length, 128, false);
        for (int p = 0; p < phases.length; ++p) {
            float[] px = base[p];
            for (int y = 0; y < 128; ++y) {
                for (int x = 0; x < 128; ++x) {
                    int i = (y * 128 + x) * 3;
                    out.setPixel(p * 128 + x, y, 0xFF000000 | SkyComposer.channel(px[i]) << 16 | SkyComposer.channel(px[i + 1]) << 8 | SkyComposer.channel(px[i + 2]));
                }
            }
        }
        return out;
    }

    private static List<Layer> fabricSkyboxes(Path root) throws IOException {
        List<Path> files;
        Path dir = root.resolve("assets/fabricskyboxes/sky");
        ArrayList<Layer> out = new ArrayList<Layer>();
        if (!Files.isDirectory(dir, new LinkOption[0])) {
            return out;
        }
        try (Stream<Path> s = Files.walk(dir, new FileVisitOption[0]);){
            files = s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        int order = 0;
        for (Path f : files) {
            JsonObject t;
            JsonObject json;
            try (BufferedReader r = java.nio.file.Files.newBufferedReader(f);){
                json = JsonParser.parseReader(r).getAsJsonObject();
            }
            catch (Exception e) {
                continue;
            }
            if (!SkyComposer.overworld(json)) continue;
            String type = SkyComposer.string(json, "type", "");
            JsonObject props = SkyComposer.object(json, "properties");
            int priority = props != null && props.has("priority") ? props.get("priority").getAsInt() : 0;
            float maxAlpha = props != null && props.has("maxAlpha") ? props.get("maxAlpha").getAsFloat() : 1.0f;
            int[] fade = SkyComposer.fsbFade(props == null ? null : SkyComposer.object(props, "fade"));
            Blend blend = SkyComposer.blend(json.get("blend"), Blend.ALPHA);
            Path texture = null;
            int color = 0;
            if (type.contains("monocolor") || type.contains("mono-color")) {
                JsonObject c = SkyComposer.object(json, "color");
                if (c == null) continue;
                color = SkyComposer.rgb(c.get("red"), c.get("green"), c.get("blue"));
                maxAlpha *= c.has("alpha") ? c.get("alpha").getAsFloat() : 1.0f;
            } else if (json.has("texture")) {
                texture = SkyComposer.resolveId(root, json.get("texture").getAsString());
            } else if (SkyComposer.object(json, "textures") != null && (t = SkyComposer.object(json, "textures")).has("north")) {
                texture = SkyComposer.resolveId(root, t.get("north").getAsString());
            }
            if (texture == null && color == 0) continue;
            out.add(new Layer(texture, color, blend, fade, maxAlpha, priority, order++));
        }
        return out;
    }

    private static List<Layer> optifine(Path root, Path dir) throws IOException {
        List<Path> files;
        ArrayList<Layer> out = new ArrayList<Layer>();
        if (!Files.isDirectory(dir, new LinkOption[0])) {
            return out;
        }
        try (Stream<Path> s = Files.list(dir);){
            files = s.filter(p -> p.getFileName().toString().matches("sky\\d+\\.properties")).sorted(Comparator.comparingInt(p -> Integer.parseInt(p.getFileName().toString().replaceAll("\\D", "")))).toList();
        }
        int order = 0;
        for (Path f : files) {
            Properties props = new Properties();
            try (InputStream in = java.nio.file.Files.newInputStream(f);){
                props.load(in);
            }
            catch (Exception e) {
                continue;
            }
            String name = f.getFileName().toString().replace(".properties", ".png");
            String source = props.getProperty("source", "./" + name).trim();
            Path texture = source.startsWith("./") ? dir.resolve(source.substring(2)) : (source.contains(":") ? SkyComposer.resolveId(root, source) : root.resolve("assets/minecraft/" + source));
            texture = texture;
            if (!Files.isRegularFile(texture, new LinkOption[0])) continue;
            int[] fade = null;
            if (props.getProperty("startFadeIn") != null) {
                fade = new int[]{SkyComposer.ofTime(props.getProperty("startFadeIn")), SkyComposer.ofTime(props.getProperty("endFadeIn")), SkyComposer.ofTime(props.getProperty("startFadeOut")), SkyComposer.ofTime(props.getProperty("endFadeOut"))};
            }
            Blend blend = SkyComposer.blend(props.getProperty("blend", "add"), Blend.ADD);
            out.add(new Layer(texture, 0, blend, fade, 1.0f, 0, order++));
        }
        return out;
    }

    private static boolean overworld(JsonObject json) {
        JsonObject cond = SkyComposer.object(json, "conditions");
        if (cond == null || !cond.has("worlds")) {
            return true;
        }
        for (JsonElement w : cond.getAsJsonArray("worlds")) {
            if (!w.getAsString().endsWith("overworld")) continue;
            return true;
        }
        return false;
    }

    private static int[] fsbFade(JsonObject fade) {
        if (fade == null || fade.has("alwaysOn") && fade.get("alwaysOn").getAsBoolean() || !fade.has("startFadeIn")) {
            return null;
        }
        return new int[]{SkyComposer.tick(fade, "startFadeIn"), SkyComposer.tick(fade, "endFadeIn"), SkyComposer.tick(fade, "startFadeOut"), SkyComposer.tick(fade, "endFadeOut")};
    }

    private static int tick(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || !e.isJsonPrimitive() ? 0 : Math.round(e.getAsFloat());
    }

    private static int ofTime(String hhmm) {
        if (hhmm == null) {
            return 0;
        }
        String[] parts = hhmm.trim().split(":");
        int h = Integer.parseInt(parts[0].trim());
        int m = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
        return Math.floorMod(h * 1000 + m * 1000 / 60 - 6000, 24000);
    }

    private static Blend blend(Object spec, Blend fallback) {
        JsonElement e;
        String type;
        JsonElement e2;
        if (spec instanceof JsonElement && (e2 = (JsonElement)spec).isJsonObject()) {
            type = SkyComposer.string(e2.getAsJsonObject(), "type", "");
        } else if (spec instanceof JsonElement && (e = (JsonElement)spec).isJsonPrimitive()) {
            type = e.getAsString();
        } else if (spec instanceof String) {
            String s;
            type = s = (String)spec;
        } else {
            return fallback;
        }
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "add" -> Blend.ADD;
            case "subtract" -> Blend.SUBTRACT;
            case "multiply" -> Blend.MULTIPLY;
            case "screen" -> Blend.SCREEN;
            case "replace" -> Blend.REPLACE;
            case "dodge" -> Blend.DODGE;
            case "burn" -> Blend.BURN;
            case "darken" -> Blend.DARKEN;
            case "lighten" -> Blend.LIGHTEN;
            case "" -> fallback;
            default -> Blend.ALPHA;
        };
    }

    private static Path resolveId(Path root, String id) {
        int colon = id.indexOf(58);
        String ns = colon < 0 ? "minecraft" : id.substring(0, colon);
        String path = colon < 0 ? id : id.substring(colon + 1);
        return root.resolve("assets/" + ns + "/" + path);
    }

    private static float[] background(Phase phase) {
        float[] px = new float[49152];
        for (int y = 0; y < 128; ++y) {
            float t = Math.min(1.0f, (float)y / 64.0f);
            for (int x = 0; x < 128; ++x) {
                int i = (y * 128 + x) * 3;
                for (int ch = 0; ch < 3; ++ch) {
                    int shift = 16 - ch * 8;
                    float top = (float)(phase.top >> shift & 0xFF) / 255.0f;
                    float hor = (float)(phase.horizon >> shift & 0xFF) / 255.0f;
                    px[i + ch] = top + (hor - top) * t;
                }
            }
        }
        return px;
    }

    private static float[] solid(int rgb) {
        float[] px = new float[65536];
        for (int i = 0; i < 16384; ++i) {
            px[i * 4] = (float)(rgb >> 16 & 0xFF) / 255.0f;
            px[i * 4 + 1] = (float)(rgb >> 8 & 0xFF) / 255.0f;
            px[i * 4 + 2] = (float)(rgb & 0xFF) / 255.0f;
            px[i * 4 + 3] = 1.0f;
        }
        return px;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static float[] loadCrop(Path file) {
        NativeImage src;
        try (InputStream in = java.nio.file.Files.newInputStream(file);){
            src = PreviewTextures.readSkyImage(in);
        }
        catch (Exception | OutOfMemoryError e) {
            return null;
        }
        try {
            int sy;
            int sx;
            int size;
            int w = src.getWidth();
            int h = src.getHeight();
            if (w * 2 == h * 3) {
                sx = size = w / 3;
                sy = h / 2;
            } else {
                size = Math.min(w, h);
                sx = (w - size) / 2;
                sy = (h - size) / 2;
            }
            float step = (float)size / 128.0f;
            int samples = Math.max(1, Math.min(3, (int)step));
            float[] px = new float[65536];
            for (int y = 0; y < 128; ++y) {
                for (int x = 0; x < 128; ++x) {
                    float a = 0.0f;
                    float r = 0.0f;
                    float g = 0.0f;
                    float b = 0.0f;
                    for (int j = 0; j < samples; ++j) {
                        for (int i = 0; i < samples; ++i) {
                            int c = src.getPixel(Math.min(w - 1, sx + (int)(((float)x + ((float)i + 0.5f) / (float)samples) * step)), Math.min(h - 1, sy + (int)(((float)y + ((float)j + 0.5f) / (float)samples) * step)));
                            float ca = (float)(c >>> 24) / 255.0f;
                            a += ca;
                            r += (float)(c >> 16 & 0xFF) / 255.0f * ca;
                            g += (float)(c >> 8 & 0xFF) / 255.0f * ca;
                            b += (float)(c & 0xFF) / 255.0f * ca;
                        }
                    }
                    int o = (y * 128 + x) * 4;
                    px[o] = a > 0.0f ? r / a : 0.0f;
                    px[o + 1] = a > 0.0f ? g / a : 0.0f;
                    px[o + 2] = a > 0.0f ? b / a : 0.0f;
                    px[o + 3] = a / (float)(samples * samples);
                }
            }
            float[] fArray = px;
            return fArray;
        }
        finally {
            src.close();
        }
    }

    private static void blend(float[] base, float[] src, Blend mode, float strength) {
        for (int p = 0; p < 16384; ++p) {
            float a = src[p * 4 + 3] * strength;
            if (a <= 0.0f) continue;
            for (int ch = 0; ch < 3; ++ch) {
                float b = base[p * 3 + ch];
                float s = src[p * 4 + ch];
                float o = switch (mode.ordinal()) {
                    default -> throw new MatchException(null, null);
                    case 1 -> b + s * a;
                    case 2 -> b - s * a;
                    case 3 -> b * (1.0f - a + s * a);
                    case 4 -> 1.0f - (1.0f - b) * (1.0f - s * a);
                    case 6 -> b / Math.max(0.02f, 1.0f - s * a);
                    case 7 -> b + (1.0f - (1.0f - b) / Math.max(0.02f, s) - b) * a;
                    case 8 -> b + (Math.min(b, s) - b) * a;
                    case 9 -> b + (Math.max(b, s) - b) * a;
                    case 0, 5 -> b + (s - b) * a;
                };
                base[p * 3 + ch] = Math.max(0.0f, Math.min(1.0f, o));
            }
        }
    }

    private static float fade(int[] f, int t) {
        if (f == null) {
            return 1.0f;
        }
        if (SkyComposer.within(f[1], f[2], t)) {
            return 1.0f;
        }
        if (SkyComposer.within(f[0], f[1], t)) {
            return SkyComposer.part(f[0], f[1], t);
        }
        if (SkyComposer.within(f[2], f[3], t)) {
            return 1.0f - SkyComposer.part(f[2], f[3], t);
        }
        return 0.0f;
    }

    private static boolean within(int from, int to, int t) {
        return from <= to ? t >= from && t <= to : t >= from || t <= to;
    }

    private static float part(int from, int to, int t) {
        int span = Math.floorMod(to - from, 24000);
        return span == 0 ? 1.0f : (float)Math.floorMod(t - from, 24000) / (float)span;
    }

    private static int rgb(JsonElement r, JsonElement g, JsonElement b) {
        Function<JsonElement, Integer> c = e -> e == null ? 0 : Math.round(Math.max(0.0f, Math.min(1.0f, e.getAsFloat())) * 255.0f);
        return c.apply(r) << 16 | c.apply(g) << 8 | c.apply(b);
    }

    private static int channel(float v) {
        return Math.round(Math.max(0.0f, Math.min(1.0f, v)) * 255.0f);
    }

    private static JsonObject object(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonObject() ? json.getAsJsonObject(key) : null;
    }

    private static String string(JsonObject json, String key, String fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
    }

    private SkyComposer() {
    }

    static enum Phase {
        DAY(6000, 7907327, 12638463),
        SUNSET(12600, 3030906, 15765578),
        NIGHT(18000, 197643, 791074);

        final int time;
        final int top;
        final int horizon;

        private Phase(int time, int top, int horizon) {
            this.time = time;
            this.top = top;
            this.horizon = horizon;
        }
    }

    private record Layer(Path texture, int color, Blend blend, int[] fade, float maxAlpha, int priority, int order) {
    }

    private static enum Blend {
        ALPHA,
        ADD,
        SUBTRACT,
        MULTIPLY,
        SCREEN,
        REPLACE,
        DODGE,
        BURN,
        DARKEN,
        LIGHTEN;

    }
}
