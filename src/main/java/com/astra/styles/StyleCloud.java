package com.astra.styles;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Style Cloud: the list of item, block and sky styles that are published in a public GitHub repository
 * (the same one his mod reads). Only reads: the list and the previews are fetched, a style is downloaded the first
 * time it is turned on, checked by its SHA-256 and cut down to textures of its category.
 */
public final class StyleCloud {
    // Through Astra's backend (it keeps a copy, so the list and packs still load when the source is slow).
    private static final String[] MIRRORS = {
        com.astra.Backend.URL + "/api/sc/",
    };
    private static final String PREFIX = "astra_style_";
    private static final long MAX_PACK = 95L * 1024 * 1024;
    private static final long MAX_PREVIEW = 2L * 1024 * 1024;
    private static final Pattern ID = Pattern.compile("^[a-z][a-z0-9]{1,15}_[a-z0-9_]{1,40}$");
    private static final Pattern SHA = Pattern.compile("^[0-9a-f]{64}$");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
        .followRedirects(HttpClient.Redirect.NORMAL).build();

    public record Style(String id, String category, String name, String sha256, long size, boolean preview) {
        String file() {
            return PREFIX + this.id + ".zip";
        }

        String packId() {
            return "file/" + this.file();
        }
    }

    private static volatile List<Style> styles;
    private static volatile boolean loading;
    private static volatile String error;
    private static long lastFetch;
    private static final Set<String> BUSY = ConcurrentHashMap.newKeySet();
    private static final Map<String, Identifier> PREVIEWS = new ConcurrentHashMap<>();
    private static final Set<String> PREVIEW_TRIED = ConcurrentHashMap.newKeySet();

   /** Low Memory Mode: lets go of every picture (they load again when needed). Game thread. */
   public static void freeMemory() {
      var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
      PREVIEWS.values().forEach(tm::release);
      PREVIEWS.clear();
      PREVIEW_PIXELS.values().forEach(NativeImage::close);
      PREVIEW_PIXELS.clear();
      PREVIEW_TRIED.clear();
      synchronized (LIVE) {
         LIVE.clear();
         liveBytes = 0L;
      }
      LIVE_FAILED.clear();
   }
    private static final Map<String, NativeImage> PREVIEW_PIXELS = new ConcurrentHashMap<>();

    private StyleCloud() {
    }

    private static boolean oldDropped;

    private static Path dir() {
        Path astra = FabricLoader.getInstance().getConfigDir().resolve("astra");
        if (!oldDropped) {
            oldDropped = true;
            // The old cloud copy held styles that were not Astra's own: remove it once.
            Path old = astra.resolve("style_cloud");
            if (java.nio.file.Files.isDirectory(old)) {
                try (var walk = java.nio.file.Files.walk(old)) {
                    walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                } catch (java.io.IOException ignored) {
                }
            }
        }
        return astra.resolve("cloud_styles");
    }

    public static List<Style> styles() {
        return styles;
    }

    public static boolean loading() {
        return loading;
    }

    public static String error() {
        return error;
    }

    public static boolean busy(Style s) {
        return BUSY.contains(s.id());
    }

    public static List<String> categories() {
        List<Style> list = styles;
        Set<String> out = new LinkedHashSet<>();
        if (list != null) {
            for (Style s : list) {
                out.add(s.category());
            }
        }

        return new ArrayList<>(out);
    }

    // ------------------------------------------------------------------ network

    private static HttpResponse<byte[]> bytes(String path, Duration timeout) {
        HttpResponse<byte[]> last = null;
        for (String base : MIRRORS) {
            try {
                HttpRequest r = HttpRequest.newBuilder(URI.create(base + path)).header("User-Agent", "astra-client").timeout(timeout).GET().build();
                HttpResponse<byte[]> resp = HTTP.send(r, HttpResponse.BodyHandlers.ofByteArray());
                last = resp;
                if (resp.statusCode() == 200) {
                    return resp;
                }
            } catch (Exception e) {
                // next mirror
            }
        }

        return last;
    }

