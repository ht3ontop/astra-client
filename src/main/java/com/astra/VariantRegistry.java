package com.astra;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;

public final class VariantRegistry {
   private static Map<Category, List<Variant>> cached;
   private static String cachedSignature;
   private static volatile int generation;

   private VariantRegistry() {
   }

   private static volatile Map<Category, List<Variant>> ready;

   /** What get() answers on the game thread before the first scan is done: every list empty. */
   private static final Map<Category, List<Variant>> PENDING;

   static {
      Map<Category, List<Variant>> m = new java.util.EnumMap<>(Category.class);
      for (Category c : Category.values()) {
         m.put(c, List.of());
      }

      PENDING = java.util.Collections.unmodifiableMap(m);
   }

   /** True for the empty answer get() gives while the first scan still runs. */
   public static boolean pending(Map<Category, List<Variant>> variants) {
      return variants == PENDING;
   }
   private static volatile long checkedAt;
   private static volatile boolean checking;

   /**
    * The packs' variants. Once they were scanned this answers at once: looking for new or changed packs (one file
    * check per pack, hundreds of packs for some players) runs in the background at most every 5 s, so opening the
    * menu never waits for the disk. Only the very first scan (and one after invalidate()) waits.
    */
   public static Map<Category, List<Variant>> get() {
      Map<Category, List<Variant>> r = ready;
      if (r == null) {
         // The first scan reads thousands of style files: never on the game thread (the game hung on the
         // loading screen until Windows closed it). Scanned in the background; until then an empty list.
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.isSameThread()) {
            rescanSoon();
            return PENDING;
         }

         return refresh();
      }

      long now = System.currentTimeMillis();
      if (!checking && now - checkedAt > 5000L) {
         checking = true;
         checkedAt = now;
         Thread t = new Thread(() -> {
            try {
               refresh();
            } catch (RuntimeException ignored) {
            } finally {
               checking = false;
            }
         }, "Astra pack check");
         t.setDaemon(true);
         t.setPriority(Thread.MIN_PRIORITY);
         t.start();
      }

