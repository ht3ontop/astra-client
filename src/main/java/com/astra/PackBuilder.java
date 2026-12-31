package com.astra;

import com.astra.compat.Gui;
import com.astra.compat.Paths;
import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

public final class PackBuilder {
   public static final String FOLDER = "astra";
   public static final int VANILLA_SHIELD_COLOR = 8743230;
   private static final String PACK_ID = "file/astra";
   public static final String DISABLED_SHIELD = "entity/shield/astra_disabled.png";
   public static final String DISABLED_SHIELD_NOPATTERN = "entity/shield/astra_disabled_nopattern.png";
   private static final ExecutorService BUILDER = Executors.newSingleThreadExecutor(r -> {
      Thread th = new Thread(r, "Astra builder");
      th.setDaemon(true);
      return th;
   });
   public static final float LOW_FIRE_HEIGHT = 0.2F;

   private PackBuilder() {
   }

   public static int apply(
      Map<Category, String> selections,
      Map<Category, List<Variant>> variants,
      Map<Toggle, Boolean> toggles,
      int shieldColor,
      int disabledShieldColor,
      int cobwebOpacity
   ) throws IOException {
      PackBuilder.Built b = build(selections, variants, toggles, shieldColor, disabledShieldColor, cobwebOpacity);
      commitWhenIdle(b, new CompletableFuture<>());
      return b.written();
   }

   public static CompletableFuture<Integer> applyAsync(
      Map<Category, String> selections,
      Map<Category, List<Variant>> variants,
      Map<Toggle, Boolean> toggles,
      int shieldColor,
      int disabledShieldColor,
      int cobwebOpacity
   ) {
      Map<Category, String> sel = new EnumMap<>(Category.class);
      sel.putAll(selections);
      Map<Toggle, Boolean> tg = new EnumMap<>(Toggle.class);
      tg.putAll(toggles);
      Minecraft client = Minecraft.getInstance();
      return CompletableFuture.<PackBuilder.Built>supplyAsync(() -> {
         try {
            // Asked before the first pack scan was done: wait for it here, off the game thread.
            Map<Category, List<Variant>> vars = VariantRegistry.pending(variants) ? VariantRegistry.get() : variants;
            return build(sel, vars, tg, shieldColor, disabledShieldColor, cobwebOpacity);
         } catch (IOException e) {
            throw new CompletionException(e);
         }
      }, BUILDER).thenComposeAsync(b -> {
         CompletableFuture<Integer> done = new CompletableFuture<>();
         commitWhenIdle(b, done);
         return done;
      }, client);
   }

   /** Since when the newest pack waits to go in (for a log line when something keeps it out). */
   private static long waitSince;
   private static boolean waitLogged;

   /** The newest pack built: only that one is brought into the game (an older one waiting is dropped). */
   private static volatile PackBuilder.Built newest;

   /**
    * Brings a built pack into the game (on the game thread). The pack is built in a folder of its own and copied
    * into Astra's resource pack only while no reload reads that pack: building straight into it during a reload
    * (Apply pressed twice, F3+T, a server pack...) let that reload load a half-written pack (pictures missing), and
    * the next live change only looked at what differed from the pack it thought was loaded - the style never showed.
    * While a reload runs this waits for it instead of starting a second one.
    */
   private static void commitWhenIdle(PackBuilder.Built b, CompletableFuture<Integer> done) {
      Minecraft client = Minecraft.getInstance();
      if (b != newest) {
         // A newer Apply is on its way: it carries this change too.
         done.complete(b.written());
         return;
      }

      if (LiveStyles.reloadRunning(client) || !BUILD_LOCK.tryLock()) {
         if (waitSince == 0L) {
            waitSince = System.currentTimeMillis();
         } else if (!waitLogged && System.currentTimeMillis() - waitSince > 20000L) {
            waitLogged = true;
            AstraClient.LOGGER.warn("Styles still waiting to go in after 20 s: overlay {}, background reload {}, lock held {}",
               client.getOverlay() == null ? "none" : client.getOverlay().getClass().getName(), BackgroundReload.running(), BUILD_LOCK.isLocked());
         }

         CompletableFuture.runAsync(() -> {
         }, CompletableFuture.delayedExecutor(50L, java.util.concurrent.TimeUnit.MILLISECONDS)).thenRunAsync(() -> commitWhenIdle(b, done), client);
         return;
      }

      try {
         if (b != newest) {
            done.complete(b.written());
            return;
         }

         waitSince = 0L;
         waitLogged = false;
         Path live = client.getResourcePackDirectory().resolve(FOLDER);
         sync(b.root(), live, b.now());
         reloadIfChanged(new PackBuilder.Built(b.written(), LiveStyles.changed(b.now()), b.now(), live.resolve("assets"), b.root()));
         done.complete(b.written());
      } catch (Throwable e) {
         done.completeExceptionally(e);
      } finally {
         BUILD_LOCK.unlock();
      }
   }

   /** What Astra's resource pack folder holds now (path under assets/ -> checksum); null = not read yet. */
   private static java.util.Map<String, Long> inLiveFolder;

   /** Makes Astra's resource pack folder the same as the built one, writing only the files that changed. */
   private static void sync(Path built, Path live, java.util.Map<String, Long> now) throws IOException {
      Path from = built.resolve("assets");
      Path to = live.resolve("assets");
      java.util.Map<String, Long> have = inLiveFolder != null && Files.isDirectory(to) ? inLiveFolder : LiveStyles.snapshot(to);
      if (have == null) {
         have = java.util.Map.of();
      }

      Files.createDirectories(live);
      for (String top : new String[]{"pack.mcmeta", "pack.png"}) {
         Path f = built.resolve(top);
         if (Files.isRegularFile(f) && (!Files.isRegularFile(live.resolve(top)) || Files.mismatch(f, live.resolve(top)) != -1L)) {
            com.astra.AtomicIo.writeSync(live.resolve(top), Files.readAllBytes(f));
         }
      }

      for (var en : now.entrySet()) {
         if (!en.getValue().equals(have.get(en.getKey())) || !Files.isRegularFile(to.resolve(en.getKey()))) {
            Path dest = to.resolve(en.getKey());
            Files.createDirectories(dest.getParent());
            com.astra.AtomicIo.writeSync(dest, Files.readAllBytes(from.resolve(en.getKey())));
         }
      }

      for (String rel : have.keySet()) {
         if (!now.containsKey(rel)) {
            Files.deleteIfExists(to.resolve(rel));
         }
      }

      inLiveFolder = now;
   }

