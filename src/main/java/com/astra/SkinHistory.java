package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Every skin each of your accounts has worn (seen in its game profile or set through Astra), so the wardrobe can put
 * an old one back on - per account: switching accounts shows that account's skins and the skin it really wears.
 * Only Mojang's texture URLs are kept (config/astra/skin_history.json); wearing one again sends that URL to Mojang.
 */
public final class SkinHistory {
   public record Entry(String url, boolean slim, long seen) {
   }

   private static final int MAX = 60;
   private static final Map<String, List<Entry>> BY_ACCOUNT = new LinkedHashMap<>();
   /** The skin each account wears right now, as Mojang last told us (not just the newest in the list). */
   private static final Map<String, String> WORN = new LinkedHashMap<>();
   private static List<Entry> legacy = List.of();
   private static boolean loaded;

   private SkinHistory() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("skin_history.json");
   }

   /** The account the game is signed in with now. */
   public static String account() {
      try {
         UUID id = Minecraft.getInstance().getUser().getProfileId();
         return id == null ? "offline" : id.toString();
      } catch (Exception e) {
         return "offline";
      }
   }

   private static List<Entry> list(String account) {
      List<Entry> l = BY_ACCOUNT.computeIfAbsent(account, k -> new ArrayList<>());
      if (!legacy.isEmpty()) {
         // Skins from before the history was per account belong to the first account that opens it.
         for (Entry e : legacy) {
            if (l.stream().noneMatch(x -> x.url.equals(e.url))) {
               l.add(e);
            }
         }
         legacy = List.of();
         save();
      }
      return l;
   }

   /** This account's skins, newest first. */
   public static synchronized List<Entry> all() {
      load();
      return List.copyOf(list(account()));
   }

   /** Remembers a skin for the account signed in now (moves it to the front if it's known) and marks it worn. */
   public static synchronized void record(String url, boolean slim) {
      record(account(), url, slim);
   }

   public static synchronized void record(String account, String url, boolean slim) {
      if (url == null || url.isBlank() || account == null) {
         return;
      }
      load();
      String u = url.replace("http://", "https://");
      List<Entry> l = list(account);
      l.removeIf(e -> e.url.equals(u));
      l.add(0, new Entry(u, slim, System.currentTimeMillis()));
      while (l.size() > MAX) {
         l.remove(l.size() - 1);
      }
      WORN.put(account, u);
      save();
   }

   /** Takes a skin out of this account's list. */
   public static synchronized void remove(String url) {
      load();
      list(account()).removeIf(e -> e.url.equals(url));
      save();
   }

   /** The skin in a game profile (the "textures" property the launcher gave the game). */
   public static void fromProfile(GameProfile profile) {
      try {
         for (Property p : profile.properties().get("textures")) {
            JsonObject o = JsonParser.parseString(new String(Base64.getDecoder().decode(p.value()), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject skin = o.getAsJsonObject("textures").getAsJsonObject("SKIN");
            if (skin != null && skin.has("url")) {
               boolean slim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
               record(profile.id() == null ? account() : profile.id().toString(), skin.get("url").getAsString(), slim);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.debug("No skin in the game profile: {}", e.toString());
      }
   }

   /** The skin this account wears now. */
   public static synchronized String current() {
      load();
      String a = account();
      String w = WORN.get(a);
      if (w != null) {
         return w;
      }
      List<Entry> l = list(a);
      return l.isEmpty() ? null : l.get(0).url;
   }

   private static void load() {
      if (loaded) {
         return;
      }
      loaded = true;
      try {
         if (!Files.isRegularFile(file())) {
            return;
         }
         JsonElement root = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8));
         if (root.isJsonArray()) {
            // The old file: one list for every account.
            legacy = parse(root.getAsJsonArray());
            return;
         }
         JsonObject o = root.getAsJsonObject();
         if (o.has("accounts")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("accounts").entrySet()) {
               BY_ACCOUNT.put(e.getKey(), parse(e.getValue().getAsJsonArray()));
            }
         }
         if (o.has("worn")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("worn").entrySet()) {
               WORN.put(e.getKey(), e.getValue().getAsString());
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read skin_history.json: {}", e.toString());
         AtomicIo.keepBroken(file());
      }
   }

   private static List<Entry> parse(JsonArray a) {
      List<Entry> l = new ArrayList<>();
      for (JsonElement el : a) {
         JsonObject o = el.getAsJsonObject();
         l.add(new Entry(o.get("url").getAsString(), o.has("slim") && o.get("slim").getAsBoolean(), o.has("seen") ? o.get("seen").getAsLong() : 0L));
      }
      return l;
   }

   private static void save() {
      try {
         JsonObject root = new JsonObject();
         JsonObject accounts = new JsonObject();
         for (Map.Entry<String, List<Entry>> acc : BY_ACCOUNT.entrySet()) {
            JsonArray a = new JsonArray();
            for (Entry e : acc.getValue()) {
               JsonObject o = new JsonObject();
               o.addProperty("url", e.url);
               o.addProperty("slim", e.slim);
               o.addProperty("seen", e.seen);
               a.add(o);
            }
            accounts.add(acc.getKey(), a);
         }
         root.add("accounts", accounts);
         JsonObject worn = new JsonObject();
         WORN.forEach(worn::addProperty);
         root.add("worn", worn);
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), root.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save skin_history.json: {}", e.toString());
      }
   }
}
