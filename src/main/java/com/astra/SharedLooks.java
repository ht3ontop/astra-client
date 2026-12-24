package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class SharedLooks {
   public static final char SEPARATOR = '~';
   private static final long MAX_BYTES = 8000000L;
   private static final Map<Integer, String> UPLOADED = new ConcurrentHashMap<>();
   private static final String EXTRAS = "ape_extras";
   private static final String X = "assets/minecraft/textures/ape/";
   private static final String META = "assets/minecraft/models/ape/meta.json";

   private SharedLooks() {
   }

   public static boolean needsFiles(String variantId) {
      return variantId != null && (variantId.startsWith("pack:") || variantId.startsWith("drawn:"));
   }

   public static boolean anyNeedFiles(Map<Category, String> selections) {
      return selections.values().stream().anyMatch(SharedLooks::needsFiles)
         || !Animations.all().isEmpty()
         || !ItemTextures.drawn().isEmpty()
         || !BlockDrawings.allPicked().isEmpty();
   }

   private static JsonObject extras(Map<Category, String> selections) throws IOException {
      JsonObject files = new JsonObject();
      JsonObject meta = new JsonObject();
      JsonObject frames = new JsonObject();
      JsonObject names = new JsonObject();

      for (Entry<Category, String> e : selections.entrySet()) {
         if (e.getValue() != null && e.getValue().startsWith("drawn:")) {
            Category c = e.getKey();
            String name = e.getValue().substring("drawn:".length());
            if (Files.isRegularFile(Drawings.dir(c).resolve(name + ".png"))) {
               for (Path f : drawingFiles(Drawings.dir(c), name)) {
                  String rest = f.getFileName().toString().substring(name.length());
                  files.addProperty("assets/minecraft/textures/ape/drawings/" + c.id + "/d" + rest, b64(f));
               }

               names.addProperty(c.id, name);
               int t = Drawings.frameTime(c, name);
               if (t > 0) {
                  frames.addProperty("drawings/" + c.id, t);
               }
            }
         }
      }

      for (String id : ItemTextures.drawn()) {
         for (Path f : drawingFiles(ItemTextures.file(id).getParent(), id)) {
            files.addProperty("assets/minecraft/textures/ape/items/" + f.getFileName().toString(), b64(f));
         }

         int t = ItemTextures.frameTime(id);
         if (t > 0) {
            frames.addProperty("items/" + id, t);
         }
      }

      for (Entry<String, String> b : BlockDrawings.allPicked().entrySet()) {
         for (Path f : drawingFiles(BlockDrawings.dir(b.getKey()), b.getValue())) {
            String rest = f.getFileName().toString().substring(b.getValue().length());
            files.addProperty("assets/minecraft/textures/ape/blocks/" + b.getKey() + "/d" + rest, b64(f));
         }

         int t = BlockDrawings.frameTime(b.getKey(), b.getValue());
         if (t > 0) {
            frames.addProperty("blocks/" + b.getKey(), t);
         }
      }

      if (!Animations.all().isEmpty()) {
         meta.add("animations", Animations.toJson());
      }

      meta.add("frames", frames);
      meta.add("names", names);
      if (files.isEmpty() && Animations.all().isEmpty()) {
         return null;
      }

      files.addProperty("assets/minecraft/models/ape/meta.json", Base64.getEncoder().encodeToString(meta.toString().getBytes(StandardCharsets.UTF_8)));
      return files;
   }

   private static List<Path> drawingFiles(Path dir, String name) throws IOException {
      List<Path> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      }

      try (Stream<Path> s = Files.list(dir)) {
         for (Path f : s.toList()) {
            String n = f.getFileName().toString();
            if (n.endsWith(".png") && (n.equals(name + ".png") || n.startsWith(name + "."))) {
               out.add(f);
            }
         }
      }

      return out;
   }

   private static String b64(Path f) throws IOException {
      return Base64.getEncoder().encodeToString(Files.readAllBytes(f));
   }

   private static Map<Category, String> importExtras(JsonObject files) throws IOException {
      Map<Category, String> picks = new EnumMap<>(Category.class);
      JsonObject meta = files.has("assets/minecraft/models/ape/meta.json")
         ? JsonParser.parseString(
               new String(Base64.getDecoder().decode(files.get("assets/minecraft/models/ape/meta.json").getAsString()), StandardCharsets.UTF_8)
            )
            .getAsJsonObject()
         : new JsonObject();
      JsonObject frames = meta.has("frames") ? meta.getAsJsonObject("frames") : new JsonObject();
      JsonObject names = meta.has("names") ? meta.getAsJsonObject("names") : new JsonObject();
      Map<Category, String> savedAs = new EnumMap<>(Category.class);
      Set<String> blocks = new LinkedHashSet<>();

      for (Entry<String, JsonElement> f : files.entrySet()) {
         String p = f.getKey();
         if (p.startsWith("assets/minecraft/textures/ape/") && !p.contains("..") && p.endsWith(".png")) {
            byte[] data = Base64.getDecoder().decode(f.getValue().getAsString());
            String[] part = p.substring("assets/minecraft/textures/ape/".length()).split("/");
            if (part.length == 3 && part[0].equals("drawings") && part[2].startsWith("d.")) {
               Category c = Category.byId(part[1]);
               if (c != null) {
                  String name = savedAs.computeIfAbsent(c, k -> freeName(k, names.has(k.id) ? names.get(k.id).getAsString() : "Shared"));
                  Path dest = Drawings.dir(c).resolve(name + part[2].substring(1));
                  Files.createDirectories(dest.getParent());
                  com.astra.AtomicIo.write(dest, data);
               }
            } else if (part.length == 2 && part[0].equals("items") && part[1].matches("[a-z0-9_]+(\\.[a-z_]+)?\\.png")) {
               Path dest = ItemTextures.file("x").resolveSibling(part[1]);
               Files.createDirectories(dest.getParent());
               com.astra.AtomicIo.write(dest, data);
            } else if (part.length == 3 && part[0].equals("blocks") && part[1].matches("[a-z0-9_]+") && part[2].startsWith("d.")) {
               Path dest = BlockDrawings.dir(part[1]).resolve("Shared" + part[2].substring(1));
               Files.createDirectories(dest.getParent());
               com.astra.AtomicIo.write(dest, data);
               blocks.add(part[1]);
            }
         }
      }

      for (Entry<Category, String> e : savedAs.entrySet()) {
         JsonElement t = frames.get("drawings/" + e.getKey().id);
         Drawings.saveFrameTime(e.getKey(), e.getValue(), t == null ? 0 : t.getAsInt());
         picks.put(e.getKey(), "drawn:" + e.getValue());
      }

      for (String b : blocks) {
         JsonElement t = frames.get("blocks/" + b);
         Drawings.writeFrameTime(BlockDrawings.dir(b).resolve("Shared.anim"), t == null ? 0 : t.getAsInt());
         BlockDrawings.pick(b, "Shared");
      }

      for (Entry<String, JsonElement> t : frames.entrySet()) {
         if (t.getKey().startsWith("items/") && t.getKey().substring(6).matches("[a-z0-9_.]{1,64}") && !t.getKey().contains("..")) {
            ItemTextures.saveFrameTime(t.getKey().substring(6), t.getValue().getAsInt());
         }
      }

      Map<String, Animations.Anim> anims = new LinkedHashMap<>();
      if (meta.has("animations")) {
         for (Entry<String, JsonElement> a : meta.getAsJsonObject("animations").entrySet()) {
            try {
               JsonObject o = a.getValue().getAsJsonObject();
               anims.put(
                  a.getKey(),
                  new Animations.Anim(
                     Animations.Effect.valueOf(o.get("effect").getAsString()),
                     o.get("color").getAsInt(),
                     o.has("recolour") && o.get("recolour").getAsBoolean(),
                     o.has("speed") ? o.get("speed").getAsInt() : 1
                  )
               );
            } catch (Exception var15) {
            }
         }
      }

      Animations.replaceAll(anims);
      ItemTextures.invalidate();
      return picks;
   }

   private static String freeName(Category c, String wanted) {
      String base = Drawings.cleanName(wanted);
      if (base.isEmpty()) {
         base = "Shared";
      }

      List<String> taken = Drawings.list(c);
      if (!taken.contains(base)) {
         return base;
      }

      int i = 2;

      while (true) {
         String n = Drawings.cleanName(base.length() > 20 ? base.substring(0, 20) : base) + " " + i;
         if (!taken.contains(n)) {
            return n;
         }

         i++;
      }
   }

   public static CompletableFuture<String> upload(Map<Category, String> selections, Map<Category, List<Variant>> variants) {
      return CompletableFuture.supplyAsync(
         () -> {
            try {
               Map<String, List<Category>> bySource = new LinkedHashMap<>();

               for (Entry<Category, String> e : selections.entrySet()) {
                  if (needsFiles(e.getValue()) && VariantRegistry.find(variants.get(e.getKey()), e.getValue()) != null) {
                     bySource.computeIfAbsent(e.getKey() + "|" + e.getValue(), k -> new ArrayList<>()).add(e.getKey());
                  }
               }

               Map<String, List<Category>> groups = new LinkedHashMap<>();

               for (Entry<String, List<Category>> e : bySource.entrySet()) {
                  String id = e.getKey().substring(e.getKey().indexOf(124) + 1);
                  groups.computeIfAbsent(id.startsWith("pack:") ? id : e.getKey(), k -> new ArrayList<>()).addAll(e.getValue());
               }

               JsonObject extras = extras(selections);
               if (groups.isEmpty() && extras == null) {
                  return null;
               }

               JsonArray out = new JsonArray();
               long total = 0L;
               if (extras != null) {
                  JsonObject g = new JsonObject();
                  JsonArray cats = new JsonArray();
                  cats.add("ape_extras");
                  g.add("categories", cats);
                  g.add("files", extras);

                  for (Entry<String, JsonElement> f : extras.entrySet()) {
                     total += f.getValue().getAsString().length() * 3L / 4L;
                  }

                  out.add(g);
               }

               for (List<Category> cats : groups.values()) {
                  JsonObject group = new JsonObject();
                  JsonArray catIds = new JsonArray();
                  JsonObject files = new JsonObject();

                  for (Category c : cats) {
                     catIds.add(c.id);
                     Variant v = VariantRegistry.find(variants.get(c), selections.get(c));

                     for (Category.Target t : c.targets) {
                        try (NativeImage img = v.loadImage(t)) {
                           if (img == null) {
                              continue;
                           }

                           byte[] png = png(img);
                           total += png.length;
                           files.addProperty("assets/minecraft/textures/" + t.path(), Base64.getEncoder().encodeToString(png));
                        }

                        byte[] meta = v.loadMeta(t);
                        if (meta != null) {
                           files.addProperty("assets/minecraft/textures/" + t.path() + ".mcmeta", Base64.getEncoder().encodeToString(meta));
                        }
                     }

                     for (String m : c.models) {
                        byte[] model = PackBuilder.withParticle(v.loadModel(m));
                        if (model != null) {
                           files.addProperty("assets/minecraft/" + m, Base64.getEncoder().encodeToString(model));
                        }
                     }
                  }

                  if (total > 8000000L) {
                     throw new IOException("that look is too big to share (over 8 MB of textures)");
                  }

                  group.add("categories", catIds);
                  group.add("files", files);
                  out.add(group);
               }

               JsonObject body = new JsonObject();
               body.add("groups", out);
               String json = body.toString();
               String known = UPLOADED.get(json.hashCode());
               if (known != null) {
                  return known;
               } else {
                  HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/looks")))
                     .timeout(Duration.ofSeconds(60L))
                     .header("content-type", "application/json")
                     .POST(BodyPublishers.ofString(json))
                     .build();
                  HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
                  JsonObject res = JsonParser.parseString(r.body()).getAsJsonObject();
                  if (r.statusCode() == 200 && res.has("id")) {
                     String id = res.get("id").getAsString();
                     UPLOADED.put(json.hashCode(), id);
                     return id;
                  } else {
                     throw new IOException(res.has("error") ? res.get("error").getAsString() : "the website said " + r.statusCode());
                  }
               }
            } catch (IOException e) {
               throw new CompletionException(e);
            } catch (Exception e) {
               throw new CompletionException(new IOException("couldn't reach the website (" + e.getClass().getSimpleName() + ")"));
            }
         }
      );
   }

   private static byte[] png(NativeImage img) throws IOException {
      Path tmp = Files.createTempFile("ape-look", ".png");

      try {
         img.writeToFile(tmp);
         return Files.readAllBytes(tmp);
      } finally {
         Files.deleteIfExists(tmp);
      }
   }

   public static CompletableFuture<Map<Category, String>> download(String id) {
      return CompletableFuture.supplyAsync(
         () -> {
            try {
               if (!id.matches("[a-z0-9]{6,16}")) {
                  throw new IOException("that code's look id is broken");
               }

               HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/looks/") + id))
                  .timeout(Duration.ofSeconds(60L))
                  .build();
               HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
               if (r.statusCode() == 404) {
                  throw new IOException("that shared look isn't on the website any more");
               }

               if (r.statusCode() != 200) {
                  throw new IOException("the website said " + r.statusCode());
               }

               JsonArray groups = JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("groups");
               Map<Category, String> picks = new EnumMap<>(Category.class);
               JsonObject extras = null;

               for (int i = 0; i < groups.size(); i++) {
                  JsonObject g = groups.get(i).getAsJsonObject();
                  JsonArray gc = g.getAsJsonArray("categories");
                  if (gc != null && gc.size() == 1 && "ape_extras".equals(gc.get(0).getAsString())) {
                     extras = g.getAsJsonObject("files");
                  } else {
                     String name = "Shared look " + id + (groups.size() > 1 ? " " + (i + 1) : "");
                     Path root = UserPacks.dir().resolve(name);
                     Files.createDirectories(root);
                     com.astra.AtomicIo.writeString(
                        root.resolve("pack.mcmeta"),
                        "{\"pack\":{\"pack_format\":75,\"description\":\"A look shared with an Astra code\"}}",
                        StandardCharsets.UTF_8
                     );

                     for (Entry<String, JsonElement> f : g.getAsJsonObject("files").entrySet()) {
                        String path = f.getKey();
                        if (path.matches("assets/minecraft/(textures|models)/[a-z0-9_./-]+\\.(png|json|mcmeta)") && !path.contains("..")) {
                           Path dest = root.resolve(path);
                           Files.createDirectories(dest.getParent());
                           com.astra.AtomicIo.write(dest, Base64.getDecoder().decode(f.getValue().getAsString()));
                        }
                     }

                     for (JsonElement c : g.getAsJsonArray("categories")) {
                        Category cat = Category.byId(c.getAsString());
                        if (cat != null) {
                           picks.put(cat, "pack:" + name);
                        }
                     }
                  }
               }

               if (extras != null) {
                  picks.putAll(importExtras(extras));
               }

               VariantRegistry.invalidate();
               return picks;
            } catch (IOException e) {
               throw new CompletionException(e);
            } catch (Exception e) {
               throw new CompletionException(new IOException("couldn't download the look (" + e.getClass().getSimpleName() + ")"));
            }
         }
      );
   }
}
