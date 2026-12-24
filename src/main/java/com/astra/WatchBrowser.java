package com.astra;

import com.astra.browser.BrowserHost;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.resources.Identifier;

/**
 * The browser behind Watch Together: Astra's own browser (the Chrome or Edge already on the PC, running hidden),
 * so no extra mod is needed. One tab plays the video; its picture is the texture the HUD window, the menu and the
 * screen in the world draw, and the sound comes straight from the browser.
 */
final class WatchBrowser {
   /**
    * Runs in every page of the video tab before the page's own scripts. On a YouTube video page it makes the
    * player fill the whole page (no header, comments or suggestions around it): the picture is then just the video.
    */
   private static final String PAGE_SCRIPT = "(function(){"
      + "if(location.hostname.indexOf('youtube.com')<0||window.__astraWatch)return;window.__astraWatch=1;"
      + "var css='html,body{overflow:hidden!important;background:#000!important}'"
      + "+'#masthead-container,ytd-masthead,#secondary,#below,#related,tp-yt-app-drawer,ytd-mini-guide-renderer,ytd-popup-container{display:none!important}'"
      + "+'#movie_player{position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;z-index:2147483646!important;background:#000!important}'"
      + "+'#movie_player video{width:100vw!important;height:100vh!important;left:0!important;top:0!important;object-fit:contain!important}'"
      + "+'.ytp-pause-overlay,.ytp-ce-element,.ytp-chrome-top{display:none!important}';"
      // YouTube's cookie question (when the cookie set below didn't do it): "Reject all", only the needed cookies
      + "function consent(){var bs=document.querySelectorAll('button,tp-yt-paper-button');for(var i=0;i<bs.length;i++){"
      + "var t=(bs[i].innerText||'').trim().toLowerCase();if(t==='reject all'||t==='alle ablehnen'||t==='tout refuser'||t==='rechazar todo'){bs[i].click();return;}}}"
      + "function add(){consent();var sk=document.querySelector('.ytp-skip-ad-button,.ytp-ad-skip-button,.ytp-ad-skip-button-modern');if(sk)sk.click();if(location.pathname.indexOf('/watch')!==0||!document.documentElement)return;"
      + "if(!document.getElementById('astra-watch')){var s=document.createElement('style');s.id='astra-watch';s.textContent=css;"
      + "(document.head||document.documentElement).appendChild(s);window.dispatchEvent(new Event('resize'));}}"
      + "if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',add);else add();"
      + "setInterval(add,1000);})();";

   private static String tabId;
   private static String prepared;
   private static String loaded = "";
   private static Set<String> before;
   private static long askedAt;
   private static long startTried;
   private static long scriptAt;

   private WatchBrowser() {
   }

   private static BrowserHost.Tab tab() {
      return tabId == null ? null : BrowserHost.tab(tabId);
   }

   /** "" when the video shows, else what is happening (starting, no browser found...); errors start with ✖. */
   static String status() {
      if (!BrowserHost.supported()) {
         return "✖ Watch Together works on Windows only";
      }

      if (!BrowserHost.running()) {
         String err = BrowserHost.error();
         if (err != null && !err.isEmpty() && !BrowserHost.starting()) {
            return "✖ " + err;
         }

         return "Starting the video player…";
      }

      if (tab() == null) {
         return System.currentTimeMillis() - askedAt > 15000L && askedAt > 0L ? "✖ The video page didn't open" : "Opening the video…";
      }

      return texture() == null ? "Loading the video…" : "";
   }

   static void open(String url, int width, int height) {
      if (!Effects.browserAudio) {
         // the video needs its sound (a start-up option of the browser)
         Effects.browserAudio = true;
         Effects.save();
         if (BrowserHost.running()) {
            BrowserHost.restart();
            forget();
            return;
         }
      }

      if (!BrowserHost.running()) {
         // Start it (again every 10 s while it can't, e.g. no Chrome or Edge installed: the error stays on screen).
         long now = System.currentTimeMillis();
         if (!BrowserHost.starting() && now - startTried > 10000L) {
            startTried = now;
            forget();
            BrowserHost.ensureStarted();
         }

         return;
      }

      BrowserHost.viewport(width, height);
      BrowserHost.Tab t = tab();
      if (t == null && before != null) {
         // the tab asked for below has come up: the one that wasn't there before (once it can take commands)
         for (BrowserHost.Tab x : BrowserHost.tabs()) {
            if (!before.contains(BrowserHost.id(x)) && BrowserHost.connected(x)) {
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
            loaded = "";
            // an empty page first: the video page loads once the tab is set up (below)
            BrowserHost.open("about:blank");
         }

         return;
      }

      if (!BrowserHost.id(t).equals(prepared)) {
         prepared = BrowserHost.id(t);
         prepare(t);
         loaded = "";
      }

      if (BrowserHost.active() != t) {
         // only the shown tab sends pictures: the video's while watching
         BrowserHost.setActive(t);
      }

      if (!url.equals(loaded)) {
         BrowserHost.navigate(t, url);
         loaded = url;
      } else if (System.currentTimeMillis() - scriptAt > 3000L) {
         // the same script on the page that is open (if it came up before the script was set)
         scriptAt = System.currentTimeMillis();
         BrowserHost.eval(t, PAGE_SCRIPT);
      }
   }

   /** Before the first video: YouTube's cookie question answered (only the needed cookies), the player made full-page. */
   private static void prepare(BrowserHost.Tab t) {
      for (String domain : new String[]{".youtube.com", ".google.com"}) {
         JsonObject c = new JsonObject();
         c.addProperty("name", "SOCS");
         c.addProperty("value", "CAI");
         c.addProperty("domain", domain);
         c.addProperty("path", "/");
         c.addProperty("secure", true);
         c.addProperty("expires", System.currentTimeMillis() / 1000L + 180L * 24L * 3600L);
         BrowserHost.command(t, "Network.setCookie", c);
      }

      JsonObject s = new JsonObject();
      s.addProperty("source", PAGE_SCRIPT);
      BrowserHost.command(t, "Page.addScriptToEvaluateOnNewDocument", s);
   }

   /** The page went to another video by itself (the host clicked a suggestion): no reload for it. */
   static void followed(String url) {
      loaded = url;
   }

   static boolean ready() {
      return texture() != null;
   }

   /** The newest picture of the video (render thread), or null. */
   static Identifier texture() {
      BrowserHost.Tab t = tab();
      return t == null ? null : BrowserHost.texture(t);
   }

   private static void forget() {
      tabId = null;
      prepared = null;
      before = null;
      loaded = "";
      askedAt = 0L;
   }

   static void close() {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.close(t);
      }

      forget();
   }

   /** Runs JavaScript on the page (play, pause, jump to a time in the video). */
   static void js(String code) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.eval(t, code);
      }
   }

   /** Runs JavaScript on the page and gives back its value ("" when there is no page). */
   static CompletableFuture<String> query(String code) {
      BrowserHost.Tab t = tab();
      return t == null ? CompletableFuture.completedFuture("") : BrowserHost.evalValue(t, code);
   }

   static void click(int x, int y, int button) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.mouse(t, "mouseMoved", x, y, -1, 0);
         BrowserHost.mouse(t, "mousePressed", x, y, button, 1);
         BrowserHost.mouse(t, "mouseReleased", x, y, button, 1);
      }
   }

   static void mouseMove(int x, int y) {
      BrowserHost.Tab t = tab();
      if (t != null) {
         BrowserHost.mouse(t, "mouseMoved", x, y, -1, 0);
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
