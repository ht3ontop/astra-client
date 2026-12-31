package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * Applies style changes without reloading the game. The astra pack is rebuilt as before; then only
 * what changed is looked at:
 * - pictures of blocks, items, particles and GUI sprites are written straight into their place in
 *   the texture atlas (all mipmap levels), resized to the size that place has;
 * - other pictures (entities, armour, glint, sky...) replace their texture;
 * - held-item sizes (only a model's "display" changed) go on live through LiveModels;
 * - anything else reloads only the part of the game that uses it: atlases + models (animated
 *   pictures, 3D models, items whose outline changed), shaders, sounds or the sky mod. Only files
 *   none of those cover (languages, fonts...) still need a full reload, without the loading screen.
 */
public final class LiveStyles {
   /** The astra pack as the game has it loaded now: path under assets/ → checksum. */
   private static Map<String, Long> loaded;
   /** The item pictures of that loaded pack (their outline decides whether a held item can change live). */
   private static Map<String, byte[]> loadedItems = new HashMap<>();
   /** The item models of that loaded pack. */
   private static Map<String, byte[]> loadedModels = new HashMap<>();
   /** Textures replaced live (released again on the next real reload so they load normally). */
   private static final Set<Identifier> REPLACED = new HashSet<>();
   /** The next reload started by Astra runs without the loading screen. */
   public static volatile boolean hideNextReload;
   /** For the game test: how many changes went live / needed a hidden reload. */
   public static volatile int liveCount;
   public static volatile int hiddenReloads;

   private LiveStyles() {
   }

   public static Map<String, Long> snapshot(Path assets) {
      Map<String, Long> out = new HashMap<>();
      if (!Files.isDirectory(assets)) {
         return out;
      }

      try (Stream<Path> walk = Files.walk(assets)) {
         for (Path p : walk.filter(Files::isRegularFile).toList()) {
            CRC32 crc = new CRC32();
            crc.update(Files.readAllBytes(p));
            out.put(assets.relativize(p).toString().replace('\\', '/'), crc.getValue());
         }
      } catch (Exception e) {
         return null;
      }

      return out;
   }

   /** Called before the first rebuild: what the game loaded at start. */
   public static synchronized void rememberIfFirst(Path assets) {
      if (loaded == null) {
         loaded = snapshot(assets);
         loadedItems = items(assets);
         loadedModels = models(assets);
      }
   }

   private static Map<String, byte[]> items(Path assets) {
      Map<String, byte[]> out = new HashMap<>();
      Path dir = assets.resolve("minecraft/textures/item");
      if (Files.isDirectory(dir)) {
         try (Stream<Path> walk = Files.walk(dir)) {
            for (Path f : walk.filter(x -> Files.isRegularFile(x) && x.toString().endsWith(".png")).toList()) {
               out.put(assets.relativize(f).toString().replace('\\', '/'), Files.readAllBytes(f));
            }
         } catch (Exception ignored) {
         }
      }

      return out;
   }

   public static synchronized boolean changed(Map<String, Long> now) {
      return loaded == null || now == null || !now.equals(loaded);
   }

   public static synchronized void loadedNow(Path assets, Map<String, Long> now) {
      loaded = now;
      loadedItems = items(assets);
      loadedModels = models(assets);
   }

   private static Map<String, byte[]> models(Path assets) {
      Map<String, byte[]> out = new HashMap<>();
      Path dir = assets.resolve("minecraft/models/item");
      if (Files.isDirectory(dir)) {
         try (Stream<Path> walk = Files.list(dir)) {
            for (Path f : walk.filter(x -> x.toString().endsWith(".json")).toList()) {
               out.put(assets.relativize(f).toString().replace('\\', '/'), Files.readAllBytes(f));
            }
         } catch (Exception ignored) {
         }
      }

      return out;
   }

   /** What a changed file needs besides being swapped in place. */
   private enum Part {
      ATLAS, SHADERS, SOUNDS, SKY, FULL
   }

   private static Part partOf(String rel, Map<String, Long> now) {
      if (rel.startsWith("minecraft/textures/")) {
         if (rel.endsWith(".png.mcmeta")) {
            // Only atlas pictures animate from their .mcmeta; textures of their own just get blur/clamp.
            return inAtlas(rel.substring("minecraft/textures/".length(), rel.length() - ".mcmeta".length())) ? Part.ATLAS : null;
         }

         // Font pictures are baked into the font's own glyph textures and grass/foliage colour maps are read once by
         // their loaders: swapping the texture by name changes nothing there, only a reload does.
         if (rel.startsWith("minecraft/textures/font/") || rel.startsWith("minecraft/textures/colormap/")) {
            return Part.FULL;
         }

         return rel.endsWith(".png") ? null : Part.FULL;
      }

      if (rel.endsWith("/sounds.json") && rel.indexOf('/') == rel.lastIndexOf('/')) {
         return Part.SOUNDS; // <namespace>/sounds.json (Sound Packs "Off", your own sounds): only the sounds reload
      }

      String[] p = rel.split("/");
      if (p.length < 3) {
         return Part.FULL;
      }

      return switch (p[1]) {
         case "models", "items", "blockstates", "atlases" -> Part.ATLAS;
         case "textures" -> p[2].equals("block") || p[2].equals("item") || p[2].equals("particle") || p[2].equals("gui") ? Part.ATLAS : Part.FULL;
         case "shaders", "post_effect" -> Part.SHADERS;
         case "sounds" -> Part.SOUNDS;
         case "optifine", "sky" -> Part.SKY;
         default -> p[0].equals("fabricskyboxes") || p[0].equals("nuit") ? Part.SKY : rel.endsWith("sounds.json") ? Part.SOUNDS : Part.FULL;
      };
   }

   /**
    * Brings the game up to the rebuilt pack without reloading it (on the render thread): pictures are
    * swapped in place, held-item sizes go on live, and anything else reloads only the part of the game
    * that uses it (atlases and models, shaders, sounds or the sky mod). False = a full reload is needed.
    */
   public static synchronized boolean applyLive(Path assets, Map<String, Long> now) {
      if (loaded == null || now == null) {
         lastRefusal = "nothing loaded yet";
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.getOverlay() instanceof net.minecraft.client.gui.screens.LoadingOverlay) {
         lastRefusal = "a reload is already running";
         return false;
      }

      Set<String> touched = new HashSet<>();
      for (var en : now.entrySet()) {
         if (!en.getValue().equals(loaded.get(en.getKey()))) {
            touched.add(en.getKey());
         }
      }

      for (String k : loaded.keySet()) {
         if (!now.containsKey(k)) {
            touched.add(k);
         }
      }

      java.util.EnumSet<Part> parts = java.util.EnumSet.noneOf(Part.class);
      atlasWhy = null;
      List<String> pictures = new ArrayList<>();
      List<String> itemModels = new ArrayList<>();
      for (String rel : touched) {
         if (rel.startsWith("minecraft/models/item/") && rel.endsWith(".json")) {
            itemModels.add(rel);
            continue;
         }

         Part part = partOf(rel, now);
         if (part == Part.ATLAS && rel.endsWith(".png.mcmeta") && metaUnchanged(assets, rel, now)) {
            continue; // same animation / GUI scaling as the game has now: the picture alone can go on live
         }

         if (part == null) {
            if (rel.endsWith(".png")) {
               pictures.add(rel);
            }
         } else {
            if (part == Part.FULL && !parts.contains(Part.FULL)) {
               lastRefusal = "the game has no partial reload for " + rel;
            }

            if (part == Part.ATLAS && atlasWhy == null) {
               atlasWhy = "file " + rel;
            }

            parts.add(part);
         }
      }

      if (parts.contains(Part.FULL)) {
         return false;
      }

      // Held-item sizes: only their positions changed? Then no loading at all.
      Map<String, Map<net.minecraft.world.item.ItemDisplayContext, net.minecraft.client.renderer.block.model.ItemTransform>> moved = null;
      if (!itemModels.isEmpty()) {
         moved = LiveModels.prepare(assets, loadedModels, itemModels);
         if (moved == null) {
            parts.add(Part.ATLAS);
         }
      }

      // First check every picture can be swapped in place, then do it (no half-applied styles).
      Map<String, NativeImage> images = new HashMap<>();
      try {
         for (String rel : pictures) {
            String tex = rel.substring("minecraft/textures/".length());
            boolean atlasPicture = inAtlas(tex);
            if (atlasPicture && parts.contains(Part.ATLAS)) {
               continue; // the atlases load again anyway
            }

            NativeImage img = Files.isRegularFile(assets.resolve(rel)) ? read(assets.resolve(rel)) : underneath(tex);
            if (img == null) {
               atlasWhy = atlasWhy != null ? atlasWhy : "unreadable " + tex;
               parts.add(Part.ATLAS);
               continue;
            }

            Placed at = find(mc, tex);
            boolean animatedOk = at != null && at.sprite.contents().isAnimated() && sameLayout(at, img)
               && metaUnchanged(assets, rel + ".mcmeta", now);
            // A still sprite only takes a picture of the same shape: a strip of frames (the vanilla .mcmeta below
            // makes it animated) was squashed into one frame here before. That needs the atlas built again.
            boolean metaOk = at != null && !at.sprite.contents().isAnimated() && sameShape(at, img) && metaUnchanged(assets, rel + ".mcmeta", now);
            if (at == null && atlasPicture
               || at != null && !animatedOk && (at.sprite.contents().isAnimated() || !metaOk && (now.containsKey(rel + ".mcmeta") || loaded.containsKey(rel + ".mcmeta")))
               || at != null && !at.sprite.contents().isAnimated() && !sameShape(at, img)
               || at != null && tex.startsWith("item/") && outlineChanged(at, rel, tex, img)) {
               // New, animated, or a held item whose outline (its 3D edges) changed: the atlas has to be built.
               if (atlasWhy == null) {
                  atlasWhy = (at == null ? "not in atlas " : at.sprite.contents().isAnimated() || now.containsKey(rel + ".mcmeta") || loaded.containsKey(rel + ".mcmeta") ? "animated " : "outline ") + tex;
               }
               img.close();
               parts.add(Part.ATLAS);
               continue;
            }

            images.put(tex, img);
         }

         for (var en : images.entrySet()) {
            if (parts.contains(Part.ATLAS) && inAtlas(en.getKey())) {
               continue;
            }

            Placed at = find(mc, en.getKey());
            if (at != null && at.sprite.contents().isAnimated()) {
               writeAnimated(at, en.getValue());
            } else if (at != null) {
               writeSprite(at, en.getValue());
            } else {
               Identifier id = Identifier.withDefaultNamespace("textures/" + en.getKey());
               mc.getTextureManager().register(id, com.astra.compat.Gui.dynamicTexture("Astra live " + en.getKey(), copy(en.getValue())));
               REPLACED.add(id);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Live style change failed, reloading instead: {}", e.toString());
         return false;
      } finally {
         images.values().forEach(NativeImage::close);
      }

      if (moved != null && !parts.contains(Part.ATLAS)) {
         LiveModels.apply(moved);
      }

      if (!parts.isEmpty() && !reloadParts(mc, parts)) {
         lastRefusal = "nothing in the game reloads only " + parts + " (" + atlasWhy + ")";
         return false;
      }

      loaded = now;
      loadedItems = items(assets);
      loadedModels = models(assets);
      liveCount++;
      // Item icons in the GUI are cached pictures: draw them again with the new look.
      clearItemIcons(mc);
      AstraClient.LOGGER.info("Styles applied without a full reload ({} pictures, {} item sizes, reloaded only: {})", images.size(), moved == null ? 0 : moved.size(), parts);
      return true;
   }

   private static void clearItemIcons(Minecraft mc) {
      ((com.astra.mixin.GuiRendererInvoker)((com.astra.mixin.GameRendererGuiAccessor)mc.gameRenderer).astra$guiRenderer()).astra$clearItemIcons();
   }

   /** Why the last style change couldn't go on live (for the log). */
   public static volatile String lastRefusal = "";
   private static String atlasWhy;

   /** For the game test: the parts the last style change reloaded. */
   public static volatile String lastParts = "";

   /**
    * Reloads only the given parts of the game, in the background like a normal reload but without the
    * rest (no sounds, languages, fonts... unless asked). False when a part has nobody to reload it.
    */
   private static boolean reloadParts(Minecraft mc, java.util.EnumSet<Part> parts) {
      var rm = mc.getResourceManager();
      if (!(rm instanceof net.minecraft.server.packs.resources.ReloadableResourceManager reloadable)) {
         return false;
      }

      if (parts.contains(Part.ATLAS)) {
         // Rebuilding only the atlases leaves everything that cached their sprites (GUI, particles, models, cosmetics, items...)
         // pointing at the old ones: pink-black squares everywhere. An atlas change always gets the full reload.
         lastRefusal = "the atlases changed: full reload";
         return false;
      }

      Set<Object> wanted = new HashSet<>();
      if (parts.contains(Part.ATLAS)) {
         wanted.add(mc.getAtlasManager());
         wanted.add(mc.getModelManager());
      }

      if (parts.contains(Part.SHADERS)) {
         wanted.add(mc.getShaderManager());
      }

      if (parts.contains(Part.SOUNDS)) {
         wanted.add(mc.getSoundManager());
      }

      List<net.minecraft.server.packs.resources.PreparableReloadListener> chosen = new ArrayList<>();
      boolean sky = false;
      for (var l : ((com.astra.mixin.ReloadableResourceManagerAccessor)reloadable).astra$listeners()) {
         String n = (l.getClass().getName() + " " + l.getName()).toLowerCase(java.util.Locale.ROOT);
         boolean skyMod = parts.contains(Part.SKY) && !n.startsWith("net.minecraft") && n.contains("sky") && !n.contains("com.astra");
         sky |= skyMod;
         if (wanted.contains(l) || skyMod) {
            chosen.add(l);
         }
      }

      if (chosen.isEmpty()) {
         // Only sky files and no sky mod that reads them: Astra draws pack skies itself.
         return parts.equals(java.util.EnumSet.of(Part.SKY));
      }

      boolean atlases = parts.contains(Part.ATLAS);
      lastParts = parts.toString();
      partReloads++;
      AstraClient.LOGGER.info("Reloading only {} for the style change ({} of the game's parts{})", parts, chosen.size(), sky ? ", sky mod" : "");
      net.minecraft.server.packs.resources.ReloadInstance r = net.minecraft.server.packs.resources.SimpleReloadInstance.create(
         rm, chosen, net.minecraft.util.Util.backgroundExecutor(), mc, java.util.concurrent.CompletableFuture.completedFuture(net.minecraft.util.Unit.INSTANCE), false
      );
      PARTS_RUNNING.incrementAndGet();
      r.done().whenCompleteAsync((v, e) -> {
         PARTS_RUNNING.decrementAndGet();
         if (e != null) {
            AstraClient.LOGGER.warn("Partial reload failed, reloading everything: {}", e.toString());
            QuietReload.begin();
            mc.reloadResourcePacks();
            return;
         }

         if (atlases) {
            // New atlases and models: rebuild the world's chunks and the cached item icons.
            LiveModels.clear();
            if (mc.level != null) {
               mc.levelRenderer.allChanged();
            }
            clearItemIcons(mc);
         }
      }, mc);
      return true;
   }

   /** For the game test: how many style changes reloaded only some parts. */
   public static volatile int partReloads;

   /** Partial reloads started for style changes that are not done yet. */
   private static final java.util.concurrent.atomic.AtomicInteger PARTS_RUNNING = new java.util.concurrent.atomic.AtomicInteger();

   /**
    * Whether some reload is reading the packs now: the loading screen (also the hidden one of a style change), a
    * background reload, or a partial reload of a style change. Astra's pack is only rewritten when none runs.
    */
   public static boolean reloadRunning(Minecraft mc) {
      // Only Minecraft's loading screen is a reload. Some mods put an overlay of their own up and leave it there: with
      // "any overlay" here no Apply ever reached Astra's pack (2.3.6, F3+T didn't help either).
      return mc.getOverlay() instanceof net.minecraft.client.gui.screens.LoadingOverlay || BackgroundReload.running() || PARTS_RUNNING.get() > 0;
   }

   /** Paints a picture into an existing atlas sprite (creator icons); false when there is no such sprite yet. */
   public static boolean paintSprite(Identifier sprite, NativeImage img) {
      Minecraft mc = Minecraft.getInstance();
      Map<Identifier, AbstractTexture> all = ((com.astra.mixin.TextureManagerAccessor)mc.getTextureManager()).astra$byPath();
      for (AbstractTexture t : List.copyOf(all.values())) {
         if (t instanceof TextureAtlas atlas) {
            TextureAtlasSprite s = atlas.getSprite(sprite);
            if (s != null && s != atlas.missingSprite()) {
               writeSprite(new Placed(atlas, s), img);
               return true;
            }
         }
      }

      return false;
   }

   /**
    * A real (full) reload ran (AstraClient's reload listener, after the textures): pictures swapped in live are not
    * reloadable textures and would keep the old style forever, so they go back to loading from the packs; held-item
    * sizes set live are in the new models now.
    */
   public static void reloadStarting() {
      CreatorIcons.reloaded();
      LiveModels.clear();
      Minecraft mc = Minecraft.getInstance();
      for (Identifier id : REPLACED) {
         mc.getTextureManager().release(id);
      }

      REPLACED.clear();
   }

   // --- where a picture lives ---------------------------------------------------------------------

   private record Placed(TextureAtlas atlas, TextureAtlasSprite sprite) {
   }

   private static boolean inAtlas(String tex) {
      return tex.startsWith("block/") || tex.startsWith("item/") || tex.startsWith("particle/") || tex.startsWith("gui/sprites/");
   }

   /** The atlas sprite showing this picture, or null when it's a texture of its own. */
   private static Placed find(Minecraft mc, String tex) {
      String name = tex.substring(0, tex.length() - 4);
      if (name.startsWith("gui/sprites/")) {
         name = name.substring("gui/sprites/".length());
      }

      Identifier id = Identifier.withDefaultNamespace(name);
      Identifier bare = name.startsWith("particle/") ? Identifier.withDefaultNamespace(name.substring("particle/".length())) : null;
      Map<Identifier, AbstractTexture> all = ((com.astra.mixin.TextureManagerAccessor)mc.getTextureManager()).astra$byPath();
      for (AbstractTexture t : List.copyOf(all.values())) {
         if (t instanceof TextureAtlas atlas) {
            TextureAtlasSprite s = atlas.getSprite(id);
            if (s != null && s != atlas.missingSprite()) {
               return new Placed(atlas, s);
            }

            if (bare != null && atlas.location().equals(TextureAtlas.LOCATION_PARTICLES)) {
               s = atlas.getSprite(bare);
               if (s != null && s != atlas.missingSprite()) {
                  return new Placed(atlas, s);
               }
            }
         }
      }

      return null;
   }

   private static int[] size(Placed at) {
      int w = Math.round((at.sprite.getU1() - at.sprite.getU0()) * at.atlas.getTexture().getWidth(0));
      int h = Math.round((at.sprite.getV1() - at.sprite.getV0()) * at.atlas.getTexture().getHeight(0));
      return new int[]{Math.max(1, w), Math.max(1, h)};
   }

   /** Whether the see-through outline differs from what the sprite shows now. */
   private static boolean outlineChanged(Placed at, String rel, String tex, NativeImage img) throws Exception {
      byte[] was = loadedItems.get(rel);
      NativeImage before = was != null ? NativeImage.read(was) : underneath(tex);
      if (before == null) {
         return true;
      }

      int[] s = size(at);
      try (NativeImage a = resize(before, s[0], s[1]); NativeImage b = resize(img, s[0], s[1])) {
         for (int y = 0; y < s[1]; y++) {
            for (int x = 0; x < s[0]; x++) {
               if ((com.astra.compat.Gui.px(a, x, y) >>> 24 > 8) != (com.astra.compat.Gui.px(b, x, y) >>> 24 > 8)) {
                  return true;
               }
            }
         }
      } finally {
         before.close();
      }

      return false;
   }

   /** Whether a .mcmeta stays what the game uses now (same bytes, or both absent / falling back to the same one below). */
   private static boolean metaUnchanged(Path assets, String rel, Map<String, Long> now) {
      Long was = loaded.get(rel);
      Long will = now.get(rel);
      if (java.util.Objects.equals(was, will)) {
         return true;
      }

      // One side comes from the packs below Astra (or vanilla): compare with that.
      String tex = rel.substring("minecraft/textures/".length(), rel.length() - ".mcmeta".length());
      Long below = crc(underneathMeta(tex));
      return java.util.Objects.equals(was == null ? below : was, will == null ? below : will);
   }

   private static Long crc(byte[] b) {
      if (b == null) {
         return null;
      }

      CRC32 c = new CRC32();
      c.update(b);
      return c.getValue();
   }

   private static byte[] underneathMeta(String tex) {
      Minecraft mc = Minecraft.getInstance();
      List<Resource> stack = mc.getResourceManager().getResourceStack(Identifier.withDefaultNamespace("textures/" + tex + ".mcmeta"));
      for (int i = stack.size() - 1; i >= 0; i--) {
         Resource r = stack.get(i);
         if (r.sourcePackId().equals("file/" + PackBuilder.FOLDER)) {
            continue;
         }

         try (InputStream in = r.open()) {
            return in.readAllBytes();
         } catch (Exception e) {
            return null;
         }
      }

      // No .mcmeta of its own: the animation (if any) comes from the picture's own resource metadata.
      return null;
   }

   /** An animated picture with the same frame strip size: its frames can be swapped in place. */
   private static boolean sameShape(Placed at, NativeImage img) {
      int[] s = size(at);
      return (long)img.getWidth() * s[1] == (long)img.getHeight() * s[0];
   }

   private static boolean sameLayout(Placed at, NativeImage img) {
      NativeImage[] mips = at.sprite.contents().byMipLevel;
      return mips != null && mips.length > 0 && mips[0].getWidth() == img.getWidth() && mips[0].getHeight() == img.getHeight();
   }

   /**
    * Animated sprites keep every frame in a small texture of its own that is drawn into the atlas each tick: the new
    * frames go into those (and into the sprite's own pictures), then the current frame is drawn again.
    */
   private static void writeAnimated(Placed at, NativeImage img) {
      SpriteContents c = at.sprite.contents();
      NativeImage[] mips = c.byMipLevel;
      int fw = c.width();
      int fh = c.height();
      NativeImage level = copy(img);
      try {
         for (int l = 0; l < mips.length; l++) {
            if (l > 0) {
               NativeImage next = half(level);
               level.close();
               level = next;
            }

            NativeImage target = mips[l];
            int w = Math.min(target.getWidth(), level.getWidth());
            int h = Math.min(target.getHeight(), level.getHeight());
            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  target.setPixel(x, y, level.getPixel(x, y));
               }
            }
         }
      } finally {
         level.close();
      }

      CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
      int cols = Math.max(1, mips[0].getWidth() / fw);
      for (SpriteContents.AnimationState st : at.atlas.animatedTexturesStates) {
         if (st.animationInfo != c.animatedTexture) {
            continue;
         }

         for (var en : st.frameTexturesByIndex.int2ObjectEntrySet()) {
            int i = en.getIntKey();
            GpuTexture frame = en.getValue().texture();
            int fx = i % cols * fw;
            int fy = i / cols * fh;
            for (int l = 0; l < mips.length && l < frame.getMipLevels(); l++) {
               int lw = fw >> l;
               int lh = fh >> l;
               if (lw < 1 || lh < 1) {
                  break;
               }

               //#if MC >= 26.1
               //$$ try (com.mojang.blaze3d.platform.NativeImage part = new com.mojang.blaze3d.platform.NativeImage(mips[l].format(), lw, lh, false)) {
               //$$    mips[l].copyRect(part, fx >> l, fy >> l, 0, 0, lw, lh, false, false);
               //$$    enc.writeToTexture(frame, part, l, 0, 0, 0);
               //$$ }
               //#else
               enc.writeToTexture(frame, mips[l], l, 0, 0, 0, lw, lh, fx >> l, fy >> l);
               //#endif
            }
         }

         // isDirty alone is lost: the next tick clears it and only sets it again when the frame number moves on.
         // A slow or held frame (long frametime, the same frame listed again) kept the old style in the atlas
         // until the next full reload. So the frame shown now goes into the atlas right here.
         st.isDirty = true;
         int cur = st.animationInfo.frames.get(Math.floorMod(st.frame, st.animationInfo.frames.size())).index();
         GpuTexture atlas = at.atlas.getTexture();
         int ax = Math.round(at.sprite.getU0() * atlas.getWidth(0));
         int ay = Math.round(at.sprite.getV0() * atlas.getHeight(0));
         int cx = cur % cols * fw;
         int cy = cur / cols * fh;
         for (int l = 0; l < mips.length && l < atlas.getMipLevels(); l++) {
            int lw = fw >> l;
            int lh = fh >> l;
            if (lw < 1 || lh < 1) {
               break;
            }

            //#if MC >= 26.1
            //$$ try (com.mojang.blaze3d.platform.NativeImage part = new com.mojang.blaze3d.platform.NativeImage(mips[l].format(), lw, lh, false)) {
            //$$    mips[l].copyRect(part, cx >> l, cy >> l, 0, 0, lw, lh, false, false);
            //$$    enc.writeToTexture(atlas, part, l, 0, ax >> l, ay >> l);
            //$$ }
            //#else
            enc.writeToTexture(atlas, mips[l], l, 0, ax >> l, ay >> l, lw, lh, cx >> l, cy >> l);
            //#endif
         }
      }
   }

   private static void writeSprite(Placed at, NativeImage img) {
      int[] s = size(at);
      GpuTexture gpu = at.atlas.getTexture();
      CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
      NativeImage level = resize(img, s[0], s[1]);
      // Where the picture itself starts (sprites have a padding border around them in the atlas).
      int x = Math.round(at.sprite.getU0() * gpu.getWidth(0));
      int y = Math.round(at.sprite.getV0() * gpu.getHeight(0));
      int levels = gpu.getMipLevels();
      try {
         for (int l = 0; l < levels; l++) {
            int lw = s[0] >> l;
            int lh = s[1] >> l;
            if (lw < 1 || lh < 1) {
               break;
            }

            if (l > 0) {
               NativeImage next = half(level);
               level.close();
               level = next;
            }

            enc.writeToTexture(gpu, level, l, 0, x >> l, y >> l, lw, lh, 0, 0);
         }
      } finally {
         level.close();
      }
   }

   // --- pictures ----------------------------------------------------------------------------------

   private static NativeImage read(Path p) throws Exception {
      return NativeImage.read(Files.readAllBytes(p));
   }

   /** The picture from the packs below astra (or vanilla) — for a style switched back off. */
   private static NativeImage underneath(String tex) {
      Minecraft mc = Minecraft.getInstance();
      List<Resource> stack = mc.getResourceManager().getResourceStack(Identifier.withDefaultNamespace("textures/" + tex));
      for (int i = stack.size() - 1; i >= 0; i--) {
         Resource r = stack.get(i);
         if (r.sourcePackId().equals("file/" + PackBuilder.FOLDER)) {
            continue;
         }

         try (InputStream in = r.open()) {
            return NativeImage.read(in);
         } catch (Exception e) {
            return null;
         }
      }

      return null;
   }

   private static NativeImage copy(NativeImage src) {
      return resize(src, src.getWidth(), src.getHeight());
   }

   /** Resized to w x h: each output pixel averages the source pixels it covers (or picks one when growing). */
   private static NativeImage resize(NativeImage src, int w, int h) {
      NativeImage out = new NativeImage(w, h, true);
      int sw = src.getWidth();
      int sh = src.getHeight();
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int x0 = x * sw / w;
            int x1 = Math.max(x0 + 1, (x + 1) * sw / w);
            int y0 = y * sh / h;
            int y1 = Math.max(y0 + 1, (y + 1) * sh / h);
            com.astra.compat.Gui.setPx(out, x, y, average(src, x0, y0, x1, y1));
         }
      }

      return out;
   }

   private static NativeImage half(NativeImage src) {
      int w = Math.max(1, src.getWidth() / 2);
      int h = Math.max(1, src.getHeight() / 2);
      return resize(src, w, h);
   }

   private static int average(NativeImage src, int x0, int y0, int x1, int y1) {
      long a = 0;
      long r = 0;
      long g = 0;
      long b = 0;
      int n = 0;
      for (int y = y0; y < y1; y++) {
         for (int x = x0; x < x1; x++) {
            int c = com.astra.compat.Gui.px(src, x, y);
            int ca = c >>> 24;
            a += ca;
            r += (c >> 16 & 255) * ca;
            g += (c >> 8 & 255) * ca;
            b += (c & 255) * ca;
            n++;
         }
      }

      if (a == 0) {
         return 0;
      }

      return (int)(a / n) << 24 | (int)(r / a) << 16 | (int)(g / a) << 8 | (int)(b / a);
   }
}
