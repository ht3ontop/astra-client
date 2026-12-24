package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Share codes carry your module settings too: they go to Astra's server under a short id that is
 * added to the code (APE-…~look~config). Pasting a friend's code puts their settings on yours.
 * Things that are only about you (spoofed name, your chat words, the ffmpeg path) stay at home.
 */
public final class ConfigShare {
   private static final Set<String> PRIVATE = Set.of("ffmpeg_path", "anti_alt_name", "anti_alt_skin", "chat_mark_words", "addons");
   /**
    * GUI scales belong to the screen they were set on: a config from someone with another monitor (or another
    * client like NoRisk) put the HUD and the menus in the top left corner. Loading a config keeps your own.
    */
   public static final Set<String> SCREEN = Set.of("gui_inventory_scale", "gui_hotbar_scale", "gui_chat_scale", "gui_hud_scale", "gui_menu_scale");

   private ConfigShare() {
   }

   /** Module settings as they are shared: everything except the private ones. */
   public static JsonObject shareable(JsonObject modules) {
      JsonObject o = modules == null ? new JsonObject() : modules.deepCopy();
      PRIVATE.forEach(o::remove);
      SCREEN.forEach(o::remove);
      return o;
   }

   /** Uploads the settings; completes with their id. */
   public static CompletableFuture<String> upload(JsonObject modules) {
      JsonObject body = new JsonObject();
      body.add("modules", shareable(modules));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/configs"))
         .timeout(Duration.ofSeconds(20L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         if (r.statusCode() != 200) {
            throw new IllegalStateException("the website said " + r.statusCode());
         }

         return JsonParser.parseString(r.body()).getAsJsonObject().get("id").getAsString();
      });
   }

   /** Downloads shared settings by id. */
   public static CompletableFuture<JsonObject> download(String id) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            if (!id.matches("[a-z0-9]{6,16}")) {
               throw new IOException("that code's settings id is broken");
            }

            HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/configs/" + id)).timeout(Duration.ofSeconds(20L)).build();
            HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
            if (r.statusCode() == 404) {
               throw new IOException("those shared settings aren't on the website any more");
            }

            if (r.statusCode() != 200) {
               throw new IOException("the website said " + r.statusCode());
            }

            return shareable(JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonObject("modules"));
         } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
         }
      });
   }

   /** Puts shared settings on yours and saves them. */
   public static void apply(JsonObject modules) {
      Effects.apply(shareable(modules));
      Effects.save();
   }
}