    /** Fetches the list (at most once a minute). */
    public static void refresh(boolean force) {
        long now = System.currentTimeMillis();
        if (loading || !force && styles != null && now - lastFetch < 60_000L) {
            return;
        }

        loading = true;
        error = null;
        CompletableFuture.runAsync(() -> {
            try {
                HttpResponse<byte[]> resp = bytes("index.json", Duration.ofSeconds(20));
                if (resp == null || resp.statusCode() != 200) {
                    error = "Can't reach the style list";
                    return;
                }

                JsonArray arr = JsonParser.parseString(new String(resp.body(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("styles");
                List<Style> out = new ArrayList<>();
                for (JsonElement e : arr) {
                    JsonObject o = e.getAsJsonObject();
                    String id = str(o, "id");
                    String cat = str(o, "category");
                    String sha = str(o, "sha256");
                    if (id == null || cat == null || sha == null || !ID.matcher(id).matches() || !SHA.matcher(sha).matches() || !o.has("size")) {
                        continue;
                    }

                    String name = str(o, "name");
                    boolean prev = ("previews/" + id + ".png").equals(str(o, "preview"));
                    out.add(new Style(id, cat, name == null ? id : name.trim(), sha, o.get("size").getAsLong(), prev));
                }

                styles = out;
                lastFetch = System.currentTimeMillis();
            } catch (Exception e) {
                error = "The style list couldn't be read";
                com.astra.AstraClient.LOGGER.warn("Style cloud list: {}", e.toString());
            } finally {
                loading = false;
            }
        });
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : null;
    }

    // ------------------------------------------------------------------ previews

    /** The preview picture, or null while it is loading (it is fetched in the background). */
    public static Identifier preview(Style s) {
        Identifier id = PREVIEWS.get(s.id());
        if (id != null) {
            return id;
        }

        NativeImage px = PREVIEW_PIXELS.remove(s.id());
        if (px != null) {
            Identifier made = Identifier.fromNamespaceAndPath("astra", "style_cloud/" + s.id());
            Minecraft.getInstance().getTextureManager().register(made, new DynamicTexture(() -> "style " + s.id(), px));
            PREVIEWS.put(s.id(), made);
            return made;
        }

        if (s.preview() && PREVIEW_TRIED.add(s.id())) {
            CompletableFuture.runAsync(() -> {
                try {
                    Path cached = dir().resolve("previews").resolve(s.id() + ".png");
                    byte[] data;
                    if (Files.isRegularFile(cached) && Files.size(cached) < MAX_PREVIEW) {
                        data = Files.readAllBytes(cached);
                    } else {
                        HttpResponse<byte[]> r = bytes("previews/" + s.id() + ".png", Duration.ofSeconds(20));
                        if (r == null || r.statusCode() != 200 || r.body().length > MAX_PREVIEW) {
                            return;
                        }

                        data = r.body();
                        Files.createDirectories(cached.getParent());
                        Files.write(cached, data);
                    }

                    PREVIEW_PIXELS.put(s.id(), NativeImage.read(data));
                } catch (Exception e) {
                    // no picture, the row just has none
                }
            });
        }

        return null;
    }

    // ------------------------------------------------------------------ live card previews

    /**
     * Styles up to this size are drawn live on their cards, by the same card preview renderer as every other style
     * (docs/previews.md): their file is read into memory only (never written to disk) while their card shows.
     */
    private static final long LIVE_MAX = 2L * 1024 * 1024;
    /** At most this much of such files stays in memory (the least recently used go first). */
    private static final long LIVE_KEEP = 24L * 1024 * 1024;
    private static final java.util.LinkedHashMap<String, byte[]> LIVE = new java.util.LinkedHashMap<>(16, 0.75F, true);
    private static long liveBytes;
    private static final Map<String, CompletableFuture<byte[]>> LIVE_LOADING = new ConcurrentHashMap<>();
    private static final Set<String> LIVE_FAILED = ConcurrentHashMap.newKeySet();

    /** True: this cloud style's card is drawn live from its textures; false: it shows the server's picture. */
    public static boolean livePreview(Style s) {
        return s != null && s.size() > 0 && s.size() <= LIVE_MAX && !"sky".equals(s.category()) && !LIVE_FAILED.contains(s.id());
    }

    /** True once this style's file is in memory (reading from it won't wait for the network). */
    public static boolean previewReady(Style s) {
        synchronized (LIVE) {
            return LIVE.containsKey(s.id());
        }
    }

    /** Starts reading this style's file into memory (if it isn't there or on its way yet). */
    public static void prefetchPreview(Style s) {
        if (livePreview(s)) {
            fetchLive(s);
        }
    }

    private static CompletableFuture<byte[]> fetchLive(Style s) {
        synchronized (LIVE) {
            byte[] have = LIVE.get(s.id());
            if (have != null) {
                return CompletableFuture.completedFuture(have);
            }
        }

        return LIVE_LOADING.computeIfAbsent(s.id(), key -> CompletableFuture.supplyAsync(() -> {
            try {
                HttpResponse<byte[]> r = bytes("packs/" + s.id() + ".zip", Duration.ofSeconds(30));
                if (r == null || r.statusCode() != 200 || r.body().length != s.size() || !sha(r.body()).equals(s.sha256())) {
                    LIVE_FAILED.add(s.id());
                    return null;
                }

                byte[] data = r.body();
                synchronized (LIVE) {
                    LIVE.put(s.id(), data);
                    liveBytes += data.length;
                    java.util.Iterator<Map.Entry<String, byte[]>> it = LIVE.entrySet().iterator();
                    while (liveBytes > LIVE_KEEP && it.hasNext()) {
                        Map.Entry<String, byte[]> eldest = it.next();
                        if (eldest.getKey().equals(s.id())) {
                            break;
                        }

                        liveBytes -= eldest.getValue().length;
                        it.remove();
                    }
                }

                return data;
            } catch (Exception e) {
                LIVE_FAILED.add(s.id());
                return null;
            } finally {
                LIVE_LOADING.remove(s.id());
            }
        }));
    }

    /**
     * One file (e.g. assets/minecraft/textures/item/totem_of_undying.png) of a cloud style, for its live card preview,
     * or null. Waits for the download: only call it from a preview loader thread, never the render thread.
     */
    public static byte[] previewFile(Style s, String path) {
        if (!livePreview(s) && !previewReady(s)) {
            return null;
        }

        byte[] zip;
        try {
            zip = fetchLive(s).get(40L, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            return null;
        }

        if (zip == null || path == null) {
            return null;
        }

        String want = path.replace('\\', '/');
        try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip))) {
            java.util.zip.ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                if (name.startsWith("./")) {
                    name = name.substring(2);
                }

                if (!entry.isDirectory() && name.equals(want)) {
                    // a picture or model of a style is never this big: a broken or hostile file stops here
                    return in.readNBytes(8 * 1024 * 1024);
                }
            }
        } catch (IOException e) {
            // a broken file: the card shows the style's picture instead next time
            LIVE_FAILED.add(s.id());
        }

        return null;
    }

