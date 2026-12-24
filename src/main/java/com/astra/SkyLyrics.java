package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.phys.Vec3;

/**
 * Sky Lyrics: the line playing now, big in the sky ahead of you. Every word pops in on its own,
 * the letters have depth, the artist sits under it, and the old line falls apart letter by letter.
 * The text drifts after where you look, slowly, so it stays in view without being stuck to the screen.
 */
public final class SkyLyrics {
   public static final String[] PLACES = {"Sky", "Screen", "Both"};
   /** How far ahead (blocks) and how high above the horizon (degrees) the text floats. */
   private static final double DIST = 42.0;
   private static final double PITCH = 16.0;
   private static final int LIGHT = 0xF000F0;

   private static float anchorYaw = Float.NaN;
   private static int shownIdx = -2;
   private static long shownAt;
   private static String shown = "";
   private static String old = "";
   private static long oldAt;

   private SkyLyrics() {
   }

   public static void register() {
      SafeTick.afterEntities(ctx -> render(ctx.commandQueue(), ctx.matrices(), ctx.worldState().cameraRenderState));
   }

   /** Whether the screen (HUD) lyrics are drawn too. */
   public static boolean onScreen() {
      return Effects.lyricsPlace != 0;
   }

   private static boolean inSky() {
      return Effects.lyricsPlace != 1;
   }

   private static void render(SubmitNodeCollector queue, PoseStack ms, net.minecraft.client.renderer.state.CameraRenderState cam) {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.lyrics || !inSky() || mc.player == null || mc.options.hideGui) {
         return;
      }

      String artist = "";
      if (!LyricsHud.demo()) {
         SpotifyWatcher.start();
         SpotifyWatcher.Track t = SpotifyWatcher.track();
         if (t == null || !t.playing() && Effects.lyricsOnlyPlaying) {
            return;
         }

         Lyrics.tick(t);
         artist = t.artist();
      } else {
         artist = LyricsHud.demoArtist();
      }

      List<Lyrics.Line> lines = Lyrics.lines();
      if (lines.isEmpty()) {
         return;
      }

      long pos = LyricsHud.position();
      int idx = Lyrics.index(lines, pos);
      long now = System.currentTimeMillis();
      if (idx != shownIdx) {
         old = shown;
         oldAt = now;
         shownIdx = idx;
         shownAt = now;
         shown = idx >= 0 && idx < lines.size() ? lines.get(idx).text().trim() : "";
      }

      // Drift after the view: a slow follow, faster when you turned far away.
      float yaw = mc.player.getYRot();
      if (Float.isNaN(anchorYaw)) {
         anchorYaw = yaw;
      }

