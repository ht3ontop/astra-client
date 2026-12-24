package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;

/** Creator setups: creators (and Media / Astra+) show the styles they play with, everyone loads them with one click. */
public final class CreatorSetups {
   public record Setup(String uuid, String name, String rank, String code, String desc) {
   }

   public record Listing(List<Setup> setups, boolean canShare) {
   }

   /** Your look before you loaded a creator's: one click brings it back. */
   public static final String BACKUP = "Before creator setup";

   private CreatorSetups() {
   }

   private static JsonObject me(boolean secret) {
      JsonObject b = new JsonObject();
      b.addProperty("uuid", Minecraft.getInstance().getUser().getProfileId().toString());
      if (secret) {
         b.addProperty("secret", Stats.badgeSecret());
      }
      return b;
   }

   private static CompletableFuture<JsonObject> post(String path, JsonObject body) {
      if (Backend.URL.isEmpty()) {
         return CompletableFuture.failedFuture(new IllegalStateException("Astra's server isn't set up"));
      }
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path)).timeout(Duration.ofSeconds(15L))
         .header("content-type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
      return Stats.HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
         JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         if (r.statusCode() != 200) {
            throw new IllegalStateException(o.has("error") ? o.get("error").getAsString() : "the server said " + r.statusCode());
         }
         return o;
      });
   }

   public static CompletableFuture<Listing> list() {
      return post("/api/creator/setups", me(false)).thenApply(o -> {
         List<Setup> out = new ArrayList<>();
         for (JsonElement el : o.getAsJsonArray("setups")) {
            JsonObject s = el.getAsJsonObject();
            out.add(new Setup(s.get("uuid").getAsString(), s.get("name").getAsString(), s.has("rank") ? s.get("rank").getAsString() : "",
               s.get("code").getAsString(), s.has("desc") ? s.get("desc").getAsString() : ""));
         }
         return new Listing(out, o.has("can_share") && o.get("can_share").getAsBoolean());
      });
   }

   /** Empty code = take your setup down again. */
   public static CompletableFuture<Boolean> share(String code, String desc) {
      JsonObject b = me(true);
      b.addProperty("code", code);
      b.addProperty("desc", desc == null ? "" : desc);
      return post("/api/creator/setup", b).thenApply(o -> o.get("shared").getAsBoolean());
   }
}
