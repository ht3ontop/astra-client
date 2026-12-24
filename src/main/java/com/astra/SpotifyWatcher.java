package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * What Spotify is playing, read from the Windows media session (the one behind the volume-key popup):
 * artist, title, position and length. No Spotify account, no API key, no login.
 *
 * Read every three seconds straight from Windows (WinRT media sessions through the JNA that ships with
 * Minecraft, see {@link com.astra.win.WinMedia}), only while the overlay or song sharing is on; in
 * between the position is carried forward from the clock. The cover comes from the session too; when
 * the player hands out none, it is looked up once per song in the iTunes search.
 */
public final class SpotifyWatcher {
   private static final long POLL_MILLIS = 3000L;

   public record Track(String artist, String title, int positionSeconds, int lengthSeconds, boolean playing) {
      String key() {
         return this.artist + "\u0000" + this.title;
      }
   }

   private static volatile Track track;
   private static volatile long readAtMillis;
   /** When the song last changed, for "only when a song starts". */
   private static volatile long changedAtMillis;
   private static volatile boolean running;
   /** PNG bytes of the current song's cover, waiting to be turned into a texture on the render thread. */
   private static volatile byte[] coverPng;
   private static volatile String coverFor = "";

   private SpotifyWatcher() {
   }

   public static Track track() {
      return track;
   }

   public static long changedAtMillis() {
      return changedAtMillis;
   }

   public static byte[] takeCover() {
      byte[] c = coverPng;
      coverPng = null;
      return c;
   }

   public static String coverFor() {
      return coverFor;
   }

   public static int positionSeconds() {
      Track t = track;
      if (t == null) {
         return 0;
      }

      if (!t.playing()) {
         return t.positionSeconds();
      }

      long elapsed = (System.currentTimeMillis() - readAtMillis) / 1000L;
      return (int)Math.min(t.lengthSeconds(), t.positionSeconds() + Math.max(0L, elapsed));
   }

   /** The playing position in milliseconds (the watcher reads whole seconds, the time since the read is added). */
   public static long positionMillis() {
      Track t = track;
      if (t == null) {
         return 0L;
      }

      long base = t.positionSeconds() * 1000L;
      if (!t.playing()) {
         return base;
      }

      return Math.min(t.lengthSeconds() * 1000L, base + Math.max(0L, System.currentTimeMillis() - readAtMillis));
   }

   public static String formatTime(int seconds) {
      int s = Math.max(0, seconds);
      return s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
   }

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   /** Starts the background reader once; it idles while the overlay is switched off. */
   public static synchronized void start() {
      if (running || !supported()) {
         return;
      }

      running = true;
      Thread t = new Thread(SpotifyWatcher::loop, "Astra spotify");
      t.setDaemon(true);
      t.start();
   }

   private static void loop() {
      while (true) {
         try {
            if (SpotifyOverlay.enabled || Extras.shareSong() && Vip.active() || PauseCards.wantsMusic()) {
               byte[][] thumb = new byte[1][];
               Track read = read(thumb);
               Track before = track;
               if (read != null && (before == null || !before.key().equals(read.key()))) {
                  changedAtMillis = System.currentTimeMillis();
                  if (SpotifyOverlay.covers) {
                     fetchCover(read, thumb[0]);
                  }
               }

               track = read;
               readAtMillis = System.currentTimeMillis();
            } else {
               track = null;
            }

            Thread.sleep(POLL_MILLIS);
         } catch (InterruptedException e) {
            return;
         } catch (Throwable e) {
            AstraClient.LOGGER.debug("Couldn't read the Spotify session: {}", e.toString());
            track = null;
            try {
               Thread.sleep(POLL_MILLIS);
            } catch (InterruptedException ie) {
               return;
            }
         }
      }
   }

   /** One reading of the Spotify session (null when Spotify plays nothing); its cover bytes go into {@code thumb[0]}. */
   private static Track read(byte[][] thumb) {
      Track before = track;
      for (com.astra.win.WinMedia.Session s : com.astra.win.WinMedia.sessions(
         s -> s.app().contains("Spotify") && SpotifyOverlay.covers && (before == null || !before.key().equals(s.artist() + "\u0000" + s.title()))
      )) {
         if (!s.app().contains("Spotify") || s.title().isEmpty()) {
            continue;
         }

         thumb[0] = s.thumbnail();
         return new Track(s.artist(), s.title(), (int)s.position(), (int)s.duration(), s.playing());
      }

      return null;
   }

   /** Reads the old "KEY=value" text form (kept for the game test). */
   public static Track parse(String output) {
      String artist = "";
      String title = "";
      int pos = 0;
      int end = 0;
      boolean playing = false;
      for (String line : output.split("\r?\n")) {
         int i = line.indexOf('=');
         if (i < 0) {
            continue;
         }

         String v = line.substring(i + 1).trim();
         switch (line.substring(0, i)) {
            case "ARTIST" -> artist = v;
            case "TITLE" -> title = v;
            case "POS" -> pos = toInt(v);
            case "END" -> end = toInt(v);
            case "PLAYING" -> playing = Boolean.parseBoolean(v);
            default -> {
            }
         }
      }

      return title.isEmpty() ? null : new Track(artist, title, pos, end, playing);
   }

   private static int toInt(String v) {
      try {
         return Math.max(0, Integer.parseInt(v));
      } catch (NumberFormatException e) {
         return 0;
      }
   }

   /** Keeps the song's cover as PNG bytes: the one from the media session, else looked up in the iTunes search. */
   private static void fetchCover(Track t, byte[] fromSession) {
      if (fromSession != null) {
         try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(fromSession));
            if (img != null) {
               ByteArrayOutputStream png = new ByteArrayOutputStream();
               javax.imageio.ImageIO.write(img, "png", png);
               coverFor = t.key();
               coverPng = png.toByteArray();
               return;
            }
         } catch (Exception ignored) {
         }
      }

      try {
         String q = URLEncoder.encode(t.artist() + " " + t.title(), StandardCharsets.UTF_8);
         HttpRequest req = HttpRequest.newBuilder(URI.create("https://itunes.apple.com/search?media=music&entity=song&limit=1&term=" + q))
            .timeout(Duration.ofSeconds(8L))
            .build();
         String body = Stats.HTTP.send(req, BodyHandlers.ofString()).body();
         JsonArray results = JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("results");
         if (results == null || results.isEmpty()) {
            coverFor = t.key();
            coverPng = new byte[0];
            return;
         }

         JsonObject hit = results.get(0).getAsJsonObject();
         String url = hit.get("artworkUrl100").getAsString().replace("100x100bb", "200x200bb");
         byte[] jpg = Stats.HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofByteArray()).body();
         // Minecraft's image loader only reads PNG; the artwork is JPEG.
         java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(jpg));
         if (img == null) {
            return;
         }

         ByteArrayOutputStream png = new ByteArrayOutputStream();
         javax.imageio.ImageIO.write(img, "png", png);
         coverFor = t.key();
         coverPng = png.toByteArray();
      } catch (Exception e) {
         AstraClient.LOGGER.debug("No cover for {}: {}", t.title(), e.toString());
      }
   }
}