   private static void reloadIfChanged(PackBuilder.Built b) {
      Minecraft client = Minecraft.getInstance();
      PackRepository manager = client.getResourcePackRepository();
      List<String> now = new ArrayList<>(manager.getSelectedIds());
      // Astra's pack is on: style changes go on live, wherever the player put it among their own
      // packs (moving it back to the top meant a full reload on every change).
      boolean selected = now.contains(PACK_ID);
      Map<Category, String> missing = lastMissing;
      lastNotice = missing.isEmpty() ? null : "Style not found: " + String.join(", ", missing.keySet().stream().map(c -> c.displayName).toList())
         + (AstraStyles.syncing() ? " (still downloading from the Astra server - it goes on by itself once it is here)" : " (not downloaded - check your connection - or removed)");
      String above = selected ? coveringPack(client, manager, now, b.now()) : null;
      if (above != null) {
         // A pack of the player's own lies above Astra's and has the same picture (a PvP pack's inventory...): the
         // style only showed until the next reload / restart, and pressing Apply again changed nothing. Astra's pack
         // goes back on top (below server packs) and everything reloads once.
         AstraClient.LOGGER.info("Resource pack {} lies above Astra's and covers the styles: moving Astra's pack up", above);
         LiveStyles.loadedNow(b.assets(), b.now());
         LiveStyles.hideNextReload = true;
         LiveStyles.hiddenReloads++;
         enableAndReload(client);
      } else if (!b.changed() && selected) {
         AstraClient.LOGGER.info("Pack unchanged, no reload needed");
      } else if (selected && LiveStyles.applyLive(b.assets(), b.now())) {
         // Swapped in place, or only the parts of the game that use the changed files reloaded.
      } else {
         AstraClient.LOGGER.info("Styles need a full reload: {}", selected ? LiveStyles.lastRefusal : "Astra's pack wasn't on");
         LiveStyles.loadedNow(b.assets(), b.now());
         LiveStyles.hideNextReload = true;
         LiveStyles.hiddenReloads++;
         enableAndReload(client);
      }
   }

   /** What the player should know about the last Apply (a server pack covers it, a style wasn't found); null = nothing. */
   public static volatile String lastNotice;
   /** Picked styles the last build couldn't find (category -> style id): built again once they are here. */
   private static volatile Map<Category, String> lastMissing = Map.of();

   /**
    * A movable pack above Astra's that has one of the pictures Astra's pack puts in (its id), or null. A server
    * pack doing that can't be moved (unless "Styles over Server Packs" is on): that only sets lastNotice.
    */
   private static String coveringPack(Minecraft client, PackRepository manager, List<String> ids, Map<String, Long> files) {
      int me = ids.indexOf(PACK_ID);
      java.util.Set<String> movable = new java.util.HashSet<>();
      java.util.Set<String> server = new java.util.HashSet<>();
      for (int i = me + 1; i < ids.size(); i++) {
         net.minecraft.server.packs.repository.Pack p = manager.getPack(ids.get(i));
         if (p == null) {
            continue;
         }

         if (p.getPackSource() == net.minecraft.server.packs.repository.PackSource.SERVER || ids.get(i).startsWith("server")) {
            server.add(ids.get(i));
         } else if (!p.isFixedPosition()) {
            movable.add(ids.get(i));
         }
      }

      if (movable.isEmpty() && server.isEmpty() || files == null) {
         return null;
      }

      boolean serverCovers = false;
      var rm = client.getResourceManager();
      for (String rel : files.keySet()) {
         if (!rel.startsWith("minecraft/textures/") || !rel.endsWith(".png")) {
            continue;
         }

         List<net.minecraft.server.packs.resources.Resource> stack = rm.getResourceStack(
            net.minecraft.resources.Identifier.withDefaultNamespace(rel.substring("minecraft/".length()))
         );
         if (stack.isEmpty()) {
            continue;
         }

         String top = stack.get(stack.size() - 1).sourcePackId();
         if (movable.contains(top)) {
            return top;
         }

         serverCovers |= server.contains(top);
      }

      if (serverCovers && !com.astra.styles.StyleFx.stylesOverServer) {
         lastNotice = "This server's resource pack covers some of your styles - turn on \"Styles over Server Packs\" to see them";
      }

      return null;
   }

   /** After new styles came from the server: the pack is built again if a picked style was missing and is here now. */
   public static void retryMissing(Map<Category, List<Variant>> variants) {
      Map<Category, String> missing = lastMissing;
      if (missing.isEmpty() || VariantRegistry.pending(variants)) {
         return;
      }

      boolean found = false;
      for (var en : missing.entrySet()) {
         found |= en.getValue().equals(AstraConfig.get(en.getKey())) && VariantRegistry.find(variants.get(en.getKey()), en.getValue()) != null;
      }

      if (found) {
         AstraClient.LOGGER.info("A picked style that was missing is here now: building the pack again");
         Minecraft.getInstance().execute(() -> applyAsync(
            AstraConfig.all(), variants, AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
         ));
      }
   }

   private static long fingerprint(Path dir) {
      if (!Files.isDirectory(dir)) {
         return 0L;
      }

      CRC32 crc = new CRC32();

      try (Stream<Path> walk = Files.walk(dir)) {
         for (Path p : walk.filter(x$0 -> Files.isRegularFile(x$0)).sorted().toList()) {
            crc.update(dir.relativize(p).toString().getBytes(StandardCharsets.UTF_8));
            crc.update(Files.readAllBytes(p));
         }
      } catch (IOException e) {
         return -1L;
      }

      return crc.getValue();
   }

   /** Building and copying into Astra's pack never overlap (the game thread only tries, it never waits). */
   private static final java.util.concurrent.locks.ReentrantLock BUILD_LOCK = new java.util.concurrent.locks.ReentrantLock();

