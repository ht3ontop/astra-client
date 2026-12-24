package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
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
 * One PowerShell reads it every three seconds and keeps running (started once, only while the
 * overlay or song sharing is on, stopped when they're off); in between the position is carried
 * forward from the clock.
 * The album cover can't be read from the session under Windows PowerShell 5.1 (the stream it hands
 * out can't be opened from a script), so it is looked up once per song in the iTunes search instead.
 */
public final class SpotifyWatcher {
   private static final long POLL_MILLIS = 3000L;
   private static final String SCRIPT = String.join(
      "\n",
      "$ErrorActionPreference='Stop'",
      "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
      "$m=([System.WindowsRuntimeSystemExtensions].GetMethods()|Where-Object{$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'})[0]",
      "function Await($op,$t){$k=$m.MakeGenericMethod($t).Invoke($null,@($op));$k.Wait(-1)|Out-Null;$k.Result}",
      "$T=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]",
      "$mgr=Await ($T::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
      "foreach($s in $mgr.GetSessions()){",
      "  if($s.SourceAppUserModelId -notlike '*Spotify*'){continue}",
      "  $p=Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])",
      "  $t=$s.GetTimelineProperties()",
      "  Write-Output \"ARTIST=$($p.Artist)\"",
      "  Write-Output \"TITLE=$($p.Title)\"",
      "  Write-Output \"POS=$([int]$t.Position.TotalSeconds)\"",
      "  Write-Output \"END=$([int]$t.EndTime.TotalSeconds)\"",
      "  Write-Output \"PLAYING=$($s.GetPlaybackInfo().PlaybackStatus -eq 'Playing')\"",
      "  break",
      "}"
   );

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
               Track read = read();
               Track before = track;
               if (read != null && (before == null || !before.key().equals(read.key()))) {
                  changedAtMillis = System.currentTimeMillis();
                  if (SpotifyOverlay.covers) {
                     fetchCover(read);
                  }
               }

               track = read;
               readAtMillis = System.currentTimeMillis();
            } else {
               track = null;
               stopReader();
               Thread.sleep(POLL_MILLIS);
            }
         } catch (InterruptedException e) {
            return;
         } catch (Exception e) {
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

   private static Process reader;
   private static boolean hooked;
   private static BufferedReader readerOut;

   /** One reading from the PowerShell that keeps running (it prints "@@" after each one). */
   private static Track read() throws Exception {
      if (reader == null || !reader.isAlive()) {
         int split = SCRIPT.indexOf("foreach(");
         // It ends by itself as soon as the game is gone (also after a crash), never runs on alone.
         long game = ProcessHandle.current().pid();
         String loop = SCRIPT.substring(0, split) + "while($true){if(-not (Get-Process -Id " + game + " -ErrorAction SilentlyContinue)){exit}\ntry{\n"
            + SCRIPT.substring(split) + "\n}catch{}\nWrite-Output '@@'\n[Console]::Out.Flush()\nStart-Sleep -Milliseconds " + POLL_MILLIS + "\n}";
         reader = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", loop).redirectErrorStream(true).start();
         if (!hooked) {
            hooked = true;
            Runtime.getRuntime().addShutdownHook(new Thread(SpotifyWatcher::stopReader, "Astra spotify stop"));
         }
         readerOut = new BufferedReader(new InputStreamReader(reader.getInputStream(), StandardCharsets.UTF_8));
      }

      StringBuilder out = new StringBuilder();
      String line;
      while ((line = readerOut.readLine()) != null && !line.equals("@@")) {
         out.append(line).append('\n');
      }

      if (line == null) {
         stopReader();
         throw new IllegalStateException("the reader stopped");
      }

      return parse(out.toString());
   }

   private static void stopReader() {
      if (reader != null) {
         reader.destroy();
         reader = null;
         readerOut = null;
      }
   }

   /** Public so the game test can check it against real script output. */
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

   /** Looks the song up in the iTunes search and keeps its cover as PNG bytes. */
   private static void fetchCover(Track t) {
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
