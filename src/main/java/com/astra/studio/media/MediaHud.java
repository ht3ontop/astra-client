package com.astra.studio.media;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities;
import com.astra.studio.PauseMusic;
import com.astra.studio.Safe;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.CoverCape;
import com.astra.studio.hit.HitColor;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;
import org.joml.Matrix3x2fStack;

public final class MediaHud {
   private static KeyMapping keyToggle;
   private static KeyMapping keyNext;
   private static KeyMapping keyPrev;
   private static KeyMapping keyLyrics;
   private static KeyMapping keyLyricsFix;
   private static KeyMapping keyVolUp;
   private static KeyMapping keyVolDown;
   private static long keysWakeUntil;
   private static int upHeld;
   private static int downHeld;
   private static int volumeSeen;
   public static boolean editing;
   private static long peekUntil;

   public static void register(Category category) {
      keyToggle = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.media_toggle", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
      keyNext = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.media_next", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
      keyPrev = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.media_prev", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
      keyVolUp = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.media_vol_up", Type.KEYSYM, InputConstants.getKey("key.keyboard.keypad.add").getValue(), category)
      );
      keyVolDown = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.media_vol_down", Type.KEYSYM, InputConstants.getKey("key.keyboard.keypad.subtract").getValue(), category)
      );
      keyLyrics = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.lyrics_toggle", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
      keyLyricsFix = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.lyrics_fix", Type.KEYSYM, com.astra.compat.Keys.NONE, category));
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> FloatingLyrics.renderWorld(context.matrices(), context.commandQueue()));
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "media_hud"), (ctx, tick) -> Safe.run("Spotify HUD", () -> render(ctx)));
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "lyrics_bar"), (ctx, tick) -> Safe.run("LyricsBar", () -> LyricsBar.render(ctx)));
      Runtime.getRuntime().addShutdownHook(new Thread(MediaSession::stop, "Astra media stop"));
   }

   public static KeyMapping keyToggle() {
      return keyToggle;
   }

   public static KeyMapping keyNext() {
      return keyNext;
   }

   public static KeyMapping keyPrev() {
      return keyPrev;
   }

   public static KeyMapping keyLyrics() {
      return keyLyrics;
   }

   public static KeyMapping keyVolUp() {
      return keyVolUp;
   }

   public static KeyMapping keyVolDown() {
      return keyVolDown;
   }

   public static KeyMapping keyLyricsFix() {
      return keyLyricsFix;
   }

   public static void peek() {
      peekUntil = Util.getMillis() + 3000L;
   }

   public static void tick(Minecraft client) {
      if (!AccessControl.isAllowed()) {
         MediaSession.tick(client, false);
      } else {
         ModConfig c = ModConfig.get();
         boolean lyrics = c.lyricsOn || FloatingLyrics.editing;
         boolean needed = c.mediaOn
            || lyrics
            || editing
            || Util.getMillis() < peekUntil
            || Util.getMillis() < keysWakeUntil
            || PauseMusic.awake()
            || com.astra.PauseCards.wantsMusic()
            || CoverCape.wantsMedia();
         MediaSession.tick(client, needed);
         if (lyrics || Util.getMillis() < peekUntil || PauseMusic.wantsLyrics()) {
            Lyrics.tick(MediaSession.chosen());
         }

         if (keyToggle != null) {
            while (com.astra.KeyCombo.consumeClick(keyToggle)) {
               mediaCommand("toggle");
            }

            while (com.astra.KeyCombo.consumeClick(keyNext)) {
               mediaCommand("next");
            }

            while (com.astra.KeyCombo.consumeClick(keyPrev)) {
               mediaCommand("prev");
            }

            int steps = 0;

            while (com.astra.KeyCombo.consumeClick(keyVolUp)) {
               steps++;
            }

            while (com.astra.KeyCombo.consumeClick(keyVolDown)) {
               steps--;
            }

            upHeld = keyVolUp.isDown() ? upHeld + 1 : 0;
            downHeld = keyVolDown.isDown() ? downHeld + 1 : 0;
            if (upHeld > 8 && upHeld % 3 == 0) {
               steps++;
            }

            if (downHeld > 8 && downHeld % 3 == 0) {
               steps--;
            }

            if (steps != 0) {
               keysWakeUntil = Util.getMillis() + 120000L;
               MediaSession.volume(steps * 0.05F);
            }

            if (MediaSession.volumeSeq() != volumeSeen) {
               volumeSeen = MediaSession.volumeSeq();
               showVolume(client);
            }

            while (com.astra.KeyCombo.consumeClick(keyLyricsFix)) {
               boolean fixed = FloatingLyrics.toggleFixed();
               overlay(
                  client,
                  fixed
                     ? Lang.t("Lyrics fixed (walls, mountains, sky)", "Lyrics fixiert (Wände, Berge, Himmel)")
                     : Lang.t("Lyrics follow you", "Lyrics folgen dir")
               );
            }

            while (com.astra.KeyCombo.consumeClick(keyLyrics)) {
               c.lyricsOn = !c.lyricsOn;
               c.save();
               overlay(client, c.lyricsOn ? Lang.t("Floating lyrics on", "Floating Lyrics an") : Lang.t("Floating lyrics off", "Floating Lyrics aus"));
            }
         }
      }
   }

   public static void volumeForTest(float delta) {
      keysWakeUntil = Util.getMillis() + 120000L;
      MediaSession.volume(delta);
   }

   private static void mediaCommand(String cmd) {
      keysWakeUntil = Util.getMillis() + 120000L;
      MediaSession.command(cmd);
   }

   private static void showVolume(Minecraft client) {
      float level = MediaSession.volumeLevel();
      if (level < -1.5F) {
         overlay(client, Lang.t("No music player found - is Spotify playing?", "Kein Musik-Player gefunden - läuft Spotify?"));
      } else {
         String app = MediaSession.appName(MediaSession.volumeApp());
         if (level < 0.0F) {
            overlay(
               client,
               Lang.t(
                  "Can't change the volume of " + app + " (no sound from it right now)", "Lautstärke von " + app + " nicht gefunden (gerade kein Ton davon)"
               )
            );
         } else {
            int pct = Math.round(level * 100.0F);
            int bars = Math.round(level * 10.0F);
            MutableComponent text = Component.literal("♪ " + app + "  ")
               .append(Component.literal("▮".repeat(bars)).withStyle(ChatFormatting.GREEN))
               .append(Component.literal("▮".repeat(10 - bars)).withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("  " + pct + " %"));
            overlay(client, text);
         }
      }
   }

   private static void overlay(Minecraft client, String text) {
      overlay(client, Component.literal(text));
   }

   private static void overlay(Minecraft client, Component text) {
      if (client.player != null) {
         client.player.displayClientMessage(text, true);
      }
   }

   public static MediaSession.Track sample() {
      long t = Util.getMillis();
      return new MediaSession.Track(
         "Spotify.exe", Lang.t("Song Name", "Songname"), Lang.t("Artist", "Künstler"), "", true, t / 1000.0 % 185.0, 185.0, true, "", t
      );
   }

   private static void render(GuiGraphics ctx) {
      ModConfig c = ModConfig.get();
      if (c.mediaOn && !editing && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui) {
            MediaSession.Track t = MediaSession.chosen();
            if (t != null && (!c.mediaHidePaused || t.playing())) {
               int[] pos = position(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
               draw(ctx, t, pos[0], pos[1], c.mediaScale, true);
            }
         }
      }
   }

   public static int[] baseSize() {
      ModConfig c = ModConfig.get();
      String var1 = c.mediaStyle;

      return switch (var1) {
         case "compact" -> new int[]{170, 15};
         case "cover" -> new int[]{64, 64 + (c.mediaShowTitle ? 10 : 0) + (c.mediaShowArtist ? 8 : 0) + (!c.mediaShowTitle && !c.mediaShowArtist ? 0 : 3)};
         default -> {
            int lines = (c.mediaShowTitle ? 1 : 0) + (c.mediaShowArtist ? 1 : 0) + (!c.mediaShowProgress && !c.mediaShowTime ? 0 : 1);
            int textH = 10 + Math.max(1, lines) * 11;
            int h = Math.max(c.mediaShowCover ? 50 : 0, textH);
            yield new int[]{c.mediaShowCover ? 190 : 150, h};
         }
      };
   }

   public static int[] position(int screenW, int screenH) {
      ModConfig c = ModConfig.get();
      int[] s = baseSize();
      int w = Math.round(s[0] * c.mediaScale);
      int h = Math.round(s[1] * c.mediaScale);
      int x = Math.round(c.mediaX * Math.max(0, screenW - w));
      int y = Math.round(c.mediaY * Math.max(0, screenH - h));
      return new int[]{x, y, w, h};
   }

   public static int accent() {
      ModConfig c = ModConfig.get();
      if (c.mediaRainbow) {
         return HitColor.rainbow((float)Util.getMillis() / 1000.0F);
      } else {
         return c.mediaCoverColor && MediaSession.coverReady() ? MediaSession.coverColor() : c.mediaColor | 0xFF000000;
      }
   }

   public static void draw(GuiGraphics ctx, MediaSession.Track t, int x, int y, float scale, boolean real) {
      ModConfig c = ModConfig.get();
      int[] s = baseSize();
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(x, y);
      m.scale(scale, scale);
      String var9 = c.mediaStyle;
      switch (var9) {
         case "compact":
            compact(ctx, t, s[0], s[1], real);
            break;
         case "cover":
            coverStyle(ctx, t, s[0], s[1], real);
            break;
         default:
            card(ctx, t, s[0], s[1], real);
      }

      m.popMatrix();
   }

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   private static void background(GuiGraphics ctx, int x1, int y1, int x2, int y2, int accent) {
      ModConfig c = ModConfig.get();
      float a = c.mediaOpacity;
      String var8 = c.mediaBackground;
      switch (var8) {
         case "glass":
            Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-4668192, 0.16F * a + 0.02F));
            Theme.outline(ctx, x1, y1, x2, y2, Theme.withAlpha(-1, 0.22F * a));
            break;
         case "color":
            Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-15921388, a));
            Theme.hGradient(
               ctx, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Theme.withAlpha(Theme.lerpColor(accent, -16777216, 0.35F), 0.75F * a), Theme.withAlpha(-15921388, 0.0F)
            );
         case "none":
            break;
         default:
            Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-15921388, a));
      }
   }

   private static boolean shadow() {
      return "none".equals(ModConfig.get().mediaBackground) || "glass".equals(ModConfig.get().mediaBackground);
   }

   private static void card(GuiGraphics ctx, MediaSession.Track t, int w, int h, boolean real) {
      ModConfig c = ModConfig.get();
      int accent = accent();
      background(ctx, 0, 0, w, h, accent);
      if (!"none".equals(c.mediaBackground)) {
         ctx.fill(0, 4, 2, h - 4, accent);
      }

      int pad = 5;
      int cs = 40;
      int tx = pad + 2;
      if (c.mediaShowCover) {
         int cy = (h - cs) / 2;
         cover(ctx, t, tx, cy, cs, real, accent);
         tx += cs + 6;
      }

      int right = w - pad;
      int lines = (c.mediaShowTitle ? 1 : 0) + (c.mediaShowArtist ? 1 : 0) + (!c.mediaShowProgress && !c.mediaShowTime ? 0 : 1);
      int ty = (h - Math.max(1, lines) * 11) / 2 + 1;
      int titleRight = right;
      if (c.mediaShowState && t.playing()) {
         equalizer(ctx, right - 9, ty + 1, accent);
         titleRight = right - 12;
      }

      if (c.mediaShowApp) {
         String app = t.appName();
         float aw = font().width(app) * 0.6F;
         Theme.smallText(ctx, font(), app, titleRight - aw, ty + 2, Theme.withAlpha(c.mediaTextColor, 0.5F), 0.6F, shadow());
         titleRight -= Math.round(aw) + 4;
      }

      if (c.mediaShowTitle) {
         text(ctx, t.title(), tx, ty, titleRight - tx, c.mediaTextColor, 1.0F);
         ty += 11;
      }

      if (c.mediaShowArtist) {
         String artist = t.artist().isBlank() ? t.appName() : t.artist();
         text(ctx, artist, tx, ty, right - tx, Theme.lerpColor(c.mediaTextColor, -8355712, 0.4F), 1.0F);
         ty += 11;
      }

      if (c.mediaShowProgress || c.mediaShowTime) {
         progress(ctx, t, tx, ty + 1, right, accent);
      }
   }

   private static void compact(GuiGraphics ctx, MediaSession.Track t, int w, int h, boolean real) {
      ModConfig c = ModConfig.get();
      int accent = accent();
      background(ctx, 0, 0, w, h, accent);
      int tx = 3;
      if (c.mediaShowCover) {
         cover(ctx, t, 2, 2, h - 4, real, accent);
         tx = h + 1;
      } else {
         Theme.smallText(ctx, font(), "♪", 4.0F, 4.0F, accent, 1.0F, shadow());
         tx = 13;
      }

      int right = w - 4;
      if (c.mediaShowState && t.playing()) {
         equalizer(ctx, right - 9, 3, accent);
         right -= 12;
      }

      if (c.mediaShowTime && t.dur() > 0.0) {
         String time = time(t.position());
         float tw = font().width(time) * 0.65F;
         Theme.smallText(ctx, font(), time, right - tw, 5.0F, Theme.withAlpha(c.mediaTextColor, 0.6F), 0.65F, shadow());
         right -= Math.round(tw) + 4;
      }

      String line = c.mediaShowTitle ? t.title() : "";
      String artist = t.artist().isBlank() ? "" : t.artist();
      if (c.mediaShowArtist && !artist.isEmpty()) {
         line = line.isEmpty() ? artist : line + "  –  " + artist;
      }

      if (line.isEmpty()) {
         line = t.appName();
      }

      text(ctx, line, tx, 4, right - tx, c.mediaTextColor, 1.0F);
      if (c.mediaShowProgress && t.dur() > 0.0) {
         float f = (float)(t.position() / t.dur());
         ctx.fill(tx, h - 2, w - 2, h - 1, Theme.withAlpha(-1, 0.15F));
         ctx.fill(tx, h - 2, tx + Math.round((w - 2 - tx) * f), h - 1, accent);
      }
   }

   private static void coverStyle(GuiGraphics ctx, MediaSession.Track t, int w, int h, boolean real) {
      ModConfig c = ModConfig.get();
      int accent = accent();
      background(ctx, 0, 0, w, h, accent);
      cover(ctx, t, 0, 0, w, real, accent);
      if (c.mediaShowProgress && t.dur() > 0.0) {
         float f = (float)(t.position() / t.dur());
         ctx.fill(0, w - 3, w, w, -1879048192);
         ctx.fill(0, w - 3, Math.round(w * f), w, accent);
      }

      if (c.mediaShowState && t.playing()) {
         equalizer(ctx, w - 12, 3, accent);
      }

      int ty = w + 3;
      if (c.mediaShowTitle) {
         text(ctx, t.title(), 2, ty, w - 4, c.mediaTextColor, 0.75F);
         ty += 10;
      }

      if (c.mediaShowArtist) {
         text(ctx, t.artist().isBlank() ? t.appName() : t.artist(), 2, ty, w - 4, Theme.lerpColor(c.mediaTextColor, -8355712, 0.4F), 0.65F);
      }
   }

   private static void cover(GuiGraphics ctx, MediaSession.Track t, int x, int y, int size, boolean real, int accent) {
      ModConfig c = ModConfig.get();
      if (real && MediaSession.coverReady()) {
         ctx.blit(RenderPipelines.GUI_TEXTURED, MediaSession.COVER, x, y, 0.0F, 0.0F, size, size, 128, 128, 128, 128);
      } else {
         ctx.fillGradient(x, y, x + size, y + size, Theme.lerpColor(accent, -16777216, 0.25F), Theme.lerpColor(accent, -16777216, 0.7F));
         float sc = Math.max(1.0F, size / 16.0F);
         float nw = font().width("♪") * sc;
         Theme.smallText(ctx, font(), "♪", x + (size - nw) / 2.0F, y + (size - 8.0F * sc) / 2.0F, -520093697, sc, false);
      }

      if (c.mediaShowState && !t.playing()) {
         ctx.fill(x, y, x + size, y + size, 1879048192);
         int bh = Math.max(4, size / 3);
         int bw = Math.max(1, size / 12);
         int cx = x + size / 2;
         int cy = y + (size - bh) / 2;
         ctx.fill(cx - bw * 2, cy, cx - bw, cy + bh, -251658241);
         ctx.fill(cx + bw, cy, cx + bw * 2, cy + bh, -251658241);
      }
   }

   private static void progress(GuiGraphics ctx, MediaSession.Track t, int x1, int y, int x2, int accent) {
      ModConfig c = ModConfig.get();
      boolean known = t.dur() > 0.0;
      float sc = 0.65F;
      int left = x1;
      int right = x2;
      if (c.mediaShowTime) {
         String a = time(t.position());
         String b = known ? time(t.dur()) : "";
         Theme.smallText(ctx, font(), a, x1, y + 1, Theme.withAlpha(c.mediaTextColor, 0.7F), sc, shadow());
         left = x1 + Math.round(font().width(a) * sc) + 4;
         if (!b.isEmpty()) {
            float bw = font().width(b) * sc;
            Theme.smallText(ctx, font(), b, x2 - bw, y + 1, Theme.withAlpha(c.mediaTextColor, 0.7F), sc, shadow());
            right = x2 - (Math.round(bw) + 4);
         }
      }

      if (c.mediaShowProgress && known && right - left > 8) {
         float f = (float)Math.max(0.0, Math.min(1.0, t.position() / t.dur()));
         Theme.round(ctx, left, y + 2, right, y + 5, Theme.withAlpha(-1, 0.16F));
         int fx = left + Math.round((right - left) * f);
         if (fx > left) {
            Theme.round(ctx, left, y + 2, fx, y + 5, accent);
         }

         ctx.fill(fx - 1, y + 1, fx + 1, y + 6, -1);
      }
   }

   private static void equalizer(GuiGraphics ctx, int x, int y, int color) {
      float t = (float)Util.getMillis() / 1000.0F;

      for (int i = 0; i < 3; i++) {
         float v = 0.35F + 0.65F * (float)Math.abs(Math.sin(t * (5.1 + i * 1.7) + i * 1.3));
         int bh = Math.max(2, Math.round(7.0F * v));
         ctx.fill(x + i * 3, y + 7 - bh, x + i * 3 + 2, y + 7, color);
      }
   }

   private static void text(GuiGraphics ctx, String s, int x, int y, int maxW, int color, float scale) {
      if (maxW > 4 && !s.isEmpty()) {
         Font f = font();
         boolean shadow = shadow();
         float w = f.width(s) * scale;
         if (w <= maxW) {
            Theme.smallText(ctx, f, s, x, y, color, scale, shadow);
         } else if (!ModConfig.get().mediaScroll) {
            Theme.smallText(ctx, f, Theme.ellipsize(f, s, Math.round(maxW / scale)), x, y, color, scale, shadow);
         } else {
            float gap = 28.0F * scale;
            float speed = 22.0F;
            float wait = 1.6F;
            float cycle = (w + gap) / speed + wait;
            float k = (float)Util.getMillis() / 1000.0F % cycle;
            float off = Math.max(0.0F, k - wait) * speed;
            ctx.enableScissor(x, y - 1, x + maxW, y + Math.round(10.0F * scale));
            Theme.smallText(ctx, f, s, x - off, y, color, scale, shadow);
            Theme.smallText(ctx, f, s, x - off + w + gap, y, color, scale, shadow);
            ctx.disableScissor();
         }
      }
   }

   static String time(double seconds) {
      int s = (int)Math.max(0.0, Math.floor(seconds));
      return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
   }

   private MediaHud() {
   }
}
