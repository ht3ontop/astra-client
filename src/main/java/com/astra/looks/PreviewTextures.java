package com.astra.looks;

import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.DataBufferByte;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PreviewTextures {
    private static final Logger LOGGER = LoggerFactory.getLogger("Astra Looks");
    private static final Map<String, Lookup> CACHE = new ConcurrentHashMap<String, Lookup>();
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final ExecutorService LOADER = Executors.newFixedThreadPool(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)), r -> {
        Thread t = new Thread(r, "Astra look preview " + COUNTER.incrementAndGet());
        t.setDaemon(true);
        t.setPriority(4);
        return t;
    });
    private static final Pattern MODEL_REF = Pattern.compile("\"model\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PARENT_REF = Pattern.compile("\"parent\"\\s*:\\s*\"([^\"]+)\"");
    private static final Map<String, int[]> GLYPH_WIDTHS = new ConcurrentHashMap<String, int[]>();
    private static final AtomicLong PIXELS = new AtomicLong();
    private static final long RELEASE_ABOVE = 25000000L;
    private static final Map<String, Boolean> HAS = new ConcurrentHashMap<String, Boolean>();
    static final String OWN_SKY_PREVIEW = "sky_preview.png";
    public static boolean fullSkyForTest;
    private static final int SKY_MAX_SIDE = 2048;
    public static final int IMAGE_HEAD = 8192;

    public static Lookup get(String pack, String path) {
        String key = (pack == null ? "<vanilla>" : pack) + "|" + path;
        return PreviewTextures.request(key, () -> PreviewTextures.read(PreviewTextures.open(pack, path)));
    }

    public static Lookup first(String pack, boolean vanillaFallback, String ... paths) {
        Lookup l;
        for (String p : paths) {
            l = PreviewTextures.get(pack, p);
            if (l.state() == State.MISSING) continue;
            return l;
        }
        if (vanillaFallback && pack != null) {
            for (String p : paths) {
                l = PreviewTextures.get(null, p);
                if (l.state() == State.MISSING) continue;
                return l;
            }
        }
        return Lookup.MISSING;
    }

    public static Lookup itemIcon(final String pack, String itemId) {
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<item>" + itemId, () -> {
            NativeImage model = null;
            try {
                model = ModelRaster.render(new ModelRaster.Source(){

                    @Override
                    public String text(String path) throws IOException {
                        return PreviewTextures.readText(pack, path);
                    }

                    @Override
                    public NativeImage image(String path) throws IOException {
                        return PreviewTextures.read(PreviewTextures.openAny(pack, path));
                    }
                }, PreviewTextures.itemModel(pack, itemId));
            }
            catch (RuntimeException e) {
                LOGGER.warn("3D look preview {} {} failed: {}", pack, itemId, e.toString());
            }
            return model != null ? model : PreviewTextures.loadResolved(pack, PreviewTextures.resolveItemTexture(pack, itemId));
        });
    }

    public static Lookup modelIcon(String pack, String model) {
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<model>" + model, () -> PreviewTextures.loadResolved(pack, PreviewTextures.resolveModelTexture(pack, model, new String[]{"layer0", "all", "side", "cross", "texture", "particle"}, 0)));
    }

    public static Lookup blockFace(String pack, String blockId, String face) {
        String[] stringArray;
        if (face.equals("top")) {
            String[] stringArray2 = new String[6];
            stringArray2[0] = "top";
            stringArray2[1] = "end";
            stringArray2[2] = "all";
            stringArray2[3] = "texture";
            stringArray2[4] = "cross";
            stringArray = stringArray2;
            stringArray2[5] = "particle";
        } else {
            String[] stringArray3 = new String[5];
            stringArray3[0] = "side";
            stringArray3[1] = "all";
            stringArray3[2] = "texture";
            stringArray3[3] = "cross";
            stringArray = stringArray3;
            stringArray3[4] = "particle";
        }
        String[] keys = stringArray;
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<block>" + blockId + "|" + face, () -> PreviewTextures.loadResolved(pack, PreviewTextures.resolveModelTexture(pack, "minecraft:block/" + blockId, keys, 0)));
    }

    private static String resolveItemTexture(String pack, String itemId) throws IOException {
        return PreviewTextures.resolveModelTexture(pack, PreviewTextures.itemModel(pack, itemId), new String[]{"layer0", "all", "side", "cross", "texture", "particle"}, 0);
    }

    private static String itemModel(String pack, String itemId) throws IOException {
        Matcher m;
        String definition = PreviewTextures.readText(pack, "assets/minecraft/items/" + itemId + ".json");
        if (definition != null && (m = MODEL_REF.matcher(definition)).find()) {
            return m.group(1);
        }
        return "minecraft:item/" + itemId;
    }

    private static String resolveModelTexture(String pack, String modelRef, String[] keys, int depth) throws IOException {
        if (depth > 6 || modelRef.startsWith("builtin/") || modelRef.startsWith("minecraft:builtin/")) {
            return null;
        }
        String[] id = PreviewTextures.split(modelRef);
        String json = PreviewTextures.readText(pack, "assets/" + id[0] + "/models/" + id[1] + ".json");
        if (json == null) {
            return null;
        }
        for (String key : keys) {
            String value = PreviewTextures.textureValue(json, key);
            if (value != null && value.startsWith("#")) {
                value = PreviewTextures.textureValue(json, value.substring(1));
            }
            if (value == null || value.startsWith("#")) continue;
            String[] tex = PreviewTextures.split(value);
            return "assets/" + tex[0] + "/textures/" + tex[1] + ".png";
        }
        Matcher parent = PARENT_REF.matcher(json);
        return parent.find() ? PreviewTextures.resolveModelTexture(pack, parent.group(1), keys, depth + 1) : null;
    }

    private static String textureValue(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        return m.find() ? m.group(1) : null;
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

    private static InputStream openAny(String pack, String path) throws IOException {
        InputStream in = pack == null ? null : PreviewTextures.open(pack, path);
        return in != null ? in : PreviewTextures.open(null, path);
    }

    private static String readText(String pack, String path) throws IOException {
        InputStream in = PreviewTextures.openAny(pack, path);
        if (in == null) {
            return null;
        }
        try (InputStream inputStream = in;){
            String string = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return string;
        }
    }

    public static BufferedImage readImage(String pack, String path) {
        try (InputStream in = PreviewTextures.openAny(pack, path)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    public static String itemTexturePath(String pack, String itemId) {
        try {
            return PreviewTextures.resolveItemTexture(pack, itemId);
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static NativeImage loadResolved(String pack, String texturePath) throws IOException {
        return texturePath == null ? null : PreviewTextures.read(PreviewTextures.openAny(pack, texturePath));
    }

    public static Lookup elytraWing(String pack) {
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<elytra>", () -> {
            NativeImage img = PreviewTextures.read(PreviewTextures.open(pack, "assets/minecraft/textures/entity/equipment/wings/elytra.png"));
            if (img == null) {
                return null;
            }
            try {
                int k = Math.max(1, img.getWidth() / 64);
                int bestX = -1;
                int best = 0;
                for (int fx : new int[]{24, 36}) {
                    int n = 0;
                    for (int y = 2 * k; y < 22 * k && y < img.getHeight(); ++y) {
                        for (int x = fx * k; x < (fx + 10) * k && x < img.getWidth(); ++x) {
                            if (img.getPixel(x, y) >>> 24 <= 20) continue;
                            ++n;
                        }
                    }
                    if (n <= best) continue;
                    best = n;
                    bestX = fx;
                }
                if (bestX < 0) {
                    return null;
                }
                NativeImage out = new NativeImage(10 * k, 20 * k, true);
                for (int y = 0; y < 20 * k; ++y) {
                    for (int x = 0; x < 10 * k; ++x) {
                        out.setPixel(x, y, img.getPixel(bestX * k + x, 2 * k + y));
                    }
                }
                NativeImage LootData = out;
                return LootData;
            }
            finally {
                img.close();
            }
        });
    }

    public static Lookup font(String pack) {
        String key = (pack == null ? "<vanilla>" : pack) + "|<font>";
        return PreviewTextures.request(key, () -> {
            NativeImage img = PreviewTextures.read(PreviewTextures.open(pack, "assets/minecraft/textures/font/ascii.png"));
            if (img == null) {
                return null;
            }
            int cell = Math.max(1, img.getWidth() / 16);
            int[] widths = new int[256];
            for (int c = 0; c < 256; ++c) {
                int ox = c % 16 * cell;
                int oy = c / 16 * cell;
                block1: for (int x = cell - 1; x >= 0 && widths[c] == 0; --x) {
                    for (int y = 0; y < cell; ++y) {
                        if (oy + y >= img.getHeight() || img.getPixel(ox + x, oy + y) >>> 24 <= 0) continue;
                        widths[c] = x + 1;
                        continue block1;
                    }
                }
            }
            widths[32] = cell / 2;
            GLYPH_WIDTHS.put(key, widths);
            return img;
        });
    }

    public static int[] glyphWidths(String pack) {
        return GLYPH_WIDTHS.get((pack == null ? "<vanilla>" : pack) + "|<font>");
    }

    public static Lookup sky(String pack) {
        return PreviewTextures.request(pack + "|<sky>", () -> PreviewTextures.loadSky(pack));
    }

    public static Lookup crosshair(String pack, String path) {
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<crosshair>" + path, () -> {
            NativeImage img = PreviewTextures.read(PreviewTextures.open(pack, path));
            if (img == null) {
                return null;
            }
            for (int y = 0; y < img.getHeight(); ++y) {
                for (int x = 0; x < img.getWidth(); ++x) {
                    int c = img.getPixel(x, y);
                    int bright = Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF));
                    int a = (c >>> 24) * bright / 255;
                    img.setPixel(x, y, a << 24 | 0xFFFFFF);
                }
            }
            return img;
        });
    }

    public static Lookup flatMask(String pack, String path) {
        Lookup l = PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<flat>" + path, () -> {
            NativeImage img = PreviewTextures.read(PreviewTextures.open(pack, path));
            if (img == null) {
                return null;
            }
            for (int y = 0; y < img.getHeight(); ++y) {
                for (int x = 0; x < img.getWidth(); ++x) {
                    img.setPixel(x, y, img.getPixel(x, y) >>> 24 < 26 ? 0 : -1);
                }
            }
            return img;
        });
        return l.state() == State.MISSING && pack != null ? PreviewTextures.flatMask(null, path) : l;
    }

    public static Lookup silhouette(String pack, String path) {
        return PreviewTextures.request((pack == null ? "<vanilla>" : pack) + "|<silhouette>" + path, () -> {
            NativeImage img = PreviewTextures.read(PreviewTextures.open(pack, path));
            if (img == null) {
                return null;
            }
            for (int y = 0; y < img.getHeight(); ++y) {
                for (int x = 0; x < img.getWidth(); ++x) {
                    img.setPixel(x, y, img.getPixel(x, y) >>> 24 > 24 ? -1 : 0);
                }
            }
            return img;
        });
    }

    private static Lookup request(String key, Loader loader) {
        Lookup cached = CACHE.get(key);
        if (cached != null) {
            if (cached.ready()) {
                // card preview memory: what is drawn stays, what scrolled away goes first (see tick)
                USED.put(key, System.currentTimeMillis());
            }
            return cached;
        }
        CACHE.put(key, Lookup.LOADING);
        LOADER.execute(() -> PreviewTextures.load(key, loader));
        return Lookup.LOADING;
    }

    private static NativeImage read(InputStream in) throws IOException {
        if (in == null) {
            return null;
        }
        try (InputStream inputStream = in;){
            NativeImage LootData = NativeImage.read((InputStream)in);
            return LootData;
        }
    }

    private static void load(String key, Loader loader) {
        NativeImage image;
        try {
            image = loader.load();
        }
        catch (Exception | OutOfMemoryError e) {
            LOGGER.warn("Look preview {} could not load: {}", (Object)key, (Object)e.toString());
            image = null;
        }
        if (image == null) {
            CACHE.put(key, Lookup.MISSING);
            return;
        }
        NativeImage finished = image;
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            Identifier id = Identifier.fromNamespaceAndPath((String)"astra", (String)("look_preview/" + COUNTER.incrementAndGet()));
            client.getTextureManager().register(id, com.astra.compat.Gui.dynamicTexture("Astra look preview", finished));
            PIXELS.addAndGet((long)finished.getWidth() * (long)finished.getHeight());
            USED.put(key, System.currentTimeMillis());
            CACHE.put(key, new Lookup(State.READY, new Tex(id, finished.getWidth(), finished.getHeight())));
        });
    }

    public static int loadingForTest() {
        int n = 0;
        for (Lookup l : CACHE.values()) {
            if (!l.loading()) continue;
            ++n;
        }
        return n;
    }

    public static void forgetPack(String pack) {
        Minecraft client = Minecraft.getInstance();
        String start = pack + "|";
        CACHE.entrySet().removeIf(en -> {
            if (!((String)en.getKey()).startsWith(start)) {
                return false;
            }
            if (((Lookup)en.getValue()).ready()) {
                client.getTextureManager().release(((Lookup)en.getValue()).tex().id());
            }
            return true;
        });
        HAS.keySet().removeIf(k -> k.startsWith(pack));
    }

    /** When each loaded picture was last drawn: only cards on screen keep theirs while a menu is open. */
    private static final Map<String, Long> USED = new ConcurrentHashMap<String, Long>();
    /** Above this many pixels (about 32 MB), pictures not drawn for a few seconds are let go even in a menu. */
    private static final long KEEP_PIXELS = 8000000L;
    private static long lastTrim;

    public static void tick(Minecraft client) {
        long now = System.currentTimeMillis();
        if (client.screen != null && PIXELS.get() >= KEEP_PIXELS && now - lastTrim > 1000L) {
            lastTrim = now;
            int let = 0;
            for (Map.Entry<String, Lookup> en : CACHE.entrySet()) {
                Lookup l = en.getValue();
                if (!l.ready()) continue;
                Long used = USED.get(en.getKey());
                if (used != null && now - used < 3000L) continue;
                if (!CACHE.remove(en.getKey(), l)) continue;
                USED.remove(en.getKey());
                client.getTextureManager().release(l.tex().id());
                PIXELS.addAndGet(-(long)l.tex().width() * (long)l.tex().height());
                ++let;
            }
            if (let > 0) {
                LOGGER.debug("Card previews off screen let go: {}", (Object)let);
            }
            return;
        }
        if (client.screen != null || PIXELS.get() < 25000000L) {
            return;
        }
        int freed = 0;
        for (Lookup l : CACHE.values()) {
            if (!l.ready()) continue;
            client.getTextureManager().release(l.tex().id());
            ++freed;
        }
        CACHE.clear();
        USED.clear();
        LOGGER.info("Look previews freed: {} pictures, {} MB", (Object)freed, (Object)(PIXELS.getAndSet(0L) * 4L / 1000000L));
    }

    /** Astra: a pack key stands for one style (a variant of a category). */
    private static final Map<String, Object[]> PACKS = new ConcurrentHashMap<String, Object[]>();

    /** The key the previews use for this style (null = vanilla). */
    public static String key(com.astra.Category cat, com.astra.Variant v) {
        if (v == null || v.isVanilla()) {
            return null;
        }
        String k = cat.id + "|" + v.id;
        PACKS.putIfAbsent(k, new Object[]{cat, v});
        return k;
    }

    public static boolean has(String pack, String path) {
        if (pack == null) {
            return false;
        }
        Object[] entry = PACKS.get(pack);
        if (entry != null && entry[1] instanceof com.astra.styles.StyleCloud.CloudVariant cv && !com.astra.styles.StyleCloud.previewReady(cv.style)) {
            // asked on the render thread: never wait for the network here, ask again once the file is in memory
            com.astra.styles.StyleCloud.prefetchPreview(cv.style);
            return false;
        }
        return HAS.computeIfAbsent(pack + "|" + path, k -> {
            try (InputStream in = PreviewTextures.open(pack, path)) {
                return in != null;
            } catch (IOException e) {
                return false;
            }
        });
    }

    public static Optional<Path> packRootOf(String pack) {
        return PreviewTextures.packRoot(pack);
    }

    private static Optional<Path> packRoot(String pack) {
        Object[] e = pack == null ? null : PACKS.get(pack);
        if (e != null && e[1] instanceof com.astra.Variant.PackVariant pv && pv.pack.path() != null && Files.isDirectory(pv.pack.path())) {
            return Optional.of(pv.pack.path());
        }
        return Optional.empty();
    }

    public static InputStream openFile(String pack, String path) throws IOException {
        return PreviewTextures.open(pack, path);
    }

    private static InputStream open(String pack, String path) throws IOException {
        if (pack == null) {
            // Astra's own defaults (its fire) sit above vanilla.
            Optional<Path> own = FabricLoader.getInstance().getModContainer("astra").flatMap(m -> m.findPath(path));
            if (own.isPresent() && Files.isRegularFile(own.get())) {
                return Files.newInputStream(own.get());
            }
            String rest = path.substring("assets/".length());
            int slash = rest.indexOf(47);
            Identifier id = Identifier.fromNamespaceAndPath((String)rest.substring(0, slash), (String)rest.substring(slash + 1));
            IoSupplier supplier = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, id);
            return supplier == null ? null : (InputStream)supplier.get();
        }
        Object[] e = PACKS.get(pack);
        if (e == null) {
            return null;
        }
        com.astra.Category cat = (com.astra.Category)e[0];
        com.astra.Variant v = (com.astra.Variant)e[1];
        if (v instanceof com.astra.styles.StyleCloud.CloudVariant cv) {
            // A cloud style that isn't downloaded: its file is read into memory for the live card preview.
            byte[] b = com.astra.styles.StyleCloud.previewFile(cv.style, path);
            return b == null ? null : new ByteArrayInputStream(b);
        }
        if (v instanceof com.astra.Variant.PackVariant pv) {
            byte[] b = pv.pack.readFile(path);
            if (b != null) {
                return new ByteArrayInputStream(b);
            }
        }
        // Styles Astra makes itself (drawn, recoloured, ...): the picture of the matching texture.
        String prefix = "assets/minecraft/textures/";
        if (path.startsWith(prefix) && !(v instanceof com.astra.Variant.PackVariant)) {
            String tex = path.substring(prefix.length());
            for (com.astra.Category.Target t : cat.targets) {
                if (t.region() == null && t.allPaths().contains(tex)) {
                    NativeImage img = v.loadImage(t);
                    if (img == null) {
                        return null;
                    }
                    try {
                        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("astra-look", ".png");
                        try {
                            img.writeToFile(tmp);
                            return new ByteArrayInputStream(java.nio.file.Files.readAllBytes(tmp));
                        } finally {
                            java.nio.file.Files.deleteIfExists(tmp);
                        }
                    } finally {
                        img.close();
                    }
                }
            }
        }
        return null;
    }

    public static void dumpSkyForTest(String pack, Path out) {
        try {
            NativeImage img;
            Optional<Path> root = PreviewTextures.packRoot(pack);
            NativeImage LootData = img = root.isPresent() ? SkyComposer.compose(root.get()) : null;
            if (img == null) {
                LOGGER.info("SKYDUMP {}: keine Ebenen", (Object)pack);
                return;
            }
            img.writeToFile(out);
            img.close();
        }
        catch (IOException e) {
            LOGGER.warn("SKYDUMP {}: {}", (Object)pack, (Object)e.toString());
        }
    }

    private static NativeImage loadSky(String pack) throws IOException {
        Optional<Path> root = PreviewTextures.packRoot(pack);
        if (root.isPresent()) {
            Path own = root.get().resolve(OWN_SKY_PREVIEW);
            if (Files.isRegularFile(own, new LinkOption[0])) {
                try (InputStream in = Files.newInputStream(own);){
                    NativeImage LootData = PreviewTextures.readSkyImage(in);
                    return LootData;
                }
            }
            NativeImage composed = SkyComposer.compose(root.get());
            if (composed != null) {
                return composed;
            }
        }
        NativeImage best = null;
        float bestOpacity = -1.0f;
        List<Path> candidates = PreviewTextures.skyCandidates(pack);
        for (int i = 0; i < Math.min(6, candidates.size()) && bestOpacity < 0.9f; ++i) {
            NativeImage crop;
            try (InputStream in = Files.newInputStream(candidates.get(i));){
                crop = PreviewTextures.skyCrop(PreviewTextures.readSkyImage(in));
            }
            catch (IOException e) {
                continue;
            }
            float opacity = PreviewTextures.opacity(crop);
            if (opacity > bestOpacity) {
                if (best != null) {
                    best.close();
                }
                best = crop;
                bestOpacity = opacity;
                continue;
            }
            crop.close();
        }
        return best;
    }

    private static List<Path> skyCandidates(String pack) throws IOException {
        Optional<Path> root = PreviewTextures.packRoot(pack).map(r -> r.resolve("assets")).filter(x$0 -> Files.isDirectory(x$0, new LinkOption[0]));
        if (root.isEmpty()) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root.get(), new FileVisitOption[0]);){
            List<Path> list = files.filter(p -> {
                String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                return (n.endsWith(".png") || n.endsWith(".jpg")) && !n.equals("pack.png") && !n.startsWith("mask");
            }).sorted(Comparator.comparingInt(PreviewTextures::skyScore).thenComparing(Path::toString)).toList();
            return list;
        }
    }

    private static float opacity(NativeImage img) {
        int solid = 0;
        int total = 0;
        for (int y = 0; y < img.getHeight(); y += 2) {
            for (int x = 0; x < img.getWidth(); x += 2) {
                if (img.getPixel(x, y) >>> 24 > 200) {
                    ++solid;
                }
                ++total;
            }
        }
        return total == 0 ? 0.0f : (float)solid / (float)total;
    }

    private static int skyScore(Path p) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        if (n.endsWith("_north.png")) {
            return 0;
        }
        if (n.startsWith("day")) {
            return 1;
        }
        if (n.startsWith("cloud1")) {
            return 2;
        }
        if (n.startsWith("cloud")) {
            return 3;
        }
        if (n.contains("star")) {
            return 4;
        }
        return 5;
    }

    static NativeImage readSkyImage(InputStream in) throws IOException {
        int h;
        byte[] data = in.readAllBytes();
        int[] wh = PreviewTextures.imageSize(data);
        int w = wh == null ? 0 : wh[0];
        int n = h = wh == null ? 0 : wh[1];
        if (Math.max(w, h) <= 2048 || fullSkyForTest) {
            return PreviewTextures.readSubsampled(data, 1);
        }
        int f = 1;
        while (Math.max(w, h) / f > 2048) {
            f *= 2;
        }
        return PreviewTextures.readSubsampled(data, f);
    }

    public static int[] imageSize(byte[] d) {
        if (d.length >= 24 && (d[0] & 0xFF) == 137 && d[1] == 80 && d[2] == 78 && d[3] == 71) {
            return new int[]{(d[16] & 0xFF) << 24 | (d[17] & 0xFF) << 16 | (d[18] & 0xFF) << 8 | d[19] & 0xFF, (d[20] & 0xFF) << 24 | (d[21] & 0xFF) << 16 | (d[22] & 0xFF) << 8 | d[23] & 0xFF};
        }
        if (!PreviewTextures.jpeg(d)) {
            return null;
        }
        int i = 2;
        while (i + 9 < d.length && (d[i] & 0xFF) == 255) {
            int marker = d[i + 1] & 0xFF;
            if (marker >= 192 && marker <= 207 && marker != 196 && marker != 200 && marker != 204) {
                return new int[]{(d[i + 7] & 0xFF) << 8 | d[i + 8] & 0xFF, (d[i + 5] & 0xFF) << 8 | d[i + 6] & 0xFF};
            }
            i += 2 + ((d[i + 2] & 0xFF) << 8 | d[i + 3] & 0xFF);
        }
        return null;
    }

    private static boolean jpeg(byte[] d) {
        return d.length > 3 && (d[0] & 0xFF) == 255 && (d[1] & 0xFF) == 216 && (d[2] & 0xFF) == 255;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static NativeImage readSubsampled(byte[] data, int f) throws IOException {
        DataBuffer dataBuffer;
        BufferedImage img;
        boolean jpeg = PreviewTextures.jpeg(data);
        if (f <= 1 && !jpeg) {
            return NativeImage.read((InputStream)new ByteArrayInputStream(data));
        }
        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(jpeg ? "jpeg" : "png");
        if (!readers.hasNext()) {
            return NativeImage.read((InputStream)new ByteArrayInputStream(data));
        }
        ImageReader reader = readers.next();
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(data));){
            reader.setInput(iis);
            ImageReadParam param = reader.getDefaultReadParam();
            if (f > 1) {
                param.setSourceSubsampling(f, f, 0, 0);
            }
            img = reader.read(0, param);
        }
        finally {
            reader.dispose();
        }
        NativeImage out = new NativeImage(img.getWidth(), img.getHeight(), false);
        if (jpeg && (dataBuffer = img.getRaster().getDataBuffer()) instanceof DataBufferByte) {
            DataBufferByte bytes = (DataBufferByte)dataBuffer;
            if (img.getRaster().getNumBands() == 3 && img.getType() == 5) {
                byte[] b = bytes.getData();
                int i = 0;
                for (int y = 0; y < img.getHeight(); ++y) {
                    int x = 0;
                    while (x < img.getWidth()) {
                        out.setPixel(x, y, 0xFF000000 | (b[i + 2] & 0xFF) << 16 | (b[i + 1] & 0xFF) << 8 | b[i] & 0xFF);
                        ++x;
                        i += 3;
                    }
                }
                return out;
            }
        }
        for (int y = 0; y < img.getHeight(); ++y) {
            for (int x = 0; x < img.getWidth(); ++x) {
                out.setPixel(x, y, img.getRGB(x, y));
            }
        }
        return out;
    }

    private static NativeImage skyCrop(NativeImage src) {
        int sy;
        int sx;
        int size;
        int h;
        int w = src.getWidth();
        if (w * 2 == (h = src.getHeight()) * 3) {
            sx = size = w / 3;
            sy = h / 2;
        } else {
            size = Math.min(w, h);
            sx = (w - size) / 2;
            sy = (h - size) / 2;
        }
        int target = Math.min(128, size);
        NativeImage out = new NativeImage(target, target, false);
        float step = (float)size / (float)target;
        int samples = Math.max(1, Math.min(4, (int)step));
        for (int y = 0; y < target; ++y) {
            for (int x = 0; x < target; ++x) {
                long a = 0L;
                long r = 0L;
                long g = 0L;
                long b = 0L;
                for (int j = 0; j < samples; ++j) {
                    for (int i = 0; i < samples; ++i) {
                        int px = sx + (int)(((float)x + ((float)i + 0.5f) / (float)samples) * step);
                        int py = sy + (int)(((float)y + ((float)j + 0.5f) / (float)samples) * step);
                        int c = src.getPixel(Math.min(w - 1, px), Math.min(h - 1, py));
                        int ca = c >>> 24;
                        a += (long)ca;
                        r += (long)((c >> 16 & 0xFF) * ca);
                        g += (long)((c >> 8 & 0xFF) * ca);
                        b += (long)((c & 0xFF) * ca);
                    }
                }
                int n = samples * samples;
                int alpha = (int)(a / (long)n);
                int color = a == 0L ? 0 : (int)(r / a) << 16 | (int)(g / a) << 8 | (int)(b / a);
                out.setPixel(x, y, alpha << 24 | color);
            }
        }
        src.close();
        return out;
    }

    private PreviewTextures() {
    }

    private static interface Loader {
        public NativeImage load() throws IOException;
    }

    public record Lookup(State state, Tex tex) {
        static final Lookup LOADING = new Lookup(State.LOADING, null);
        static final Lookup MISSING = new Lookup(State.MISSING, null);

        public boolean ready() {
            return this.state == State.READY;
        }

        public boolean loading() {
            return this.state == State.LOADING;
        }
    }

    public static enum State {
        LOADING,
        MISSING,
        READY;

    }

    public record Tex(Identifier id, int width, int height) {
        public int frames() {
            return this.height > this.width && this.height % this.width == 0 ? this.height / this.width : 1;
        }
    }
}
