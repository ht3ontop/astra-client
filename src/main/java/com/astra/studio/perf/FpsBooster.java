package com.astra.studio.perf;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.CloudStatus;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.OptionInstance;
import org.slf4j.LoggerFactory;

public final class FpsBooster {
   private static final List<FpsBooster.Tweak<?>> TWEAKS = List.of(
      new FpsBooster.Tweak<>("clouds", Options::cloudStatus, v -> CloudStatus.OFF, CloudStatus::valueOf),
      new FpsBooster.Tweak<>("shadows", Options::entityShadows, v -> false, Boolean::valueOf),
      new FpsBooster.Tweak<>("particles", Options::particles, v -> v == ParticleStatus.ALL ? ParticleStatus.DECREASED : v, ParticleStatus::valueOf),
      new FpsBooster.Tweak<>("biomeBlend", Options::biomeBlendRadius, v -> 0, Integer::valueOf),
      new FpsBooster.Tweak<>("vsync", Options::enableVsync, v -> false, Boolean::valueOf),
      new FpsBooster.Tweak<>("maxFps", Options::framerateLimit, v -> 260, Integer::valueOf),
      new FpsBooster.Tweak<>("chunks", Options::prioritizeChunkUpdates, v -> PrioritizeChunkUpdates.NONE, PrioritizeChunkUpdates::valueOf),
      new FpsBooster.Tweak<>("leaves", Options::cutoutLeaves, v -> false, Boolean::valueOf),
      new FpsBooster.Tweak<>("transparency", Options::improvedTransparency, v -> false, Boolean::valueOf),
      new FpsBooster.Tweak<>("weather", Options::weatherRadius, v -> Math.min(v, 5), Integer::valueOf),
      new FpsBooster.Tweak<>("chunkFade", Options::chunkSectionFadeInTime, v -> 0.0, Double::valueOf),
      new FpsBooster.Tweak<>("filtering", Options::textureFiltering, v -> TextureFilteringMethod.NONE, TextureFilteringMethod::valueOf),
      new FpsBooster.Tweak<>("vignette", Options::vignette, v -> false, Boolean::valueOf)
   );
   private static Map<String, String> before;
   private static boolean loaded;
   private static final String FPS_OLD = "fps_before";
   private static final String FPS_NEW = "fps_after";
   public static final int SECONDS = 10;
   private static final int SETTLE = 4;
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static final int[] SAMPLES = new int[10];
   private static int ticks;
   private static int calm;
   private static int count;
   private static int lastFps;
   private static long lastFpsAt;
   private static Object world;

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax-fpsbooster.json");
   }

   public static void tick(Minecraft mc) {
      if (!loaded) {
         loaded = true;
         before = read();
      }

      measure(mc);
      boolean on = ModConfig.get().fpsBooster;
      if (on != (before != null)) {
         forget();
         if (on) {
            start(mc.options);
         } else {
            stop(mc.options);
         }

         mc.options.save();
         LoggerFactory.getLogger("Astra").info("FPS-Booster {} (FPS davor: {})", on ? "an" : "aus", fpsBefore());
      }
   }

   private static void start(Options o) {
      Map<String, String> old = new LinkedHashMap<>();

      for (FpsBooster.Tweak<?> t : TWEAKS) {
         String was = t.apply(o);
         if (was != null) {
            old.put(t.key(), was);
         }
      }

      if (lastFps > 0 && Util.getMillis() - lastFpsAt < 120000L) {
         old.put("fps_before", String.valueOf(lastFps));
      }

      lastFps = 0;
      before = old;
      write();
   }

   private static void write() {
      try {
         Files.writeString(file(), new Gson().toJson(before));
      } catch (Exception var1) {
         LoggerFactory.getLogger("Astra").warn("FPS-Booster: alte Werte nicht gespeichert", var1);
      }
   }

   private static void forget() {
      count = 0;
      calm = 0;
      ticks = 0;
   }

   private static void measure(Minecraft mc) {
      if (mc.level != world) {
         world = mc.level;
         lastFps = 0;
         forget();
      }

      if (mc.level != null && mc.screen == null && mc.getOverlay() == null && !mc.isPaused() && (mc.isWindowActive() || TEST)) {
         if (++ticks % 20 == 0 && ++calm > 4) {
            SAMPLES[count++ % 10] = mc.getFps();
            if (count >= 10) {
               int sum = 0;

               for (int s : SAMPLES) {
                  sum += s;
               }

               lastFps = Math.max(1, sum / 10);
               lastFpsAt = Util.getMillis();
               if (before != null && fpsBefore() != 0 && fpsAfter() == 0) {
                  before.put("fps_after", String.valueOf(lastFps));
                  write();
                  if (mc.player != null) {
                     Component text = Component.literal("FPS-Booster: " + fpsBefore() + " → " + fpsAfter() + " FPS");
                     mc.player.displayClientMessage(text, true);
                  }
               }
            }
         }
      } else {
         forget();
      }
   }

   public static int fpsBefore() {
      return number("fps_before");
   }

   public static int fpsAfter() {
      return number("fps_after");
   }

   public static boolean ready() {
      return lastFps > 0 && Util.getMillis() - lastFpsAt < 120000L;
   }

   private static int number(String key) {
      try {
         return before == null ? 0 : Integer.parseInt(before.getOrDefault(key, "0"));
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private static void stop(Options o) {
      for (FpsBooster.Tweak<?> t : TWEAKS) {
         String was = before.get(t.key());
         if (was != null) {
            try {
               t.restore(o, was);
            } catch (IllegalArgumentException var6) {
            }
         }
      }

      lastFps = fpsBefore();
      lastFpsAt = Util.getMillis();
      before = null;

      try {
         Files.deleteIfExists(file());
      } catch (Exception var5) {
         LoggerFactory.getLogger("Astra").warn("FPS-Booster: Datei nicht geloescht", var5);
      }
   }

   private static Map<String, String> read() {
      try {
         if (!Files.exists(file())) {
            return null;
         } else {
            Map<String, String> m = (Map<String, String>)new Gson()
               .fromJson(Files.readString(file()), (new TypeToken<LinkedHashMap<String, String>>() {}).getType());
            return (Map<String, String>)(m == null ? new LinkedHashMap<>() : m);
         }
      } catch (Exception var1) {
         return new LinkedHashMap<>();
      }
   }

   public static String optionsForTest() {
      StringBuilder s = new StringBuilder();

      for (FpsBooster.Tweak<?> t : TWEAKS) {
         s.append(t.key()).append('=').append(t.option().apply(Minecraft.getInstance().options).get()).append(' ');
      }

      return s + "gemerkt=" + before;
   }

   private FpsBooster() {
   }

   private record Tweak<T>(String key, Function<Options, OptionInstance<T>> option, UnaryOperator<T> boost, Function<String, T> parse) {
      String apply(Options o) {
         OptionInstance<T> opt = this.option.apply(o);
         T old = (T)opt.get();
         T fast = this.boost.apply(old);
         if (fast.equals(old)) {
            return null;
         } else {
            opt.set(fast);
            return old instanceof Enum<?> e ? e.name() : old.toString();
         }
      }

      void restore(Options o, String text) {
         OptionInstance<T> opt = this.option.apply(o);
         T old = this.parse.apply(text);
         if (opt.get().equals(this.boost.apply(old))) {
            opt.set(old);
         }
      }
   }
}
