package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.List;

public final class AnchorParts {
   public static final List<String[]> PARTS = List.of(
      new String[]{"block/respawn_anchor_side4.png", null, "Side"},
      new String[]{"block/respawn_anchor_top.png", "top", "Top"},
      new String[]{"block/respawn_anchor_top_off.png", "top_off", "Top off"},
      new String[]{"block/respawn_anchor_bottom.png", "bottom", "Bottom"}
   );

   private AnchorParts() {
   }

   static NativeImage load(String drawing, String path) throws IOException {
      for (String[] p : PARTS) {
         if (p[0].equals(path)) {
            return p[1] == null ? Drawings.load(Category.RESPAWN_ANCHOR, drawing) : Drawings.loadPart(Category.RESPAWN_ANCHOR, drawing, p[1]);
         }
      }

      if (path.startsWith("block/respawn_anchor_side")) {
         NativeImage side = Drawings.load(Category.RESPAWN_ANCHOR, drawing);
         if (side == null) {
            return null;
         }

         try {
            return chargeLevel(side, path);
         } finally {
            side.close();
         }
      } else {
         return null;
      }
   }

   private static NativeImage chargeLevel(NativeImage drawnFull, String levelPath) throws IOException {
      byte[] fullB = Variant.readVanilla("block/respawn_anchor_side4.png");
      byte[] levelB = Variant.readVanilla(levelPath);
      int w = drawnFull.getWidth();
      int h = drawnFull.getHeight();
      NativeImage out = new NativeImage(w, h, true);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            Gui.setPx(out, x, y, Gui.px(drawnFull, x, y));
         }
      }

      if (fullB != null && levelB != null) {
         try (
            NativeImage full = NativeImage.read(fullB);
            NativeImage level = NativeImage.read(levelB);
         ) {
            int vw = Math.min(full.getWidth(), level.getWidth());
            int vh = Math.min(full.getWidth(), level.getWidth());

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  int vx = x * vw / w;
                  int vy = y * vh / h;
                  int lit = Gui.px(full, vx, vy);
                  int unlit = Gui.px(level, vx, vy);
                  if (lit != unlit) {
                     Gui.setPx(out, x, y, dim(Gui.px(out, x, y)));
                  }
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static int dim(int c) {
      int r = (c >> 16 & 0xFF) * 3 / 10;
      int g = (c >> 8 & 0xFF) * 3 / 10;
      int b = (c & 0xFF) * 3 / 10;
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
