package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Auto Text: chat messages (or commands with "/") on keys, and an automatic message after you
 * kill someone. Keys are polled (no input hooks), only in game with no menu open.
 * Saved in config/astra/autotext.json.
 */
public final class AutoText {
   public static final int SLOTS = 5;
   public static final String[] TEXT = new String[SLOTS];
   public static final int[] KEY = new int[SLOTS];
   public static boolean autoGg;
   public static String ggText = "gg";
   private static final boolean[] WAS_DOWN = new boolean[SLOTS];
   private static final long[] LAST = new long[SLOTS];
   private static boolean loaded;

   static {
      for (int i = 0; i < SLOTS; i++) {
         TEXT[i] = "";
         KEY[i] = -1;
      }
   }

   private AutoText() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("autotext.json");
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            autoGg = o.has("auto_gg") && o.get("auto_gg").getAsBoolean();
            ggText = o.has("gg_text") ? o.get("gg_text").getAsString() : ggText;
            if (o.has("macros")) {
               JsonArray a = o.getAsJsonArray("macros");
               for (int i = 0; i < Math.min(SLOTS, a.size()); i++) {
                  JsonObject m = a.get(i).getAsJsonObject();
                  TEXT[i] = m.has("text") ? m.get("text").getAsString() : "";
                  KEY[i] = m.has("key") ? m.get("key").getAsInt() : -1;
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read autotext.json: {}", e.toString());
      }
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("auto_gg", autoGg);
         o.addProperty("gg_text", ggText);
         JsonArray a = new JsonArray();
         for (int i = 0; i < SLOTS; i++) {
            JsonObject m = new JsonObject();
            m.addProperty("text", TEXT[i]);
            m.addProperty("key", KEY[i]);
            a.add(m);
         }

         o.add("macros", a);
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save autotext.json: {}", e.toString());
      }
   }

   /** Sends a message, or a command when it starts with "/". */
   public static void send(String text) {
      Minecraft mc = Minecraft.getInstance();
      String t = text.trim();
      if (t.isEmpty() || mc.getConnection() == null) {
         return;
      }

      if (t.startsWith("/")) {
         mc.getConnection().sendCommand(t.substring(1));
      } else {
         mc.getConnection().sendChat(t);
      }
   }

   /** Every client tick: macro keys. */
   public static void tick(Minecraft mc) {
      load();
      if (mc.player == null || mc.screen != null) {
         java.util.Arrays.fill(WAS_DOWN, false);
         return;
      }

      long window = mc.getWindow().handle();
      long now = System.currentTimeMillis();
      for (int i = 0; i < SLOTS; i++) {
         int key = KEY[i];
         boolean down = key >= 0 && com.astra.compat.Keys.down(key);
         if (down && !WAS_DOWN[i] && now - LAST[i] > 1000L && !TEXT[i].isBlank() && KeyCombo.isClean(key)) {
            LAST[i] = now;
            send(TEXT[i]);
         }

         WAS_DOWN[i] = down;
      }
   }

   /** You killed someone. */
   public static void onKill() {
      load();
      if (autoGg && !ggText.isBlank()) {
         send(ggText);
      }
   }
}
