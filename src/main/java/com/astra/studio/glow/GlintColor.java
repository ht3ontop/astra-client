package com.astra.studio.glow;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.astra.studio.StyleSwitcher;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.preview.PreviewTextures;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

public final class GlintColor {
   public static final String VANILLA = "vanilla";
   public static final String RAINBOW = "rainbow";
   private static final String ID = "astrax:";
   private static final String COLOR_ID = "astrax:glintcolor_";
   private static final String PREFIX = "textures/misc/enchanted_glint_";
   private static final String SINGLE = "glint_astra_white";
   private static Map<String, String> tones;
   private static Map<String, GlintColor.Old> old;
   private static Map<String, String> shown;
   private static String upgraded;
   private static final Map<String, GlintColor.Preview> PREVIEWS = new LinkedHashMap<>();
   private static final Set<String> WANTED = new LinkedHashSet<>();

   public static String value(String pack) {
      return pack == null ? null : ModConfig.get().glintColors.get(pack);
   }

   public static void set(String pack, String color) {
      set(ModConfig.get(), pack, color);
   }

   private static void set(ModConfig c, String pack, String color) {
      if (color == null) {
         c.glintColors.remove(pack);
      } else if (isColor(color)) {
         c.glintColors.put(pack, color);
      }
   }

   public static String hex(int rgb) {
      return String.format("%06x", rgb & 16777215);
   }

   public static int rgb(String value) {
      return isColor(value) && !"rainbow".equals(value) ? Integer.parseInt(value, 16) : 16777215;
   }

   public static boolean isColor(String value) {
      return value != null && ("rainbow".equals(value) || value.matches("[0-9a-f]{6}"));
   }

   public static int shownColor(String pack, String color) {
      return 0xFF000000 | rgb(color != null ? color : tones().get(pack));
   }