    // ------------------------------------------------------------------ in the style lists

    /** Downloaded cloud looks: their textures show up in Astra's style lists like any pack. */
    private static Path looks;

    public static Path looksDir() {
        // Asked for every card of every frame: made once.
        Path p = looks;
        if (p == null) {
            looks = p = dir().resolve("looks");
        }
        return p;
    }

    /** The downloaded looks' file names, read from disk at most every 2 seconds (not per card per frame). */
    private static volatile java.util.Set<String> have = java.util.Set.of();
    private static volatile long haveAt;

    private static java.util.Set<String> have() {
        long now = System.currentTimeMillis();
        if (now - haveAt > 2000L) {
            haveAt = now;
            java.util.Set<String> names = new java.util.HashSet<>();
            try (var list = Files.list(looksDir())) {
                list.forEach(f -> names.add(f.getFileName().toString()));
            } catch (Exception ignored) {
            }
            have = names;
        }
        return have;
    }

    public static String lookFile(Style s) {
        String n = (s.name() + " - " + s.category()).replaceAll("[^A-Za-z0-9 .+\\-()\\[\\]&']", "_").trim();
        return n + ".zip";
    }

    public static boolean hasLook(Style s) {
        return have().contains(lookFile(s));
    }

    /** The cloud style a downloaded look came from (for its preview), or null. */
    public static Style ofLookFile(String fileName) {
        List<Style> list = styles;
        if (list != null) {
            for (Style s : list) {
                if (lookFile(s).equals(fileName)) {
                    return s;
                }
            }
        }

        return null;
    }

