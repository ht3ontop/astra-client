package com.astra;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/** Tooltip Scroll: tooltips taller than the screen can be scrolled with the mouse wheel (Shift = sideways). */
public final class TooltipScroll {
   private static int key;
   private static long lastShown;
   private static float x;
   private static float y;
   private static float shownX;
   private static float shownY;

   private TooltipScroll() {
   }

   /** Called before a tooltip is drawn; returns the offset to move it by. */
   public static float[] offset(List<ClientTooltipComponent> lines) {
      if (!Effects.tooltipScroll) {
         return null;
      }

      int k = lines.size() * 31 + (lines.isEmpty() ? 0 : System.identityHashCode(lines.get(0).getClass()));
      long now = System.currentTimeMillis();
      if (k != key || now - lastShown > 250L) {
         key = k;
         x = y = shownX = shownY = 0.0F;
      }

      lastShown = now;
      shownX += (x - shownX) * 0.35F;
      shownY += (y - shownY) * 0.35F;
      return Math.abs(shownX) < 0.01F && Math.abs(shownY) < 0.01F ? null : new float[]{shownX, shownY};
   }

   /** Mouse wheel in a menu: scroll the tooltip if one is open. */
   public static boolean scroll(double amount) {
      if (!Effects.tooltipScroll || System.currentTimeMillis() - lastShown > 100L) {
         return false;
      }

      float step = (float)amount * 12.0F;
      if (HoldKeys.down(HoldKeys.tooltipSideways)) {
         x += step;
      } else {
         y += step;
      }

      return true;
   }

   public static void register() {
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
         net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hx, vy) -> !scroll(vy)));
   }

   public static float yForTest() {
      return y;
   }
}
