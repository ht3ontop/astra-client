package com.astra;

import com.astra.compat.Gui;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public final class TitleBackground {
   private static final Identifier ICON = Identifier.fromNamespaceAndPath("astra", "icon.png");
   public static final String[] SPLASHES = new String[]{"Subscribe to Astra!", "Best mod ever.", "What's Cool and a Goat? Astra!"};
   private static final int STARS = 110;
   private static final float[][] STAR = new float[110][4];

   private TitleBackground() {
   }

   public static String splash() {
      return SPLASHES[(int)(Util.getMillis() / 4000L % SPLASHES.length)];
   }

   public static void render(GuiGraphics ctx, int w, int h) {
      double t = Util.getMillis() / 1000.0;
      ctx.fillGradient(0, 0, w, h, -14938824, -16317425);

      for (int x = 0; x < w; x += 3) {
         int y1 = (int)(h * 0.42 + Math.sin(x * 0.012 + t * 0.35) * h * 0.06);
         int y2 = (int)(h * 0.58 + Math.sin(x * 0.009 - t * 0.28 + 2.0) * h * 0.07);
         ctx.fillGradient(x, y1 - 40, x + 3, y1, 0, 580746239);
         ctx.fillGradient(x, y1, x + 3, y1 + 40, 580746239, 0);
         ctx.fillGradient(x, y2 - 30, x + 3, y2, 59903, 369158655);
         ctx.fillGradient(x, y2, x + 3, y2 + 30, 369158655, 59903);
      }

      for (float[] s : STAR) {
         float y = (float)(((s[1] - t * s[2]) % 1.0 + 1.0) % 1.0);
         int sx = (int)(s[0] * w);
         int sy = (int)(y * h);
         int a = (int)(110.0 + 145.0 * (0.5 + 0.5 * Math.sin(t * 2.2 + s[3])));
         int c = a << 24 | (s[2] > 0.012F ? 16770815 : 14272767);
         ctx.fill(sx, sy, sx + 1, sy + 1, c);
         if (s[2] > 0.013F) {
            int c2 = a / 3 << 24 | 15260927;
            ctx.fill(sx - 1, sy, sx, sy + 1, c2);
            ctx.fill(sx + 1, sy, sx + 2, sy + 1, c2);
            ctx.fill(sx, sy - 1, sx + 1, sy, c2);
            ctx.fill(sx, sy + 1, sx + 1, sy + 2, c2);
         }
      }

   }

   static {
      Random r = new Random(42L);

      for (float[] s : STAR) {
         s[0] = r.nextFloat();
         s[1] = r.nextFloat();
         s[2] = 0.004F + r.nextFloat() * 0.012F;
         s[3] = r.nextFloat() * 6.28F;
      }
   }
}
