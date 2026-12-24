package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.styles.StyleCloud;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Style Cloud: item, block and sky styles by category, with a preview; one click turns one on. */
final class StyleCloudPanel extends PanelBase {
   private int scroll;
   private int category;
   private static final int ROW = 44;

   StyleCloudPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      StyleCloud.refresh(false);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      List<String> cats = StyleCloud.categories();
      List<StyleCloud.Style> all = StyleCloud.styles();
      if (all == null) {
         this.text(ctx, StyleCloud.error() != null ? StyleCloud.error() : "Loading the styles…", this.x, this.y + 4, MenuTheme.subtext());
         if (StyleCloud.error() != null) {
            this.button(ctx, this.x, this.y + 20, 70, 16, "Try again", mx, my, true, () -> StyleCloud.refresh(true));
         }

         return;
      }

      if (this.category >= cats.size()) {
         this.category = 0;
      }

      String cat = cats.isEmpty() ? "" : cats.get(this.category);
      this.button(ctx, this.x, this.y, 22, 16, "<", mx, my, false, () -> this.step(-1, cats.size()));
      this.button(ctx, this.x + this.w - 22, this.y, 22, 16, ">", mx, my, false, () -> this.step(1, cats.size()));
      String title = Character.toUpperCase(cat.charAt(0)) + cat.substring(1) + "  (" + (this.category + 1) + "/" + cats.size() + ")";
      ctx.drawCenteredString(this.font, title, this.x + this.w / 2, this.y + 4, MenuTheme.text());
      if (StyleCloud.error() != null) {
         this.text(ctx, StyleCloud.error(), this.x, this.y + 20, 0xFFFF8080);
      }

      List<StyleCloud.Style> list = new ArrayList<>();
      for (StyleCloud.Style s : all) {
         if (s.category().equals(cat)) {
            list.add(s);
         }
      }

      int top = this.y + 34;
      int visible = Math.max(1, (this.bottom - top) / ROW);
      this.scroll = Math.max(0, Math.min(this.scroll, list.size() - visible));
      for (int i = this.scroll; i < list.size() && i < this.scroll + visible; i++) {
         StyleCloud.Style s = list.get(i);
         int ry = top + ROW * (i - this.scroll);
         boolean on = StyleCloud.on(s);
         boolean hover = over(mx, my, this.x, ry, this.w, ROW - 4);
         AstraScreen.round(ctx, this.x, ry, this.w, ROW - 4, on ? AstraScreen.withAlpha(MenuTheme.accent(), 100) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         Identifier pic = StyleCloud.preview(s);
         if (pic != null) {
            com.astra.compat.Gui.texture(ctx, pic, this.x + 2, ry + 2, ROW - 8, ROW - 8, 256, 256, -1);
         }

         this.text(ctx, this.fit(s.name(), this.w - ROW - 54), this.x + ROW, ry + 8, MenuTheme.text());
         this.text(ctx, this.fit(Math.max(1, s.size() / 1024) + " KB", 80), this.x + ROW, ry + 22, MenuTheme.subtext());
         if (StyleCloud.busy(s)) {
            this.text(ctx, "…", this.x + this.w - 40, ry + 14, MenuTheme.subtext());
         } else {
            this.button(ctx, this.x + this.w - 48, ry + 10, 44, 16, on ? "Off" : "Use", mx, my, !on, () -> StyleCloud.toggle(s));
         }
      }

      if (list.size() > visible) {
         int barH = Math.max(10, (this.bottom - top) * visible / list.size());
         int barY = top + (this.bottom - top - barH) * this.scroll / Math.max(1, list.size() - visible);
         ctx.fill(this.x + this.w + 2, barY, this.x + this.w + 4, barY + barH, 0x80FFFFFF);
      }
   }

   private void step(int d, int n) {
      if (n > 0) {
         this.category = Math.floorMod(this.category + d, n);
         this.scroll = 0;
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * 2);
      return true;
   }
}
