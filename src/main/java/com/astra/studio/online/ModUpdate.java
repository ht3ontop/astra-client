package com.astra.studio.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.jar.Manifest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.ui.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;

public final class ModUpdate {
   private static final long DELAY = 4000L;
   private static final long MIN = 1700000000L;
   private static final long MAX = 9999999999L;
   private static long build = -1L;
   private static volatile long newest;
   private static volatile String text = "";
   private static boolean shown;
   private static long worldAt;

   private ModUpdate() {
   }

   public static synchronized long build() {
      if (build < 0L) {
         build = readBuild();
      }

      return build;
   }

   private static long readBuild() {
      try {
         Optional<Path> p = ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow()).findPath("META-INF/MANIFEST.MF");
         if (p.isEmpty()) {
            return 0L;
         } else {
            long var5;
            try (InputStream in = Files.newInputStream(p.get())) {
               String v = new Manifest(in).getMainAttributes().getValue("Astra-Build");
               long b = v == null ? 0L : Long.parseLong(v.trim());
               var5 = b >= 1700000000L && b <= 9999999999L ? b : 0L;
            }

            return var5;
         }
      } catch (Exception var9) {
         return 0L;
      }
   }

   static void fromServer(JsonObject r) {
      long t = 0L;
      String x = "";

      try {
         JsonElement u = r.get("upd");
         if (u != null && u.isJsonObject()) {
            JsonObject o = u.getAsJsonObject();
            t = o.has("t") ? o.get("t").getAsLong() : 0L;
            x = o.has("x") && o.get("x").isJsonPrimitive() ? clean(o.get("x").getAsString()) : "";
         }
      } catch (Exception var6) {
         t = 0L;
         x = "";
      }

      text = x;
      newest = t >= 1700000000L && t <= 9999999999L ? t : 0L;
   }

   public static boolean outdated() {
      long b = build();
      return b > 0L && newest > b;
   }

   public static void tick(Minecraft mc) {
      if (mc.level != null && mc.player != null) {
         long now = Util.getMillis();
         if (worldAt == 0L) {
            worldAt = now;
         }

         if (!shown && now - worldAt >= 4000L && outdated()) {
            shown = true;
            String day = DateTimeFormatter.ofPattern("dd.MM.yyyy").format(Instant.ofEpochSecond(build()).atZone(ZoneId.systemDefault()));
            MutableComponent msg = Component.empty()
               .append(Component.literal("[Astra] ").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}))
               .append(
                  Component.literal(
                        Lang.t(
                           "A new version is out! Get the new jar on the Astra Discord.",
                           "Es gibt eine neue Version! Hol dir die neue Jar auf dem Astra-Discord."
                        )
                     )
                     .withStyle(ChatFormatting.YELLOW)
               )
               .append(Component.literal(Lang.t(" (yours is from ", " (deine ist vom ") + day + ")").withStyle(ChatFormatting.GRAY));
            String x = text;
            if (!x.isEmpty()) {
               msg.append(Component.literal("\n" + x).withStyle(ChatFormatting.WHITE));
            }

            mc.gui.getChat().addMessage(msg);
            OnlineCosmetics.LOGGER.info("Astra: Es gibt eine neuere Jar (diese: {}, neueste: {}) - Hinweis im Chat", build(), newest);
         }
      } else {
         worldAt = 0L;
      }
   }

   private static String clean(String s) {
      StringBuilder b = new StringBuilder();

      for (int i = 0; i < s.length() && b.length() < 150; i++) {
         char c = s.charAt(i);
         if (c == 167) {
            i++;
         } else {
            b.append(!Character.isISOControl(c) && Character.getType(c) != 16 ? c : ' ');
         }
      }

      return b.toString().replaceAll("\\s+", " ").trim();
   }

   public static synchronized void forTest(long thisBuild, long newestBuild, String x) {
      build = thisBuild;
      newest = newestBuild;
      text = clean(x);
      shown = false;
   }

   public static boolean shownForTest() {
      return shown;
   }
}
