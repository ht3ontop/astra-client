package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.SoundPacks;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Looks › Sound Packs: pick the sound of hits, crits, explosions, totem pops... with a Play button for each. */
final class SoundPacksPanel extends PanelBase {
   private static final int ROW = 18;
   private static SoundPacks.Slot slot = SoundPacks.Slot.HIT;
   private int scroll;
   private final Glide glide = new Glide();
   private String message;

   SoundPacksPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   /** For the game test: shows this slot. */
   static void showForTest(SoundPacks.Slot s) {
      slot = s;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      // Slot tabs, wrapped onto a second line when the page is narrow.
      int fx = this.x;
      int fy = this.y;
      for (SoundPacks.Slot s : SoundPacks.Slot.values()) {
         int bw = this.buttonWidth(s.label);
         if (fx + bw > this.x + this.w) {
            fx = this.x;
            fy += 19;
         }

         boolean changed = !SoundPacks.DEFAULT.equals(SoundPacks.picked(s));
         this.button(ctx, fx, fy, bw, 16, changed ? s.label + " •" : s.label, mx, my, s == slot, () -> {
            slot = s;
            this.scroll = 0;
            this.glide.jump(0);
            this.message = null;
         });
         fx += bw + 3;
      }

      List<SoundPacks.Style> list = SoundPacks.styles(slot);
      String picked = SoundPacks.picked(slot);
      int top = fy + 24;
      int listBottom = this.bottom - 20;
      int rows = Math.max(1, (listBottom - top) / ROW);
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, list.size() - rows)));
      int drawn = this.beginList(ctx, this.glide, this.scroll, ROW, top, top + rows * ROW);
      for (int i = drawn / ROW; i <= drawn / ROW + rows && i < list.size(); i++) {
         SoundPacks.Style st = list.get(i);
         int ry = top + i * ROW - drawn;
         boolean on = st.name().equals(picked);
         if (on) {
            roundBox(ctx, this.x, ry + 1, this.w, ROW - 2, AstraScreen.withAlpha(MenuTheme.accent(), 60));
         } else if (over(mx, my, this.x, ry, this.w, ROW) && this.inList(my)) {
            ctx.fill(this.x, ry + 1, this.x + this.w, ry + ROW - 1, 0x18FFFFFF);
         }

         String tag = st.own() ? "  (your pack)" : SoundPacks.OFF.equals(st.name()) ? "  (no sound)" : SoundPacks.DEFAULT.equals(st.name()) ? "  (Minecraft)" : "";
         this.text(ctx, this.fit((on ? "✔ " : "   ") + st.name() + tag, this.w - 30), this.x + 4, ry + 5, on ? MenuTheme.accent() | 0xFF000000 : MenuTheme.text());
         this.hit(this.x, ry, this.w - 24, ROW, () -> {
            SoundPacks.pick(slot, st.name());
            SoundPacks.preview(slot, st);
         });
         if (!SoundPacks.OFF.equals(st.name())) {
            this.button(ctx, this.x + this.w - 20, ry + 1, 18, ROW - 2, "▶", mx, my, false, () -> SoundPacks.preview(slot, st));
         }
      }

      this.endList(ctx);
      if (list.size() > rows) {
         int barH = Math.max(12, (listBottom - top) * rows / list.size());
         int barY = top + (listBottom - top - barH) * drawn / Math.max(1, (list.size() - rows) * ROW);
         ctx.fill(this.x + this.w + 3, barY, this.x + this.w + 5, barY + barH, 0x80FFFFFF);
      }

      String hint = this.message != null ? this.message : "Click to use it, the arrow plays it. Drop a .zip sound pack here to add your own.";
      this.text(ctx, this.fit(hint, this.w - 90), this.x, this.bottom - 13, MenuTheme.subtext());
      this.button(ctx, this.x + this.w - 82, this.bottom - 16, 82, 14, "Open folder", mx, my, false, () -> {
         try {
            java.nio.file.Files.createDirectories(SoundPacks.ownDir().resolve(slot.id));
         } catch (Exception ignored) {
         }

         com.astra.compat.Links.path(SoundPacks.ownDir().resolve(slot.id));
      });
   }

   @Override
   boolean files(List<Path> paths) {
      int added = 0;
      for (Path p : paths) {
         String err = SoundPacks.addOwn(slot, p);
         if (err == null) {
            added++;
         } else {
            this.message = err;
         }
      }

      if (added > 0) {
         this.message = "Added " + added + (added == 1 ? " sound pack" : " sound packs");
      }

      return true;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * 2);
      return true;
   }
}
