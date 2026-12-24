package com.astra;

import net.minecraft.client.Minecraft;

/** Low Memory Mode: 30 s after the last Astra screen closed, the menu pictures are freed (they load again on demand). */
public final class MemoryTrim {
   private static final long AFTER_MS = 30_000L;
   /** When an Astra screen was last open; 0 = nothing to free. */
   private static long lastMenu;

   private MemoryTrim() {
   }

   static boolean astraScreen(Minecraft mc) {
      return mc.screen != null && mc.screen.getClass().getName().startsWith("com.astra.");
   }

   public static void tick(Minecraft mc) {
      if (astraScreen(mc)) {
         lastMenu = System.currentTimeMillis();
         return;
      }

      if (lastMenu == 0L || !Effects.lowMemory || System.currentTimeMillis() - lastMenu < AFTER_MS) {
         return;
      }

      lastMenu = 0L;
      // Only when memory is really tight: loading the pictures again makes the next menu open stutter.
      Runtime rt = Runtime.getRuntime();
      if ((rt.totalMemory() - rt.freeMemory()) > rt.maxMemory() * 3L / 4L) {
         free();
      }
   }

   /** Frees the menu pictures now. Game thread. */
   public static void free() {
      com.astra.gui.GuiMemory.free();
      com.astra.styles.StyleCloud.freeMemory();
      Social.freeMemory();
      AstraClient.LOGGER.info("Low Memory Mode: freed the menu pictures");
   }

   /** Game test: pretend the menu closed long ago. */
   public static void dueNowForTest() {
      lastMenu = 1L;
   }
}