   public static void tint(NativeImage image, String value) {
      boolean rainbow = "rainbow".equals(value);
      int rgb = rgb(value);
      int w = image.getWidth();
      int h = image.getHeight();
      int[] byLight = new int[256];
      int[] byMax = new int[256];

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int p = image.getPixel(x, y);
            byLight[Math.min(255, Math.round(light(p)))]++;
            byMax[Math.max(p >> 16 & 0xFF, Math.max(p >> 8 & 0xFF, p & 0xFF))]++;
         }
      }

      float top = top(byLight, w * h);
      float bright = Math.max(150, top(byMax, w * h));

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int p = image.getPixel(x, y);
            float k = top < 4.0F ? 0.45F : Math.min(1.0F, light(p) / top * bright / 255.0F);
            int c = rainbow ? Color.HSBtoRGB((float)x / w + (float)y / h, 0.8F, 1.0F) : rgb;
            int r = Math.round((c >> 16 & 0xFF) * k);
            int g = Math.round((c >> 8 & 0xFF) * k);
            int b = Math.round((c & 0xFF) * k);
            image.setPixel(x, y, (top < 4.0F ? -16777216 : p & 0xFF000000) | r << 16 | g << 8 | b);
         }
      }
   }

   private static float light(int p) {
      return (p >> 16 & 0xFF) * 0.3F + (p >> 8 & 0xFF) * 0.59F + (p & 0xFF) * 0.11F;
   }

   private static int top(int[] counts, int all) {
      int rest = all / 100;

      for (int i = 255; i > 0; i--) {
         if ((rest -= counts[i]) < 0) {
            return i;
         }
      }

      return 0;
   }

   public static void tintLoaded(ResourceManager manager, Identifier id, NativeImage image) {
      if (id.getNamespace().equals("minecraft") && id.getPath().startsWith("textures/misc/enchanted_glint_")) {
         String source = source(manager, id);
         if ("vanilla".equals(source)) {
            String other = source(
               manager, Identifier.withDefaultNamespace("textures/misc/enchanted_glint_" + (id.getPath().endsWith("armor.png") ? "item.png" : "armor.png"))
            );
            if (other != null && StyleSwitcher.isOurs(other)) {
               source = other;
            }
         }

         if (source != null) {
            String color = "vanilla".equals(source) ? value("vanilla") : (StyleSwitcher.isOurs(source) ? value(StyleSwitcher.packNameOf(source)) : null);
            if (color != null && AccessControl.isAllowed()) {
               tint(image, color);
            }
         }
      }
   }

   private static String source(ResourceManager manager, Identifier id) {
      return manager.getResource(id).<String>map(Resource::sourcePackId).orElse(null);
   }

   public static void tick(Minecraft client) {
      Map<String, String> now = AccessControl.isAllowed() ? ModConfig.get().glintColors : Map.of();
      if (!now.equals(shown)) {
         if (shown != null || !now.isEmpty()) {
            client.getTextureManager().release(Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png"));
            client.getTextureManager().release(Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png"));
         }

         shown = new LinkedHashMap<>(now);
      }

      if (!WANTED.isEmpty()) {
         String pack = WANTED.iterator().next();
         WANTED.remove(pack);
         String color = value(pack);
         if (color != null) {
            GlintColor.Preview before = PREVIEWS.get(pack);
            Identifier id = before != null ? before.id() : Identifier.fromNamespaceAndPath("astrax", "glint_color_preview_" + PREVIEWS.size());

            try (InputStream in = PreviewTextures.openFile(pack, "assets/minecraft/textures/misc/enchanted_glint_armor.png")) {
               NativeImage image = NativeImage.read(in);
               tint(image, color);
               client.getTextureManager().register(id, Compat.repeatTexture("glint color", image));
               PREVIEWS.put(pack, new GlintColor.Preview(color, id));
            } catch (RuntimeException | IOException var11) {
               LoggerFactory.getLogger("Astra").warn("[Astra] Glint-Vorschau {}: {}", pack, var11.toString());
               if (before != null) {
                  PREVIEWS.put(pack, new GlintColor.Preview(color, id));
               }
            }
         }
      }
   }

   public static Identifier preview(String pack) {
      GlintColor.Preview p = PREVIEWS.get(pack);
      if (p == null || !p.color().equals(value(pack))) {
         WANTED.add(pack);
      }

      return p == null ? null : p.id();
   }

   private static String glintIn(List<String> ids) {
      String found = "vanilla";

      for (String id : ids) {
         if (id != null && !isColorId(id) && StyleSwitcher.isOurs(id) && StyleSwitcher.packNameOf(id).startsWith("glint_")) {
            found = StyleSwitcher.packNameOf(id);
         }
      }

      return found;
   }

   public static List<String> withColor(List<String> ids) {
      List<String> out = strip(ids);
      String color = value(glintIn(out));
      if (color != null) {
         out.add("astrax:glintcolor_" + color);
      }

      return out;
   }

   public static List<String> take(List<String> ids) {
      List<String> out = strip(ids);
      set(glintIn(out), colorIn(ids));
      ModConfig.get().save();
      return out;
   }

   public static List<String> strip(List<String> ids) {
      List<String> out = new ArrayList<>(ids);
      out.removeIf(id -> id != null && isColorId(id));
      return out;
   }

   public static boolean isColorId(String id) {
      return id.startsWith("astrax:glintcolor_");
   }

   public static String colorId(String color) {
      return "astrax:glintcolor_" + color;
   }

   public static String colorIn(List<String> ids) {
      String found = null;

      for (String id : ids) {
         if (id != null && isColorId(id) && isColor(id.substring("astrax:glintcolor_".length()))) {
            found = id.substring("astrax:glintcolor_".length());
         }
      }

      return found;
   }

   public static List<String> ids(GlintColor.Old o) {
      return "vanilla".equals(o.pack()) ? List.of(colorId(o.color())) : List.of("astrax:" + o.pack(), colorId(o.color()));
   }

   public static double distance(int a, int b) {
      int r = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
      int g = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
      int l = (a & 0xFF) - (b & 0xFF);
      return 2.0 * r * r + 4.0 * g * g + 3.0 * l * l;
   }

   public static String packOf(String setting) {
      int i = setting.indexOf(35);
      return i < 0 ? setting : setting.substring(0, i);
   }

   public static String colorOf(String setting) {
      int i = setting.indexOf(35);
      return i >= 0 && isColor(setting.substring(i + 1)) ? setting.substring(i + 1) : null;
   }

   private static List<String[]> lines(String file, int parts) {
      List<String[]> out = new ArrayList<>();

      String line;
      try (
         InputStream in = GlintColor.class.getResourceAsStream("/assets/astrax/" + file);
         BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      ) {
         while ((line = r.readLine()) != null) {
            String[] p = line.trim().split(" ");
            if (!line.startsWith("#") && p.length == parts && isColor(p[parts - 1])) {
               out.add(p);
            }
         }
      } catch (RuntimeException | IOException var11) {
         LoggerFactory.getLogger("Astra").warn("[Astra] {} fehlt: {}", file, var11.toString());
      }

      return out;
   }

   private static synchronized Map<String, String> tones() {
      if (tones == null) {
         Map<String, String> map = new LinkedHashMap<>();

         for (String[] p : lines("glint_tones.txt", 2)) {
            map.put(p[0], p[1]);
         }

         tones = map;
      }

      return tones;
   }

   public static synchronized Map<String, GlintColor.Old> old() {
      if (old == null) {
         Map<String, GlintColor.Old> map = new LinkedHashMap<>();

         for (String[] p : lines("old_glints.txt", 3)) {
            map.put(p[0], new GlintColor.Old(p[1], p[2]));
         }

         old = map;
      }

      return old;
   }

   public static void upgrade(ModConfig c) {
      if (c.glintColors == null) {
         c.glintColors = new LinkedHashMap<>();
      }

      c.glintColors.values().removeIf(v -> !isColor(v));

      for (String id : c.activeStyles) {
         GlintColor.Old o = oldId(id);
         if (o != null) {
            boolean single = id.equals("astrax:glint_astra_white");
            set(c, o.pack(), !single ? o.color() : (c.glintRainbow ? "rainbow" : hex(c.glintColor)));
            upgraded = o.pack();
         }
      }

      c.glintRainbow = false;
      c.glintColor = -1;
      c.activeStyles = strip(renamed(c.activeStyles));
      c.profiles.replaceAll((slot, ids) -> renamed((List<String>)ids));
      c.favorites = names(c.favorites);
      c.recentStyles = names(c.recentStyles);
      c.archived.removeIf(old()::containsKey);
      c.blastGlint = enchant(c.blastGlint);
      c.protGlint = enchant(c.protGlint);
   }

   private static GlintColor.Old oldId(String id) {
      return id != null && id.startsWith("astrax:") ? old().get(id.substring("astrax:".length())) : null;
   }

   private static List<String> renamed(List<String> ids) {
      if (ids == null) {
         return new ArrayList<>();
      } else {
         LinkedHashSet<String> out = new LinkedHashSet<>();
         String color = colorIn(ids);

         for (String id : ids) {
            GlintColor.Old o = oldId(id);
            if (id != null) {
               if (o == null) {
                  out.add(id);
               } else {
                  for (String n : ids(o)) {
                     if (!isColorId(n) || color == null) {
                        out.add(n);
                     }
                  }
               }
            }
         }

         return new ArrayList<>(out);
      }
   }

   private static List<String> names(List<String> names) {
      LinkedHashSet<String> out = new LinkedHashSet<>();

      for (String n : names) {
         GlintColor.Old o = old().get(n);
         if (o == null) {
            out.add(n);
         } else if (!"vanilla".equals(o.pack())) {
            out.add(o.pack());
         }
      }

      return new ArrayList<>(out);
   }

   private static String enchant(String value) {
      if (value == null) {
         return "";
      } else if (isColor(value)) {
         return "vanilla#" + value;
      } else {
         GlintColor.Old o = old().get(value);
         return o == null ? value : o.pack() + "#" + o.color();
      }
   }

   public static String takeUpgraded() {
      String was = upgraded;
      upgraded = null;
      return was;
   }

   private GlintColor() {
   }

   public record Old(String pack, String color) {
   }

   private record Preview(String color, Identifier id) {
   }
}
