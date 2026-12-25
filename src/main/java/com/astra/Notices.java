package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * The owner's announcement / vote / survey (set in the admin panel, no new version needed). Asked for once per
 * game start on the title screen, in the background with a short timeout: no connection = no window, no delay.
 * Each notice shows once per account (remembered in config/astra_notices.json; the server also knows who answered).
 */
public final class Notices {
   /** kind: "announcement", "vote" or "survey". */
   public record Notice(String id, String kind, String title, String text, List<String> options, boolean multi, boolean freeText, int maxLen) {
      public boolean asks() {
         return !"announcement".equals(this.kind);
      }
   }

   private static boolean fetched;
   private static volatile Notice pending;
   /** The question to the server is still out (at most a few seconds). */
   private static volatile boolean asking;
   private static Set<String> seen;

   private Notices() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_notices.json");
   }

   private static String me() {
      return Minecraft.getInstance().getUser().getProfileId().toString();
   }

   private static synchronized Set<String> seen() {
      if (seen == null) {
         seen = new HashSet<>();
         try {
            if (Files.isRegularFile(file())) {
               JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
               for (JsonElement e : o.getAsJsonArray("seen")) {
                  seen.add(e.getAsString());
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Could not read notices: {}", e.toString());
         }
      }

      return seen;
   }

   private static synchronized void markSeen(String id) {
      Set<String> s = seen();
      s.add(me() + ":" + id);
      JsonObject o = new JsonObject();
      JsonArray a = new JsonArray();
      s.forEach(a::add);
      o.add("seen", a);
      try {
         AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception ignored) {
      }
   }

   /** From the title screen hook (every time it opens): asks once per game start, shows when the answer is there. */
   public static void onTitle(Minecraft client) {
      if (!fetched) {
         fetched = true;
         fetch(client);
      } else if (pending != null) {
         client.execute(() -> tryShow(client));
      }
   }

   private static JsonObject body() {
      JsonObject b = new JsonObject();
      b.addProperty("uuid", me());
      b.addProperty("secret", Stats.badgeSecret());
      return b;
   }

   private static void fetch(Minecraft client) {
      if (Backend.URL.isEmpty() || System.getenv("ASTRA_NO_NETSYNC") != null) {
         return;
      }

      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/notice/current"))
            .timeout(Duration.ofSeconds(4L))
            .header("content-type", "application/json")
            .POST(BodyPublishers.ofString(body().toString()))
            .build();
         asking = true;
         Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
            if (r.statusCode() != 200) {
               return;
            }

            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            if (!o.has("notice") || !o.get("notice").isJsonObject()) {
               return;
            }

            Notice n = parse(o.getAsJsonObject("notice"));
            boolean answered = o.has("answered") && o.get("answered").getAsBoolean();
            boolean canAnswer = o.has("can_answer") && o.get("can_answer").getAsBoolean();
            if (answered || (n.asks() && !canAnswer) || seen().contains(me() + ":" + n.id())) {
               return;
            }

            pending = n;
            client.execute(() -> tryShow(client));
         }).whenComplete((v, e) -> asking = false).exceptionally(e -> null);
      } catch (Exception e) {
         asking = false;
         AstraClient.LOGGER.debug("Notice check failed: {}", e.toString());
      }
   }

   static Notice parse(JsonObject j) {
      List<String> opts = new ArrayList<>();
      if (j.has("options") && j.get("options").isJsonArray()) {
         for (JsonElement e : j.getAsJsonArray("options")) {
            opts.add(e.getAsString());
         }
      }

      return new Notice(
         j.get("id").getAsString(),
         j.has("kind") ? j.get("kind").getAsString() : "announcement",
         j.has("title") ? j.get("title").getAsString() : "",
         j.has("text") ? j.get("text").getAsString() : "",
         opts,
         j.has("multi") && j.get("multi").getAsBoolean(),
         j.has("free_text") && j.get("free_text").getAsBoolean(),
         j.has("max_len") ? Math.max(20, Math.min(1000, j.get("max_len").getAsInt())) : 300
      );
   }

   /**
    * A notice is on its way or waiting to be shown: other first-start windows (the quick start guide) wait for it,
    * so the two never open over each other.
    */
   public static boolean busy() {
      return asking || pending != null;
   }

   /** Only on the title screen (never in a world), and only once per notice. */
   private static void tryShow(Minecraft client) {
      Notice n = pending;
      if (n == null || client.level != null || !(client.screen instanceof TitleScreen) || client.getOverlay() != null) {
         return;
      }

      pending = null;
      markSeen(n.id());
      client.setScreen(new com.astra.gui.NoticeScreen(client.screen, n, false));
   }

   /** Sends the answer; the future gives null when it went through, else a short error text. */
   public static CompletableFuture<String> answer(Notice n, String text, List<Integer> choices) {
      if (Backend.URL.isEmpty()) {
         return CompletableFuture.completedFuture("Astra's server isn't set up");
      }

      JsonObject b = body();
      b.addProperty("id", n.id());
      b.addProperty("text", text == null ? "" : text);
      JsonArray c = new JsonArray();
      choices.forEach(c::add);
      b.add("choices", c);
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/notice/answer"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(b.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         if (r.statusCode() == 200 || r.statusCode() == 409) {
            return (String)null; // 409 = this account already answered: nothing more to do
         }

         try {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            return o.has("error") ? o.get("error").getAsString() : "The server said " + r.statusCode();
         } catch (Exception e) {
            return "The server said " + r.statusCode();
         }
      }).exceptionally(e -> "Could not reach Astra's server");
   }
}