   /** Where the pack is built before it is copied into Astra's resource pack. */
   private static Path buildFolder() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("pack_build");
   }

   private static PackBuilder.Built build(
      Map<Category, String> selections,
      Map<Category, List<Variant>> variants,
      Map<Toggle, Boolean> toggles,
      int shieldColor,
      int disabledShieldColor,
      int cobwebOpacity
   ) throws IOException {
      BUILD_LOCK.lock();
      try {
         PackBuilder.Built b = buildLocked(selections, variants, toggles, shieldColor, disabledShieldColor, cobwebOpacity);
         newest = b;
         return b;
      } finally {
         BUILD_LOCK.unlock();
      }
   }

   private static PackBuilder.Built buildLocked(
      Map<Category, String> selections,
      Map<Category, List<Variant>> variants,
      Map<Toggle, Boolean> toggles,
      int shieldColor,
      int disabledShieldColor,
      int cobwebOpacity
   ) throws IOException {
      if (VariantRegistry.pending(variants)) {
         // Never write the pack from an empty style list (it would drop every style you picked).
         throw new IOException("the packs are still being scanned");
      }

      Minecraft client = Minecraft.getInstance();
      // What the game loaded at start is in Astra's resource pack; the new pack is built next to it.
      LiveStyles.rememberIfFirst(client.getResourcePackDirectory().resolve(FOLDER).resolve("assets"));
      Path root = buildFolder();

      BlockDrawings.ensureMigrated();
      deleteRecursively(root.resolve("assets"));
      Files.createDirectories(root);
      writeMcmeta(root);
      writeIcon(root);
      CustomSounds.writeInto(root);
      SoundPacks.writeInto(root);
      OldPotions.writeInto(root);
      Path textures = root.resolve("assets/minecraft/textures");
      int written = 0;
      Map<String, List<PackBuilder.RegionJob>> regionJobs = new LinkedHashMap<>();
      Map<Category, String> missing = new EnumMap<>(Category.class);
      boolean legacy = toggles.getOrDefault(Toggle.LEGACY_GLINT, false) && (Variant.legacyGlintAvailable() || LegacyGlint.await(8000L) != null);
      Variant.legacyGlint = legacy;

      for (Category c : Category.values()) {
         String id = selections.getOrDefault(c, "vanilla");
         Variant v = VariantRegistry.find(variants.get(c), id);
         if (v == null && !"vanilla".equals(id)) {
            missing.put(c, id);
         }

         boolean legacyVanilla = legacy && c == Category.GLINT && (v == null || v.isVanilla());
         if (legacyVanilla) {
            v = new Variant.Vanilla();
         }

         if (v != null && (!v.isVanilla() || legacyVanilla)) {
            // Crystals with "3D in hotbar" off: only the crystal in the world, the item keeps its normal look.
            boolean entityOnly = c == Category.END_CRYSTAL && toggles.getOrDefault(Toggle.CRYSTAL_ENTITY_ONLY, false);
            for (Category.Target t : c.targets) {
               if (entityOnly && (t.path().startsWith("item/") || t.path().startsWith("items/"))) {
                  continue;
               }

               if (t.region() != null) {
                  regionJobs.computeIfAbsent(t.path(), k -> new ArrayList<>()).add(new PackBuilder.RegionJob(v, t));
               } else {
                  boolean still = c == Category.ENDER_PEARL && toggles.getOrDefault(Toggle.STILL_PEARLS, false)
                     || c == Category.FIRE && toggles.getOrDefault(Toggle.STILL_FIRE, false);

                  try (NativeImage img = still ? firstFrame(v.loadImage(t)) : v.loadImage(t)) {
                     if (img != null) {
                        Path dest = textures.resolve(t.path());
                        Files.createDirectories(dest.getParent());
                        img.writeToFile(dest);
                        byte[] meta = still ? null : v.loadMeta(t);
                        if (meta != null) {
                           com.astra.AtomicIo.write(dest.resolveSibling(dest.getFileName() + ".mcmeta"), meta);
                        }

                        written++;
                     }
                  } catch (IOException e) {
                     AstraClient.LOGGER.warn("Failed to write {} for {}: {}", new Object[]{t.path(), v.name, e.toString()});
                  }
               }
            }

            for (String model : c.models) {
               if (entityOnly && model.startsWith("models/item/")) {
                  continue;
               }

               try {
                  byte[] bytes = withParticle(v.loadModel(model));
                  if (bytes != null) {
                     Path dest = root.resolve("assets/minecraft").resolve(model);
                     Files.createDirectories(dest.getParent());
                     com.astra.AtomicIo.write(dest, bytes);
                     written++;
                  }
               } catch (IOException e) {
                  AstraClient.LOGGER.warn("Failed to write {} for {}: {}", new Object[]{model, v.name, e.toString()});
               }
            }
         }
      }

      Variant shield = VariantRegistry.find(variants.get(Category.SHIELD), selections.getOrDefault(Category.SHIELD, "vanilla"));
      boolean packShield = shield instanceof Variant.PackVariant;
      int tint = shieldColor >= 0 ? shieldColor : (packShield ? 8743230 : -1);
      Variant shieldLook = shield != null ? shield : new Variant.Vanilla();
      if (tint >= 0) {
         written += writeTintedShield(textures, shieldLook, tint, null);
      }

      if (disabledShieldColor >= 0) {
         written += writeTintedShield(
            textures, shieldLook, disabledShieldColor, new String[]{"entity/shield/astra_disabled_nopattern.png", "entity/shield/astra_disabled.png"}
         );
      }

      boolean stillFire = toggles.getOrDefault(Toggle.STILL_FIRE, false);
      if (toggles.getOrDefault(Toggle.LOW_FIRE, false) || stillFire) {
         Variant fire = VariantRegistry.find(variants.get(Category.FIRE), selections.getOrDefault(Category.FIRE, "vanilla"));
         written += writeLowFire(textures, fire != null ? fire : new Variant.Vanilla(), toggles.getOrDefault(Toggle.LOW_FIRE, false), stillFire);
      }

      Variant glowstone = VariantRegistry.find(variants.get(Category.GLOWSTONE), selections.getOrDefault(Category.GLOWSTONE, "vanilla"));
      if (glowstone != null && !glowstone.isVanilla()) {
         written += writeGlowstoneDust(textures, glowstone);
      }

      try {
         written += writeDrawnBlockFaces(
            root,
            textures,
            Category.OBSIDIAN,
            "obsidian",
            VariantRegistry.find(variants.get(Category.OBSIDIAN), selections.getOrDefault(Category.OBSIDIAN, "vanilla"))
         );
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Couldn't write the obsidian top/bottom: {}", e.toString());
      }

      if (toggles.getOrDefault(Toggle.GLOW_ORES, false)) {
         written += writeGlowOres(root, textures);
      }

      if (toggles.getOrDefault(Toggle.NO_EXPLOSION_PARTICLES, false)) {
         written += writeNoExplosionParticles(textures);
      }

      if (cobwebOpacity < 100) {
         Variant web = VariantRegistry.find(variants.get(Category.COBWEB), selections.getOrDefault(Category.COBWEB, "vanilla"));
         written += writeCobwebOpacity(textures, web != null ? web : new Variant.Vanilla(), cobwebOpacity);
      }

      Variant sky = VariantRegistry.find(variants.get(Category.SKY), selections.getOrDefault(Category.SKY, "vanilla"));
      Variant gui = VariantRegistry.find(variants.get(Category.GUI), selections.getOrDefault(Category.GUI, "vanilla"));
      if (gui instanceof Variant.StyleVariant gs) {
         written += GuiThemes.write(textures, gs.style.op());
      }

      if (gui instanceof Variant.RecolourVariant gr) {
         written += GuiThemes.write(textures, c -> Variant.RecolourVariant.recolour(c, gr.color));
      }

      if (gui instanceof Variant.GuiGradientVariant gg) {
         written += GuiThemes.writeGradient(textures, gg.a, gg.b, gg.dir);
      }

      if (gui instanceof Variant.PackVariant gp) {
         written += GuiThemes.writeFromPack(textures, gp.pack);
      }

      IntUnaryOperator skyOp = SkyTint.opFor(sky);
      if (skyOp != null) {
         written += SkyTint.write(root, skyOp);
      }

      written += PackSky.writeInto(root);

      try {
         byte[] vsh = Variant.readVanillaAsset("shaders/core/entity.vsh");
         String patched = DamageTint.patchShader(vsh == null ? null : new String(vsh, StandardCharsets.UTF_8));
         if (patched != null) {
            Path dest = root.resolve("assets/minecraft/shaders/core/entity.vsh");
            Files.createDirectories(dest.getParent());
            com.astra.AtomicIo.writeString(dest, patched);
            written++;
         }
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Couldn't write the gradient shader: {}", e.toString());
      }

      Path itemModels = root.resolve("assets/minecraft/models/item");
      writeGappleModels(itemModels, toggles.getOrDefault(Toggle.SMALLER_GAPS, false));
      if (toggles.getOrDefault(Toggle.SMALLER_PEARLS, false)) {
         written += writeSmallPearl(itemModels);
      }

      writeShieldModels(itemModels, toggles.getOrDefault(Toggle.SMALL_SHIELD, false), toggles.getOrDefault(Toggle.SIDE_SHIELD, false), packShield);
      written += 4;

      for (String id : ItemTextures.drawn()) {
         ItemTextures.Entry item = ItemTextures.get(id);
         if (item != null) {
            try {
               written += writeDrawnTextures(root, textures, item, ItemTextures.file(id), ItemTextures.frameTime(id), k -> ItemTextures.faceFile(id, k));
            } catch (IOException e) {
               AstraClient.LOGGER.warn("Failed to write drawn item {}: {}", id, e.toString());
            }

            Category.Target worn = WornArmour.wornTarget(id);
            if (worn != null) {
               regionJobs.computeIfAbsent(worn.path(), k -> new ArrayList<>()).add(new PackBuilder.RegionJob(ItemTextures.wornVariant(id, worn), worn));
            }
         }
      }

      for (Entry<String, String> b : BlockDrawings.allPicked().entrySet()) {
         ItemTextures.Entry block = ItemTextures.anyItem(b.getKey());
         if (block != null) {
            String id = b.getKey();
            String name = b.getValue();

            try {
               written += writeDrawnTextures(
                  root,
                  textures,
                  block,
                  BlockDrawings.dir(id).resolve(name + ".png"),
                  BlockDrawings.frameTime(id, name),
                  k -> BlockDrawings.faceFile(id, name, k)
               );
            } catch (IOException e) {
               AstraClient.LOGGER.warn("Failed to write drawn block {}: {}", id, e.toString());
            }
         }
      }

      // Looks › Add Item: items you added yourself
      written += CustomLooks.writeInto(textures);

      for (Entry<String, List<PackBuilder.RegionJob>> e : regionJobs.entrySet()) {
         try {
            if (writeComposite(textures.resolve(e.getKey()), e.getKey(), e.getValue())) {
               written++;
            }
         } catch (IOException ex) {
            AstraClient.LOGGER.warn("Failed to build {}: {}", e.getKey(), ex.toString());
         }
      }

      written += Cosmetics.writeHats(root);
      written += CreatorIcons.writeSlots(root);
      if (!toggles.getOrDefault(Toggle.NO_ANIMATIONS, false)) {
         written += Animations.write(textures);
      }

      Paths.relocate(textures);
      ConfigSync.push();
      java.util.Map<String, Long> now = LiveStyles.snapshot(root.resolve("assets"));
      lastMissing = missing;
      if (!missing.isEmpty()) {
         AstraClient.LOGGER.warn("Picked styles not found (not downloaded yet or removed): {}", missing);
         // A fresh install / new PC: the Astra server's styles may not be here yet. Fetch them; the pack is built
         // again once they are (retryMissing).
         AstraStyles.refresh(false);
      }

      return new PackBuilder.Built(written, LiveStyles.changed(now), now, root.resolve("assets"), root);
   }

   private static int writeDrawnTextures(Path root, Path textures, ItemTextures.Entry item, Path main, int frameTime, Function<String, Path> faceFile) throws IOException {
      int written = 0;
      Path dest = textures.resolve(item.texture());
      if (Files.isRegularFile(main)) {
         Files.createDirectories(dest.getParent());
         Files.copy(main, dest, StandardCopyOption.REPLACE_EXISTING);
         Path meta = dest.resolveSibling(dest.getFileName() + ".mcmeta");
         if (frameTime > 0) {
            com.astra.AtomicIo.write(meta, Drawings.animationMeta(frameTime));
         } else {
            Files.deleteIfExists(meta);
         }

         written++;
      }

      Map<String, String> newFaces = new LinkedHashMap<>();

      for (ItemTextures.Face f : ItemTextures.faces(item)) {
         if (!f.key().equals("main") && Files.isRegularFile(faceFile.apply(f.key()))) {
            String tex = f.texture() != null ? f.texture() : ItemTextures.newFaceTexture(item.id(), f.key());
            Path fd = textures.resolve(tex);
            Files.createDirectories(fd.getParent());
            Files.copy(faceFile.apply(f.key()), fd, StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(fd.resolveSibling(fd.getFileName() + ".mcmeta"));
            if (f.texture() == null) {
               newFaces.put(f.key(), "minecraft:" + tex.substring(0, tex.length() - 4));
            }

            written++;
         }
      }

      if (!newFaces.isEmpty()) {
         written += writeTopBottomModel(root, item.id(), newFaces);
      }

      return written;
   }

   private static int writeTopBottomModel(Path root, String id, Map<String, String> faces) throws IOException {
      String side = "minecraft:block/" + id;
      String json = "{\n  \"parent\": \"minecraft:block/cube_bottom_top\",\n  \"textures\": {\n    \"top\": \""
         + faces.getOrDefault("top", side)
         + "\",\n    \"bottom\": \""
         + faces.getOrDefault("bottom", side)
         + "\",\n    \"side\": \""
         + side
         + "\"\n  }\n}\n";
      Path model = root.resolve("assets/minecraft/models/block/" + id + ".json");
      Files.createDirectories(model.getParent());
      com.astra.AtomicIo.writeString(model, json);
      return 1;
   }

   private static int writeDrawnBlockFaces(Path root, Path textures, Category c, String id, Variant v) throws IOException {
      if (!(v instanceof Variant.DrawnVariant d)) {
         return 0;
      } else {
         LinkedHashMap faces = new LinkedHashMap();
         int written = 0;

         for (String key : new String[]{"top", "bottom"}) {
            try (NativeImage img = Drawings.loadPart(c, d.drawingName, key)) {
               if (img != null) {
                  String tex = ItemTextures.newFaceTexture(id, key);
                  Path dest = textures.resolve(tex);
                  Files.createDirectories(dest.getParent());
                  img.writeToFile(dest);
                  faces.put(key, "minecraft:" + tex.substring(0, tex.length() - 4));
                  written++;
               }
            }
         }

         if (!faces.isEmpty()) {
            written += writeTopBottomModel(root, id, faces);
         }

         return written;
      }
   }

   private static void writeGappleModels(Path dir, boolean small) throws IOException {
      String display = !small
         ? ""
         : ",\n  \"display\": {\n    \"firstperson_righthand\": { \"rotation\": [0, -90, 25], \"translation\": [1.13, 2, 1.13], \"scale\": [0.4, 0.4, 0.4] },\n    \"firstperson_lefthand\": { \"rotation\": [0, 90, -25], \"translation\": [1.13, 2, 1.13], \"scale\": [0.4, 0.4, 0.4] }\n  }";
      String json = "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": { \"layer0\": \"minecraft:item/golden_apple\" }" + display + "\n}\n";
      Files.createDirectories(dir);
      com.astra.AtomicIo.writeString(dir.resolve("golden_apple.json"), json);
      com.astra.AtomicIo.writeString(dir.resolve("enchanted_golden_apple.json"), json);
   }

   private static int writeSmallPearl(Path dir) throws IOException {
      String json = "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": { \"layer0\": \"minecraft:item/ender_pearl\" },\n  \"display\": {\n    \"firstperson_righthand\": { \"rotation\": [0, -90, 25], \"translation\": [1.13, 2, 1.13], \"scale\": [0.4, 0.4, 0.4] },\n    \"firstperson_lefthand\": { \"rotation\": [0, 90, -25], \"translation\": [1.13, 2, 1.13], \"scale\": [0.4, 0.4, 0.4] }\n  }\n}\n";
      Files.createDirectories(dir);
      com.astra.AtomicIo.writeString(dir.resolve("ender_pearl.json"), json);
      return 1;
   }

   private static int writeTintedShield(Path textures, Variant shield, int color, String[] destPaths) {
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int n = 0;

      for (int ti = 0; ti < Category.SHIELD.targets.size(); ti++) {
         Category.Target t = Category.SHIELD.targets.get(ti);
         String destPath = destPaths != null ? destPaths[ti] : t.path();

         try (NativeImage img = shield.loadImage(t)) {
            if (img != null) {
               float maxL = 1.0F;

               for (int y = 0; y < img.getHeight(); y++) {
                  for (int x = 0; x < img.getWidth(); x++) {
                     int c = Gui.px(img, x, y);
                     if (c >>> 24 != 0) {
                        maxL = Math.max(maxL, luminance(c));
                     }
                  }
               }

               for (int y = 0; y < img.getHeight(); y++) {
                  for (int x = 0; x < img.getWidth(); x++) {
                     int c = Gui.px(img, x, y);
                     float k = luminance(c) / maxL;
                     int nr = Math.min(255, Math.round(r * k));
                     int ng = Math.min(255, Math.round(g * k));
                     int nb = Math.min(255, Math.round(b * k));
                     Gui.setPx(img, x, y, c & 0xFF000000 | nr << 16 | ng << 8 | nb);
                  }
               }

               Path dest = textures.resolve(destPath);
               Files.createDirectories(dest.getParent());
               img.writeToFile(dest);
               n++;
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Failed to tint {}: {}", destPath, e.toString());
         }
      }

      return n;
   }

   static byte[] withParticle(byte[] model) {
      if (model == null) {
         return null;
      }

      try {
         JsonElement root = JsonParser.parseString(new String(model, StandardCharsets.UTF_8));
         if (!root.isJsonObject() || root.getAsJsonObject().has("parent")) {
            return model;
         }

         JsonObject textures = root.getAsJsonObject().getAsJsonObject("textures");
         if (textures == null || textures.has("particle") || textures.isEmpty()) {
            return model;
         }

         for (Entry<String, JsonElement> e : textures.entrySet()) {
            if (e.getValue().isJsonPrimitive() && !e.getValue().getAsString().startsWith("#")) {
               textures.add("particle", e.getValue());
               return root.toString().getBytes(StandardCharsets.UTF_8);
            }
         }
      } catch (RuntimeException var5) {
      }

      return model;
   }

   static NativeImage firstFrame(NativeImage img) {
      if (img == null) {
         return null;
      } else {
         int w = img.getWidth();
         int h = img.getHeight();
         if (h > w && h % w == 0) {
            NativeImage out = firstFrameCopy(img);
            img.close();
            return out;
         } else {
            return img;
         }
      }
   }

   static NativeImage firstFrameCopy(NativeImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      int fh = h > w && h % w == 0 ? w : h;
      NativeImage out = new NativeImage(w, fh, true);

      for (int y = 0; y < fh; y++) {
         for (int x = 0; x < w; x++) {
            Gui.setPx(out, x, y, Gui.px(img, x, y));
         }
      }

      return out;
   }

   private static int writeGlowstoneDust(Path textures, Variant glowstone) {
      try (NativeImage block = firstFrame(glowstone.loadImage(Category.GLOWSTONE.targets.get(0)))) {
         byte[] dustBytes = Variant.readVanilla("item/glowstone_dust.png");
         if (block != null && dustBytes != null) {
            try (NativeImage dust = NativeImage.read(dustBytes)) {
               int[] px = WornArmour.matchColours(WornArmour.pixels(dust), WornArmour.pixels(block));

               try (NativeImage out = WornArmour.toImage(px, dust.getWidth(), dust.getHeight())) {
                  Path dest = textures.resolve("item/glowstone_dust.png");
                  Files.createDirectories(dest.getParent());
                  out.writeToFile(dest);
               }
            }

            return 1;
         } else {
            return 0;
         }
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Failed to colour glowstone dust: {}", e.toString());
         return 0;
      }
   }

   private static int writeCobwebOpacity(Path textures, Variant web, int opacity) {
      Category.Target t = Category.COBWEB.targets.get(0);

      try (NativeImage img = web.loadImage(t)) {
         if (img == null) {
            return 0;
         }

         for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
               int c = Gui.px(img, x, y);
               int a = (c >>> 24) * opacity / 100;
               Gui.setPx(img, x, y, a << 24 | c & 16777215);
            }
         }

         Path dest = textures.resolve(t.path());
         Files.createDirectories(dest.getParent());
         img.writeToFile(dest);
         byte[] meta = web.loadMeta(t);
         if (meta != null) {
            com.astra.AtomicIo.write(dest.resolveSibling(dest.getFileName() + ".mcmeta"), meta);
         }

         return 1;
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Failed to write see-through cobweb: {}", e.toString());
         return 0;
      }
   }

   /** ore texture, the plain block under the specks (null = the whole texture glows) */
   private static final String[][] GLOW_ORES = {
      {"coal_ore", "stone"}, {"deepslate_coal_ore", "deepslate"}, {"copper_ore", "stone"}, {"deepslate_copper_ore", "deepslate"},
      {"iron_ore", "stone"}, {"deepslate_iron_ore", "deepslate"}, {"gold_ore", "stone"}, {"deepslate_gold_ore", "deepslate"},
      {"redstone_ore", "stone"}, {"deepslate_redstone_ore", "deepslate"}, {"lapis_ore", "stone"}, {"deepslate_lapis_ore", "deepslate"},
      {"diamond_ore", "stone"}, {"deepslate_diamond_ore", "deepslate"}, {"emerald_ore", "stone"}, {"deepslate_emerald_ore", "deepslate"},
      {"nether_gold_ore", "netherrack"}, {"nether_quartz_ore", "netherrack"}
   };

   /** Blocks that get the glow layer (they draw with the cutout layer, see AstraClient). */
   public static net.minecraft.world.level.block.Block[] glowOreBlocks() {
      return java.util.Arrays.stream(GLOW_ORES).map(o -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(o[0])))
         .toArray(net.minecraft.world.level.block.Block[]::new);
   }

   /**
    * Glowing ores: each ore gets a second layer with only its specks (what differs from plain stone), drawn at full
    * brightness, so ores light up in dark caves.
    */
   private static int writeGlowOres(Path root, Path textures) {
      int n = 0;
      int level = Math.max(1, Math.min(4, Effects.glowOreLevel));
      float bright = level == 1 ? 0.6F : level == 2 ? 0.8F : 1.0F;
      int emission = level == 1 ? 6 : level == 2 ? 10 : 15;
      for (String[] o : GLOW_ORES) {
         try {
            Path own = textures.resolve("block/" + o[0] + ".png");
            byte[] oreBytes = Files.isRegularFile(own) ? Files.readAllBytes(own) : Variant.readVanillaAsset("textures/block/" + o[0] + ".png");
            byte[] baseBytes = Variant.readVanillaAsset("textures/block/" + o[1] + ".png");
            if (oreBytes == null) {
               continue;
            }

            try (NativeImage ore = NativeImage.read(oreBytes); NativeImage base = baseBytes == null ? null : NativeImage.read(baseBytes)) {
               int size = Math.min(ore.getWidth(), ore.getHeight());
               try (NativeImage out = new NativeImage(size, size, true)) {
                  int bf = base == null ? 1 : Math.min(base.getWidth(), base.getHeight());
                  int lit = 0;
                  for (int y = 0; y < size; y++) {
                     for (int x = 0; x < size; x++) {
                        int c = Gui.px(ore, x, y);
                        boolean glow = (c >>> 24) >= 26 && (base == null || dist(c, Gui.px(base, x * bf / size, y * bf / size)) > 40.0);
                        Gui.setPx(out, x, y, glow ? 0xFF000000 | c & 0xFFFFFF : 0);
                        lit += glow ? 1 : 0;
                     }
                  }

                  if (lit == 0 || lit > size * size * 0.6) {
                     continue; // nothing to tell apart (or a pack that changes the stone too)
                  }

                  shapeGlow(out, size, bright, level == 4);

                  Path dest = textures.resolve("block/astra_glow/" + o[0] + ".png");
                  Files.createDirectories(dest.getParent());
                  out.writeToFile(dest);
               }
            }

            String model = "{\"parent\":\"minecraft:block/block\",\"textures\":{\"particle\":\"minecraft:block/" + o[0] + "\",\"all\":\"minecraft:block/" + o[0]
               + "\",\"glow\":\"minecraft:block/astra_glow/" + o[0] + "\"},\"elements\":[" + cube("#all", false) + "," + cube("#glow", emission) + "]}";
            Path m = root.resolve("assets/minecraft/models/block/" + o[0] + ".json");
            Files.createDirectories(m.getParent());
            com.astra.AtomicIo.write(m, model.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            n++;
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Glowing ores: {} skipped: {}", o[0], e.toString());
         }
      }

      return n;
   }

   private static String cube(String tex, boolean glow) {
      return cube(tex, glow ? 15 : 0);
   }

   private static String cube(String tex, int emission) {
      StringBuilder b = new StringBuilder("{\"from\":[0,0,0],\"to\":[16,16,16]");
      if (emission > 0) {
         b.append(",\"shade\":false,\"light_emission\":").append(emission);
      }

      b.append(",\"faces\":{");
      String[] dirs = {"down", "up", "north", "south", "west", "east"};
      for (int i = 0; i < dirs.length; i++) {
         b.append(i == 0 ? "" : ",").append('"').append(dirs[i]).append("\":{\"texture\":\"").append(tex).append("\",\"cullface\":\"").append(dirs[i]).append("\"}");
      }

      return b.append("}}").toString();
   }

   /** Glow strength: softer colours (levels 1-2), or brighter specks with a 1-pixel rim around them (level 4). */
   private static void shapeGlow(NativeImage out, int size, float bright, boolean max) {
      int[] px = new int[size * size];
      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            px[y * size + x] = Gui.px(out, x, y);
         }
      }

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            int c = px[y * size + x];
            if ((c >>> 24) != 0) {
               int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
               if (max) {
                  r += (255 - r) * 30 / 100;
                  g += (255 - g) * 30 / 100;
                  b += (255 - b) * 30 / 100;
               } else {
                  r = Math.round(r * bright);
                  g = Math.round(g * bright);
                  b = Math.round(b * bright);
               }

               Gui.setPx(out, x, y, 0xFF000000 | r << 16 | g << 8 | b);
            } else if (max) {
               // the rim: the colour of a lit neighbour, half see-through
               for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                  int nx = x + d[0], ny = y + d[1];
                  if (nx >= 0 && ny >= 0 && nx < size && ny < size && (px[ny * size + nx] >>> 24) != 0) {
                     Gui.setPx(out, x, y, 0x88000000 | px[ny * size + nx] & 0xFFFFFF);
                     break;
                  }
               }
            }
         }
      }
   }

   private static double dist(int a, int b) {
      int dr = (a >> 16 & 255) - (b >> 16 & 255);
      int dg = (a >> 8 & 255) - (b >> 8 & 255);
      int db = (a & 255) - (b & 255);
      return Math.sqrt(dr * dr + dg * dg + db * db);
   }

   private static int writeNoExplosionParticles(Path textures) {
      int n = 0;

      for (int i = 0; i < 16; i++) {
         String path = "particle/explosion_" + i + ".png";

         try {
            byte[] vanilla = Variant.readVanilla(path);
            if (vanilla != null) {
               int w;
               int h;
               try (NativeImage v = NativeImage.read(vanilla)) {
                  w = v.getWidth();
                  h = v.getHeight();
               }

               try (NativeImage clear = new NativeImage(w, h, true)) {
                  clear.fillRect(0, 0, w, h, 0);
                  Path dest = textures.resolve(path);
                  Files.createDirectories(dest.getParent());
                  clear.writeToFile(dest);
               }

               n++;
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Failed to write {}: {}", path, e.toString());
         }
      }

      return n;
   }

   private static int writeLowFire(Path textures, Variant fire, boolean low, boolean still) {
      int n = 0;

      for (Category.Target t : Category.FIRE.targets) {
         try (NativeImage src = fire.loadImage(t)) {
            if (src != null) {
               try (NativeImage lowered = low ? lowFire(src) : null) {
                  NativeImage base = lowered != null ? lowered : src;

                  try (NativeImage frame = still ? firstFrameCopy(base) : null) {
                     Path dest = textures.resolve(t.path());
                     Files.createDirectories(dest.getParent());
                     (frame != null ? frame : base).writeToFile(dest);
                  }
               }

               Path metaFile = textures.resolve(t.path() + ".mcmeta");
               byte[] meta = still ? null : fire.loadMeta(t);
               if (meta != null) {
                  com.astra.AtomicIo.write(metaFile, meta);
               } else {
                  Files.deleteIfExists(metaFile);
               }

               n++;
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Failed to make low fire {}: {}", t.path(), e.toString());
         }
      }

      return n;
   }

   public static NativeImage lowFire(NativeImage src) {
      int w = src.getWidth();
      int h = src.getHeight();
      int frames = Math.max(1, h / w);
      int size = h / frames;
      int top = size;

      for (int f = 0; f < frames; f++) {
         for (int y = 0; y < size && y < top; y++) {
            for (int x = 0; x < w; x++) {
               if (Gui.px(src, x, f * size + y) >>> 24 != 0) {
                  top = y;
                  break;
               }
            }
         }
      }

      int flame = size - top;
      int target = Math.max(1, Math.round(size * 0.2F));
      NativeImage out = new NativeImage(w, h, true);
      out.fillRect(0, 0, w, h, 0);

      for (int f = 0; f < frames; f++) {
         int base = f * size;
         if (flame <= target) {
            for (int y = 0; y < size; y++) {
               for (int x = 0; x < w; x++) {
                  Gui.setPx(out, x, base + y, Gui.px(src, x, base + y));
               }
            }
         } else {
            for (int y = 0; y < target; y++) {
               int sy = top + y * flame / target;

               for (int x = 0; x < w; x++) {
                  Gui.setPx(out, x, base + size - target + y, Gui.px(src, x, base + sy));
               }
            }
         }
      }

      return out;
   }

   private static float luminance(int c) {
      return (c >> 16 & 0xFF) * 0.299F + (c >> 8 & 0xFF) * 0.587F + (c & 0xFF) * 0.114F;
   }

   private static void writeShieldModels(Path dir, boolean small, boolean side, boolean flatIcon) throws IOException {
      Files.createDirectories(dir);
      String[][] held = small
         ? new String[][]{
            {"thirdperson_righthand", "0, 90, 0", "10, 6, -4", "1"},
            {"thirdperson_lefthand", "0, 90, 0", "10, 6, 12", "1"},
            {"firstperson_righthand", "0, 180, 5", "-10.5, -2, -10", "1"},
            {"firstperson_lefthand", "0, 180, 5", "10.5, -3.6, -10", "1"}
         }
         : new String[0][];
      String[][] blocking = small
         ? new String[][]{
            {"thirdperson_righthand", "45, 135, 0", "3.51, 11, -2", "1"},
            {"thirdperson_lefthand", "45, 135, 0", "13.51, 3, 5", "1"},
            {"firstperson_righthand", "0, 180, -5", "-15, -1, -11", "1"},
            {"firstperson_lefthand", "0, 180, -5", "5, 0.9, -11", "1"}
         }
         : new String[0][];
      if (side) {
         held = concat(
            held, new String[][]{{"firstperson_righthand", "0, 90, 90", "15, 0, 10", "1.25"}, {"firstperson_lefthand", "0, 90, 90", "15, -20, 10", "1.25"}}
         );
         blocking = concat(
            blocking,
            new String[][]{{"firstperson_righthand", "0, 180, -5", "-15, 0.75, -11", "1.25"}, {"firstperson_lefthand", "0, 180, -5", "5, 2.5, -11", "1.25"}}
         );
      }

      writeShieldModel(dir, "shield", flatIcon, held);
      writeShieldModel(dir, "shield_blocking", flatIcon, blocking);
   }

   private static String[][] concat(String[][] a, String[][] b) {
      String[][] out = Arrays.copyOf(a, a.length + b.length);
      System.arraycopy(b, 0, out, a.length, b.length);
      return out;
   }

   private static void writeShieldModel(Path dir, String name, boolean flatIcon, String[][] positions) throws IOException {
      byte[] vanilla = Variant.readVanillaAsset("models/item/" + name + ".json");
      if (vanilla != null) {
         JsonObject model = JsonParser.parseString(new String(vanilla, StandardCharsets.UTF_8)).getAsJsonObject();
         JsonObject display = model.getAsJsonObject("display");

         for (String[] d : positions) {
            display.add(
               d[0],
               JsonParser.parseString("{\"rotation\": [" + d[1] + "], \"translation\": [" + d[2] + "], \"scale\": [" + d[3] + ", " + d[3] + ", " + d[3] + "]}")
            );
         }

         if (flatIcon) {
            display.add("gui", JsonParser.parseString("{\"rotation\": [0, 0, 0], \"translation\": [4.9, 5.3, 0], \"scale\": [0.65, 0.65, 0.65]}"));
         }

         com.astra.AtomicIo.writeString(dir.resolve(name + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(model));
      }
   }

   private static boolean writeComposite(Path dest, String path, List<PackBuilder.RegionJob> jobs) throws IOException {
      byte[] vanillaBytes = Variant.readVanilla(path);
      if (vanillaBytes == null) {
         return false;
      }

      List<NativeImage> sources = new ArrayList<>();

      try (NativeImage base = NativeImage.read(vanillaBytes)) {
         int w = base.getWidth();

         for (PackBuilder.RegionJob job : jobs) {
            NativeImage src = job.variant().loadImage(job.target());
            sources.add(src);
            if (src != null) {
               w = Math.max(w, src.getWidth());
            }
         }

         int h = w * base.getHeight() / base.getWidth();

         try (NativeImage out = new NativeImage(w, h, true)) {
            blit(base, out, 0, 0, w, h);

            for (int i = 0; i < jobs.size(); i++) {
               NativeImage src = sources.get(i);
               if (src != null) {
                  int[] r = jobs.get(i).target().region();
                  int sx = r[0] * w / 64;
                  int sy = r[1] * h / 32;
                  int sw = r[2] * w / 64;
                  int sh = r[3] * h / 32;
                  blit(src, out, sx, sy, sw, sh);
               }
            }

            Files.createDirectories(dest.getParent());
            out.writeToFile(dest);
         }
      } finally {
         for (NativeImage s : sources) {
            if (s != null) {
               s.close();
            }
         }
      }

      return true;
   }

   private static void blit(NativeImage src, NativeImage out, int x, int y, int w, int h) {
      for (int py = y; py < y + h; py++) {
         for (int px = x; px < x + w; px++) {
            int sx = px * src.getWidth() / out.getWidth();
            int sy = py * src.getHeight() / out.getHeight();
            Gui.setPx(out, px, py, Gui.px(src, sx, sy));
         }
      }
   }

   private static void enableAndReload(Minecraft client) {
      QuietReload.begin();
      PackRepository manager = client.getResourcePackRepository();
      manager.reload();
      List<String> before = new ArrayList<>(client.options.resourcePacks);
      manager.removePack("file/astra");
      manager.addPack("file/astra");
      // addPack puts astra on the very top, above a server's resource pack, which then loses its own
      // textures and item models (custom borders, menus...). Server packs always stay above astra.
      manager.setSelected(withServerPacksOnTop(manager));
      client.options.updateResourcePacks(manager);
      if (before.equals(client.options.resourcePacks)) {
         client.reloadResourcePacks();
      }
   }

   /** The selected packs with astra just below any server (required, pinned-to-top) packs. */
   private static List<String> withServerPacksOnTop(PackRepository manager) {
      List<String> ids = new ArrayList<>(manager.getSelectedIds());
      boolean had = ids.remove(PACK_ID);
      // Only the server packs stacked at the very top stay above astra. Mod packs that also look
      // "required, top" (Tiers' tiers-resources) sit low in the list and must not drag astra down
      // below the player's own packs (shield colour etc. were overridden by them).
      int at = ids.size();
      while (at > 0 && isServerPack(manager, ids.get(at - 1))) {
         at--;
      }

      if (had || manager.isAvailable(PACK_ID)) {
         ids.add(at, PACK_ID);
      }

      return ids;
   }

   private static boolean isServerPack(PackRepository manager, String id) {
      if (id.startsWith("server")) {
         return true;
      }

      net.minecraft.server.packs.repository.Pack p = manager.getPack(id);
      // Server packs are required and pinned to the top; mod / vanilla packs sit at the bottom.
      return p != null && p.isFixedPosition() && p.getDefaultPosition() == net.minecraft.server.packs.repository.Pack.Position.TOP;
   }

   private static void writeMcmeta(Path root) throws IOException {
      int f = 75;
      String json = "{\n  \"pack\": {\n    \"description\": \"Generated by Astra\",\n    \"pack_format\": "
         + f
         + ",\n    \"min_format\": "
         + f
         + ",\n    \"max_format\": "
         + f
         + "\n  }\n}\n";
      com.astra.AtomicIo.writeString(root.resolve("pack.mcmeta"), json);
   }

   private static void writeIcon(Path root) {
      try (InputStream in = PackBuilder.class.getResourceAsStream("/assets/astra/icon.png")) {
         if (in != null) {
            com.astra.AtomicIo.write(root.resolve("pack.png"), in.readAllBytes());
         }
      } catch (IOException var6) {
      }
   }

   private static void deleteRecursively(Path dir) throws IOException {
      if (Files.exists(dir)) {
         try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
               Files.delete(p);
            }
         }
      }
   }

   /** assets = Astra's resource pack's assets folder once copied there (the build folder's before), root = the build folder. */
   public record Built(int written, boolean changed, java.util.Map<String, Long> now, Path assets, Path root) {
   }

   private record RegionJob(Variant variant, Category.Target target) {
   }
}
