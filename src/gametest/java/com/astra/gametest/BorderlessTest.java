package com.astra.gametest;

import com.astra.Effects;
import com.astra.FrameProbe;
import com.astra.Fullscreen;
import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.lwjgl.glfw.GLFW;

/**
 * ASTRA_ONLY=borderless: Fullscreen Mode. Borderless: F11 gives a frameless normal window over the whole monitor
 * (1 px taller), not a GLFW monitor window, not always-on-top; leaving gives back the old position, size and frame.
 * Exclusive: Minecraft's own fullscreen. Then the same scene measured in windowed, borderless and exclusive
 * (avg FPS and 1% low over ~10 s each). Lines start with "[astra-borderless]".
 */
final class BorderlessTest {
   private BorderlessTest() {
   }

   private static void out(String s) {
      System.out.println("[astra-borderless] " + s);
   }

   private static void check(boolean ok, String what) {
      out((ok ? "OK   " : "FAIL ") + what);
      if (!ok) {
         throw new AssertionError("Borderless: " + what);
      }
   }

   /** x, y, w, h, decorated, monitor!=0, floating, focused, fullscreenFlag */
   private static int[] state(ClientGameTestContext context) {
      return context.computeOnClient(c -> {
         long h = c.getWindow().handle();
         int[] a = new int[1];
         int[] b = new int[1];
         GLFW.glfwGetWindowPos(h, a, b);
         int x = a[0];
         int y = b[0];
         GLFW.glfwGetWindowSize(h, a, b);
         return new int[]{x, y, a[0], b[0], GLFW.glfwGetWindowAttrib(h, GLFW.GLFW_DECORATED), GLFW.glfwGetWindowMonitor(h) != 0L ? 1 : 0,
            GLFW.glfwGetWindowAttrib(h, GLFW.GLFW_FLOATING), GLFW.glfwGetWindowAttrib(h, GLFW.GLFW_FOCUSED), c.getWindow().isFullscreen() ? 1 : 0};
      });
   }

