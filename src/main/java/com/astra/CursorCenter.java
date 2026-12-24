package com.astra;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Cursor Center Fix (own code, same idea as the CursorCentered Fix mod): when a menu opens, the mouse is put in the
 * middle of the window - and once more on the next frame, because Windows sometimes ignores the first try while the
 * cursor is being released, and then it sat at the edge or wherever it was before.
 */
public final class CursorCenter {
   private CursorCenter() {
   }

   public static boolean enabled() {
      return Effects.cursorCenter && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cursorcenteredfix");
   }

   /** Puts the cursor in the middle now and again next frame; the middle (window pixels), or null. */
   public static double[] center() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getWindow() == null) {
         return null;
      }

      double x = mc.getWindow().getScreenWidth() / 2.0;
      double y = mc.getWindow().getScreenHeight() / 2.0;
      long handle = mc.getWindow().handle();
      GLFW.glfwSetCursorPos(handle, x, y);
      mc.execute(() -> {
         if (mc.screen != null && mc.getWindow() != null) {
            GLFW.glfwSetCursorPos(handle, x, y);
         }
      });
      return new double[]{x, y};
   }
}
