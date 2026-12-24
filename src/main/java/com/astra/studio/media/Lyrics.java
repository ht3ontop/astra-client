package com.astra.studio.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.config.ModConfig;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Lyrics {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final String API = "https://lrclib.net/api/";
   private static final String AGENT = "AstraStyles/1.0 (private Minecraft mod)";
   private static final int MIN_LINES = 5;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra lyrics");
      t.setDaemon(true);
      return t;
   });
   private static HttpClient http;
   private static final Map<String, Lyrics.Found> MEMORY = new LinkedHashMap<String, Lyrics.Found>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, Lyrics.Found> e) {
         return this.size() > 40;
      }
   };
   private static volatile String key = "";
   private static volatile Lyrics.Status status = Lyrics.Status.NONE;
   private static volatile List<Lyrics.Line> lines = List.of();
   private static volatile long resultAt;
   private static long retryAt;
   private static int tries;
   private static String pendingKey = "";
   private static String waitingKey = "";
   private static long pendingSince;
   private static double clock;
   private static long clockAt;
   private static String clockKey = "";
   private static volatile Lyrics.KeyCache keyCache = new Lyrics.KeyCache("", "", "|");
   private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)]");
   private static final Pattern WORD_STAMP = Pattern.compile("<\\d{1,3}:\\d{1,2}(?:[.:]\\d{1,3})?>");
   private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*]", 2);
   private static final Pattern NOT_LETTER = Pattern.compile("[^\\p{L}\\p{N}]+");

   public static Lyrics.Status status() {
      return status;
   }

   public static List<Lyrics.Line> lines() {
      return lines;
   }

   public static long resultAt() {
      return resultAt;
   }

   public static void tick(MediaSession.Track t) {
      if (t != null && !t.title().isBlank()) {
         String k = keyOf(t);
         String stable = k + "|" + Math.round(t.dur());
         long now = Util.getMillis();
         if (!stable.equals(pendingKey)) {
            pendingKey = stable;
            pendingSince = now;
         }

         if (!k.equals(key)) {
            if (now - pendingSince < 1000L) {
               if (!k.equals(waitingKey)) {
                  waitingKey = k;
                  lines = List.of();
                  status = Lyrics.Status.LOADING;
               }

               return;
            }

            key = k;
            waitingKey = "";
            lines = List.of();
            status = Lyrics.Status.LOADING;
            tries = 0;
            load(t, k);
         } else if (status == Lyrics.Status.ERROR && Util.getMillis() > retryAt && tries < 12) {
            status = Lyrics.Status.LOADING;
            load(t, k);
         }
      }
   }

   static String keyOf(MediaSession.Track t) {
      Lyrics.KeyCache kc = keyCache;
      if (kc.artist().equals(t.artist()) && kc.title().equals(t.title())) {
         return kc.key();
      } else {
         String k = norm(t.artist()) + "|" + norm(t.title());
         keyCache = new Lyrics.KeyCache(t.artist(), t.title(), k);
         return k;
      }
   }

   public static double position(MediaSession.Track t) {
      double raw = t.position();
      long now = Util.getMillis();
      String k = keyOf(t);
      if (t.playing() && k.equals(clockKey)) {
         double dt = Math.max(0.0, (now - clockAt) / 1000.0);
         double predicted = clock + dt;
         double err = raw - predicted;
         if (Math.abs(err) > 3.0) {
            clock = raw;
         } else {
            double fix = Math.max(-0.15 * dt, Math.min(0.15 * dt, err * Math.min(1.0, dt * 1.5)));
            clock = predicted + fix;
         }
      } else {
         clock = raw;
      }

      clockKey = k;
      clockAt = now;
      return clock + ModConfig.get().lyricsOffset;
   }

   public static int index(List<Lyrics.Line> list, double pos) {
      int lo = 0;
      int hi = list.size() - 1;
      int found = -1;

      while (lo <= hi) {
         int mid = lo + hi >>> 1;
         if (list.get(mid).time() <= pos) {
            found = mid;
            lo = mid + 1;
         } else {
            hi = mid - 1;
         }
      }

      return found;
   }

   public static void clearCache() {
      synchronized (MEMORY) {
         MEMORY.clear();
      }

      key = "";
      WORKER.submit(() -> {
         try (Stream<Path> files = Files.list(cacheDir())) {
            files.forEach(p -> {
               try {
                  Files.deleteIfExists(p);
               } catch (IOException var2) {
               }
            });
         } catch (IOException var5) {
         }
      });
   }

   public static void setForTest(String testKey, List<Lyrics.Line> test) {
      key = testKey;
      lines = List.copyOf(test);
      status = Lyrics.Status.SYNCED;
      resultAt = Util.getMillis();
   }

   private static void load(MediaSession.Track t, String k) {
      WORKER.submit(() -> {
         if (k.equals(key)) {
            Lyrics.Found e;
            synchronized (MEMORY) {
               e = MEMORY.get(k);
            }

            if (e == null) {
               e = readCache(k);
            }

            if (e == null) {
               e = fetch(t);
               if (e.status() != Lyrics.Status.ERROR) {
                  writeCache(k, e);
               }
            }

            if (e.status() != Lyrics.Status.ERROR) {
               synchronized (MEMORY) {
                  MEMORY.put(k, e);
               }
            }

            if (k.equals(key)) {
               lines = e.lines();
               status = e.status();
               resultAt = Util.getMillis();
               if (e.status() == Lyrics.Status.ERROR) {
                  tries++;
                  retryAt = Util.getMillis() + Math.min(30000L, 6000L * tries);
               }
            }
         }
      });
   }

   private static Lyrics.Found fetch(MediaSession.Track t) {
      try {
         double dur = t.dur() >= 1.0 ? t.dur() : 0.0;
         List<String[]> tries = new ArrayList<>();
         tries.add(new String[]{t.artist(), t.title()});
         tries.add(new String[]{firstArtist(t.artist()), cleanTitle(t.title())});
         int dash = t.title().indexOf(" - ");
         if (dash > 0) {
            tries.add(new String[]{t.title().substring(0, dash).trim(), cleanTitle(t.title().substring(dash + 3))});
         }

         boolean plain = false;
         boolean instrumental = false;
         Lyrics.Found weak = null;
         if (!t.artist().isBlank() && dur <= 3600.0) {
            StringBuilder q = new StringBuilder("get?artist_name=").append(enc(t.artist())).append("&track_name=").append(enc(t.title()));
            if (!t.album().isBlank()) {
               q.append("&album_name=").append(enc(t.album()));
            }

            if (dur > 0.0) {
               q.append("&duration=").append(Math.round(dur));
            }

            HttpResponse<String> r = get(q.toString());
            if (r.statusCode() == 200) {
               JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
               Lyrics.Found e = entry(o);
               if (e.status() == Lyrics.Status.SYNCED) {
                  if (e.lines().size() >= 5) {
                     return e;
                  }

                  weak = e;
               }

               plain |= e.status() == Lyrics.Status.PLAIN_ONLY;
               instrumental |= e.status() == Lyrics.Status.INSTRUMENTAL;
            } else if (r.statusCode() == 400) {
               LOGGER.info("Lyrics: genaue Anfrage abgelehnt, suche weiter ({})", r.body());
            } else if (r.statusCode() != 404) {
               throw new IOException("HTTP " + r.statusCode());
            }
         }

         Set<String> done = new HashSet<>();

         for (String[] a : tries) {
            if (!a[1].isBlank() && done.add(norm(a[0]) + "|" + norm(a[1]))) {
               String qx = "search?track_name=" + enc(a[1]) + (a[0].isBlank() ? "" : "&artist_name=" + enc(a[0]));
               HttpResponse<String> r = get(qx);
               if (r.statusCode() != 200) {
                  if (r.statusCode() != 404 && r.statusCode() != 400) {
                     throw new IOException("HTTP " + r.statusCode());
                  }
               } else {
                  JsonElement root = JsonParser.parseString(r.body());
                  if (root.isJsonArray()) {
                     JsonObject best = best(root.getAsJsonArray(), a[1], dur);
                     if (best != null) {
                        return entry(best);
                     }

                     for (JsonElement el : root.getAsJsonArray()) {
                        if (el.isJsonObject()) {
                           JsonObject o = el.getAsJsonObject();
                           if (sameTitle(str(o, "trackName"), a[1]) && durationFits(o, dur)) {
                              if (weak == null && !str(o, "syncedLyrics").isBlank()) {
                                 Lyrics.Found short_ = entry(o);
                                 if (short_.status() == Lyrics.Status.SYNCED) {
                                    weak = short_;
                                 }
                              }

                              plain |= !str(o, "plainLyrics").isBlank();
                              instrumental |= o.has("instrumental") && !o.get("instrumental").isJsonNull() && o.get("instrumental").getAsBoolean();
                           }
                        }
                     }
                  }
               }
            }
         }

         if (dur > 0.0) {
            for (String[] ax : tries) {
               if (!ax[1].isBlank() && !ax[0].isBlank()) {
                  HttpResponse<String> r = get("search?track_name=" + enc(ax[1]) + "&artist_name=" + enc(ax[0]));
                  if (r.statusCode() == 200) {
                     JsonElement root = JsonParser.parseString(r.body());
                     if (root.isJsonArray()) {
                        JsonObject loose = null;
                        double bestDiff = 12.0001;

                        for (JsonElement elx : root.getAsJsonArray()) {
                           if (elx.isJsonObject()) {
                              JsonObject o = elx.getAsJsonObject();
                              if (!tooShort(o) && sameTitle(str(o, "trackName"), ax[1]) && norm(str(o, "artistName")).contains(norm(firstArtist(ax[0])))) {
                                 double diff = o.has("duration") && !o.get("duration").isJsonNull() ? Math.abs(o.get("duration").getAsDouble() - dur) : 0.0;
                                 if (diff < bestDiff) {
                                    bestDiff = diff;
                                    loose = o;
                                 }
                              }
                           }
                        }

                        if (loose != null) {
                           return entry(loose);
                        }
                     }
                  }
               }
            }
         }

         if (weak != null) {
            return weak;
         } else {
            return instrumental
               ? new Lyrics.Found(Lyrics.Status.INSTRUMENTAL, List.of())
               : new Lyrics.Found(plain ? Lyrics.Status.PLAIN_ONLY : Lyrics.Status.NOT_FOUND, List.of());
         }
      } catch (Exception var21) {
         LOGGER.info("Lyrics: lrclib.net nicht erreichbar ({})", var21.toString());
         return new Lyrics.Found(Lyrics.Status.ERROR, List.of());
      }
   }

   private static HttpResponse<String> get(String pathAndQuery) throws IOException, InterruptedException {
      if (http == null) {
         http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NORMAL).build();
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/" + pathAndQuery))
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", "AstraStyles/1.0 (private Minecraft mod)")
         .header("Accept", "application/json")
         .GET()
         .build();
      IOException last = null;

      for (int attempt = 0; attempt < 5; attempt++) {
         if (attempt > 0) {
            Thread.sleep(1000L * attempt);
         }

         try {
            HttpResponse<String> r = http.send(req, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 503 && r.statusCode() != 502 && r.statusCode() != 429) {
               return r;
            }

            last = new IOException("HTTP " + r.statusCode());
         } catch (IOException var5) {
            last = var5;
         }
      }

      throw last;
   }

   private static JsonObject best(JsonArray arr, String title, double dur) {
      JsonObject best = null;
      double bestScore = -1.0;

      for (JsonElement el : arr) {
         if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            if (!tooShort(o) && durationFits(o, dur)) {
               double score = sameTitle(str(o, "trackName"), title) ? 10 : 0;
               if (dur > 0.0 && o.has("duration") && !o.get("duration").isJsonNull()) {
                  score += 3.0 - Math.abs(o.get("duration").getAsDouble() - dur);
               }

               if (score > bestScore) {
                  best = o;
                  bestScore = score;
               }
            }
         }
      }

      return !(bestScore >= 7.0) && (best == null || !(dur > 0.0)) ? null : best;
   }

   private static boolean tooShort(JsonObject o) {
      String synced = str(o, "syncedLyrics");
      return synced.isBlank() || parseLrc(synced).size() < 5;
   }

   private static boolean durationFits(JsonObject o, double dur) {
      return !(dur <= 0.0) && o.has("duration") && !o.get("duration").isJsonNull() ? Math.abs(o.get("duration").getAsDouble() - dur) <= 3.0 : true;
   }

   private static boolean sameTitle(String a, String b) {
      String x = norm(cleanTitle(a));
      String y = norm(cleanTitle(b));
      return !x.isEmpty() && (x.equals(y) || x.startsWith(y) || y.startsWith(x));
   }

   private static Lyrics.Found entry(JsonObject o) {
      String synced = str(o, "syncedLyrics");
      if (!synced.isBlank()) {
         List<Lyrics.Line> parsed = parseLrc(synced);
         if (!parsed.isEmpty()) {
            return new Lyrics.Found(Lyrics.Status.SYNCED, parsed);
         }
      }

      return o.has("instrumental") && !o.get("instrumental").isJsonNull() && o.get("instrumental").getAsBoolean()
         ? new Lyrics.Found(Lyrics.Status.INSTRUMENTAL, List.of())
         : new Lyrics.Found(str(o, "plainLyrics").isBlank() ? Lyrics.Status.NOT_FOUND : Lyrics.Status.PLAIN_ONLY, List.of());
   }

   static List<Lyrics.Line> parseLrc(String lrc) {
      double offset = 0.0;
      Matcher om = OFFSET.matcher(lrc);
      if (om.find()) {
         offset = Integer.parseInt(om.group(1)) / 1000.0;
      }

      List<Lyrics.Line> out = new ArrayList<>();

      for (String raw : lrc.split("\\r?\\n")) {
         String line = raw.trim();
         List<Double> times = new ArrayList<>();
         int at = 0;

         for (Matcher m = STAMP.matcher(line); m.find(at) && m.start() == at; at = m.end()) {
            double sec = Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2).replace(':', '.'));
            times.add(sec - offset);
         }

         if (!times.isEmpty()) {
            String text = WORD_STAMP.matcher(line.substring(at)).replaceAll("").trim();

            for (double time : times) {
               out.add(new Lyrics.Line(Math.max(0.0, time), text.isEmpty() ? "♪" : text));
            }
         }
      }

      out.sort((a, b) -> Double.compare(a.time(), b.time()));
      List<Lyrics.Line> clean = new ArrayList<>();

      for (Lyrics.Line l : out) {
         if (clean.isEmpty() || !"♪".equals(l.text()) || !"♪".equals(clean.get(clean.size() - 1).text())) {
            clean.add(l);
         }
      }

      return List.copyOf(clean);
   }

   private static Path cacheDir() throws IOException {
      Path dir = FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("lyrics-cache");
      Files.createDirectories(dir);
      return dir;
   }

   private static Path cacheFile(String k) throws Exception {
      byte[] h = MessageDigest.getInstance("SHA-1").digest(k.getBytes(StandardCharsets.UTF_8));
      return cacheDir().resolve(HexFormat.of().formatHex(h).substring(0, 24) + ".lrc");
   }

   private static Lyrics.Found readCache(String k) {
      try {
         Path f = cacheFile(k);
         if (!Files.isRegularFile(f)) {
            return null;
         } else {
            List<String> all = Files.readAllLines(f, StandardCharsets.UTF_8);
            if (all.size() >= 2 && all.get(0).startsWith("#status ") && all.get(1).startsWith("#time ")) {
               Lyrics.Status s = Lyrics.Status.valueOf(all.get(0).substring(8).trim());
               long time = Long.parseLong(all.get(1).substring(6).trim());
               if (s != Lyrics.Status.SYNCED && System.currentTimeMillis() - time > 43200000L) {
                  return null;
               } else if (s != Lyrics.Status.SYNCED) {
                  return new Lyrics.Found(s, List.of());
               } else {
                  List<Lyrics.Line> parsed = parseLrc(String.join("\n", all.subList(2, all.size())));
                  return parsed.size() < 5 ? null : new Lyrics.Found(Lyrics.Status.SYNCED, parsed);
               }
            } else {
               return null;
            }
         }
      } catch (Exception var7) {
         return null;
      }
   }

   private static void writeCache(String k, Lyrics.Found e) {
      try {
         StringBuilder sb = new StringBuilder("#status ")
            .append(e.status().name())
            .append('\n')
            .append("#time ")
            .append(System.currentTimeMillis())
            .append('\n');

         for (Lyrics.Line l : e.lines()) {
            int cs = (int)Math.round(l.time() * 100.0);
            sb.append(String.format(Locale.ROOT, "[%02d:%02d.%02d]", cs / 6000, cs / 100 % 60, cs % 100))
               .append("♪".equals(l.text()) ? "" : l.text())
               .append('\n');
         }

         Files.writeString(cacheFile(k), sb.toString(), StandardCharsets.UTF_8);

         try (Stream<Path> files = Files.list(cacheDir())) {
            List<Path> list = files.sorted((a, b) -> Long.compare(b.toFile().lastModified(), a.toFile().lastModified())).toList();

            for (int i = 400; i < list.size(); i++) {
               Files.deleteIfExists(list.get(i));
            }
         }
      } catch (Exception var8) {
      }
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   private static String str(JsonObject o, String k) {
      JsonElement e = o.get(k);
      return e != null && !e.isJsonNull() ? e.getAsString() : "";
   }

   static String norm(String s) {
      return NOT_LETTER.matcher(s.toLowerCase(Locale.ROOT)).replaceAll("");
   }

   static String cleanTitle(String s) {
      String t = s.replaceAll("(?i)\\s*[(\\[][^)\\]]*(feat|ft\\.|official|video|audio|lyric|remaster|live|version|visualizer|prod\\.)[^)\\]]*[)\\]]", "");
      t = t.replaceAll("(?i)\\s+-\\s+.*(remaster|version|edit|mix|live|mono|stereo).*$", "");
      t = t.replaceAll("(?i)\\s+(feat\\.?|ft\\.)\\s+.*$", "");
      return t.trim();
   }

   static String firstArtist(String s) {
      String[] parts = s.split("(?i)\\s*(,|&| x | feat\\.? | ft\\. |;)\\s*");
      return parts.length == 0 ? s : parts[0].trim();
   }

   private Lyrics() {
   }

   private record Found(Lyrics.Status status, List<Lyrics.Line> lines) {
   }

   private record KeyCache(String artist, String title, String key) {
   }

   public record Line(double time, String text) {
   }

   public static enum Status {
      NONE,
      LOADING,
      SYNCED,
      PLAIN_ONLY,
      INSTRUMENTAL,
      NOT_FOUND,
      ERROR;
   }
}