   private static String str(int[] s) {
      return String.format(Locale.ROOT, "pos %d,%d size %dx%d decorated=%d monitorWindow=%d floating=%d focused=%d fullscreen=%d", s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], s[8]);
   }

   private static void toggle(ClientGameTestContext context) {
      context.runOnClient(c -> c.getWindow().toggleFullScreen());
      context.waitTicks(30);
   }

   /** A real desktop picture (what you would see on the monitor), via PowerShell. */
   private static void desktopShot(String name) {
      try {
         java.nio.file.Path dir = java.nio.file.Path.of("screenshots").toAbsolutePath();
         java.nio.file.Files.createDirectories(dir);
         String file = dir.resolve(name + ".png").toString().replace("'", "''");
         String ps = "Add-Type -AssemblyName System.Windows.Forms,System.Drawing;"
            + "$b=[System.Windows.Forms.SystemInformation]::VirtualScreen;"
            + "$i=New-Object System.Drawing.Bitmap $b.Width,$b.Height;$g=[System.Drawing.Graphics]::FromImage($i);"
            + "$g.CopyFromScreen($b.Left,$b.Top,0,0,$i.Size);$i.Save('" + file + "');";
         Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", ps).redirectErrorStream(true).start();
         p.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
         p.waitFor(20, java.util.concurrent.TimeUnit.SECONDS);
         out("desktop picture: " + file);
      } catch (Exception e) {
         out("desktop picture failed: " + e);
      }
   }

   /**
    * The gametest keeps Minecraft's picture at a fixed test size whatever the window does: make it the real
    * window size, so every mode renders the pixels it would really render.
    */
   private static void realSize(ClientGameTestContext context) {
      context.runOnClient(c -> {
         long h = c.getWindow().handle();
         if (GLFW.glfwGetWindowAttrib(h, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE) {
            GLFW.glfwRestoreWindow(h);
         }

         GLFW.glfwFocusWindow(h);
         int[] w = new int[1];
         int[] hh = new int[1];
         GLFW.glfwGetFramebufferSize(h, w, hh);
         try {
            var fw = com.mojang.blaze3d.platform.Window.class.getDeclaredField("framebufferWidth");
            var fh = com.mojang.blaze3d.platform.Window.class.getDeclaredField("framebufferHeight");
            fw.setAccessible(true);
            fh.setAccessible(true);
            if (w[0] > 0 && hh[0] > 0) {
               fw.setInt(c.getWindow(), w[0]);
               fh.setInt(c.getWindow(), hh[0]);
               c.resizeDisplay();
            }
         } catch (Exception e) {
            out("couldn't set the real size: " + e);
         }

         out("render size " + c.getWindow().getWidth() + "x" + c.getWindow().getHeight() + " (real framebuffer " + w[0] + "x" + hh[0] + ")");
      });
   }

   /** ~seconds of frames in the current mode after a warm-up: avg FPS, 1% low (avg of the slowest 1% frames), median. */
   private static String measure(ClientGameTestContext context, String name, double seconds) {
      realSize(context);
      context.waitTicks(60); // 3 s warm-up
      context.runOnClient(c -> {
         FrameProbe.recN = 0;
         FrameProbe.rec = new float[400000];
      });
      long t0 = System.nanoTime();
      while ((System.nanoTime() - t0) / 1e9 < seconds) {
         context.waitTicks(5);
      }

      float[] fr = context.computeOnClient(c -> {
         float[] r = Arrays.copyOf(FrameProbe.rec, FrameProbe.recN);
         FrameProbe.rec = null;
         return r;
      });
      double sum = 0;
      for (float f : fr) {
         sum += f;
      }

      float[] s = fr.clone();
      Arrays.sort(s);
      int k = Math.max(1, s.length / 100);
      double worst = 0;
      for (int i = s.length - k; i < s.length; i++) {
         worst += s[i];
      }

      boolean focused = context.computeOnClient(c -> GLFW.glfwGetWindowAttrib(c.getWindow().handle(), GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE);
      String line = String.format(Locale.ROOT, "FPS %-10s frames %d in %.1f s, avg %.1f fps, 1%% low %.1f fps, median %.2f ms, focused=%s",
         name, s.length, sum / 1000.0, s.length == 0 ? 0.0 : 1000.0 * s.length / sum, s.length == 0 ? 0.0 : 1000.0 * k / worst,
         s.length == 0 ? 0.0 : s[s.length / 2], focused);
      out(line);
      return line;
   }

   static void run(ClientGameTestContext context) {
      context.waitFor(client -> client.getOverlay() == null);
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "kill @e[type=!player]"}) {
            sp.getServer().runCommand(cmd);
         }

         double[] base = context.computeOnClient(c -> new double[]{c.player.getX(), c.player.getY(), c.player.getZ()});
         context.runOnClient(c -> {
            c.options.framerateLimit().set(260);
            c.options.enableVsync().set(false);
            c.getWindow().updateVsync(false);
            c.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            c.options.renderDistance().set(8);
            c.options.hideGui = false;
            c.player.getAbilities().flying = true;
            c.player.setPos(base[0], base[1] + 6.0, base[2]);
            c.player.setYRot(30.0F);
            c.player.setXRot(10.0F);
            c.player.setDeltaMovement(0, 0, 0);
            Effects.fpsDisplay = true;
         });
         context.waitTicks(60);
         Runnable cam = () -> context.runOnClient(c -> {
            c.player.setPos(base[0], base[1] + 6.0, base[2]);
            c.player.setYRot(30.0F);
            c.player.setXRot(10.0F);
            c.player.setDeltaMovement(0, 0, 0);
         });

         // --- Borderless ---
         int keepMode = context.computeOnClient(c -> Effects.fullscreenMode);
         context.runOnClient(c -> Fullscreen.set(Fullscreen.BORDERLESS));
         if (context.computeOnClient(c -> c.getWindow().isFullscreen())) {
            toggle(context);
         }

         int[] before = state(context);
         out("windowed before: " + str(before));
         check(before[4] == 1 && before[5] == 0, "starts as a normal framed window");
         context.takeScreenshot("borderless-0-windowed");
         cam.run();
         String fpsWindowed = measure(context, "windowed", 10.0);

         toggle(context);
         int[] bl = state(context);
         int[] mon = context.computeOnClient(c -> Fullscreen.monitorFor(before[0], before[1], before[2], before[3]));
         out("borderless: " + str(bl) + "  monitor " + Arrays.toString(mon));
         check(bl[8] == 1, "Minecraft says fullscreen");
         check(bl[4] == 0, "window has no frame (GLFW_DECORATED false)");
         check(bl[5] == 0, "not a GLFW monitor (exclusive) window: glfwGetWindowMonitor == 0");
         check(bl[6] == 0, "not always-on-top (GLFW_FLOATING false), other windows can go over it");
         check(mon != null && bl[0] == mon[0] && bl[1] == mon[1] && bl[2] == mon[2] && bl[3] == mon[3] + 1,
            "covers the whole monitor, 1 px taller (" + bl[2] + "x" + bl[3] + " at " + bl[0] + "," + bl[1] + ")");
         check(context.computeOnClient(c -> (Object)c.getWindow() instanceof Fullscreen.Access a && a.astra$isBorderless()), "Astra borderless flag set");
         context.takeScreenshot("borderless-1-fullscreen");
         cam.run();
         String fpsBorderless = measure(context, "borderless", 10.0);

         // --- Switch to Exclusive while in fullscreen (no restart) ---
         context.runOnClient(c -> Fullscreen.set(Fullscreen.EXCLUSIVE));
         context.waitTicks(30);
         int[] ex = state(context);
         out("exclusive: " + str(ex));
         check(ex[5] == 1, "Exclusive: the window belongs to the monitor (glfwGetWindowMonitor != 0)");
         cam.run();
         String fpsExclusive = measure(context, "exclusive", 10.0);
         context.takeScreenshot("borderless-2-exclusive");

         // --- and back to Borderless while in fullscreen ---
         context.runOnClient(c -> Fullscreen.set(Fullscreen.BORDERLESS));
         context.waitTicks(30);
         int[] bl2 = state(context);
         out("borderless again: " + str(bl2));
         check(bl2[5] == 0 && bl2[4] == 0 && mon != null && bl2[0] == mon[0] && bl2[1] == mon[1] && bl2[2] == mon[2] && bl2[3] == mon[3] + 1, "Exclusive -> Borderless live switch");
         cam.run();
         String fpsBorderless2 = measure(context, "borderless2", 10.0);
         context.takeScreenshot("borderless-2b-borderless-again");
         // Last: PowerShell opens a console window that takes the focus (exclusive fullscreen would minimize).
         desktopShot("borderless-desktop-borderless");

         // --- leave fullscreen: old window back ---
         toggle(context);
         int[] after = state(context);
         out("windowed after: " + str(after));
         check(after[8] == 0 && after[4] == 1 && after[5] == 0, "back to a framed window");
         check(after[0] == before[0] && after[1] == before[1] && after[2] == before[2] && after[3] == before[3],
            "old position and size back (" + before[0] + "," + before[1] + " " + before[2] + "x" + before[3] + ")");
         context.takeScreenshot("borderless-3-windowed-again");

         out("SUMMARY " + fpsWindowed);
         out("SUMMARY " + fpsBorderless);
         out("SUMMARY " + fpsExclusive);
         out("SUMMARY " + fpsBorderless2);
         context.runOnClient(c -> Fullscreen.set(keepMode));
         out("DONE");
      }
   }
}
