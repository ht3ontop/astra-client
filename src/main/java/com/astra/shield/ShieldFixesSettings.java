package com.astra.shield;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Settings of the Shield Fixes module (config/astra/shieldfixes.json).
 * {@link #factorDelay} is ported from ShieldFixes by Walksy (MIT). The HUD/sound settings rebuild the
 * behaviour of ShieldExtensions; none of its code was used. Defaults match the originals. Colours are ARGB ints.
 */
public final class ShieldFixesSettings {
   /** When the cooldown (axe-disabled) icon is shown under the crosshair. */
   public enum CooldownMode {
      NEVER,
      OFFHAND,
      ALWAYS
   }

   // --- ShieldFixes ---
   public static boolean factorDelay = false;

   // --- rebuilt ShieldExtensions behaviour ---
   public static boolean showDelay = false;
   public static CooldownMode cooldownMode = CooldownMode.OFFHAND;
   public static int indicatorColor = 0xFFFFFFFF;
   /** The little shield under the crosshair while you raise / block (off = hidden; the cooldown icon has its own setting). */
   public static boolean crosshairIcon = true;
   public static boolean disablingSound = true;
   public static boolean blockedSound = true;

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private ShieldFixesSettings() {
   }

   public static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("shieldfixes.json");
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
         factorDelay = ShieldSettingsIo.bool(o, "factor_delay", factorDelay);
         showDelay = ShieldSettingsIo.bool(o, "show_raise_delay", showDelay);
         try {
            cooldownMode = CooldownMode.valueOf(ShieldSettingsIo.str(o, "cooldown_display", cooldownMode.name()));
         } catch (IllegalArgumentException ignored) {
            cooldownMode = CooldownMode.OFFHAND;
         }
         indicatorColor = ShieldSettingsIo.integer(o, "indicator_color", indicatorColor);
         crosshairIcon = ShieldSettingsIo.bool(o, "crosshair_icon", crosshairIcon);
         disablingSound = ShieldSettingsIo.bool(o, "axe_disable_sound", disablingSound);
         blockedSound = ShieldSettingsIo.bool(o, "shield_block_sound", blockedSound);
      } catch (Exception e) {
         System.err.println("[Astra] Could not read shieldfixes.json: " + e);
      }
   }

   public static void save() {
      JsonObject o = new JsonObject();
      o.addProperty("factor_delay", factorDelay);
      o.addProperty("show_raise_delay", showDelay);
      o.addProperty("cooldown_display", cooldownMode.name());
      o.addProperty("indicator_color", indicatorColor);
      o.addProperty("crosshair_icon", crosshairIcon);
      o.addProperty("axe_disable_sound", disablingSound);
      o.addProperty("shield_block_sound", blockedSound);
      ShieldSettingsIo.write(file(), GSON.toJson(o));
   }
}
