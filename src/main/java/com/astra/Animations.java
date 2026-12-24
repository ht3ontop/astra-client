package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

public final class Animations {
   public static final int FRAMES = 16;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Map<String, Animations.Anim> all;

   private Animations() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("animations.json");
   }

   public static synchronized Map<String, Animations.Anim> all() {
      if (all != null) {
         return all;
      }

      all = new LinkedHashMap<>();

      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = (JsonObject)GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), JsonObject.class);

            for (String id : o.keySet()) {
               JsonObject a = o.getAsJsonObject(id);

               try {
                  all.put(
                     id,
                     new Animations.Anim(
                        Animations.Effect.valueOf(a.get("effect").getAsString()),
                        a.get("color").getAsInt(),
                        a.has("recolour") && a.get("recolour").getAsBoolean(),
                        a.has("speed") ? a.get("speed").getAsInt() : 1
                     )
                  );
               } catch (Exception var5) {
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read animations.json", e);
      }

      return all;
   }

   public static Animations.Anim get(String itemId) {
      return all().get(itemId);
   }

   public static synchronized void set(String itemId, Animations.Anim anim) {
      if (anim == null) {
         all().remove(itemId);
      } else {
         all().put(itemId, anim);
      }

      save();
   }

   public static synchronized void replaceAll(Map<String, Animations.Anim> anims) {
      all = new LinkedHashMap<>(anims);
      save();
   }

   public static JsonObject toJson() {
      JsonObject o = new JsonObject();

      for (Entry<String, Animations.Anim> e : new java.util.ArrayList<>(all().entrySet())) {
         JsonObject a = new JsonObject();
         a.addProperty("effect", e.getValue().effect().name());
         a.addProperty("color", e.getValue().color());
         a.addProperty("recolour", e.getValue().recolour());
         a.addProperty("speed", e.getValue().speed());
         o.add(e.getKey(), a);
      }

      return o;
   }

   private static void save() {
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), GSON.toJson(toJson()), StandardCharsets.UTF_8);
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Couldn't save animations.json", e);
      }
   }

   public static int frameTime(int speed) {
      return speed <= 0 ? 3 : (speed == 1 ? 2 : 1);
   }

   public static int[][] frames(int[] base, int w, int h, Animations.Anim a) {
      int[] src = (int[])base.clone();
      if (a.recolour() && a.effect() != Animations.Effect.RAINBOW) {
         for (int i = 0; i < src.length; i++) {
            if (src[i] >>> 24 != 0) {
               src[i] = Variant.RecolourVariant.recolour(src[i], a.color());
            }
         }
      }

      int[][] out = new int[16][];

      for (int f = 0; f < 16; f++) {
         out[f] = frame(src, w, h, a, f);
      }

      return out;
   }

   private static int[] frame(int[] src, int w, int h, Animations.Anim a, int f) {
      float p = f / 16.0F;
      int col = a.color() | 0xFF000000;
      int[] px = (int[])src.clone();
      float k = Math.max(1.0F, w / 16.0F);
      switch (a.effect()) {
         case SHIMMER:
            float band = (-4.0F + p * (w + h + 8) / k) * k;
            float half = 2.2F * k;

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  int i = y * w + x;
                  float d = Math.abs(x + y - band);
                  if (px[i] >>> 24 != 0 && d < half) {
                     px[i] = mix(px[i], col, 0.75F * (1.0F - d / half));
                  }
               }
            }
            break;
         case PULSE:
            float t = 0.45F * (0.5F - 0.5F * (float)Math.cos((Math.PI * 2) * p));

            for (int i = 0; i < px.length; i++) {
               if (px[i] >>> 24 != 0) {
                  px[i] = mix(px[i], col, t);
               }
            }
            break;
         case RAINBOW:
            for (int i = 0; i < px.length; i++) {
               if (px[i] >>> 24 != 0) {
                  int c = px[i];
                  float r = (c >> 16 & 0xFF) / 255.0F;
                  float g = (c >> 8 & 0xFF) / 255.0F;
                  float b = (c & 0xFF) / 255.0F;
                  float max = Math.max(r, Math.max(g, b));
                  float min = Math.min(r, Math.min(g, b));
                  float hue = 0.0F;
                  if (max > min) {
                     if (max == r) {
                        hue = (g - b) / (max - min) / 6.0F;
                     } else if (max == g) {
                        hue = ((b - r) / (max - min) + 2.0F) / 6.0F;
                     } else {
                        hue = ((r - g) / (max - min) + 4.0F) / 6.0F;
                     }
                  }

                  float s = max == 0.0F ? 0.0F : (max - min) / max;
                  if (a.recolour()) {
                     s = Math.max(s, 0.6F);
                  }

                  int rgb = Mth.hsvToRgb(((hue + p) % 1.0F + 1.0F) % 1.0F, Math.min(1.0F, s), max);
                  px[i] = c & 0xFF000000 | rgb & 16777215;
               }
            }
            break;
         case GLOW:
            float glow = 0.5F - 0.5F * (float)Math.cos((Math.PI * 2) * p);

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  int i = y * w + x;
                  boolean solid = src[i] >>> 24 != 0;
                  int near = 0;

                  for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                     int nx = x + d[0];
                     int ny = y + d[1];
                     if (nx >= 0 && ny >= 0 && nx < w && ny < h && src[ny * w + nx] >>> 24 != 0) {
                        near++;
                     }
                  }

                  if (!solid && near > 0) {
                     px[i] = (int)(glow * 208.0F) << 24 | col & 16777215;
                  } else if (solid && near < 4) {
                     px[i] = mix(px[i], col, 0.35F * glow);
                  }
               }
            }
            break;
         case SPARKLE:
            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  int i = y * w + x;
                  if (px[i] >>> 24 != 0) {
                     int hsh = x / (int)k * 73856093 ^ y / (int)k * 19349663;
                     hsh ^= hsh >>> 13;
                     if ((hsh & 7) == 0) {
                        int at = 1 + Math.floorMod(hsh >>> 3, 15);
                        int dist = Math.abs(f - at);
                        if (dist == 0) {
                           px[i] = mix(px[i], col, 0.9F);
                        } else if (dist == 1 && f != 0) {
                           px[i] = mix(px[i], col, 0.4F);
                        }
                     }
                  }
               }
            }
      }

      return px;
   }

   private static int mix(int c, int to, float t) {
      int r = (int)((c >> 16 & 0xFF) * (1.0F - t) + (to >> 16 & 0xFF) * t);
      int g = (int)((c >> 8 & 0xFF) * (1.0F - t) + (to >> 8 & 0xFF) * t);
      int b = (int)((c & 0xFF) * (1.0F - t) + (to & 0xFF) * t);
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }

   static int write(Path textures) {
      int written = 0;

      for (Entry<String, Animations.Anim> e : new java.util.ArrayList<>(all().entrySet())) {
         ItemTextures.Entry item = ItemTextures.anyItem(e.getKey());
         if (item != null) {
            Path dest = textures.resolve(item.texture());

            try {
               NativeImage base = Files.isRegularFile(dest) ? NativeImage.read(Files.readAllBytes(dest)) : ItemTextures.loadVanilla(item);
               if (base != null) {
                  int w = base.getWidth();
                  int h = Math.min(base.getHeight(), w);
                  int[] px = new int[w * h];

                  for (int y = 0; y < h; y++) {
                     for (int x = 0; x < w; x++) {
                        px[y * w + x] = Gui.px(base, x, y);
                     }
                  }

                  base.close();
                  int[][] frames = frames(px, w, h, e.getValue());

                  try (NativeImage strip = new NativeImage(w, h * 16, true)) {
                     for (int f = 0; f < 16; f++) {
                        for (int y = 0; y < h; y++) {
                           for (int x = 0; x < w; x++) {
                              Gui.setPx(strip, x, f * h + y, frames[f][y * w + x]);
                           }
                        }
                     }

                     Files.createDirectories(dest.getParent());
                     strip.writeToFile(dest);
                  }

                  com.astra.AtomicIo.write(dest.resolveSibling(dest.getFileName() + ".mcmeta"), Drawings.animationMeta(frameTime(e.getValue().speed())));
                  written++;
               }
            } catch (IOException ex) {
               AstraClient.LOGGER.warn("Couldn't animate {}: {}", e.getKey(), ex.toString());
            }
         }
      }

      return written;
   }

   public static int[] previewBase(ItemTextures.Entry item, int[] size) {
      NativeImage img = null;

      try {
         if (ItemTextures.get(item.id()) != null && ItemTextures.isDrawn(item.id())) {
            img = ItemTextures.load(item.id());
         }

         String block = BlockDrawings.picked(item.id());
         if (img == null && block != null) {
            img = BlockDrawings.load(item.id(), block);
         }

         if (img == null) {
            for (Category c : Category.values()) {
               for (Category.Target t : c.targets) {
                  if (t.path().equals(item.texture()) && t.region() == null) {
                     Variant v = VariantRegistry.find(VariantRegistry.get().get(c), AstraConfig.get(c));
                     if (v != null && !v.isVanilla()) {
                        img = v.loadImage(t);
                     }
                  }
               }

               if (img != null) {
                  break;
               }
            }
         }

         if (img == null) {
            img = ItemTextures.loadVanilla(item);
         }

         if (img == null) {
            return null;
         }

         int w = img.getWidth();
         int h = Math.min(img.getHeight(), w);
         int[] px = new int[w * h];

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               px[y * w + x] = Gui.px(img, x, y);
            }
         }

         size[0] = w;
         size[1] = h;
         return px;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load {} for the animation preview", item.id(), e);
         return null;
      } finally {
         if (img != null) {
            img.close();
         }
      }
   }

   public record Anim(Animations.Effect effect, int color, boolean recolour, int speed) {
   }

   public enum Effect {
      SHIMMER("Shimmer", "A shine sweeping across"),
      PULSE("Pulse", "Fades in and out of the colour"),
      RAINBOW("Rainbow", "Cycles through every colour"),
      GLOW("Glow", "A glowing outline that breathes"),
      SPARKLE("Sparkle", "Twinkling pixels");

      public final String label;
      public final String info;

      Effect(String label, String info) {
         this.label = label;
         this.info = info;
      }
   }
}
