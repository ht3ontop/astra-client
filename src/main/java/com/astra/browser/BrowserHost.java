package com.astra.browser;

import com.astra.AstraClient;
import com.astra.Effects;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Astra Browser: your own Chrome / Edge runs invisibly (its own profile) and Astra shows what it draws.
 * Talks to it over the DevTools protocol on a local port (screencast frames in, mouse and keys out).
 * Everything here is thread-safe; textures are only touched on the render thread ({@link #texture}).
 */
public final class BrowserHost {
   /** One page. */
   public static final class Tab {
      final String id;
      final int n;
      volatile String url = "";
      volatile String title = "New tab";
      volatile boolean loading;
      volatile boolean alive = true;
      WebSocket ws;
      private final StringBuilder buf = new StringBuilder();
      final AtomicReference<NativeImage> pending = new AtomicReference<>();
      DynamicTexture tex;
      Identifier texId;
      int texW;
      int texH;

      Tab(String id, int n) {
         this.id = id;
         this.n = n;
      }

      public String url() {
         return this.url;
      }

      public String title() {
         return this.title.isEmpty() ? this.url : this.title;
      }

      public boolean loading() {
         return this.loading;
      }
   }

   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3L)).build();
   private static final List<Tab> TABS = new CopyOnWriteArrayList<>();
   private static final List<String> QUEUE = new CopyOnWriteArrayList<>();
   private static final List<Tab> TRASH = new CopyOnWriteArrayList<>();
   private static volatile Tab active;
   private static Process proc;
   private static int port;
   private static volatile boolean starting;
   private static volatile boolean ready;
   private static volatile String error;
   private static int counter;
   private static int vw = 960;
   private static int vh = 540;
   private static Thread poller;
   private static boolean hooked;
   /** The browser's own user agent without "Headless" (sites like YouTube treat a headless browser as a bot). */
   private static volatile String userAgent;
   private static final java.util.Map<Integer, java.util.concurrent.CompletableFuture<JsonObject>> WAITING = new java.util.concurrent.ConcurrentHashMap<>();

   private BrowserHost() {
   }

   // --- state --------------------------------------------------------------------------------------

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase().contains("win");
   }

   public static List<Tab> tabs() {
      return TABS;
   }

   public static Tab active() {
      return active;
   }

   public static boolean running() {
      return ready && proc != null && proc.isAlive();
   }

   public static boolean starting() {
      return starting;
   }

   public static String error() {
      return error;
   }

   public static int viewW() {
      return vw;
   }

   public static int viewH() {
      return vh;
   }

   private static Path chrome() {
      String[] roots = {System.getenv("ProgramFiles"), System.getenv("ProgramFiles(x86)"), System.getenv("LOCALAPPDATA")};
      String[] rel = {"Google\\Chrome\\Application\\chrome.exe", "Microsoft\\Edge\\Application\\msedge.exe", "BraveSoftware\\Brave-Browser\\Application\\brave.exe"};
      for (String r : rel) {
         for (String root : roots) {
            if (root != null) {
               Path p = Path.of(root, r);
               if (Files.isRegularFile(p)) {
                  return p;
               }
            }
         }
      }

      return null;
   }

   // --- start / stop -------------------------------------------------------------------------------

   /** Starts Chrome in the background if it is not running; the first tab opens when it is ready. */
   public static synchronized void ensureStarted() {
      if (starting || running() || !supported()) {
         if (!supported()) {
            error = "The Astra Browser works on Windows only.";
         }

         return;
      }

      Path exe = chrome();
      if (exe == null) {
         error = "No Chrome, Edge or Brave found. Install one of them to use the Astra Browser.";
         return;
      }

      error = null;
      starting = true;
      Thread t = new Thread(() -> launch(exe), "Astra Browser start");
      t.setDaemon(true);
      t.start();
   }

   private static void launch(Path exe) {
      try {
         try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            port = s.getLocalPort();
         }

         Path profile = FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("browser-profile");
         Files.createDirectories(profile);
         // The user's own Chrome / Edge / Brave, without a window (Astra draws the page in game), on its own
         // profile, steered over the local DevTools port. No "--remote-allow-origins": Astra's connection
         // sends no Origin, so web pages can't reach that port.
         List<String> cmd = new ArrayList<>(List.of(
            exe.toString(), "--headless=new", "--remote-debugging-port=" + port, "--user-data-dir=" + profile,
            "--no-first-run", "--no-default-browser-check", "--disable-extensions", "--disable-background-networking",
            "--disable-features=Translate", "--hide-scrollbars", "--window-size=" + vw + "," + vh));
         if (!Effects.browserAudio) {
            cmd.add("--mute-audio");
         }

         // videos (Watch Together, YouTube) start with sound without a click first
         cmd.add("--autoplay-policy=no-user-gesture-required");

         cmd.add("about:blank");
         if (!hooked) {
            hooked = true;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
               Process p = proc;
               if (p != null) {
                  p.descendants().forEach(ProcessHandle::destroyForcibly);
                  p.destroyForcibly();
               }
            }));
         }

         proc = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
         String listJson = null;
         for (int i = 0; i < 60 && proc.isAlive(); i++) {
            try {
               listJson = get("/json/list");
               if (listJson != null && listJson.contains("webSocketDebuggerUrl")) {
                  break;
               }
            } catch (Exception e) {
               // not up yet
            }

            Thread.sleep(250L);
         }

         if (listJson == null || !proc.isAlive()) {
            error = "The browser did not start.";
            starting = false;
            return;
         }

         try {
            JsonObject v = JsonParser.parseString(get("/json/version")).getAsJsonObject();
            String ua = str(v, "User-Agent");
            userAgent = ua.isEmpty() ? null : ua.replace("HeadlessChrome", "Chrome");
         } catch (Exception e) {
            userAgent = null;
         }

         ready = true;
         // The tab Chrome opened by itself becomes the first one.
         JsonArray arr = JsonParser.parseString(listJson).getAsJsonArray();
         for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            if ("page".equals(str(o, "type"))) {
               adopt(o);
               break;
            }
         }

         String first = QUEUE.isEmpty() ? Effects.browserHome : QUEUE.remove(0);
         Tab t0 = active;
         if (t0 != null) {
            send(t0, "Page.navigate", obj("url", first));
         } else {
            newTab(first);
         }

         for (String u : new ArrayList<>(QUEUE)) {
            newTab(u);
         }

         QUEUE.clear();
         startPoller();
      } catch (Exception e) {
         error = "The browser could not start: " + e.getMessage();
         AstraClient.LOGGER.info("Astra Browser: {}", e.toString());
      } finally {
         starting = false;
      }
   }

   private static void startPoller() {
      poller = new Thread(() -> {
         while (ready && proc != null && proc.isAlive()) {
            try {
               sync(get("/json/list"));
               Thread.sleep(1000L);
            } catch (InterruptedException e) {
               return;
            } catch (Exception e) {
               // keep going
            }
         }

         if (ready) {
            ready = false;
            error = "The browser was closed.";
         }
      }, "Astra Browser sync");
      poller.setDaemon(true);
      poller.start();
   }

   /** Titles and addresses of the pages, new pages opened by links (pop-ups) and closed ones. */
   private static void sync(String json) {
      JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
      List<String> ids = new ArrayList<>();
      for (JsonElement el : arr) {
         JsonObject o = el.getAsJsonObject();
         if (!"page".equals(str(o, "type"))) {
            continue;
         }

         String id = str(o, "id");
         ids.add(id);
         Tab t = byId(id);
         if (t == null) {
            if (!str(o, "url").startsWith("devtools://")) {
               adopt(o);
            }
         } else {
            t.title = str(o, "title");
            if (!str(o, "url").isEmpty()) {
               t.url = str(o, "url");
            }
         }
      }

      for (Tab t : TABS) {
         if (!ids.contains(t.id)) {
            drop(t);
         }
      }
   }

   private static Tab byId(String id) {
      for (Tab t : TABS) {
         if (t.id.equals(id)) {
            return t;
         }
      }

      return null;
   }

   /** Takes over a page that exists in Chrome. */
   private static void adopt(JsonObject o) {
      Tab t = new Tab(str(o, "id"), ++counter);
      t.url = str(o, "url");
      t.title = str(o, "title");
      TABS.add(t);
      try {
         t.ws = HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(5L)).buildAsync(URI.create(str(o, "webSocketDebuggerUrl")), new Listener(t)).join();
      } catch (Exception e) {
         TABS.remove(t);
         return;
      }

      send(t, "Page.enable", new JsonObject());
      if (userAgent != null) {
         send(t, "Emulation.setUserAgentOverride", obj("userAgent", userAgent));
      }

      setDownloads(t);
      if (active == null) {
         setActive(t);
      } else {
         // A page opened by a link: it comes to the front.
         setActive(t);
      }
   }

   private static void setDownloads(Tab t) {
      JsonObject p = new JsonObject();
      if (Effects.browserDownloads) {
         p.addProperty("behavior", "allow");
         try {
            Path dir = FabricLoader.getInstance().getGameDir().resolve("downloads");
            Files.createDirectories(dir);
            p.addProperty("downloadPath", dir.toString());
         } catch (Exception e) {
            p.addProperty("behavior", "deny");
         }
      } else {
         p.addProperty("behavior", "deny");
      }

      send(t, "Browser.setDownloadBehavior", p);
   }

   /** Applies a changed downloads setting to every page. */
   public static void downloadsChanged() {
      for (Tab t : TABS) {
         setDownloads(t);
      }
   }

   public static synchronized void stop() {
      ready = false;
      starting = false;
      for (Tab t : TABS) {
         closeSocket(t);
         TRASH.add(t);
      }

      TABS.clear();
      active = null;
      if (proc != null) {
         proc.descendants().forEach(ProcessHandle::destroyForcibly);
         proc.destroyForcibly();
         proc = null;
      }
   }

   /** Restarts with the same pages (the sound setting is a start-up option of the browser). */
   public static void restart() {
      List<String> urls = new ArrayList<>();
      for (Tab t : TABS) {
         urls.add(t.url);
      }

      stop();
      QUEUE.addAll(urls);
      if (!QUEUE.isEmpty()) {
         ensureStarted();
      }
   }

   // --- tabs ---------------------------------------------------------------------------------------

   /** Opens a page in a new tab (starts the browser first if needed). */
   public static void open(String url) {
      if (!running()) {
         QUEUE.add(url);
         ensureStarted();
         return;
      }

      Thread t = new Thread(() -> newTab(url), "Astra Browser tab");
      t.setDaemon(true);
      t.start();
   }

   /** Makes sure there is a browser with at least one page (when the screen opens). */
   public static void ensureTab() {
      if (!running()) {
         if (!starting && QUEUE.isEmpty()) {
            QUEUE.add(Effects.browserHome);
         }

         ensureStarted();
      } else if (TABS.isEmpty()) {
         open(Effects.browserHome);
      }
   }

   private static void newTab(String url) {
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/json/new?" + java.net.URLEncoder.encode(url, java.nio.charset.StandardCharsets.UTF_8)))
            .PUT(HttpRequest.BodyPublishers.noBody()).timeout(Duration.ofSeconds(5L)).build();
         String body = HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body();
         JsonObject o = JsonParser.parseString(body).getAsJsonObject();
         if (byId(str(o, "id")) == null) {
            adopt(o);
         }
      } catch (Exception e) {
         AstraClient.LOGGER.info("Astra Browser: new tab failed: {}", e.toString());
      }
   }

   public static void setActive(Tab t) {
      Tab old = active;
      if (old == t) {
         return;
      }

      if (old != null) {
         send(old, "Page.stopScreencast", new JsonObject());
      }

      active = t;
      if (t != null) {
         send(t, "Emulation.setDeviceMetricsOverride", metrics());
         startCast(t);
         async("/json/activate/" + t.id);
      }
   }

   public static void close(Tab t) {
      int i = TABS.indexOf(t);
      async("/json/close/" + t.id);
      drop(t);
      if (TABS.isEmpty()) {
         open(Effects.browserHome);
      } else if (active == null) {
         setActive(TABS.get(Math.max(0, Math.min(i, TABS.size() - 1))));
      }
   }

   private static void drop(Tab t) {
      if (TABS.remove(t)) {
         closeSocket(t);
         TRASH.add(t);
         if (active == t) {
            active = null;
            if (!TABS.isEmpty()) {
               setActive(TABS.get(TABS.size() - 1));
            }
         }
      }
   }

   private static void closeSocket(Tab t) {
      t.alive = false;
      if (t.ws != null) {
         try {
            t.ws.abort();
         } catch (Exception e) {
            // gone already
         }
      }
   }

   private static JsonObject metrics() {
      JsonObject p = new JsonObject();
      p.addProperty("width", vw);
      p.addProperty("height", vh);
      p.addProperty("deviceScaleFactor", 1);
      p.addProperty("mobile", false);
      return p;
   }

   private static void startCast(Tab t) {
      JsonObject p = new JsonObject();
      p.addProperty("format", "jpeg");
      p.addProperty("quality", 70);
      p.addProperty("maxWidth", vw);
      p.addProperty("maxHeight", vh);
      p.addProperty("everyNthFrame", 1);
      send(t, "Page.startScreencast", p);
   }

   /** The size of the area the page is drawn in (real pixels). */
   public static void viewport(int w, int h) {
      // Too big a window: smaller page, same shape (so the picture is never stretched).
      double k = Math.min(1.0, Math.min(1920.0 / Math.max(1, w), 1200.0 / Math.max(1, h)));
      w = Math.max(320, (int)(w * k));
      h = Math.max(200, (int)(h * k));
      if (w == vw && h == vh) {
         return;
      }

      vw = w;
      vh = h;
      for (Tab t : TABS) {
         send(t, "Emulation.setDeviceMetricsOverride", metrics());
      }

      Tab a = active;
      if (a != null) {
         send(a, "Page.stopScreencast", new JsonObject());
         startCast(a);
      }
   }

   // --- navigation and input -----------------------------------------------------------------------

   public static void navigate(Tab t, String input) {
      send(t, "Page.navigate", obj("url", fix(input)));
   }

   /** Runs JavaScript on the page. */
   public static void eval(Tab t, String js) {
      send(t, "Runtime.evaluate", obj("expression", js));
   }

   /** The page's DevTools connection is open (commands sent before that are lost). */
   public static boolean connected(Tab t) {
      return t != null && t.ws != null && t.alive;
   }

   /** Any DevTools command on this page (cookies, scripts for new documents...). */
   public static void command(Tab t, String method, JsonObject params) {
      send(t, method, params);
   }

   /** A DevTools command whose answer is needed: completes with its "result" (fails after 5 s or when the page is gone). */
   public static java.util.concurrent.CompletableFuture<JsonObject> request(Tab t, String method, JsonObject params) {
      java.util.concurrent.CompletableFuture<JsonObject> f = new java.util.concurrent.CompletableFuture<>();
      int id = send(t, method, params);
      if (id < 0) {
         f.completeExceptionally(new IllegalStateException("the page is gone"));
         return f;
      }

      WAITING.put(id, f);
      f.orTimeout(5L, java.util.concurrent.TimeUnit.SECONDS).whenComplete((r, e) -> WAITING.remove(id));
      return f;
   }

   /** Runs JavaScript on the page and gives back its value as text ("" for none). */
   public static java.util.concurrent.CompletableFuture<String> evalValue(Tab t, String js) {
      JsonObject p = obj("expression", js);
      p.addProperty("returnByValue", true);
      return request(t, "Runtime.evaluate", p).thenApply(r -> {
         JsonObject res = r.has("result") && r.get("result").isJsonObject() ? r.getAsJsonObject("result") : null;
         return res == null || !res.has("value") || res.get("value").isJsonNull() ? "" : res.get("value").getAsString();
      });
   }

   /** The tab with this id (null when it is gone). */
   public static Tab tab(String id) {
      for (Tab t : TABS) {
         if (t.id.equals(id)) {
            return t;
         }
      }

      return null;
   }

   public static String id(Tab t) {
      return t.id;
   }

   public static void back(Tab t) {
      send(t, "Runtime.evaluate", obj("expression", "history.back()"));
   }

   public static void forward(Tab t) {
      send(t, "Runtime.evaluate", obj("expression", "history.forward()"));
   }

   public static void reload(Tab t) {
      send(t, t.loading ? "Page.stopLoading" : "Page.reload", new JsonObject());
   }

   /** What you typed in the address bar: an address, or a search. */
   public static String fix(String in) {
      String s = in.trim();
      if (s.isEmpty()) {
         return "about:blank";
      }

      if (s.matches("(?i)^[a-z][a-z0-9+.-]*:.*") && !s.matches("(?i)^[^/ ]+:\\d+.*")) {
         return s;
      }

      boolean looksLikeHost = !s.contains(" ") && (s.contains(".") || s.startsWith("localhost"));
      if (looksLikeHost) {
         return "https://" + s;
      }

      return "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
   }

   public static void mouse(Tab t, String type, int x, int y, int button, int clicks) {
      JsonObject p = new JsonObject();
      p.addProperty("type", type);
      p.addProperty("x", x);
      p.addProperty("y", y);
      p.addProperty("button", button == 0 ? "left" : button == 1 ? "right" : button == 2 ? "middle" : "none");
      p.addProperty("buttons", type.equals("mouseReleased") ? 0 : button == 0 ? 1 : button == 1 ? 2 : button == 2 ? 4 : 0);
      p.addProperty("clickCount", clicks);
      send(t, "Input.dispatchMouseEvent", p);
   }

   public static void wheel(Tab t, int x, int y, double dx, double dy) {
      JsonObject p = new JsonObject();
      p.addProperty("type", "mouseWheel");
      p.addProperty("x", x);
      p.addProperty("y", y);
      p.addProperty("deltaX", dx);
      p.addProperty("deltaY", dy);
      send(t, "Input.dispatchMouseEvent", p);
   }

   /** A key that is not text (arrows, backspace, enter...), or a shortcut. text = what Enter and Tab type. */
   public static void key(Tab t, boolean down, int vk, String code, String text, int modifiers, String command) {
      JsonObject p = new JsonObject();
      p.addProperty("type", down ? (text != null && !text.isEmpty() ? "keyDown" : "rawKeyDown") : "keyUp");
      p.addProperty("windowsVirtualKeyCode", vk);
      p.addProperty("nativeVirtualKeyCode", vk);
      p.addProperty("code", code);
      p.addProperty("modifiers", modifiers);
      if (down && text != null && !text.isEmpty()) {
         p.addProperty("text", text);
      }

      if (down && command != null) {
         JsonArray c = new JsonArray();
         c.add(command);
         p.add("commands", c);
      }

      send(t, "Input.dispatchKeyEvent", p);
   }

   public static void typed(Tab t, String text) {
      JsonObject p = new JsonObject();
      p.addProperty("type", "char");
      p.addProperty("text", text);
      send(t, "Input.dispatchKeyEvent", p);
   }

   public static void paste(Tab t, String text) {
      send(t, "Input.insertText", obj("text", text));
   }

   // --- bookmarks ----------------------------------------------------------------------------------

   public static List<String[]> bookmarks() {
      List<String[]> out = new ArrayList<>();
      for (String line : Effects.browserBookmarks.split("\n")) {
         String[] p = line.split("\t", 2);
         if (p.length == 2 && !p[1].isBlank()) {
            out.add(p);
         }
      }

      return out;
   }

   public static boolean bookmarked(String url) {
      return bookmarks().stream().anyMatch(b -> b[1].equals(url));
   }

   public static void toggleBookmark(String title, String url) {
      List<String[]> all = bookmarks();
      if (!all.removeIf(b -> b[1].equals(url)) && !url.isBlank() && !url.startsWith("about:")) {
         all.add(new String[]{title.replace('\t', ' ').replace('\n', ' '), url});
      }

      StringBuilder sb = new StringBuilder();
      for (String[] b : all) {
         sb.append(b[0]).append('\t').append(b[1]).append('\n');
      }

      Effects.browserBookmarks = sb.toString().stripTrailing();
      Effects.save();
   }

   // --- textures (render thread) -------------------------------------------------------------------

   /** The newest picture of this page as a texture, or null while there is none. */
   public static Identifier texture(Tab t) {
      NativeImage img = t.pending.getAndSet(null);
      Minecraft mc = Minecraft.getInstance();
      if (img != null) {
         if (t.tex == null || t.texW != img.getWidth() || t.texH != img.getHeight()) {
            if (t.tex != null) {
               mc.getTextureManager().release(t.texId);
            }

            t.texW = img.getWidth();
            t.texH = img.getHeight();
            t.tex = com.astra.compat.Gui.dynamicTexture("Astra Browser " + t.n, img);
            t.texId = Identifier.fromNamespaceAndPath("astra", "browser/tab" + t.n + "_" + System.nanoTime());
            mc.getTextureManager().register(t.texId, t.tex);
         } else {
            t.tex.getPixels().copyFrom(img);
            img.close();
            t.tex.upload();
         }
      }

      return t.tex == null ? null : t.texId;
   }

   /** Every client tick: frees the textures of closed pages. */
   public static void tick() {
      if (TRASH.isEmpty()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      for (Tab t : new ArrayList<>(TRASH)) {
         TRASH.remove(t);
         NativeImage p = t.pending.getAndSet(null);
         if (p != null) {
            p.close();
         }

         if (t.tex != null) {
            mc.getTextureManager().release(t.texId);
            t.tex = null;
         }
      }
   }

   // --- plumbing -----------------------------------------------------------------------------------

   private static String str(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   private static JsonObject obj(String k, String v) {
      JsonObject o = new JsonObject();
      o.addProperty(k, v);
      return o;
   }

   private static String get(String path) throws Exception {
      return HTTP.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(3L)).build(), HttpResponse.BodyHandlers.ofString()).body();
   }

   private static void async(String path) {
      HTTP.sendAsync(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(3L)).build(), HttpResponse.BodyHandlers.discarding());
   }

   private static int ids;

   private static int send(Tab t, String method, JsonObject params) {
      WebSocket ws = t.ws;
      if (ws == null || !t.alive) {
         return -1;
      }

      JsonObject m = new JsonObject();
      int id;
      synchronized (BrowserHost.class) {
         id = ++ids;
      }

      m.addProperty("id", id);

      m.addProperty("method", method);
      m.add("params", params);
      try {
         // one message at a time on a socket (several threads send)
         synchronized (t) {
            ws.sendText(m.toString(), true).join();
         }
      } catch (Exception e) {
         // the page is gone
         lastError = method + ": " + e;
         return -1;
      }

      return id;
   }

   /** Messages from one page. */
   private static final class Listener implements WebSocket.Listener {
      private final Tab tab;

      Listener(Tab tab) {
         this.tab = tab;
      }

      @Override
      public void onOpen(WebSocket ws) {
         ws.request(1L);
      }

      @Override
      public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
         this.tab.buf.append(data);
         if (last) {
            String msg = this.tab.buf.toString();
            this.tab.buf.setLength(0);
            received++;
            try {
               handle(this.tab, JsonParser.parseString(msg).getAsJsonObject());
            } catch (Exception e) {
               // a message we do not need
            }
         }

         ws.request(1L);
         return null;
      }

      @Override
      public CompletionStage<?> onClose(WebSocket ws, int status, String reason) {
         this.tab.alive = false;
         return null;
      }

      @Override
      public void onError(WebSocket ws, Throwable error) {
         this.tab.alive = false;
      }
   }

   private static volatile int frames;
   private static volatile int received;
   private static volatile String lastError = "";

   /** For tests and bug reports: what the browser is doing. */
   public static String debug() {
      StringBuilder sb = new StringBuilder("running=" + running() + " starting=" + starting + " error=" + error + " frames=" + frames + " received=" + received + " lastError=" + lastError + " active=" + (active == null ? "-" : active.id));
      for (Tab t : TABS) {
         sb.append(" | ").append(t.id, 0, Math.min(6, t.id.length())).append(' ').append(t.url).append(" alive=").append(t.alive).append(" tex=").append(t.tex != null);
      }

      return sb.toString();
   }

   private static void handle(Tab t, JsonObject m) {
      if (m.has("id") && !m.has("method")) {
         if (m.has("error")) {
            lastError = m.get("error").toString();
         }

         java.util.concurrent.CompletableFuture<JsonObject> f = WAITING.remove(m.get("id").getAsInt());
         if (f != null) {
            if (m.has("error")) {
               f.completeExceptionally(new IllegalStateException(m.get("error").toString()));
            } else {
               f.complete(m.has("result") && m.get("result").isJsonObject() ? m.getAsJsonObject("result") : new JsonObject());
            }
         }

         return;
      }

      if (!m.has("method")) {
         return;
      }

      String method = m.get("method").getAsString();
      JsonObject p = m.has("params") ? m.getAsJsonObject("params") : new JsonObject();
      switch (method) {
         case "Page.screencastFrame" -> {
            frames++;
            JsonObject ack = new JsonObject();
            ack.addProperty("sessionId", p.get("sessionId").getAsInt());
            send(t, "Page.screencastFrameAck", ack);
            NativeImage img = decode(Base64.getDecoder().decode(p.get("data").getAsString()));
            if (img != null) {
               NativeImage old = t.pending.getAndSet(img);
               if (old != null) {
                  old.close();
               }
            }
         }
         case "Page.frameStartedLoading" -> t.loading = true;
         case "Page.frameStoppedLoading" -> t.loading = false;
         case "Page.frameNavigated" -> {
            JsonObject frame = p.getAsJsonObject("frame");
            if (frame != null && !frame.has("parentId") && frame.has("url")) {
               t.url = frame.get("url").getAsString();
            }
         }
         default -> {
         }
      }
   }

   private static NativeImage decode(byte[] jpeg) {
      try {
         java.awt.image.BufferedImage bi = javax.imageio.ImageIO.read(new ByteArrayInputStream(jpeg));
         if (bi == null) {
            return null;
         }

         int w = bi.getWidth();
         int h = bi.getHeight();
         NativeImage img = new NativeImage(w, h, false);
         int[] row = new int[w];
         for (int y = 0; y < h; y++) {
            bi.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
               com.astra.compat.Gui.setPx(img, x, y, 0xFF000000 | row[x]);
            }
         }

         return img;
      } catch (Throwable e) {
         if (!decodeFailed) {
            decodeFailed = true;
            AstraClient.LOGGER.info("Astra Browser: could not read a frame: {}", e.toString());
         }

         return null;
      }
   }

   private static boolean decodeFailed;
}