    public static List<com.astra.ExternalPack> looks() {
        return com.astra.ExternalPack.scan(looksDir());
    }

    /** Which of Astra's style lists a cloud category belongs to (null = only in the Style Cloud list). */
    public static com.astra.Category categoryOf(String cloud) {
        return switch (cloud) {
            case "crystal" -> com.astra.Category.END_CRYSTAL;
            case "anchor" -> com.astra.Category.RESPAWN_ANCHOR;
            case "totem" -> com.astra.Category.TOTEM;
            case "pearl" -> com.astra.Category.ENDER_PEARL;
            case "gap" -> com.astra.Category.GOLDEN_APPLE;
            case "obsidian" -> com.astra.Category.OBSIDIAN;
            case "glowstone" -> com.astra.Category.GLOWSTONE;
            case "cobweb" -> com.astra.Category.COBWEB;
            case "fire" -> com.astra.Category.FIRE;
            case "sky" -> com.astra.Category.SKY;
            case "crosshair" -> com.astra.Category.CROSSHAIR;
            case "shield" -> com.astra.Category.SHIELD;
            case "sword" -> com.astra.Category.NETHERITE_SWORD;
            case "pickaxe" -> com.astra.Category.NETHERITE_PICKAXE;
            case "axe" -> com.astra.Category.NETHERITE_AXE;
            case "mace" -> com.astra.Category.MACE;
            case "armor" -> com.astra.Category.NETHERITE_CHESTPLATE;
            case "elytra" -> com.astra.Category.ELYTRA;
            case "windcharge" -> com.astra.Category.WIND_CHARGE;
            case "xpbottle" -> com.astra.Category.XP_BOTTLE;
            case "tntcart" -> com.astra.Category.TNT_MINECART;
            case "rails" -> com.astra.Category.RAILS;
            case "hearts" -> com.astra.Category.HEARTS;
            case "hotbar" -> com.astra.Category.HOTBAR;
            case "inventory" -> com.astra.Category.GUI;
            case "font" -> com.astra.Category.FONT;
            case "spear" -> com.astra.Category.SPEARS;
            case "trident" -> com.astra.Category.TRIDENT;
            case "deepslate" -> com.astra.Category.DEEPSLATE;
            case "stone" -> com.astra.Category.STONE;
            default -> null;
        };
    }

    /** Every style list a cloud style can land in (a sword pack has the diamond and netherite sword ...). */
    public static List<com.astra.Category> categoriesOf(String cloud) {
        return switch (cloud) {
            case "sword" -> List.of(com.astra.Category.NETHERITE_SWORD, com.astra.Category.DIAMOND_SWORD);
            case "pickaxe" -> List.of(com.astra.Category.NETHERITE_PICKAXE, com.astra.Category.DIAMOND_PICKAXE);
            case "axe" -> List.of(com.astra.Category.NETHERITE_AXE, com.astra.Category.DIAMOND_AXE);
            case "spear" -> List.of(com.astra.Category.SPEARS, com.astra.Category.NETHERITE_SPEAR, com.astra.Category.DIAMOND_SPEAR);
            case "armor" -> List.of(
                com.astra.Category.NETHERITE_HELMET, com.astra.Category.NETHERITE_CHESTPLATE, com.astra.Category.NETHERITE_LEGGINGS, com.astra.Category.NETHERITE_BOOTS,
                com.astra.Category.DIAMOND_HELMET, com.astra.Category.DIAMOND_CHESTPLATE, com.astra.Category.DIAMOND_LEGGINGS, com.astra.Category.DIAMOND_BOOTS);
            case "hearts" -> List.of(com.astra.Category.HEARTS, com.astra.Category.HUNGER);
            default -> {
                com.astra.Category one = categoryOf(cloud);
                yield one == null ? List.of() : List.of(one);
            }
        };
    }

