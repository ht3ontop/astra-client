package com.astra.shield;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Settings of the Shield Status module (config/astra/shieldstatus.json).
 * Port of the ShieldStatus config by Walksy (MIT), without WalksyLib. Defaults match the original.
 * Colours are ARGB ints.
 */
public final class ShieldStatusSettings {
   /** Whose shields get coloured. */
   public enum ShownPlayers {
      ALL,
      SELF_ONLY,
      OTHER_PLAYERS_ONLY;

      public ShownPlayers next() {
         ShownPlayers[] values = values();
         return values[(this.ordinal() + 1) % values.length];
      }

      public String pretty() {
         return switch (this) {
            case ALL -> "All";
            case SELF_ONLY -> "Self Only";
            case OTHER_PLAYERS_ONLY -> "Other Players Only";
         };
      }
   }

   public static final int DEFAULT_ENABLED_COLOR = 0xFF00FF00;
   public static final int DEFAULT_USING_COLOR = 0xFF00FF00;
   public static final int DEFAULT_RISING_COLOR = 0xFFFFFF00;
   public static final int DEFAULT_DISABLED_COLOR = 0xFFFF0000;

   public static ShownPlayers shownPlayers = ShownPlayers.ALL;
   /** How see-through the shield is, in percent (0 = solid). */
   public static int transparency = 0;
   public static boolean colorInterpolation = false;
   public static boolean grayscaleTexture = false;
   public static boolean customEnabledShieldColor = true;
   public static int enabledColor = DEFAULT_ENABLED_COLOR;
   public static boolean customDisabledShieldColor = true;
   public static int disabledColor = DEFAULT_DISABLED_COLOR;
   public static boolean customRisingShieldColor = false;
   public static int risingColor = DEFAULT_RISING_COLOR;
   public static boolean customUsingShieldColor = false;
   public static int usingColor = DEFAULT_USING_COLOR;

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private ShieldStatusSettings() {
   }

   public static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("shieldstatus.json");
   }

   public static void load() {
      try {
         Path f = file();
         if (!Files.exists(f)) {
            return;
         }
         JsonObject o = GSON.fromJson(Files.readString(f), JsonObject.class);
         if (o == null) {
            return;
         }
         try {
            shownPlayers = ShownPlayers.valueOf(ShieldSettingsIo.str(o, "shown_players", shownPlayers.name()));
         } catch (IllegalArgumentException ignored) {
            shownPlayers = ShownPlayers.ALL;
         }
         transparency = Math.max(0, Math.min(95, ShieldSettingsIo.integer(o, "transparency", transparency)));
         colorInterpolation = ShieldSettingsIo.bool(o, "color_interpolation", colorInterpolation);
         grayscaleTexture = ShieldSettingsIo.bool(o, "grayscale_texture", grayscaleTexture);
         customEnabledShieldColor = ShieldSettingsIo.bool(o, "custom_enabled_color", customEnabledShieldColor);
         enabledColor = ShieldSettingsIo.integer(o, "enabled_color", enabledColor);
         customDisabledShieldColor = ShieldSettingsIo.bool(o, "custom_disabled_color", customDisabledShieldColor);
         disabledColor = ShieldSettingsIo.integer(o, "disabled_color", disabledColor);
         customRisingShieldColor = ShieldSettingsIo.bool(o, "custom_rising_color", customRisingShieldColor);
         risingColor = ShieldSettingsIo.integer(o, "rising_color", risingColor);
         customUsingShieldColor = ShieldSettingsIo.bool(o, "custom_active_color", customUsingShieldColor);
         usingColor = ShieldSettingsIo.integer(o, "active_color", usingColor);
      } catch (Exception e) {
         System.err.println("[Astra] Could not read shieldstatus.json: " + e);
      }
   }

   public static void save() {
      JsonObject o = new JsonObject();
      o.addProperty("shown_players", shownPlayers.name());
      o.addProperty("transparency", transparency);
      o.addProperty("color_interpolation", colorInterpolation);
      o.addProperty("grayscale_texture", grayscaleTexture);
      o.addProperty("custom_enabled_color", customEnabledShieldColor);
      o.addProperty("enabled_color", enabledColor);
      o.addProperty("custom_disabled_color", customDisabledShieldColor);
      o.addProperty("disabled_color", disabledColor);
      o.addProperty("custom_rising_color", customRisingShieldColor);
      o.addProperty("rising_color", risingColor);
      o.addProperty("custom_active_color", customUsingShieldColor);
      o.addProperty("active_color", usingColor);
      ShieldSettingsIo.write(file(), GSON.toJson(o));
   }

   /** Was the "Cycle Shown Players" key of the original: ALL → SELF_ONLY → OTHER_PLAYERS_ONLY. Saves. */
   public static ShownPlayers cycleShownPlayers() {
      shownPlayers = shownPlayers.next();
      save();
      return shownPlayers;
   }
}
