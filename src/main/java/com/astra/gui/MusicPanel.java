package com.astra.gui;

import com.astra.DebugKeys;
import com.astra.Effects;
import com.astra.MediaKeys;
import com.astra.MenuTheme;
import com.astra.SpotifyWatcher;
import com.astra.compat.AstraBaseScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Music Player: play / pause, next and back for any music on the PC, on buttons and keys. */
final class MusicPanel extends PanelBase {
   /** Which key is being set: 0 play, 1 next, 2 previous, 3 skip MC, 4 stop MC, -1 none. */
   private int waiting = -1;

   MusicPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   /** The page is taller than small windows: scrolled with the mouse wheel. */
   private int scroll;
   private final Glide glide = new Glide();

   private static final int CONTENT = 266;

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, Math.min(this.scroll - (int)Math.signum(amount) * 24, Math.max(0, CONTENT - (this.bottom - this.y))));
      return true;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int baseY = this.y;
      // Smooth scrolling: the page glides; drawing and clicks are cut at the page's edges.
      int drawn = this.beginListPx(ctx, this.glide, this.scroll, baseY, this.bottom);
      this.y = baseY - drawn;
      try {
         this.drawAll(ctx, mx, my);
      } finally {
         this.y = baseY;
         this.endList(ctx);
      }
   }

   private void drawAll(GuiGraphics ctx, int mx, int my) {
      if (!MediaKeys.supported()) {
         this.text(ctx, "The PC Music Player works on Windows only.", this.x, this.y, MenuTheme.subtext());
         this.mcMusic(ctx, mx, my, this.y + 18);
         return;
      }

      this.text(ctx, this.fit("Controls the music playing on your PC (Spotify, a browser...) like your keyboard's media keys", this.w), this.x, this.y, MenuTheme.subtext());
      SpotifyWatcher.Track t = SpotifyWatcher.track();
      String now = t == null ? "Nothing playing (or not Spotify)" : t.title() + " — " + t.artist();
      roundBox(ctx, this.x, this.y + 12, this.w, 22, MenuTheme.card());
      this.text(ctx, "♫ " + this.fit(now, this.w - 20), this.x + 8, this.y + 19, MenuTheme.text());
      int bw = (this.w - 12) / 3;
      int by = this.y + 38;
      this.button(ctx, this.x, by, bw, 18, "⏮ Back", mx, my, false, () -> MediaKeys.press(MediaKeys.PREVIOUS));
      this.button(ctx, this.x + bw + 6, by, bw, 18, "⏯ Play / Pause", mx, my, true, () -> MediaKeys.press(MediaKeys.PLAY_PAUSE));
      this.button(ctx, this.x + (bw + 6) * 2, by, bw, 18, "Next ⏭", mx, my, false, () -> MediaKeys.press(MediaKeys.NEXT));
      int y = by + 24;
      // Two switches side by side: the keys in game, and the song on the HUD.
      int half = (this.w - 8) / 2;
      boolean on = Effects.musicKeys;
      this.text(ctx, "Keys in game", this.x, y + 5, MenuTheme.text());
      this.button(ctx, this.x + half - 50, y, 50, 18, on ? "ON" : "OFF", mx, my, on, () -> {
         Effects.musicKeys = !Effects.musicKeys;
         Effects.save();
      });
      boolean hud = com.astra.SpotifyOverlay.enabled;
      this.text(ctx, "Song on the HUD", this.x + half + 8, y + 5, MenuTheme.text());
      this.button(ctx, this.x + this.w - 50, y, 50, 18, hud ? "ON" : "OFF", mx, my, hud, () -> {
         com.astra.SpotifyOverlay.enabled = !com.astra.SpotifyOverlay.enabled;
         com.astra.SpotifyOverlay.save();
      });
      y += 20;
      String[] names = {"Play / Pause", "Next", "Back"};
      int[] keys = {Effects.musicKeyPlay, Effects.musicKeyNext, Effects.musicKeyPrev};
      for (int i = 0; i < 3; i++) {
         int idx = i;
         this.text(ctx, "Key: " + names[i], this.x + 8, y + 5, MenuTheme.subtext());
         String label = this.waiting == i ? "press a key…" : keys[i] < 0 ? "No key" : DebugKeys.keyName(keys[i]);
         this.button(ctx, this.x + this.w - 110, y, 110, 18, label, mx, my, this.waiting == i || keys[i] >= 0, () -> this.waiting = this.waiting == idx ? -1 : idx);
         y += 18;
      }

      this.mcMusic(ctx, mx, my, y + 6);
   }

   /** Minecraft's own background music: skip and stop / resume, on buttons and keys. */
   private void mcMusic(GuiGraphics ctx, int mx, int my, int y) {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      this.text(ctx, "Minecraft music", this.x, y, MenuTheme.text());
      String now = !com.astra.McMusic.enabled(mc) ? "Music is off (Options > Sounds)" : com.astra.McMusic.paused ? "Stopped by you" : com.astra.McMusic.nowPlaying() == null ? "Nothing playing right now" : com.astra.McMusic.nowPlaying();
      this.text(ctx, "♫ " + this.fit(now, this.w - 20), this.x + 8, y + 12, MenuTheme.subtext());
      int bw = (this.w - 6) / 2;
      this.button(ctx, this.x, y + 24, bw, 18, "Skip track ⏭", mx, my, false, com.astra.McMusic::skip);
      this.button(ctx, this.x + bw + 6, y + 24, bw, 18, com.astra.McMusic.paused ? "▶ Resume" : "⏹ Stop", mx, my, com.astra.McMusic.paused, com.astra.McMusic::togglePause);
      this.button(ctx, this.x, y + 46, this.w, 18, "Choose a song…", mx, my, false, () -> mc.setScreen(new McTrackScreen(mc.screen)));
      String[] names = {"Key: Skip track", "Key: Stop / Resume"};
      int[] keys = {Effects.mcMusicKeySkip, Effects.mcMusicKeyPause};
      int ky = y + 68;
      for (int i = 0; i < 2; i++) {
         int idx = 3 + i;
         this.text(ctx, names[i], this.x + 8, ky + 5, MenuTheme.subtext());
         String label = this.waiting == idx ? "press a key…" : keys[i] < 0 ? "No key" : DebugKeys.keyName(keys[i]);
         this.button(ctx, this.x + this.w - 110, ky, 110, 18, label, mx, my, this.waiting == idx || keys[i] >= 0, () -> this.waiting = this.waiting == idx ? -1 : idx);
         ky += 18;
      }
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.waiting < 0) {
         return false;
      }

      int k = key.isEscape() ? -1 : key.key();
      switch (this.waiting) {
         case 0 -> Effects.musicKeyPlay = k;
         case 1 -> Effects.musicKeyNext = k;
         case 3 -> Effects.mcMusicKeySkip = k;
         case 4 -> Effects.mcMusicKeyPause = k;
         default -> Effects.musicKeyPrev = k;
      }

      Effects.save();
      this.waiting = -1;
      return true;
   }
}
