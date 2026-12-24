package com.astra.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Previews that happen in the world (kill and mace effects): the menu would cover them and only the sound came
 * through. So the menu closes, the effect plays in front of you, and the same menu page comes back afterwards.
 */
public final class PreviewHide {
   private static Screen back;
   private static long reopenAt;

   private PreviewHide() {
   }

   public static void play(Runnable effect, long ms) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null) {
         effect.run();
         return;
      }

      back = mc.screen;
      mc.setScreen(null);
      effect.run();
      reopenAt = System.currentTimeMillis() + Math.max(800L, ms);
   }

   /** Every tick: the preview is over - the menu comes back (unless you opened something else meanwhile). */
   public static void tick(Minecraft mc) {
      if (back == null || System.currentTimeMillis() < reopenAt) {
         return;
      }

      Screen s = back;
      back = null;
      if (mc.screen == null && mc.player != null) {
         mc.setScreen(s);
      }
   }

   public static boolean running() {
      return back != null;
   }
}
