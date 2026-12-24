package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The "now playing" card: cover, an orange accent line, NOW PLAYING, title, artist, time and a
 * progress bar. Settings live in config/astra/spotify.json.
 */
public final class SpotifyOverlay {
   public static final int ORANGE = 0xFFFF7A2E;
   public static final int W = 160;
   public static final int H = 46;
   public static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right", "Top center", "Bottom center", "Left middle", "Right middle"};
   public static final int[] OPACITIES = {0, 25, 50, 75, 90, 100};
   /** Card sizes, small to big (the small ones for a tidy corner). */
   public static final float[] SIZES = {0.4F, 0.5F, 0.6F, 0.75F, 1.0F, 1.25F, 1.5F};
   /** The sizes before 1.36.0 ("size" in spotify.json was an index into these). */
   private static final float[] OLD_SIZES = {0.75F, 1.0F, 1.25F, 1.5F};

   public static boolean enabled = false;
   public static boolean onlyOnStart = false;
   public static boolean covers = true;
   public static int corner = 1;
   public static int size = 4;
   /** Background opacity in percent. */
   public static int opacity = 90;
   private static final long SHOW_FOR = 7000L;

   private static Identifier coverTex;
   private static int coverCount;
   private static boolean loaded;

   private SpotifyOverlay() {
   }

   private static int nearestSize(float f) {
      int best = 0;
      for (int i = 1; i < SIZES.length; i++) {
         if (Math.abs(SIZES[i] - f) < Math.abs(SIZES[best] - f)) {
            best = i;
         }
      }

      return best;
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("spotify.json");
   }

   public static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            enabled = o.has("enabled") && o.get("enabled").getAsBoolean();
            onlyOnStart = o.has("only_on_start") && o.get("only_on_start").getAsBoolean();
            covers = !o.has("covers") || o.get("covers").getAsBoolean();
            corner = o.has("corner") ? Math.floorMod(o.get("corner").getAsInt(), CORNERS.length) : 1;
            opacity = o.has("opacity") ? Math.max(0, Math.min(100, o.get("opacity").getAsInt())) : 90;
            if (o.has("size_pct")) {
               size = nearestSize(o.get("size_pct").getAsInt() / 100.0F);
            } else if (o.has("size")) {
               size = nearestSize(OLD_SIZES[Math.floorMod(o.get("size").getAsInt(), OLD_SIZES.length)]);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read spotify.json: {}", e.toString());
      }

