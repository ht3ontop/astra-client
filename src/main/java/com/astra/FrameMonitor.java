package com.astra;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Frame Monitor: measures how smooth the game really runs (FPS, 1% lows, worst frame) and finds the cause of every stutter:
 * a garbage-collection pause, a crowded scene, or "other" (GPU, driver, chunk uploads, the system). It also writes
 * config/astra/framemonitor.txt every few seconds, so a report can be read afterwards.
 */
public final class FrameMonitor {
   private static final int N = 1200;
   private static final float[] FRAMES = new float[N];
   private static int pos;
   private static int count;
   private static long last;
   private static float ema = 16.0F;
   private static long gcTimeBefore;
   private static long gcCountBefore;
   private static Object levelSeen;
   private static long levelSince;

   private static float fps;
   private static float low1;
   private static float worst;
   private static long statsAt;
   private static long reportAt;

   public static int stutters;
   public static int byGc;
   public static int byCrowd;
   public static int byOther;
   private static final Deque<String> LOG = new ArrayDeque<>();
   private static String lastCause = "";

   private FrameMonitor() {
   }

   private static long[] gc() {
      long t = 0L;
      long c = 0L;
      for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
         t += Math.max(0L, b.getCollectionTime());
         c += Math.max(0L, b.getCollectionCount());
      }

      return new long[]{t, c};
   }

   /** Once per frame (from the HUD): measures the time since the last frame. */
   public static void frame(Minecraft mc) {
      long now = System.nanoTime();
      long[] g = gc();
      long gcDt = g[0] - gcTimeBefore;
      long gcN = g[1] - gcCountBefore;
      gcTimeBefore = g[0];
      gcCountBefore = g[1];
      if (last != 0L) {
         float dt = (now - last) / 1.0E6F;
         // not right after joining a world or while the game is busy loading / paused in a menu
         if (mc.level != levelSeen) {
            levelSeen = mc.level;
            levelSince = System.currentTimeMillis();
         }

         boolean settled = mc.level != null && System.currentTimeMillis() - levelSince > 5000L && mc.screen == null && mc.isWindowActive();
         if (settled && dt < 500.0F) {
            FRAMES[pos] = dt;
            pos = (pos + 1) % N;
            count = Math.min(N, count + 1);
            if (dt > Math.max(15.0F, ema * 2.5F)) {
               stutter(mc, dt, gcDt, gcN);
            } else {
               ema += (dt - ema) * 0.02F;
            }
         }
      }

      last = now;
      long ms = System.currentTimeMillis();
      if (ms - statsAt > 500L) {
         statsAt = ms;
         stats();
      }

      if (ms - reportAt > 10000L && count > 60) {
         reportAt = ms;
         writeReport();
      }
   }

   private static void stutter(Minecraft mc, float dt, long gcDt, long gcN) {
      stutters++;
      int entities = mc.level == null ? 0 : mc.level.getEntityCount();
      String cause;
      if (gcN > 0L && gcDt >= dt * 0.35F) {
         byGc++;
         cause = "GC pause " + gcDt + " ms";
      } else if (entities > 350) {
         byCrowd++;
         cause = "crowded scene (" + entities + " entities)";
      } else {
         byOther++;
         cause = "other (GPU / driver / chunks / system)";
      }

      lastCause = String.format("%.0f ms: %s", dt, cause);
      LOG.addLast(String.format("%tT  %.0f ms  %s", System.currentTimeMillis(), dt, cause));
      while (LOG.size() > 30) {
         LOG.removeFirst();
      }
   }

   private static void stats() {
      if (count < 30) {
         return;
      }

      float[] a = Arrays.copyOf(FRAMES, count);
      float sum = 0.0F;
      for (float f : a) {
         sum += f;
      }

      fps = 1000.0F * a.length / sum;
      Arrays.sort(a);
      worst = a[a.length - 1];
      int k = Math.max(1, a.length / 100);
      float s1 = 0.0F;
      for (int i = a.length - k; i < a.length; i++) {
         s1 += a[i];
      }

      low1 = 1000.0F / (s1 / k);
   }

   private static void writeReport() {
      try {
         StringBuilder sb = new StringBuilder();
         sb.append(String.format("avg %.0f FPS | 1%% low %.0f FPS | worst frame %.0f ms | frames measured %d%n", fps, low1, worst, count));
         sb.append(String.format("stutters %d: GC %d, crowded %d, other %d%n", stutters, byGc, byCrowd, byOther));
         for (String s : LOG) {
            sb.append(s).append('\n');
         }

         java.nio.file.Path p = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("framemonitor.txt");
         java.nio.file.Files.createDirectories(p.getParent());
         AtomicIo.writeString(p, sb.toString());
      } catch (Exception ignored) {
      }
   }

   public static void reset() {
      count = 0;
      pos = 0;
      stutters = 0;
      byGc = 0;
      byCrowd = 0;
      byOther = 0;
      LOG.clear();
      lastCause = "";
      ema = 16.0F;
   }

   /** The little panel (moveable in the HUD editor like the other elements). */
   /** The panel's lines, built again only when a number in them changed (the stats change every 0.5 s). */
   private static String[] shownLines;
   private static int shownWidth;
   private static Object[] shownFor;

   public static void render(GuiGraphics ctx, Minecraft mc) {
      String cause = lastCause;
      Object[] key = shownFor;
      if (shownLines == null || key == null || (Float)key[0] != fps || (Float)key[1] != low1 || (Float)key[2] != worst || (Integer)key[3] != stutters
         || (Integer)key[4] != byGc || (Integer)key[5] != byCrowd || (Integer)key[6] != byOther || key[7] != cause || key[8] != mc.font) {
         String[] built = {
            String.format("%.0f FPS  ·  1%% low %.0f", fps, low1),
            String.format("worst %.0f ms  ·  stutters %d", worst, stutters),
            String.format("GC %d  ·  crowd %d  ·  other %d", byGc, byCrowd, byOther),
            cause.isEmpty() ? "no stutter yet" : "last: " + cause
         };
         int bw = 0;
         for (String l : built) {
            bw = Math.max(bw, mc.font.width(l));
         }

         shownLines = built;
         shownWidth = bw;
         shownFor = new Object[]{fps, low1, worst, stutters, byGc, byCrowd, byOther, cause, mc.font};
      }

      String[] lines = shownLines;
      int w = shownWidth;

      w += 8;
      int h = lines.length * 10 + 6;
      int[] at = HudLayout.place("framemon", ctx, w, h, 4, 22);
      ctx.fill(at[0], at[1], at[0] + w, at[1] + h, 0x80000000);
      for (int i = 0; i < lines.length; i++) {
         int color = i == 0 ? (low1 >= 120.0F || count < 30 ? 0xFF8CFF9A : low1 >= 60.0F ? 0xFFFFE27A : 0xFFFF7A7A) : 0xFFE6E6E6;
         ctx.drawString(mc.font, lines[i], at[0] + 4, at[1] + 3 + i * 10, color, true);
      }
   }
}
