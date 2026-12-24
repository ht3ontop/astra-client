package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * RRLS module: a pack reload while playing runs fully in the background. The loading overlay is
 * removed at once (so the world keeps rendering and you can move and play), only a small progress
 * pill shows at the bottom right until the reload is done.
 */
public final class BackgroundReload {
   /** The running reload (the LoadingOverlay, see LoadingOverlayMixin). */
   public interface Job {
      float astra$progress();

      /** Finishes the reload when it is done; true then. */
      boolean astra$finishIfDone();
   }

   private static volatile Job job;
   private static int finished;

   private BackgroundReload() {
   }

   public static void start(Job j) {
      job = j;
   }

   public static boolean running() {
      return job != null;
   }

   /** Every client tick (and every frame, so it never waits a whole tick). */
   public static void tick() {
      Job j = job;
      if (j != null && j.astra$finishIfDone()) {
         job = null;
         finished++;
      }
   }

   /** For the game test: background reloads finished so far. */
   public static int finishedForTest() {
      return finished;
   }

   public static void render(GuiGraphics ctx) {
      Job j = job;
      if (j == null) {
         return;
      }

      tick();
      Minecraft mc = Minecraft.getInstance();
      String text = "Loading packs… " + Math.round(j.astra$progress() * 100.0F) + " %";
      int w = mc.font.width(text);
      int x = ctx.guiWidth() - w - 12;
      int y = ctx.guiHeight() - 18;
      ctx.fill(x, y, ctx.guiWidth() - 2, ctx.guiHeight() - 2, 0x90000000);
      ctx.fill(x, ctx.guiHeight() - 3, x + Math.round((ctx.guiWidth() - 2 - x) * j.astra$progress()), ctx.guiHeight() - 2, MenuTheme.accent() | 0xFF000000);
      ctx.drawString(mc.font, text, x + 5, y + 5, 0xFFFFFFFF, false);
   }
}
