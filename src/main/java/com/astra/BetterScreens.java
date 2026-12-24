package com.astra;

import net.minecraft.client.Minecraft;

/**
 * Better Screens (behaviour like the Better Screens mod, GPL - its code is not used): the server can't
 * close your chat, menus opened one after the other keep the mouse where it was, a click next to a
 * container closes it, see-through container backgrounds and textures, label colours, and no recipe
 * book shift. (A container GUI scale is already in GUI Tweaks.)
 */
public final class BetterScreens {
   private static double savedX;
   private static double savedY;
   private static long savedAt;
   private static boolean saved;

   private BetterScreens() {
   }

   public static boolean on() {
      return Effects.betterScreens && !MiniMods.installed("betterscreens");
   }

   /** A container closed by the server while you are in a screen that isn't a container (chat...). */
   public static boolean keepScreenOnClose() {
      Minecraft mc = Minecraft.getInstance();
      return on() && Effects.bsPreventClose && mc.screen != null
         && !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>);
   }

   /** A screen closed (the mouse goes back to the game): remember where the cursor was. */
   public static void rememberCursor(double x, double y) {
      if (!on() || !Effects.bsKeepCursor) {
         return;
      }

      // Only a spot inside the game window: with the mouse out on another monitor (alt-tab, pause menu) the next
      // inventory would put the cursor over there.
      if (!insideWindow(x, y)) {
         saved = false;
         return;
      }

      savedX = x;
      savedY = y;
      savedAt = System.currentTimeMillis();
      saved = true;
   }

   /** The cursor position (window coordinates, like GLFW gives them) is inside the game window. */
   public static boolean insideWindow(double x, double y) {
      var w = Minecraft.getInstance().getWindow();
      return x >= 0.0 && y >= 0.0 && x < w.getScreenWidth() && y < w.getScreenHeight();
   }

   /** A screen opened: back to the remembered spot when it is soon enough; null = leave it centred. */
   public static double[] restoreCursor() {
      if (!saved || !on() || !Effects.bsKeepCursor) {
         return null;
      }

      saved = false;
      if (Effects.bsCursorTimer > 0 && System.currentTimeMillis() - savedAt > Effects.bsCursorTimer) {
         return null;
      }

      if (!insideWindow(savedX, savedY)) {
         return null;
      }

      Minecraft mc = Minecraft.getInstance();
      com.mojang.blaze3d.platform.InputConstants.grabOrReleaseMouse(mc.getWindow(), 212993, savedX, savedY);
      return new double[]{savedX, savedY};
   }
}
