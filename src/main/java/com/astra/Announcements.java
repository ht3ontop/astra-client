package com.astra;

import com.astra.compat.Gui;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class Announcements {
   private static final long REMIND_EVERY = 21600000L;
   private static long lastSeenPost = -1L;
   private static long lastReminder;
   private static boolean loaded;
   private static volatile JsonObject latest;
   public static final String DOWNLOAD = (com.astra.Backend.URL + "/#download");
   public static final String NEWS = (com.astra.Backend.URL + "/#news");

   private Announcements() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_news.json");
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (Files.isRegularFile(file())) {
               JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
               if (o.has("last_post")) {
                  lastSeenPost = o.get("last_post").getAsLong();
               }

               if (o.has("last_reminder")) {
                  lastReminder = o.get("last_reminder").getAsLong();
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Could not read news settings: {}", e.toString());
         }
      }
   }

   private static void save() {
      JsonObject o = new JsonObject();
      o.addProperty("last_post", lastSeenPost);
      o.addProperty("last_reminder", lastReminder);

      try {
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception var2) {
      }
   }

   public static void fetch(Minecraft client, Runnable then) {
      if (!com.astra.Backend.URL.isEmpty()) {
         HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/posts"))).timeout(Duration.ofSeconds(10L)).build();
         Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
            if (r.statusCode() == 200) {
               JsonArray posts = JsonParser.parseString(r.body()).getAsJsonArray();
               if (!posts.isEmpty()) {
                  latest = posts.get(0).getAsJsonObject();
                  if (then != null) {
                     client.execute(then);
                  }
               }
            }
         }).exceptionally(e -> null);
      }
   }

   public static void check(Minecraft client) {
      fetch(client, () -> {
         if (latest != null) {
            show(client, latest);
         }
      });
   }

   public static String newerVersion() {
      JsonObject p = latest;
      String v = p == null ? null : versionOf(p);
      return v != null && compare(v, installedVersion()) > 0 ? v : null;
   }

   public static String latestTitle() {
      JsonObject p = latest;
      return p == null ? null : p.get("title").getAsString();
   }

   private static String versionOf(JsonObject post) {
      return post.has("version") && !post.get("version").isJsonNull() ? post.get("version").getAsString().replaceFirst("^[vV]", "") : null;
   }

   private static void show(Minecraft client, JsonObject post) {
      if (client.player != null) {
         load();
         long id = post.get("id").getAsLong();
         String title = post.get("title").getAsString();
         String version = versionOf(post);
         boolean newer = version != null && compare(version, installedVersion()) > 0;
         long now = System.currentTimeMillis();
         boolean firstTime = lastSeenPost < 0L;
         boolean unseen = id > lastSeenPost;
         lastSeenPost = Math.max(lastSeenPost, id);
         if (newer) {
            if (!unseen && now - lastReminder < 21600000L) {
               save();
               return;
            }

            lastReminder = now;
         } else if (!unseen || firstTime || version != null) {
            save();
            return;
         }

         save();
         MutableComponent msg = Component.literal("✦ ")
            .withStyle(ChatFormatting.LIGHT_PURPLE)
            .append(Component.literal("Astra").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
            .append(Component.literal(newer ? "  " + version + " is out! " : "  ").withStyle(ChatFormatting.WHITE))
            .append(Component.literal(title).withStyle(ChatFormatting.GRAY));
         msg.append(Component.literal("  "));
         if (newer) {
            msg.append(
                  link("[Download]", (com.astra.Backend.URL + "/#download"), "Download " + version + " from the website", ChatFormatting.GREEN)
               )
               .append(Component.literal(" "));
         }

         msg.append(link("[What's new]", (com.astra.Backend.URL + "/#news"), "Read the full update on the website", ChatFormatting.AQUA));
         client.gui.getChat().addMessage(msg);
         if (com.astra.gui.lab.Lab.on()) {
            com.astra.gui.AstraToast.show(null, newer ? "Astra " + version + " is out!" : "Astra", newer ? "Click [Download] in chat" : title);
         } else {
            SystemToast.add(
               client.getToastManager(),
               SystemToastId.PERIODIC_NOTIFICATION,
               Component.literal(newer ? "Astra " + version + " is out!" : "Astra").withStyle(ChatFormatting.LIGHT_PURPLE),
               Component.literal(newer ? "Click [Download] in chat" : title)
            );
         }
      }
   }

   private static Component link(String label, String url, String hover, ChatFormatting colour) {
      Style s = Style.EMPTY.withColor(colour).withUnderlined(true);
      return Component.literal(label).setStyle(Gui.hover(Gui.openUrl(s, url), Component.literal(hover)));
   }

   public static String installedVersion() {
      return FabricLoader.getInstance().getModContainer("astra").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
   }

   /**
    * Compares two versions. The old astra versions (4.x and up) count as older than every Astra
    * Client version (which started again at 1.2.0).
    */
   public static int compare(String a, String b) {
      String[] x = era(a).split("[.\\-+]");
      String[] y = era(b).split("[.\\-+]");

      for (int i = 0; i < Math.max(x.length, y.length); i++) {
         int p = i < x.length ? num(x[i]) : 0;
         int q = i < y.length ? num(y[i]) : 0;
         if (p != q) {
            return Integer.compare(p, q);
         }
      }

      return 0;
   }

   private static String era(String v) {
      return (num(v.split("[.\\-+]")[0]) >= 4 ? "0." : "1.") + v;
   }

   private static int num(String s) {
      try {
         return Integer.parseInt(s.replaceAll("\\D.*$", ""));
      } catch (NumberFormatException e) {
         return 0;
      }
   }
}
