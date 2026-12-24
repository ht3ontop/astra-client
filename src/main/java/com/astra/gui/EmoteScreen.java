package com.astra.gui;

import com.astra.Emotes;
import com.astra.MenuTheme;
import com.astra.compat.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Key B: the emote ring. Hold B, point at an emote card and let go (or click it). Everyone with astra
 * sees it. Which emotes sit on the wheel is set in Astra → Wardrobe → Emotes.
 */
public final class EmoteScreen extends Screen {
   private final int key;
   private boolean keyWasDown = true;
   private int hovered = -1;

   /** key = the GLFW key that opened the wheel (letting it go picks the emote under the mouse). */
   public EmoteScreen(int key) {
      super(Component.literal("Emotes"));
      this.key = key;
   }

   private long opened = -1L;
   private long hoverSince;
   private int lastHover = -1;
   private int startX = Integer.MIN_VALUE;
   private int startY;
   private boolean moved;

   private float unit() {
      // The ring (166) plus half a card (52) has to fit above the hint line at the bottom.
      return Math.min(Math.min(1.15F, Math.min(this.width, this.height) / 452.0F), (this.height / 2.0F - 16.0F) / 218.0F);
   }

   private float[] center(int i, float out) {
      double a = Math.PI * 2 * i / Emotes.SLOTS - Math.PI / 2;
      float r = 166.0F * this.unit() * out;
      return new float[]{this.width / 2.0F + (float)Math.cos(a) * r, this.height / 2.0F + (float)Math.sin(a) * r};
   }

   /** Small text, scaled. */
   private void small(GuiGraphics ctx, String text, float x, float y, int color, float scale) {
      Gui.push(ctx);
      Gui.translate(ctx, x, y);
      Gui.scale(ctx, scale, scale);
      ctx.drawString(this.font, text, 0, 0, color, true);
      Gui.pop(ctx);
   }

   private String fit(String text, int maxW) {
      if (this.font.width(text) <= maxW) {
         return text;
      }

      while (text.length() > 1 && this.font.width(text + "…") > maxW) {
         text = text.substring(0, text.length() - 1);
      }

      return text + "…";
   }

   /**
    * The emote ring: eight cards around the middle, each with your figure in the emote, the card under the
    * mouse plays its emote. The middle shows the name and the page.
    */
   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      long now = net.minecraft.util.Util.getMillis();
      if (this.opened < 0L) {
         this.opened = now;
      }

      float in = Math.min(1.0F, (now - this.opened) / 140.0F);
      in = 1.0F - (1.0F - in) * (1.0F - in);
      ctx.fill(0, 0, this.width, this.height, (int)(0x57 * in) << 24);
      if (this.startX == Integer.MIN_VALUE) {
         this.startX = mx;
         this.startY = my;
      }

      if (Math.abs(mx - this.startX) + Math.abs(my - this.startY) > 3) {
         this.moved = true;
      }

