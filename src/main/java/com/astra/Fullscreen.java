package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
//#if MC >= 26.1
//#else
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
//#endif

/**
 * Performance › Video Settings › Fullscreen mode.
 * <ul>
 * <li>Borderless: F11 / the Fullscreen option make the window an undecorated window that covers the whole
 * monitor it is on. It stays a normal window, so the Discord overlay, Alt+Tab and other windows work over it.</li>
 * <li>Exclusive: Minecraft's own fullscreen (the window takes over the monitor).</li>
 * </ul>
 * On 1.21.11 Astra does this itself (BorderlessWindowMixin) and switching works at once. 26.x has this
 * built in (its "Exclusive Fullscreen" option, off = borderless), so there the setting just drives that
 * option, which Minecraft only applies after a restart.
 */
public final class Fullscreen {
   public static final String[] MODES = {"Borderless", "Exclusive"};
   public static final int BORDERLESS = 0;
   public static final int EXCLUSIVE = 1;
   private static boolean early;
   private static int earlyMode = BORDERLESS;

   private Fullscreen() {
   }

   /** Mixin helper on Minecraft's window (1.21.11). */
   public interface Access {
      /** Applies the current mode now if the window is in fullscreen. */
      void astra$reapplyFullscreen();

      /** The window is in Astra's borderless fullscreen right now. */
      boolean astra$isBorderless();
   }

   /** Live in this version (no restart needed). */
   public static boolean live() {
      //#if MC >= 26.1
      //$$ return false;
      //#else
      return true;
      //#endif
   }

   public static int mode() {
      if (Effects.fullscreenModeLoaded) {
         return Effects.fullscreenMode;
      }

      // The window is made before Astra loads its settings: read the one value straight from the file.
      if (!early) {
         early = true;
         try {
            Path f = FabricLoader.getInstance().getConfigDir().resolve("astra_effects.json");
            if (Files.isRegularFile(f)) {
               JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
               if (o.has("fullscreen_mode")) {
                  earlyMode = o.get("fullscreen_mode").getAsInt() == EXCLUSIVE ? EXCLUSIVE : BORDERLESS;
               }
            }
         } catch (Exception ignored) {
         }
      }

      return earlyMode;
   }

   /** Astra should make fullscreen borderless (macOS keeps its own fullscreen). */
   public static boolean borderless() {
      return mode() == BORDERLESS && net.minecraft.util.Util.getPlatform() != net.minecraft.util.Util.OS.OSX;
   }

   /** What the setting shows (26.x: Minecraft's own Exclusive Fullscreen option). */
   public static int shown() {
      //#if MC >= 26.1
      //$$ return Minecraft.getInstance().options.exclusiveFullscreen().get() ? EXCLUSIVE : BORDERLESS;
      //#else
      return mode();
      //#endif
   }

   /** Called by the setting: stores the mode and applies it. */
   public static void set(int mode) {
      mode = mode == EXCLUSIVE ? EXCLUSIVE : BORDERLESS;
      if (mode == Effects.fullscreenMode && Effects.fullscreenModeLoaded) {
         return;
      }

      Effects.fullscreenMode = mode;
      Effects.fullscreenModeLoaded = true;
      Effects.save();
      Minecraft mc = Minecraft.getInstance();
      //#if MC >= 26.1
      //$$ PerfVideo.set(mc.options.exclusiveFullscreen(), mode == EXCLUSIVE);
      //#else
      if ((Object)mc.getWindow() instanceof Access a) {
         a.astra$reapplyFullscreen();
      }
      //#endif
   }

   //#if MC >= 26.1
   //#else
   /**
    * The monitor (x, y, width, height in screen coordinates) that holds the centre of the given window
    * rectangle; if no monitor holds it, the one it overlaps most; else the primary monitor. null if GLFW
    * knows no monitor.
    */
   public static int[] monitorFor(int wx, int wy, int ww, int wh) {
      PointerBuffer monitors = GLFW.glfwGetMonitors();
      if (monitors == null || monitors.limit() == 0) {
         return rectOf(GLFW.glfwGetPrimaryMonitor());
      }

      int cx = wx + ww / 2;
      int cy = wy + wh / 2;
      int[] best = null;
      long bestArea = -1L;
      for (int i = 0; i < monitors.limit(); i++) {
         int[] r = rectOf(monitors.get(i));
         if (r == null) {
            continue;
         }

         if (cx >= r[0] && cx < r[0] + r[2] && cy >= r[1] && cy < r[1] + r[3]) {
            return r;
         }

         long ox = Math.max(0, Math.min(wx + ww, r[0] + r[2]) - Math.max(wx, r[0]));
         long oy = Math.max(0, Math.min(wy + wh, r[1] + r[3]) - Math.max(wy, r[1]));
         if (ox * oy > bestArea) {
            bestArea = ox * oy;
            best = r;
         }
      }

      return bestArea > 0 ? best : rectOf(GLFW.glfwGetPrimaryMonitor());
   }

   /** x, y, width, height of a GLFW monitor, or null. */
   public static int[] rectOf(long monitor) {
      if (monitor == 0L) {
         return null;
      }

      GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
      if (mode == null) {
         return null;
      }

      int[] x = new int[1];
      int[] y = new int[1];
      GLFW.glfwGetMonitorPos(monitor, x, y);
      return new int[]{x[0], y[0], mode.width(), mode.height()};
   }
   //#endif
}
