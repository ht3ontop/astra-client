package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.Effects;
import com.astra.FrameProbe;
import com.astra.gui.AstraScreen;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.Identifier;

/**
 * ASTRA_ONLY=bench: a repeatable performance benchmark. A flat world at noon, a fixed third-person camera, ten
 * players in front of you (and you) wearing a cape (some animated), hat, wings, trail and aura, walking small
 * circles; a set of HUD modules on; particles. Prints frame times (avg FPS, 1% / 0.1% low, worst frame),
 * bytes allocated per frame on the render thread, client tick time (and how much of it Astra's tick listeners
 * take), the share of render-thread samples inside Astra code with the top Astra frames, and the same for the
 * Astra menu, Looks and Wardrobe (time to open + frame times while open). Lines start with "[astra-bench]".
 * Note: in a client gametest every frame also runs one game tick (lockstep), so numbers only compare to each other.
 */
final class PerfBench {
   private static final int PLAYERS = 10;
   private static final Identifier EARLY = Identifier.fromNamespaceAndPath("astra_bench", "early");
   private static final Identifier LATE = Identifier.fromNamespaceAndPath("astra_bench", "late");
   private static volatile boolean recTicks;
   private static final long[] T = new long[4];
   private static final List<long[]> TICKS = new ArrayList<>();
   private static final List<net.minecraft.client.player.RemotePlayer> CROWD = new ArrayList<>();
   private static volatile boolean moving;
   private static long tickNo;

   private PerfBench() {
   }

   private static void out(String s) {
      System.out.println("[astra-bench] " + s);
   }

