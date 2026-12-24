package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.PackSky;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Pick a custom sky from your resource packs (OptiFine / MCPatcher / FabricSkyboxes skies). */
final class PackSkyPanel extends PanelBase {
   private int scroll;
   private final Glide glide = new Glide();
   /** The list's scroll as drawn last frame (pixels), for the hover preview. */
   private int drawnPx;


   PackSkyPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, this.fit("Skies from your packs (optifine/sky, mcpatcher/sky, fabricskyboxes) — no OptiFine needed", this.w - 70), this.x, this.y + 4, MenuTheme.subtext());
      this.button(ctx, this.x + this.w - 60, this.y, 60, 16, "Rescan", mx, my, false, PackSky::rescan);
      List<PackSky.Sky> skies = PackSky.skies();
      String sel = PackSky.selected();
      int top = this.y + 22;
      // The preview: the hovered sky, else the one in use.
      int pvH = Math.max(40, Math.min(90, (this.bottom - top) / 3));
      this.listTop = top + pvH + 6;
      this.preview(ctx, skies, sel, mx, my, top, pvH);
      top += pvH + 6;
      int rowH = 22;
      String act = PackSky.active();
      this.row(ctx, mx, my, top, "Auto", "Sky of your enabled resource pack" + (sel == null && act != null ? " · on" : ""), sel == null, PackSky::auto);
      this.row(ctx, mx, my, top + rowH, "Normal sky", "Minecraft's own sky", "none".equals(sel), () -> PackSky.select(null));
      top += rowH;
      if (skies == null) {
         this.text(ctx, "Looking through your packs…", this.x, top + rowH + 6, MenuTheme.subtext());
         return;
      }

      if (skies.isEmpty()) {
         this.text(ctx, "None of your packs has a custom sky", this.x, top + rowH + 6, MenuTheme.subtext());
         return;
      }

      int visible = Math.max(1, (this.bottom - top - rowH) / rowH);
      this.scroll = Math.max(0, Math.min(this.scroll, skies.size() - visible));
      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.glide, this.scroll, rowH, top + rowH, top + rowH + visible * rowH);
      this.drawnPx = drawn;
      for (int i = drawn / rowH; i < skies.size() && i <= drawn / rowH + visible; i++) {
         PackSky.Sky s = skies.get(i);
         int ry = top + rowH + rowH * i - drawn;
         this.row(ctx, mx, my, ry, s.name(), s.format() + " · " + s.files().size() + " layer" + (s.files().size() == 1 ? "" : "s"), s.key().equals(sel) || sel == null && s.key().equals(act), () -> PackSky.select(s.key()));
      }

      this.endList(ctx);
      if (skies.size() > visible) {
         int barH = Math.max(10, (this.bottom - top) * visible / skies.size());
         int barY = top + (this.bottom - top - barH) * drawn / Math.max(1, (skies.size() - visible) * rowH);
         ctx.fill(this.x + this.w + 2, barY, this.x + this.w + 4, barY + barH, 0x80FFFFFF);
      }
   }

   private int listTop;

   private void preview(GuiGraphics ctx, List<PackSky.Sky> skies, String sel, int mx, int my, int top, int h) {
      PackSky.Sky show = null;
      String act = PackSky.active();
      if (skies != null) {
         int rowH = 22;
         int first = this.listTop + rowH * 2;
         int visible = Math.max(1, (this.bottom - first + rowH) / rowH);
         for (int i = this.drawnPx / rowH; i < skies.size() && i <= this.drawnPx / rowH + visible; i++) {
            int ry = first + rowH * i - this.drawnPx;
            if (over(mx, my, this.x, ry, this.w, 20) && my >= first && my < first + visible * rowH) {
               show = skies.get(i);
            }
         }

         if (show == null) {
            for (PackSky.Sky s : skies) {
               if (s.key().equals(sel) || sel == null && s.key().equals(act)) {
                  show = s;
               }
            }
         }
      }

      roundBox(ctx, this.x, top, this.w, h, MenuTheme.card());
      Identifier tex = show == null ? null : PackSky.preview(show);
      if (tex != null) {
         ctx.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, this.x + 2, top + 2, 0.0F, 0.0F, this.w - 4, h - 4, 192, 64, 192, 64);
      } else {
         // Minecraft's own sky: a blue gradient
         ctx.fillGradient(this.x + 2, top + 2, this.x + this.w - 2, top + h - 2, 0xFF78A7FF, 0xFFC0D8FF);
      }

      String label = show != null ? show.name() : "none".equals(sel) || act == null ? "Normal sky" : "Loading…";
      ctx.fill(this.x + 2, top + h - 14, this.x + this.w - 2, top + h - 2, 0x90000000);
      this.text(ctx, this.fit("Preview · " + label, this.w - 12), this.x + 6, top + h - 12, MenuTheme.text());
   }

   private void row(GuiGraphics ctx, int mx, int my, int ry, String name, String info, boolean on, Runnable pick) {
      boolean hover = over(mx, my, this.x, ry, this.w, 20);
      roundBox(ctx, this.x, ry, this.w, 20, on ? AstraScreen.withAlpha(MenuTheme.accent(), 100) : hover ? MenuTheme.cardHover() : MenuTheme.card());
      this.text(ctx, this.fit(name, this.w / 2), this.x + 6, ry + 6, MenuTheme.text());
      this.text(ctx, this.fit(info, this.w / 2 - 80), this.x + this.w / 2, ry + 6, MenuTheme.subtext());
      if (on) {
         this.text(ctx, "✔ in use", this.x + this.w - 52, ry + 6, 0xFF7CE38B);
      } else {
         this.button(ctx, this.x + this.w - 50, ry + 2, 46, 16, "Use", mx, my, true, pick);
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
