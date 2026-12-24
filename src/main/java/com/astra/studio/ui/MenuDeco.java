package com.astra.studio.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

public final class MenuDeco {
   public static final String[][] PARTICLES = new String[][]{
      {"", "Nothing", "Nichts"},
      {"snow", "Snow", "Schnee"},
      {"rain", "Rain", "Regen"},
      {"petals", "Blossoms", "Blüten"},
      {"leaves", "Leaves", "Blätter"},
      {"hearts", "Hearts", "Herzen"},
      {"stars", "Stars", "Sterne"},
      {"confetti", "Confetti", "Konfetti"}
   };
   private static final List<MenuDeco.Flake> FLAKES = new ArrayList<>();
   private static final Random RANDOM = new Random();
   private static final Map<String, Identifier> TEXTURES = new HashMap<>();
   private static final Map<String, int[]> SIZES = new HashMap<>();
   private static long lastFrame;
   private static String lastParticle = "";
   private static int lastW;
   private static int lastH;

   public static boolean anything() {
      ModConfig c = ModConfig.get();
      return !c.decoParticle.isEmpty() || !c.decoStickers.isEmpty();
   }

   public static void render(GuiGraphics ctx, int width, int height) {
      long now = Util.getMillis();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastFrame) / 1000.0F);
      lastFrame = now;
      ModConfig c = ModConfig.get();
      if (!anything()) {
         FLAKES.clear();
      } else {
         ensureTextures();

         for (ModConfig.Sticker s : c.decoStickers) {
            drawSticker(ctx, s, width, height);
         }

         particles(ctx, c, width, height, dt, (float)now / 1000.0F);
      }
   }

   private static void particles(GuiGraphics ctx, ModConfig c, int width, int height, float dt, float time) {
      if (c.decoParticle.isEmpty()) {
         FLAKES.clear();
      } else {
         if (!c.decoParticle.equals(lastParticle) || width != lastW || height != lastH) {
            FLAKES.clear();
            lastParticle = c.decoParticle;
            lastW = width;
            lastH = height;
         }

         float amount = clamp(c.decoAmount, 0.0F, 1.0F);
         int want = Math.round((c.decoParticle.equals("rain") ? 30.0F + 170.0F * amount : 15.0F + 135.0F * amount) * Math.max(0.5F, width / 480.0F));
         boolean fresh = FLAKES.isEmpty();

         while (FLAKES.size() < want) {
            FLAKES.add(spawn(c.decoParticle, width, height, fresh));
         }

         while (FLAKES.size() > want) {
            FLAKES.remove(FLAKES.size() - 1);
         }

         float speed = clamp(c.decoSpeed, 0.1F, 4.0F);
         float size = clamp(c.decoSize, 0.3F, 4.0F);
         float wind = clamp(c.decoWind, -1.0F, 1.0F);
         float opacity = clamp(c.decoOpacity, 0.05F, 1.0F);

         for (int i = 0; i < FLAKES.size(); i++) {
            MenuDeco.Flake f = FLAKES.get(i);
            f.phase += dt;
            f.x = f.x
               + ((f.vx + wind * (f.sprite.equals("rain") ? 90.0F : 35.0F)) * speed * dt + (float)Math.cos(f.phase * f.sway) * f.sway * 6.0F * dt * speed);
            f.y = f.y + f.vy * speed * dt;
            f.rot = f.rot + f.spin * dt * speed;
            float s = f.size * size;
            if (!(f.y - s > height) && !(f.x < -40.0F) && !(f.x > width + 40)) {
               float alpha = opacity;
               if (f.sprite.equals("star")) {
                  alpha = opacity * (0.45F + 0.55F * (float)Math.abs(Math.sin(f.phase * 1.7F + f.sway * 3.0F)));
               }

               if (f.sprite.equals("rain")) {
                  alpha *= 0.5F;
               }

               int col = Math.round(alpha * (f.color >>> 24)) << 24 | f.color & 16777215;
               if (f.sprite.equals("rain")) {
                  float ang = (float)Math.atan2(-(f.vx + wind * 90.0F), f.vy);
                  drawSprite(ctx, "rain", f.x, f.y, s, ang, col, false);
               } else {
                  drawSprite(ctx, f.sprite, f.x, f.y, s, f.rot, col, false);
               }
            } else {
               MenuDeco.Flake n = spawn(c.decoParticle, width, height, false);
               FLAKES.set(i, n);
            }
         }
      }
   }

   private static MenuDeco.Flake spawn(String type, int width, int height, boolean anywhere) {
      Random r = RANDOM;
      MenuDeco.Flake f = new MenuDeco.Flake();
      f.x = r.nextFloat() * (width + 60) - 30.0F;
      f.y = anywhere ? r.nextFloat() * height : -12.0F - r.nextFloat() * 30.0F;
      f.phase = r.nextFloat() * 10.0F;
      f.sway = 0.6F + r.nextFloat() * 0.9F;
      switch (type) {
         case "rain":
            f.sprite = "rain";
            f.size = 9.0F + r.nextFloat() * 7.0F;
            f.vy = 170.0F + r.nextFloat() * 90.0F;
            f.vx = 8.0F;
            f.sway = 0.0F;
            f.color = -5646593;
            break;
         case "petals":
            f.sprite = "petal";
            f.size = 5.0F + r.nextFloat() * 4.0F;
            f.vy = 22.0F + r.nextFloat() * 22.0F;
            f.spin = (r.nextFloat() - 0.5F) * 3.0F;
            f.color = new int[]{-15651, -22837, -9752, -544048}[r.nextInt(4)];
            break;
         case "leaves":
            f.sprite = "leaf";
            f.size = 6.0F + r.nextFloat() * 5.0F;
            f.vy = 26.0F + r.nextFloat() * 26.0F;
            f.spin = (r.nextFloat() - 0.5F) * 3.5F;
            f.color = new int[]{-1538518, -2928598, -1001414, -6530514, -3589082}[r.nextInt(5)];
            break;
         case "hearts":
            f.sprite = "heart";
            f.size = 6.0F + r.nextFloat() * 5.0F;
            f.vy = 18.0F + r.nextFloat() * 18.0F;
            f.spin = (r.nextFloat() - 0.5F) * 0.8F;
            f.color = new int[]{-45173, -33104, -1560497, -22328}[r.nextInt(4)];
            break;
         case "stars":
            f.sprite = "star";
            f.size = 4.0F + r.nextFloat() * 5.0F;
            f.vy = 6.0F + r.nextFloat() * 10.0F;
            f.spin = (r.nextFloat() - 0.5F) * 0.6F;
            f.color = new int[]{-1, -3928, -4201473}[r.nextInt(3)];
            break;
         case "confetti":
            f.sprite = "confetti";
            f.size = 3.0F + r.nextFloat() * 3.0F;
            f.vy = 45.0F + r.nextFloat() * 40.0F;
            f.spin = (r.nextFloat() - 0.5F) * 9.0F;
            f.color = new int[]{-45173, -11549697, -7860, -9633926, -4961025, -30166}[r.nextInt(6)];
            break;
         default:
            boolean flake = r.nextFloat() < 0.3F;
            f.sprite = flake ? "snowflake" : "snow";
            f.size = flake ? 6.0F + r.nextFloat() * 4.0F : 2.5F + r.nextFloat() * 3.5F;
            f.vy = 16.0F + r.nextFloat() * 24.0F;
            f.spin = flake ? (r.nextFloat() - 0.5F) * 1.2F : 0.0F;
            f.color = -251658241;
      }

      return f;
   }

   private static void drawSticker(GuiGraphics ctx, ModConfig.Sticker s, int width, int height) {
      Backgrounds.Image img = Backgrounds.get(s.image);
      if (img != null) {
         float h = clamp(s.size, 0.02F, 1.0F) * height;
         float w = h * img.width() / img.height();
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(clamp(s.x, 0.0F, 1.0F) * width, clamp(s.y, 0.0F, 1.0F) * height);
         m.rotate((float)Math.toRadians(s.rotation));
         ctx.blit(
            RenderPipelines.GUI_TEXTURED,
            img.id(),
            Math.round(-w / 2.0F),
            Math.round(-h / 2.0F),
            0.0F,
            0.0F,
            Math.round(w),
            Math.round(h),
            img.width(),
            img.height(),
            img.width(),
            img.height(),
            Math.round(clamp(s.opacity, 0.05F, 1.0F) * 255.0F) << 24 | 16777215
         );
         m.popMatrix();
      }
   }

   public static void drawSprite(GuiGraphics ctx, String key, float x, float y, float size, float rot, int color, boolean bottom) {
      Identifier id = TEXTURES.get(key);
      int[] dim = SIZES.get(key);
      if (id != null && dim != null && !(size < 0.5F)) {
         float w = size * dim[0] / dim[1];
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(x, y);
         if (rot != 0.0F) {
            m.rotate(rot);
         }

         float ox = -w / 2.0F;
         float oy = bottom ? -size : -size / 2.0F;
         m.translate(ox, oy);
         m.scale(w / dim[0], size / dim[1]);
         ctx.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0.0F, 0.0F, dim[0], dim[1], dim[0], dim[1], dim[0], dim[1], color);
         m.popMatrix();
      }
   }

   public static void ensureTextures() {
      if (TEXTURES.isEmpty()) {
         for (Entry<String, int[][]> e : DecoArt.all().entrySet()) {
            int[][] px = e.getValue();
            int h = px.length;
            int w = px[0].length;
            NativeImage img = new NativeImage(w, h, false);

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  img.setPixel(x, y, px[y][x]);
               }
            }

            Identifier id = Identifier.fromNamespaceAndPath("astrax", "deco/" + e.getKey());
            boolean smooth = e.getKey().equals("snow") || e.getKey().equals("rain");
            Minecraft.getInstance()
               .getTextureManager()
               .register(id, smooth ? Compat.smoothTexture("deco " + e.getKey(), img) : Compat.clampTexture("deco " + e.getKey(), img));
            TEXTURES.put(e.getKey(), id);
            SIZES.put(e.getKey(), new int[]{w, h});
         }
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   private MenuDeco() {
   }

   private static final class Flake {
      float x;
      float y;
      float vx;
      float vy;
      float size;
      float rot;
      float spin;
      float phase;
      float sway;
      int color;
      String sprite;
   }
}
