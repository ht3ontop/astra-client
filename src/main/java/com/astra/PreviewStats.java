package com.astra;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Game test only: how the card previews load (time from first ask to ready, pictures that never load) and how
 * long frames take while a preview grid is shown. Off unless a test turns it on; then it costs a map put per picture.
 */
public final class PreviewStats {
   public static volatile boolean on;
   private static final Map<String, Long> ASKED = new ConcurrentHashMap<>();
   private static final List<Long> READY_MS = java.util.Collections.synchronizedList(new ArrayList<>());
   private static final List<String> MISSING = java.util.Collections.synchronizedList(new ArrayList<>());
   private static final AtomicInteger UPLOADS = new AtomicInteger();
   private static final AtomicLong SYNC_NS = new AtomicLong();
   private static final AtomicInteger SYNC_N = new AtomicInteger();
   private static final List<Long> FRAMES = java.util.Collections.synchronizedList(new ArrayList<>());
   private static long lastFrame;
   private static int maxUploads;

   private PreviewStats() {
   }

   public static void asked(String src, String key) {
      if (on) {
         ASKED.putIfAbsent(src + ":" + key, System.nanoTime());
      }
   }

   public static void ready(String src, String key) {
      if (on) {
         Long t = ASKED.remove(src + ":" + key);
         if (t != null) {
            READY_MS.add((System.nanoTime() - t) / 1_000_000L);
         }
         UPLOADS.incrementAndGet();
      }
   }

   public static void missing(String src, String key) {
      if (on) {
         ASKED.remove(src + ":" + key);
         MISSING.add(src + ":" + key);
      }
   }

   /** A picture read and decoded on the render thread (a stall the size of ns). */
   public static void sync(long ns) {
      if (on) {
         SYNC_NS.addAndGet(ns);
         SYNC_N.incrementAndGet();
      }
   }

   /** Called once per drawn frame by the test. */
   public static void frame() {
      long now = System.nanoTime();
      if (on && lastFrame != 0L) {
         FRAMES.add(now - lastFrame);
      }
      lastFrame = now;
      maxUploads = Math.max(maxUploads, UPLOADS.getAndSet(0));
   }

   public static void reset() {
      ASKED.clear();
      READY_MS.clear();
      MISSING.clear();
      FRAMES.clear();
      UPLOADS.set(0);
      SYNC_NS.set(0L);
      SYNC_N.set(0);
      maxUploads = 0;
      lastFrame = 0L;
   }

   public static List<String> missingKeys() {
      synchronized (MISSING) {
         return new ArrayList<>(MISSING);
      }
   }

   public static int pending() {
      return ASKED.size();
   }

   /** One line: pictures ready / still loading / missing, load times, frame times (avg, p95, max), uploads per frame. */
   public static String summary() {
      List<Long> r;
      synchronized (READY_MS) {
         r = new ArrayList<>(READY_MS);
      }
      List<Long> f;
      synchronized (FRAMES) {
         f = new ArrayList<>(FRAMES);
      }
      r.sort(null);
      f.sort(null);
      StringBuilder b = new StringBuilder();
      b.append("ready=").append(r.size()).append(" pending=").append(ASKED.size()).append(" missing=").append(MISSING.size());
      if (!r.isEmpty()) {
         b.append(" loadMs(med/p95/max)=").append(r.get(r.size() / 2)).append('/').append(r.get(Math.min(r.size() - 1, r.size() * 95 / 100))).append('/').append(r.get(r.size() - 1));
      }
      if (!f.isEmpty()) {
         long sum = 0L;
         for (long x : f) {
            sum += x;
         }
         b.append(" frames=").append(f.size()).append(" frameMs(avg/p95/max)=").append(String.format(java.util.Locale.ROOT, "%.1f/%.1f/%.1f", sum / 1e6 / f.size(),
            f.get(Math.min(f.size() - 1, f.size() * 95 / 100)) / 1e6, f.get(f.size() - 1) / 1e6));
      }
      b.append(" maxUploadsPerFrame=").append(maxUploads);
      if (SYNC_N.get() > 0) {
         b.append(" syncDecodes=").append(SYNC_N.get()).append(" syncMs=").append(SYNC_NS.get() / 1_000_000L);
      }
      return b.toString();
   }
}
