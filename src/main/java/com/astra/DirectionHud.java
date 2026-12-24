package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Direction HUD: a compass bar (heading, N/E/S/W, degrees, your waypoints) that can be moved in the HUD editor. */
public final class DirectionHud {
   private static final int W = 182;
   private static final int H = 17;
   /** Degrees shown across the bar. */
   private static final float SPAN = 180.0F;
   private static final String[] CARD = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
   private static final String[] DEG = new String[361];

   private DirectionHud() {
   }

   private static String deg(int d) {
      d = ((d % 360) + 360) % 360;
      String s = DEG[d];
      if (s == null) {
         s = d + "°";
         DEG[d] = s;
      }

      return s;
   }

   /** Compass bearing (0 = north, 90 = east) of the player's view. */
   static float bearing(float yaw) {
      return Mth.wrapDegrees(yaw + 180.0F);
   }

   public static void render(GuiGraphics ctx, Minecraft mc, float tick) {
      if (mc.player == null || mc.level == null) {
         return;
      }

      int[] at = HudLayout.place("dirhud", ctx, W, H, (ctx.guiWidth() - W) / 2, 4);
      int x = at[0];
      int y = at[1];
      var font = mc.font;
      float yaw = mc.player.getViewYRot(tick);
      float centre = bearing(yaw);
      ctx.fill(x, y, x + W, y + H, 0x70000000);
      ctx.fill(x, y, x + W, y + 1, 0x40FFFFFF);
      ctx.fill(x, y + H - 1, x + W, y + H, 0x40FFFFFF);
      float pxPer = W / SPAN;
      // ticks every 15 degrees, letters on every 45
      int first = Mth.floor((centre - SPAN / 2.0F) / 15.0F) * 15;
      for (int d = first; d <= centre + SPAN / 2.0F; d += 15) {
         float off = d - centre;
         int px = x + Math.round(W / 2.0F + off * pxPer);
         if (px < x + 2 || px > x + W - 2) {
            continue;
         }

         int norm = ((d % 360) + 360) % 360;
         float fade = 1.0F - Math.abs(off) / (SPAN / 2.0F);
         int a = Mth.clamp((int)(fade * 255.0F * 1.4F), 40, 255);
         if (norm % 45 == 0) {
            String s = CARD[norm / 45];
            boolean north = norm == 0;
            int col = a << 24 | (north ? 0xFF5555 : 0xFFFFFF);
            ctx.drawString(font, s, px - font.width(s) / 2, y + 3, col, false);
         } else {
            ctx.fill(px, y + 5, px + 1, y + 10, a << 24 | 0xBBBBBB);
         }
      }

      if (Effects.dirHudWaypoints && Effects.waypoints) {
         double ex = mc.player.getX();
         double ez = mc.player.getZ();
         for (Waypoints.Point p : Waypoints.here()) {
            if (!p.shown) {
               continue;
            }

            double dx = p.x + 0.5 - ex;
            double dz = p.z + 0.5 - ez;
            float b = bearing((float)Math.toDegrees(Math.atan2(-dx, dz)));
            float off = Mth.wrapDegrees(b - centre);
            if (Math.abs(off) > SPAN / 2.0F) {
               continue;
            }

            int px = x + Math.round(W / 2.0F + off * pxPer);
            int col = 0xFF000000 | p.color;
            ctx.fill(px - 2, y + 9, px + 3, y + 14, 0xFF000000);
            ctx.fill(px - 1, y + 10, px + 2, y + 13, col);
            ctx.fill(px, y + 8, px + 1, y + 15, col);
         }
      }

      // the middle: a marker and the exact heading under the bar
      ctx.fill(x + W / 2, y + 1, x + W / 2 + 1, y + 4, 0xFFFFD25C);
      if (Effects.dirHudDegrees) {
         int d = Math.round(centre);
         String s = deg(d);
         ctx.drawString(font, s, x + W / 2 - font.width(s) / 2, y + H + 2, 0xFFFFFFFF, true);
      }
   }
}
