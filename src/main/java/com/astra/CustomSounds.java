package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Your own sounds (.ogg files you pick): one for the totem pop and one per emote. They stay on this
 * PC (config/astra/sounds) and are copied into astra's resource pack whenever it's built, as
 * astra:custom/<name>; the totem one replaces Minecraft's item.totem.use.
 */
public final class CustomSounds {
   private static final long MAX = 12L * 1024 * 1024;

   private CustomSounds() {
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("sounds");
   }

   private static Path file(String name) {
      return dir().resolve(name + ".ogg");
   }

   private static final java.util.Map<String, long[]> HAS = new java.util.concurrent.ConcurrentHashMap<>();

   /** Whether this own sound exists (cached 2 s - the menu asks every frame). */
   public static boolean has(String name) {
      long now = System.currentTimeMillis();
      long[] c = HAS.get(name);
      if (c != null && now - c[1] < 2000L) {
         return c[0] == 1L;
      }

      boolean yes = Files.isRegularFile(file(name));
      HAS.put(name, new long[]{yes ? 1L : 0L, now});
      return yes;
   }

   /** Uses an .ogg file as the sound `name` ("totem" or "emote_<id>"). Returns null or what's wrong. */
   public static String set(String name, Path ogg) {
      HAS.remove(name);
      try {
         byte[] head = new byte[4];
         try (var in = Files.newInputStream(ogg)) {
            if (in.read(head) != 4 || head[0] != 'O' || head[1] != 'g' || head[2] != 'g' || head[3] != 'S') {
               return "Minecraft only plays .ogg (Ogg Vorbis) files — convert it to .ogg first";
            }
         }

         if (Files.size(ogg) > MAX) {
            return "that file is too big (12 MB max)";
         }

         Files.createDirectories(dir());
         Files.copy(ogg, file(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
         rebuild();
         return null;
      } catch (Exception e) {
         return e.getMessage() == null ? e.toString() : e.getMessage();
      }
   }

   public static void remove(String name) {
      HAS.remove(name);
      try {
         Files.deleteIfExists(file(name));
      } catch (Exception ignored) {
      }

      rebuild();
   }

   /** Rebuilds astra's pack with the current looks so the sound change loads. */
   private static void rebuild() {
      Minecraft.getInstance().execute(() -> PackBuilder.applyAsync(
         AstraConfig.all(), VariantRegistry.get(), AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
      ));
   }

   /** Called while astra's pack is built: copies the sounds in and writes the sounds.json files. */
   static void writeInto(Path packRoot) {
      try {
         if (!Files.isDirectory(dir())) {
            return;
         }

         List<String> names = new ArrayList<>();
         try (var files = Files.list(dir())) {
            for (Path f : files.toList()) {
               String n = f.getFileName().toString();
               if (n.endsWith(".ogg") && n.matches("[a-z0-9_]+\\.ogg")) {
                  names.add(n.substring(0, n.length() - 4));
               }
            }
         }

         if (names.isEmpty()) {
            return;
         }

         Path target = packRoot.resolve("assets/astra/sounds/custom");
         Files.createDirectories(target);
         StringBuilder astra = new StringBuilder("{\n");
         for (String n : names) {
            Files.copy(file(n), target.resolve(n + ".ogg"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            if (astra.length() > 2) {
               astra.append(",\n");
            }

            // Emote sounds stream (they can be long songs); played as astra:emote.<id>.
            astra.append("  \"").append(n.replace('_', '.')).append("\": {\"sounds\": [{\"name\": \"astra:custom/").append(n).append("\", \"stream\": true}]}");
         }

         astra.append("\n}\n");
         com.astra.AtomicIo.writeString(packRoot.resolve("assets/astra/sounds.json"), astra.toString());
         if (names.contains("totem")) {
            Path mc = packRoot.resolve("assets/minecraft");
            Files.createDirectories(mc);
            com.astra.AtomicIo.writeString(mc.resolve("sounds.json"), "{\n  \"item.totem.use\": {\"replace\": true, \"sounds\": [\"astra:custom/totem\"]}\n}\n");
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't add custom sounds to the pack: {}", e.toString());
      }
   }
}
