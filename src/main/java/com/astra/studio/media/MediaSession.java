package com.astra.studio.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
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
   private static volatile Process process;
   private static volatile OutputStream input;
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
         Process p = process;
         if (!starting && (p == null || !p.isAlive())) {
            long now = Util.getMillis();
            if (p != null) {
               quickFails = now - startedAt < 20000L ? quickFails + 1 : 0;
               if (quickFails == 3) {
                  LOGGER.warn("Musik-Anzeige: Hilfsprogramm endet immer gleich wieder, weitere Versuche seltener");
               }

               synchronized (MediaSession.class) {
                  if (process == p) {
                     process = null;
                     input = null;
                  }
               }

               tracks = List.of();
            }

            long wait = Math.min(300000L, 8000L << Math.min(quickFails, 6));
            if (now - lastStart >= wait) {
               lastStart = now;
               starting = true;
               Thread t = new Thread(() -> {
                  try {
                     start();
                  } finally {
                     starting = false;
                  }
               }, "Astra media start");
               t.setDaemon(true);
               t.start();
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
      try {
         Path dir = FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("media");
         Files.createDirectories(dir);
         Path script = dir.resolve("media.ps1");
         Optional<Path> src = ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow()).findPath("astrax/media.ps1");
         if (src.isEmpty()) {
            failedForGood = true;
            return;
         }

         byte[] bytes = Files.readAllBytes(src.get());
         if (!Files.isRegularFile(script) || !Arrays.equals(Files.readAllBytes(script), bytes)) {
            Files.write(script, bytes);
         }

         ProcessBuilder pb = new ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-NonInteractive",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            script.toString(),
            "-ParentPid",
            String.valueOf(ProcessHandle.current().pid()),
            "-CoverDir",
            dir.resolve("covers").toString()
         );
         pb.redirectError(Redirect.DISCARD);
         Process p = pb.start();
         startedAt = Util.getMillis();
         process = p;
         input = p.getOutputStream();
         Thread reader = new Thread(() -> read(p), "Astra media");
         reader.setDaemon(true);
         reader.start();
      } catch (RuntimeException | IOException var7) {
         LOGGER.warn("Musik-Anzeige: Hilfsprogramm startet nicht: {}", var7.toString());
         failedForGood = true;
      }
   }

   private static void read(Process p) {
      String line;
      try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
         while ((line = r.readLine()) != null) {
            line = line.trim();
            if (line.startsWith("{")) {
               try {
                  JsonObject obj = JsonParser.parseString(line).getAsJsonObject();
                  if (obj.has("volume")) {
                     JsonObject v = obj.getAsJsonObject("volume");
                     volumeApp = str(v, "app");
                     volumeLevel = (float)num(v, "level");
                     volumeSeq++;
                  } else {
                     tracks = parse(obj);
                     lastLine = Util.getMillis();
                  }
               } catch (Exception var6) {
               }
            }
         }
      } catch (IOException var8) {
      }

      if (process == p) {
         tracks = List.of();
      }
   }

   private static List<MediaSession.Track> parse(JsonObject o) {
      JsonElement s = o.get("sessions");
      if (s != null && !s.isJsonNull()) {
         JsonArray arr;
         if (s.isJsonArray()) {
            arr = s.getAsJsonArray();
         } else {
            arr = new JsonArray();
            arr.add(s);
         }

         long now = Util.getMillis();
         List<MediaSession.Track> out = new ArrayList<>();

         for (JsonElement e : arr) {
            if (e.isJsonObject()) {
               JsonObject t = e.getAsJsonObject();
               out.add(
                  new MediaSession.Track(
                     str(t, "app"),
                     str(t, "title"),
                     str(t, "artist"),
                     str(t, "album"),
                     "Playing".equals(str(t, "status")),
                     num(t, "pos"),
                     num(t, "dur"),
                     t.has("current") && t.get("current").getAsBoolean(),
                     str(t, "cover"),
                     now
                  )
               );
            }
         }

         return List.copyOf(out);
      } else {
         return List.of();
      }
   }

   private static String str(JsonObject o, String k) {
      JsonElement e = o.get(k);
      return e != null && !e.isJsonNull() ? e.getAsString() : "";
   }

   private static double num(JsonObject o, String k) {
      JsonElement e = o.get(k);

      try {
         return e != null && !e.isJsonNull() ? e.getAsDouble() : 0.0;
      } catch (Exception var4) {
         return 0.0;
      }
   }

   public static synchronized void stop() {
      Process p = process;
      if (p != null) {
         try {
            OutputStream in = input;
            if (in != null) {
               in.close();
            }
         } catch (IOException var2) {
         }

         p.destroy();
         process = null;
         input = null;
      }

      if (!tracks.isEmpty()) {
         tracks = List.of();
      }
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
      if (input != null && t != null) {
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
      if (input != null && t != null) {
         send(String.format(Locale.ROOT, "vol|%.3f|%s", delta, t.app()));
      } else {
         queuedVolume += delta;
         queuedAt = Util.getMillis();
      }
   }

   private static synchronized void flushQueued() {
      if (!queued.isEmpty() || queuedVolume != 0.0F) {
         if (input != null && chosen() != null) {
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
      try {
         OutputStream out = input;
         if (out == null) {
            return;
         }

         out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
         out.flush();
      } catch (IOException var2) {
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
