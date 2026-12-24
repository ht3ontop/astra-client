package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * Your inventory or chat must not close by itself. Something (a server, a plugin, a stray key event from another
 * program) sometimes closes them without you pressing anything. A close of the chat or your own inventory is only
 * let through when you gave input (a key or a mouse button) a moment before; anything else is blocked and logged
 * (the log line says what closed it, to find the cause).
 */
public final class ScreenGuard {
   /** A close this long after your last key / click still counts as yours (a key held, a click being handled). */
   private static final long GRACE_MS = 400L;
   private static volatile long lastInput;
   private static long lastLog;

   private ScreenGuard() {
   }

   /** Called for every key press, key release, typed character and mouse button. */
   public static void input() {
      lastInput = System.currentTimeMillis();
   }

   /** True when this switch to no screen is unwanted: chat or your own inventory closed with no input from you. */
   public static boolean blockClose(Minecraft mc, Screen next) {
      if (next != null || mc.level == null || mc.player == null || !mc.player.isAlive()) {
         return false;
      }

      Screen cur = mc.screen;
      if (!(cur instanceof ChatScreen || cur instanceof InventoryScreen || cur instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
         return false;
      }

      long now = System.currentTimeMillis();
      if (now - lastInput <= GRACE_MS) {
         return false;
      }

      if (now - lastLog > 2000L) {
         lastLog = now;
         StringBuilder who = new StringBuilder();
         for (StackTraceElement e : new Throwable().getStackTrace()) {
            String c = e.getClassName();
            if (!c.startsWith("com.astra.ScreenGuard") && !c.contains("MinecraftClientMixin") && !c.contains("ScreenGuardMixin")) {
               who.append(c).append('.').append(e.getMethodName()).append(" <- ");
               if (who.length() > 400) {
                  break;
               }
            }
         }

         AstraClient.LOGGER.warn("Blocked {} closing by itself (no key / click from you for {} ms). Closed by: {}", cur.getClass().getSimpleName(), now - lastInput, who);
      }

      return true;
   }
}
