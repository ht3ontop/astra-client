package com.astra.studio.preview;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Stream;
import com.astra.studio.access.Vault;
import com.astra.studio.view.SkyPacks;
import com.mojang.blaze3d.platform.NativeImage;

final class SkyComposer {
   static final int SIZE = 128;

   static NativeImage compose(Path root) throws IOException {
      List<SkyComposer.Layer> layers = fabricSkyboxes(root);
      if (layers.isEmpty()) {
         layers = optifine(root, root.resolve("assets/minecraft/optifine/sky/world0"));
      }

      if (layers.isEmpty()) {
         layers = optifine(root, root.resolve("assets/minecraft/mcpatcher/sky/world0"));
      }

      if (layers.isEmpty()) {
         return null;
      } else {
         layers.sort(Comparator.comparingInt(SkyComposer.Layer::priority).thenComparingInt(SkyComposer.Layer::order));
         SkyComposer.Phase[] phases = SkyComposer.Phase.values();
         float[][] base = new float[phases.length][];

         for (int p = 0; p < phases.length; p++) {
            base[p] = background(phases[p]);
         }

         Map<Path, float[]> crops = new HashMap<>();
         boolean any = false;

         for (SkyComposer.Layer layer : layers) {
            float[] src = layer.texture() == null ? solid(layer.color()) : crops.computeIfAbsent(layer.texture(), SkyComposer::loadCrop);
            if (src != null) {
               any = true;

               for (int p = 0; p < phases.length; p++) {
                  float strength = fade(layer.fade(), phases[p].time) * layer.maxAlpha();
                  if (strength > 0.001F) {
                     blend(base[p], src, layer.blend(), strength);
                  }
               }
            }
         }

         if (!any) {
            return null;
         } else {
            NativeImage out = new NativeImage(128 * phases.length, 128, false);

            for (int px = 0; px < phases.length; px++) {
               float[] pxx = base[px];

               for (int y = 0; y < 128; y++) {
                  for (int x = 0; x < 128; x++) {
                     int i = (y * 128 + x) * 3;
                     out.setPixel(px * 128 + x, y, 0xFF000000 | channel(pxx[i]) << 16 | channel(pxx[i + 1]) << 8 | channel(pxx[i + 2]));
                  }
               }
            }

            return out;
         }
      }
   }