    /** Cloud styles for this list that aren't downloaded yet (shown as CLOUD cards after the others). */
    private static final java.util.Map<com.astra.Category, Object[]> MISSING = new java.util.concurrent.ConcurrentHashMap<>();

    public static List<Style> missingFor(com.astra.Category c) {
        List<Style> out = new ArrayList<>();
        List<Style> list = styles;
        if (list == null) {
            refresh(false);
            return out;
        }

        // Same answer until the style list or the downloaded looks change: not 700 checks every frame.
        java.util.Set<String> now = have();
        Object[] cached = MISSING.get(c);
        if (cached != null && cached[0] == list && cached[1] == now) {
            @SuppressWarnings("unchecked")
            List<Style> l = (List<Style>)cached[2];
            return l;
        }

        for (Style s : list) {
            if (categoriesOf(s.category()).contains(c) && !now.contains(lookFile(s))) {
                out.add(s);
            }
        }

        MISSING.put(c, new Object[]{list, now, out});
        return out;
    }

    /** Downloads a look into the style lists; done(true) on the render thread when it's there. */
    public static void downloadLook(Style s, java.util.function.Consumer<Boolean> done) {
        if (!BUSY.add(s.id())) {
            return;
        }

        haveAt = 0L;
        CompletableFuture.supplyAsync(() -> fetchTo(s, looksDir().resolve(lookFile(s)))).whenComplete((ok, e) -> Minecraft.getInstance().execute(() -> {
            BUSY.remove(s.id());
            haveAt = 0L;
            boolean good = e == null && Boolean.TRUE.equals(ok);
            error = good ? null : "Couldn't download " + s.name();
            done.accept(good);
        }));
    }

