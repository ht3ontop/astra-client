package com.astra;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/**
 * Performance tab: Minecraft's own video settings in one place, plus "FPS Boost", which sets the
 * ones that cost FPS without changing the game much, and keeps the old values to restore them.
 */
public final class PerfVideo {
   private PerfVideo() {
   }

   public static Options options() {
      return Minecraft.getInstance().options;
   }

   /** Sets a vanilla option and writes options.txt (vanilla reacts itself, e.g. reloads chunks). */
   public static <T> void set(OptionInstance<T> option, T value) {
      if (!value.equals(option.get())) {
         option.set(value);
         options().save();
      }
   }

   public static int clouds() {
      return options().cloudStatus().get().ordinal();
   }

   public static void clouds(int i) {
      set(options().cloudStatus(), CloudStatus.values()[Math.max(0, Math.min(CloudStatus.values().length - 1, i))]);
   }

   public static int particles() {
      return options().particles().get().ordinal();
   }

   public static void particles(int i) {
      set(options().particles(), ParticleStatus.values()[Math.max(0, Math.min(ParticleStatus.values().length - 1, i))]);
   }

   private static Path backupFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_perf_backup.json");
   }

   public static boolean hasBackup() {
      return Files.isRegularFile(backupFile());
   }

   /** FPS Boost: saves the current values, then sets the fast ones. Render distance stays yours. */
   public static void boost() {
      Options o = options();
      JsonObject b = new JsonObject();
      b.addProperty("vsync", o.enableVsync().get());
      b.addProperty("max_fps", o.framerateLimit().get());
      b.addProperty("clouds", clouds());
      b.addProperty("particles", particles());
      b.addProperty("entity_shadows", o.entityShadows().get());
      b.addProperty("biome_blend", o.biomeBlendRadius().get());
      b.addProperty("fade_in", o.chunkSectionFadeInTime().get());
      b.addProperty("weather_radius", o.weatherRadius().get());
      b.addProperty("menu_blur", o.menuBackgroundBlurriness().get());
      b.addProperty("unfocused_fps", Effects.perfUnfocusedFps);
      b.addProperty("menu_fps", Effects.perfMenuFps);
      b.addProperty("no_particle_physics", Effects.perfNoParticlePhysics);
      b.addProperty("block_entity_distance", Effects.perfBlockEntityDistance);
      try {
         com.astra.AtomicIo.writeString(backupFile(), b.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save the video settings before FPS Boost", e);
      }

      set(o.enableVsync(), false);
      set(o.framerateLimit(), 260);
      clouds(CloudStatus.OFF.ordinal());
      particles(ParticleStatus.DECREASED.ordinal());
      set(o.entityShadows(), false);
      set(o.biomeBlendRadius(), 0);
      set(o.chunkSectionFadeInTime(), 0.0);
      set(o.weatherRadius(), 5);
      set(o.menuBackgroundBlurriness(), 0);
      Effects.perfUnfocusedFps = 30;
      Effects.perfMenuFps = 120;
      Effects.perfNoParticlePhysics = true;
      Effects.perfBlockEntityDistance = 48;
      Effects.save();
   }

   /** Puts back what FPS Boost changed. */
   public static boolean restore() {
      try {
         JsonObject b = com.google.gson.JsonParser.parseString(Files.readString(backupFile(), StandardCharsets.UTF_8)).getAsJsonObject();
         Options o = options();
         set(o.enableVsync(), b.get("vsync").getAsBoolean());
         set(o.framerateLimit(), b.get("max_fps").getAsInt());
         clouds(b.get("clouds").getAsInt());
         particles(b.get("particles").getAsInt());
         set(o.entityShadows(), b.get("entity_shadows").getAsBoolean());
         set(o.biomeBlendRadius(), b.get("biome_blend").getAsInt());
         set(o.chunkSectionFadeInTime(), b.get("fade_in").getAsDouble());
         set(o.weatherRadius(), b.get("weather_radius").getAsInt());
         set(o.menuBackgroundBlurriness(), b.get("menu_blur").getAsInt());
         Effects.perfUnfocusedFps = b.get("unfocused_fps").getAsInt();
         Effects.perfMenuFps = b.get("menu_fps").getAsInt();
         Effects.perfNoParticlePhysics = b.get("no_particle_physics").getAsBoolean();
         Effects.perfBlockEntityDistance = b.get("block_entity_distance").getAsInt();
         Effects.save();
         Files.deleteIfExists(backupFile());
         return true;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't restore the video settings", e);
         return false;
      }
   }
}
