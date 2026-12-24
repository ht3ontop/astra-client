package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Watch Together: YouTube, Twitch or any page, watched in sync with friends. The host starts a
 * session and gets a code; others type the code and see the same video, kept in time with the
 * host (play, pause, position). The picture is a window on your screen (move and resize it with the
 * mouse while the chat is open), a preview in the menu, and, like a projector, a screen on a wall in
 * the world that everyone in the session sees (only them: it is drawn by Astra, nothing is placed in the world).
 * Plays in Astra's own browser (the Chrome or Edge on your PC), no extra mod.
 */
public final class WatchTogether {
   public static final int BROWSER_W = 1280;
   public static final int BROWSER_H = 720;
   public static final int MAX_W = 32;
   public static final int MAX_H = 18;
   private static String code = "";
   private static boolean host;
   private static String hostId = "";
   private static String url = "";
   private static boolean playing;
   private static double time;
   private static long timeAt;
   private static long lastPoll;
   private static long lastPush;
   private static boolean busy;
   private static String status = "";
   private static String note = "";
   private static boolean pageMuted;
   private static float volumeSent = -1.0F;
   private static int volumeTick;
   // Window on the screen (GUI pixels; -1 = default spot).
   public static int winX = -1;
   public static int winY = -1;
   public static int winW = 220;
   public static boolean shown = true;
   private static int drag; // 1 = moving, 2 = resizing
   private static double dragDX;
   private static double dragDY;

   /** The screen on a wall: the block looked at, the side of it, the size in blocks, and the world it is in. */
   public record Wall(BlockPos pos, Direction face, int w, int h, String world, String dim) {
      JsonObject json() {
         JsonObject o = new JsonObject();
         o.addProperty("x", this.pos.getX());
         o.addProperty("y", this.pos.getY());
         o.addProperty("z", this.pos.getZ());
         o.addProperty("face", this.face.getName());
         o.addProperty("w", this.w);
         o.addProperty("h", this.h);
         o.addProperty("world", this.world);
         o.addProperty("dim", this.dim);
         return o;
      }

      static Wall of(JsonElement e) {
         if (e == null || !e.isJsonObject()) {
            return null;
         }

         try {
            JsonObject o = e.getAsJsonObject();
            Direction f = Direction.byName(o.get("face").getAsString());
            if (f == null || f.getAxis() == Direction.Axis.Y) {
               return null;
            }

            return new Wall(new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()), f,
               Math.max(1, Math.min(MAX_W, o.get("w").getAsInt())), Math.max(1, Math.min(MAX_H, o.get("h").getAsInt())),
               o.has("world") ? o.get("world").getAsString() : "", o.has("dim") ? o.get("dim").getAsString() : "");
         } catch (RuntimeException ex) {
            return null;
         }
      }