    private static boolean fetchTo(Style s, Path target) {
        try {
            HttpResponse<byte[]> r = bytes("packs/" + s.id() + ".zip", Duration.ofMinutes(3));
            if (r == null || r.statusCode() != 200 || r.body().length != s.size() || s.size() > MAX_PACK || !sha(r.body()).equals(s.sha256())) {
                return false;
            }

            Path raw = Files.createTempFile("astra-look-", ".zip");
            Path cut = Files.createTempFile("astra-look-cut-", ".zip");
            try {
                Files.write(raw, r.body());
                if (!copyTexturesOnly(raw, cut, s.category())) {
                    return false;
                }

                Files.createDirectories(target.getParent());
                Files.move(cut, target, StandardCopyOption.REPLACE_EXISTING);
                return true;
            } finally {
                Files.deleteIfExists(raw);
                Files.deleteIfExists(cut);
            }
        } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Style {}: {}", s.id(), e.toString());
            return false;
        }
    }

    /** A cloud style in a style list before it's downloaded: the preview, a click downloads it. */
    public static final class CloudVariant extends com.astra.Variant {
        public final Style style;

        public CloudVariant(Style style) {
            super("cloud:" + style.id(), style.name(), "Built-in style");
            this.style = style;
        }

        @Override
        public NativeImage loadImage(com.astra.Category.Target target) throws IOException {
            throw new IOException("not downloaded yet");
        }
    }

    // ------------------------------------------------------------------ apply

    private static Path packFile(Style s) {
        return Minecraft.getInstance().getResourcePackDirectory().resolve(s.file());
    }

    public static boolean on(Style s) {
        return Minecraft.getInstance().options.resourcePacks.contains(s.packId());
    }

    /** Turns a style on (downloading it the first time) or off, then reloads quietly. */
    public static void toggle(Style s) {
        if (!BUSY.add(s.id())) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean turnOn = !on(s);
        CompletableFuture.supplyAsync(() -> !turnOn || ensure(s)).whenComplete((ok, e) -> mc.execute(() -> {
            BUSY.remove(s.id());
            if (e != null || !Boolean.TRUE.equals(ok)) {
                error = "Couldn't download " + s.name();
                return;
            }

            error = null;
            setSelected(mc, s, turnOn);
        }));
    }

    private static void setSelected(Minecraft mc, Style s, boolean turnOn) {
        PackRepository repo = mc.getResourcePackRepository();
        repo.reload();
        List<String> ids = new ArrayList<>(repo.getSelectedIds());
        ids.remove(s.packId());
        if (turnOn) {
            // Same category = same textures: only one style of a category at a time.
            for (Style other : styles == null ? List.<Style>of() : styles) {
                if (other != s && other.category().equals(s.category())) {
                    ids.remove(other.packId());
                }
            }

            // Above the player's packs, below the server's required packs and Astra's own pack.
            int at = ids.size();
            for (int i = 0; i < ids.size(); i++) {
                String p = ids.get(i);
                if (p.equals("file/astra") || p.startsWith("server")) {
                    at = i;
                    break;
                }
            }

            ids.add(at, s.packId());
        }

        if (turnOn && !repo.isAvailable(s.packId())) {
            error = "Minecraft didn't find " + s.name();
            return;
        }

        com.astra.QuietReload.begin();
        repo.setSelected(ids);
        mc.options.updateResourcePacks(repo);
    }

    private static boolean ensure(Style s) {
        Path target = packFile(s);
        Path marker = dir().resolve("packs").resolve(s.id() + ".sha");
        try {
            if (Files.isRegularFile(target) && Files.isRegularFile(marker) && Files.readString(marker).trim().equals(s.sha256())) {
                return true;
            }

            HttpResponse<byte[]> r = bytes("packs/" + s.id() + ".zip", Duration.ofMinutes(3));
            if (r == null || r.statusCode() != 200 || r.body().length != s.size() || s.size() > MAX_PACK) {
                return false;
            }

            if (!sha(r.body()).equals(s.sha256())) {
                com.astra.AstraClient.LOGGER.warn("Style {}: checksum does not match, ignored", s.id());
                return false;
            }

            Path raw = Files.createTempFile("astra-style-", ".zip");
            Path cut = Files.createTempFile("astra-style-cut-", ".zip");
            try {
                Files.write(raw, r.body());
                if (!copyTexturesOnly(raw, cut, s.category())) {
                    return false;
                }

                Files.createDirectories(target.getParent());
                Files.move(cut, target, StandardCopyOption.REPLACE_EXISTING);
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, s.sha256());
                return true;
            } finally {
                Files.deleteIfExists(raw);
                Files.deleteIfExists(cut);
            }
        } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Style {}: {}", s.id(), e.toString());
            return false;
        }
    }

    /** Keeps only textures and models (a resource pack never needs anything else). */
    private static boolean copyTexturesOnly(Path source, Path destination, String category) throws IOException {
        long unpacked = 0;
        int kept = 0;
        byte[] buffer = new byte[64 * 1024];
        try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(Files.newInputStream(source));
             java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(Files.newOutputStream(destination))) {
            java.util.zip.ZipEntry entry;
            Set<String> seen = new HashSet<>();
            while ((entry = in.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                if (entry.isDirectory() || name.startsWith("/") || name.contains("..") || !seen.add(name)) {
                    continue;
                }

                boolean allowed = "sky".equals(category) ? name.startsWith("assets/minecraft/optifine/sky/") : name.startsWith("assets/") || name.equals("pack.png");
                if (!allowed) {
                    continue;
                }

                out.putNextEntry(new java.util.zip.ZipEntry(name));
                int read;
                while ((read = in.read(buffer)) > 0) {
                    unpacked += read;
                    if (unpacked > 400L * 1024 * 1024) {
                        return false;
                    }

                    out.write(buffer, 0, read);
                }

                out.closeEntry();
                kept++;
            }

            out.putNextEntry(new java.util.zip.ZipEntry("pack.mcmeta"));
            out.write("{\"pack\": {\"description\": \"Astra Style Cloud style\", \"pack_format\": 75, \"min_format\": 65, \"max_format\": 9999}}\n".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }

        return kept > 0;
    }

    private static String sha(byte[] data) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : d) {
            sb.append(String.format("%02x", b));
        }

        return sb.toString();
    }
}
