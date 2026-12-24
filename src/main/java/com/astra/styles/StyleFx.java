package com.astra.styles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Settings of the kill and mace effects (config/astra/style_fx.json). "off" = none. */
public final class StyleFx {
   public static String killEffect = "off";
   public static String maceEffect = "off";
   public static int killColor = 0xB388FF;
   public static int maceColor = 0xFF8A2A;
   /** Mace effect size in % (100 = normal). */
   public static int maceSize = 100;
   public static boolean killOnlyMine = true;
   public static boolean killSound = false;
   public static int killVolume = 100;
   public static boolean outline = false;
   public static boolean outlineSelf = true;
   public static boolean outlineOthers = false;
   public static boolean outlineRainbow = false;
   public static int outlineWidth = 2;
   public static int outlineColor = 0xFF5AC8;
   public static String socialLogo = "off";
   public static String socialName = "";
   public static boolean stylesOverServer = false;
   private static boolean loaded;

   private StyleFx() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("style_fx.json");
   }

   /** Settings and cape copies from before the rename (another *_fx.json / *_capes folder) move over once. */
   private static void migrate() {
      Path dir = file().getParent();
      try (var list = Files.list(dir)) {
         for (Path p : list.toList()) {
            String n = p.getFileName().toString();
            if (n.endsWith("_fx.json") && !n.equals("style_fx.json") && !Files.exists(file())) {
               Files.move(p, file());
            } else if (n.endsWith("_capes") && !n.equals("anim_capes") && Files.isDirectory(p) && looksLikeCapes(p)) {
               Path to = dir.resolve("anim_capes");
               if (!Files.exists(to)) {
                  Files.move(p, to);
               }
            }
         }
      } catch (Exception ignored) {
      }
   }

   /** A capes folder: sub folders with a sha256 marker. */
   private static boolean looksLikeCapes(Path p) {
      try (var list = Files.list(p)) {
         return list.anyMatch(d -> Files.isRegularFile(d.resolve("sha256")));
      } catch (Exception e) {
         return false;
      }
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      migrate();
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            killEffect = o.has("kill") ? o.get("kill").getAsString() : killEffect;
            maceEffect = o.has("mace") ? o.get("mace").getAsString() : maceEffect;
            killColor = o.has("kill_color") ? o.get("kill_color").getAsInt() & 0xFFFFFF : killColor;
            maceColor = o.has("mace_color") ? o.get("mace_color").getAsInt() & 0xFFFFFF : maceColor;
            maceSize = o.has("mace_size") ? Math.max(25, Math.min(300, o.get("mace_size").getAsInt())) : maceSize;
            killOnlyMine = !o.has("kill_only_mine") || o.get("kill_only_mine").getAsBoolean();
            killSound = o.has("kill_sound") && o.get("kill_sound").getAsBoolean();
            killVolume = o.has("kill_volume") ? Math.max(5, Math.min(100, o.get("kill_volume").getAsInt())) : killVolume;
            outline = o.has("outline") && o.get("outline").getAsBoolean();
            outlineSelf = !o.has("outline_self") || o.get("outline_self").getAsBoolean();
            outlineOthers = o.has("outline_others") && o.get("outline_others").getAsBoolean();
            outlineRainbow = o.has("outline_rainbow") && o.get("outline_rainbow").getAsBoolean();
            outlineWidth = o.has("outline_width") ? Math.max(1, Math.min(6, o.get("outline_width").getAsInt())) : outlineWidth;
            outlineColor = o.has("outline_color") ? o.get("outline_color").getAsInt() & 0xFFFFFF : outlineColor;
            socialLogo = o.has("social_logo") ? o.get("social_logo").getAsString() : socialLogo;
            socialName = o.has("social_name") ? o.get("social_name").getAsString() : socialName;
            stylesOverServer = o.has("styles_over_server") && o.get("styles_over_server").getAsBoolean();
         }
      } catch (Exception e) {
         com.astra.AstraClient.LOGGER.warn("Couldn't read the style effects: {}", e.toString());
      }
   }

   public static synchronized void save() {
      JsonObject o = new JsonObject();
      o.addProperty("kill", killEffect);
      o.addProperty("mace", maceEffect);
      o.addProperty("kill_color", killColor);
      o.addProperty("mace_color", maceColor);
      o.addProperty("mace_size", maceSize);
      o.addProperty("kill_only_mine", killOnlyMine);
      o.addProperty("kill_sound", killSound);
      o.addProperty("kill_volume", killVolume);
      o.addProperty("outline", outline);
      o.addProperty("outline_self", outlineSelf);
      o.addProperty("outline_others", outlineOthers);
      o.addProperty("outline_rainbow", outlineRainbow);
      o.addProperty("outline_width", outlineWidth);
      o.addProperty("outline_color", outlineColor);
      o.addProperty("social_logo", socialLogo);
      o.addProperty("social_name", socialName);
      o.addProperty("styles_over_server", stylesOverServer);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), java.nio.charset.StandardCharsets.UTF_8);
      } catch (Exception e) {
         com.astra.AstraClient.LOGGER.warn("Couldn't save the style effects: {}", e.toString());
      }
   }
}
