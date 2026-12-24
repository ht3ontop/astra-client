package com.astra.gui;

import com.astra.MenuTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * All options of a long choice (kill animation, mace animation, sounds, styles ...) at once, as a grid of
 * tiles like the Trails module: each tile has an animated preview icon (or the name's initials) and its
 * name under it. Click one to pick it. Options starting with "✦" (the drawn 3D effects) get their own
 * section below the rest.
 */
public class ChoiceListScreen extends Screen {
   private static final int TW = 76;
   private static final int TH = 64;
   private static final int GAP = 6;
   private static final int TOP = 34;

   private final Screen parent;
   private final String[] options;
   private final int current;
   private final IntConsumer onPick;
   private final List<int[]> tiles = new ArrayList<>();
   private int sectionY = -1;
   private int contentH;
   private double scroll;

   public ChoiceListScreen(Screen parent, String title, String[] options, int current, IntConsumer onPick) {
      super(Component.literal(title));
      this.parent = parent;
      this.options = options;
      this.current = current;
      this.onPick = onPick;
   }

   private int cols() {
      return Math.max(2, Math.min(6, (this.width - 30 + GAP) / (TW + GAP)));
   }

   private int left() {
      int cols = this.cols();
      return (this.width - (cols * (TW + GAP) - GAP)) / 2;
   }

   private int viewBottom() {
      return this.height - 30;
   }

   @Override
   protected void init() {
      this.tiles.clear();
      this.sectionY = -1;
      int cols = this.cols();
      int left = this.left();
      int y = 0;
      int col = 0;
      boolean fancy = false;
      for (int i = 0; i < this.options.length; i++) {
         if (!fancy && this.options[i].startsWith("✦")) {
            fancy = true;
            if (col != 0) {
               y += TH + GAP;
               col = 0;
            }

            this.sectionY = y;
            y += 14;
         }

         this.tiles.add(new int[]{i, left + col * (TW + GAP), y});
         if (++col == cols) {
            col = 0;
            y += TH + GAP;
         }
      }

      this.contentH = y + (col != 0 ? TH : -GAP);
      this.clampScroll();
   }

   private void clampScroll() {
      int view = this.viewBottom() - TOP;
      this.scroll = Math.max(0.0, Math.min(this.scroll, Math.max(0, this.contentH - view)));
   }

   /** The drawn icon of TrailsPanel that fits an option's name, or "" (then its initials are shown). */
   static String iconFor(String name) {
      String n = name.toLowerCase(Locale.ROOT);
      String[][] map = {
         {"black hole", "blackhole"}, {"blackhole", "blackhole"}, {"vortex", "blackhole"}, {"lightning", "lightning"}, {"thunder", "lightning"},
         {"storm", "lightning"}, {"bolt", "lightning"}, {"frost", "freeze"}, {"freeze", "freeze"}, {"ice", "freeze"}, {"shockwave", "shockwave"},
         {"ring", "ring"}, {"wave", "shockwave"}, {"pillar", "pillar"}, {"beam", "pillar"}, {"popup", "popup"}, {"soul", "soul"}, {"ghost", "soul"},
         {"ufo", "ufo"}, {"drone", "ufo"}, {"meteor", "meteor"}, {"comet", "meteor"}, {"grave", "grave"}, {"tomb", "grave"}, {"reaper", "grave"},
         {"snap", "snap"}, {"rocket", "rocket"}, {"firework", "rocket"}, {"anvil", "anvil"}, {"tornado", "tornado"}, {"crater", "crater"},
         {"anime", "anime"}, {"impact", "anime"}, {"shatter", "shatter"}, {"glass", "shatter"}, {"gravity", "gravity"}, {"damage", "damage"},
         {"number", "damage"}, {"sword", "pillar"}, {"blade", "pillar"}, {"katana", "anime"}, {"slash", "anime"}, {"dragon", "blackhole"},
         {"explo", "shockwave"}, {"boom", "shockwave"}, {"slam", "crater"}
      };
      for (String[] m : map) {
         if (n.contains(m[0])) {
            return m[1];
         }
      }

      return "";
   }

   private static boolean isNone(String name) {
      String n = name.toLowerCase(Locale.ROOT).trim();
      return n.equals("none") || n.equals("off") || n.equals("vanilla") || n.equals("default");
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      this.shownScroll = this.scroll;
      ctx.fill(0, 0, this.width, this.height, 0xB00B0D14);
      ctx.drawCenteredString(this.font, this.title, this.width / 2, 12, MenuTheme.text());
      String hint = "Click one to pick it";
      ctx.drawCenteredString(this.font, hint, this.width / 2, 22, MenuTheme.subtext());
      int accent = MenuTheme.accent();
      int bottom = this.viewBottom();
      int off = TOP - (int)Math.round(this.scroll);
      float t = (System.currentTimeMillis() % 2400L) / 2400.0F;
      ctx.enableScissor(0, TOP - 2, this.width, bottom);
      if (this.sectionY >= 0) {
         ctx.drawCenteredString(this.font, "✦ 3D effects", this.width / 2, off + this.sectionY + 2, 0xFFE0B3FF);
      }

      String hovered = null;
      for (int[] tile : this.tiles) {
         int i = tile[0];
         int x = tile[1];
         int y = off + tile[2];
         if (y + TH < TOP - 2 || y > bottom) {
            continue;
         }

         String name = this.options[i].replace("✦", "").trim();
         boolean sel = i == this.current;
         boolean hov = mx >= x && mx < x + TW && my >= y && my < y + TH && my >= TOP && my < bottom;
         if (hov) {
            hovered = name;
         }

         com.astra.MenuTheme.shadow(ctx, x, y, TW, TH, 7, 5, hov ? 80 : 50);
         AstraScreen.round(ctx, x, y, TW, TH, sel ? 0xFF2A1F33 : hov ? 0xFF1C2230 : 0xFF151A24);
         // the same little stage as the style cards: a soft light behind the preview
         com.astra.compat.Gui.texture(ctx, com.astra.Baked.glow(22), x + TW / 2 - 22, y + 1, 44, 44, 44, 44, sel ? AstraScreen.withAlpha(accent, 90) : 0x40306AA8);
         AstraScreen.outline(ctx, x, y, TW, TH, sel ? AstraScreen.withAlpha(accent, 230) : hov ? AstraScreen.withAlpha(accent, 120) : MenuTheme.edgeHover());
         float cx = x + TW / 2.0F;
         float cy = y + 23.0F;
         float size = 30.0F;
         // Each tile runs a little out of step, so the grid does not pulse all at once.
         float ti = (t + i * 0.137F) % 1.0F;
         int rgb = accent & 0xFFFFFF;
         if (isNone(name)) {
            TrailsPanel.dot(ctx, cx, cy, 3.0F, 0.5F, 0x808090);
         } else {
            String icon = iconFor(name);
            if (!icon.isEmpty()) {
               TrailsPanel.icon(ctx, this.font, icon, cx, cy, size, ti, rgb);
            } else {
               TrailsPanel.dot(ctx, cx, cy, size * 0.42F, 0.10F + 0.06F * (float)Math.sin(ti * Math.PI * 2), rgb);
               String ini = TrailsPanel.initials(name);
               ctx.drawString(this.font, ini, Math.round(cx - this.font.width(ini) / 2.0F), Math.round(cy - 4), AstraScreen.withAlpha(rgb, 240), false);
            }
         }

         String shown = this.font.plainSubstrByWidth(name, TW - 6);
         ctx.drawString(this.font, shown, x + (TW - this.font.width(shown)) / 2, y + TH - 18, sel ? -1 : MenuTheme.text(), false);
         if (sel) {
            String w = "✔ picked";
            ctx.drawString(this.font, w, x + (TW - this.font.width(w)) / 2, y + TH - 9, 0xFF6BE38A, false);
         }
      }

      ctx.disableScissor();
      // Long names are cut on the tile: the full name under the grid.
      if (hovered != null) {
         ctx.drawCenteredString(this.font, hovered, this.width / 2, bottom + 3, MenuTheme.subtext());
      }

      int bw = 90;
      int bx = this.width / 2 - bw / 2;
      int by = this.height - 18;
      boolean bh = mx >= bx && mx < bx + bw && my >= by && my < by + 14;
      AstraScreen.round(ctx, bx, by, bw, 14, bh ? MenuTheme.cardHover() : MenuTheme.card());
      AstraScreen.outline(ctx, bx, by, bw, 14, bh ? AstraScreen.withAlpha(accent, 160) : MenuTheme.edgeHover());
      ctx.drawCenteredString(this.font, "Back", this.width / 2, by + 3, -1);
   }

   private double shownScroll;
   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: one window, rounded tiles with the same animated icons, a glide when scrolling. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float open = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 280.0F);
      this.shownScroll = com.astra.gui.lab.Lab.anim("choices:scroll", (float)this.scroll, 16.0F);
      int cols = this.cols();
      float gridW = cols * (TW + GAP) - GAP;
      float wx = this.left() - 12.0F;
      float ww = gridW + 24.0F;
      int bottom = this.viewBottom();
      int off = TOP - (int)Math.round(this.shownScroll);
      int accent = 0xFF000000 | com.astra.MenuTheme.accent();
      float t = (System.currentTimeMillis() % 2400L) / 2400.0F;
      com.astra.gui.lab.Lab.begin(ctx);
      LabUi.backdrop(this.width, this.height, open);
      com.astra.gui.lab.Lab.alpha(open);
      LabUi.window(wx, 4.0F, ww, this.height - 8.0F);
      LabUi.centered(com.astra.gui.lab.Lab.BOLD, 10.0F, this.title.getString(), this.width / 2.0F, 15.0F, d.text);
      LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, "Click one to pick it", this.width / 2.0F, 26.0F, d.muted);
      com.astra.gui.lab.Lab.clip(0.0F, TOP - 2, this.width, bottom - TOP + 2);
      if (this.sectionY >= 0) {
         float sy = off + this.sectionY + 5.0F;
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.CUBE, this.width / 2.0F - 30.0F, sy, 8.0F, d.iconStroke, 0xFFE0B3FF);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, "3D effects", this.width / 2.0F - 22.0F, sy, 0xFFE0B3FF);
      }

      String hovered = null;
      for (int[] tile : this.tiles) {
         int i = tile[0];
         int x = tile[1];
         int y = off + tile[2];
         if (y + TH < TOP - 2 || y > bottom) {
            continue;
         }

         boolean sel = i == this.current;
         boolean hov = mx >= x && mx < x + TW && my >= y && my < y + TH && my >= TOP && my < bottom;
         if (hov) {
            hovered = this.options[i].replace("\u2726", "").trim();
         }

         float hv = LabUi.hover("choice" + i, hov);
         float r = Math.min(d.cardRadius * 0.5F, 12.0F);
         float lift = hv * 1.5F;
         com.astra.gui.lab.Lab.shadow(x, y - lift + (d.seeThrough ? 0.0F : 1.5F), TW, TH, r, 6.0F + hv * 4.0F, d.softShadow, d.seeThrough);
         com.astra.gui.lab.Lab.rect(x, y - lift, TW, TH, r, sel ? d.selected : com.astra.gui.lab.Lab.mix(d.card, d.cardHover, hv), sel ? d.selectedLow : com.astra.gui.lab.Lab.mix(d.cardLow, d.cardHover, hv));
         com.astra.gui.lab.Lab.border(x, y - lift, TW, TH, r, sel ? 1.5F : 1.0F, sel ? d.accent : com.astra.gui.lab.Lab.mix(d.cardLine, d.muted, hv * 0.4F), sel ? com.astra.gui.lab.Lab.fade(d.accent, 0.5F) : d.cardLineLow);
      }

      com.astra.gui.lab.Lab.unclip();
      com.astra.gui.lab.Lab.end();
      // the animated icons (shared with the Trails page)
      ctx.enableScissor(0, TOP - 2, this.width, bottom);
      for (int[] tile : this.tiles) {
         int i = tile[0];
         int x = tile[1];
         int y = off + tile[2];
         if (y + TH < TOP - 2 || y > bottom) {
            continue;
         }

         String name = this.options[i].replace("\u2726", "").trim();
         float lift = com.astra.gui.lab.Lab.anim("labui:h:choice" + i, 0.0F, 0.0F) * 1.5F;
         float cx = x + TW / 2.0F;
         float cy = y + 23.0F - lift;
         float ti = (t + i * 0.137F) % 1.0F;
         int rgb = accent & 0xFFFFFF;
         if (isNone(name)) {
            TrailsPanel.dot(ctx, cx, cy, 3.0F, 0.5F, 0x808090);
         } else {
            String icon = iconFor(name);
            if (!icon.isEmpty()) {
               TrailsPanel.icon(ctx, this.font, icon, cx, cy, 30.0F, ti, rgb);
            } else {
               TrailsPanel.dot(ctx, cx, cy, 30.0F * 0.42F, 0.10F + 0.06F * (float)Math.sin(ti * Math.PI * 2), rgb);
               String ini = TrailsPanel.initials(name);
               ctx.drawString(this.font, ini, Math.round(cx - this.font.width(ini) / 2.0F), Math.round(cy - 4), AstraScreen.withAlpha(rgb, 240), false);
            }
         }
      }

      ctx.disableScissor();
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.clip(0.0F, TOP - 2, this.width, bottom - TOP + 2);
      for (int[] tile : this.tiles) {
         int i = tile[0];
         int x = tile[1];
         int y = off + tile[2];
         if (y + TH < TOP - 2 || y > bottom) {
            continue;
         }

         String name = this.options[i].replace("\u2726", "").trim();
         boolean sel = i == this.current;
         float lift = com.astra.gui.lab.Lab.anim("labui:h:choice" + i, 0.0F, 0.0F) * 1.5F;
         String shown = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, name, TW - 8.0F);
         LabUi.centered(sel ? com.astra.gui.lab.Lab.SEMIBOLD : com.astra.gui.lab.Lab.MEDIUM, 7.0F, shown, x + TW / 2.0F, y + TH - 15.0F - lift, sel ? d.selectedText : d.text);
         if (sel) {
            float pw = 38.0F;
            float px = x + (TW - pw) / 2.0F;
            float py = y + TH - 10.0F - lift;
            com.astra.gui.lab.Lab.rect(px, py, pw, 8.0F, 4.0F, 0x306BE38A);
            com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.CHECK, px + 7.0F, py + 4.0F, 5.5F, d.iconStroke + 0.3F, 0xFF6BE38A);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 5.5F, "Picked", px + 12.0F, py + 4.0F, 0xFF6BE38A);
         }
      }

      com.astra.gui.lab.Lab.unclip();
      float view = bottom - TOP;
      LabUi.scrollbar(wx + ww - 7.0F, TOP + 2.0F, view - 4.0F, (float)this.shownScroll, Math.max(0.0F, this.contentH - view), view);
      if (hovered != null) {
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, hovered, this.width / 2.0F, bottom + 5.0F, d.muted);
      }

      LabUi.button("choices-back", "Back", com.astra.gui.lab.Icon.BACK, this.width / 2.0F - 45.0F, this.height - 19.0F, 90.0F, 15.0F, mx, my, false);
      com.astra.gui.lab.Lab.end();
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }

      double mx = click.x();
      double my = click.y();
      int bx = this.width / 2 - 45;
      int by = this.height - 18;
      if (mx >= bx && mx < bx + 90 && my >= by && my < by + 14) {
         this.onClose();
         return true;
      }

      if (my >= TOP && my < this.viewBottom()) {
         int off = TOP - (int)Math.round(this.shownScroll);
         for (int[] tile : this.tiles) {
            int x = tile[1];
            int y = off + tile[2];
            if (mx >= x && mx < x + TW && my >= y && my < y + TH) {
               this.onPick.accept(tile[0]);
               this.onClose();
               return true;
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scroll -= v * 24.0;
      this.clampScroll();
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