   private static List<SkyComposer.Layer> fabricSkyboxes(Path root) throws IOException {
      Path dir = root.resolve("assets/fabricskyboxes/sky");
      List<SkyComposer.Layer> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      } else {
         List<Path> files;
         try (Stream<Path> s = Files.walk(dir)) {
            files = s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
         }

         int order = 0;

         for (Path f : files) {
            JsonObject json;
            try (Reader r = Vault.reader(f)) {
               json = JsonParser.parseReader(r).getAsJsonObject();
            } catch (Exception var21) {
               continue;
            }

            if (overworld(json)) {
               String type = string(json, "type", "");
               JsonObject props = object(json, "properties");
               int priority = props != null && props.has("priority") ? props.get("priority").getAsInt() : 0;
               float maxAlpha = props != null && props.has("maxAlpha") ? props.get("maxAlpha").getAsFloat() : 1.0F;
               int[] fade = fsbFade(props == null ? null : object(props, "fade"));
               SkyComposer.Blend blend = blend(json.get("blend"), SkyComposer.Blend.ALPHA);
               Path texture = null;
               int color = 0;
               if (type.contains("monocolor") || type.contains("mono-color")) {
                  JsonObject c = object(json, "color");
                  if (c == null) {
                     continue;
                  }

                  color = rgb(c.get("red"), c.get("green"), c.get("blue"));
                  maxAlpha *= c.has("alpha") ? c.get("alpha").getAsFloat() : 1.0F;
               } else if (json.has("texture")) {
                  texture = resolveId(root, json.get("texture").getAsString());
               } else if (object(json, "textures") != null) {
                  JsonObject t = object(json, "textures");
                  if (t.has("north")) {
                     texture = resolveId(root, t.get("north").getAsString());
                  }
               }

               if (texture != null || color != 0) {
                  out.add(new SkyComposer.Layer(texture, color, blend, fade, maxAlpha, priority, order++));
               }
            }
         }

         return out;
      }
   }

   private static List<SkyComposer.Layer> optifine(Path root, Path dir) throws IOException {
      List<SkyComposer.Layer> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      } else {
         List<Path> files;
         try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.getFileName().toString().matches("sky\\d+\\.properties"))
               .sorted(Comparator.comparingInt(p -> Integer.parseInt(p.getFileName().toString().replaceAll("\\D", ""))))
               .toList();
         }

         int order = 0;

         for (Path f : files) {
            Properties props = new Properties();

            try (InputStream in = Vault.open(f)) {
               props.load(in);
            } catch (Exception var17) {
               continue;
            }

            String name = f.getFileName().toString().replace(".properties", ".png");
            String source = props.getProperty("source", "./" + name).trim();
            Path texture;
            if (source.startsWith("./")) {
               texture = dir.resolve(source.substring(2));
            } else if (source.contains(":")) {
               texture = resolveId(root, source);
            } else {
               texture = root.resolve("assets/minecraft/" + source);
            }

            texture = SkyPacks.linked(texture);
            if (Files.isRegularFile(texture)) {
               int[] fade = null;
               if (props.getProperty("startFadeIn") != null) {
                  fade = new int[]{
                     ofTime(props.getProperty("startFadeIn")),
                     ofTime(props.getProperty("endFadeIn")),
                     ofTime(props.getProperty("startFadeOut")),
                     ofTime(props.getProperty("endFadeOut"))
                  };
               }

               SkyComposer.Blend blend = blend(props.getProperty("blend", "add"), SkyComposer.Blend.ADD);
               out.add(new SkyComposer.Layer(texture, 0, blend, fade, 1.0F, 0, order++));
            }
         }

         return out;
      }
   }

   private static boolean overworld(JsonObject json) {
      JsonObject cond = object(json, "conditions");
      if (cond != null && cond.has("worlds")) {
         for (JsonElement w : cond.getAsJsonArray("worlds")) {
            if (w.getAsString().endsWith("overworld")) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private static int[] fsbFade(JsonObject fade) {
      return fade != null && (!fade.has("alwaysOn") || !fade.get("alwaysOn").getAsBoolean()) && fade.has("startFadeIn")
         ? new int[]{tick(fade, "startFadeIn"), tick(fade, "endFadeIn"), tick(fade, "startFadeOut"), tick(fade, "endFadeOut")}
         : null;
   }

   private static int tick(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? Math.round(e.getAsFloat()) : 0;
   }

   private static int ofTime(String hhmm) {
      if (hhmm == null) {
         return 0;
      } else {
         String[] parts = hhmm.trim().split(":");
         int h = Integer.parseInt(parts[0].trim());
         int m = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
         return Math.floorMod(h * 1000 + m * 1000 / 60 - 6000, 24000);
      }
   }

   private static SkyComposer.Blend blend(Object spec, SkyComposer.Blend fallback) {
      String type;
      if (spec instanceof JsonElement e && e.isJsonObject()) {
         type = string(e.getAsJsonObject(), "type", "");
      } else if (spec instanceof JsonElement e && e.isJsonPrimitive()) {
         type = e.getAsString();
      } else {
         if (!(spec instanceof String s)) {
            return fallback;
         }

         type = s;
      }

      String var6 = type.toLowerCase(Locale.ROOT);

      return switch (var6) {
         case "add" -> SkyComposer.Blend.ADD;
         case "subtract" -> SkyComposer.Blend.SUBTRACT;
         case "multiply" -> SkyComposer.Blend.MULTIPLY;
         case "screen" -> SkyComposer.Blend.SCREEN;
         case "replace" -> SkyComposer.Blend.REPLACE;
         case "dodge" -> SkyComposer.Blend.DODGE;
         case "burn" -> SkyComposer.Blend.BURN;
         case "darken" -> SkyComposer.Blend.DARKEN;
         case "lighten" -> SkyComposer.Blend.LIGHTEN;
         case "" -> fallback;
         default -> SkyComposer.Blend.ALPHA;
      };
   }

   private static Path resolveId(Path root, String id) {
      int colon = id.indexOf(58);
      String ns = colon < 0 ? "minecraft" : id.substring(0, colon);
      String path = colon < 0 ? id : id.substring(colon + 1);
      return SkyPacks.linked(root.resolve("assets/" + ns + "/" + path));
   }

   private static float[] background(SkyComposer.Phase phase) {
      float[] px = new float[49152];

      for (int y = 0; y < 128; y++) {
         float t = Math.min(1.0F, y / 64.0F);

         for (int x = 0; x < 128; x++) {
            int i = (y * 128 + x) * 3;

            for (int ch = 0; ch < 3; ch++) {
               int shift = 16 - ch * 8;
               float top = (phase.top >> shift & 0xFF) / 255.0F;
               float hor = (phase.horizon >> shift & 0xFF) / 255.0F;
               px[i + ch] = top + (hor - top) * t;
            }
         }
      }

      return px;
   }

   private static float[] solid(int rgb) {
      float[] px = new float[65536];

      for (int i = 0; i < 16384; i++) {
         px[i * 4] = (rgb >> 16 & 0xFF) / 255.0F;
         px[i * 4 + 1] = (rgb >> 8 & 0xFF) / 255.0F;
         px[i * 4 + 2] = (rgb & 0xFF) / 255.0F;
         px[i * 4 + 3] = 1.0F;
      }

      return px;
   }

   private static float[] loadCrop(Path file) {
      NativeImage src;
      try (InputStream in = Vault.open(file)) {
         src = PreviewTextures.readSkyImage(in);
      } catch (OutOfMemoryError | Exception var28) {
         return null;
      }

      float[] var30;
      try {
         int w = src.getWidth();
         int h = src.getHeight();
         int sx;
         int sy;
         int size;
         if (w * 2 == h * 3) {
            size = w / 3;
            sx = size;
            sy = h / 2;
         } else {
            size = Math.min(w, h);
            sx = (w - size) / 2;
            sy = (h - size) / 2;
         }

         float step = size / 128.0F;
         int samples = Math.max(1, Math.min(3, (int)step));
         float[] px = new float[65536];

         for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
               float a = 0.0F;
               float r = 0.0F;
               float g = 0.0F;
               float b = 0.0F;

               for (int j = 0; j < samples; j++) {
                  for (int i = 0; i < samples; i++) {
                     int c = src.getPixel(
                        Math.min(w - 1, sx + (int)((x + (i + 0.5F) / samples) * step)), Math.min(h - 1, sy + (int)((y + (j + 0.5F) / samples) * step))
                     );
                     float ca = (c >>> 24) / 255.0F;
                     a += ca;
                     r += (c >> 16 & 0xFF) / 255.0F * ca;
                     g += (c >> 8 & 0xFF) / 255.0F * ca;
                     b += (c & 0xFF) / 255.0F * ca;
                  }
               }

               int o = (y * 128 + x) * 4;
               px[o] = a > 0.0F ? r / a : 0.0F;
               px[o + 1] = a > 0.0F ? g / a : 0.0F;
               px[o + 2] = a > 0.0F ? b / a : 0.0F;
               px[o + 3] = a / (samples * samples);
            }
         }

         var30 = px;
      } finally {
         src.close();
      }

      return var30;
   }

   private static void blend(float[] base, float[] src, SkyComposer.Blend mode, float strength) {
      for (int p = 0; p < 16384; p++) {
         float a = src[p * 4 + 3] * strength;
         if (!(a <= 0.0F)) {
            for (int ch = 0; ch < 3; ch++) {
               float b = base[p * 3 + ch];
               float s = src[p * 4 + ch];

               float o = switch (mode) {
                  case ALPHA, REPLACE -> b + (s - b) * a;
                  case ADD -> b + s * a;
                  case SUBTRACT -> b - s * a;
                  case MULTIPLY -> b * (1.0F - a + s * a);
                  case SCREEN -> 1.0F - (1.0F - b) * (1.0F - s * a);
                  case DODGE -> b / Math.max(0.02F, 1.0F - s * a);
                  case BURN -> b + (1.0F - (1.0F - b) / Math.max(0.02F, s) - b) * a;
                  case DARKEN -> b + (Math.min(b, s) - b) * a;
                  case LIGHTEN -> b + (Math.max(b, s) - b) * a;
               };
               base[p * 3 + ch] = Math.max(0.0F, Math.min(1.0F, o));
            }
         }
      }
   }

   private static float fade(int[] f, int t) {
      if (f == null) {
         return 1.0F;
      } else if (within(f[1], f[2], t)) {
         return 1.0F;
      } else if (within(f[0], f[1], t)) {
         return part(f[0], f[1], t);
      } else {
         return within(f[2], f[3], t) ? 1.0F - part(f[2], f[3], t) : 0.0F;
      }
   }

   private static boolean within(int from, int to, int t) {
      return from <= to ? t >= from && t <= to : t >= from || t <= to;
   }

   private static float part(int from, int to, int t) {
      int span = Math.floorMod(to - from, 24000);
      return span == 0 ? 1.0F : (float)Math.floorMod(t - from, 24000) / span;
   }

   private static int rgb(JsonElement r, JsonElement g, JsonElement b) {
      Function<JsonElement, Integer> c = e -> e == null ? 0 : Math.round(Math.max(0.0F, Math.min(1.0F, e.getAsFloat())) * 255.0F);
      return c.apply(r) << 16 | c.apply(g) << 8 | c.apply(b);
   }

   private static int channel(float v) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
   }

   private static JsonObject object(JsonObject json, String key) {
      return json.has(key) && json.get(key).isJsonObject() ? json.getAsJsonObject(key) : null;
   }

   private static String string(JsonObject json, String key, String fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
   }

   private SkyComposer() {
   }

   private static enum Blend {
      ALPHA,
      ADD,
      SUBTRACT,
      MULTIPLY,
      SCREEN,
      REPLACE,
      DODGE,
      BURN,
      DARKEN,
      LIGHTEN;
   }

   private record Layer(Path texture, int color, SkyComposer.Blend blend, int[] fade, float maxAlpha, int priority, int order) {
   }

   static enum Phase {
      DAY(6000, 7907327, 12638463),
      SUNSET(12600, 3030906, 15765578),
      NIGHT(18000, 197643, 791074);

      final int time;
      final int top;
      final int horizon;

      private Phase(int time, int top, int horizon) {
         this.time = time;
         this.top = top;
         this.horizon = horizon;
      }
   }
}
