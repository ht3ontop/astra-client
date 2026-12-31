package com.astra;

import com.astra.compat.Game;
import com.astra.compat.Gui;
import com.astra.compat.HatModels;
import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Cosmetics {
   public static final List<String> KINDS = List.of("cape", "hat", "aura", "trail", "wings", "mini", "nametag", "pet", "back", "face");
   private static volatile List<Cosmetics.Cosmetic> all = List.of();
   private static final Map<String, Integer> MINE = new HashMap<>();
   private static final Map<UUID, Map<String, Integer>> OTHERS = new ConcurrentHashMap<>();
   private static volatile boolean loaded;
   /** id -> cosmetic of the list above (byId runs several times per player per frame). */
   private static volatile Map<Integer, Cosmetics.Cosmetic> byId = Map.of();
   private static final Map<Integer, Identifier> CAPES = new HashMap<>();
   private static volatile boolean rebuildWanted;
   private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
   private static long tick;

   private Cosmetics() {
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("presets").resolve("cosmetics");
   }

   private static Path picksFile() {
      return Accounts.dataFile("cosmetics.json");
   }

   public static List<Cosmetics.Cosmetic> all() {
      if (!loaded) {
         load();
      }

      return all;
   }

   private static void setAll(List<Cosmetics.Cosmetic> list) {
      Map<Integer, Cosmetics.Cosmetic> m = new HashMap<>();
      for (Cosmetics.Cosmetic c : list) {
         m.putIfAbsent(c.id, c);
      }

      all = list;
      byId = m;
   }

   public static List<Cosmetics.Cosmetic> ofKind(String kind) {
      return all().stream().filter(c -> c.kind.equals(kind)).toList();
   }

   public static Cosmetics.Cosmetic byId(int id) {
      all();
      return byId.get(id);
   }

   private static synchronized void load() {
      if (!loaded) {
         loaded = true;

         try {
            Path index = dir().resolve("index.json");
            List<Cosmetics.Cosmetic> fromIndex = List.of();
            try {
               if (Files.isRegularFile(index)) {
                  fromIndex = parse(JsonParser.parseString(Files.readString(index, StandardCharsets.UTF_8)).getAsJsonArray());
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't read the cosmetics list, using the built-in ones: {}", e.toString());
            }

            setAll(withBuiltIns(fromIndex));
            String built = Files.isRegularFile(builtFile()) ? Files.readString(builtFile()) : "";
            if (!hatsKey().equals(built)) {
               rebuildWanted = true;
            }

            loadPicks();
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read cosmetics: {}", e.toString());
         }
      }
   }

   private static void loadPicks() throws Exception {
      MINE.clear();
      if (Files.isRegularFile(picksFile())) {
         JsonObject o = JsonParser.parseString(Files.readString(picksFile(), StandardCharsets.UTF_8)).getAsJsonObject();

         for (String k : KINDS) {
            if (o.has(k)) {
               MINE.put(k, o.get(k).getAsInt());
            }
         }
      }
   }

   /** Another account is signed in: what it wears comes from its own file. */
   public static synchronized void reloadForAccount() {
      load();
      try {
         loadPicks();
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read cosmetics: {}", e.toString());
      }
   }

   private static List<Cosmetics.Cosmetic> parse(JsonArray arr) {
      List<Cosmetics.Cosmetic> out = new ArrayList<>();

      for (JsonElement e : arr) {
         JsonObject o = e.getAsJsonObject();
         String kind = o.get("kind").getAsString();
         if (KINDS.contains(kind)) {
            out.add(
               new Cosmetics.Cosmetic(
                  o.get("id").getAsInt(),
                  kind,
                  o.get("name").getAsString(),
                  o.has("data") && o.get("data").isJsonObject() ? o.getAsJsonObject("data") : new JsonObject(),
                  o.get("updated").getAsLong()
               )
            );
         }
      }

      return List.copyOf(out);
   }

   /** Ids from here up belong to the cosmetics shipped inside the jar; the backend must use lower ones. */
   public static final int BUILT_IN_FROM = 9000;
   private static List<Cosmetics.Cosmetic> builtIns;

   /**
    * The cosmetics in assets/astra/cosmetics work without any backend. Their pictures are copied next to the
    * downloaded ones under the same file names, so capes and model hats load through the usual path.
    */
   private static synchronized List<Cosmetics.Cosmetic> builtIns() {
      if (builtIns != null) {
         return builtIns;
      }

      builtIns = List.of();
      try (java.io.InputStream in = Cosmetics.class.getResourceAsStream("/assets/astra/cosmetics/index.json")) {
         if (in == null) {
            return builtIns;
         }

         builtIns = parse(JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray());
         Files.createDirectories(dir());

         for (Cosmetics.Cosmetic c : builtIns) {
            if (hasImage(c) || isModelHat(c)) {
               Path png = hasImage(c) ? capeFile(c) : hatTexture(c);
               if (!Files.isRegularFile(png)) {
                  try (java.io.InputStream img = Cosmetics.class.getResourceAsStream("/assets/astra/cosmetics/" + c.kind + "_" + c.id + ".png")) {
                     if (img != null) {
                        com.astra.AtomicIo.write(png, img.readAllBytes());
                     }
                  }
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the built-in cosmetics: {}", e.toString());
      }

      return builtIns;
   }

   private static List<Cosmetics.Cosmetic> withBuiltIns(List<Cosmetics.Cosmetic> fromBackend) {
      List<Cosmetics.Cosmetic> out = new ArrayList<>(fromBackend);
      for (Cosmetics.Cosmetic c : builtIns()) {
         if (out.stream().noneMatch(o -> o.id == c.id)) {
            out.add(c);
         }
      }

      out.add(0, PhotoCapes.ENTRY);

      return List.copyOf(out);
   }

   public static void refresh() {
      if (!com.astra.Backend.URL.isEmpty()) {
         load();
         Thread t = new Thread(
            () -> {
               try {
                  HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/cosmetics")))
                     .timeout(Duration.ofSeconds(10L))
                     .build();
                  HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
                  if (r.statusCode() != 200) {
                     return;
                  }

                  JsonArray arr = JsonParser.parseString(r.body()).getAsJsonArray();
                  List<Cosmetics.Cosmetic> fresh = parse(arr);
                  Files.createDirectories(dir());

                  for (Cosmetics.Cosmetic c : fresh) {
                     if (hasImage(c) || isModelHat(c)) {
                        Path png = hasImage(c) ? capeFile(c) : hatTexture(c);
                        if (!Files.isRegularFile(png)) {
                           // One picture that times out must not stop the whole list (new cosmetics, index.json).
                           try {
                              HttpRequest ir = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/cosmetics/img/") + c.id))
                                 .timeout(Duration.ofSeconds(20L))
                                 .build();
                              HttpResponse<byte[]> img = Stats.HTTP.send(ir, BodyHandlers.ofByteArray());
                              if (img.statusCode() == 200) {
                                 com.astra.AtomicIo.write(png, img.body());
                              }
                           } catch (java.io.IOException e) {
                              AstraClient.LOGGER.info("Couldn't get the picture of {}: {}", c.name, e.toString());
                           }
                        }
                     }
                  }

                  com.astra.AtomicIo.writeString(dir().resolve("index.json"), arr.toString(), StandardCharsets.UTF_8);
                  setAll(withBuiltIns(fresh));
                  String built = Files.isRegularFile(builtFile()) ? Files.readString(builtFile()) : "";
                  if (!hatsKey().equals(built)) {
                     rebuildWanted = true;
                  }
               } catch (Exception e) {
                  AstraClient.LOGGER.info("Couldn't get the cosmetics from the website: {}", e.toString());
               }
            },
            "Astra cosmetics"
         );
         t.setDaemon(true);
         t.start();
      }
   }

   /** Capes and wings are a picture each; hats, auras and trails are not. */
   public static boolean hasImage(Cosmetics.Cosmetic c) {
      return (c.kind.equals("cape") || c.kind.equals("wings")) && !c.data.has("geo") && !c.data.has("model3d");
   }

   // Who wears which wings: AstraRenderState.wings(state), filled while the player's render state is built (HatMixin).

   public static Identifier imageTexture(Cosmetics.Cosmetic c) {
      return capeTexture(c);
   }

   /** Flaps per second-ish; "speed" in the cosmetic's data, 1 by default. */
   public static float wingSpeed(Cosmetics.Cosmetic c) {
      return c.data.has("speed") ? c.data.get("speed").getAsFloat() : 1.0F;
   }

   /** How far down the wing texture the shoulder joint sits; 0.7 for older wings without "hinge". */
   public static float wingHinge(Cosmetics.Cosmetic c) {
      return c.data.has("hinge") ? c.data.get("hinge").getAsFloat() : 0.7F;
   }

   static Path capeFile(Cosmetics.Cosmetic c) {
      return dir().resolve(c.kind + "_" + c.id + "_" + c.updated + ".png");
   }

   public static int mine(String kind) {
      load();
      return MINE.getOrDefault(kind, 0);
   }

   public static synchronized void pick(String kind, int id) {
      load();
      if (id <= 0) {
         MINE.remove(kind);
      } else {
         MINE.put(kind, id);
      }

      try {
         Files.createDirectories(picksFile().getParent());
         com.astra.AtomicIo.writeString(picksFile(), mineJson().toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save cosmetics: {}", e.toString());
      }

      Badges.registerSoon();
   }

   public static synchronized JsonObject mineJson() {
      load();
      JsonObject o = new JsonObject();
      MINE.forEach(o::addProperty);
      return o;
   }

   static void setOthers(UUID player, JsonObject picks) {
      if (picks != null && !picks.isEmpty()) {
         Map<String, Integer> m = new HashMap<>();

         for (String k : KINDS) {
            if (picks.has(k)) {
               m.put(k, picks.get(k).getAsInt());
            }
         }

         OTHERS.put(player, m);
      } else {
         OTHERS.remove(player);
      }
   }

   /**
    * Menu preview: while the menu builds the preview of your player for one card, you "wear" only
    * that cosmetic. Render states made then remember it (PREVIEW_STATE), because pets, 3D hats and
    * overlays are drawn later from the state, not right away.
    */
   public static volatile Cosmetics.Cosmetic preview;
   public static final Map<Object, Cosmetics.Cosmetic> PREVIEW_STATE = java.util.Collections.synchronizedMap(new WeakHashMap<>());

   /** Like worn(), but a menu preview state shows only its one cosmetic. */
   public static Cosmetics.Cosmetic wornFor(Object state, UUID player, String kind) {
      Cosmetics.Cosmetic p = state == null ? null : PREVIEW_STATE.get(state);
      if (p != null) {
         return p.kind.equals(kind) ? p : null;
      }

      return worn(player, kind);
   }

   /** Called while a player's render state is filled (see HatMixin). */
   public static void markPreview(Object state, UUID player) {
      Cosmetics.Cosmetic p = player == null ? null : STAND_INS.get(player);
      if (p == null && preview != null && isMe(player)) {
         p = preview;
      }

      if (p != null) {
         PREVIEW_STATE.put(state, p);
      } else {
         PREVIEW_STATE.remove(state);
      }
   }

   /**
    * Menu cards: a stand-in of you per cosmetic, with its own UUID that always wears just that one.
    * Mods that look the cape up from the player later, while drawing (WaveyCapes), then still get
    * the card's cape instead of the one you wear.
    */
   private static final Map<UUID, Cosmetics.Cosmetic> STAND_INS = new ConcurrentHashMap<>();
   // Keyed by kind AND id: a hat and a back item can share an id, and sharing one stand-in made the second one's
   // cards show nothing (the stand-in "wore" the other cosmetic).
   private static final Map<String, net.minecraft.client.player.RemotePlayer> STAND_IN_OF = new HashMap<>();

   public static net.minecraft.client.player.RemotePlayer standIn(Cosmetics.Cosmetic c) {
      Minecraft mc = Minecraft.getInstance();
      String key = c.kind + ":" + c.id;
      net.minecraft.client.player.RemotePlayer p = STAND_IN_OF.get(key);
      if (p == null || p.level() != mc.level) {
         if (p != null) {
            STAND_INS.remove(p.getUUID());
         }

         UUID id = UUID.nameUUIDFromBytes(("astra-card-" + c.id + "-" + c.kind).getBytes(StandardCharsets.UTF_8));
         var me = mc.player.getGameProfile();
         p = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(id, me.name(), me.properties()));
         p.setId(-600000 - STAND_IN_OF.size());
         STAND_IN_OF.put(key, p);
      }

      // Always the newest data of this card (the list can be refreshed while the menu is open).
      STAND_INS.put(p.getUUID(), c);

      // Your skin layers (a new player shows none, not even the cape); the card's cape always shows.
      var parts = com.astra.mixin.AvatarCustomisationAccessor.astra$customisation();
      p.getEntityData().set(parts, (byte)(mc.player.getEntityData().get(parts) | net.minecraft.world.entity.player.PlayerModelPart.CAPE.getMask()));

      // No armour: a card shows only its cosmetic (your armour or elytra drew a body around it).
      for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
         net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
         net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
         net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.OFFHAND}) {
         p.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
      }

      return p;
   }

   /** The card's cosmetic when this is a menu stand-in, else null. */
   public static Cosmetics.Cosmetic standInFor(UUID id) {
      return id == null ? null : STAND_INS.get(id);
   }

   /** You: your account, or your player in this world (offline-mode servers give you another UUID). */
   public static boolean isMe(UUID id) {
      if (id == null) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      return id.equals(mc.getUser().getProfileId()) || mc.player != null && id.equals(mc.player.getUUID());
   }

   public static Cosmetics.Cosmetic worn(UUID player, String kind) {
      // While emoting, cosmetics are put away (the nametag style stays).
      if (player != null && Effects.emoteHideCosmetics && !kind.equals("nametag") && Emotes.runningId(player) != null) {
         return null;
      }

      return picked(player, kind);
   }

   /** What a player wears, also while emoting (the wardrobe shows it). */
   /** Wardrobe: a cosmetic you clicked but don't own yet, shown on you in the menu until you leave it. */
   public static volatile Cosmetics.Cosmetic tryOn;

   public static Cosmetics.Cosmetic picked(UUID player, String kind) {
      Cosmetics.Cosmetic t = tryOn;
      if (t != null && t.kind.equals(kind) && isMe(player)) {
         return t;
      }

      Cosmetics.Cosmetic card = standInFor(player);
      if (card != null) {
         return card.kind.equals(kind) ? card : null;
      }

      Cosmetics.Cosmetic pv = preview;
      if (pv != null && isMe(player)) {
         return pv.kind.equals(kind) ? pv : null;
      }

      if (player == null) {
         return null;
      } else {
         // Boxed on purpose: with a bare int on one side the ternary unboxes the map lookup and a
         // player who wears nothing (null) throws.
         Integer id = isMe(player) ? Integer.valueOf(mine(kind)) : OTHERS.getOrDefault(player, Map.of()).get(kind);
         if (id != null && id == PhotoCapes.ID) {
            return PhotoCapes.of(player);
         } else if (id != null && id > 0) {
            Cosmetics.Cosmetic c = byId(id);
            return c != null && c.kind.equals(kind) ? c : null;
         } else {
            return null;
         }
      }
   }

   /**
    * Every cape works as an elytra too: Minecraft draws the elytra from the cape picture's elytra
    * area (x 22-46, y 0-22 on a 64x32 sheet). Capes without one get it filled from their front.
    */
   static void withElytra(NativeImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      if (w != h * 2 || w < 64) {
         return;
      }

      int k = w / 64;
      int filled = 0;
      for (int y = 0; y < 22 * k; y++) {
         for (int x = 22 * k; x < 46 * k; x++) {
            if ((Gui.px(img, x, y) >>> 24) > 16) {
               filled++;
            }
         }
      }

      if (filled > 24 * 22 * k * k / 10) {
         return; // the cape has its own elytra
      }

      for (int y = 0; y < 22 * k; y++) {
         for (int x = 22 * k; x < 46 * k; x++) {
            // Wing faces are 10 wide and 20 high (front x 24-34, back 36-46); the cape front is 10x16 at (1,1).
            int fx = x / k < 34 ? x - 24 * k : x - 36 * k;
            fx = Math.max(0, Math.min(10 * k - 1, fx));
            int fy = Math.max(0, Math.min(20 * k - 1, y - 2 * k));
            int sx = k + fx;
            int sy = k + fy * 16 / 20;
            Gui.setPx(img, x, y, Gui.px(img, sx, sy) | 0xFF000000);
         }
      }

      // The wing SHAPE is what the real elytra picture leaves see-through: cut the filled area to it, otherwise the
      // wings are two flat slabs instead of wings.
      NativeImage mask = vanillaElytraShape();
      if (mask != null) {
         for (int y = 0; y < 22 * k; y++) {
            for (int x = 22 * k; x < 46 * k; x++) {
               int mx = Math.min(mask.getWidth() - 1, x * mask.getWidth() / w);
               int my = Math.min(mask.getHeight() - 1, y * mask.getHeight() / h);
               if ((Gui.px(mask, mx, my) >>> 24) < 16) {
                  Gui.setPx(img, x, y, 0);
               }
            }
         }
      }
   }

   private static NativeImage elytraShape;
   private static boolean elytraShapeTried;

   /** The vanilla elytra picture (only its see-through shape is used), read once. */
   private static synchronized NativeImage vanillaElytraShape() {
      if (!elytraShapeTried) {
         elytraShapeTried = true;
         try {
            var stack = Minecraft.getInstance().getResourceManager().getResourceStack(Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png"));
            if (!stack.isEmpty()) {
               // the last one is the game's own, whatever a resource pack changed
               try (var in = stack.get(stack.size() - 1).open()) {
                  elytraShape = NativeImage.read(in);
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the elytra shape: {}", e.toString());
         }
      }

      return elytraShape;
   }

   public static Identifier capeTexture(Cosmetics.Cosmetic c) {
      c = PhotoCapes.resolve(c);
      if (c == null) {
         return null;
      }

      if (com.astra.styles.AnimCapes.is(c)) {
         Identifier anim = com.astra.styles.AnimCapes.texture(c);
         if (anim != null) {
            return anim;
         }
         // still downloading (or no server): its still picture from the jar until the frames are there
      }

      Identifier have = CAPES.get(c.id);
      if (have != null) {
         CapeAnimator.used(c.id);
         return have;
      }

      if (!CAPES.containsKey(c.id) && Minecraft.getInstance().isSameThread()) {
         // Not downloaded (yet): look on disk again in 2 s, not every frame for every wearer.
         Long retry = MISSING.get(c.id);
         if (retry != null && System.currentTimeMillis() < retry) {
            return null;
         }

         Path png = capeFile(c);
         if (!Files.isRegularFile(png)) {
            MISSING.put(c.id, System.currentTimeMillis() + 2000L);
            fetchMcCape(c, png);
            return null;
         }

         MISSING.remove(c.id);
         if (!PREDECODED.containsKey(c.id) && !PREFETCH_FAILED.remove(c.id)) {
            // first sight: read and decode it off the render thread; it shows a frame or two later
            prefetchOne(c, png);
            return null;
         }

         try {
            NativeImage pre = PREDECODED.remove(c.id);
            long t0 = System.nanoTime();
            NativeImage img = pre != null ? pre : NativeImage.read(Files.readAllBytes(png));
            if (pre == null) {
               PreviewStats.sync(System.nanoTime() - t0);
            }
            // a prefetched picture already got its elytra part in the background
            if (pre == null && c.kind.equals("cape")) {
               withElytra(img);
            }
            Identifier id = Identifier.fromNamespaceAndPath("astra", "cosmetics/" + c.kind + "_" + c.id + "_" + c.updated);
            var dyn = Gui.dynamicTexture("cape " + c.name, img);
            Minecraft.getInstance().getTextureManager().register(id, dyn);
            CAPES.put(c.id, id);
            if (c.kind.equals("cape") && !c.data.has("still") || c.data.has("anim")) {
               CapeAnimator.track(c.id, dyn, c.data.has("anim") ? c.data.get("anim").getAsString() : null);
            }
            return id;
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load the cape {}: {}", c.name, e.toString());
            CAPES.put(c.id, null);
            return null;
         }
      } else {
         return null;
      }
   }

   /** Concurrent: the background prefetch takes entries out while the render thread reads and adds them. */
   private static final Map<Integer, Long> MISSING = new ConcurrentHashMap<>();
   /** Pictures read and decoded in the background (prefetch), waiting to become textures on the render thread. */
   private static final Map<Integer, NativeImage> PREDECODED = new ConcurrentHashMap<>();
   private static final java.util.Set<Integer> PREFETCHING = ConcurrentHashMap.newKeySet();
   /** The background read failed: the render thread does it the old way once (and logs why). */
   private static final java.util.Set<Integer> PREFETCH_FAILED = ConcurrentHashMap.newKeySet();

   /** One picture read and decoded on a background thread (capeTexture on first sight). */
   private static void prefetchOne(Cosmetics.Cosmetic c, Path png) {
      if (!PREFETCHING.add(c.id)) {
         return;
      }

      try {
         net.minecraft.util.Util.backgroundExecutor().execute(() -> {
            try {
               NativeImage img = NativeImage.read(Files.readAllBytes(png));
               if (c.kind.equals("cape")) {
                  withElytra(img);
               }
               PREDECODED.put(c.id, img);
               MISSING.remove(c.id);
            } catch (Throwable e) {
               PREFETCH_FAILED.add(c.id);
            } finally {
               PREFETCHING.remove(c.id);
            }
         });
      } catch (RuntimeException e) {
         PREFETCHING.remove(c.id);
         PREFETCH_FAILED.add(c.id);
      }
   }

   /**
    * The cosmetic pictures of a whole list read from disk and decoded off the render thread, so the cards show
    * them at once instead of one stall per card (the Wardrobe calls this when a tab opens).
    */
   public static void prefetch(java.util.Collection<Cosmetics.Cosmetic> list) {
      for (Cosmetics.Cosmetic c0 : list) {
         Cosmetics.Cosmetic c = PhotoCapes.resolve(c0);
         if (c == null || CAPES.containsKey(c.id) || PREDECODED.containsKey(c.id) || !hasImage(c)) {
            continue;
         }

         Path png = capeFile(c);
         if (!Files.isRegularFile(png) || !PREFETCHING.add(c.id)) {
            continue;
         }

         net.minecraft.util.Util.backgroundExecutor().execute(() -> {
            try {
               NativeImage img = NativeImage.read(Files.readAllBytes(png));
               if (c.kind.equals("cape")) {
                  withElytra(img);
               }
               PREDECODED.put(c.id, img);
               MISSING.remove(c.id);
            } catch (Exception e) {
               // the render thread tries again the normal way
            } finally {
               PREFETCHING.remove(c.id);
            }
         });
      }
   }
   private static final Map<Integer, Long> MC_TRIED = new ConcurrentHashMap<>();

   /** The original Minecraft capes (data "mc" = the texture hash) are fetched from Mojang once, then kept on disk. */
   public static boolean isMcCape(Cosmetics.Cosmetic c) {
      return c != null && c.kind.equals("cape") && c.data.has("mc");
   }

   private static void fetchMcCape(Cosmetics.Cosmetic c, Path png) {
      if (!isMcCape(c)) {
         return;
      }

      long now = System.currentTimeMillis();
      Long next = MC_TRIED.get(c.id);
      if (next != null && now < next) {
         return;
      }

      MC_TRIED.put(c.id, now + 60_000L);
      String hash = c.data.get("mc").getAsString();
      if (!hash.matches("[0-9a-f]{64}")) {
         return;
      }

      Thread t = new Thread(() -> {
         try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://textures.minecraft.net/texture/" + hash)).timeout(Duration.ofSeconds(15L)).build();
            HttpResponse<byte[]> r = Stats.HTTP.send(req, BodyHandlers.ofByteArray());
            if (r.statusCode() == 200 && r.body().length > 0 && r.body().length < 2_000_000) {
               Files.createDirectories(png.getParent());
               com.astra.AtomicIo.write(png, r.body());
            }
         } catch (Exception e) {
            AstraClient.LOGGER.info("Couldn't get the Minecraft cape {}: {}", c.name, e.toString());
         }
      }, "Astra MC cape");
      t.setDaemon(true);
      t.start();
   }
   private static final Map<String, Identifier> TINTED = new HashMap<>();

   /** A copy of a cape / wings picture in another colour (made once per colour, animated like the rest). */
   public static Identifier tintedTexture(Cosmetics.Cosmetic c, int tint) {
      c = PhotoCapes.resolve(c);
      if (c == null) {
         return null;
      }

      if (com.astra.styles.AnimCapes.is(c)) {
         return capeTexture(c);  // animated capes keep their own colours (the still picture is only a stand-in)
      }

      String key = c.id + "|" + Integer.toHexString(tint);
      if (TINTED.containsKey(key)) {
         CapeAnimator.used(key);
         return TINTED.get(key);
      }

      Long retry = MISSING.get(c.id);
      if (retry != null && System.currentTimeMillis() < retry) {
         return null;
      }

      Path png = capeFile(c);
      if (!Files.isRegularFile(png) || !Minecraft.getInstance().isSameThread()) {
         return capeTexture(c);
      }

      NativeImage img = TINT_READY.remove(key);
      if (img == null) {
         if (TINT_FAILED.remove(key)) {
            TINTED.put(key, null);
            return null;
         }

         // read, decode and recolour in the background; it becomes a texture here on a later frame
         tintInBackground(c, tint, key, png);
         return null;
      }

      try {
         Identifier id = Identifier.fromNamespaceAndPath("astra", "cosmetics/tinted_" + c.id + "_" + Integer.toHexString(tint) + "_" + c.updated);
         var dyn = Gui.dynamicTexture("tinted " + c.name, img);
         Minecraft.getInstance().getTextureManager().register(id, dyn);
         TINTED.put(key, id);
         if (c.kind.equals("cape") || c.data.has("anim")) {
            CapeAnimator.track(key, dyn, c.data.has("anim") ? c.data.get("anim").getAsString() : null);
         }

         return id;
      } catch (Exception e) {
         TINTED.put(key, null);
         return null;
      }
   }

   /** Tinted pictures made in the background, waiting to become textures on the render thread. */
   private static final Map<String, NativeImage> TINT_READY = new ConcurrentHashMap<>();
   private static final java.util.Set<String> TINT_BUSY = ConcurrentHashMap.newKeySet();
   private static final java.util.Set<String> TINT_FAILED = ConcurrentHashMap.newKeySet();

   private static void tintInBackground(Cosmetics.Cosmetic c, int tint, String key, Path png) {
      if (!TINT_BUSY.add(key)) {
         return;
      }

      try {
         net.minecraft.util.Util.backgroundExecutor().execute(() -> {
            try {
               NativeImage img = NativeImage.read(Files.readAllBytes(png));
               if (c.kind.equals("cape")) {
                  withElytra(img);
               }
               for (int y = 0; y < img.getHeight(); y++) {
                  for (int x = 0; x < img.getWidth(); x++) {
                     int px = Gui.px(img, x, y);
                     if (px >>> 24 != 0) {
                        Gui.setPx(img, x, y, Extras.colorize(px, tint));
                     }
                  }
               }

               TINT_READY.put(key, img);
            } catch (Throwable e) {
               TINT_FAILED.add(key);
            } finally {
               TINT_BUSY.remove(key);
            }
         });
      } catch (RuntimeException e) {
         TINT_BUSY.remove(key);
         TINT_FAILED.add(key);
      }
   }

   private static final Map<Integer, Integer> CAPE_WIDTH = new HashMap<>();

   /** Width in pixels of the cape's sheet (64, 128, 256...), or 0 while it isn't on disk. */
   public static int capeSheetWidth(Cosmetics.Cosmetic c) {
      c = PhotoCapes.resolve(c);
      if (c == null) {
         return 0;
      }

      if (com.astra.styles.AnimCapes.is(c) && com.astra.styles.AnimCapes.texture(c) != null) {
         return com.astra.styles.AnimCapes.SHEET;
      }

      Integer have = CAPE_WIDTH.get(c.id);
      if (have != null) {
         return have;
      }

      int w = 0;
      try (java.io.InputStream in = Files.newInputStream(capeFile(c))) {
         // PNG header: width is the big-endian int at byte 16.
         byte[] head = in.readNBytes(24);
         if (head.length == 24) {
            w = (head[16] & 0xFF) << 24 | (head[17] & 0xFF) << 16 | (head[18] & 0xFF) << 8 | head[19] & 0xFF;
         }
      } catch (Exception ignored) {
      }

      if (w > 0) {
         CAPE_WIDTH.put(c.id, w);
      }

      return w;
   }

   public static int[] capeFront(Cosmetics.Cosmetic c) {
      c = PhotoCapes.resolve(c);
      if (c == null) {
         return null;
      }

      Path png = capeFile(c);
      if (!Files.isRegularFile(png)) {
         return null;
      }

      try (NativeImage img = NativeImage.read(Files.readAllBytes(png))) {
         int k = Math.max(1, img.getWidth() / 64);
         int step = Math.max(1, k / 2);
         int w = 10 * k / step;
         int h = 16 * k / step;
         int[] out = new int[2 + w * h];
         out[0] = w;
         out[1] = h;

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               out[2 + y * w + x] = Gui.px(img, k + x * step, k + y * step);
            }
         }

         return out;
      } catch (Exception e) {
         return null;
      }
   }

   public static boolean isModelHat(Cosmetics.Cosmetic c) {
      return c.kind.equals("hat") && c.data.has("model");
   }

   private static Path hatTexture(Cosmetics.Cosmetic c) {
      return dir().resolve("hat_" + c.id + "_" + c.updated + ".png");
   }

   private static Path builtFile() {
      return dir().resolve("hats_built.txt");
   }

   private static String hatsKey() {
      // The astra version too: a new version rebuilds the pack once (fixes in generated files reach it).
      StringBuilder sb = new StringBuilder("v2;" + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("astra")
         .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?") + ";");

      for (Cosmetics.Cosmetic c : all()) {
         if (isModelHat(c) && Files.isRegularFile(hatTexture(c))) {
            sb.append(c.id).append('_').append(c.updated).append(';');
         }
      }

      return sb.toString();
   }

   static int writeHats(Path packRoot) {
      List<HatModels.Hat> hats = new ArrayList<>();

      for (Cosmetics.Cosmetic c : all()) {
         if (isModelHat(c) && Files.isRegularFile(hatTexture(c))) {
            hats.add(new HatModels.Hat(c.id, c.data.get("model").getAsString(), hatTexture(c)));
         }
      }

      try {
         int n = HatModels.write(packRoot.resolve("assets"), hats);
         Files.createDirectories(dir());
         com.astra.AtomicIo.writeString(builtFile(), hatsKey());
         return n;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't add the hats to the pack: {}", e.toString());
         return 0;
      }
   }

   public static void addGuiDisplay(JsonObject model) {
      JsonObject display = model.has("display") && model.get("display").isJsonObject() ? model.getAsJsonObject("display") : new JsonObject();
      if (!display.has("gui")) {
         float[] lo = new float[]{99.0F, 99.0F, 99.0F};
         float[] hi = new float[]{-99.0F, -99.0F, -99.0F};

         for (JsonElement e : model.getAsJsonArray("elements")) {
            JsonObject o = e.getAsJsonObject();

            for (int i = 0; i < 3; i++) {
               lo[i] = Math.min(lo[i], o.getAsJsonArray("from").get(i).getAsFloat());
               hi[i] = Math.max(hi[i], o.getAsJsonArray("to").get(i).getAsFloat());
            }
         }

         float size = Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2]));
         float s = Math.max(0.2F, Math.min(1.0F, 12.0F / Math.max(1.0F, size)));
         JsonObject gui = new JsonObject();
         JsonArray rot = new JsonArray();
         JsonArray tr = new JsonArray();
         JsonArray sc = new JsonArray();
         rot.add(25);
         rot.add(-35);
         rot.add(0);

         for (int i = 0; i < 3; i++) {
            tr.add(-((lo[i] + hi[i]) / 2.0F - 8.0F) * s);
            sc.add(s);
         }

         gui.add("rotation", rot);
         gui.add("translation", tr);
         gui.add("scale", sc);
         display.add("gui", gui);
         model.add("display", display);
      }
   }

   public static ItemStack hatStack(Cosmetics.Cosmetic c) {
      if (isModelHat(c)) {
         return HatModels.stack(c.id);
      }

      String item = c.data.has("item") ? c.data.get("item").getAsString() : "";
      Item it = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(item.replaceFirst("^minecraft:", "")));
      return new ItemStack(it);
   }

   public static float hatScale(Cosmetics.Cosmetic c) {
      return c.data.has("scale") ? c.data.get("scale").getAsFloat() : 1.0F;
   }

   public static boolean rainbow(Cosmetics.Cosmetic c) {
      return c.data.has("color") && c.data.get("color").getAsString().equalsIgnoreCase("rainbow");
   }

   public static int color(Cosmetics.Cosmetic c) {
      if (rainbow(c)) {
         return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000L / 3000.0F, 0.85F, 1.0F) & 16777215;
      }

      try {
         return Integer.parseInt(c.data.get("color").getAsString(), 16);
      } catch (Exception e) {
         return 16777215;
      }
   }

   private static ParticleOptions particle(Cosmetics.Cosmetic c) {
      String p = c.data.has("particle") ? c.data.get("particle").getAsString() : "end_rod";
      if (p.equals("dust")) {
         return Game.dust(color(c), 1.0F);
      }

      ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.withDefaultNamespace(p.replaceFirst("^minecraft:", "")));
      return type instanceof ParticleOptions e ? e : null;
   }

   public static void tick(Minecraft mc) {
      if (rebuildWanted && mc.getOverlay() == null) {
         rebuildWanted = false;
         // The pack scan can take seconds (or wait for one already running): never on the game thread.
         java.util.concurrent.CompletableFuture.supplyAsync(VariantRegistry::get).thenAcceptAsync(v -> PackBuilder.applyAsync(
            AstraConfig.all(),
            v,
            AstraConfig.toggles(),
            AstraConfig.shieldColor(),
            AstraConfig.disabledShieldColor(),
            AstraConfig.cobwebOpacity()
         ), mc);
      }

      if (mc.level != null && mc.player != null) {
         tick++;

         for (AbstractClientPlayer p : mc.level.players()) {
            if (!p.isInvisible() && !(p.distanceToSqr(mc.player) > 4096.0)) {
               boolean me = p == mc.player;
               boolean firstPerson = me && mc.options.getCameraType() == CameraType.FIRST_PERSON;
               UUID id = p.getUUID();
               Cosmetics.Cosmetic aura = worn(id, "aura");
               Cosmetics.Cosmetic trail = worn(id, "trail");
               Vec3 pos = new Vec3(p.getX(), p.getY(), p.getZ());
               if (aura != null && !aura.data.has("render") && !aura.data.has("geo") && !aura.data.has("model3d")) {
                  int auraTint = Extras.tintOf(id, "aura");
                  ParticleOptions fx = auraTint >= 0 ? Game.dust(auraTint, 1.0F) : particle(aura);
                  String shape = aura.data.has("shape") ? aura.data.get("shape").getAsString() : "ring";
                  if (fx != null && (!firstPerson || shape.equals("ring"))) {
                     aura(mc, p, pos, fx, shape);
                  }
               }

               Vec3 last = LAST_POS.put(id, pos);
               if (trail != null && !trail.data.has("render") && !trail.data.has("model3d") && Extras.trailParticles() && last != null && last.distanceToSqr(pos) > 0.0025) {
                  int trailTint = Extras.tintOf(id, "trail");
                  ParticleOptions fx = trailTint >= 0 ? Game.dust(trailTint, 1.0F) : particle(trail);
                  if (fx != null) {
                     trail(mc, p, last, pos, fx, trail.data.has("shape") ? trail.data.get("shape").getAsString() : "line");
                  }
               }
            }
         }

         LAST_POS.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
      } else {
         LAST_POS.clear();
      }
   }

   private static void aura(Minecraft mc, AbstractClientPlayer p, Vec3 pos, ParticleOptions fx, String shape) {
      double h = p.getBbHeight();
      double t = (tick + p.getId() * 7) * 0.15;
      switch (shape) {
         case "spiral":
            double y = tick % 40L / 40.0 * h;

            for (int i = 0; i < 2; i++) {
               double a = t * 2.0 + i * Math.PI;
               spawn(mc, fx, pos.x + Math.cos(a) * 0.55, pos.y + y, pos.z + Math.sin(a) * 0.55);
            }
            break;
         case "halo":
            if (tick % 2L != 0L) {
               return;
            }

            for (int i = 0; i < 2; i++) {
               double a = t + i * Math.PI;
               spawn(mc, fx, pos.x + Math.cos(a) * 0.35, pos.y + h + 0.35, pos.z + Math.sin(a) * 0.35);
            }
            break;
         case "cloud":
            if (tick % 2L != 0L) {
               return;
            }

            RandomSource r = p.getRandom();
            spawn(
               mc, fx, pos.x + (r.nextDouble() - 0.5) * 1.2, pos.y + r.nextDouble() * h, pos.z + (r.nextDouble() - 0.5) * 1.2
            );
            break;
         case "wings": {
            // A few points travel along each wing's top edge (and one along the lower feathers) every
            // tick; the wings swing back and forth slowly so they read as flapping.
            double flap = 0.12 + 0.12 * Math.sin(tick * 0.18);
            for (int k = 0; k < 3; k++) {
               double u = (tick * 0.11 + k / 3.0) % 1.0;
               double side = 0.15 + u * 0.95;
               double up = h * 0.72 + Math.sin(u * Math.PI) * 0.45 - u * 0.25;
               double back = 0.3 + u * flap * 2.0;
               behind(mc, p, pos, fx, side, up, back);
               behind(mc, p, pos, fx, -side, up, back);
               if (k == 0) {
                  double low = up - 0.25 - (1.0 - u) * 0.35;
                  behind(mc, p, pos, fx, side, low, back);
                  behind(mc, p, pos, fx, -side, low, back);
               }
            }
            break;
         }
         case "helix":
            for (int i = 0; i < 2; i++) {
               double a = t * 2.2 + i * Math.PI;
               double yy = (Math.sin(t * 0.6) * 0.5 + 0.5) * h;
               spawn(mc, fx, pos.x + Math.cos(a) * 0.6, pos.y + yy, pos.z + Math.sin(a) * 0.6);
            }
            break;
         case "crown":
            if (tick % 3L != 0L) {
               return;
            }

            for (int i = 0; i < 8; i++) {
               double a = t * 0.4 + i * Math.PI / 4.0;
               double spike = i % 2 == 0 ? 0.12 : 0.0;
               spawn(mc, fx, pos.x + Math.cos(a) * 0.3, pos.y + h + 0.15 + spike, pos.z + Math.sin(a) * 0.3);
            }
            break;
         case "orbit":
            // Three tilted rings like an atom model.
            for (int i = 0; i < 3; i++) {
               double a = t * 1.6 + i * 2.0;
               double tilt = i * Math.PI / 3.0;
               double x = Math.cos(a) * 0.75;
               double ry = Math.sin(a) * 0.75;
               spawn(mc, fx, pos.x + x * Math.cos(tilt), pos.y + h * 0.55 + ry * 0.6, pos.z + x * Math.sin(tilt) + ry * 0.4 * Math.cos(tilt));
            }
            break;
         case "rain": {
            RandomSource rnd = p.getRandom();
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(rnd.nextDouble()) * 0.5;
            spawn(mc, fx, pos.x + Math.cos(a) * d, pos.y + h + 0.7, pos.z + Math.sin(a) * d, 0.0, -0.12, 0.0);
            if (tick % 2L == 0L) {
               spawn(mc, ParticleTypes.CLOUD, pos.x + (rnd.nextDouble() - 0.5) * 0.9, pos.y + h + 0.8, pos.z + (rnd.nextDouble() - 0.5) * 0.9);
            }
            break;
         }
         case "tornado":
            for (int i = 0; i < 3; i++) {
               double yy = (tick * 0.04 + i / 3.0) % 1.0;
               double a = t * 3.0 + yy * 12.0 + i;
               double rad = 0.15 + yy * 0.75;
               spawn(mc, fx, pos.x + Math.cos(a) * rad, pos.y + yy * (h + 0.4), pos.z + Math.sin(a) * rad);
            }
            break;
         case "heart":
            // Outline of a heart flat behind the back, traced by eight points spread round it.
            for (int k = 0; k < 8; k++) {
               double s = (tick * 0.02 + k / 8.0) % 1.0 * Math.PI * 2.0;
               double hx = 16.0 * Math.pow(Math.sin(s), 3.0);
               double hy = 13.0 * Math.cos(s) - 5.0 * Math.cos(2.0 * s) - 2.0 * Math.cos(3.0 * s) - Math.cos(4.0 * s);
               behind(mc, p, pos, fx, hx * 0.04, h * 0.62 + hy * 0.04, 0.5);
            }
            break;
         default:
            if (tick % 2L != 0L) {
               return;
            }

            for (int i = 0; i < 2; i++) {
               double a = t + i * Math.PI;
               spawn(mc, fx, pos.x + Math.cos(a) * 0.7, pos.y + h * 0.45, pos.z + Math.sin(a) * 0.7);
            }
      }
   }

   /** Trails run at stomach height (footsteps stay on the ground). */
   static final double TRAIL_Y = 0.85;

   private static void trail(Minecraft mc, AbstractClientPlayer p, Vec3 last, Vec3 pos, ParticleOptions fx, String shape) {
      switch (shape) {
         case "sparkle": {
            RandomSource r = p.getRandom();
            for (int i = 0; i < 2; i++) {
               Vec3 at = last.lerp(pos, r.nextDouble());
               spawn(mc, fx, at.x + (r.nextDouble() - 0.5) * 0.6, at.y + TRAIL_Y - 0.2 + r.nextDouble() * 0.4, at.z + (r.nextDouble() - 0.5) * 0.6, 0.0, 0.02, 0.0);
            }
            break;
         }
         case "footsteps": {
            if (tick % 5L != 0L || !p.onGround()) {
               return;
            }

            // Alternate feet: a little to the left of the walking line, then a little to the right.
            double yaw = Math.toRadians(p.yBodyRot);
            double side = tick / 5L % 2L == 0L ? 0.18 : -0.18;
            spawn(mc, fx, pos.x + Math.cos(yaw) * side, pos.y + 0.02, pos.z + Math.sin(yaw) * side);
            break;
         }
         case "double": {
            double yaw = Math.toRadians(p.yBodyRot);
            double sx = Math.cos(yaw) * 0.35;
            double sz = Math.sin(yaw) * 0.35;
            for (int i = 0; i < 2; i++) {
               Vec3 at = last.lerp(pos, i / 2.0);
               spawn(mc, fx, at.x + sx, at.y + TRAIL_Y, at.z + sz, 0.0, 0.01, 0.0);
               spawn(mc, fx, at.x - sx, at.y + TRAIL_Y, at.z - sz, 0.0, 0.01, 0.0);
            }
            break;
         }
         default:
            for (int i = 0; i < 2; i++) {
               Vec3 at = last.lerp(pos, i / 2.0);
               spawn(mc, fx, at.x, at.y + TRAIL_Y, at.z, 0.0, 0.01, 0.0);
            }
      }
   }

   /** A spot behind the player's back: side is metres to the right, up is metres above the feet, back is metres behind. */
   private static void behind(Minecraft mc, AbstractClientPlayer p, Vec3 pos, ParticleOptions fx, double side, double up, double back) {
      double yaw = Math.toRadians(p.yBodyRot);
      double fwdX = -Math.sin(yaw);
      double fwdZ = Math.cos(yaw);
      spawn(mc, fx, pos.x - fwdX * back - fwdZ * side, pos.y + up, pos.z - fwdZ * back + fwdX * side);
   }

   /** A particle that shows even when Sodium Extra or the particle setting would hide it (emotes use this). */
   public static void particle(ParticleOptions fx, double x, double y, double z, double vx, double vy, double vz) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         spawn(mc, fx, x, y, z, vx, vy, vz);
      }
   }

   private static void spawn(Minecraft mc, ParticleOptions fx, double x, double y, double z) {
      spawn(mc, fx, x, y, z, 0.0, 0.0, 0.0);
   }

   /**
    * Cosmetic particles are made straight from their provider and handed to the particle engine, so
    * they show even when the particle setting is Decreased/Minimal or a mod like Sodium Extra has
    * that particle type switched off (all other particles stay off).
    */
   private static void spawn(Minecraft mc, ParticleOptions fx, double x, double y, double z, double vx, double vy, double vz) {
      if (mc.player != null && mc.player.distanceToSqr(x, y, z) > 4096.0) {
         return;
      }

      try {
         net.minecraft.client.particle.Particle p = ((com.astra.mixin.ParticleEngineAccessor)mc.particleEngine).astra$makeParticle(fx, x, y, z, vx, vy, vz);
         if (p != null) {
            mc.particleEngine.add(p);
         }
      } catch (RuntimeException e) {
         mc.level.addParticle(fx, true, true, x, y, z, vx, vy, vz);
      }
   }

   public record Cosmetic(int id, String kind, String name, JsonObject data, long updated) {
   }
   /** Your studio back slot holds a cape or a back item (not wings): then no other cape is drawn on you. */
   public static boolean studioBackCovers() {
      try {
         String id = com.astra.studio.cosmetic.Cosmetics.selectedId(com.astra.studio.cosmetic.Cosmetics.Slot.BACK);
         if (id == null || id.isEmpty()) {
            return false;
         }

         com.astra.studio.cosmetic.Cosmetics.Def d = com.astra.studio.cosmetic.Cosmetics.byId(id);
         return d != null && !d.wings() && !com.astra.studio.cosmetic.Cosmetics.hidden(com.astra.studio.cosmetic.Cosmetics.Slot.BACK);
      } catch (RuntimeException e) {
         return false;
      }
   }
}