      return r;
   }

   private static synchronized Map<Category, List<Variant>> refresh() {
      String sig = signature();
      if (cached == null || !sig.equals(cachedSignature)) {
         cached = scan();
         cachedSignature = sig;
         generation++;
      }

      checkedAt = System.currentTimeMillis();
      ready = cached;
      return cached;
   }

   private static volatile boolean rescanning;
   private static volatile boolean rescanAgain;

   /** New or removed style files: scanned again in the background, the menu keeps the old list until then. */
   public static void rescanSoon() {
      if (rescanning) {
         rescanAgain = true;
         return;
      }

      rescanning = true;
      Thread t = new Thread(() -> {
         try {
            do {
               rescanAgain = false;
               synchronized (VariantRegistry.class) {
                  cached = null;
                  refresh();
               }
            } while (rescanAgain);
         } catch (RuntimeException e) {
            com.astra.AstraClient.LOGGER.warn("Astra pack rescan failed", e);
         } finally {
            rescanning = false;
         }
      }, "Astra pack rescan");
      t.setDaemon(true);
      t.setPriority(Thread.MIN_PRIORITY);
      t.start();
   }

   /**
    * Packs changed: scanned again in the background (the menu keeps the old list and swaps it when the new one is
    * ready, see generation()). Never blocks the game; with 3000+ style files a scan takes seconds.
    */
   public static void invalidate() {
      if (ready == null) {
         return;
      }

      rescanSoon();
   }

   /** Scans again and waits for it: only for a button the player pressed (Rescan) or right after a download. */
   public static synchronized Map<Category, List<Variant>> reloadNow() {
      cached = null;
      return refresh();
   }

   public static int generation() {
      return generation;
   }

   private static String signature() {
      StringBuilder sb = new StringBuilder();

      for (Path dir : List.of(Minecraft.getInstance().getResourcePackDirectory(), UserPacks.dir())) {
         if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
               for (Path p : s.sorted().toList()) {
                  String name = p.getFileName().toString();
                  if (!name.equals("astra")) {
                     sb.append(name)
                        .append(':')
                        .append(Files.getLastModifiedTime(p).toMillis())
                        .append(':')
                        .append(Files.isRegularFile(p) ? Files.size(p) : 0L)
                        .append('|');
                  }
               }
            } catch (IOException e) {
               sb.append("?");
            }
         }
      }

      return sb.toString();
   }

   public static void warmUp() {
      Thread t = new Thread(() -> {
         try {
            get();
            ItemTextures.all();
            ItemTextures.searchNames();
         } catch (Throwable e) {
            AstraClient.LOGGER.warn("Editor warm-up failed: {}", e.toString());
         }
      }, "astra warm-up");
      t.setDaemon(true);
      t.setPriority(1);
      t.start();
   }

   /** Every pack looks come from: bundled ones, with Astra+ your uploads and resource packs too. */
   public static List<ExternalPack> packs() {
      List<ExternalPack> packs = new ArrayList<>(ExternalPack.bundled());
      if (Vip.active()) {
         packs.addAll(UserPacks.scan());
         packs.addAll(ExternalPack.scan(Minecraft.getInstance().getResourcePackDirectory()));
         packs.addAll(PublicPacks.scan());
         packs.addAll(com.astra.styles.StyleCloud.looks());
      } else {
         packs.addAll(UserPacks.scan().stream().filter(p -> p.displayName.startsWith("Shared look")).toList());
         packs.addAll(PublicPacks.scan());
         packs.addAll(com.astra.styles.StyleCloud.looks());
      }

      return packs;
   }

   public static Map<Category, List<Variant>> scan() {
      List<ExternalPack> packs = new ArrayList<>(ExternalPack.bundled());
      if (Vip.active()) {
         packs.addAll(UserPacks.scan());
         packs.addAll(ExternalPack.scan(Minecraft.getInstance().getResourcePackDirectory()));
         packs.addAll(PublicPacks.scan());
         packs.addAll(com.astra.styles.StyleCloud.looks());
      } else {
         // Looks friends shared with a code still work without VIP.
         packs.addAll(UserPacks.scan().stream().filter(p -> p.displayName.startsWith("Shared look")).toList());
         packs.addAll(PublicPacks.scan());
         packs.addAll(com.astra.styles.StyleCloud.looks());
      }
      packs.addAll(AstraStyles.packs());
      Variant.classicGlintPack = packs.stream().filter(p -> p.key.equals(ExternalPack.key("Classic Glint"))).findFirst().orElse(null);
      ExternalPack vanillaPlus = packs.stream().filter(p -> p.key.equals(ExternalPack.key("Vanilla+ 3D Crystal 1.21"))).findFirst().orElse(null);
      Map<Category, List<Variant>> map = new EnumMap<>(Category.class);

      for (Category c : Category.values()) {
         if (c == Category.TOTEM_SIZE) {
            map.put(c, Variant.SizeVariant.all());
         } else if (c == Category.GUI) {
            List<Variant> gui = new ArrayList<>();
            gui.add(new Variant.Vanilla());
            // Packs with their own inventory: their whole GUI (containers, buttons) as one style.
            Set<String> seenGui = new HashSet<>();
            List<Variant> guiPacks = new ArrayList<>();
            for (ExternalPack p : packs) {
               Variant.PackVariant v = AstraStyles.allows(p, c) ? Variant.PackVariant.of(p, c) : null;
               if (v != null && (p.userAdded || p.fromFolder || !AstraConfig.isHidden(c, v)) && seenGui.add(p.key)) {
                  guiPacks.add(v);
               }
            }

            guiPacks.sort(Comparator.comparingInt(vx -> AstraConfig.sortKey(c, vx)));
            gui.addAll(guiPacks);

            for (Styles.Style s : GuiThemes.THEMES) {
               gui.add(new Variant.StyleVariant(s));
            }

            gui.add(new Variant.RecolourVariant(10320895));
            gui.add(new Variant.GuiGradientVariant(10320895, 3909631, 'v'));

            for (Styles.Style s : Styles.ALL) {
               gui.add(new Variant.StyleVariant(s));
            }

            gui.removeIf(vx -> !vx.isVanilla() && AstraConfig.isDeleted(c, vx.id));
            map.put(c, gui);
         } else if (c == Category.SKY) {
            List<Variant> sky = new ArrayList<>();
            sky.add(new Variant.Vanilla("Original"));
            sky.add(new Variant.RecolourVariant(10320895));

            for (Styles.Style s : Styles.ALL) {
               sky.add(new Variant.StyleVariant(s));
            }

            map.put(c, sky);
         } else {
            List<Variant> list = new ArrayList<>();
            list.add(c == Category.GLINT ? new Variant.Vanilla("Vanilla Glint") : new Variant.Vanilla());
            if (c == Category.CROSSHAIR) {
               for (CrosshairPresets.Preset p : CrosshairPresets.list()) {
                  list.add(new CrosshairPresets.PresetVariant(p));
               }
            }

            List<Variant> packVariants = new ArrayList<>();
            Set<String> seenKeys = new HashSet<>();

            for (ExternalPack p : packs) {
               Variant.PackVariant v = AstraStyles.allows(p, c) ? Variant.PackVariant.of(p, c) : null;
               if (v != null && (p.userAdded || p.fromFolder || !AstraConfig.isHidden(c, v)) && seenKeys.add(p.key)) {
                  if (c == Category.END_CRYSTAL && vanillaPlus != null && p.key.equals(ExternalPack.key("Aqua+"))) {
                     v.useIconFrom(vanillaPlus, Styles::purpleToCyan);
                  } else if (c == Category.END_CRYSTAL && p.find(List.of("item/end_crystal.png", "items/end_crystal.png")) == null) {
                     v.deriveCrystalIcon();
                  }

                  packVariants.add(v);
               }
            }

            packVariants.sort(Comparator.comparingInt(vx -> AstraConfig.sortKey(c, vx)));
            list.addAll(packVariants);
            if (c.drawable()) {
               for (String name : Drawings.list(c)) {
                  list.add(new Variant.DrawnVariant(c, name));
               }
            }

            if (c != Category.SHIELD && c != Category.FONT) {
               list.add(new Variant.RecolourVariant(10320895));

               for (Styles.Style s : Styles.ALL) {
                  list.add(new Variant.StyleVariant(s));
               }
            }

            list.removeIf(vx -> !vx.isVanilla() && AstraConfig.isDeleted(c, vx.id));
            map.put(c, list);
         }
      }

      return map;
   }

   public static Variant find(List<Variant> list, String id) {
      if (list != null && id != null) {
         for (Variant v : list) {
            if (v.id.equals(id)) {
               return v;
            }
         }

         if (id.startsWith("size:pct:") && list.stream().anyMatch(vx -> vx instanceof Variant.SizeVariant)) {
            return Variant.SizeVariant.percent(Variant.SizeVariant.percentOf(id));
         }

         if (id.startsWith("guigrad:") && list.stream().anyMatch(vx -> vx instanceof Variant.GuiGradientVariant)) {
            return Variant.GuiGradientVariant.of(id);
         } else {
            return id.startsWith("recolour:") && list.stream().anyMatch(vx -> vx instanceof Variant.RecolourVariant) ? Variant.RecolourVariant.of(id) : null;
         }
      } else {
         return null;
      }
   }
}