   static void run(ClientGameTestContext context) {
      context.waitFor(client -> client.getOverlay() == null);
      Cosmetics.Cosmetic anim = seedAnimCape();
      context.runOnClient(client -> registerTickTimers());
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "kill @e[type=!player]", "effect give @a minecraft:speed infinite 0 true", "effect give @a minecraft:resistance infinite 0 true"}) {
            sp.getServer().runCommand(cmd);
         }

         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.framerateLimit().set(260);
            client.options.enableVsync().set(false);
            client.getWindow().updateVsync(false);
            client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            client.options.renderDistance().set(8);
            client.options.hideGui = false;
            client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            client.player.getAbilities().flying = false;
            // HUD modules (a typical PvP setup)
            Effects.fpsDisplay = true;
            Effects.keystrokes = true;
            Effects.keystrokesCps = true;
            Effects.cpsCounter = true;
            Effects.pingDisplay = true;
            Effects.armorHud = true;
            Effects.directionHud = true;
            Effects.comboCounter = true;
            Effects.reachDisplay = true;
            Effects.effectBars = true;
            Effects.nametagStyle = true;
            Effects.nametagPing = true;
            Effects.cosmeticPhysics = true;
            Effects.crosshairAddons = true;
            Effects.sprintDisplay = true;
            Effects.totemHud = true;
            Effects.keyOverlay = true;
            Effects.jumpCircles = true;
            Effects.dynLights = true;
            Effects.lagSpikeGuard = false;
         });
         context.waitTicks(40);
         double[] base = context.computeOnClient(c -> new double[]{c.player.getX(), c.player.getY(), c.player.getZ()});
         context.runOnClient(client -> {
            for (int i = 0; i < PLAYERS; i++) {
               UUID id = UUID.nameUUIDFromBytes(("astra-bench-" + i).getBytes(java.nio.charset.StandardCharsets.UTF_8));
               var p = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(id, "Bench" + i));
               p.setId(-700000 - i);
               p.snapTo(base[0] - 4 + (i % 5) * 2.0, base[1], base[2] + 5 + (i / 5) * 3.0, 180.0F, 0.0F);
               if (i % 2 == 0) {
                  p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
                  p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
               }

               var parts = com.astra.mixin.AvatarCustomisationAccessor.astra$customisation();
               p.getEntityData().set(parts, (byte)0x7F);
               client.level.addEntity(p);
               CROWD.add(p);
            }
         });
         // You stand still, the camera never moves: every frame shows the same scene.
         Runnable cam = () -> context.runOnClient(client -> {
            client.player.setPos(base[0], base[1], base[2]);
            client.player.setYRot(0.0F);
            client.player.setXRot(12.0F);
            client.player.setYHeadRot(0.0F);
         });
         cam.run();
         moving = true;

         // 1) plain: the same scene, nobody wears anything
         wear(context, null);
         context.waitTicks(200);
         Map<String, Object> plain = record(context, sp, 1500, "scene-plain");

         // 2) full: cosmetics on everyone
         wear(context, anim);
         context.waitTicks(400);
         Map<String, Object> full = record(context, sp, 2000, "scene-full");
         sample(context, 300, "scene-full");
         out("3D skin layer quads (all skins): " + context.computeOnClient(c -> com.astra.SkinLayers3D.meshCountForTest()));

         // 3) menus over the full scene
         menu(context, "menu-main", null);
         menu(context, "menu-looks", "LOOKS");
         menu(context, "menu-wardrobe", "WARDROBE");
         menu(context, "menu-modules", "MODULES");

         // 4) the full scene again (does anything stay slow after the menus?)
         Map<String, Object> after = record(context, sp, 1500, "scene-full-after-menus");

         // 5) crowd: 40 NoAI husks (no sun burning) and 6 armour stands behind the players, crit particles all the time
         for (int i = 0; i < 40; i++) {
            sp.getServer().runCommand(String.format(Locale.ROOT,
               "execute as @p at @s run summon minecraft:husk ~%.1f ~ ~%.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}",
               -7.0 + (i % 10) * 1.5, 11.0 + (i / 10) * 1.5));
         }
         for (int i = 0; i < 6; i++) {
            sp.getServer().runCommand(String.format(Locale.ROOT,
               "execute as @p at @s run summon minecraft:armor_stand ~%.1f ~ ~9 {ShowArms:1b,Rotation:[180f,0f],equipment:{chest:{id:\"minecraft:iron_chestplate\",count:1},head:{id:\"minecraft:golden_helmet\",count:1}}}",
               -5.0 + i * 2.0));
         }
         context.waitTicks(100);
         Map<String, Object> crowd = record(context, sp, 1500, "scene-crowd", "execute as @p at @s run particle minecraft:crit ~ ~1 ~8 4 1 4 0.4 40 force");
         sp.getServer().runCommand("kill @e[type=!player]");
         out(String.format(Locale.ROOT, "SUMMARY plain %.0f fps | full %.0f fps (1%% %.0f) | after menus %.0f fps | crowd %.0f fps (1%% %.0f)", plain.get("fps"), full.get("fps"), full.get("low1"), after.get("fps"), crowd.get("fps"), crowd.get("low1")));
         moving = false;
         wear(context, null);
      }
   }

   /** The first animated cape, its frames put in the cache from build/anim_capes (no download). */
   private static Cosmetics.Cosmetic seedAnimCape() {
      java.nio.file.Path zips = java.nio.file.Path.of("C:/Users/ht3ontop/Claude/medc/build/anim_capes");
      java.nio.file.Path cache = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra/anim_capes");
      for (Cosmetics.Cosmetic c : Cosmetics.all()) {
         if (!com.astra.styles.AnimCapes.is(c)) {
            continue;
         }

         String key = c.data().get("anim_cape").getAsString();
         java.nio.file.Path zip = zips.resolve(key + ".zip");
         if (!java.nio.file.Files.exists(zip)) {
            continue;
         }

         try {
            java.nio.file.Path dir = cache.resolve(key);
            java.nio.file.Files.createDirectories(dir);
            try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(java.nio.file.Files.newInputStream(zip))) {
               java.util.zip.ZipEntry e;
               while ((e = in.getNextEntry()) != null) {
                  if (e.getName().matches("f[0-9]{2}\\.jpg")) {
                     java.nio.file.Files.write(dir.resolve(e.getName()), in.readAllBytes());
                  }
               }
            }

            java.nio.file.Files.writeString(dir.resolve("sha256"), c.data().get("sha256").getAsString());
            out("animated cape " + c.id() + " " + key);
            return c;
         } catch (Exception ex) {
            out("anim cape seed failed " + ex);
         }
      }

      out("no animated cape found");
      return null;
   }

   private static final int[] CAPES = {9075, 9032, 9080, 9074, 9048};
   private static final int[] HATS = {9159, 9161, 9162, 9163, 9160};
   private static final int[] WINGS = {9402, 9409, 9403, 9417, 9404};
   private static final int[] TRAILS = {9330, 9331, 9332, 9302, 9333};
   private static final int[] AURAS = {9918, 9921, 9923};

   private static void wear(ClientGameTestContext context, Cosmetics.Cosmetic anim) {
      context.runOnClient(client -> {
         try {
            java.lang.reflect.Method set = Cosmetics.class.getDeclaredMethod("setOthers", UUID.class, com.google.gson.JsonObject.class);
            set.setAccessible(true);
            for (int i = 0; i < CROWD.size(); i++) {
               com.google.gson.JsonObject o = null;
               if (anim != null) {
                  o = new com.google.gson.JsonObject();
                  o.addProperty("cape", i % 3 == 0 ? anim.id() : CAPES[i % CAPES.length]);
                  o.addProperty("hat", HATS[i % HATS.length]);
                  o.addProperty("wings", WINGS[i % WINGS.length]);
                  o.addProperty("trail", TRAILS[i % TRAILS.length]);
                  o.addProperty("aura", AURAS[i % AURAS.length]);
               }

               set.invoke(null, CROWD.get(i).getUUID(), o);
            }
         } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
         }

         Cosmetics.pick("cape", anim == null ? 0 : anim.id());
         Cosmetics.pick("hat", anim == null ? 0 : HATS[0]);
         Cosmetics.pick("wings", anim == null ? 0 : WINGS[0]);
         Cosmetics.pick("trail", anim == null ? 0 : TRAILS[0]);
         Cosmetics.pick("aura", anim == null ? 0 : AURAS[0]);
      });
   }

   private static void registerTickTimers() {
      ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
      ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
      ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
      ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
      ClientTickEvents.START_CLIENT_TICK.register(EARLY, mc -> T[0] = System.nanoTime());
      ClientTickEvents.START_CLIENT_TICK.register(LATE, mc -> {
         T[1] = System.nanoTime();
         if (moving && mc.level != null) {
            tickNo++;
            for (int i = 0; i < CROWD.size(); i++) {
               var p = CROWD.get(i);
               double a = tickNo * 0.08 + i;
               p.setOldPosAndRot();
               int row = i / 5;
               double bx = (i % 5) * 2.0 - 4 + mc.player.getX();
               double bz = 5 + row * 3.0 + mc.player.getZ();
               p.setPos(bx + Math.cos(a) * 0.8, p.getY(), bz + Math.sin(a) * 0.8);
               p.setYRot((float)Math.toDegrees(a) + 180.0F);
               p.setYHeadRot(p.getYRot());
               p.yBodyRot = p.getYRot();
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(EARLY, mc -> T[2] = System.nanoTime());
      ClientTickEvents.END_CLIENT_TICK.register(LATE, mc -> {
         T[3] = System.nanoTime();
         if (recTicks) {
            synchronized (TICKS) {
               TICKS.add(new long[]{T[3] - T[0], T[1] - T[0], T[3] - T[2]});
            }
         }
      });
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

   private static long allocated(Thread t) {
      var mx = (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
      return mx.getThreadAllocatedBytes(t.threadId());
   }

   /** Records n frames (and the ticks in them). */
   private static Map<String, Object> record(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp, int n, String name) {
      return record(context, sp, n, name, null);
   }

   /** Records n frames; extra (a server command) runs every loop, e.g. a particle burst. */
   private static Map<String, Object> record(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp, int n, String name, String extra) {
      Thread render = context.computeOnClient(c -> Thread.currentThread());
      synchronized (TICKS) {
         TICKS.clear();
      }

      long[] g0 = gc();
      long a0 = allocated(render);
      long fn0 = context.computeOnClient(c -> FrameProbe.frameNo);
      long w0 = System.nanoTime();
      context.runOnClient(c -> {
         FrameProbe.recN = 0;
         FrameProbe.rec = new float[n];
         recTicks = true;
      });
      // until n frames are recorded (ticks run at the normal 20 per second, frames as fast as they can)
      int k = 0;
      while (context.computeOnClient(c -> FrameProbe.recN) < n && k < 2400) {
         context.waitTicks(5);
         if (k++ % 8 == 0) {
            sp.getServer().runCommand("execute as @p at @s run particle minecraft:end_rod ~ ~1 ~6 3 1 3 0.02 25 force");
         }
         if (extra != null) {
            sp.getServer().runCommand(extra);
         }
      }

      float[] fr = context.computeOnClient(c -> {
         recTicks = false;
         float[] r = Arrays.copyOf(FrameProbe.rec, FrameProbe.recN);
         FrameProbe.rec = null;
         return r;
      });
      long wall = System.nanoTime() - w0;
      long alloc = allocated(render) - a0;
      long frames = Math.max(1L, context.computeOnClient(c -> FrameProbe.frameNo) - fn0);
      long[] g1 = gc();
      Map<String, Object> m = stats(fr);
      List<long[]> ticks;
      synchronized (TICKS) {
         ticks = new ArrayList<>(TICKS);
      }

      double tickAvg = 0, startAvg = 0, endAvg = 0, tickMax = 0;
      for (long[] t : ticks) {
         tickAvg += t[0];
         startAvg += t[1];
         endAvg += t[2];
         tickMax = Math.max(tickMax, t[0]);
      }

      int tn = Math.max(1, ticks.size());
      int parts = context.computeOnClient(c -> c.particleEngine == null ? -1 : particleCount(c));
      out(String.format(Locale.ROOT, "%s: frames %d, avg %.1f fps, 1%% low %.1f fps, 0.1%% low %.1f fps, median %.2f ms, p99 %.2f ms, worst %.1f ms, wall %.1f s",
         name, fr.length, m.get("fps"), m.get("low1"), m.get("low01"), m.get("p50"), m.get("p99"), m.get("max"), wall / 1e9));
      out(String.format(Locale.ROOT, "%s: render-thread alloc %.1f KB/frame, GC %d runs %d ms, client tick avg %.3f ms max %.2f ms (Astra start-tick listeners %.3f ms, end-tick listeners %.3f ms), server tick %.2f ms, particles %d",
         name, alloc / 1024.0 / frames, g1[1] - g0[1], g1[0] - g0[0], tickAvg / tn / 1e6, tickMax / 1e6, startAvg / tn / 1e6, endAvg / tn / 1e6,
         sp.getServer().computeOnServer(s -> s.getAverageTickTimeNanos()) / 1e6, parts));
      return m;
   }

   private static int particleCount(net.minecraft.client.Minecraft c) {
      try {
         return Integer.parseInt(c.particleEngine.countParticles().replaceAll("[^0-9]", ""));
      } catch (RuntimeException e) {
         return -1;
      }
   }

   private static Map<String, Object> stats(float[] fr) {
      Map<String, Object> m = new HashMap<>();
      if (fr.length == 0) {
         m.put("fps", 0.0); m.put("low1", 0.0); m.put("low01", 0.0); m.put("p50", 0.0); m.put("p99", 0.0); m.put("max", 0.0);
         return m;
      }

      double sum = 0;
      for (float f : fr) {
         sum += f;
      }

      float[] s = fr.clone();
      Arrays.sort(s);
      int k1 = Math.max(1, s.length / 100);
      int k01 = Math.max(1, s.length / 1000);
      double s1 = 0, s01 = 0;
      for (int i = s.length - k1; i < s.length; i++) {
         s1 += s[i];
      }

      for (int i = s.length - k01; i < s.length; i++) {
         s01 += s[i];
      }

      m.put("fps", 1000.0 * s.length / sum);
      m.put("low1", 1000.0 / (s1 / k1));
      m.put("low01", 1000.0 / (s01 / k01));
      m.put("p50", (double)s[s.length / 2]);
      m.put("p99", (double)s[Math.min(s.length - 1, s.length * 99 / 100)]);
      m.put("max", (double)s[s.length - 1]);
      return m;
   }

   private static boolean astraFrame(StackTraceElement e) {
      return e.getClassName().startsWith("com.astra") || e.getMethodName().contains("astra$");
   }

   /** Render thread stack samples (every ~1 ms) for n frames: share inside Astra code, top Astra frames. */
   private static void sample(ClientGameTestContext context, int n, String name) {
      Thread render = context.computeOnClient(c -> Thread.currentThread());
      Map<String, Integer> inner = new HashMap<>();
      Map<String, Integer> outer = new HashMap<>();
      int[] cnt = new int[2];
      int[] wrapped = new int[1];
      volatileStop = false;
      Thread sampler = new Thread(() -> {
         while (!volatileStop) {
            StackTraceElement[] st = render.getStackTrace();
            cnt[0]++;
            String in = null;
            String ou = null;
            for (StackTraceElement e : st) {
               if (astraFrame(e)) {
                  String k = e.getClassName() + "." + e.getMethodName();
                  if (in == null) {
                     in = k;
                  }

                  ou = k;
               }
            }

            // Pure wrappers around vanilla drawing (crash guard, menu animation, nametag look) are not Astra's own time.
            if (in != null && (in.endsWith("astra$guardDraw") || in.contains("astra$animate") || in.endsWith("astra$look"))) {
               wrapped[0]++;
               in = null;
            }

            if (in != null) {
               cnt[1]++;
               inner.merge(in, 1, Integer::sum);
               outer.merge(ou, 1, Integer::sum);
            }

            try {
               Thread.sleep(1);
            } catch (InterruptedException ie) {
               return;
            }
         }
      }, "astra-bench-sampler");
      sampler.setDaemon(true);
      sampler.start();
      context.waitTicks(n);
      volatileStop = true;
      try {
         sampler.join();
      } catch (InterruptedException ignored) {
      }

      int total = Math.max(1, cnt[0]);
      out(String.format(Locale.ROOT, "%s samples: %d, inside Astra code %.1f%% (plus %.1f%% vanilla drawing inside Astra wrappers)", name, cnt[0], 100.0 * cnt[1] / total, 100.0 * wrapped[0] / total));
      outer.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(20)
         .forEach(e -> out(String.format(Locale.ROOT, "%s   entry %5.1f%% %s", name, 100.0 * e.getValue() / total, e.getKey())));
      inner.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25)
         .forEach(e -> out(String.format(Locale.ROOT, "%s   inner %5.1f%% %s", name, 100.0 * e.getValue() / total, e.getKey())));
   }

   private static volatile boolean volatileStop;

   private static void menu(ClientGameTestContext context, String name, String nav) {
      context.setScreen(() -> null);
      context.waitTicks(40);
      context.getInput().setCursorPos(640, 360);
      long[] openNs = new long[1];
      context.runOnClient(c -> {
         FrameProbe.recN = 0;
         FrameProbe.rec = new float[4000];
         long t0 = System.nanoTime();
         AstraScreen s = new AstraScreen(null);
         c.setScreen(s);
         if (nav != null) {
            s.showNavForTest(nav, null);
         }

         openNs[0] = System.nanoTime() - t0;
      });
      Thread render = context.computeOnClient(c -> Thread.currentThread());
      context.waitTicks(60);
      long a0 = allocated(render);
      int f0 = context.computeOnClient(c -> FrameProbe.recN);
      long fn0 = context.computeOnClient(c -> FrameProbe.frameNo);
      context.waitTicks(200);
      long alloc = allocated(render) - a0;
      long frames = Math.max(1L, context.computeOnClient(c -> FrameProbe.frameNo) - fn0);
      float[] fr = context.computeOnClient(c -> {
         float[] r = Arrays.copyOf(FrameProbe.rec, FrameProbe.recN);
         FrameProbe.rec = null;
         return r;
      });
      float first = 0;
      for (int i = 0; i < Math.min(3, fr.length); i++) {
         first = Math.max(first, fr[i]);
      }

      float firstSec = 0;
      for (int i = 0; i < Math.min(60, fr.length); i++) {
         firstSec = Math.max(firstSec, fr[i]);
      }

      int slow = 0;
      float firstSum = 0;
      for (int i = 0; i < Math.min(120, fr.length); i++) {
         firstSum += fr[i];
         if (fr[i] > 25.0F) {
            slow++;
         }
      }

      out(String.format(Locale.ROOT, "%s: first 120 frames: %d over 25 ms, took %.0f ms", name, slow, firstSum));
      Map<String, Object> m = stats(Arrays.copyOfRange(fr, Math.min(f0, fr.length), fr.length));
      out(String.format(Locale.ROOT, "%s: open (constructor+setScreen) %.1f ms, first frames worst %.1f ms, worst in first 60 frames %.1f ms; while open: avg %.1f fps, 1%% low %.1f fps, worst %.1f ms, alloc %.1f KB/frame",
         name, openNs[0] / 1e6, first, firstSec, m.get("fps"), m.get("low1"), m.get("max"), alloc / 1024.0 / frames));
      sample(context, 160, name);
      context.setScreen(() -> null);
   }

   /** ASTRA_ONLY=profshot: the Profiles page in all three looks at 854x480, 1280x720 and 1280x720 at GUI scale 3. */
   static void profilesShots(ClientGameTestContext context) {
      context.waitFor(client -> client.getOverlay() == null);
      context.runOnClient(client -> com.astra.Effects.screenshotPreview = false);
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         for (int[] size : new int[][]{{854, 480, 0}, {1280, 720, 0}, {1280, 720, 3}}) {
            context.runOnClient(client -> {
               client.getWindow().setWindowed(size[0], size[1]);
               client.options.guiScale().set(size[2]);
               client.resizeDisplay();
            });
            context.waitTicks(5);
            for (int look = 0; look < 3; look++) {
               int lk = look;
               context.runOnClient(client -> {
                  com.astra.MenuTheme.menuLook = lk;
                  if (!(client.screen instanceof AstraScreen)) {
                     client.setScreen(new AstraScreen(null));
                  }

                  com.astra.gui.MenuShell.labTest(lk, "MODULES", null);
                  ((AstraScreen)client.screen).goNavForTest("PROFILES");
               });
               context.waitTicks(15);
               context.takeScreenshot("prof-" + size[0] + "s" + size[2] + "-" + lk);
            }
         }

         context.setScreen(() -> null);
      }
   }
}