      Wall size(int nw, int nh) {
         return new Wall(this.pos, this.face, Math.max(1, Math.min(MAX_W, nw)), Math.max(1, Math.min(MAX_H, nh)), this.world, this.dim);
      }
   }

   private static Wall wall;
   /** Size picked for the next screen (and shown while none is placed). */
   public static int wallW = 8;
   public static int wallH = 5;
   /** This player turned the wall screen off for themselves (the window shows instead). */
   public static boolean wallHidden;

   private WatchTogether() {
   }

   /** Game test: the panel as host or viewer of a session (no backend, no picture); "" ends it. */
   public static void sessionForTest(String c, boolean asHost) {
      code = c;
      host = asHost;
   }

   public static boolean available() {
      // Astra's own browser (Chrome or Edge on the PC): no extra mod
      return com.astra.browser.BrowserHost.supported();
   }

   public static boolean active() {
      return !code.isEmpty();
   }

   public static String code() {
      return code;
   }

   public static boolean host() {
      return host;
   }

   public static boolean playing() {
      return playing;
   }

   /** What is happening ("" = all fine); errors start with ✖. */
   public static String status() {
      return status;
   }

   /** A hint about the video (no sound, a site that blocks its picture...), or "". */
   public static String note() {
      return note;
   }

   public static Wall wall() {
      return wall;
   }

   /** The wall screen is in the world this player is in now (and they didn't turn it off). */
   public static boolean inWorld() {
      return wall != null && !wallHidden && here(wall);
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(WatchTogether::renderWorld);
   }

   /** Where the video is now, in seconds. */
   public static double now() {
      return time + (playing ? (System.currentTimeMillis() - timeAt) / 1000.0 : 0.0);
   }

   /** The picture of the video right now (render thread), or null while there is none. */
   public static net.minecraft.resources.Identifier frame() {
      return active() && available() ? WatchBrowser.texture() : null;
   }

   // --- urls ------------------------------------------------------------------------------------------

   private static final Pattern YT = Pattern.compile("(?:youtube(?:-nocookie)?\\.com/(?:watch\\?(?:.*&)?v=|shorts/|live/|embed/)|youtu\\.be/)([A-Za-z0-9_-]{6,20})");
   private static final Pattern TWITCH = Pattern.compile("twitch\\.tv/([A-Za-z0-9_]{2,30})");
   private static final String[] DRM = {"netflix.", "disneyplus.", "primevideo.", "amazon.", "hulu.", "max.com", "hbomax.", "paramountplus.",
      "crunchyroll.", "dazn.", "joyn.", "rtlplus.", "wowtv.", "sky.", "tv.apple.", "spotify.", "peacocktv.", "magentatv."};

   /**
    * YouTube links become the video's own page (the embedded player refuses to play without a site around it,
    * "error 153"); the page is shown as just the player. Twitch becomes its plain player; others stay as they are.
    */
   static String playerUrl(String link) {
      Matcher m = YT.matcher(link);
      if (m.find()) {
         return "https://www.youtube.com/watch?v=" + m.group(1);
      }

      m = TWITCH.matcher(link);
      if (m.find() && !link.contains("player.twitch.tv")) {
         return "https://player.twitch.tv/?channel=" + m.group(1) + "&parent=twitch.tv&autoplay=true&muted=false";
      }

      return link.startsWith("http") ? link : "https://" + link;
   }

   /** The video id of a YouTube link, or null. */
   static String youtubeId(String link) {
      Matcher m = YT.matcher(link == null ? "" : link);
      return m.find() ? m.group(1) : null;
   }

   /** A site that protects its videos (Netflix...): the browser only gets black pictures from it. */
   static boolean drm(String link) {
      String l = link.toLowerCase(Locale.ROOT).replaceFirst("^https?://(www\\.)?", "");
      int slash = l.indexOf('/');
      String hostPart = slash < 0 ? l : l.substring(0, slash);
      for (String d : DRM) {
         if (hostPart.startsWith(d) || hostPart.contains("." + d)) {
            return true;
         }
      }

      return false;
   }

   // --- sessions --------------------------------------------------------------------------------------

   public static void start(String link) {
      if (!available()) {
         status = "✖ Watch Together works on Windows only";
         return;
      }

      JsonObject b = new JsonObject();
      b.addProperty("url", playerUrl(link.trim()));
      status = "Starting…";
      Shop.call("/api/watch/create", b).whenComplete((o, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            status = "✖ " + reason(e);
            return;
         }

         code = o.get("code").getAsString();
         host = true;
         wall = null;
         url = "";
         apply(o);
         lastPush = System.currentTimeMillis();
         status = "";
      }));
   }

   public static void join(String c) {
      if (!available()) {
         status = "✖ Watch Together works on Windows only";
         return;
      }

      String want = c.trim().toUpperCase(Locale.ROOT).replace(" ", "");
      JsonObject b = new JsonObject();
      b.addProperty("code", want);
      status = "Joining…";
      Shop.call("/api/watch/state", b).whenComplete((o, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            status = "✖ " + reason(e);
            return;
         }

         code = want;
         host = false;
         url = "";
         apply(o);
         status = "";
      }));
   }

   public static void leave() {
      if (active()) {
         JsonObject b = new JsonObject();
         b.addProperty("code", code);
         Shop.call("/api/watch/leave", b);
      }

      code = "";
      host = false;
      hostId = "";
      url = "";
      wall = null;
      note = "";
      volumeSent = -1.0F;
      if (available()) {
         WatchBrowser.close();
      }
   }

   /** The name of the host ("" for yourself or before the first answer). */
   private static String hostName = "";

   public static String hostName() {
      return hostName;
   }

   // Host controls.
   public static void setPlaying(boolean on) {
      time = now();
      timeAt = System.currentTimeMillis();
      playing = on;
      control(true);
      push();
   }

   public static void seek(double seconds) {
      time = Math.max(0.0, seconds);
      timeAt = System.currentTimeMillis();
      control(true);
      push();
   }

   public static void changeUrl(String link) {
      url = playerUrl(link.trim());
      time = 0.0;
      timeAt = System.currentTimeMillis();
      playing = true;
      push();
   }

   private static void push() {
      if (!host || !active()) {
         return;
      }

      lastPush = System.currentTimeMillis();
      JsonObject b = new JsonObject();
      b.addProperty("code", code);
      b.addProperty("url", url);
      b.addProperty("playing", playing);
      b.addProperty("time", now());
      b.add("screen", wall == null ? JsonNull.INSTANCE : wall.json());
      Shop.call("/api/watch/update", b);
   }

   private static void apply(JsonObject o) {
      String u = o.get("url").getAsString();
      boolean p = o.get("playing").getAsBoolean();
      double t = o.get("time").getAsDouble() + (p ? Math.max(0.0, o.get("server_now").getAsDouble() - o.get("at").getAsDouble()) : 0.0);
      boolean jump = Math.abs(t - now()) > 1.5 || p != playing || !u.equals(url);
      url = u;
      playing = p;
      time = t;
      timeAt = System.currentTimeMillis();
      hostName = o.has("host") ? o.get("host").getAsString() : "";
      hostId = o.has("host_id") ? o.get("host_id").getAsString() : "";
      if (!host && o.has("screen")) {
         wall = Wall.of(o.get("screen"));
      }

      note = drm(url) ? "Netflix, Disney+, Prime Video and other paid streaming sites protect their videos: the picture stays black here." : "";
      if (jump) {
         control(false);
      }
   }

   /**
    * Tells the video on the page to play/pause at the right time. Small differences are left alone (a jump
    * makes the video load again), and after a jump the video gets a few seconds to catch up.
    */
   private static void control(boolean force) {
      if (!available()) {
         return;
      }

      String t = String.format(Locale.ROOT, "%.2f", now());
      WatchBrowser.js("(function(){var mp=document.getElementById('movie_player');if(mp&&mp.classList.contains('ad-showing'))return;"
         + "var v=document.querySelector('video.html5-main-video')||document.querySelector('video');if(!v)return;"
         + "var t=" + t + ";if(Math.abs(v.currentTime-t)>" + (force ? "0.8" : "2.5") + "&&(" + force + "||!window.__astraJump||Date.now()-window.__astraJump>5000)){"
         + "v.currentTime=t;window.__astraJump=Date.now();}"
         + (playing ? "if(v.paused){var p=v.play();if(p)p.catch(function(){v.muted=true;v.play().catch(function(){});});}" : "if(!v.paused)v.pause();")
         + "})();");
   }

   /** What the page's video is doing: {"v":has video,"t":time,"p":paused,"ad":ad,"m":muted,"h":address}. */
   private static final String READ = "(function(){var mp=document.getElementById('movie_player');"
      + "var v=document.querySelector('video.html5-main-video')||document.querySelector('video');"
      + "return JSON.stringify({v:!!v,t:v?v.currentTime:0,p:v?v.paused:true,m:v?v.muted:false,ad:!!(mp&&mp.classList.contains('ad-showing')),h:location.href});})()";

   /** Every client tick: keeps the browser open on the right page and in time with the host. */
   public static void tick(Minecraft mc) {
      if (!active() || !available()) {
         return;
      }

      WatchBrowser.open(url, BROWSER_W, BROWSER_H);
      status = WatchBrowser.status();
      long now = System.currentTimeMillis();
      if (++volumeTick >= 10) {
         volumeTick = 0;
         volume(mc);
      }

      if (now - lastPoll < 1000L || busy) {
         return;
      }

      lastPoll = now;
      if (host) {
         // The host's page is the truth: when they pause or jump with the player's own controls, everyone follows.
         busy = true;
         WatchBrowser.query(READ).whenComplete((s, e) -> mc.execute(() -> {
            busy = false;
            boolean changed = false;
            if (e == null && s != null && !s.isEmpty() && active() && host) {
               try {
                  JsonObject r = JsonParser.parseString(s).getAsJsonObject();
                  pageMuted = r.get("m").getAsBoolean();
                  String h = r.get("h").getAsString();
                  String id = youtubeId(h);
                  if (id != null && !id.equals(youtubeId(url)) && h.contains("/watch")) {
                     // went to another video on the page itself
                     url = playerUrl(h);
                     WatchBrowser.followed(url);
                     time = 0.0;
                     timeAt = System.currentTimeMillis();
                     changed = true;
                  }

                  if (r.get("v").getAsBoolean() && !r.get("ad").getAsBoolean()) {
                     double pt = r.get("t").getAsDouble();
                     boolean pp = !r.get("p").getAsBoolean();
                     if (Math.abs(pt - now()) > 1.5 || pp != playing) {
                        time = pt;
                        playing = pp;
                        timeAt = System.currentTimeMillis();
                        changed = true;
                     }
                  }
               } catch (RuntimeException ex) {
                  // not a video page
               }
            }

            if (changed || System.currentTimeMillis() - lastPush > 5000L) {
               push();
            }
         }));
      } else {
         busy = true;
         JsonObject b = new JsonObject();
         b.addProperty("code", code);
         Shop.call("/api/watch/state", b).whenComplete((o, e) -> mc.execute(() -> {
            busy = false;
            if (!active() || host) {
               return;
            }

            if (e != null) {
               String why = reason(e);
               leave();
               status = "✖ The session ended (" + why + ")";
            } else {
               apply(o);
               control(false);
            }
         }));
         WatchBrowser.query("(function(){var v=document.querySelector('video');return v&&v.muted?'1':'';})()")
            .whenComplete((s, e) -> pageMuted = "1".equals(s));
      }
   }

   /** The sound gets quieter the further you are from the screen on the wall (and follows the game's master volume). */
   private static void volume(Minecraft mc) {
      float v = mc.options.getSoundSourceVolume(SoundSource.MASTER);
      if (inWorld() && mc.player != null) {
         double d = Math.sqrt(distanceSq(wall, mc.player.getEyePosition()));
         v *= (float)Math.max(0.0, Math.min(1.0, 1.0 - (d - 6.0) / 42.0));
      }

      if (Math.abs(v - volumeSent) < 0.02F && !(v == 0.0F && volumeSent != 0.0F)) {
         return;
      }

      volumeSent = v;
      String vs = String.format(Locale.ROOT, "%.3f", v);
      WatchBrowser.js("(function(){var mp=document.getElementById('movie_player');if(mp&&mp.setVolume){mp.setVolume(Math.round(" + vs
         + "*100));}else{var v=document.querySelector('video');if(v)v.volume=" + vs + ";}})();");
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      return t.getMessage() == null ? "can't reach the Astra website" : t.getMessage();
   }

   /** A short line for the HUD window and the menu: the hint that matters most now ("" = none). */
   public static String hint() {
      if (!status.isEmpty()) {
         return status;
      }

      if (!note.isEmpty()) {
         return note;
      }

      return pageMuted ? "No sound? Click the picture once" : "";
   }

   // --- clicks on the picture ---------------------------------------------------------------------------

   /** A click on the picture at (fx, fy), 0..1 across and down: goes to the page (its play button, the cookie question...). */
   public static void clickPicture(double fx, double fy, int button) {
      if (!active() || !available()) {
         return;
      }

      int bx = (int)Math.max(0, Math.min(WatchBrowser.width() - 1, fx * WatchBrowser.width()));
      int by = (int)Math.max(0, Math.min(WatchBrowser.height() - 1, fy * WatchBrowser.height()));
      WatchBrowser.click(bx, by, button);
      // a click counts as the user's: the sound may now come on
      WatchBrowser.js("(function(){var v=document.querySelector('video');if(v&&v.muted){v.muted=false;}})();");
      volumeSent = -1.0F;
   }

   // --- the window on the screen ------------------------------------------------------------------------

   private static int[] window(int sw, int sh) {
      int w = Math.max(120, Math.min(sw - 8, winW));
      int h = w * 9 / 16;
      int x = winX < 0 ? sw - w - 6 : Math.min(winX, sw - w);
      int y = winY < 0 ? 30 : Math.min(winY, sh - h);
      return new int[]{x, y, w, h};
   }

   /** On the HUD (in game and over the chat); hidden while the screen on the wall is in your world. */
   public static void renderHud(GuiGraphics ctx) {
      if (!active() || !shown || inWorld() || !available()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof com.astra.gui.AstraScreen) {
         // the menu has its own picture
         return;
      }

      int[] r = window(ctx.guiWidth(), ctx.guiHeight());
      ctx.fill(r[0] - 2, r[1] - 12, r[0] + r[2] + 2, r[1] + r[3] + 2, 0xD0101016);
      String head = (host ? "▶ Host · " : "Watching · ") + code + (playing ? "" : "  ❚❚");
      ctx.drawString(mc.font, mc.font.plainSubstrByWidth(head, r[2] - 14), r[0] + 2, r[1] - 10, 0xFFFFFFFF, false);
      picture(ctx, r[0], r[1], r[2], r[3]);
      if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) {
         // Chat open: a grip to resize in the corner.
         ctx.fill(r[0] + r[2] - 6, r[1] + r[3] - 6, r[0] + r[2], r[1] + r[3], 0xC0FFFFFF);
      }
   }

   /** The video (or what is happening instead) in a box; used by the HUD window and the menu. */
   public static void picture(GuiGraphics ctx, int x, int y, int w, int h) {
      Minecraft mc = Minecraft.getInstance();
      ctx.fill(x, y, x + w, y + h, 0xFF000000);
      net.minecraft.resources.Identifier frame = frame();
      if (frame != null) {
         com.astra.compat.Gui.texture(ctx, frame, x, y, w, h, w, h, -1);
      }

      String hint = hint();
      if (frame == null || !hint.isEmpty()) {
         String text = hint.isEmpty() ? "Loading…" : hint;
         int color = text.startsWith("✖") ? 0xFFFF6B6B : 0xFFE8E4F4;
         java.util.List<net.minecraft.util.FormattedCharSequence> lines = mc.font.split(net.minecraft.network.chat.Component.literal(text), Math.max(40, w - 10));
         int ty = frame == null ? y + h / 2 - lines.size() * 5 : y + h - 4 - lines.size() * 10;
         if (frame != null) {
            ctx.fill(x, ty - 3, x + w, y + h, 0xB0000000);
         }

         for (net.minecraft.util.FormattedCharSequence line : lines) {
            ctx.drawString(mc.font, line, x + (w - mc.font.width(line)) / 2, ty, color, false);
            ty += 10;
         }
      }
   }

   /** Chat open: drag the bar to move, the corner to resize; clicks on the picture go to the page. */
   public static boolean click(double mx, double my, int button, int sw, int sh) {
      if (!active() || !shown || inWorld() || !available()) {
         return false;
      }

      int[] r = window(sw, sh);
      int x = r[0];
      int y = r[1];
      int w = r[2];
      int h = r[3];
      if (mx >= x + w - 8 && mx < x + w && my >= y + h - 8 && my < y + h) {
         drag = 2;
         dragDX = mx - x;
         return true;
      }

      if (mx >= x - 2 && mx < x + w + 2 && my >= y - 12 && my < y) {
         drag = 1;
         dragDX = mx - x;
         dragDY = my - y;
         return true;
      }

      if (mx >= x && mx < x + w && my >= y && my < y + h) {
         clickPicture((mx - x) / w, (my - y) / h, button);
         return true;
      }

      return false;
   }

   public static boolean dragTo(double mx, double my) {
      if (drag == 1) {
         winX = (int)Math.max(0, mx - dragDX);
         winY = (int)Math.max(12, my - dragDY);
         return true;
      } else if (drag == 2) {
         int x = winX < 0 ? (int)(mx - dragDX) : winX;
         winX = x;
         if (winY < 0) {
            winY = 30;
         }

         winW = (int)Math.max(120, mx - x);
         return true;
      }

      return false;
   }

   public static boolean release() {
      boolean was = drag != 0;
      drag = 0;
      return was;
   }

   // --- the screen on a wall (projector) ----------------------------------------------------------------

   /** Which world this is: the server's address (or the singleplayer world's name). */
   static String worldKey(Minecraft mc) {
      if (mc.getCurrentServer() != null) {
         return "server:" + mc.getCurrentServer().ip.toLowerCase(Locale.ROOT).trim();
      }

      if (mc.getSingleplayerServer() != null) {
         return "local:" + mc.getSingleplayerServer().getWorldData().getLevelName();
      }

      return "";
   }

   static String dimKey(Minecraft mc) {
      return mc.level == null ? "" : mc.level.dimension().identifier().toString();
   }

   /** The screen is in the world this player is in: same dimension, and the host is here or it is the same server. */
   private static boolean here(Wall s) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !s.dim().equals(dimKey(mc))) {
         return false;
      }

      if (host || s.world().equals(worldKey(mc))) {
         return true;
      }

      try {
         return !hostId.isEmpty() && mc.level.getPlayerByUUID(java.util.UUID.fromString(hostId)) != null;
      } catch (IllegalArgumentException e) {
         return false;
      }
   }

   /** Host: puts the screen on the wall you look at (wallW × wallH blocks, centred on that block). */
   public static String placeOnWall() {
      Minecraft mc = Minecraft.getInstance();
      if (!host) {
         return "Only the host places the screen";
      }

      if (mc.level == null) {
         return "Join a world first";
      }

      HitResult hit = mc.player == null ? null : mc.player.pick(64.0, 1.0F, false);
      if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) {
         return "Look at a wall first (up to 64 blocks away)";
      }

      Direction face = bh.getDirection();
      if (face.getAxis() == Direction.Axis.Y) {
         return "Look at a wall, not a floor or ceiling";
      }

      wall = new Wall(bh.getBlockPos().immutable(), face, wallW, wallH, worldKey(mc), dimKey(mc));
      wallHidden = false;
      push();
      return "Screen placed: everyone in the session sees it here";
   }

   /** Host: a new size for the screen on the wall (and for the next one). */
   public static void resizeWall(int w, int h) {
      wallW = Math.max(1, Math.min(MAX_W, w));
      wallH = Math.max(1, Math.min(MAX_H, h));
      if (host && wall != null) {
         wall = wall.size(wallW, wallH);
         push();
      }
   }

   /** Host: takes the screen off the wall (for everyone). */
   public static void removeWall() {
      if (host && wall != null) {
         wall = null;
         push();
      }
   }

   /** The middle of the screen, its normal and its "right" (as seen by someone in front of it). */
   private static Vec3[] frameOf(Wall s, double out) {
      Vec3 n = new Vec3(s.face().getStepX(), 0.0, s.face().getStepZ());
      Vec3 c = Vec3.atCenterOf(s.pos()).add(n.scale(0.5 + out));
      Vec3 right = new Vec3(n.z, 0.0, -n.x);
      return new Vec3[]{c, n, right};
   }

   private static double distanceSq(Wall s, Vec3 p) {
      Vec3[] f = frameOf(s, 0.0);
      Vec3 d = p.subtract(f[0]);
      double along = Math.max(-s.w() / 2.0, Math.min(s.w() / 2.0, d.dot(f[2])));
      double up = Math.max(-s.h() / 2.0, Math.min(s.h() / 2.0, d.y));
      return p.distanceToSqr(f[0].add(f[2].scale(along)).add(0.0, up, 0.0));
   }

   private static void renderWorld(WorldRenderContext ctx) {
      Wall s = wall;
      if (s == null || !active() || !available() || wallHidden || !here(s)) {
         return;
      }

      net.minecraft.resources.Identifier frame = WatchBrowser.texture();
      if (frame == null) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      Vec3[] f = frameOf(s, 0.0);
      Vec3 n = f[1];
      Vec3 right = f[2];
      // The picture keeps its shape inside the screen (black bars where it doesn't fill it).
      double aspect = (double)BROWSER_W / BROWSER_H;
      double vw = s.w();
      double vh = s.h();
      if (vw / vh > aspect) {
         vw = vh * aspect;
      } else {
         vh = vw / aspect;
      }

      PoseStack ms = ctx.matrices();
      ms.pushPose();
      Vec3 c = f[0].subtract(cam);
      ms.translate(c.x, c.y, c.z);
      float bw = s.w() / 2.0F + 0.06F;
      float bh = s.h() / 2.0F + 0.06F;
      final double fw = vw / 2.0;
      final double fh = vh / 2.0;
      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.text(frame), (e, vc) -> {
         Matrix4f m = e.pose();
         // A dark frame and black screen behind the picture (the picture's colours, tinted black)...
         quad(vc, m, n, right, 0.015, bw, bh, 0.09F);
         quad(vc, m, n, right, 0.022, s.w() / 2.0F, s.h() / 2.0F, 0.0F);
         // ...and the picture, full-bright.
         Vec3 o = n.scale(0.03);
         Vec3 r = right.scale(fw);
         Vec3 u = new Vec3(0.0, fh, 0.0);
         vertex(vc, m, o.subtract(r).subtract(u), 0.0F, 1.0F, 1.0F);
         vertex(vc, m, o.add(r).subtract(u), 1.0F, 1.0F, 1.0F);
         vertex(vc, m, o.add(r).add(u), 1.0F, 0.0F, 1.0F);
         vertex(vc, m, o.subtract(r).add(u), 0.0F, 0.0F, 1.0F);
      });
      ms.popPose();
   }

   private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f m, Vec3 n, Vec3 right, double out, float hw, float hh, float shade) {
      Vec3 o = n.scale(out);
      Vec3 r = right.scale(hw);
      Vec3 u = new Vec3(0.0, hh, 0.0);
      vertex(vc, m, o.subtract(r).subtract(u), 0.0F, 0.0F, shade);
      vertex(vc, m, o.add(r).subtract(u), 0.0F, 0.0F, shade);
      vertex(vc, m, o.add(r).add(u), 0.0F, 0.0F, shade);
      vertex(vc, m, o.subtract(r).add(u), 0.0F, 0.0F, shade);
   }

   private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, float shade) {
      vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setColor(shade, shade, shade, 1.0F).setUv(u, v).setLight(0xF000F0);
   }
}
