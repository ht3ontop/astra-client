package com.astra;

import com.astra.browser.BrowserHost;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * The browser behind Watch Together: Astra's own browser (the Chrome or Edge already on the PC, running hidden),
 * so no extra mod is needed. One tab plays the video; its picture is the texture the HUD window and the screen
 * in the world draw, and the sound comes straight from the browser.
 */
final class WatchBrowser {
   private static String tabId;
   private static String loaded = "";
   private static Set<String> before;
   private static long askedAt;

   private WatchBrowser() {
   }

   private static BrowserHost.Tab tab() {
      return tabId == null ? null : BrowserHost.tab(tabId);
   }

   /** "" when the video can show, else what is happening (starting, no browser found...). */
   static String status() {
      if (!BrowserHost.supported()) {
         return "Watch Together works on Windows";
      }

      if (BrowserHost.running()) {
         return tab() == null && !loaded.isEmpty() && System.currentTimeMillis() - askedAt > 15000L ? "The video page didn't open" : "";
      }

      String err = BrowserHost.error();
      if (err != null && !err.isEmpty() && !BrowserHost.starting()) {
         return err;
      }

      return "Starting the player…";
   }

   static void open(String url, int width, int height) {
      if (!Effects.browserAudio) {
         // the video needs its sound
         Effects.browserAudio = true;
         Effects.save();
         if (BrowserHost.running()) {
            BrowserHost.restart();
            tabId = null;
            loaded = "";
            return;
         }
      }

      if (!BrowserHost.running()) {
         BrowserHost.ensureStarted();
         return;
      }

      BrowserHost.viewport(width, height);
      BrowserHost.Tab t = tab();
      if (t == null && before != null) {
         // the tab asked for below has come up: the one that wasn't there before
         for (BrowserHost.Tab x : BrowserHost.tabs()) {
            if (!before.contains(BrowserHost.id(x))) {
               tabId = BrowserHost.id(x);
               t = x;
               before = null;
               break;
            }
         }
      }

      if (t == null) {
         if (before == null || System.currentTimeMillis() - askedAt > 8000L) {
            before = new HashSet<>();
            for (BrowserHost.Tab x : BrowserHost.tabs()) {
               before.add(BrowserHost.id(x));
            }

            askedAt = System.currentTimeMillis();
            loaded = url;
            BrowserHost.open(url);
         }

         return;
      }

      if (BrowserHost.active() != t) {
         // only the shown tab sends pictures: the video's while watching
         BrowserHost.setActive(t);
      }

      if (!url.equals(loaded)) {
         BrowserHost.navigate(t, url);
         loaded = url;
      }
   }

   static boolean ready() {
      return texture() != null;
   }

   /** The newest picture of the video (render thread), or null. */
   static Identifier texture() {
      BrowserHost.Tab t = tab();
      return t == null ? null : BrowserHost.texture(t);
   }

   static void close() {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.close(t);
      }

      tabId = null;
      before = null;
      loaded = "";
   }

   /** Runs JavaScript on the page (play, pause, jump to a time in the video). */
   static void js(String code) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.eval(t, code);
      }
   }

   // Mouse for the video (in browser pixels).
   static void mouseMove(int x, int y) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.mouse(t, "mouseMoved", x, y, -1, 0);
      }
   }

   static void click(int x, int y, int button) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.mouse(t, "mousePressed", x, y, button, 1);
         BrowserHost.mouse(t, "mouseReleased", x, y, button, 1);
      }
   }

   static void scroll(int x, int y, double amount) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.wheel(t, x, y, 0.0, -amount * 100.0);
      }
   }

   /** Browser pixels of the page (for mapping clicks). */
   static int width() {
      return BrowserHost.viewW();
   }

   static int height() {
      return BrowserHost.viewH();
   }
}
