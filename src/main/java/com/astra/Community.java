package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;

/**
 * Community profiles: setups players published from Profiles (a share code with the look and the
 * module settings, a name and a short description). Everyone can browse, like and use them.
 */
public final class Community {
   public record Entry(String id, String name, String desc, String author, String authorUuid, int likes, int downloads, long at, boolean liked, boolean mine) {
   }

   /** What is shared: whole setups (Profiles) or style combos (Looks › Style Combos). */
   public static final String PROFILE = "profile";
   public static final String COMBO = "combo";

   public static final String[] SORTS = {"top", "new", "downloads"};
   public static final String[] SORT_NAMES = {"Popular", "New", "Most used"};

   private Community() {
   }

   private static JsonObject me() {
      JsonObject b = new JsonObject();
      UUID id = Minecraft.getInstance().getUser().getProfileId();
      b.addProperty("uuid", id.toString());
      b.addProperty("secret", Stats.badgeSecret());
      return b;
   }

   private static CompletableFuture<JsonObject> post(String path, JsonObject body) {
      if (Backend.URL.isEmpty()) {
         return CompletableFuture.failedFuture(new IllegalStateException("Astra's server isn't set up"));
      }
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path))
         .timeout(Duration.ofSeconds(15L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         if (r.statusCode() != 200) {
            throw new IllegalStateException(o.has("error") ? o.get("error").getAsString() : "the server said " + r.statusCode());
         }
         return o;
      });
   }

   public static CompletableFuture<List<Entry>> list(String sort, String query) {
      return list(PROFILE, sort, query);
   }

   public static CompletableFuture<List<Entry>> list(String kind, String sort, String query) {
      JsonObject b = me();
      b.remove("secret");
      b.addProperty("kind", kind);
      b.addProperty("sort", sort);
      b.addProperty("q", query == null ? "" : query);
      return post("/api/community/list", b).thenApply(o -> {
         List<Entry> out = new ArrayList<>();
         for (JsonElement el : o.getAsJsonArray("profiles")) {
            JsonObject c = el.getAsJsonObject();
            out.add(new Entry(c.get("id").getAsString(), c.get("name").getAsString(), c.get("desc").getAsString(), c.get("author").getAsString(),
               c.get("author_uuid").getAsString(), c.get("likes").getAsInt(), c.get("downloads").getAsInt(), c.get("at").getAsLong(),
               c.get("liked").getAsBoolean(), c.get("mine").getAsBoolean()));
         }
         return out;
      });
   }

   /** Publishes a setup (the same name again replaces your old one). */
   public static CompletableFuture<String> publish(String name, String desc, String code) {
      return publish(PROFILE, name, desc, code);
   }

   public static CompletableFuture<String> publish(String kind, String name, String desc, String code) {
      JsonObject b = me();
      b.addProperty("kind", kind);
      b.addProperty("name", name);
      b.addProperty("desc", desc);
      b.addProperty("code", code);
      return post("/api/community/publish", b).thenApply(o -> o.get("id").getAsString());
   }

   /** The share code of a profile. */
   public static CompletableFuture<String> code(String id) {
      JsonObject b = me();
      b.remove("secret");
      b.addProperty("id", id);
      return post("/api/community/get", b).thenApply(o -> o.get("code").getAsString());
   }

   public static CompletableFuture<Boolean> like(String id) {
      JsonObject b = me();
      b.addProperty("id", id);
      return post("/api/community/like", b).thenApply(o -> o.get("liked").getAsBoolean());
   }

   public static CompletableFuture<Void> delete(String id) {
      JsonObject b = me();
      b.addProperty("id", id);
      return post("/api/community/delete", b).thenApply(o -> null);
   }
}
