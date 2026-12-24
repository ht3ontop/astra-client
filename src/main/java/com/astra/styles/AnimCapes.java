package com.astra.styles;

import com.astra.AstraClient;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * the animated capes (Crimson, Vortex, Great Wave ...): 36 pictures of the cape's outside each, downloaded once as a
 * zip from Astra's server (/api/sc/capes/, checked against its SHA-256), then played at 12 pictures a second on an HD cape sheet.
 * Only capes someone is wearing or looking at are animated.
 */
public final class AnimCapes {
   /** The sheet is the 64x32 cape layout times K; the outside (10x16) becomes 80x128 pixels. */
   private static final int K = 8;
   public static final int SHEET = 64 * K;
   private static final int FW = 10 * K;
   private static final int FH = 16 * K;
   private static final int FPS_MS = 1000 / 12;
   private static final String[] MIRRORS = {
      com.astra.Backend.URL + "/api/sc/capes/",
   };
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();

   private static final class Cape {
      final DynamicTexture tex;
      final Identifier id;
      final int[][] frames;
      int shown = -1;
      long lastUsed;

      Cape(DynamicTexture tex, Identifier id, int[][] frames) {
         this.tex = tex;
         this.id = id;
         this.frames = frames;
      }
   }

   private static final Map<String, Cape> READY = new ConcurrentHashMap<>();
   private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
   private static final Map<String, Long> FAILED = new ConcurrentHashMap<>();
   /**
    * Downloads and decodes run here, not in the shared common pool: 17 capes downloading at once (up to two
    * minutes each) used to block every other common-pool task in the game.
    */
   private static final java.util.concurrent.ExecutorService LOADER = java.util.concurrent.Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "Astra animated cape");
      t.setDaemon(true);
      t.setPriority(Thread.NORM_PRIORITY - 1);
      return t;
   });

   private AnimCapes() {
   }

   private static final java.util.regex.Pattern KEY = java.util.regex.Pattern.compile("[a-z0-9_]{1,40}");
   private static final java.util.regex.Pattern SHA = java.util.regex.Pattern.compile("[0-9a-f]{64}");

   /** Only a plain cape name and a SHA-256 from the cosmetics list: anything else is never asked for. */
   public static boolean is(com.astra.Cosmetics.Cosmetic c) {
      return c != null && isData(c.data());
   }

   public static boolean isData(com.google.gson.JsonObject d) {
      try {
         return d != null && d.has("anim_cape") && KEY.matcher(d.get("anim_cape").getAsString()).matches()
            && d.has("sha256") && SHA.matcher(d.get("sha256").getAsString()).matches() && d.has("size");
      } catch (Exception e) {
         return false;
      }
   }

   private static Path folder(String key) {
      return FabricLoader.getInstance().getConfigDir().resolve("astra/anim_capes").resolve(key);
   }

   /** The cape's texture, or null while it downloads (the first time) or loads. */
   public static Identifier texture(com.astra.Cosmetics.Cosmetic c) {
      String key = c.data().get("anim_cape").getAsString();
      Cape cape = READY.get(key);
      if (cape != null) {
         cape.lastUsed = System.currentTimeMillis();
         return cape.id;
      }

      Long failed = FAILED.get(key);
      if (failed != null && System.currentTimeMillis() - failed < 30000L) {
         return null;
      }

      if (LOADING.add(key)) {
         String sha = c.data().get("sha256").getAsString();
         long size = c.data().get("size").getAsLong();
         CompletableFuture.supplyAsync(() -> load(key, sha, size), LOADER).whenComplete((frames, err) -> Minecraft.getInstance().execute(() -> {
            LOADING.remove(key);
            if (err != null || frames == null) {
               FAILED.put(key, System.currentTimeMillis());
               AstraClient.LOGGER.warn("Couldn't load the cape {}: {}", key, err == null ? "no frames" : err.toString());
               return;
            }

            NativeImage img = new NativeImage(SHEET, SHEET / 2, true);
            DynamicTexture tex = com.astra.compat.Gui.dynamicTexture("anim cape " + key, img);
            Identifier id = Identifier.fromNamespaceAndPath("astra", "cosmetics/anim_cape_" + key);
            Minecraft.getInstance().getTextureManager().register(id, tex);
            Cape made = new Cape(tex, id, frames);
            paint(made, 0, true);
            READY.put(key, made);
         }));
      }

      return null;
   }

   /** Client tick: next picture for the capes drawn in the last seconds. */
   public static void tick() {
      long now = System.currentTimeMillis();
      int frame = (int)(now / FPS_MS);
      for (Cape c : READY.values()) {
         if (now - c.lastUsed > 3000L) {
            continue;
         }

         int f = frame % c.frames.length;
         if (f != c.shown) {
            paint(c, f, false);
         }
      }
   }

   /** Puts picture f on the outside of the cape; the inside, edges and elytra get its darker average colour. */
   private static void paint(Cape c, int f, boolean all) {
      NativeImage img = c.tex.getPixels();
      if (img == null) {
         return;
      }

      int[] px = c.frames[f];
      for (int y = 0; y < FH; y++) {
         for (int x = 0; x < FW; x++) {
            com.astra.compat.Gui.setPx(img, K + x, K + y, px[y * FW + x]);
         }
      }

      if (all) {
         long r = 0, g = 0, b = 0;
         for (int p : px) {
            r += p >> 16 & 255;
            g += p >> 8 & 255;
            b += p & 255;
         }
         int n = px.length;
         int dark = 0xFF000000 | (int)(r / n * 0.55) << 16 | (int)(g / n * 0.55) << 8 | (int)(b / n * 0.55);
         int w = img.getWidth();
         int h = img.getHeight();
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               boolean outside = x >= K && x < K + FW && y >= K && y < K + FH;
               if (!outside) {
                  com.astra.compat.Gui.setPx(img, x, y, dark);
               }
            }
         }
      }

      c.shown = f;
      c.tex.upload();
   }

   /** The 36 pictures, scaled to the cape's outside (downloaded and checked the first time). */
   private static int[][] load(String key, String sha256, long size) {
      Path dir = folder(key);
      try {
         Path marker = dir.resolve("sha256");
         if (!Files.isRegularFile(marker) || !Files.readString(marker).trim().equals(sha256)) {
            download(key, sha256, size, dir);
         }

         java.util.List<int[]> out = new java.util.ArrayList<>();
         for (int i = 0; i < 100; i++) {
            Path f = dir.resolve(String.format("f%02d.jpg", i));
            if (!Files.isRegularFile(f)) {
               break;
            }
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(f.toFile());
            if (src == null) {
               break;
            }
            out.add(scale(src));
         }
         return out.isEmpty() ? null : out.toArray(new int[0][]);
      } catch (Exception e) {
         throw new IllegalStateException(e.toString(), e);
      }
   }

   /** Area-averaged down to 80x128 (smooth, no jagged pixels), as ARGB (NativeImage.setPixel). */
   private static int[] scale(java.awt.image.BufferedImage src) {
      int sw = src.getWidth();
      int sh = src.getHeight();
      int[] out = new int[FW * FH];
      for (int y = 0; y < FH; y++) {
         int y0 = y * sh / FH;
         int y1 = Math.max(y0 + 1, (y + 1) * sh / FH);
         for (int x = 0; x < FW; x++) {
            int x0 = x * sw / FW;
            int x1 = Math.max(x0 + 1, (x + 1) * sw / FW);
            long r = 0, g = 0, b = 0;
            int n = 0;
            for (int yy = y0; yy < y1; yy++) {
               for (int xx = x0; xx < x1; xx++) {
                  int p = src.getRGB(xx, yy);
                  r += p >> 16 & 255;
                  g += p >> 8 & 255;
                  b += p & 255;
                  n++;
               }
            }
            out[y * FW + x] = 0xFF000000 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
         }
      }
      return out;
   }

   private static void download(String key, String sha256, long size, Path dir) throws Exception {
      byte[] zip = null;
      for (String base : MIRRORS) {
         try {
            HttpResponse<byte[]> r = HTTP.send(HttpRequest.newBuilder(URI.create(base + key + ".zip")).timeout(Duration.ofMinutes(2)).GET().build(),
               HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() == 200 && r.body().length == size && HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(r.body())).equals(sha256)) {
               zip = r.body();
               break;
            }
         } catch (Exception ignored) {
         }
      }

      if (zip == null) {
         throw new IllegalStateException("download failed or file changed");
      }

      Files.createDirectories(dir);
      int kept = 0;
      try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
         ZipEntry e;
         while ((e = in.getNextEntry()) != null) {
            String name = e.getName();
            // Only the plain picture names: nothing else from the zip ever touches the disk.
            if (!e.isDirectory() && name.matches("f[0-9]{2}\\.jpg")) {
               Files.write(dir.resolve(name), in.readNBytes(4 * 1024 * 1024));
               kept++;
            }
         }
      }

      if (kept == 0) {
         throw new IllegalStateException("no pictures in the download");
      }
      Files.writeString(dir.resolve("sha256"), sha256);
   }
}
