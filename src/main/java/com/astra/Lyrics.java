package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Time-synced lyrics for the song Spotify is playing: fetched once per song from the public LRCLIB service
 * (artist, title and length only), parsed from LRC, kept in memory.
 */
public final class Lyrics {
   public record Line(long ms, String text) {
   }

   private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
   private static final Map<String, List<Line>> CACHE = new HashMap<>();
   private static volatile List<Line> lines = List.of();
   /** "", "Searching…" or "No lyrics found" - shown by the HUD when there are no lines. */
   private static volatile String status = "";
   private static String loadedFor = "";

   private Lyrics() {
   }

   public static List<Line> lines() {
      return lines;
   }

   public static String status() {
      return status;
   }

   /** Every frame: starts a lookup when the song changed. */
   public static void tick(SpotifyWatcher.Track t) {
      if (t == null) {
         return;
      }

      String key = t.artist() + "\u0000" + t.title() + "\u0000" + t.lengthSeconds();
      if (key.equals(loadedFor)) {
         return;
      }

      loadedFor = key;
      List<Line> cached = CACHE.get(key);
      if (cached != null) {
         lines = cached;
         status = cached.isEmpty() ? "No lyrics found" : "";
         return;
      }

      lines = List.of();
      status = "Searching…";
      Thread th = new Thread(() -> fetch(key, t), "Astra lyrics");
      th.setDaemon(true);
      th.start();
   }

   private static void fetch(String key, SpotifyWatcher.Track t) {
      List<Line> found = List.of();
      try {
         String url = "https://lrclib.net/api/get?track_name=" + enc(t.title()) + "&artist_name=" + enc(t.artist())
            + (t.lengthSeconds() > 0 ? "&duration=" + t.lengthSeconds() : "");
         HttpResponse<String> r = HTTP.send(
            HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).header("User-Agent", "Astra Client").build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
         );
         if (r.statusCode() == 200) {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            if (o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull()) {
               found = parse(o.get("syncedLyrics").getAsString());
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load lyrics: {}", e.toString());
      }

      synchronized (CACHE) {
         CACHE.put(key, found);
      }

      if (key.equals(loadedFor)) {
         lines = found;
         status = found.isEmpty() ? "No lyrics found" : "";
      }
   }

   private static String enc(String s) {
      return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
   }

   /** LRC text → lines sorted by time (a line may carry several time stamps). */
   public static List<Line> parse(String lrc) {
      List<Line> out = new ArrayList<>();
      for (String raw : lrc.split("\\R")) {
         Matcher m = STAMP.matcher(raw);
         List<Long> times = new ArrayList<>();
         int end = 0;
         while (m.find() && m.start() == end) {
            long ms = Long.parseLong(m.group(1)) * 60000L + Long.parseLong(m.group(2)) * 1000L;
            if (m.group(3) != null) {
               String f = (m.group(3) + "00").substring(0, 3);
               ms += Long.parseLong(f);
            }

            times.add(ms);
            end = m.end();
         }

         String text = raw.substring(end).trim();
         for (long ms : times) {
            out.add(new Line(ms, text));
         }
      }

      out.sort(java.util.Comparator.comparingLong(Line::ms));
      return List.copyOf(out);
   }

   /** The line playing at this time (-1 before the first one). */
   public static int index(List<Line> list, long posMs) {
      int idx = -1;
      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).ms() <= posMs) {
            idx = i;
         } else {
            break;
         }
      }

      return idx;
   }

   /** Game test: lines without the network. */
   public static void setForTest(List<Line> l) {
      lines = l;
      status = "";
      loadedFor = "test";
   }
}
