package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Custom skies from your resource packs, without OptiFine: OptiFine / MCPatcher skies
 * (optifine/sky/world0/skyN.properties with one 3x2 picture) and FabricSkyboxes skies
 * (fabricskyboxes/sky/*.json with six pictures). Every layer keeps its fade-in/fade-out times, blend
 * and turning with the day, and is drawn over the normal sky (sun, moon and stars still show).
 */
public final class PackSky {
   /** Cube faces in the order the buffers use: bottom, top, south, west, north, east. */
   private static final String[] FACES = {"bottom", "top", "south", "west", "north", "east"};
   /** Where each face sits in an OptiFine 3x2 picture (column, row). */
   private static final int[][] SHEET = {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}};
   private static final Pattern OPTIFINE = Pattern.compile("assets/(minecraft/)?(optifine|mcpatcher)/sky/world0/([^/]+)\\.properties", Pattern.CASE_INSENSITIVE);
   private static final Pattern FSB = Pattern.compile("assets/fabricskyboxes/sky/[^/]+\\.json", Pattern.CASE_INSENSITIVE);
   private static final int MAX_SIDE = 1024;
   /** Skies that come with Astra: folder under assets/astra, name. */
   private static final String[][] BUILT_IN = {{"skies/polar_lights", "Polar Lights"}};

   /** files = what astra draws itself (FabricSkyboxes if the pack has it); optifine = the OptiFine layers, if any. */
   public record Sky(String key, String name, String format, ExternalPack pack, List<String> files, List<String> optifine) {
   }

   private static final class Layer {
      String sheet;
      String[] faces;
      int startIn = -1;
      int endIn = -1;
      int startOut = -1;
      int endOut = -1;
      boolean add;
      boolean rotate;
      Vector3f axis = new Vector3f(1.0F, 0.0F, 0.0F);
      float speed = 1.0F;
      int order;
      Identifier sheetTex;
      Identifier[] faceTex;
   }

   private static volatile List<Sky> found;
   private static volatile boolean scanning;
   private static String selected;
   private static boolean loadedChoice;
   private static List<Layer> layers = List.of();
   private static String layersFor;
   /** A chosen sky's pictures, loaded on the next client tick (newer versions refuse to make textures mid-frame). */
   private static volatile Runnable pendingLoad;
   private static GpuBuffer sheetBox;
   private static GpuBuffer faceBox;

   private PackSky() {
   }

   // --- choosing ----------------------------------------------------------------------------------

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("packsky.json");
   }

   /** The sky to draw: the chosen one, or (nothing chosen yet) the sky of an enabled resource pack. */
   public static String active() {
      String key = selected();
      if (key != null) {
         return key.equals("none") ? null : key;
      }

      List<Sky> all = found;
      if (all == null) {
         skies();
         return null;
      }

      List<String> enabled = Minecraft.getInstance().options.resourcePacks;
      for (int i = enabled.size() - 1; i >= 0; i--) {
         String id = enabled.get(i);
         if (!id.startsWith("file/")) {
            continue;
         }

         String file = id.substring(5);
         for (Sky s : all) {
            if (s.pack().fileName.equals(file)) {
               return s.key();
            }
         }
      }

      return null;
   }

   public static synchronized String selected() {
      if (!loadedChoice) {
         loadedChoice = true;
         try {
            if (Files.isRegularFile(file())) {
               JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
               selected = o.has("sky") && !o.get("sky").isJsonNull() ? o.get("sky").getAsString() : null;
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read packsky.json: {}", e.toString());
         }
      }

      return selected;
   }

   /** Back to "use the sky of an enabled resource pack". */
   public static synchronized void auto() {
      selected();
      selected = null;
      try {
         Files.deleteIfExists(file());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't reset packsky.json: {}", e.toString());
      }

      rebuild();
   }

   /** Rebuilds astra's pack (the chosen sky goes into it) and reloads resources, like every other look. */
   private static void rebuild() {
      Minecraft.getInstance().execute(() -> PackBuilder.applyAsync(
         AstraConfig.all(), VariantRegistry.get(), AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
      ));
   }

   public static synchronized void select(String key) {
      selected();
      selected = key == null ? "none" : key;
      key = selected;
      JsonObject o = new JsonObject();
      o.addProperty("sky", key);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save packsky.json: {}", e.toString());
      }

      layersFor = null;
      rebuild();
   }

   /** Every pack with a custom sky (scanned in the background; null while scanning). */
   public static List<Sky> skies() {
      if (found == null && !scanning) {
         scanning = true;
         Thread t = new Thread(PackSky::scanNow, "Astra pack skies");
         t.setDaemon(true);
         t.start();
      }

      return found;
   }

   private static final Object SCAN_LOCK = new Object();

   /**
    * Looks through every pack right now (on the calling thread). Own lock: the scan takes seconds with
    * many packs, and the sky drawn every frame reads the choice under the class lock (froze joining).
    */
   private static List<Sky> scanNow() {
      synchronized (SCAN_LOCK) {
         return scanLocked();
      }
   }

   private static List<Sky> scanLocked() {
      if (found != null) {
         scanning = false;
         return found;
      }

      List<Sky> out = new ArrayList<>();
      try {
         List<ExternalPack> packs = new ArrayList<>(UserPacks.scan());
         packs.addAll(ExternalPack.scan(Minecraft.getInstance().getResourcePackDirectory()));
         // Skies from the Astra server (medc_data/styles/sky).
         java.nio.file.Path astraSkies = AstraStyles.dir().resolve("sky");
         if (java.nio.file.Files.isDirectory(astraSkies)) {
            packs.addAll(ExternalPack.scan(astraSkies));
         }

         java.util.Set<String> seen = new java.util.HashSet<>();
         for (ExternalPack p : packs) {
            try {
               // Many packs carry the same sky several times (FabricSkyboxes, optifine/, mcpatcher/):
               // FabricSkyboxes first (separate, sharper pictures), else one OptiFine folder.
               List<String> fsb = new ArrayList<>(p.list(rel -> FSB.matcher(rel).matches()));
               List<String> opt = p.list(rel -> OPTIFINE.matcher(rel).matches());
               boolean hasOptifine = opt.stream().anyMatch(x -> x.toLowerCase().contains("/optifine/"));
               List<String> of = new ArrayList<>(opt.stream().filter(x -> x.toLowerCase().contains(hasOptifine ? "/optifine/" : "/mcpatcher/")).toList());
               of.sort(String::compareTo);
               fsb.sort(String::compareTo);
               List<String> files = fsb.isEmpty() ? of : fsb;
               if (!files.isEmpty() && !p.key.equals("astra") && !seen.contains(p.key)) {
                  Sky s = new Sky(p.key, p.displayName, fsb.isEmpty() ? "OptiFine" : "FabricSkyboxes", p, List.copyOf(files), List.copyOf(of));
                  // Some packs only carry the sky settings without the pictures: nothing to show, so not listed.
                  if (hasPictures(s) || !fsb.isEmpty() && !of.isEmpty() && hasPictures(new Sky(p.key, p.displayName, "OptiFine", p, List.copyOf(of), List.copyOf(of)))) {
                     seen.add(p.key);
                     out.add(s);
                  }
               }
            } catch (Exception e) {
               AstraClient.LOGGER.info("Couldn't look for a sky in {}: {}", p.displayName, e.toString());
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't look for pack skies: {}", e.toString());
      }

      out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
      // Astra's own skies first.
      for (String[] b : BUILT_IN) {
         ExternalPack p = ExternalPack.builtIn(b[0], b[1]);
         List<String> files = p == null ? List.of() : p.list(rel -> OPTIFINE.matcher(rel).matches());
         if (!files.isEmpty()) {
            out.add(0, new Sky(p.key, p.displayName, "Astra", p, List.copyOf(files), List.copyOf(files)));
         }
      }

      found = List.copyOf(out);
      scanning = false;
      return found;
   }

   /** True when at least one layer's picture is really in the pack. */
   private static boolean hasPictures(Sky sky) {
      for (Layer l : read(sky)) {
         if (l.sheet != null && sky.pack().hasFile(l.sheet)) {
            return true;
         }

         if (l.faces != null) {
            for (String f : l.faces) {
               if (f != null && sky.pack().hasFile(f)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   // --- other sky mods ----------------------------------------------------------------------------

   /** Skyboxify (and OptiFine ports) draw OptiFine skies from loaded packs (Skyboxify's camera bug: SkyboxifyCameraFixMixin). */
   private static boolean optifineMod() {
      var l = FabricLoader.getInstance();
      return l.isModLoaded("skyboxify") || l.isModLoaded("optiboxes") || l.isModLoaded("fabric-skyboxes-interop");
   }

   /** FabricSkyboxes / Nuit draw FabricSkyboxes skies from loaded packs. */
   private static boolean fsbMod() {
      var l = FabricLoader.getInstance();
      return l.isModLoaded("fabricskyboxes") || l.isModLoaded("nuit");
   }

   /** True when an installed sky mod draws this sky from the loaded packs, so astra stays out of its way. */
   private static boolean modDraws(Sky s) {
      return s != null && (fsbMod() && s.format().equals("FabricSkyboxes") || optifineMod() && !s.optifine().isEmpty());
   }

   private static Sky find(String key) {
      List<Sky> all = found;
      return key == null || all == null ? null : all.stream().filter(s -> s.key().equals(key)).findFirst().orElse(null);
   }

   // --- into astra's pack --------------------------------------------------------------------------

   /**
    * Called while astra's pack is built: copies the chosen sky in (as OptiFine and/or FabricSkyboxes files),
    * so Skyboxify / FabricSkyboxes pick it up on the resource reload. Sky styles tint the pictures.
    */
   public static int writeInto(Path root) {
      String key = selected();
      if (key == null || key.equals("none")) {
         return 0;
      }

      Sky sky = find(key);
      if (sky == null) {
         scanNow();
         sky = find(key);
      }

      if (sky == null) {
         return 0;
      }

      java.util.function.IntUnaryOperator tint = SkyTint.activeOp();
      int written = 0;
      try {
         if (!sky.optifine().isEmpty()) {
            Path dir = root.resolve("assets/minecraft/optifine/sky/world0");
            Files.createDirectories(dir);
            java.util.Map<String, String> copied = new java.util.HashMap<>();
            List<String> props = new ArrayList<>(sky.optifine());
            props.sort((a, b) -> Integer.compare(number(a), number(b)));
            int n = 1;
            for (String rel : props) {
               byte[] data = sky.pack().readFile(rel);
               if (data == null) {
                  continue;
               }

               Properties p = new Properties();
               p.load(new java.io.InputStreamReader(new ByteArrayInputStream(data), StandardCharsets.UTF_8));
               Matcher m = OPTIFINE.matcher(rel);
               String base = m.matches() ? m.group(3) : "sky" + n;
               String src = resolve(rel.substring(0, rel.lastIndexOf('/') + 1), p.getProperty("source", "./" + base + ".png"));
               String name = copied.get(src);
               if (name == null) {
                  name = "astra_" + copied.size() + ".png";
                  if (!copyPicture(sky.pack(), src, dir.resolve(name), tint)) {
                     continue;
                  }

                  copied.put(src, name);
                  written++;
               }

               p.setProperty("source", "./" + name);
               // Without Properties' date line: the same sky gives the same file, so Apply doesn't see a changed sky every time.
               java.io.StringWriter text = new java.io.StringWriter();
               p.store(text, null);
               StringBuilder kept = new StringBuilder();
               text.toString().lines().filter(l -> !l.startsWith("#")).sorted().forEach(l -> kept.append(l).append('\n'));
               Files.write(dir.resolve("sky" + n++ + ".properties"), kept.toString().getBytes(StandardCharsets.ISO_8859_1));

               written++;
            }
         }

         if (sky.format().equals("FabricSkyboxes")) {
            for (String rel : sky.files()) {
               byte[] data = sky.pack().readFile(rel);
               if (data == null) {
                  continue;
               }

               Path dest = root.resolve(rel);
               Files.createDirectories(dest.getParent());
               com.astra.AtomicIo.write(dest, data);
               written++;
            }

            for (Layer l : read(sky)) {
               List<String> pics = new ArrayList<>();
               if (l.sheet != null) {
                  pics.add(l.sheet);
               }

               if (l.faces != null) {
                  for (String f : l.faces) {
                     if (f != null) {
                        pics.add(f);
                     }
                  }
               }

               for (String pic : pics) {
                  Path dest = root.resolve(pic);
                  if (!Files.exists(dest) && copyPicture(sky.pack(), pic, dest, tint)) {
                     written++;
                  }
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't copy the sky {} into Astra's pack: {}", sky.name(), e.toString());
      }

      AstraClient.LOGGER.info("Pack sky {} copied into Astra's pack ({} files)", sky.name(), written);
      return written;
   }

   private static int number(String rel) {
      Matcher m = OPTIFINE.matcher(rel);
      String digits = (m.matches() ? m.group(3) : rel).replaceAll("\\D", "");
      return digits.isEmpty() || digits.length() > 6 ? 0 : Integer.parseInt(digits);
   }

   private static boolean copyPicture(ExternalPack pack, String path, Path dest, java.util.function.IntUnaryOperator tint) throws java.io.IOException {
      byte[] b = pack.readFile(path);
      if (b == null) {
         return false;
      }

      Files.createDirectories(dest.getParent());
      if (tint == null) {
         com.astra.AtomicIo.write(dest, b);
         return true;
      }

      try (NativeImage img = NativeImage.read(b)) {
         for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
               int c = com.astra.compat.Gui.px(img, x, y);
               com.astra.compat.Gui.setPx(img, x, y, c & 0xFF000000 | tint.applyAsInt(c) & 0xFFFFFF);
            }
         }

         img.writeToFile(dest);
      }

      return true;
   }

   public static void rescan() {
      found = null;
      layersFor = null;
   }

   // --- reading a sky -----------------------------------------------------------------------------

   private static int time(String hhmm) {
      if (hhmm == null) {
         return -1;
      }

      String[] p = hhmm.trim().split(":");
      int h = Integer.parseInt(p[0].trim());
      int m = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0;
      return Math.floorMod(h * 1000 + m * 1000 / 60 - 6000, 24000);
   }

   private static String resolve(String dir, String src) {
      if (src.startsWith("./")) {
         return dir + src.substring(2);
      } else if (src.contains(":")) {
         String[] ns = src.split(":", 2);
         return "assets/" + ns[0] + "/" + ns[1];
      } else if (!src.contains("/")) {
         return dir + src;
      } else {
         return src.startsWith("assets/") ? src : "assets/minecraft/" + src;
      }
   }

   private static List<Layer> read(Sky sky) {
      List<Layer> out = new ArrayList<>();
      for (String rel : sky.files()) {
         try {
            byte[] data = sky.pack().readFile(rel);
            if (data == null) {
               continue;
            }

            Layer l = new Layer();
            String dir = rel.substring(0, rel.lastIndexOf('/') + 1);
            if (!sky.format().equals("FabricSkyboxes")) {
               Properties p = new Properties();
               p.load(new java.io.InputStreamReader(new ByteArrayInputStream(data), StandardCharsets.UTF_8));
               Matcher m = OPTIFINE.matcher(rel);
               String base = m.matches() ? m.group(3) : "sky1";
               String digits = base.replaceAll("\\D", "");
               l.order = digits.isEmpty() || digits.length() > 6 ? 0 : Integer.parseInt(digits);
               l.sheet = resolve(dir, p.getProperty("source", "./" + base + ".png"));
               l.startIn = time(p.getProperty("startFadeIn"));
               l.endIn = time(p.getProperty("endFadeIn"));
               l.endOut = time(p.getProperty("endFadeOut"));
               l.startOut = time(p.getProperty("startFadeOut"));
               l.add = p.getProperty("blend", "add").trim().equalsIgnoreCase("add");
               l.rotate = Boolean.parseBoolean(p.getProperty("rotate", "true").trim());
               l.speed = Float.parseFloat(p.getProperty("speed", "1").trim());
               String[] a = p.getProperty("axis", "0 0 1").trim().split("\\s+");
               if (a.length == 3) {
                  l.axis = new Vector3f(Float.parseFloat(a[0]), Float.parseFloat(a[1]), Float.parseFloat(a[2]));
               }
            } else {
               JsonObject o = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
               String type = o.has("type") ? o.get("type").getAsString() : "";
               if (o.has("textures") && o.get("textures").isJsonObject()) {
                  JsonObject t = o.getAsJsonObject("textures");
                  l.faces = new String[6];
                  for (int i = 0; i < 6; i++) {
                     l.faces[i] = t.has(FACES[i]) ? resolve(dir, t.get(FACES[i]).getAsString()) : null;
                  }
               } else if (o.has("texture")) {
                  l.sheet = resolve(dir, o.get("texture").getAsString());
               } else {
                  continue; // colour-only skies and other kinds aren't drawn
               }

               if (o.has("properties")) {
                  JsonObject pr = o.getAsJsonObject("properties");
                  if (pr.has("fade")) {
                     JsonObject f = pr.getAsJsonObject("fade");
                     l.startIn = f.has("startFadeIn") ? Math.floorMod(f.get("startFadeIn").getAsInt(), 24000) : -1;
                     l.endIn = f.has("endFadeIn") ? Math.floorMod(f.get("endFadeIn").getAsInt(), 24000) : -1;
                     l.startOut = f.has("startFadeOut") ? Math.floorMod(f.get("startFadeOut").getAsInt(), 24000) : -1;
                     l.endOut = f.has("endFadeOut") ? Math.floorMod(f.get("endFadeOut").getAsInt(), 24000) : -1;
                     if (f.has("alwaysOn") && f.get("alwaysOn").getAsBoolean()) {
                        l.startIn = -1;
                     }
                  }

                  l.rotate = pr.has("shouldRotate") && pr.get("shouldRotate").getAsBoolean();
                  if (pr.has("rotation")) {
                     JsonObject r = pr.getAsJsonObject("rotation");
                     if (r.has("rotationSpeed")) {
                        l.speed = r.get("rotationSpeed").getAsFloat();
                     }

                     if (r.has("axis") && r.get("axis").isJsonArray() && r.getAsJsonArray("axis").size() == 3) {
                        var ax = r.getAsJsonArray("axis");
                        l.axis = new Vector3f(ax.get(0).getAsFloat(), ax.get(1).getAsFloat(), ax.get(2).getAsFloat());
                     }
                  }
               }

               l.add = o.has("blend") && o.getAsJsonObject("blend").has("type") && o.getAsJsonObject("blend").get("type").getAsString().contains("add");
               l.order = out.size();
            }

            out.add(l);
         } catch (Exception e) {
            AstraClient.LOGGER.info("Skipping sky layer {}: {}", rel, e.toString());
         }
      }

      out.sort((a, b) -> Integer.compare(a.order, b.order));
      return out;
   }

   // --- previews (Pack Skies page) -------------------------------------------------------------------

   private static final java.util.Map<String, Identifier> PREVIEWS = new java.util.concurrent.ConcurrentHashMap<>();
   private static final java.util.Map<String, NativeImage> PREVIEW_PX = new java.util.concurrent.ConcurrentHashMap<>();
   private static final java.util.Set<String> PREVIEW_TRIED = java.util.concurrent.ConcurrentHashMap.newKeySet();

   /**
    * A small panorama of a pack's sky (its horizon: the side faces), or null while it loads in the background.
    * Game thread.
    */
   public static Identifier preview(Sky s) {
      Identifier id = PREVIEWS.get(s.key());
      if (id != null) {
         return id;
      }

      NativeImage px = PREVIEW_PX.remove(s.key());
      if (px != null) {
         Identifier tex = Identifier.fromNamespaceAndPath("astra", "pack_sky_preview/" + Integer.toHexString(s.key().hashCode()));
         Minecraft.getInstance().getTextureManager().register(tex, com.astra.compat.Gui.dynamicTexture("pack sky preview", px));
         PREVIEWS.put(s.key(), tex);
         return tex;
      }

      if (PREVIEW_TRIED.add(s.key())) {
         java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
               String path = null;
               boolean sheet = false;
               for (Layer l : read(s)) {
                  if (l.add) {
                     continue;
                  }

                  if (l.sheet != null) {
                     path = l.sheet;
                     sheet = true;
                     break;
                  }

                  if (l.faces != null) {
                     for (int i = 2; i < 6 && path == null; i++) {
                        path = l.faces[i];
                     }

                     if (path != null) {
                        break;
                     }
                  }
               }

               if (path == null && !s.files().isEmpty()) {
                  path = s.files().get(0);
                  sheet = true;
               }

               byte[] b = path == null ? null : s.pack().readFile(path);
               if (b == null) {
                  return;
               }

               try (NativeImage src = NativeImage.read(b)) {
                  int w = src.getWidth();
                  int h = src.getHeight();
                  // A 3x2 OptiFine sheet: the lower row holds three side faces, a horizon panorama.
                  boolean grid = sheet && w >= h * 1.4;
                  int sy0 = grid ? h / 2 : 0;
                  int sh = grid ? h / 2 : h;
                  int tw = 192;
                  int th = 64;
                  NativeImage img = new NativeImage(tw, th, true);
                  for (int y = 0; y < th; y++) {
                     for (int x = 0; x < tw; x++) {
                        int c = com.astra.compat.Gui.px(src, Math.min(w - 1, x * w / tw), Math.min(h - 1, sy0 + y * sh / th));
                        com.astra.compat.Gui.setPx(img, x, y, 0xFF000000 | c & 0xFFFFFF);
                     }
                  }

                  PREVIEW_PX.put(s.key(), img);
               }
            } catch (Exception e) {
               // no picture, the row just has none
            }
         });
      }

      return null;
   }

   /** A picture from the pack as a texture; "add" layers get their brightness as transparency. */
   private static Identifier texture(ExternalPack pack, String path, boolean add, String id) {
      try {
         byte[] b = pack.readFile(path);
         if (b == null) {
            return null;
         }

         NativeImage src = NativeImage.read(b);
         int w = src.getWidth();
         int h = src.getHeight();
         // At most MAX_SIDE pixels per cube face (a 3x2 picture holds three faces across).
         int limit = w >= h * 1.4 ? 3 * MAX_SIDE : MAX_SIDE;
         int k = Math.max(1, (int)Math.ceil(Math.max(w, h) / (double)limit));
         int nw = Math.max(1, w / k);
         int nh = Math.max(1, h / k);
         NativeImage img = new NativeImage(nw, nh, true);
         java.util.function.IntUnaryOperator tint = SkyTint.activeOp();
         for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
               int c = com.astra.compat.Gui.px(src, x * k, y * k);
               if (tint != null) {
                  c = c & 0xFF000000 | tint.applyAsInt(c) & 0xFFFFFF;
               }
               if (add) {
                  int r = c >> 16 & 0xFF;
                  int g = c >> 8 & 0xFF;
                  int bl = c & 0xFF;
                  int a = Math.max(r, Math.max(g, bl)) * (c >>> 24) / 255;
                  c = a << 24 | c & 0xFFFFFF;
               }

               com.astra.compat.Gui.setPx(img, x, y, c);
            }
         }

         src.close();
         Identifier tex = Identifier.fromNamespaceAndPath("astra", "pack_sky/" + id);
         Minecraft.getInstance().getTextureManager().register(tex, com.astra.compat.Gui.dynamicTexture("pack sky", img));
         return tex;
      } catch (Exception e) {
         AstraClient.LOGGER.info("Couldn't load sky picture {}: {}", path, e.toString());
         return null;
      }
   }

   private static void load(Sky sky) {
      for (Layer old : layers) {
         if (old.sheetTex != null) {
            Minecraft.getInstance().getTextureManager().release(old.sheetTex);
         }

         if (old.faceTex != null) {
            for (Identifier t : old.faceTex) {
               if (t != null) {
                  Minecraft.getInstance().getTextureManager().release(t);
               }
            }
         }
      }

      List<Layer> ls = sky == null ? List.of() : read(sky);
      int n = 0;
      for (Layer l : ls) {
         if (l.sheet != null) {
            l.sheetTex = texture(sky.pack(), l.sheet, l.add, "l" + n++);
         } else if (l.faces != null) {
            l.faceTex = new Identifier[6];
            for (int i = 0; i < 6; i++) {
               l.faceTex[i] = l.faces[i] == null ? null : texture(sky.pack(), l.faces[i], l.add, "l" + n++);
            }
         }
      }

      layers = ls;
      layersFor = sky == null ? "" : sky.key() + "|" + AstraConfig.get(Category.SKY);
   }

   // --- drawing -----------------------------------------------------------------------------------

   /** How visible a layer is at this time of day (OptiFine's fade rules). */
   private static float fade(Layer l, long dayTime) {
      if (l.startIn < 0 || l.endIn < 0 || l.endOut < 0) {
         return 1.0F;
      }

      int t = (int)Math.floorMod(dayTime, 24000L);
      int inLen = Math.floorMod(l.endIn - l.startIn, 24000);
      int startOut = l.startOut >= 0 ? l.startOut : Math.floorMod(l.endOut - inLen, 24000);
      int rel = Math.floorMod(t - l.startIn, 24000);
      int relEndIn = inLen;
      int relStartOut = Math.floorMod(startOut - l.startIn, 24000);
      int relEndOut = Math.floorMod(l.endOut - l.startIn, 24000);
      if (rel < relEndIn) {
         return relEndIn == 0 ? 1.0F : (float)rel / relEndIn;
      } else if (rel < relStartOut) {
         return 1.0F;
      } else if (rel < relEndOut) {
         return 1.0F - (float)(rel - relStartOut) / Math.max(1, relEndOut - relStartOut);
      } else {
         return 0.0F;
      }
   }

   /** Every client tick: loads a newly chosen sky's pictures, outside of any frame. */
   public static void tick() {
      Runnable r = pendingLoad;
      if (r != null) {
         pendingLoad = null;
         r.run();
      }
   }

   /** Called after the normal sky colour is drawn (only in the overworld). */
   public static void render() {
      String key = active();
      Minecraft c = Minecraft.getInstance();
      if (key == null || c.level == null || !c.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
         return;
      }

      if (!(key + "|" + AstraConfig.get(Category.SKY)).equals(layersFor)) {
         List<Sky> all = skies();
         if (all == null) {
            return; // still scanning
         }

         Sky sky = find(key);
         // Skyboxify / FabricSkyboxes draw it from astra's pack (or the enabled pack) themselves.
         // Loaded outside the frame: newer versions refuse to make textures while the sky pass is open.
         if (pendingLoad == null) {
            String want = key + "|" + AstraConfig.get(Category.SKY);
            pendingLoad = () -> {
               if (!want.equals(layersFor)) {
                  load(modDraws(sky) ? null : sky);
                  layersFor = want;
               }
            };
         }

         return;
      }

      if (layers.isEmpty()) {
         return;
      }

      if (sheetBox == null) {
         sheetBox = buildBox(true);
         faceBox = buildBox(false);
      }

      long dayTime = c.level.getDayTime();
      // Sun angle from the time of day, like vanilla's celestial angle (0 = noon).
      double d = dayTime / 24000.0 - 0.25;
      d -= Math.floor(d);
      float celestial = (float)((d * 2.0 + (0.5 - Math.cos(d * Math.PI) / 2.0)) / 3.0);
      RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
      GpuBuffer indexBuffer = indices.getBuffer(72);
      var target = c.getMainRenderTarget();
      for (Layer l : layers) {
         float a = fade(l, dayTime);
         if (a <= 0.004F) {
            continue;
         }

         Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix());
         if (l.rotate && l.axis.lengthSquared() > 0.0F) {
            mv.rotate(celestial * (float)Math.PI * 2.0F * l.speed, new Vector3f(l.axis).normalize());
         }

         GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(mv, new Vector4f(1.0F, 1.0F, 1.0F, a), new Vector3f(), new Matrix4f());
         RenderPass pass = PhotoSky.pass("Astra pack sky", target);
         try {
            pass.setPipeline(RenderPipelines.END_SKY);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setIndexBuffer(indexBuffer, indices.type());
            if (l.sheetTex != null) {
               var tex = c.getTextureManager().getTexture(l.sheetTex);
               pass.bindTexture("Sampler0", tex.getTextureView(), tex.getSampler());
               pass.setVertexBuffer(0, sheetBox);
               pass.drawIndexed(0, 0, 72, 1);
            } else if (l.faceTex != null) {
               pass.setVertexBuffer(0, faceBox);
               for (int i = 0; i < 6; i++) {
                  if (l.faceTex[i] == null) {
                     continue;
                  }

                  var tex = c.getTextureManager().getTexture(l.faceTex[i]);
                  pass.bindTexture("Sampler0", tex.getTextureView(), tex.getSampler());
                  pass.drawIndexed(i * 8, 0, 12, 1);
               }
            }
         } finally {
            PhotoSky.done(pass);
         }
      }
   }

   /**
    * The sky cube: six faces (bottom, top, south, west, north, east), each drawn from both sides so
    * no face gets culled. sheet = UVs into a 3x2 OptiFine picture; otherwise each face uses a whole picture.
    */
   private static GpuBuffer buildBox(boolean sheet) {
      float r = 100.0F;
      // Corners per face, as seen from inside: top-left, bottom-left, bottom-right, top-right.
      float[][][] faces = {
         {{-r, -r, -r}, {-r, -r, r}, {r, -r, r}, {r, -r, -r}},
         {{-r, r, r}, {-r, r, -r}, {r, r, -r}, {r, r, r}},
         {{r, r, r}, {r, -r, r}, {-r, -r, r}, {-r, r, r}},
         {{-r, r, r}, {-r, -r, r}, {-r, -r, -r}, {-r, r, -r}},
         {{-r, r, -r}, {-r, -r, -r}, {r, -r, -r}, {r, r, -r}},
         {{r, r, -r}, {r, -r, -r}, {r, -r, r}, {r, r, r}}
      };
      float[][] uv = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
      try (ByteBufferBuilder alloc = ByteBufferBuilder.exactlySized(48 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
         BufferBuilder b = new BufferBuilder(alloc, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         Matrix4f m = new Matrix4f();
         for (int f = 0; f < 6; f++) {
            float u0 = sheet ? SHEET[f][0] / 3.0F : 0.0F;
            float v0 = sheet ? SHEET[f][1] / 2.0F : 0.0F;
            float du = sheet ? 1.0F / 3.0F : 1.0F;
            float dv = sheet ? 0.5F : 1.0F;
            for (int side = 0; side < 2; side++) {
               for (int i = 0; i < 4; i++) {
                  int k = side == 0 ? i : 3 - i;
                  float[] p = faces[f][k];
                  b.addVertex(m, p[0], p[1], p[2]).setUv(u0 + uv[k][0] * du, v0 + uv[k][1] * dv).setColor(-1);
               }
            }
         }

         try (MeshData mesh = b.buildOrThrow()) {
            return RenderSystem.getDevice().createBuffer(() -> "Astra pack sky", 40, mesh.vertexBuffer());
         }
      }
   }
}
