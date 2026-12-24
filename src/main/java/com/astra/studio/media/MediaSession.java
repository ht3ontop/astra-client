package com.astra.studio.media;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MediaSession {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   public static final Identifier COVER = Identifier.fromNamespaceAndPath("astrax", "media_cover");
   private static volatile float volumeLevel = -1.0F;
   private static volatile String volumeApp = "";
   private static volatile int volumeSeq;
   private static final List<String> queued = new ArrayList<>();
   private static float queuedVolume;
   private static long queuedAt;
   private static volatile List<MediaSession.Track> tracks = List.of();
   private static volatile long lastLine;
   /** The background reader (Windows media sessions through WinRT, in-process), null while off. */
   private static volatile Thread worker;
   private static volatile boolean workerRun;
   private static final java.util.concurrent.ConcurrentLinkedQueue<String> pending = new java.util.concurrent.ConcurrentLinkedQueue<>();
   private static long lastStart;
   private static volatile boolean failedForGood;
   private static volatile boolean starting;
   private static volatile long startedAt;
   private static int quickFails;
   private static String coverLoaded = "";
   private static String coverLoading = "";
   private static volatile boolean coverReady;
   private static volatile int coverColor = -14829228;
   private static final boolean TEST_RUN = System.getProperty("astrax.devshot") != null || prodTestDir();

   public static String appName(String app) {
      String a = app == null ? "" : app;
      int bang = a.indexOf(33);
      if (bang >= 0) {
         a = a.substring(0, bang);
      }

      if (a.toLowerCase(Locale.ROOT).endsWith(".exe")) {
         a = a.substring(0, a.length() - 4);
      }

      int dot = a.lastIndexOf(46);
      if (dot >= 0 && dot < a.length() - 1) {
         a = a.substring(dot + 1);
      }

      int us = a.indexOf(95);
      if (us > 0) {
         a = a.substring(0, us);
      }

      if (a.toLowerCase(Locale.ROOT).contains("spotify")) {
         return "Spotify";
      } else {
         return a.isEmpty() ? "?" : Character.toUpperCase(a.charAt(0)) + a.substring(1);
      }
   }

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   private static boolean prodTestDir() {
      Path name = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().getFileName();
      return name != null && name.toString().startsWith("run-prod-");
   }

   public static void tick(Minecraft client, boolean needed) {
      if (TEST_RUN) {
         needed = false;
      }

      if (needed && supported() && !failedForGood) {
         Thread w = worker;
         if (!starting && (w == null || !w.isAlive())) {
            long now = Util.getMillis();
            if (w != null) {
               quickFails = now - startedAt < 20000L ? quickFails + 1 : 0;
               if (quickFails == 3) {
                  LOGGER.warn("Music widget: the media reader keeps stopping, trying less often");
               }

               synchronized (MediaSession.class) {
                  if (worker == w) {
                     worker = null;
                  }
               }

               tracks = List.of();
            }

            long wait = Math.min(300000L, 8000L << Math.min(quickFails, 6));
            if (now - lastStart >= wait) {
               lastStart = now;
               starting = true;

               try {
                  start();
               } finally {
                  starting = false;
               }
            }
         } else {
            if (Util.getMillis() - lastLine > 5000L && !tracks.isEmpty()) {
               tracks = List.of();
            }

            flushQueued();
            MediaSession.Track t = chosen();
            String want = t == null ? "" : t.cover();
            if (!want.equals(coverLoaded) && !want.equals(coverLoading)) {
               loadCover(client, want);
            }
         }
      } else {
         if (!needed) {
            stop();
            quickFails = 0;
         }
      }
   }

   private static synchronized void start() {
      Path dir = FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("media");
      Path covers = dir.resolve("covers");

      workerRun = true;
      Thread t = new Thread(() -> run(covers), "Astra media");
      t.setDaemon(true);
      startedAt = Util.getMillis();
      worker = t;
      t.start();
   }

   /**
    * Reads Windows' media sessions every 0.4 s (what plays, where, the cover) and carries out the
    * play / next / previous / volume commands. Runs inside the game (JNA calls into Windows), stops
    * when the music widget is not needed.
    */
   private static void run(Path coverDir) {
      Map<String, String> covers = new HashMap<>();
      Map<String, Integer> coverTries = new HashMap<>();

      try {
         Files.createDirectories(coverDir);
         com.astra.win.Com.init();

         while (workerRun && worker == Thread.currentThread()) {
            String cmd;
            while ((cmd = pending.poll()) != null) {
               runCommand(cmd);
            }

            List<com.astra.win.WinMedia.Session> list = com.astra.win.WinMedia.sessions(s -> {
               String key = s.app() + "|" + s.title() + "|" + s.artist();
               String have = covers.get(key);
               return have == null || have.isEmpty() && coverTries.getOrDefault(key, 0) < 5;
            });
            if (!com.astra.win.WinMedia.supported()) {
               failedForGood = true;
               break;
            }

            long now = Util.getMillis();
            List<MediaSession.Track> out = new ArrayList<>();

            for (com.astra.win.WinMedia.Session s : list) {
               String key = s.app() + "|" + s.title() + "|" + s.artist();
               if (s.thumbnail() != null || !covers.containsKey(key)) {
                  coverTries.merge(key, 1, Integer::sum);
                  covers.put(key, s.thumbnail() == null ? "" : saveCover(coverDir, key, s.thumbnail()));
                  if (covers.size() > 64) {
                     covers.clear();
                     coverTries.clear();
                  }
               }

               out.add(
                  new MediaSession.Track(
                     s.app(), s.title(), s.artist(), s.album(), s.playing(), s.position(), s.duration(), s.current(), covers.getOrDefault(key, ""), now
                  )
               );
            }

            tracks = List.copyOf(out);
            lastLine = now;
            Thread.sleep(400L);
         }
      } catch (InterruptedException e) {
      } catch (Throwable e) {
         LOGGER.warn("Music widget: can't read the media sessions: {}", e.toString());
      }

      if (worker == Thread.currentThread()) {
         tracks = List.of();
      }
   }

   private static void runCommand(String line) {
      try {
         if (line.startsWith("vol|")) {
            // louder / quieter: "vol|0.050|Spotify.exe"
            String[] v = line.split("\\|", 3);
            float level = com.astra.win.WinAudio.change(v[2], Float.parseFloat(v[1]));
            volumeApp = v[2];
            volumeLevel = Math.round(level * 1000.0F) / 1000.0F;
            volumeSeq++;
         } else {
            String[] parts = line.split("\\|", 2);
            com.astra.win.WinMedia.command(parts[0], parts.length > 1 ? parts[1] : "");
         }
      } catch (Throwable e) {
         LOGGER.debug("Music widget command failed: {}", e.toString());
      }
   }

   /** The cover cut to a centred square, 128x128 PNG; the newest 12 are kept. Returns the file or "". */
   private static String saveCover(Path dir, String key, byte[] data) {
      try {
         BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
         if (img == null) {
            return "";
         }

         int size = Math.min(img.getWidth(), img.getHeight());
         BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
         Graphics2D g = out.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         int sx = (img.getWidth() - size) / 2;
         int sy = (img.getHeight() - size) / 2;
         g.drawImage(img, 0, 0, 128, 128, sx, sy, sx + size, sy + size, null);
         g.dispose();
         Path file = dir.resolve("cover_" + Math.abs(key.hashCode()) + ".png");
         ImageIO.write(out, "png", file.toFile());

         try (java.util.stream.Stream<Path> old = Files.list(dir)) {
            old.filter(p -> p.getFileName().toString().startsWith("cover_"))
               .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
               .skip(12L)
               .forEach(p -> p.toFile().delete());
         }

         return file.toString();
      } catch (Exception e) {
         return "";
      }
   }

   public static synchronized void stop() {
      Thread w = worker;
      if (w != null) {
         workerRun = false;
         worker = null;
         pending.clear();
      }

      if (!tracks.isEmpty()) {
         tracks = List.of();
      }
   }

   private static boolean running() {
      Thread w = worker;
      return w != null && w.isAlive();
   }

   public static MediaSession.Track chosen() {
      List<MediaSession.Track> list = tracks;
      if (list.isEmpty()) {
         return null;
      } else {
         boolean onlySpotify = ModConfig.get().mediaOnlySpotify;
         MediaSession.Track best = null;
         int bestScore = -1;

         for (MediaSession.Track t : list) {
            if ((!onlySpotify || t.spotify()) && !t.title().isBlank()) {
               int score = (t.playing() ? 4 : 0) + (t.spotify() ? 2 : 0) + (t.current() ? 1 : 0);
               if (score > bestScore) {
                  best = t;
                  bestScore = score;
               }
            }
         }

         return best;
      }
   }

   public static synchronized void command(String cmd) {
      MediaSession.Track t = chosen();
      if (running() && t != null) {
         send(cmd + "|" + t.app());
      } else {
         if (queued.size() < 8) {
            queued.add(cmd);
         }

         queuedAt = Util.getMillis();
      }
   }

   public static synchronized void volume(float delta) {
      MediaSession.Track t = chosen();
      if (running() && t != null) {
         send(String.format(Locale.ROOT, "vol|%.3f|%s", delta, t.app()));
      } else {
         queuedVolume += delta;
         queuedAt = Util.getMillis();
      }
   }

   private static synchronized void flushQueued() {
      if (!queued.isEmpty() || queuedVolume != 0.0F) {
         if (running() && chosen() != null) {
            List<String> cmds = List.copyOf(queued);
            float vol = queuedVolume;
            queued.clear();
            queuedVolume = 0.0F;

            for (String c : cmds) {
               command(c);
            }

            if (vol != 0.0F) {
               volume(vol);
            }
         } else if (Util.getMillis() - queuedAt > 8000L) {
            boolean hadVolume = queuedVolume != 0.0F;
            queued.clear();
            queuedVolume = 0.0F;
            if (hadVolume) {
               volumeApp = "";
               volumeLevel = -2.0F;
               volumeSeq++;
            }
         }
      }
   }

   private static void send(String line) {
      if (pending.size() < 16) {
         pending.add(line);
      }
   }

   public static int volumeSeq() {
      return volumeSeq;
   }

   public static float volumeLevel() {
      return volumeLevel;
   }

   public static String volumeApp() {
      return volumeApp;
   }

   public static boolean coverReady() {
      return coverReady && !coverLoaded.isEmpty();
   }

   public static int coverColor() {
      return coverColor;
   }

   private static void loadCover(Minecraft client, String file) {
      coverLoading = file;
      if (file.isEmpty()) {
         coverLoaded = "";
         coverReady = false;
      } else {
         Thread t = new Thread(() -> {
            NativeImage img;
            try (InputStream in = Files.newInputStream(Path.of(file))) {
               img = NativeImage.read(in);
            } catch (Exception var8) {
               client.execute(() -> {
                  if (file.equals(coverLoading)) {
                     coverLoaded = file;
                     coverReady = false;
                  }
               });
               return;
            }

            int color = dominant(img);
            client.execute(() -> {
               if (!file.equals(coverLoading)) {
                  img.close();
               } else {
                  client.getTextureManager().register(COVER, Compat.smoothTexture("media cover", img));
                  coverColor = color;
                  coverLoaded = file;
                  coverReady = true;
               }
            });
         }, "Astra cover");
         t.setDaemon(true);
         t.start();
      }
   }

   private static int dominant(NativeImage img) {
      double[] weight = new double[36];
      double[][] sum = new double[36][3];

      for (int y = 0; y < img.getHeight(); y += 2) {
         for (int x = 0; x < img.getWidth(); x += 2) {
            int p = img.getPixel(x, y);
            int r = p >> 16 & 0xFF;
            int g = p >> 8 & 0xFF;
            int b = p & 0xFF;
            float[] hsb = Color.RGBtoHSB(r, g, b, null);
            if (!(hsb[2] < 0.15F)) {
               double w = hsb[1] * hsb[1] * hsb[2];
               int bin = Math.min(35, (int)(hsb[0] * 36.0F));
               weight[bin] += w;
               sum[bin][0] = sum[bin][0] + r * w;
               sum[bin][1] = sum[bin][1] + g * w;
               sum[bin][2] = sum[bin][2] + b * w;
            }
         }
      }

      int best = -1;

      for (int i = 0; i < 36; i++) {
         if (best < 0 || weight[i] > weight[best]) {
            best = i;
         }
      }

      if (best >= 0 && !(weight[best] < 0.001)) {
         int r = (int)(sum[best][0] / weight[best]);
         int g = (int)(sum[best][1] / weight[best]);
         int b = (int)(sum[best][2] / weight[best]);
         float[] hsb = Color.RGBtoHSB(r, g, b, null);
         return Color.HSBtoRGB(hsb[0], Math.min(1.0F, Math.max(0.45F, hsb[1])), Math.max(0.85F, hsb[2])) | 0xFF000000;
      } else {
         return -1;
      }
   }

   private MediaSession() {
   }

   public record Track(String app, String title, String artist, String album, boolean playing, double pos, double dur, boolean current, String cover, long at) {
      public double position() {
         return this.playing && !(this.dur <= 0.0) ? Math.min(this.dur, this.pos + (Util.getMillis() - this.at) / 1000.0) : this.pos;
      }

      public boolean spotify() {
         return this.app.toLowerCase(Locale.ROOT).contains("spotify");
      }

      public String appName() {
         return MediaSession.appName(this.app);
      }
   }
}
