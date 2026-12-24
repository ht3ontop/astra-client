package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.Trails;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Trails: three tabs (Trail, Kill, Mace) with a live animated preview, then "More" for every extra setting.
 * Trail: preview strip, Self / Player toggles, colour dots, length, opacity. Kill and Mace: a grid of
 * animated style tiles (the hovered one is named under the grid), a colour row and a Test button.
 */
final class TrailsPanel extends PanelBase {
   private static final String[] TABS = {"Trail", "Kill", "Mace", "More"};
   private static final String[] LENGTHS = {"Short", "Normal", "Long"};
   private static final int[] LENGTH_POINTS = {30, 60, 110};
   private static float gridScroll;
   private static int moreScroll;
   private static final Glide GRID_GLIDE = new Glide();
   private static final Glide MORE_GLIDE = new Glide();

   private static Effects.KillEffect lastKill = Effects.KillEffect.POPUP;

   private ColourPopup popup;
   private Slider drag;
   private int hoverTile = -1;

   private record Slider(int x, int w, double min, double max, double snap, DoubleConsumer set) {
   }

   TrailsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   // --- small drawing helpers --------------------------------------------------------------------

   private static int card() {
      return AstraScreen.withAlpha(0x000000, 90);
   }

   private static int mix(int a, int b, float f) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * f);
      return r << 16 | g << 8 | bl;
   }

   static void dot(GuiGraphics c, float x, float y, float r, float a, int rgb) {
      if (a < 0.03F) {
         return;
      }

      int al = (int)(Math.min(1.0F, a) * 255.0F);
      int s = Math.max(1, Math.round(r));
      int px = Math.round(x - s / 2.0F);
      int py = Math.round(y - s / 2.0F);
      c.fill(px, py, px + s, py + s, al << 24 | rgb & 0xFFFFFF);
   }

   private static void ring(GuiGraphics c, float cx, float cy, float rad, float squash, int n, float a, int rgb) {
      for (int i = 0; i < n; i++) {
         double ang = Math.PI * 2 * i / n;
         dot(c, cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad * squash, 1.8F, a, rgb);
      }
   }

   private void toggle(GuiGraphics ctx, int x, int y, boolean on, Runnable flip) {
      roundBox(ctx, x, y, 22, 11, on ? AstraScreen.withAlpha(MenuTheme.accent(), 230) : 0x40FFFFFF);
      int kx = on ? x + 12 : x + 1;
      roundBox(ctx, kx, y + 1, 9, 9, on ? 0xFFFFFFFF : 0xFFB0B4C0);
      this.hit(x - 2, y - 2, 26, 15, () -> this.act(flip));
   }

   private void act(Runnable r) {
      r.run();
      Effects.save();
   }

   private void sliderBar(GuiGraphics ctx, int x, int cy, int w, double min, double max, double snap, double value, DoubleConsumer set) {
      roundBox(ctx, x, cy - 2, w, 4, 0x40FFFFFF);
      float f = (float)Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
      roundBox(ctx, x, cy - 2, Math.max(4, Math.round(w * f)), 4, AstraScreen.withAlpha(MenuTheme.accent(), 230));
      int kx = x + Math.round(w * f);
      roundBox(ctx, kx - 4, cy - 4, 8, 8, 0xFFFFFFFF);
      Slider s = new Slider(x, w, min, max, snap, set);
      this.hit(x - 4, cy - 7, w + 8, 14, () -> {
         this.drag = s;
         this.applySlider(s, this.clickX);
      });
   }

   private void applySlider(Slider s, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - s.x) / s.w));
      double v = s.min + (s.max - s.min) * f;
      if (s.snap > 0) {
         v = Math.round(v / s.snap) * s.snap;
      }

      s.set.accept(Math.max(s.min, Math.min(s.max, v)));
   }

   @Override
   boolean drag(double mx, double my) {
      if (this.popup != null && this.popup.dragging()) {
         this.popup.move(mx, my);
         return true;
      }

      if (this.drag != null) {
         this.applySlider(this.drag, mx);
         return true;
      }

      return false;
   }

   @Override
   void release() {
      if (this.popup != null) {
         this.popup.release();
      }

      if (this.drag != null) {
         this.drag = null;
         Effects.save();
      }
   }

   @Override
   boolean click(double mx, double my) {
      if (this.popup != null) {
         if (this.popup.click(mx, my)) {
            return true;
         }

         this.popup = null;
      }

      boolean r = super.click(mx, my);
      if (r) {
         Effects.save();
      }

      return r;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      if (Trails.panelTab == 3) {
         moreScroll = Math.max(0, moreScroll - (int)Math.signum(amount) * 20);
         return true;
      }

      if (Trails.panelTab >= 1) {
         gridScroll = Math.max(0.0F, gridScroll - (float)amount * 24.0F);
         return true;
      }

      return false;
   }

   // --- the mod's master switch per tab ----------------------------------------------------------

   private static boolean tabOn(int t) {
      return switch (t) {
         case 0 -> Trails.on;
         case 1 -> Effects.killEffect != Effects.KillEffect.OFF;
         case 2 -> Effects.maceRing;
         default -> true;
      };
   }

   private static void flipTab(int t) {
      switch (t) {
         case 0 -> Trails.on = !Trails.on;
         case 1 -> {
            if (Effects.killEffect != Effects.KillEffect.OFF) {
               lastKill = Effects.killEffect;
               Effects.killEffect = Effects.KillEffect.OFF;
            } else {
               Effects.killEffect = lastKill;
            }
         }
         case 2 -> Effects.maceRing = !Effects.maceRing;
         default -> {
         }
      }
   }

   private static void resetAll() {
      Trails.resetTrail();
      Effects.killEffect = Effects.KillEffect.OFF;
      Effects.maceRing = false;
      Effects.maceStyle = 0;
      Trails.applyFxColour(0);
      Trails.fxLength = 1.0;
   }

   // --- drawing ----------------------------------------------------------------------------------

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.hoverTile = -1;
      // Tab bar.
      int tw = 52;
      roundBox(ctx, this.x, this.y, tw * TABS.length + 4, 18, card());
      for (int i = 0; i < TABS.length; i++) {
         int tx = this.x + 2 + i * tw;
         boolean sel = Trails.panelTab == i;
         boolean hov = over(mx, my, tx, this.y + 2, tw, 14);
         if (sel) {
            roundBox(ctx, tx, this.y + 2, tw, 14, AstraScreen.withAlpha(MenuTheme.accent(), 70));
         }

         int tcol = sel ? MenuTheme.text() : hov ? MenuTheme.text() : MenuTheme.subtext();
         int labelX = tx + (tw - this.font.width(TABS[i]) - (i < 3 ? 6 : 0)) / 2 + (i < 3 ? 6 : 0);
         if (i < 3) {
            roundBox(ctx, labelX - 7, this.y + 7, 4, 4, tabOn(i) ? MenuTheme.accent() : 0x50FFFFFF);
         }

         this.text(ctx, TABS[i], labelX, this.y + 5, tcol);
         int idx = i;
         this.hit(tx, this.y + 2, tw, 14, () -> {
            Trails.panelTab = idx;
            gridScroll = 0;
            GRID_GLIDE.jump(0);

            this.popup = null;
         });
      }

      // Reset and the tab's master switch on the right.
      int right = this.x + this.w;
      if (Trails.panelTab < 3) {
         this.toggle(ctx, right - 22, this.y + 3, tabOn(Trails.panelTab), () -> flipTab(Trails.panelTab));
         right -= 30;
      }

      int rw = this.buttonWidth("Reset");
      this.button(ctx, right - rw, this.y, rw, 18, "Reset", mx, my, false, () -> this.act(TrailsPanel::resetAll));
      int top = this.y + 26;
      switch (Trails.panelTab) {
         case 0 -> this.trailTab(ctx, mx, my, top);
         case 1, 2 -> this.effectTab(ctx, mx, my, top);
         default -> this.moreTab(ctx, mx, my, top);
      }

      if (Trails.panelTab != 0 || this.bottom - this.y >= 200) {
         this.text(ctx, "Only you see trails and effects", this.x, this.bottom - 8, MenuTheme.subtext());
      }

      if (this.popup != null) {
         this.popup.render(ctx, this.font, System.currentTimeMillis() / 1000.0);
      }
   }

   private int rowH = 25;

   private void rowLabel(GuiGraphics ctx, int y, String label, String sub, int mx, int my) {
      int h = this.rowH - 1;
      if (over(mx, my, this.x - 4, y, this.w + 8, h)) {
         roundBox(ctx, this.x - 4, y, this.w + 8, h, 0x0DFFFFFF);
      }

      if (this.rowH >= 25) {
         this.text(ctx, label, this.x, y + 4, MenuTheme.text());
         this.text(ctx, this.fit(sub, this.w / 2 - 6), this.x, y + 14, MenuTheme.subtext());
      } else {
         this.text(ctx, label, this.x, y + (h - 8) / 2, MenuTheme.text());
         int lx = this.x + this.font.width(label) + 8;
         this.text(ctx, this.fit(sub, this.w / 2 - 70), lx, y + (h - 8) / 2, MenuTheme.subtext());
      }
   }

   private void swatches(GuiGraphics ctx, int rightX, int cy, int selected, IntConsumer pick, int mx, int my) {
      int n = Trails.FX_COLOURS.length;
      int sw = 9;
      int gap = 6;
      int x0 = rightX - n * sw - (n - 1) * gap;
      for (int i = 0; i < n; i++) {
         int sx = x0 + i * (sw + gap);
         boolean sel = i == selected;
         boolean hov = over(mx, my, sx - 3, cy - sw / 2 - 3, sw + 6, sw + 6);
         if (sel || hov) {
            roundBox(ctx, sx - 2, cy - sw / 2 - 2, sw + 4, sw + 4, sel ? 0xFFFFFFFF : 0x60FFFFFF);
            roundBox(ctx, sx - 1, cy - sw / 2 - 1, sw + 2, sw + 2, 0xFF101018);
         }

         roundBox(ctx, sx, cy - sw / 2, sw, sw, 0xFF000000 | Trails.paletteRgb(i));
         int idx = i;
         this.hit(sx - 3, cy - sw / 2 - 3, sw + 6, sw + 6, () -> pick.accept(idx));
      }
   }

   // ----- Trail tab

   private void trailTab(GuiGraphics ctx, int mx, int my, int top) {
      int avail = this.bottom - 14 - top;
      int ph = avail >= 190 ? 46 : 32;
      this.rowH = Math.max(18, Math.min(25, (avail - ph - 6) / 5));
      roundBox(ctx, this.x, top, this.w, ph, card());
      ctx.enableScissor(this.x + 1, top + 1, this.x + this.w - 1, top + ph - 1);
      this.trailPreview(ctx, this.x, top, this.w, ph);
      ctx.disableScissor();
      int y = top + ph + 6;
      int right = this.x + this.w - 4;
      int cy = this.rowH / 2;
      this.rowLabel(ctx, y, "Self Trail", "Strands behind you", mx, my);
      this.toggle(ctx, right - 22, y + cy - 6, Trails.selfTrail, () -> Trails.selfTrail = !Trails.selfTrail);
      y += this.rowH;
      this.rowLabel(ctx, y, "Player Trail", "Strands behind other players", mx, my);
      this.toggle(ctx, right - 22, y + cy - 6, Trails.playerTrail, () -> Trails.playerTrail = !Trails.playerTrail);
      y += this.rowH;
      this.rowLabel(ctx, y, "Color", Trails.FX_COLOURS[Trails.palette], mx, my);
      this.swatches(ctx, right, y + cy, Trails.palette, Trails::applyPalette, mx, my);
      y += this.rowH;
      this.rowLabel(ctx, y, "Length", "How long the strands stay", mx, my);
      this.segments(ctx, right, y + cy, LENGTHS, nearestLength(), i -> Trails.length = LENGTH_POINTS[i], mx, my);
      y += this.rowH;
      this.rowLabel(ctx, y, "Opacity", "How see-through the strands are", mx, my);
      String pct = Math.round(Trails.opacity * 100.0) + "%";
      this.text(ctx, pct, right - this.font.width(pct), y + cy - 4, MenuTheme.subtext());
      this.sliderBar(ctx, right - this.font.width("100%") - 8 - 96, y + cy, 96, 0.1, 1.0, 0.01, Trails.opacity, v -> Trails.opacity = v);
   }

   private static int nearestLength() {
      int best = 0;
      for (int i = 1; i < LENGTH_POINTS.length; i++) {
         if (Math.abs(LENGTH_POINTS[i] - Trails.length) < Math.abs(LENGTH_POINTS[best] - Trails.length)) {
            best = i;
         }
      }

      return best;
   }

   private void segments(GuiGraphics ctx, int rightX, int cy, String[] names, int selected, IntConsumer pick, int mx, int my) {
      int total = 4;
      int[] ws = new int[names.length];
      for (int i = 0; i < names.length; i++) {
         ws[i] = this.font.width(names[i]) + 12;
         total += ws[i];
      }

      int x0 = rightX - total;
      roundBox(ctx, x0, cy - 8, total, 16, card());
      int sx = x0 + 2;
      for (int i = 0; i < names.length; i++) {
         boolean sel = i == selected;
         boolean hov = over(mx, my, sx, cy - 6, ws[i], 12);
         if (sel) {
            roundBox(ctx, sx, cy - 6, ws[i], 12, AstraScreen.withAlpha(MenuTheme.accent(), 90));
         }

         this.text(ctx, names[i], sx + 6, cy - 4, sel || hov ? MenuTheme.text() : MenuTheme.subtext());
         int idx = i;
         this.hit(sx, cy - 6, ws[i], 12, () -> pick.accept(idx));
         sx += ws[i];
      }
   }

   /**
    * Three glowing strands waving towards the tail, in the trail's colours, as soft light (one glow every couple of
    * pixels, not hundreds of square dots); with a soft lit backdrop. Off: still shown, dimmed, with an "Off" chip.
    */
   private void trailPreview(GuiGraphics c, int x, int y, int w, int h) {
      boolean enabled = Trails.on && (Trails.selfTrail || Trails.playerTrail);
      float t = (System.currentTimeMillis() % 100000L) / 1000.0F;
      float headX = x + w * 0.84F + (float)Math.sin(t * 1.7F) * 3.0F;
      float cy = y + h / 2.0F + (float)Math.sin(t * 2.3F) * 1.5F;
      float len = w * 0.8F * Math.max(0.25F, Math.min(1.0F, Trails.length / 110.0F));
      float op = (float)Math.max(0.25, Trails.opacity);
      c.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0x60070910, 0x60101420);
      FxDraw.oval(c, headX - len * 0.4F, cy, len * 0.6F, h * 0.6F, 0.12F * op, Trails.colour1);
      float amp0 = h * 0.28F;
      for (int j = 0; j < 3; j++) {
         // a smooth ribbon: soft beams between points every few pixels
         float lx = headX;
         float ly = cy;
         for (float d = 5.0F; d < len; d += 5.0F) {
            float u = d / len;
            float amp = 1.5F + amp0 * (float)Math.pow(u, 0.8);
            float wave = (float)Math.sin(d * 0.09F - t * 3.2F + j * 2.094F) * (0.8F + 0.35F * (float)Math.sin(d * 0.03F + j * 2.1F));
            float px = headX - d;
            float py = cy + wave * amp + (float)Math.sin(d * 0.02F - t) * 2.0F * u;
            float a = (float)Math.pow(1.0F - u, 1.4) * op;
            int rgb = Trails.colourMode == 2 ? java.awt.Color.HSBtoRGB((u * 0.8F + t * 0.25F) % 1.0F, 0.8F, 1.0F) : mix(Trails.colour1, Trails.colour2, u);
            FxDraw.beam(c, lx, ly, px, py, 1.6F * (1.0F - u * 0.5F), a * 0.9F, rgb);
            lx = px;
            ly = py;
         }
      }

      FxDraw.glow(c, headX + 2, cy, 9.0F, 0.35F, Trails.colour1);
      FxDraw.glow(c, headX + 2, cy, 3.0F, 0.95F, 0xFFFFFF);
      if (!enabled) {
         FxDraw.off(c, this.font, x + 1, y + 1, x + w - 1, y + h - 1);
      }
   }

   // ----- Kill / Mace tabs

   private record Tile(String name, String icon, boolean selected, Runnable pick) {
   }

   private static String killIcon(Effects.KillEffect k) {
      return switch (k) {
         case LIGHTNING -> "lightning";
         case SHOCKWAVE -> "shockwave";
         case LIGHT_PILLAR -> "pillar";
         case POPUP -> "popup";
         case SOUL, SOULS -> "soul";
         case DRONE -> "ufo";
         case BLACK_HOLE -> "blackhole";
         case METEOR -> "meteor";
         case GRAVESTONE -> "grave";
         case SNAP -> "snap";
         case ROCKET -> "rocket";
         case ANVIL -> "anvil";
         case TORNADO -> "tornado";
         case ICE_STATUE, FROST -> "freeze";
         case OBSIDIAN_CUT -> "glasscut";
         default -> "";
      };
   }

   static String initials(String name) {
      StringBuilder b = new StringBuilder();
      for (String w : name.replaceAll("[^A-Za-z0-9 ]", "").trim().split(" +")) {
         if (!w.isEmpty() && b.length() < 2) {
            b.append(w.charAt(0));
         }
      }

      return b.toString();
   }

   private static final String[] MACE_ICONS = {"ring", "freeze", "lightning", "blackhole", "meteor", "crater", "anime", "gravity", "shatter", "meteor", "damage", "moon"};

   private void effectTab(GuiGraphics ctx, int mx, int my, int top) {
      boolean kill = Trails.panelTab == 1;
      java.util.List<Tile> tiles = new java.util.ArrayList<>();
      if (kill) {
         tiles.add(new Tile("None", "", Effects.killEffect == Effects.KillEffect.OFF, () -> Effects.killEffect = Effects.KillEffect.OFF));
         for (int pass = 0; pass < 2; pass++) {
            for (Effects.KillEffect k : Effects.KillEffect.values()) {
               if (k == Effects.KillEffect.OFF || killIcon(k).isEmpty() != (pass == 1)) {
                  continue;
               }

               tiles.add(new Tile(k.label, killIcon(k), Effects.killEffect == k, () -> {
                  Effects.killEffect = k;
                  lastKill = k;
               }));
            }
         }
      } else {
         tiles.add(new Tile("None", "", !Effects.maceRing, () -> Effects.maceRing = false));
         for (int i = 0; i < Effects.MACE_STYLES.length; i++) {
            int idx = i;
            tiles.add(new Tile(Effects.MACE_STYLES[i], MACE_ICONS[i], Effects.maceRing && Effects.maceStyle == i, () -> {
               Effects.maceRing = true;
               Effects.maceStyle = idx;
            }));
         }
      }

      this.text(ctx, kill ? "Kill effects" : "Mace effects", this.x, top + 2, MenuTheme.text());
      int gx = this.x;
      int gw = (this.w - 24) / 2;
      int gy = top + 16;
      int gh = this.bottom - 14 - 12 - gy;
      int cols = 5;
      int gap = 4;
      int ts = (gw - gap * (cols - 1)) / cols;
      int step = ts + gap;
      int content = (tiles.size() + cols - 1) / cols * step;
      gridScroll = Math.max(0.0F, Math.min(gridScroll, Math.max(0, content - gh)));
      String name = "";
      for (int i = 0; i < tiles.size(); i++) {
         if (tiles.get(i).selected) {
            name = tiles.get(i).name;
         }
      }

      ctx.enableScissor(gx - 2, gy, gx + gw + 2, gy + gh);
      float t = (System.currentTimeMillis() % 3000L) / 3000.0F;
      int rgb = kill ? Effects.killColor : Effects.maceColor;
      // Smooth scrolling: the tiles glide (clicks use the same drawn place).
      int gridDrawn = GRID_GLIDE.follow(Math.round(gridScroll));
      for (int i = 0; i < tiles.size(); i++) {
         Tile tile = tiles.get(i);
         int tx = gx + (i % cols) * step;
         int ty = gy + (i / cols) * step - gridDrawn;
         if (ty + ts < gy || ty > gy + gh) {
            continue;
         }

         boolean hov = over(mx, my, tx, ty, ts, ts) && my >= gy && my < gy + gh;
         if (hov) {
            name = tile.name;
            this.hoverTile = i;
         }

         roundBox(ctx, tx, ty, ts, ts, tile.selected ? AstraScreen.withAlpha(MenuTheme.accent(), 80) : hov ? 0x26FFFFFF : card());
         if (tile.selected) {
            outlineBox(ctx, tx, ty, ts, ts, AstraScreen.withAlpha(MenuTheme.accent(), 220));
         }

         ctx.enableScissor(tx + 1, Math.max(ty + 1, gy), tx + ts - 1, Math.min(ty + ts - 1, gy + gh));
         if (tile.icon == null || tile.name.equals("None")) {
            dot(ctx, tx + ts / 2.0F, ty + ts / 2.0F, 3.0F, 0.5F, 0x808090);
         } else {
            icon(ctx, this.font, tile.icon, tx + ts / 2.0F, ty + ts / 2.0F + ts * 0.07F, ts * 0.64F, t, rgb);
            if (tile.icon.isEmpty()) {
               String ini = initials(tile.name);
               ctx.drawString(this.font, ini, tx + (ts - this.font.width(ini)) / 2, ty + (ts - 8) / 2, AstraScreen.withAlpha(rgb, 235), false);
            }
         }

         ctx.disableScissor();
         if (hov || over(mx, my, tx, ty, ts, ts)) {
            this.hit(tx, Math.max(ty, gy), ts, Math.min(ts, gy + gh - Math.max(ty, gy)), () -> tile.pick.run());
         }
      }

      ctx.disableScissor();
      this.text(ctx, this.fit(name, gw), gx, gy + gh + 4, MenuTheme.subtext());
      // Right column: colour and test.
      int rx = this.x + gw + 24;
      int rw = this.w - gw - 24;
      int ry = top + 2;
      int cur = kill ? Effects.killColor : Effects.maceColor;
      int sel = -1;
      for (int i = 0; i < Trails.FX_COLOURS.length; i++) {
         if (Trails.paletteRgb(i) == (cur & 0xFFFFFF)) {
            sel = i;
         }
      }

      this.text(ctx, "Color", rx, ry + 2, MenuTheme.text());
      this.text(ctx, sel >= 0 ? Trails.FX_COLOURS[sel] : "Custom", rx, ry + 12, MenuTheme.subtext());
      int sw = 9;
      int sgap = Math.max(3, Math.min(6, (rw - 7 * sw) / 6));
      int sx0 = rx + rw - 7 * sw - 6 * sgap;
      for (int i = 0; i < 7; i++) {
         int sx = sx0 + i * (sw + sgap);
         int sy = ry + 26;
         boolean custom = i == 6;
         int col = custom ? cur : Trails.paletteRgb(i);
         boolean on = custom ? sel < 0 : i == sel;
         if (on || over(mx, my, sx - 3, sy - 3, sw + 6, sw + 6)) {
            roundBox(ctx, sx - 2, sy - 2, sw + 4, sw + 4, on ? 0xFFFFFFFF : 0x60FFFFFF);
            roundBox(ctx, sx - 1, sy - 1, sw + 2, sw + 2, 0xFF101018);
         }

         roundBox(ctx, sx, sy, sw, sw, 0xFF000000 | col);
         int idx = i;
         this.hit(sx - 3, sy - 3, sw + 6, sw + 6, () -> {
            if (idx < 6) {
               if (kill) {
                  Effects.killColor = Trails.paletteRgb(idx);
               } else {
                  Effects.maceColor = Trails.paletteRgb(idx);
               }
            } else {
               this.popup = new ColourPopup(kill ? "Kill colour" : "Mace colour", cur, (int)this.clickX - 60, (int)this.clickY + 12, this.x, this.x + this.w, this.y, this.bottom + 30,
                  c -> {
                     if (kill) {
                        Effects.killColor = c;
                     } else {
                        Effects.maceColor = c;
                     }

                     Effects.save();
                  });
            }
         });
      }

      boolean ready = kill ? Effects.killEffect != Effects.KillEffect.OFF : Effects.maceRing;
      boolean world = net.minecraft.client.Minecraft.getInstance().player != null;
      String label = ready ? "Test in game" : "Pick a style first";
      int bw = this.buttonWidth(label) + 8;
      this.button(ctx, rx + (rw - bw) / 2, ry + 48, bw, 18, label, mx, my, false, ready && world ? (kill ? Trails::tryKill : Trails::tryMace) : null);
   }

   // ----- More tab: every other setting

   private int moreY;
   private int moreTop;

   private void heading(GuiGraphics ctx, String s) {
      this.moreY += 4;
      this.text(ctx, s, this.x, this.moreY + 2, MenuTheme.text());
      ctx.fill(this.x, this.moreY + 12, this.x + this.w, this.moreY + 13, 0x14FFFFFF);
      this.moreY += 17;
   }

   private boolean inView(int y) {
      return y + 18 > this.moreTop && y < this.bottom - 14;
   }

   private void toggleRow(GuiGraphics ctx, int mx, int my, String label, String tip, BooleanSupplier get, Runnable flip) {
      int y = this.moreY;
      this.moreY += 20;
      if (!this.inView(y)) {
         return;
      }

      this.text(ctx, label, this.x, y + 5, MenuTheme.text());
      this.toggle(ctx, this.x + this.w - 26, y + 4, get.getAsBoolean(), flip);
   }

   private void sliderRow(GuiGraphics ctx, int mx, int my, String label, double min, double max, double snap, String fmt, DoubleSupplier get, DoubleConsumer set) {
      int y = this.moreY;
      this.moreY += 20;
      if (!this.inView(y)) {
         return;
      }

      this.text(ctx, label, this.x, y + 5, MenuTheme.text());
      String val = String.format(Locale.ROOT, fmt, get.getAsDouble());
      this.text(ctx, val, this.x + this.w - 8 - this.font.width(val), y + 5, MenuTheme.subtext());
      int sw = Math.max(50, Math.min(110, this.w / 3));
      this.sliderBar(ctx, this.x + this.w - 90 - sw, y + 9, sw, min, max, snap, get.getAsDouble(), set);
   }

   private void choiceRow(GuiGraphics ctx, int mx, int my, String label, String[] names, IntSupplier get, IntConsumer set) {
      int y = this.moreY;
      this.moreY += 20;
      if (!this.inView(y)) {
         return;
      }

      this.text(ctx, label, this.x, y + 5, MenuTheme.text());
      int cur = Math.floorMod(get.getAsInt(), names.length);
      String shown = get.getAsInt() < 0 ? "Custom" : names[cur];
      int bw = 120;
      int bx = this.x + this.w - bw;
      this.button(ctx, bx, y + 1, 16, 16, "<", mx, my, false, () -> set.accept(Math.floorMod(cur - 1, names.length)));
      this.button(ctx, bx + bw - 16, y + 1, 16, 16, ">", mx, my, false, () -> set.accept(Math.floorMod(cur + 1, names.length)));
      this.text(ctx, this.fit(shown, bw - 40), bx + 20 + (bw - 40 - Math.min(this.font.width(shown), bw - 40)) / 2, y + 5, MenuTheme.text());
   }

   private void colourRow(GuiGraphics ctx, int mx, int my, String label, IntSupplier get, IntConsumer set) {
      int y = this.moreY;
      this.moreY += 20;
      if (!this.inView(y)) {
         return;
      }

      this.text(ctx, label, this.x, y + 5, MenuTheme.text());
      int sx = this.x + this.w - 26;
      roundBox(ctx, sx, y + 3, 22, 12, 0x60FFFFFF);
      roundBox(ctx, sx + 1, y + 4, 20, 10, 0xFF000000 | get.getAsInt());
      this.hit(sx, y + 3, 22, 12, () -> this.popup = new ColourPopup(label, get.getAsInt(), (int)this.clickX - 100, (int)this.clickY + 10, this.x, this.x + this.w, this.y, this.bottom + 30, c -> {
         set.accept(c);
         Effects.save();
      }));
   }

   private void moreTab(GuiGraphics ctx, int mx, int my, int top) {
      this.moreTop = top;
      int area = this.bottom - 14 - top;
      // Smooth scrolling: the column glides; drawing and clicks are cut at its edges.
      int moreDrawn = this.beginListPx(ctx, MORE_GLIDE, moreScroll, top, this.bottom - 14);
      this.moreY = top - moreDrawn;
      this.heading(ctx, "Targets");
      this.toggleRow(ctx, mx, my, "Last target only", "", () -> Trails.targetOnly, () -> Trails.targetOnly = !Trails.targetOnly);
      this.heading(ctx, "Colour");
      this.choiceRow(ctx, mx, my, "Preset", Trails.PRESETS, () -> Trails.preset, Trails::applyPreset);
      this.choiceRow(ctx, mx, my, "Colour mode", Trails.COLOUR_MODES, () -> Trails.colourMode, i -> {
         Trails.colourMode = i;
         Trails.preset = -1;
      });
      if (Trails.colourMode <= 1 || Trails.colourMode == 3) {
         this.colourRow(ctx, mx, my, "Start colour", () -> Trails.colour1, c -> Trails.colour1 = c);
      }

      if (Trails.colourMode == 1 || Trails.colourMode == 3) {
         this.colourRow(ctx, mx, my, "End colour", () -> Trails.colour2, c -> Trails.colour2 = c);
      }

      if (Trails.colourMode == 2) {
         this.sliderRow(ctx, mx, my, "Rainbow speed", 0.1, 5.0, 0.1, "%.1fx", () -> Trails.rainbowSpeed, v -> Trails.rainbowSpeed = v);
         this.sliderRow(ctx, mx, my, "Saturation", 0.0, 1.0, 0.05, "%.2f", () -> Trails.rainbowSat, v -> Trails.rainbowSat = v);
         this.sliderRow(ctx, mx, my, "Brightness", 0.2, 1.0, 0.05, "%.2f", () -> Trails.rainbowBright, v -> Trails.rainbowBright = v);
      }

      if (Trails.colourMode == 3) {
         this.sliderRow(ctx, mx, my, "Pulse speed", 0.1, 5.0, 0.1, "%.1fx", () -> Trails.pulseSpeed, v -> Trails.pulseSpeed = v);
      }

      this.sliderRow(ctx, mx, my, "Start alpha", 0, 100, 1, "%.0f%%", () -> Trails.alpha1, v -> Trails.alpha1 = (int)Math.round(v));
      this.sliderRow(ctx, mx, my, "End alpha", 0, 100, 1, "%.0f%%", () -> Trails.alpha2, v -> Trails.alpha2 = (int)Math.round(v));
      this.heading(ctx, "Shape");
      this.choiceRow(ctx, mx, my, "Style", Trails.STRANDS, () -> Trails.strands, i -> Trails.strands = i);
      this.sliderRow(ctx, mx, my, "Length (points)", 10, 200, 1, "%.0f", () -> Trails.length, v -> Trails.length = (int)Math.round(v));
      this.sliderRow(ctx, mx, my, "Width", 0.05, 1.0, 0.05, "%.2f", () -> Trails.width, v -> Trails.width = v);
      this.toggleRow(ctx, mx, my, "Taper", "", () -> Trails.taper, () -> Trails.taper = !Trails.taper);
      this.sliderRow(ctx, mx, my, "Fade speed", 0.2, 3.0, 0.1, "%.1fx", () -> Trails.fade, v -> Trails.fade = v);
      this.sliderRow(ctx, mx, my, "Glow strength", 0.0, 2.0, 0.1, "%.1fx", () -> Trails.glow, v -> Trails.glow = v);
      this.sliderRow(ctx, mx, my, "Y offset", -1.0, 1.0, 0.05, "%+.2f", () -> Trails.yOffset, v -> Trails.yOffset = v);
      this.heading(ctx, "Performance");
      this.sliderRow(ctx, mx, my, "Max distance", 8, 128, 1, "%.0f", () -> Trails.maxDistance, v -> Trails.maxDistance = (int)Math.round(v));
      this.sliderRow(ctx, mx, my, "Min speed (b/s)", 0.0, 10.0, 0.5, "%.1f", () -> Trails.minSpeed, v -> Trails.minSpeed = v);
      this.sliderRow(ctx, mx, my, "Max trails", 1, 50, 1, "%.0f", () -> Trails.maxTrails, v -> Trails.maxTrails = (int)Math.round(v));
      this.heading(ctx, "Kill sound");
      this.choiceRow(ctx, mx, my, "Sound", com.astra.KillSounds.NAMES, () -> Effects.killSound, i -> {
         Effects.killSound = i;
         com.astra.KillSounds.test();
      });
      this.sliderRow(ctx, mx, my, "Volume", 0, 200, 5, "%.0f%%", () -> Effects.killSoundVolume, v -> Effects.killSoundVolume = (int)Math.round(v));
      this.sliderRow(ctx, mx, my, "Pitch", 50, 200, 5, "%.0f%%", () -> Effects.killSoundPitch, v -> Effects.killSoundPitch = (int)Math.round(v));
      this.toggleRow(ctx, mx, my, "Rises with streak", "", () -> Effects.killSoundStreak, () -> Effects.killSoundStreak = !Effects.killSoundStreak);
      this.heading(ctx, "Effects");
      this.sliderRow(ctx, mx, my, "Effect length", 0.5, 2.0, 0.1, "%.1fx", () -> Trails.fxLength, v -> Trails.fxLength = v);
      this.sliderRow(ctx, mx, my, "Mace size", 50, 200, 5, "%.0f%%", () -> Effects.maceSize, v -> Effects.maceSize = (int)Math.round(v));
      this.toggleRow(ctx, mx, my, "Mace boom (heavy smash)", "", () -> Effects.maceBoom, () -> Effects.maceBoom = !Effects.maceBoom);
      this.toggleRow(ctx, mx, my, "Minecraft particles instead", "", () -> Effects.vanillaFx, () -> Effects.vanillaFx = !Effects.vanillaFx);
      this.endList(ctx);
      int contentH = this.moreY + moreDrawn - top;
      moreScroll = Math.max(0, Math.min(moreScroll, Math.max(0, contentH - area)));
   }

   // --- the animated style icons -----------------------------------------------------------------

   static void icon(GuiGraphics c, Font font, String kind, float cx, float cy, float s, float t, int rgb0) {
      int rgb = rgb0 & 0xFFFFFF;
      int light = mix(rgb, 0xFFFFFF, 0.6F);
      switch (kind) {
         case "lightning" -> {
            float a = Math.max(0.0F, 1.0F - t * 1.5F);
            float[] zig = {0.05F, -0.12F, 0.1F, -0.09F, 0.06F, 0.0F};
            for (int i = 0; i < zig.length; i++) {
               float y = cy - s * 0.42F + i * s * 0.14F;
               dot(c, cx + zig[i] * s, y, 2.2F, a, light);
               dot(c, cx + zig[i] * s * 0.5F, y + s * 0.07F, 1.6F, a, light);
            }

            dot(c, cx, cy + s * 0.34F, 4.0F * (1 - t), a, light);
         }
         case "shockwave", "ring" -> {
            ring(c, cx, cy + s * 0.1F, (0.08F + 0.4F * t) * s, 0.45F, 16, 1 - t, rgb);
            dot(c, cx, cy + s * 0.1F, 3.0F * (1 - t), 1 - t, light);
         }
         case "pillar" -> {
            float a = t < 0.7F ? 1.0F : (1 - t) / 0.3F;
            for (int i = 0; i < 8; i++) {
               dot(c, cx, cy + s * 0.4F - i * s * 0.11F, 3.4F, a * (0.5F + 0.5F * i / 8.0F), i > 5 ? light : rgb);
            }
         }
         case "popup" -> {
            float y = cy + s * 0.2F - t * s * 0.4F;
            roundBox(c, Math.round(cx - s * 0.22F), Math.round(y - 2), Math.round(s * 0.44F), 4, AstraScreen.withAlpha(rgb, Math.round(230 * (1 - t * t))));
         }
         case "soul" -> {
            for (int i = 0; i < 3; i++) {
               dot(c, cx + (float)Math.sin(t * 6 + i * 2) * s * 0.12F, cy + s * 0.35F - t * s * 0.7F - i * s * 0.09F, 3.0F - i * 0.6F, 1 - t, i == 0 ? light : rgb);
            }
         }
         case "ufo" -> {
            roundBox(c, Math.round(cx - s * 0.28F), Math.round(cy - s * 0.34F), Math.round(s * 0.56F), 4, AstraScreen.withAlpha(rgb, 230));
            float a = 0.4F + 0.3F * (float)Math.sin(t * 18);
            for (int i = 0; i < 5; i++) {
               dot(c, cx, cy - s * 0.2F + i * s * 0.13F, 2.0F + i * 0.9F, a, light);
            }
         }
         case "blackhole" -> {
            for (int i = 0; i < 12; i++) {
               double ang = i * 0.9 + t * 8;
               float r = s * 0.38F * (1 - i / 13.0F) * (1 - t * 0.4F);
               dot(c, cx + (float)Math.cos(ang) * r, cy + (float)Math.sin(ang) * r, 2.0F, 0.9F, rgb);
            }

            dot(c, cx, cy, 4.0F, 1.0F, 0x000000);
         }
         case "meteor" -> {
            float px = cx - s * 0.38F + Math.min(1.0F, t * 1.4F) * s * 0.5F;
            float py = cy - s * 0.4F + Math.min(1.0F, t * 1.4F) * s * 0.6F;
            for (int i = 0; i < 6; i++) {
               dot(c, px - i * s * 0.06F, py - i * s * 0.08F, 3.0F - i * 0.4F, 1 - i / 6.0F, light);
            }

            if (t > 0.7F) {
               ring(c, cx + s * 0.12F, cy + s * 0.2F, (t - 0.7F) * s * 1.1F, 0.5F, 12, 1 - (t - 0.7F) / 0.3F, light);
            }
         }
         case "grave" -> {
            float h = s * 0.4F * Math.min(1.0F, t * 3);
            roundBox(c, Math.round(cx - s * 0.14F), Math.round(cy + s * 0.3F - h), Math.round(s * 0.28F), Math.max(1, Math.round(h)), AstraScreen.withAlpha(rgb, 210));
         }
         case "snap" -> {
            for (int i = 0; i < 14; i++) {
               float d = t * s * 0.42F * (0.5F + (i % 3) * 0.25F);
               dot(c, cx + (float)Math.cos(i * 0.45) * d, cy - (float)Math.abs(Math.sin(i * 0.45)) * d * 0.8F, 1.8F, 1 - t, i % 2 == 0 ? light : rgb);
            }
         }
         case "rocket" -> {
            float y = cy + s * 0.4F - t * s * 0.8F;
            dot(c, cx, y, 4.0F, 1.0F, light);
            for (int i = 1; i < 5; i++) {
               dot(c, cx, y + i * s * 0.07F, 3.0F - i * 0.5F, 0.9F - i * 0.18F, rgb);
            }
         }
         case "anvil" -> {
            float y = cy - s * 0.4F + Math.min(1.0F, t * 2) * s * 0.62F;
            roundBox(c, Math.round(cx - s * 0.16F), Math.round(y - s * 0.08F), Math.round(s * 0.32F), Math.round(s * 0.16F), AstraScreen.withAlpha(rgb, 230));
            if (t > 0.5F) {
               ring(c, cx, cy + s * 0.3F, (t - 0.5F) * s * 0.7F, 0.4F, 12, 1 - (t - 0.5F) * 2, light);
            }
         }
         case "tornado" -> {
            for (int i = 0; i < 10; i++) {
               float r = s * (0.06F + i * 0.025F);
               dot(c, cx + (float)Math.cos(t * 12 + i) * r, cy + s * 0.38F - i * s * 0.085F, 2.4F, 0.9F, rgb);
            }
         }
         case "freeze" -> {
            float a = 0.6F + 0.4F * (float)Math.sin(t * 12);
            for (int i = 0; i < 6; i++) {
               for (int k = 1; k < 4; k++) {
                  dot(c, cx + (float)Math.cos(i * Math.PI / 3) * k * s * 0.12F, cy + (float)Math.sin(i * Math.PI / 3) * k * s * 0.12F, 2.2F, a, k == 3 ? light : rgb);
               }
            }
         }
         case "crater" -> {
            float g = Math.min(1.0F, t * 2);
            ring(c, cx, cy, g * s * 0.36F, 0.5F, 14, 1 - t * 0.6F, rgb);
            for (int i = 0; i < 8; i++) {
               for (int k = 1; k < 4; k++) {
                  float r = g * k * s * 0.11F;
                  dot(c, cx + (float)Math.cos(i * Math.PI / 4) * r, cy + (float)Math.sin(i * Math.PI / 4) * r * 0.5F, 1.5F, 0.9F - t * 0.5F, light);
               }
            }
         }
         case "anime" -> {
            for (int i = 0; i < 8; i++) {
               for (int k = 0; k < 3; k++) {
                  float r = (0.12F + k * 0.1F + t * 0.3F) * s;
                  dot(c, cx + (float)Math.cos(i * Math.PI / 4) * r, cy + (float)Math.sin(i * Math.PI / 4) * r, 2.0F - k * 0.4F, 1 - t, light);
               }
            }
         }
         case "shatter" -> {
            for (int i = 0; i < 8; i++) {
               float d = t * s * 0.4F;
               float px = cx + (float)Math.cos(i * 0.8) * d;
               float py = cy + (float)Math.sin(i * 0.8) * d + t * t * s * 0.25F;
               dot(c, px, py, 3.0F, 1 - t, i % 2 == 0 ? light : rgb);
            }
         }
         case "gravity" -> {
            ring(c, cx, cy, (0.4F - 0.3F * t) * s, 0.6F, 14, 1 - t * 0.5F, rgb);
            ring(c, cx, cy, (0.15F + 0.25F * t) * s, 0.6F, 10, 1 - t, light);
         }
         case "moon" -> {
            // Moonfall: a crescent drops, then lies down as a flat ring.
            float o = Math.max(0.0F, Math.min(1.0F, (t - 0.35F) / 0.35F));
            float drop = Math.min(1.0F, t / 0.25F);
            float r = s * 0.34F;
            float yc = cy - s * 0.25F * (1 - drop);
            for (int i = 0; i < 16; i++) {
               double q = -Math.PI / 2 - 0.38 * (1 - o) + (i / 15.0 - 0.5) * (Math.PI * (1.22 + 0.78 * o));
               dot(c, cx + (float)Math.cos(q) * r, yc - (float)Math.sin(q) * r * (1 - o * 0.7F), 2.4F, 1 - Math.max(0.0F, t - 0.75F) * 4, i % 3 == 0 ? rgb : light);
            }
         }
         case "glasscut" -> {
            // Obsidian Cut: a dark figure, a gold line runs through, the halves part.
            float p = Math.max(0.0F, t - 0.5F) * s * 0.3F;
            int dark = 0x2A3246;
            roundBox(c, Math.round(cx - s * 0.12F - p), Math.round(cy - s * 0.38F - p), Math.round(s * 0.24F), Math.round(s * 0.36F), AstraScreen.withAlpha(dark, 230));
            roundBox(c, Math.round(cx - s * 0.12F + p), Math.round(cy + p * 0.5F), Math.round(s * 0.24F), Math.round(s * 0.38F), AstraScreen.withAlpha(dark, 230));
            float run = Math.min(1.0F, t * 2.2F);
            for (int i = 0; i < 8 * run; i++) {
               dot(c, cx + s * 0.2F - i * s * 0.055F, cy - s * 0.1F + i * s * 0.03F, 1.6F, 1.0F, 0xF3C873);
            }
         }
         case "damage" -> {
            String n = "37";
            c.drawString(font, n, Math.round(cx - font.width(n) / 2.0F), Math.round(cy + s * 0.2F - t * s * 0.4F - 4), AstraScreen.withAlpha(light, Math.round(255 * (1 - t * t))), false);
         }
         default -> {
            // No drawn icon: the initials of the name, gently pulsing.
            dot(c, cx, cy, s * 0.9F, 0.06F, rgb);
         }
      }
   }
}