      SpotifyWatcher.start();
   }

   public static void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("enabled", enabled);
         o.addProperty("only_on_start", onlyOnStart);
         o.addProperty("covers", covers);
         o.addProperty("corner", corner);
         o.addProperty("size_pct", Math.round(SIZES[size] * 100));
         o.addProperty("opacity", opacity);
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save spotify.json: {}", e.toString());
      }
   }

   /** Called from the HUD every frame. */
   public static void renderHud(GuiGraphics ctx) {
      load();
      Minecraft mc = Minecraft.getInstance();
      SpotifyWatcher.Track t = SpotifyWatcher.track();
      if (!enabled || t == null || mc.options.hideGui || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
         return;
      }

      float slide = 1.0F;
      if (onlyOnStart) {
         long age = System.currentTimeMillis() - SpotifyWatcher.changedAtMillis();
         if (age > SHOW_FOR) {
            return;
         }

         // Slide in for 300 ms, stay, slide out for the last 300 ms.
         slide = Math.min(1.0F, Math.min(age, SHOW_FOR - age) / 300.0F);
      }

      float s = SIZES[size];
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      float w = W * s;
      float h = H * s;
      float x;
      float y;
      float hide = 1.0F - ease(slide);
      if (corner < 4) {
         boolean right = corner % 2 == 1;
         x = right ? sw - w - 4 : 4;
         y = corner >= 2 ? sh - h - 4 : 4;
         x += (right ? 1 : -1) * (w + 8) * hide;
      } else if (corner < 6) {
         // Centred at the top or bottom: slides in vertically.
         boolean bottom = corner == 5;
         x = (sw - w) / 2.0F;
         y = bottom ? sh - h - 4 : 4;
         y += (bottom ? 1 : -1) * (h + 8) * hide;
      } else {
         boolean right = corner == 7;
         x = right ? sw - w - 4 : 4;
         y = (sh - h) / 2.0F;
         x += (right ? 1 : -1) * (w + 8) * hide;
      }
      Gui.push(ctx);
      Gui.translate(ctx, x, y);
      Gui.scale(ctx, s, s);
      drawCard(ctx, 0, 0, t.title(), t.artist(), SpotifyWatcher.positionSeconds(), t.lengthSeconds(), t.playing(), cover());
      Gui.pop(ctx);
   }

   private static float ease(float f) {
      return 1.0F - (1.0F - f) * (1.0F - f);
   }

   /** The current song's cover texture, or null while there is none (a gradient is drawn instead). */
   public static Identifier cover() {
      byte[] png = SpotifyWatcher.takeCover();
      if (png != null) {
         Minecraft mc = Minecraft.getInstance();
         if (coverTex != null) {
            mc.getTextureManager().release(coverTex);
            coverTex = null;
         }

         if (png.length > 0) {
            try {
               NativeImage img = NativeImage.read(png);
               coverTex = Identifier.fromNamespaceAndPath("astra", "spotify_cover_" + coverCount++);
               mc.getTextureManager().register(coverTex, Gui.dynamicTexture("spotify cover", img));
            } catch (Exception e) {
               coverTex = null;
            }
         }
      }

      return covers ? coverTex : null;
   }

   /** The card at (x, y) in unscaled pixels, W x H. Shared by the HUD and the settings preview. */
   public static void drawCard(GuiGraphics ctx, int x, int y, String title, String artist, int pos, int len, boolean playing, Identifier cover) {
      Font font = Minecraft.getInstance().font;
      int accent = MenuTheme.accent() & 0xFFFFFF;
      HudCard.panel(ctx, x, y, W, H, 8, opacity / 100.0F, 0.0F, accent);
      int ax = x + 7;
      int ay = y + 7;
      if (cover != null) {
         HudCard.roundedTexture(ctx, cover, ax, ay, 32, 5);
      } else {
         // a placeholder cover in the theme colours
         int c2 = MenuTheme.accent2() | 0xFF000000;
         ctx.fillGradient(ax + 2, ay, ax + 30, ay + 32, 0xFF000000 | accent, c2);
         MenuTheme.roundR(ctx, ax, ay + 2, 32, 28, 2, MenuTheme.lerp(0xFF000000 | accent, c2, 0.5F));
         MenuTheme.outlineR(ctx, ax, ay, 32, 32, 5, 0x30FFFFFF);
      }

      int tx = x + 46;
      int room = W - (tx - x) - 7;
      int lc = playing ? 0xFF000000 | accent : 0xFF8E99A2;
      String label = playing ? "NOW PLAYING" : "PAUSED";
      small(ctx, font, Component.literal(label).withStyle(ChatFormatting.BOLD), tx, y + 7, lc);
      if (playing) {
         HudCard.equalizer(ctx, tx + Math.round(font.width(Component.literal(label).withStyle(ChatFormatting.BOLD)) * 0.62F) + 4, y + 12, accent);
      }

      ctx.drawString(font, Component.literal(fit(font, title, room - 4)).withStyle(ChatFormatting.BOLD), tx, y + 14, 0xFFFFFFFF, false);
      ctx.drawString(font, fit(font, artist, room), tx, y + 24, 0xFFA3AEB6, false);
      String now = SpotifyWatcher.formatTime(pos);
      String all = SpotifyWatcher.formatTime(len);
      int nowW = Math.round(font.width(now) * 0.62F);
      int allW = Math.round(font.width(all) * 0.62F);
      small(ctx, font, Component.literal(now), tx, y + 36, 0xFFC9D1D7);
      small(ctx, font, Component.literal(all), x + W - 7 - allW, y + 36, 0xFF8E99A2);
      int bx = tx + nowW + 4;
      int bw = W - 7 - allW - 4 - (bx - x);
      HudCard.bar(ctx, bx, y + 37, bw, len > 0 ? Math.min(1.0F, pos / (float)len) : 0.0F, accent, false);
   }

   private static void small(GuiGraphics ctx, Font font, Component text, int x, int y, int colour) {
      Gui.push(ctx);
      Gui.translate(ctx, x, y);
      Gui.scale(ctx, 0.62F, 0.62F);
      ctx.drawString(font, text, 0, 0, colour, false);
      Gui.pop(ctx);
   }

   private static String fit(Font font, String s, int w) {
      if (font.width(s) <= w) {
         return s;
      }

      while (!s.isEmpty() && font.width(s + "…") > w) {
         s = s.substring(0, s.length() - 1);
      }

      return s + "…";
   }

   private static void fill(GuiGraphics c, int x, int y, int w, int h, int col) {
      c.fill(x + 2, y, x + w - 2, y + h, col);
      c.fill(x, y + 2, x + 2, y + h - 2, col);
      c.fill(x + w - 2, y + 2, x + w, y + h - 2, col);
      c.fill(x + 1, y + 1, x + 2, y + 2, col);
      c.fill(x + w - 2, y + 1, x + w - 1, y + 2, col);
      c.fill(x + 1, y + h - 2, x + 2, y + h - 1, col);
      c.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, col);
   }

   private static void outline(GuiGraphics c, int x, int y, int w, int h, int col) {
      c.fill(x + 2, y, x + w - 2, y + 1, col);
      c.fill(x + 2, y + h - 1, x + w - 2, y + h, col);
      c.fill(x, y + 2, x + 1, y + h - 2, col);
      c.fill(x + w - 1, y + 2, x + w, y + h - 2, col);
   }
}