      float u = this.unit();
      int cx = this.width / 2;
      int cy = this.height / 2;
      page = Math.max(0, Math.min(page, Emotes.usedPages() - 1));
      Emotes.Emote[] wheel = Emotes.wheel(page);
      double dx = mx - cx;
      double dy = my - cy;
      this.hovered = -1;
      if ((this.moved || this.key <= 0) && dx * dx + dy * dy > 46.0F * 46.0F * u * u) {
         int i = Math.floorMod((int)Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI * 2 / Emotes.SLOTS)), Emotes.SLOTS);
         if (wheel[i] != null) {
            this.hovered = i;
         }
      }

      if (this.hovered != this.lastHover) {
         this.lastHover = this.hovered;
         this.hoverSince = now;
      }

      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, wheel, in, now, u, cx, cy);
         boolean down = this.key > 0 && com.astra.compat.Keys.down(this.key);
         if (this.keyWasDown && !down && this.key > 0) {
            this.pick();
         }

         this.keyWasDown = down;
         return;
      }

      int accent = MenuTheme.accent();
      float w = 86.0F * u;
      float h = 104.0F * u;
      int nameH = Math.round(17.0F * u);
      for (int i = 0; i < Emotes.SLOTS; i++) {
         float[] c = this.center(i, 0.9F + 0.1F * in);
         boolean on = i == this.hovered;
         float grow = on ? 1.07F : 1.0F;
         int x1 = Math.round(c[0] - w * grow / 2.0F);
         int y1 = Math.round(c[1] - h * grow / 2.0F);
         int x2 = Math.round(c[0] + w * grow / 2.0F);
         int y2 = Math.round(c[1] + h * grow / 2.0F);
         int cw = x2 - x1;
         int ch = y2 - y1;
         int r = Math.max(3, Math.round(6.0F * u));
         if (wheel[i] == null) {
            MenuTheme.roundR(ctx, x1, y1, cw, ch, r, (int)(0x4D * in) << 24 | 0x22232B);
            continue;
         }

         MenuTheme.roundR(ctx, x1, y1, cw, ch, r, (int)((on ? 0xF7 : 0xDB) * in) << 24 | (on ? 0x2B2D37 : 0x22232B));
         MenuTheme.outlineR(ctx, x1, y1, cw, ch, r, on ? (int)(0xFF * in) << 24 | accent & 0xFFFFFF : (int)(0x50 * in) << 24 | 0xFFFFFF);
         if (in > 0.6F) {
            float playing = on ? (now - this.hoverSince) / 1000.0F : -1.0F;
            EmoteThumbs.draw(ctx, wheel[i], x1 + 2, y1 + 2, cw - 4, ch - nameH - 2, playing);
         }

         float sc = Math.min(1.0F, 0.92F * u);
         String name = this.fit(wheel[i].name(), Math.round((cw - 8) / sc));
         this.small(ctx, name, c[0] - this.font.width(name) * sc / 2.0F, y2 - nameH + (nameH - 8.0F * sc) / 2.0F - 1.0F, on ? 0xFFFFFFFF : 0xFFF1F1F6, sc);
      }

      // The middle: the emote's name (or "Emotes") and the page.
      String title = this.hovered >= 0 ? wheel[this.hovered].name() : "Emotes";
      float ts = Math.min(1.5F, 116.0F * u / Math.max(1, this.font.width(title)));
      int pages = Emotes.usedPages();
      int half = Math.round(Math.max(this.font.width(title) * ts / 2.0F, 26.0F) + 9.0F);
      int top = Math.round(cy - 5.0F * ts - 10.0F);
      int low = pages > 1 ? cy + 25 : Math.round(cy + 4.0F * ts + 4.0F);
      MenuTheme.roundR(ctx, cx - half, top, 2 * half, low - top, 5, (int)(0xF0 * in) << 24 | 0x0E0E12);
      MenuTheme.outlineR(ctx, cx - half, top, 2 * half, low - top, 5, (int)(0x50 * in) << 24 | 0xFFFFFF);
      this.small(ctx, title, cx - this.font.width(title) * ts / 2.0F, cy - 5.0F * ts - 3.0F, 0xFFF1F1F6, ts);
      if (pages > 1) {
         String num = (page + 1) + " / " + pages;
         ctx.drawString(this.font, num, cx - this.font.width(num) / 2, cy + 11, 0xFFF1F1F6, true);
      }

      String edit = pages > 1 ? "Scroll or ← → for more pages · change them in Astra → Wardrobe → Emotes" : "Change them in Astra → Wardrobe → Emotes";
      this.small(ctx, edit, cx - this.font.width(edit) * 0.75F / 2.0F, this.height - 14, 0xFF9AA0B5, 0.75F);
      // Holding B: letting it go picks what's under the mouse.
      boolean down = this.key > 0 && com.astra.compat.Keys.down(this.key);
      if (this.keyWasDown && !down && this.key > 0) {
         this.pick();
      }

      this.keyWasDown = down;
   }

   /** Glass / Graphite: rounded cards that grow smoothly under the mouse, a round middle with the name and page. */
   private void renderLab(GuiGraphics ctx, Emotes.Emote[] wheel, float in, long now, float u, int cx, int cy) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float w = 86.0F * u;
      float h = 104.0F * u;
      float nameH = 17.0F * u;
      float[][] rects = new float[Emotes.SLOTS][];
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.rect(0.0F, 0.0F, this.width, this.height, 0.0F, com.astra.gui.lab.Lab.fade(0x57000000, in));
      com.astra.gui.lab.Lab.alpha(in);
      for (int i = 0; i < Emotes.SLOTS; i++) {
         float[] c = this.center(i, 0.9F + 0.1F * in);
         boolean on = i == this.hovered;
         float hv = com.astra.gui.lab.Lab.anim("emotewheel:" + i, on ? 1.0F : 0.0F, 16.0F);
         float grow = 1.0F + 0.07F * hv;
         float cw = w * grow;
         float ch = h * grow;
         float x1 = c[0] - cw / 2.0F;
         float y1 = c[1] - ch / 2.0F;
         rects[i] = new float[]{x1, y1, cw, ch, hv};
         float r = Math.min(d.cardRadius * 0.5F, cw / 4.0F);
         if (wheel[i] == null) {
            com.astra.gui.lab.Lab.rect(x1, y1, cw, ch, r, com.astra.gui.lab.Lab.fade(d.card, 0.45F));
            com.astra.gui.lab.Lab.border(x1, y1, cw, ch, r, 1.0F, com.astra.gui.lab.Lab.fade(d.cardLine, 0.4F), com.astra.gui.lab.Lab.fade(d.cardLineLow, 0.4F));
            continue;
         }

         com.astra.gui.lab.Lab.shadow(x1, y1 + 2.0F, cw, ch, r, 10.0F, hv > 0.01F ? com.astra.gui.lab.Lab.mix(d.shadow, com.astra.gui.lab.Lab.fade(d.accent, 0.45F), hv) : d.shadow, false);
         com.astra.gui.lab.Lab.rect(x1, y1, cw, ch, r, d.seeThrough ? com.astra.gui.lab.Lab.mix(0xB00C1220, 0xC8182233, hv) : com.astra.gui.lab.Lab.mix(d.panel, d.cardHover, hv), d.seeThrough ? 0xC0080C18 : d.panelLow);
         com.astra.gui.lab.Lab.border(x1, y1, cw, ch, r, 1.0F + hv * 0.5F, com.astra.gui.lab.Lab.mix(d.windowLine, d.accent, hv), com.astra.gui.lab.Lab.mix(d.windowLineLow, d.accent, hv * 0.5F));
      }

      com.astra.gui.lab.Lab.end();
      if (in > 0.6F) {
         for (int i = 0; i < Emotes.SLOTS; i++) {
            if (wheel[i] == null) {
               continue;
            }

            float[] r = rects[i];
            float playing = i == this.hovered ? (now - this.hoverSince) / 1000.0F : -1.0F;
            EmoteThumbs.draw(ctx, wheel[i], Math.round(r[0]) + 3, Math.round(r[1]) + 3, Math.round(r[2]) - 6, Math.round(r[3] - nameH) - 3, playing);
         }
      }

      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(in);
      float ts = Math.max(6.0F, Math.min(8.0F, 8.0F * u));
      for (int i = 0; i < Emotes.SLOTS; i++) {
         if (wheel[i] == null) {
            continue;
         }

         float[] r = rects[i];
         String name = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, ts, wheel[i].name(), r[2] - 10.0F);
         LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, ts, name, r[0] + r[2] / 2.0F, r[1] + r[3] - nameH / 2.0F - 1.0F, com.astra.gui.lab.Lab.mix(d.muted, d.text, 0.5F + 0.5F * r[4]));
      }

      // the middle: a round disc with the emote's name (or "Emotes") and the page
      String title = this.hovered >= 0 ? wheel[this.hovered].name() : "Emotes";
      int pages = Emotes.usedPages();
      float disc = 62.0F * Math.max(0.8F, u);
      float big = Math.min(11.0F, 11.0F * Math.max(0.8F, u));
      com.astra.gui.lab.Lab.shadow(cx - disc / 2.0F, cy - disc / 2.0F + 2.0F, disc, disc, disc / 2.0F, 14.0F, d.shadow, false);
      com.astra.gui.lab.Lab.rect(cx - disc / 2.0F, cy - disc / 2.0F, disc, disc, disc / 2.0F, d.seeThrough ? 0xD00C1220 : d.window, d.seeThrough ? 0xE0080C18 : d.windowLow);
      com.astra.gui.lab.Lab.border(cx - disc / 2.0F, cy - disc / 2.0F, disc, disc, disc / 2.0F, 1.0F, d.windowLine, d.windowLineLow);
      String shown = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.BOLD, big, title, Math.max(disc - 8.0F, 90.0F * u));
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, big, shown);
      if (tw > disc - 8.0F) {
         // a long name gets its own pill over the disc
         com.astra.gui.lab.Lab.rect(cx - tw / 2.0F - 8.0F, cy - 9.0F - (pages > 1 ? 4.0F : 0.0F), tw + 16.0F, 18.0F, 9.0F, d.seeThrough ? 0xE00C1220 : d.window);
      }

      LabUi.centered(com.astra.gui.lab.Lab.BOLD, big, shown, cx, cy - (pages > 1 ? 4.0F : 0.0F), d.text);
      if (pages > 1) {
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, (page + 1) + " / " + pages, cx, cy + 10.0F, d.muted);
      }

      String edit = pages > 1 ? "Scroll or arrow keys for more pages  -  change them in Astra > Wardrobe > Emotes" : "Change them in Astra > Wardrobe > Emotes";
      float ew = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 6.5F, edit) + 16.0F;
      com.astra.gui.lab.Lab.rect(cx - ew / 2.0F, this.height - 19.0F, ew, 13.0F, 6.5F, d.seeThrough ? 0x900C1220 : com.astra.gui.lab.Lab.fade(d.window, 0.9F));
      LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.5F, edit, cx, this.height - 12.5F, d.muted);
      com.astra.gui.lab.Lab.end();
   }

   /** The page the wheel shows (kept for the next time it opens). */
   private static int page;

   private void flip(int by) {
      int pages = Emotes.usedPages();
      page = Math.floorMod(page + by, pages);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      if (v != 0.0) {
         this.flip(v < 0.0 ? 1 : -1);
         return true;
      }

      return super.mouseScrolled(mx, my, h, v);
   }

   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
      if (input.key() == com.astra.compat.Keys.of(262) || input.key() == com.astra.compat.Keys.of(68)) {
         this.flip(1);
         return true;
      } else if (input.key() == com.astra.compat.Keys.of(263) || input.key() == com.astra.compat.Keys.of(65)) {
         this.flip(-1);
         return true;
      }

      return super.keyPressed(input);
   }

   private void pick() {
      Emotes.Emote[] wheel = Emotes.wheel(page);
      Emotes.Emote e = this.hovered >= 0 ? wheel[this.hovered] : null;
      this.onClose();
      if (e != null) {
         Emotes.play(e);
      }
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (this.hovered >= 0 && Emotes.wheel(page)[this.hovered] != null) {
         this.pick();
         return true;
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   protected void renderBlurredBackground(GuiGraphics ctx) {
      // no blur: the game stays visible behind the wheel
   }
}