      float diff = net.minecraft.util.Mth.wrapDegrees(yaw - anchorYaw);
      anchorYaw += diff * (Math.abs(diff) > 70.0F ? 0.08F : 0.02F);
      double yr = Math.toRadians(anchorYaw);
      double pr = Math.toRadians(-PITCH);
      Vec3 dir = new Vec3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr));
      Vec3 at = dir.scale(DIST);
      Font font = mc.font;
      float base = 0.40F * Effects.lyricsSize / 100.0F;
      ms.pushPose();
      ms.translate(at.x, at.y, at.z);
      ms.mulPose(cam.orientation);
      ms.scale(base, -base, base);
      int col = Effects.lyricsColor & 0xFFFFFF;
      if (!old.isEmpty() && now - oldAt < 600L) {
         drawOut(queue, ms, font, old, (now - oldAt) / 600.0F, col);
      }

      if (!shown.isEmpty()) {
         drawIn(queue, ms, font, shown, (now - shownAt) / 1000.0F, col);
         if (!artist.isEmpty()) {
            float a = Math.min(1.0F, Math.max(0.0F, ((now - shownAt) / 1000.0F - 0.25F) / 0.4F));
            Component sub = Component.literal("♪ " + artist).setStyle(Style.EMPTY.withBold(true));
            ms.pushPose();
            ms.translate(0.0F, 11.0F, 0.0F);
            ms.scale(0.55F, 0.55F, 0.55F);
            int w = font.width(sub);
            text(queue, ms, sub, -w / 2.0F, 0.0F, argb(a, mix(col, 0xFFFFFF, 0.25F)), argb(a * 0.8F, darken(col, 0.55F)), 2);
            ms.popPose();
         }
      }

      ms.popPose();
   }

   /** One word after the other: each grows in from small and tilted, with a little overshoot. */
   private static void drawIn(SubmitNodeCollector queue, PoseStack ms, Font font, String line, float t, int col) {
      List<Component> words = words(line);
      float total = 0.0F;
      float space = font.width(" ") * 1.1F;
      for (Component w : words) {
         total += font.width(w) + space;
      }

      total -= space;
      float x = -total / 2.0F;
      for (int i = 0; i < words.size(); i++) {
         Component w = words.get(i);
         int ww = font.width(w);
         float local = (t - i * 0.07F) / 0.45F;
         if (local <= 0.0F) {
            x += ww + space;
            continue;
         }

         float k = Math.min(1.0F, local);
         float s = backOut(k);
         float tilt = (1.0F - k) * (i % 2 == 0 ? -22.0F : 18.0F);
         float lift = (1.0F - k) * 10.0F;
         // a soft breathing after it landed
         float breathe = 1.0F + 0.015F * (float)Math.sin((t - i * 0.07F) * 3.0F);
         ms.pushPose();
         ms.translate(x + ww / 2.0F, -4.0F + lift, 0.0F);
         ms.mulPose(Axis.ZP.rotationDegrees(tilt));
         ms.scale(s * breathe, s * breathe, 1.0F);
         text(queue, ms, w, -ww / 2.0F, -4.0F, argb(Math.min(1.0F, k * 1.6F), col), argb(Math.min(1.0F, k * 1.6F), darken(col, 0.5F)), 5);
         ms.popPose();
         x += ww + space;
      }
   }

   /** The old line falls apart: letters fade and drop one after another from the left. */
   private static void drawOut(SubmitNodeCollector queue, PoseStack ms, Font font, String line, float t, int col) {
      List<Component> words = words(line);
      List<Component> letters = new ArrayList<>();
      List<Boolean> gaps = new ArrayList<>();
      for (int i = 0; i < words.size(); i++) {
         Component w = words.get(i);
         Style st = w.getStyle();
         String s = w.getString();
         for (int k = 0; k < s.length(); k++) {
            letters.add(Component.literal(String.valueOf(s.charAt(k))).setStyle(st));
            gaps.add(k == s.length() - 1 && i < words.size() - 1);
         }
      }

      float space = font.width(" ") * 1.1F;
      float total = 0.0F;
      for (int i = 0; i < letters.size(); i++) {
         total += font.width(letters.get(i)) + (gaps.get(i) ? space : 0.0F);
      }

      float x = -total / 2.0F;
      int n = Math.max(1, letters.size());
      for (int i = 0; i < letters.size(); i++) {
         Component c = letters.get(i);
         int cw = font.width(c);
         float local = Math.max(0.0F, Math.min(1.0F, (t - i / (float)n * 0.5F) / 0.5F));
         float a = 1.0F - local;
         if (a > 0.02F) {
            ms.pushPose();
            ms.translate(x + cw / 2.0F, -4.0F + local * local * 14.0F, 0.0F);
            ms.mulPose(Axis.ZP.rotationDegrees(local * (i % 2 == 0 ? 30.0F : -30.0F)));
            text(queue, ms, c, -cw / 2.0F, -4.0F, argb(a, col), argb(a, darken(col, 0.5F)), 4);
            ms.popPose();
         }

         x += cw + (gaps.get(i) ? space : 0.0F);
      }
   }

   /** Bold words; the last word also italic, so the line ends with a swing. */
   private static List<Component> words(String line) {
      String[] parts = line.split("\\s+");
      List<Component> out = new ArrayList<>();
      for (int i = 0; i < parts.length; i++) {
         if (!parts[i].isEmpty()) {
            out.add(Component.literal(parts[i]).setStyle(Style.EMPTY.withBold(true).withItalic(i == parts.length - 1 && parts.length > 1)));
         }
      }

      return out;
   }

   /** Text with depth: a few darker copies stacked behind it, then the face. */
   private static void text(SubmitNodeCollector queue, PoseStack ms, Component c, float x, float y, int face, int side, int depth) {
      if (face >>> 24 < 6) {
         return;
      }

      for (int d = depth; d >= 1; d--) {
         ms.pushPose();
         ms.translate(d * 0.22F, d * 0.30F, -d * 0.05F);
         queue.submitText(ms, x, y, c.getVisualOrderText(), false, Font.DisplayMode.NORMAL, LIGHT, side, 0, 0);
         ms.popPose();
      }

      queue.submitText(ms, x, y, c.getVisualOrderText(), false, Font.DisplayMode.NORMAL, LIGHT, face, 0, 0);
   }

   private static float backOut(float k) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = k - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   private static int argb(float a, int rgb) {
      return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int darken(int rgb, float k) {
      return (int)((rgb >> 16 & 255) * k) << 16 | (int)((rgb >> 8 & 255) * k) << 8 | (int)((rgb & 255) * k);
   }

   private static int mix(int a, int b, float k) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * k);
      return r << 16 | g << 8 | bl;
   }
}
