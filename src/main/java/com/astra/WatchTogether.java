package com.astra;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Watch Together: YouTube, Twitch or any page, watched in sync with friends. The host starts a
 * session and gets a code; others type the code and see the same video, kept in time with the
 * host (play, pause, position). The picture is a window on your screen (move and resize it with the
 * mouse while the chat is open) or a screen on a wall in the world. Plays in Astra's own browser (the Chrome or Edge on your PC), no extra mod.
 */
public final class WatchTogether {
   public static final int BROWSER_W = 1280;
   public static final int BROWSER_H = 720;
   private static String code = "";
   private static boolean host;
   private static String url = "";
   private static boolean playing;
   private static double time;
   private static long timeAt;
   private static long lastPoll;
   private static String status = "";
   // Window on the screen (GUI pixels; -1 = default spot) or a screen in the world.
   public static int winX = -1;
   public static int winY = -1;
   public static int winW = 220;
   public static boolean shown = true;
   private static boolean inWorld;
   private static Vec3 wallAt;
   private static Direction wallFacing;
   public static float wallWidth = 4.0F;
   private static int drag; // 1 = moving, 2 = resizing
   private static double dragDX;
   private static double dragDY;

   private WatchTogether() {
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

   public static String status() {
      return status;
   }

   public static boolean inWorld() {
      return inWorld;
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(WatchTogether::renderWorld);
   }

   /** Where the video is now, in seconds. */
   public static double now() {
      return time + (playing ? (System.currentTimeMillis() - timeAt) / 1000.0 : 0.0);
   }

   // --- urls ------------------------------------------------------------------------------------------

   private static final Pattern YT = Pattern.compile("(?:youtube\\.com/(?:watch\\?v=|shorts/|live/|embed/)|youtu\\.be/)([A-Za-z0-9_-]{6,20})");
   private static final Pattern TWITCH = Pattern.compile("twitch\\.tv/([A-Za-z0-9_]{2,30})");

   /** YouTube and Twitch links become their plain players (no page around them); others stay as they are. */
   static String playerUrl(String link) {
      Matcher m = YT.matcher(link);
      if (m.find()) {
         return "https://www.youtube.com/embed/" + m.group(1) + "?autoplay=1&playsinline=1&rel=0";
      }

      m = TWITCH.matcher(link);
      if (m.find() && !link.contains("player.twitch.tv")) {
         return "https://player.twitch.tv/?channel=" + m.group(1) + "&parent=twitch.tv&autoplay=true";
      }

      return link.startsWith("http") ? link : "https://" + link;
   }

   // --- sessions --------------------------------------------------------------------------------------

   public static void start(String link) {
      if (!available()) {
         status = "Watch Together works on Windows";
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
         apply(o);
         status = "Your code: " + code + " — give it to your friends";
      }));
   }

   public static void join(String c) {
      if (!available()) {
         status = "Watch Together works on Windows";
         return;
      }

      JsonObject b = new JsonObject();
      b.addProperty("code", c.trim().toUpperCase());
      status = "Joining…";
      Shop.call("/api/watch/state", b).whenComplete((o, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            status = "✖ " + reason(e);
            return;
         }

         code = c.trim().toUpperCase();
         host = false;
         apply(o);
         status = "Watching with " + (o.has("host") ? o.get("host").getAsString() : "the host");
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
      url = "";
      status = "";
      if (available()) {
         WatchBrowser.close();
      }
   }

   // Host controls.
   public static void setPlaying(boolean on) {
      time = now();
      timeAt = System.currentTimeMillis();
      playing = on;
      control();
      push();
   }

   public static void seek(double seconds) {
      time = Math.max(0.0, seconds);
      timeAt = System.currentTimeMillis();
      control();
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

      JsonObject b = new JsonObject();
      b.addProperty("code", code);
      b.addProperty("url", url);
      b.addProperty("playing", playing);
      b.addProperty("time", now());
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
      if (jump) {
         control();
      }
   }

   /** Tells the video on the page to play/pause at the right time. */
   private static void control() {
      if (!available()) {
         return;
      }

      String t = String.format(java.util.Locale.ROOT, "%.2f", now());
      WatchBrowser.js("(function(){var v=document.querySelector('video');if(!v)return;"
         + "if(Math.abs(v.currentTime-" + t + ")>1.0)v.currentTime=" + t + ";"
         + (playing ? "v.play().catch(function(){});" : "v.pause();") + "})();");
   }

   /** Every client tick: keeps the browser open on the right page and in time with the host. */
   public static void tick(Minecraft mc) {
      if (!active() || !available()) {
         return;
      }

      String s = WatchBrowser.status();
      if (!s.isEmpty()) {
         status = s;
         return;
      }

      WatchBrowser.open(url, BROWSER_W, BROWSER_H);
      long now = System.currentTimeMillis();
      if (now - lastPoll > 1000L) {
         lastPoll = now;
         if (host) {
            control();
            if (now % 5000L < 1000L) {
               push();
            }
         } else {
            JsonObject b = new JsonObject();
            b.addProperty("code", code);
            Shop.call("/api/watch/state", b).whenComplete((o, e) -> mc.execute(() -> {
               if (e != null) {
                  status = "✖ The session ended";
                  leave();
               } else {
                  apply(o);
                  control();
               }
            }));
         }
      }
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      return t.getMessage() == null ? "can't reach the Astra website" : t.getMessage();
   }

   // --- the window on the screen ------------------------------------------------------------------------

   private static int[] window(GuiGraphics ctx) {
      int w = Math.max(120, Math.min(ctx.guiWidth() - 8, winW));
      int h = w * 9 / 16;
      int x = winX < 0 ? ctx.guiWidth() - w - 6 : Math.min(winX, ctx.guiWidth() - w);
      int y = winY < 0 ? 30 : Math.min(winY, ctx.guiHeight() - h);
      return new int[]{x, y, w, h};
   }

   /** On the HUD (in game and over the chat). */
   public static void renderHud(GuiGraphics ctx) {
      if (!active() || !shown || inWorld || !available()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      int[] r = window(ctx);
      ctx.fill(r[0] - 2, r[1] - 12, r[0] + r[2] + 2, r[1] + r[3] + 2, 0xD0101016);
      String head = (host ? "▶ Host · " : "Watching · ") + code + (playing ? "" : "  ❚❚");
      ctx.drawString(mc.font, mc.font.plainSubstrByWidth(head, r[2] - 14), r[0] + 2, r[1] - 10, 0xFFFFFFFF, false);
      net.minecraft.resources.Identifier frame = WatchBrowser.texture();
      if (frame != null) {
         com.astra.compat.Gui.texture(ctx, frame, r[0], r[1], r[2], r[3], r[2], r[3], -1);
      } else {
         ctx.drawCenteredString(mc.font, status.isEmpty() ? "Loading…" : status, r[0] + r[2] / 2, r[1] + r[3] / 2 - 4, 0xFFB4B0C4);
      }

      if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) {
         // Chat open: a grip to resize in the corner.
         ctx.fill(r[0] + r[2] - 6, r[1] + r[3] - 6, r[0] + r[2], r[1] + r[3], 0xC0FFFFFF);
      }
   }

   /** Chat open: drag the bar to move, the corner to resize; clicks on the picture go to the page. */
   public static boolean click(double mx, double my, int button, int sw, int sh) {
      if (!active() || !shown || inWorld || !available()) {
         return false;
      }

      int w = Math.max(120, Math.min(sw - 8, winW));
      int h = w * 9 / 16;
      int x = winX < 0 ? sw - w - 6 : Math.min(winX, sw - w);
      int y = winY < 0 ? 30 : Math.min(winY, sh - h);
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
         int bx = (int)((mx - x) * WatchBrowser.width() / w);
         int by = (int)((my - y) * WatchBrowser.height() / h);
         WatchBrowser.mouseMove(bx, by);
         WatchBrowser.click(bx, by, button);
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

   // --- the screen in the world ------------------------------------------------------------------------

   /** Puts the screen on the block face you look at (or takes it back to the HUD window). */
   public static String placeOnWall() {
      Minecraft mc = Minecraft.getInstance();
      if (inWorld) {
         inWorld = false;
         return "The video is back in its window";
      }

      HitResult hit = mc.hitResult;
      if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) {
         return "Look at a wall first";
      }

      Direction face = bh.getDirection();
      if (face.getAxis() == Direction.Axis.Y) {
         return "Look at a wall, not a floor or ceiling";
      }

      BlockPos pos = bh.getBlockPos();
      wallFacing = face;
      wallAt = new Vec3(pos.getX() + 0.5 + face.getStepX() * 0.51, pos.getY() + 0.5, pos.getZ() + 0.5 + face.getStepZ() * 0.51);
      inWorld = true;
      return "Screen placed — the same button takes it back";
   }

   private static void renderWorld(WorldRenderContext ctx) {
      net.minecraft.resources.Identifier frame = !active() || !inWorld || wallAt == null || !available() ? null : WatchBrowser.texture();
      if (frame == null) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      ms.pushPose();
      ms.translate(wallAt.x - cam.x, wallAt.y - cam.y, wallAt.z - cam.z);
      // Face outwards from the wall.
      float yaw = switch (wallFacing) {
         case NORTH -> 180.0F;
         case EAST -> 90.0F;
         case WEST -> -90.0F;
         default -> 0.0F;
      };
      ms.mulPose(new org.joml.Quaternionf().rotateY((float)Math.toRadians(yaw)));
      float w = wallWidth;
      float h = w * 9.0F / 16.0F;
      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entitySolid(frame), (e, vc) -> {
         Matrix4f m = e.pose();
         float x0 = -w / 2;
         float x1 = w / 2;
         float y0 = -h / 2 + 0.5F;
         float y1 = h / 2 + 0.5F;
         // Seen from the front (+z) +x is on the left, so the picture's left edge sits at x1.
         vertex(vc, m, e, x0, y0, 1.0F, 1.0F);
         vertex(vc, m, e, x1, y0, 0.0F, 1.0F);
         vertex(vc, m, e, x1, y1, 0.0F, 0.0F);
         vertex(vc, m, e, x0, y1, 1.0F, 0.0F);
      });
      ms.popPose();
   }

   private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f m, PoseStack.Pose e, float x, float y, float u, float v) {
      vc.addVertex(m, x, y, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
         .setNormal(e, 0.0F, 0.0F, 1.0F);
   }
}
