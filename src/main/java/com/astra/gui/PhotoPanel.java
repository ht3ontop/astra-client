package com.astra.gui;

import com.astra.Cosmetics;
import com.astra.Group;
import com.astra.ImageColours;
import com.astra.MenuTheme;
import com.astra.PhotoCapes;
import com.astra.PhotoFill;
import com.astra.PhotoSky;
import com.astra.compat.Gui;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Make things from your own photos: a cape (others see it too), the sky, and any item or block. */
final class PhotoPanel extends PanelBase {
   private static String message = "";
   private static boolean good;

   PhotoPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private int cardW() {
      return (this.w - 16) / 3;
   }

   private void say(String error, String done) {
      good = error == null;
      message = error == null ? done : "Couldn't use that photo: " + error;
   }

   private void cape(Path p) {
      this.say(PhotoCapes.make(p), "✔ Photo cape made — others see it once an admin has checked it");
   }

   private void sky(Path p) {
      this.say(PhotoSky.set(p), "✔ Your photo is now the sky");
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int cw = this.cardW();
      int ch = Math.min(this.bottom - this.y - 20, 190);
      String[] titles = {"Photo cape", "Photo sky", "Photo items & blocks"};
      for (int i = 0; i < 3; i++) {
         int cx = this.x + i * (cw + 8);
         AstraScreen.round(ctx, cx, this.y, cw, ch, MenuTheme.card());
         AstraScreen.outline(ctx, cx, this.y, cw, ch, MenuTheme.edgeSoft());
         this.text(ctx, titles[i], cx + 8, this.y + 8, MenuTheme.text());
      }

      int px = this.x + 8;
      int py = this.y + 24;
      int pw = cw - 16;
      int ph = ch - 24 - 48;
      // Cape: the photo as it sits on the back of the cape.
      Cosmetics.Cosmetic mine = PhotoCapes.ENTRY;
      Identifier capeTex = PhotoCapes.hasMine() ? Cosmetics.capeTexture(mine) : null;
      int sheet = capeTex == null ? 0 : Cosmetics.capeSheetWidth(mine);
      if (capeTex != null && sheet > 0) {
         int k = sheet / 64;
         int dh = ph;
         int dw = dh * 10 / 16;
         Gui.region(ctx, capeTex, px + (pw - dw) / 2, py, dw, dh, k, k, 10 * k, 16 * k, sheet, sheet / 2);
      } else {
         this.hint(ctx, px, py, pw, ph, "Drop a photo here or choose one — it goes on the back of your cape");
      }

      int by = this.y + ch - 42;
      if (PhotoCapes.hasMine()) {
         PhotoCapes.refreshReview();
         String rv = PhotoCapes.reviewText();
         if (rv != null) {
            int col = PhotoCapes.review.equals("approved") ? 0xFF7CE38B : PhotoCapes.review.equals("rejected") ? 0xFFFF6B6B : 0xFFFFD27A;
            this.text(ctx, this.fit(rv, pw), px, by - 11, col);
         }
      }

      this.button(ctx, px, by, pw, 16, PhotoCapes.hasMine() ? "New photo…" : "Choose photo…", mx, my, true, () -> PhotoFill.choose("Photo for your cape", this::cape));
      boolean wearing = Cosmetics.mine("cape") == PhotoCapes.ID;
      this.button(ctx, px, by + 20, pw, 16, wearing ? "Take it off" : "Wear it", mx, my, false, !PhotoCapes.hasMine() ? null : () -> Cosmetics.pick("cape", wearing ? 0 : PhotoCapes.ID));
      // Sky.
      int sx = this.x + cw + 8 + 8;
      Object[] sky = PhotoSky.preview();
      if (sky != null) {
         int tw = (Integer)sky[1];
         int th = (Integer)sky[2];
         int dw = pw;
         int dh = Math.min(ph, dw * th / Math.max(1, tw));
         Gui.texture(ctx, (Identifier)sky[0], sx, py + (ph - dh) / 2, dw, dh, tw, th, -1);
      } else {
         this.hint(ctx, sx, py, pw, ph, "Drop a photo here or choose one — it wraps all around you instead of the blue sky");
      }

      this.button(ctx, sx, by, pw, 16, PhotoSky.has() ? "New photo…" : "Choose photo…", mx, my, true, () -> PhotoFill.choose("Photo for the sky", this::sky));
      this.button(ctx, sx, by + 20, pw, 16, "Normal sky", mx, my, false, !PhotoSky.has() ? null : () -> {
         PhotoSky.remove();
         this.say(null, "✔ Normal sky again");
      });
      // Items.
      int ix = this.x + 2 * (cw + 8) + 8;
      this.hint(ctx, ix, py, pw, ph, "Click an item or block in Pixel Edit, then \"📷 Fill with a photo\". Shape and shading stay, the photo's pixels go in.");
      this.button(ctx, ix, by, pw, 16, "Pixel Edit: Items", mx, my, true, () -> this.screen.openGroup(Group.ITEMS));
      this.button(ctx, ix, by + 20, pw, 16, "Pixel Edit: Blocks", mx, my, false, () -> this.screen.openGroup(Group.BLOCKS));
      if (!message.isEmpty()) {
         this.text(ctx, this.fit(message, this.w), this.x, this.y + ch + 8, good ? 0xFF7CE38B : 0xFFFF6B6B);
      }
   }

   private void hint(GuiGraphics ctx, int x, int y, int w, int h, String s) {
      AstraScreen.round(ctx, x, y, w, h, 0x30000000);
      List<String> lines = this.wrap(s, w - 12);
      int fits = Math.max(1, (h - 8) / 10);
      if (lines.size() > fits) {
         lines = new java.util.ArrayList<>(lines.subList(0, fits));
         lines.set(fits - 1, this.fit(lines.get(fits - 1) + " …", w - 12));
      }

      int ty = y + Math.max(4, (h - lines.size() * 10) / 2);
      for (String line : lines) {
         this.text(ctx, line, x + (w - this.font.width(line)) / 2, ty, MenuTheme.subtext());
         ty += 10;
      }
   }

   @Override
   boolean files(List<Path> paths) {
      Path photo = paths.stream().filter(ImageColours::isImage).findFirst().orElse(null);
      if (photo == null) {
         return false;
      }

      double[] m = Gui.mouse();
      int col = (int)((m[0] - this.x) / (this.cardW() + 8));
      if (col == 1) {
         this.sky(photo);
      } else {
         this.cape(photo);
      }

      return true;
   }
}
