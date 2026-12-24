package com.astra;

import net.minecraft.client.Minecraft;

/**
 * Music Player: controls whatever plays music on the PC (Spotify, a browser, ...) by sending the
 * media keys, the same as the play/next buttons on a keyboard. Windows only. Keys are polled.
 */
public final class MediaKeys {
   /** Windows virtual key codes of the media keys. */
   public static final int PLAY_PAUSE = 179;
   public static final int NEXT = 176;
   public static final int PREVIOUS = 177;
   private static final boolean[] WAS = new boolean[3];
   private static long last;

   private MediaKeys() {
   }

   /** The one Windows function this needs, loaded on first use. */
   private static final class Win {
      interface User32 extends com.sun.jna.Library {
         void keybd_event(byte vk, byte scan, int flags, com.sun.jna.Pointer extra);
      }

      private static User32 lib;

      static synchronized User32 user32() {
         if (lib == null) {
            lib = com.sun.jna.Native.load("user32", User32.class);
         }

         return lib;
      }
   }

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase().contains("win");
   }

   /** Presses a media key, like the key on a media keyboard. */
   public static void press(int vk) {
      if (!supported()) {
         return;
      }

      // Straight through Windows (keybd_event, via the JNA that ships with Minecraft): no helper program.
      try {
         Win.User32 user32 = Win.user32();
         user32.keybd_event((byte)vk, (byte)0, 0, null);
         user32.keybd_event((byte)vk, (byte)0, 2, null);
      } catch (Throwable e) {
         AstraClient.LOGGER.info("Media key failed: {}", e.toString());
      }
   }

   /** Every client tick: the keys set on the Music Player page (only in game, no menu open). */
   public static void tick(Minecraft mc) {
      if (!Effects.musicKeys || mc.player == null || mc.screen != null) {
         java.util.Arrays.fill(WAS, false);
         return;
      }

      long window = mc.getWindow().handle();
      int[] keys = {Effects.musicKeyPlay, Effects.musicKeyNext, Effects.musicKeyPrev};
      int[] vks = {PLAY_PAUSE, NEXT, PREVIOUS};
      long now = System.currentTimeMillis();
      for (int i = 0; i < 3; i++) {
         boolean down = keys[i] >= 0 && com.astra.compat.Keys.down(keys[i]);
         if (down && !WAS[i] && now - last > 300L && KeyCombo.isClean(keys[i])) {
            last = now;
            press(vks[i]);
         }

         WAS[i] = down;
      }
   }
}
