package com.astra;

import com.astra.gui.AstraScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/**
 * Clean cards in the pause menu (bottom left): what is playing on the PC (cover, title, play/pause,
 * skip, progress), a "Press Enter to open Social" bar, your own profile with an add-friend button and a
 * row of quick buttons (friend requests with a badge, screenshots, mute). Only drawn where they don't
 * cover the menu's buttons.
 */
public final class PauseCards {
   private static final int W = 200;
   private static final int MEDIA_H = 64;
   private static final int BAR_H = 20;
   private static final int ROW_H = 28;
   private static final int GAP = 4;
   private static long shownAt;
   private static float mutedFrom = -1.0F;
   /** Hit areas of the last frame: {x, y, w, h} per action. */
   private static final int[][] HIT = new int[7][];
   private static final int PLAY = 0, PREV = 1, NEXT = 2, SOCIAL = 3, ADD = 4, SHOTS = 5, MUTE = 6;
   /** Smooth hover per action (0..1), and per card: media, social, profile, quick buttons. */
   private static final float[] HOV = new float[7];
   private static final float[] CARD_HOV = new float[4];
   private static long lastFrame;

   private PauseCards() {
   }

   /** Music is read from Windows while the pause menu (with the cards) was open in the last seconds. */
   public static boolean wantsMusic() {
      return Effects.pauseCards && Effects.pauseCardsMusic && System.currentTimeMillis() - shownAt < 8000L;
   }

   /** Where the cards go, or null when there is no room left of the menu's buttons. */
   private static int[] place(Screen s) {
      int colLeft = s.width;
      for (var e : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(s)) {
         if (e instanceof AbstractWidget w && w.visible && w.getX() > 4) {
            colLeft = Math.min(colLeft, w.getX());
         }
      }

      int h = BAR_H + GAP + ROW_H + (musicShown() ? MEDIA_H + GAP : 0);
      int room = colLeft - 12;
      // too little room next to the buttons: the cards shrink (down to 45 %)
      float k = Math.min(1.0F, room / (float)W);
      k = Math.min(k, (s.height - 30) / (float)h);
      if (k < 0.45F) {
         return null;
      }

      return new int[]{6, s.height - 6 - Math.round(h * k), W, h, Math.round(k * 1000.0F)};
   }

   /** Game test: a song to show instead of the PC's. */
   public static SpotifyWatcher.Track testTrack;

   private static final SpotifyWatcher.Track IDLE = new SpotifyWatcher.Track("Play a song on Spotify", "Nothing playing", 0, 0, false);

   /**
    * The song for the music card: Spotify's window, else Windows' media session (Spotify app, browser, any player).
    * With nothing playing the card still shows, so the controls are always there.
    */
   private static SpotifyWatcher.Track track() {
      if (testTrack != null) {
         return testTrack;
      }

      SpotifyWatcher.Track t = SpotifyWatcher.track();
      if (t != null) {
         return t;
      }

      com.astra.studio.media.MediaSession.Track m = com.astra.studio.media.MediaSession.chosen();
      if (m != null && m.title() != null && !m.title().isBlank()) {
         return new SpotifyWatcher.Track(m.artist() == null ? "" : m.artist(), m.title(), (int)m.position(), (int)Math.max(0.0, m.dur()), m.playing());
      }

      return IDLE;
   }

   private static boolean musicShown() {
      return Effects.pauseCardsMusic && track() != null;
   }

