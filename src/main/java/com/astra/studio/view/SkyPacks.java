package com.astra.studio.view;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import com.astra.studio.access.AccessControl;
import com.astra.studio.access.Vault;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.preview.PreviewTextures;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyPacks {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final String PREFIX = "astrax:sky_";
   private static final long BUDGET = 1200000000L;
   private static final int MAX_SIDE = 8192;
   private static final long HD_BUDGET = 520000000L;
   private static final long HD_KEEP_NANOS = 25000000000L;
   private static final float FADE_SECONDS = 1.2F;
   private static final float DAY_NIGHT_FADE = 4.0F;
   private static final int NIGHT_FROM = 12600;
   private static final int NIGHT_TO = 23400;
   private static String selected;
   private static String shown;
   private static float fadeSeconds = 1.2F;
   private static SkyPacks.Sky loading;
   private static SkyPacks.Sky current;
   private static SkyPacks.Sky previous;
   private static float mix = 1.0F;
   private static long lastNanos;
   private static final ConcurrentLinkedQueue<Runnable> UPLOADS = new ConcurrentLinkedQueue<>();
   private static final AtomicInteger COUNTER = new AtomicInteger();
   private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra Sky Loader");
      t.setDaemon(true);
      t.setPriority(4);
      return t;
   });
   public static final boolean ENABLED = !Boolean.getBoolean("astrax.skyAsPack");
   public static volatile long readyAtForTest;
   private static volatile String previewPack;
   public static volatile boolean logForTest;
   static int hdLoadedForTest;

   public static boolean isBuiltIn(String packId) {
      return ENABLED && packId != null && packId.startsWith("astrax:sky_");
   }

   public static String selected() {
      return selected;
   }

   public static String packId() {
      return selected == null ? null : "astrax:" + selected;
   }

   public static boolean idleForTest() {
      return loading == null && mix >= 1.0F;
   }

   public static void select(String pack) {
      if (ENABLED) {
         if (pack != null && pack.isEmpty()) {
            pack = null;
         }

         if (!Objects.equals(pack, selected)) {
            selected = pack;
            show(wanted(), 1.2F);
         }
      }
   }

   private static void show(String pack, float fade) {
      if (!Objects.equals(pack, shown)) {
         shown = pack;
         fadeSeconds = fade;
         readyAtForTest = 0L;
         if (loading != null) {
            loading.cancel();
            loading = null;
         }

         if (pack == null) {
            beginFade(null);
         } else {
            SkyPacks.Sky sky = new SkyPacks.Sky(pack);
            loading = sky;
            LOADER.execute(sky::load);
         }
      }
   }

   public static boolean nightNow() {
      if (ENABLED && ModConfig.get().skyDayNight && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && RealSky.normalSky(mc.level)) {
            int t = (int)Math.floorMod(RealSky.dayTime(mc), 24000L);
            return t >= 12600 && t < 23400;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void preview(String pack) {
      if (ENABLED) {
         previewPack = pack;
         if (pack != null) {
            shown = "\u0000";
         }

         show(wanted(), pack != null ? 0.35F : 1.2F);
      }
   }

   public static void reload(String pack) {
      if (ENABLED && pack != null && pack.equals(shown)) {
         shown = "\u0000";
         show(wanted(), 1.2F);
      }
   }

   private static String wanted() {
      if (previewPack != null) {
         return previewPack;
      } else if (!nightNow()) {
         return selected;
      } else {
         String night = ModConfig.get().skyNight;
         return night != null && !night.isEmpty() ? night : null;
      }
   }

   public static String choiceNow() {
      return nightNow() ? (ModConfig.get().skyNight.isEmpty() ? null : ModConfig.get().skyNight) : selected;
   }

   public static void selectNight(String pack) {
      ModConfig.get().skyNight = pack == null ? "" : pack;
      ModConfig.get().save();
      show(wanted(), 1.2F);
   }

   private static boolean visible() {
      return current != null && AccessControl.isAllowed() && !FpsSaver.off("sky");
   }

   public static boolean hidesStars() {
      return visible();
   }

   public static boolean hidesSun() {
      return visible() && (ownSun() || current.noSun);
   }

   public static boolean hidesMoon() {
      return visible() && (ownMoon() || current.noMoon);
   }

   private static boolean ownSun() {
      return current.sunTex != null && current.registered.contains(current.sunTex);
   }

   private static boolean ownMoon() {
      return current.moonTex != null && current.registered.contains(current.moonTex);
   }

   public static boolean hidesClouds() {
      return ModConfig.get().skyHideClouds && visible() && Minecraft.getInstance().level != null && RealSky.normalSky(Minecraft.getInstance().level);
   }

   public static void tick(Minecraft client) {
      if (ENABLED) {
         show(wanted(), 4.0F);
      }

      processUploads();
      if (mix >= 1.0F && previous != null) {
         previous.release();
         previous = null;
      }

      Entity camera = client.getCameraEntity();
      if (camera != null) {
         int y = camera.getOnPos().getY();
         if (current != null) {
            current.tick(y);
         }

         if (previous != null) {
            previous.tick(y);
         }

         if (current != null && previous == null) {
            current.tickHd();
         }
      }
   }

   private static void processUploads() {
      long until = System.nanoTime() + 6000000L;

      Runnable r;
      while ((r = UPLOADS.poll()) != null) {
         r.run();
         if (System.nanoTime() > until) {
            break;
         }
      }

      if (loading != null && loading.ready()) {
         SkyPacks.Sky s = loading;
         loading = null;
         readyAtForTest = Util.getMillis();
         beginFade(s);
      }
   }

   private static void beginFade(SkyPacks.Sky next) {
      if (previous != null) {
         previous.release();
      }

      previous = current;
      current = next;
      mix = 0.0F;
   }

   public static void render(Object pass, float skyAngle, float sunAngle, float moonAngle, int moonPhase, float rainBrightness) {
      long now = System.nanoTime();
      float dt = lastNanos == 0L ? 0.0F : Math.min(0.25F, (float)(now - lastNanos) / 1.0E9F);
      lastNanos = now;
      if (mix < 1.0F) {
         mix = Math.min(1.0F, mix + dt / fadeSeconds);
      }

      if ((current != null || previous != null) && AccessControl.isAllowed() && !FpsSaver.off("sky")) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            long dayTime = RealSky.dayTime(mc);
            int timeOfDay = (int)Math.floorMod(dayTime, 24000L);
            float rain = mc.level.getRainLevel(1.0F);
            float thunder = mc.level.getThunderLevel(1.0F);
            if (rain > 0.0F) {
               thunder /= rain;
            }

            Matrix4f base = SkyGpu.viewMatrix().rotateY((float)Math.toRadians(-90.0));
            float m = mix * mix * (3.0F - 2.0F * mix);
            if (previous != null) {
               draw(pass, previous, 1.0F - m, base, dayTime, timeOfDay, skyAngle, rain, thunder);
            }

            if (current != null) {
               draw(pass, current, m, base, dayTime, timeOfDay, skyAngle, rain, thunder);
            }

            if (current != null && m > 0.001F) {
               if (hidesSun() && ownSun() && !RealSky.replaceSun() && !OwnSky.sun()) {
                  Matrix4f sun = new Matrix4f(base).rotateX(sunAngle).translate(0.0F, 100.0F, 0.0F).scale(30.0F, 1.0F, 30.0F);
                  SkyGpu.drawQuad(pass, sun, new Vector4f(1.0F, 1.0F, 1.0F, rainBrightness * m), current.sunTex, 0);
               }

               if (hidesMoon() && ownMoon() && !RealSky.replaceMoon() && !OwnSky.moon()) {
                  Matrix4f moon = new Matrix4f(base).rotateX(moonAngle).translate(0.0F, 100.0F, 0.0F).scale(20.0F, 1.0F, 20.0F);
                  SkyGpu.drawQuad(pass, moon, new Vector4f(1.0F, 1.0F, 1.0F, rainBrightness * m), current.moonTex, 1 + Math.floorMod(moonPhase, 8));
               }
            }

            if (logForTest) {
               LOGGER.info("SKYLAYER Ende: Zeit {} Winkel {} Regen {}", new Object[]{timeOfDay, skyAngle, rain});
            }

            logForTest = false;
         }
      }
   }

   private static void draw(
      Object pass, SkyPacks.Sky sky, float sceneAlpha, Matrix4f base, long dayTime, int timeOfDay, float skyAngle, float rain, float thunder
   ) {
      if (!(sceneAlpha < 1.0E-4F)) {
         for (SkyPacks.Layer l : sky.layers) {
            if (sky.registered.contains(l.texture) && l.active(dayTime, timeOfDay)) {
               float visible = Math.max(0.0F, Math.min(1.0F, l.condition * l.weatherAlpha(rain, thunder) * l.fadeAlpha(timeOfDay)));
               if (!(visible < 1.0E-4F)) {
                  int blend = l.blend;
                  float a = visible * sceneAlpha;
                  if (blend == 6) {
                     a = sceneAlpha;
                     if (sceneAlpha < 0.999F) {
                        blend = 8;
                     }
                  }

                  Identifier tex = l.texture;
                  if (sky.factor > 1) {
                     l.seenNanos = System.nanoTime();
                     Identifier hd = sky.hd.get(l.source);
                     if (hd != null && sky.registered.contains(hd)) {
                        tex = hd;
                     }
                  }

                  Matrix4f mat = new Matrix4f(base);
                  if (l.rotate) {
                     mat.rotate((float)Math.toRadians(l.angle(dayTime, skyAngle)), l.ax, l.ay, l.az);
                  }

                  if (logForTest) {
                     LOGGER.info(
                        "SKYLAYER {} {} blend={} sichtbar={} a={} winkel={}",
                        new Object[]{sky.pack, l.name, blend, visible, a, l.rotate ? l.angle(dayTime, skyAngle) : 0.0F}
                     );
                  }

                  Vector4f color = new Vector4f();
                  SkyGpu.color(blend, a, color);
                  if (sky.custom) {
                     SkyGpu.drawInset(pass, mat, color, tex, blend);
                  } else {
                     SkyGpu.draw(pass, mat, color, tex, blend);
                  }
               }
            }
         }
      }
   }

   public static Path linked(Path p) {
      if (p != null && !Files.isRegularFile(p)) {
         Path link = p.resolveSibling(p.getFileName() + ".link");
         if (!Files.isRegularFile(link)) {
            return p;
         } else {
            try {
               String s = Vault.readString(link).trim();
               int cut = s.indexOf(47);
               if (cut <= 0) {
                  return p;
               } else {
                  Path root = PreviewTextures.packRootOf(s.substring(0, cut)).orElse(null);
                  return root == null ? p : root.resolve(s.substring(cut + 1));
               }
            } catch (Exception var5) {
               return p;
            }
         }
      } else {
         return p;
      }
   }

   private SkyPacks() {
   }

   public static String hdForTest() {
      SkyPacks.Sky s = current;
      if (s == null) {
         return "kein Himmel";
      } else {
         long used = 0L;

         for (Path p : s.hd.keySet()) {
            used += s.bytes(p);
         }

         return "faktor="
            + s.factor
            + " hd="
            + s.hd.size()
            + " laedt="
            + s.hdPending.size()
            + " fehler="
            + s.hdFailed.size()
            + " MB="
            + used / 1000000L
            + " geladenGesamt="
            + hdLoadedForTest;
      }
   }

   public static boolean hdReadyForTest() {
      SkyPacks.Sky s = current;
      return s != null && (s.factor <= 1 || !s.hd.isEmpty() && s.hdPending.isEmpty());
   }

   private static final class Layer {
      String name;
      Path source;
      Identifier texture;
      long seenNanos;
      int blend;
      boolean alwaysOn = true;
      int startIn;
      int endIn;
      int startOut;
      int endOut;
      boolean rotate = true;
      float speed = 1.0F;
      float ax = 1.0F;
      float ay = 0.0F;
      float az = 0.0F;
      boolean clear = true;
      boolean rainy;
      boolean thunder;
      int loopDays = 8;
      final List<float[]> days = new ArrayList<>();
      final List<float[]> heights = new ArrayList<>();
      int transition = 20;
      float condition = -1.0F;

      static SkyPacks.Layer parse(Properties p) {
         SkyPacks.Layer l = new SkyPacks.Layer();
         l.blend = blend(p.getProperty("blend", "add"));
         if (p.containsKey("startFadeIn") && p.containsKey("endFadeIn") && p.containsKey("endFadeOut")) {
            l.alwaysOn = false;
            l.startIn = tick(p.getProperty("startFadeIn"));
            l.endIn = tick(p.getProperty("endFadeIn"));
            l.endOut = tick(p.getProperty("endFadeOut"));
            if (p.containsKey("startFadeOut")) {
               l.startOut = tick(p.getProperty("startFadeOut"));
            } else {
               l.startOut = l.endOut - (l.endIn - l.startIn);
               if (l.startIn <= l.startOut && l.endIn >= l.startOut) {
                  l.startOut = l.endOut;
               }
            }
         }

         if (p.containsKey("rotate")) {
            l.rotate = Boolean.parseBoolean(p.getProperty("rotate").trim());
         }

         if (p.containsKey("speed")) {
            l.speed = parseFloat(p.getProperty("speed"), 1.0F);
         }

         if (p.containsKey("axis")) {
            String[] a = p.getProperty("axis").trim().split("\\s+");
            float x = a.length == 3 ? parseFloat(a[0], 0.0F) : 0.0F;
            float y = a.length == 3 ? parseFloat(a[1], 0.0F) : 0.0F;
            float z = a.length == 3 ? parseFloat(a[2], 0.0F) : 0.0F;
            if (x * x + y * y + z * z > 1.0E-5F) {
               float len = (float)Math.sqrt(x * x + y * y + z * z);
               l.ax = z / len;
               l.ay = y / len;
               l.az = -x / len;
            }
         }

         if (p.containsKey("weather")) {
            String w = p.getProperty("weather").trim().toLowerCase(Locale.ROOT);
            if (!w.isEmpty()) {
               l.clear = w.contains("clear");
               l.rainy = w.contains("rain");
               l.thunder = w.contains("thunder");
            }
         }

         if (p.containsKey("days")) {
            l.loopDays = Math.max(1, (int)parseFloat(p.getProperty("daysLoop", "8"), 8.0F));
            ranges(p.getProperty("days"), l.days);
         }

         if (p.containsKey("heights")) {
            ranges(p.getProperty("heights"), l.heights);
         }

         if (p.containsKey("transition")) {
            l.transition = Math.round(parseFloat(p.getProperty("transition"), 1.0F)) * 20;
         }

         l.condition = l.heights.isEmpty() ? 1.0F : -1.0F;
         return l;
      }

      boolean active(long dayTime, int timeOfDay) {
         if (!this.alwaysOn && between(timeOfDay, this.endOut, this.startIn)) {
            return false;
         } else if (this.days.isEmpty()) {
            return true;
         } else {
            long t = dayTime - this.startIn;

            while (t < 0L) {
               t += 24000L * this.loopDays;
            }

            int day = (int)(t / 24000L % this.loopDays);
            return contains(this.days, day);
         }
      }

      float fadeAlpha(int t) {
         if (this.alwaysOn || between(t, this.endIn, this.startOut)) {
            return 1.0F;
         } else if (between(t, this.startIn, this.endIn)) {
            return (float)cyclic(this.startIn, t) / Math.max(1, cyclic(this.startIn, this.endIn));
         } else {
            return between(t, this.startOut, this.endOut) ? 1.0F - (float)cyclic(this.startOut, t) / Math.max(1, cyclic(this.startOut, this.endOut)) : 0.0F;
         }
      }

      float weatherAlpha(float rain, float thunderLevel) {
         float a = 0.0F;
         if (this.clear) {
            a += 1.0F - rain;
         }

         if (this.rainy) {
            a += rain - thunderLevel;
         }

         if (this.thunder) {
            a += thunderLevel;
         }

         return Math.max(0.0F, Math.min(1.0F, a));
      }

      float angle(long dayTime, float skyAngle) {
         float dayStart = 0.0F;
         if (this.speed != Math.round(this.speed)) {
            long day = (dayTime + 18000L) / 24000L;
            dayStart = (float)day * (this.speed % 1.0F) % 1.0F;
         }

         return 360.0F * (dayStart + skyAngle * this.speed);
      }

      void tick(int y) {
         if (this.heights.isEmpty()) {
            this.condition = 1.0F;
         } else {
            boolean in = contains(this.heights, y);
            if (this.condition < 0.0F) {
               this.condition = in ? 1.0F : 0.0F;
            } else if (this.transition > 0) {
               this.condition = Math.max(0.0F, Math.min(1.0F, this.condition + (in ? 1.0F : -1.0F) / this.transition));
            }
         }
      }

      private static boolean between(int t, int from, int to) {
         if (t >= 0 && t < 24000) {
            return from <= to ? t >= from && t <= to : t >= from || t <= to;
         } else {
            return false;
         }
      }

      private static int cyclic(int from, int to) {
         return (to - from + 24000) % 24000;
      }

      private static int tick(String time) {
         String[] parts = time.trim().split(":");
         if (parts.length != 2) {
            return -1;
         } else {
            try {
               int h = Integer.parseInt(parts[0].trim());
               int m = Integer.parseInt(parts[1].trim());
               if (h >= 0 && h <= 23 && m >= 0 && m <= 59) {
                  h -= 6;
                  if (h < 0) {
                     h += 24;
                  }

                  return h * 1000 + (int)(m / 60.0F * 1000.0F);
               } else {
                  return -1;
               }
            } catch (NumberFormatException var4) {
               return -1;
            }
         }
      }

      private static int blend(String name) {
         String var1 = name.trim().toLowerCase(Locale.ROOT);

         return switch (var1) {
            case "subtract" -> 1;
            case "multiply" -> 2;
            case "dodge" -> 3;
            case "burn" -> 4;
            case "screen" -> 5;
            case "replace" -> 6;
            case "overlay" -> 7;
            case "alpha" -> 8;
            default -> 0;
         };
      }

      private static void ranges(String text, List<float[]> out) {
         for (String part : text.trim().split("\\s*,\\s*|\\s+")) {
            if (!part.isEmpty()) {
               int dash = part.indexOf(45, 1);

               try {
                  if (dash < 0) {
                     float v = Float.parseFloat(part);
                     out.add(new float[]{v, v});
                  } else {
                     float a = Float.parseFloat(part.substring(0, dash));
                     float b = Float.parseFloat(part.substring(dash + 1));
                     if (a <= b) {
                        out.add(new float[]{a, b});
                     }
                  }
               } catch (NumberFormatException var9) {
               }
            }
         }
      }

      private static boolean contains(List<float[]> ranges, float v) {
         for (float[] r : ranges) {
            if (v >= r[0] && v <= r[1]) {
               return true;
            }
         }

         return false;
      }

      private static float parseFloat(String s, float fallback) {
         try {
            return Float.parseFloat(s.trim());
         } catch (Exception var3) {
            return fallback;
         }
      }
   }

   private static final class Sky {
      final String pack;
      final boolean custom;
      volatile boolean noSun;
      volatile boolean noMoon;
      volatile List<SkyPacks.Layer> layers = List.of();
      volatile boolean parsed;
      volatile boolean cancelled;
      final AtomicInteger uploadsLeft = new AtomicInteger();
      volatile Identifier sunTex;
      volatile Identifier moonTex;
      final Set<Identifier> registered = new HashSet<>();
      volatile int factor = 1;
      final Map<Path, int[]> sizes = new ConcurrentHashMap<>();
      final Map<Path, Identifier> hd = new HashMap<>();
      final Set<Path> hdPending = ConcurrentHashMap.newKeySet();
      final Set<Path> hdFailed = ConcurrentHashMap.newKeySet();

      Sky(String pack) {
         this.pack = pack;
         this.custom = CustomSkies.isCustom(pack);
      }

      boolean ready() {
         return this.parsed && this.uploadsLeft.get() == 0;
      }

      void cancel() {
         this.cancelled = true;
         Minecraft.getInstance().execute(this::release);
      }

      void release() {
         for (Identifier id : this.registered) {
            Minecraft.getInstance().getTextureManager().release(id);
         }

         this.registered.clear();
         this.hd.clear();
      }

      private long lastSeen(Path source) {
         long t = 0L;

         for (SkyPacks.Layer l : this.layers) {
            if (source.equals(l.source)) {
               t = Math.max(t, l.seenNanos);
            }
         }

         return t;
      }

      void tickHd() {
         if (this.factor > 1 && this.ready() && !this.cancelled) {
            boolean on = ModConfig.get().skyHd && !FpsSaver.off("sky");
            long now = System.nanoTime();
            Iterator<Entry<Path, Identifier>> it = this.hd.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Path, Identifier> e = it.next();
               if (!on || now - this.lastSeen(e.getKey()) >= 25000000000L) {
                  Minecraft.getInstance().getTextureManager().release(e.getValue());
                  this.registered.remove(e.getValue());
                  it.remove();
               }
            }

            if (on) {
               long used = 0L;

               for (Path p : this.hd.keySet()) {
                  used += this.bytes(p);
               }

               for (Path p : this.hdPending) {
                  used += this.bytes(p);
               }

               for (SkyPacks.Layer l : this.layers) {
                  if (l.source != null && now - l.seenNanos <= 1500000000L) {
                     Path src = l.source;
                     if (!this.hd.containsKey(src) && !this.hdPending.contains(src) && !this.hdFailed.contains(src)) {
                        long b = this.bytes(src);
                        if (b > 0L && used + b <= 520000000L) {
                           used += b;
                           this.hdPending.add(src);
                           SkyPacks.LOADER.execute(() -> this.loadHd(src));
                        }
                     }
                  }
               }
            }
         }
      }

      private long bytes(Path p) {
         int[] wh = this.sizes.get(p);
         return wh == null ? 0L : 4L * wh[0] * wh[1];
      }

      private void loadHd(Path src) {
         if (this.cancelled) {
            this.hdPending.remove(src);
         } else {
            NativeImage img;
            try (InputStream in = Vault.open(src)) {
               img = PreviewTextures.readSubsampled(in.readAllBytes(), 1);
            } catch (OutOfMemoryError | Exception var8) {
               SkyPacks.LOGGER.warn("Himmels-Bild {} nicht in voller Aufloesung lesbar: {}", src.getFileName(), var8.toString());
               this.hdFailed.add(src);
               this.hdPending.remove(src);
               return;
            }

            Identifier id = Identifier.fromNamespaceAndPath("astrax", "skypack/hd" + SkyPacks.COUNTER.incrementAndGet());
            SkyPacks.UPLOADS
               .add(
                  () -> {
                     this.hdPending.remove(src);
                     if (!this.cancelled && ModConfig.get().skyHd) {
                        try {
                           Minecraft.getInstance()
                              .getTextureManager()
                              .register(id, this.custom ? Compat.smoothTexture("sky hd " + this.pack, img) : SkyGpu.texture("sky hd " + this.pack, img));
                           this.registered.add(id);
                           this.hd.put(src, id);
                           SkyPacks.hdLoadedForTest++;
                        } catch (RuntimeException var5) {
                           SkyPacks.LOGGER.warn("Himmels-Bild {} (HD) nicht hochgeladen: {}", id, var5.toString());
                           this.hdFailed.add(src);
                        }
                     } else {
                        img.close();
                     }
                  }
               );
         }
      }

      void tick(int y) {
         for (SkyPacks.Layer l : this.layers) {
            l.tick(y);
         }
      }

      void load() {
         try {
            Path root = PreviewTextures.packRootOf(this.pack).orElse(null);
            if (this.custom && root != null && Files.isRegularFile(root.resolve("astra_custom.properties"))) {
               Properties p = new Properties();

               try (InputStream in = Files.newInputStream(root.resolve("astra_custom.properties"))) {
                  p.load(in);
               }

               this.noSun = "false".equals(p.getProperty("sun", "true").trim());
               this.noMoon = "false".equals(p.getProperty("moon", "true").trim());
            }

            List<SkyPacks.Layer> out = new ArrayList<>();
            if (root != null) {
               this.read(root, out);
            }

            this.layers = out;
         } catch (OutOfMemoryError | Exception var8) {
            SkyPacks.LOGGER.warn("Himmel {} konnte nicht geladen werden: {}", this.pack, var8.toString());
            this.layers = List.of();
         }

         this.parsed = true;
      }

      private void read(Path root, List<SkyPacks.Layer> out) throws Exception {
         Path base = root.resolve("assets/minecraft");
         Path dir = hasProperties(base.resolve("optifine/sky")) ? base.resolve("optifine/sky/world0") : base.resolve("mcpatcher/sky/world0");
         if (Files.isDirectory(dir)) {
            List<Path> files;
            try (Stream<Path> s = Files.list(dir)) {
               files = s.filter(p -> p.getFileName().toString().matches("\\w+\\.properties"))
                  .sorted(Comparator.<Path>comparingInt(p -> number(p.getFileName().toString())).thenComparing(p -> p.getFileName().toString()))
                  .toList();
            }

            List<SkyPacks.Layer> layers = new ArrayList<>();
            List<Path> sources = new ArrayList<>();
            Iterator bytes = files.iterator();

            while (true) {
               String name;
               Properties props;
               while (true) {
                  if (!bytes.hasNext()) {
                     if (!layers.isEmpty() && !this.cancelled) {
                        long bytesx = 0L;
                        int maxSide = 0;

                        for (Path p : sources) {
                           int[] wh = imageSize(p);
                           if (wh != null) {
                              this.sizes.put(p, wh);
                              bytesx += 4L * wh[0] * wh[1];
                              maxSide = Math.max(maxSide, Math.max(wh[0], wh[1]));
                           }
                        }

                        int factor = 1;

                        while (bytesx / ((long)factor * factor) > 1200000000L || maxSide / factor > 8192) {
                           factor *= 2;
                        }

                        int maxOne = 0;

                        for (int[] wh : this.sizes.values()) {
                           maxOne = Math.max(maxOne, Math.max(wh[0], wh[1]));
                        }

                        this.factor = maxOne <= 8192 ? factor : 1;
                        Path env = root.resolve("assets/minecraft/textures/environment");
                        Path sunFile = Files.isRegularFile(env.resolve("celestial/sun.png")) ? env.resolve("celestial/sun.png") : env.resolve("sun.png");
                        Path moonFile = env.resolve("moon_phases.png");
                        List<Path> all = new ArrayList<>(sources);
                        if (Files.isRegularFile(sunFile)) {
                           all.add(sunFile);
                        }

                        if (Files.isRegularFile(moonFile)) {
                           all.add(moonFile);
                        }

                        Map<Path, Identifier> ids = new HashMap<>();

                        for (Path px : all) {
                           if (this.cancelled) {
                              return;
                           }

                           NativeImage img;
                           try (InputStream in = Vault.open(px)) {
                              img = PreviewTextures.readSubsampled(in.readAllBytes(), sources.contains(px) ? factor : 1);
                           } catch (OutOfMemoryError | Exception var29) {
                              SkyPacks.LOGGER.warn("Himmels-Bild {} nicht lesbar: {}", root.relativize(px), var29.toString());
                              continue;
                           }

                           Identifier id = Identifier.fromNamespaceAndPath("astrax", "skypack/" + SkyPacks.COUNTER.incrementAndGet());
                           ids.put(px, id);
                           this.uploadsLeft.incrementAndGet();
                           SkyPacks.UPLOADS
                              .add(
                                 () -> {
                                    try {
                                       if (this.cancelled) {
                                          img.close();
                                       } else {
                                          Minecraft.getInstance()
                                             .getTextureManager()
                                             .register(
                                                id,
                                                this.custom && !px.equals(sunFile) && !px.equals(moonFile)
                                                   ? Compat.smoothTexture("sky " + this.pack, img)
                                                   : SkyGpu.texture("sky " + this.pack, img)
                                             );
                                          this.registered.add(id);
                                       }
                                    } catch (RuntimeException var10x) {
                                       SkyPacks.LOGGER.warn("Himmels-Bild {} nicht hochgeladen: {}", id, var10x.toString());
                                    } finally {
                                       this.uploadsLeft.decrementAndGet();
                                    }
                                 }
                              );
                        }

                        this.sunTex = ids.get(sunFile);
                        this.moonTex = ids.get(moonFile);

                        for (SkyPacks.Layer l : layers) {
                           Identifier id = ids.get(l.source);
                           if (id != null) {
                              l.texture = id;
                              out.add(l);
                           }
                        }

                        return;
                     }

                     return;
                  }

                  Path f = (Path)bytes.next();
                  name = f.getFileName().toString().replace(".properties", "");
                  if (!name.equals("moon_phases") && !name.equals("sun")) {
                     props = new Properties();

                     try (InputStream in = Vault.open(f)) {
                        props.load(in);
                        break;
                     } catch (Exception var31) {
                     }
                  }
               }

               Path source = SkyPacks.linked(source(root, dir, props.getProperty("source")));
               if (source != null && Files.isRegularFile(source)) {
                  SkyPacks.Layer lx = SkyPacks.Layer.parse(props);
                  if (lx != null) {
                     lx.source = source;
                     lx.name = name;
                     layers.add(lx);
                     if (!sources.contains(source)) {
                        sources.add(source);
                     }
                  }
               }
            }
         }
      }

      private static boolean hasProperties(Path dir) {
         if (!Files.isDirectory(dir)) {
            return false;
         } else {
            try {
               boolean var2;
               try (Stream<Path> s = Files.walk(dir)) {
                  var2 = s.anyMatch(p -> p.getFileName().toString().endsWith(".properties"));
               }

               return var2;
            } catch (Exception var6) {
               return false;
            }
         }
      }

      private static int number(String file) {
         String digits = file.replace(".properties", "").replace("sky", "");

         try {
            return Integer.parseInt(digits);
         } catch (NumberFormatException var3) {
            return Integer.MAX_VALUE;
         }
      }

      private static Path source(Path root, Path dir, String src) {
         if (src == null) {
            return null;
         } else {
            src = src.trim();
            if (src.startsWith("./")) {
               return dir.resolve(src.substring(2));
            } else {
               String[] parts = src.split("/", 3);
               if (parts.length == 3 && parts[0].equals("assets")) {
                  return root.resolve("assets/" + parts[1] + "/" + parts[2]);
               } else {
                  Identifier id = Identifier.tryParse(src);
                  return id == null ? null : root.resolve("assets/" + id.getNamespace() + "/" + id.getPath());
               }
            }
         }
      }

      private static int[] imageSize(Path p) {
         try {
            int[] var2;
            try (InputStream in = Vault.open(p)) {
               var2 = PreviewTextures.imageSize(in.readNBytes(8192));
            }

            return var2;
         } catch (Exception var6) {
            return null;
         }
      }
   }
}