   private static float dt() {
      long now = System.nanoTime();
      float d = lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - lastFrame) / 1.0E9F);
      lastFrame = now;
      return d;
   }

   /** Moves the smooth hover of action i towards whether the mouse is on it; returns it. */
   private static float hov(int i, int mx, int my, float dt) {
      HOV[i] = HudCard.approach(HOV[i], in(HIT[i], mx, my) ? 1.0F : 0.0F, dt);
      return HOV[i];
   }

   private static float cardHov(int i, int[] box, int mx, int my, float dt) {
      CARD_HOV[i] = HudCard.approach(CARD_HOV[i], in(box, mx, my) ? 1.0F : 0.0F, dt);
      return CARD_HOV[i];
   }

   /** Icon colour: light grey, turning into the accent on hover. */
   private static int iconCol(float h, int accent) {
      return MenuTheme.lerp(0xFFDCE1E6, 0xFF000000 | accent, h);
   }

   private static boolean in(int[] r, double mx, double my) {
      return r != null && mx >= r[0] && my >= r[1] && mx < r[0] + r[2] && my < r[1] + r[3];
   }

   public static void render(Screen s, GuiGraphics ctx, int mx, int my) {
      java.util.Arrays.fill(HIT, null);
      starHit = null;
      if (!Effects.pauseCards) {
         return;
      }

      shownAt = System.currentTimeMillis();
      SpotifyWatcher.start();
      int[] p = place(s);
      if (p == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      float k = p[4] / 1000.0F;
      scale = k;
      originX = p[0];
      originY = p[1];
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, p[0], p[1]);
      com.astra.compat.Gui.scale(ctx, k, k);
      mx = (int)Math.floor((mx - p[0]) / k);
      my = (int)Math.floor((my - p[1]) / k);
      int x = 0;
      int y = 0;
      int w = p[2];
      int accent = MenuTheme.accent() | 0xFF000000;
      float dt = dt();
      if (musicShown()) {
         media(ctx, font, x, y, w, mx, my, accent, dt);
         y += MEDIA_H + GAP;
      }

      // Social bar
      HIT[SOCIAL] = new int[]{x, y, w, BAR_H};
      float hs = hov(SOCIAL, mx, my, dt);
      HudCard.panel(ctx, x, y, w, BAR_H, 7, 1.0F, hs, accent);
      chatIcon(ctx, x + 8, y + 6, iconCol(hs, accent));
      ctx.drawString(font, "Press", x + 22, y + 6, 0xFFB9C2C9, false);
      int kx = x + 22 + font.width("Press ");
      String enter = "Enter";
      MenuTheme.roundR(ctx, kx - 2, y + 4, font.width(enter) + 5, 12, 3, 0x30FFFFFF);
      MenuTheme.outlineR(ctx, kx - 2, y + 4, font.width(enter) + 5, 12, 3, 0x40FFFFFF);
      ctx.drawString(font, enter, kx + 1, y + 6, 0xFFFFFFFF, false);
      ctx.drawString(font, "to open Social", kx + font.width(enter) + 7, y + 6, 0xFFB9C2C9, false);
      y += BAR_H + GAP;
      // Profile + quick buttons
      int bw = 76;
      int pw = w - bw - GAP;
      int[] profile = {x, y, pw, ROW_H};
      HudCard.panel(ctx, x, y, pw, ROW_H, 8, 1.0F, cardHov(2, profile, mx, my, dt) * 0.5F, accent);
      if (mc.player != null) {
         // the head with a thin accent ring and a green "online" dot
         MenuTheme.roundR(ctx, x + 4, y + 4, 20, 20, 5, 0x50000000 | accent & 0xFFFFFF);
         PlayerFaceRenderer.draw(ctx, mc.player.getSkin(), x + 6, y + 6, 16);
         MenuTheme.roundR(ctx, x + 18, y + 18, 7, 7, 3, 0xFF111419);
         MenuTheme.roundR(ctx, x + 19, y + 19, 5, 5, 2, 0xFF3DDC84);
      }

      String name = mc.getUser().getName();
      int nameW = pw - 30 - 22;
      ctx.drawString(font, font.plainSubstrByWidth(name, nameW), x + 29, y + 5, 0xFFFFFFFF, false);
      ctx.drawString(font, "You", x + 29, y + 16, 0xFF8E99A2, false);
      HIT[ADD] = new int[]{x + pw - 20, y + 6, 16, 16};
      float ha = hov(ADD, mx, my, dt);
      if (ha > 0.02F) {
         MenuTheme.roundR(ctx, x + pw - 21, y + 5, 18, 18, 5, Math.round(0x30 * ha) << 24 | accent & 0xFFFFFF);
      }

      addFriendIcon(ctx, x + pw - 18, y + 9, iconCol(ha, accent));
      int qx = x + pw + GAP;
      int[] quick = {qx, y, bw, ROW_H};
      HudCard.panel(ctx, qx, y, bw, ROW_H, 8, 1.0F, cardHov(3, quick, mx, my, dt) * 0.5F, accent);
      int cell = bw / 3;
      // thin dividers between the three buttons
      ctx.fill(qx + cell, y + 8, qx + cell + 1, y + ROW_H - 8, 0x18FFFFFF);
      ctx.fill(qx + 2 * cell, y + 8, qx + 2 * cell + 1, y + ROW_H - 8, 0x18FFFFFF);
      int reqs = Social.requests().size();
      int[] star = {qx, y, cell, ROW_H};
      starHit = star;
      starIcon(ctx, qx + cell / 2 - 5, y + 9, in(star, mx, my) ? accent : 0xFF5B9BFF);
      if (reqs > 0) {
         String n = reqs > 9 ? "9+" : String.valueOf(reqs);
         int bx = qx + cell / 2 + 3;
         int bwid = Math.max(9, font.width(n) + 4);
         MenuTheme.roundR(ctx, bx - 1, y + 3, bwid + 2, 11, 5, 0xFF111419);
         MenuTheme.roundR(ctx, bx, y + 4, bwid, 9, 4, 0xFFFF4D6A);
         ctx.drawString(font, n, bx + bwid / 2 - font.width(n) / 2, y + 5, 0xFFFFFFFF, false);
      }

      HIT[SHOTS] = new int[]{qx + cell, y, cell, ROW_H};
      float hsh = hov(SHOTS, mx, my, dt);
      if (hsh > 0.02F) {
         MenuTheme.roundR(ctx, qx + cell + 2, y + 3, cell - 3, ROW_H - 6, 5, Math.round(0x22 * hsh) << 24 | accent & 0xFFFFFF);
      }

      imageIcon(ctx, qx + cell + cell / 2 - 5, y + 9, iconCol(hsh, accent));
      HIT[MUTE] = new int[]{qx + 2 * cell, y, bw - 2 * cell, ROW_H};
      boolean muted = mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0.0F;
      float hm = hov(MUTE, mx, my, dt);
      if (hm > 0.02F) {
         MenuTheme.roundR(ctx, qx + 2 * cell + 2, y + 3, bw - 2 * cell - 5, ROW_H - 6, 5, Math.round(0x22 * hm) << 24 | accent & 0xFFFFFF);
      }

      speakerIcon(ctx, qx + 2 * cell + cell / 2 - 5, y + 9, muted ? MenuTheme.lerp(0xFFFF5A6E, 0xFF000000 | accent, hm) : iconCol(hm, accent), muted);
      com.astra.compat.Gui.pop(ctx);
   }

   private static float scale = 1.0F;
   private static int originX;
   private static int originY;

   private static int[] starHit;

   private static void media(GuiGraphics ctx, Font font, int x, int y, int w, int mx, int my, int accent, float dt) {
      SpotifyWatcher.Track t = track();
      int[] box = {x, y, w, MEDIA_H};
      HudCard.panel(ctx, x, y, w, MEDIA_H, 10, 1.0F, cardHov(0, box, mx, my, dt) * 0.5F, accent);
      Identifier cover = SpotifyOverlay.cover();
      if (cover != null) {
         MenuTheme.shadow(ctx, x + 7, y + 7, 34, 34, 6, 3, 50);
         HudCard.roundedTexture(ctx, cover, x + 7, y + 7, 34, 6);
      } else {
         int c2 = MenuTheme.accent2() | 0xFF000000;
         ctx.fillGradient(x + 9, y + 7, x + 39, y + 41, MenuTheme.lerp(0xFF000000 | accent, 0xFF000000, 0.35F), MenuTheme.lerp(c2, 0xFF000000, 0.5F));
         MenuTheme.roundR(ctx, x + 7, y + 9, 34, 30, 2, MenuTheme.lerp(0xFF000000 | accent, 0xFF000000, 0.4F));
         MenuTheme.outlineR(ctx, x + 7, y + 7, 34, 34, 6, 0x30FFFFFF);
         noteIcon(ctx, x + 19, y + 18, 0xFFFFFFFF);
      }

      int tx = x + 48;
      int textW = w - 48 - 32;
      // a small label, the title in bold and the artist
      String label = t.playing() ? "NOW PLAYING" : "PAUSED";
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, tx, y + 8);
      com.astra.compat.Gui.scale(ctx, 0.62F, 0.62F);
      ctx.drawString(font, net.minecraft.network.chat.Component.literal(label).withStyle(net.minecraft.ChatFormatting.BOLD), 0, 0,
         t.playing() ? 0xFF000000 | accent : 0xFF8E99A2, false);
      com.astra.compat.Gui.pop(ctx);
      if (t.playing()) {
         HudCard.equalizer(ctx, tx + Math.round(font.width(label) * 0.62F) + 8, y + 13, accent);
      }

      ctx.drawString(font, net.minecraft.network.chat.Component.literal(font.plainSubstrByWidth(t.title(), textW - 4))
         .withStyle(net.minecraft.ChatFormatting.BOLD), tx, y + 16, 0xFFFFFFFF, false);
      ctx.drawString(font, font.plainSubstrByWidth(t.artist(), textW), tx, y + 28, 0xFFA3AEB6, false);
      // play / pause: a round accent button with a soft glow
      int cx = x + w - 19;
      int cy = y + 22;
      HIT[PLAY] = new int[]{cx - 11, cy - 11, 22, 22};
      float hp = hov(PLAY, mx, my, dt);
      int r = 11 + Math.round(hp);
      MenuTheme.shadow(ctx, cx - r, cy - r, 2 * r, 2 * r, r, 4, Math.round(30 + 40 * hp));
      MenuTheme.roundR(ctx, cx - r - 3, cy - r - 3, 2 * r + 6, 2 * r + 6, r + 3, Math.round(0x18 + 0x20 * hp) << 24 | accent & 0xFFFFFF);
      MenuTheme.roundR(ctx, cx - r, cy - r, 2 * r, 2 * r, r, MenuTheme.lerp(0xFF000000 | accent, MenuTheme.accentHover() | 0xFF000000, hp));
      if (t.playing()) {
         MenuTheme.roundR(ctx, cx - 4, cy - 5, 3, 10, 1, 0xFFFFFFFF);
         MenuTheme.roundR(ctx, cx + 1, cy - 5, 3, 10, 1, 0xFFFFFFFF);
      } else {
         for (int i = 0; i < 10; i++) {
            ctx.fill(cx - 2, cy - 5 + i, cx - 1 + Math.min(i, 9 - i), cy - 4 + i, 0xFFFFFFFF);
         }
      }

      // bottom row: prev, time, bar, length, next
      int by = y + MEDIA_H - 14;
      HIT[PREV] = new int[]{x + 4, by - 3, 14, 12};
      skipIcon(ctx, x + 9, by, MenuTheme.lerp(0xFF7D8890, 0xFFFFFFFF, hov(PREV, mx, my, dt)), false);
      int pos = SpotifyWatcher.track() != null && testTrack == null ? SpotifyWatcher.positionSeconds() : t.positionSeconds();
      String time = SpotifyWatcher.formatTime(pos);
      String len = t.lengthSeconds() > 0 ? SpotifyWatcher.formatTime(t.lengthSeconds()) : "";
      small(ctx, font, time, x + 20, by + 1, 0xFFC9D1D7);
      int timeW = Math.round(font.width(time) * 0.7F);
      int lenW = Math.round(font.width(len) * 0.7F);
      int barX = x + 24 + timeW;
      int barW = w - (barX - x) - 24 - (lenW > 0 ? lenW + 4 : 0);
      float prog = t.lengthSeconds() > 0 ? (float)Math.min(1.0, pos / (double)t.lengthSeconds()) : 0.0F;
      HudCard.bar(ctx, barX, by + 1, barW, prog, accent, t.lengthSeconds() > 0);
      if (lenW > 0) {
         small(ctx, font, len, barX + barW + 4, by + 1, 0xFF8E99A2);
      }

      HIT[NEXT] = new int[]{x + w - 18, by - 3, 14, 12};
      skipIcon(ctx, x + w - 14, by, MenuTheme.lerp(0xFF7D8890, 0xFFFFFFFF, hov(NEXT, mx, my, dt)), true);
   }

   private static void small(GuiGraphics ctx, Font font, String text, int x, int y, int col) {
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, x, y);
      com.astra.compat.Gui.scale(ctx, 0.7F, 0.7F);
      ctx.drawString(font, text, 0, 0, col, false);
      com.astra.compat.Gui.pop(ctx);
   }

   /** A click on the cards; true = it was used. */
   public static boolean click(Screen s, double mx, double my) {
      if (!Effects.pauseCards) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      mx = (mx - originX) / scale;
      my = (my - originY) / scale;
      if (in(HIT[PLAY], mx, my)) {
         MediaKeys.press(MediaKeys.PLAY_PAUSE);
      } else if (in(HIT[PREV], mx, my)) {
         MediaKeys.press(MediaKeys.PREVIOUS);
      } else if (in(HIT[NEXT], mx, my)) {
         MediaKeys.press(MediaKeys.NEXT);
      } else if (in(HIT[SOCIAL], mx, my) || in(HIT[ADD], mx, my) || in(starHit, mx, my)) {
         openSocial(s);
      } else if (in(HIT[SHOTS], mx, my)) {
         mc.setScreen(new com.astra.gui.ScreenshotsScreen(s));
      } else if (in(HIT[MUTE], mx, my)) {
         toggleMute(mc);
      } else {
         return false;
      }

      com.astra.compat.Gui.clickSound();
      return true;
   }

   /** Enter in the pause menu opens Social. */
   public static boolean key(Screen s, int key) {
      if (!Effects.pauseCards || key != 257 && key != 335) {
         return false;
      }

      openSocial(s);
      return true;
   }

   private static void openSocial(Screen s) {
      AstraScreen m = new AstraScreen(s);
      Minecraft.getInstance().setScreen(m);
      m.openGroup(Group.FRIENDS);
   }

   private static void toggleMute(Minecraft mc) {
      var opt = mc.options.getSoundSourceOptionInstance(SoundSource.MASTER);
      double now = opt.get();
      if (now > 0.0) {
         mutedFrom = (float)now;
         opt.set(0.0);
      } else {
         opt.set(mutedFrom > 0.0F ? (double)mutedFrom : 1.0);
         mutedFrom = -1.0F;
      }

      mc.options.save();
   }

   // --- tiny pixel icons (10 x 10) ---------------------------------------------------------------

   private static void chatIcon(GuiGraphics c, int x, int y, int col) {
      c.fill(x, y, x + 9, y + 1, col);
      c.fill(x, y + 6, x + 9, y + 7, col);
      c.fill(x, y, x + 1, y + 9, col);
      c.fill(x + 8, y, x + 9, y + 7, col);
      c.fill(x + 2, y + 2, x + 7, y + 3, col);
      c.fill(x + 2, y + 4, x + 5, y + 5, col);
   }

   private static void addFriendIcon(GuiGraphics c, int x, int y, int col) {
      c.fill(x + 2, y, x + 6, y + 4, col);
      c.fill(x, y + 6, x + 8, y + 7, col);
      c.fill(x, y + 6, x + 1, y + 10, col);
      c.fill(x + 7, y + 6, x + 8, y + 10, col);
      c.fill(x + 10, y + 1, x + 11, y + 6, col);
      c.fill(x + 8, y + 3, x + 13, y + 4, col);
   }

   private static void starIcon(GuiGraphics c, int x, int y, int col) {
      c.fill(x + 4, y, x + 6, y + 3, col);
      c.fill(x, y + 3, x + 10, y + 5, col);
      c.fill(x + 2, y + 5, x + 8, y + 7, col);
      c.fill(x + 1, y + 7, x + 4, y + 10, col);
      c.fill(x + 6, y + 7, x + 9, y + 10, col);
   }

   private static void imageIcon(GuiGraphics c, int x, int y, int col) {
      c.fill(x, y, x + 11, y + 1, col);
      c.fill(x, y + 9, x + 11, y + 10, col);
      c.fill(x, y, x + 1, y + 10, col);
      c.fill(x + 10, y, x + 11, y + 10, col);
      c.fill(x + 2, y + 6, x + 5, y + 8, col);
      c.fill(x + 4, y + 5, x + 9, y + 8, col);
      c.fill(x + 6, y + 2, x + 8, y + 4, col);
   }

   private static void speakerIcon(GuiGraphics c, int x, int y, int col, boolean muted) {
      c.fill(x, y + 3, x + 3, y + 7, col);
      c.fill(x + 3, y + 2, x + 4, y + 8, col);
      c.fill(x + 4, y + 1, x + 5, y + 9, col);
      if (muted) {
         for (int i = 0; i < 5; i++) {
            c.fill(x + 7 + i, y + 3 + i, x + 8 + i, y + 4 + i, col);
            c.fill(x + 11 - i, y + 3 + i, x + 12 - i, y + 4 + i, col);
         }
      } else {
         c.fill(x + 7, y + 3, x + 8, y + 7, col);
         c.fill(x + 9, y + 1, x + 10, y + 9, col);
      }
   }

   private static void skipIcon(GuiGraphics c, int x, int y, int col, boolean forward) {
      for (int i = 0; i < 3; i++) {
         if (forward) {
            c.fill(x + i, y + i, x + i + 1, y + 6 - i, col);
         } else {
            c.fill(x + 3 - i, y + i, x + 4 - i, y + 6 - i, col);
         }
      }

      if (forward) {
         c.fill(x + 4, y, x + 5, y + 6, col);
      } else {
         c.fill(x - 1, y, x, y + 6, col);
      }
   }

   private static void noteIcon(GuiGraphics c, int x, int y, int col) {
      c.fill(x + 6, y, x + 7, y + 9, col);
      c.fill(x + 6, y, x + 10, y + 2, col);
      c.fill(x + 3, y + 8, x + 7, y + 11, col);
   }

   /** Game test: the cards' box, or null. */
   public static int[] boxForTest(Screen s) {
      return place(s);
   }
}
