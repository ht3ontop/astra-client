package com.astra.studio.importer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Stream;
import com.astra.studio.StyleCatalog;

final class AppleSplit {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final String MC = "assets/minecraft/";
   static final String GOLD = "assets/minecraft/textures/item/golden_apple.png";
   static final String ENCH = "assets/minecraft/textures/item/enchanted_golden_apple.png";
   static final String G_TEX = "assets/minecraft/textures/item/astra_gapple.png";
   static final String E_TEX = "assets/minecraft/textures/item/astra_egapple.png";
   static final String E_TEX2 = "assets/minecraft/textures/item/astra_egapple_2.png";
   private static final String G_MODEL = "assets/minecraft/models/item/golden_apple.json";
   private static final String G_ITEM = "assets/minecraft/items/golden_apple.json";
   private static final String E_MODEL = "assets/minecraft/models/item/enchanted_golden_apple.json";
   private static final String E_ITEM = "assets/minecraft/items/enchanted_golden_apple.json";

   private AppleSplit() {
   }

   static boolean isApple(StyleCatalog.Category c) {
      return c == StyleCatalog.Category.GAPPLE || c == StyleCatalog.Category.EGAPPLE;
   }

   static void trimFound(StyleCatalog.Category c, Map<String, String> files, Function<String, String> readJson) {
      if (isApple(c)) {
         Set<String> refs = new HashSet<>();

         for (String p : files.keySet()) {
            if (p.endsWith(".json")) {
               JsonElement json = parse(readJson.apply(p));
               if (json != null) {
                  collectTextures(json, p.contains("/items/"), refs);
               }
            }
         }

         boolean enchanted = c == StyleCatalog.Category.EGAPPLE;
         boolean vanilla = !files.containsKey(
               enchanted ? "assets/minecraft/models/item/enchanted_golden_apple.json" : "assets/minecraft/models/item/golden_apple.json"
            )
            && (
               !files.containsKey(enchanted ? "assets/minecraft/items/enchanted_golden_apple.json" : "assets/minecraft/items/golden_apple.json")
                  || usesVanillaModel(
                     readJson.apply(enchanted ? "assets/minecraft/items/enchanted_golden_apple.json" : "assets/minecraft/items/golden_apple.json"), enchanted
                  )
            );
         boolean goldUsed = refs.contains("minecraft:item/golden_apple") || vanilla;
         boolean enchUsed = enchanted
            && (refs.contains("minecraft:item/enchanted_golden_apple") || vanilla && !files.containsKey("assets/minecraft/textures/item/golden_apple.png"));
         if (!goldUsed) {
            files.remove("assets/minecraft/textures/item/golden_apple.png");
            files.remove("assets/minecraft/textures/item/golden_apple.png.mcmeta");
         }

         if (!enchUsed) {
            files.remove("assets/minecraft/textures/item/enchanted_golden_apple.png");
            files.remove("assets/minecraft/textures/item/enchanted_golden_apple.png.mcmeta");
         }
      }
   }

   static String target(StyleCatalog.Category c, String path, Set<String> all) {
      String meta = path.endsWith(".png.mcmeta") ? ".mcmeta" : "";
      String png = path.substring(0, path.length() - meta.length());
      String to = null;
      if (c == StyleCatalog.Category.GAPPLE && png.equals("assets/minecraft/textures/item/golden_apple.png")) {
         to = "assets/minecraft/textures/item/astra_gapple.png";
      } else if (c == StyleCatalog.Category.EGAPPLE) {
         if (png.equals("assets/minecraft/textures/item/enchanted_golden_apple.png")) {
            to = "assets/minecraft/textures/item/astra_egapple.png";
         } else if (png.equals("assets/minecraft/textures/item/golden_apple.png")) {
            to = all.contains("assets/minecraft/textures/item/enchanted_golden_apple.png")
               ? "assets/minecraft/textures/item/astra_egapple_2.png"
               : "assets/minecraft/textures/item/astra_egapple.png";
         }
      }

      return to == null ? path : to + meta;
   }

   static void finish(Path root, StyleCatalog.Category c) throws IOException {
      if (isApple(c)) {
         boolean enchanted = c == StyleCatalog.Category.EGAPPLE;
         Set<String> all = files(root);
         Map<String, String> moves = new LinkedHashMap<>();
         Map<String, String> texMap = new HashMap<>();

         for (String p : all) {
            String t = target(c, p, all);
            if (!t.equals(p)) {
               moves.put(p, t);
               if (p.endsWith(".png")) {
                  texMap.put(ref(p, "textures/", ".png"), ref(t, "textures/", ".png"));
               }
            }
         }

         Map<String, String> modelMap = new HashMap<>();
         if (enchanted) {
            for (String px : all) {
               if (px.endsWith(".json") && !px.equals("assets/minecraft/models/item/enchanted_golden_apple.json") && px.matches("assets/[^/]+/models/.+")) {
                  String r = ref(px, "models/", ".json");
                  int colon = r.indexOf(58);
                  String ns = r.substring(0, colon);
                  String renamed = "item/astra_eg_" + r.substring(colon + 1).replace('/', '_');
                  modelMap.put(r, ns + ":" + renamed);
                  moves.put(px, "assets/" + ns + "/models/" + renamed + ".json");
               }
            }
         }

         for (Entry<String, String> e : moves.entrySet()) {
            Path to = root.resolve(e.getValue()).normalize();
            if (to.startsWith(root)) {
               Files.createDirectories(to.getParent());
               Files.move(root.resolve(e.getKey()), to, StandardCopyOption.REPLACE_EXISTING);
            }
         }

         for (String pxx : files(root)) {
            if (pxx.endsWith(".json") && (pxx.contains("/models/") || pxx.contains("/items/"))) {
               Path f = root.resolve(pxx);
               JsonElement json = parse(Files.readString(f, StandardCharsets.UTF_8));
               if (json != null && rewrite(json, pxx.contains("/items/"), texMap, modelMap)) {
                  Files.writeString(f, GSON.toJson(json), StandardCharsets.UTF_8);
               }
            }
         }

         String model = enchanted ? "assets/minecraft/models/item/enchanted_golden_apple.json" : "assets/minecraft/models/item/golden_apple.json";
         String tex = enchanted ? "assets/minecraft/textures/item/astra_egapple.png" : "assets/minecraft/textures/item/astra_gapple.png";
         Path item = root.resolve(enchanted ? "assets/minecraft/items/enchanted_golden_apple.json" : "assets/minecraft/items/golden_apple.json");
         if (!Files.exists(root.resolve(model))
            && Files.exists(root.resolve(tex))
            && (!Files.exists(item) || usesVanillaModel(Files.readString(item, StandardCharsets.UTF_8), enchanted))) {
            JsonObject m = new JsonObject();
            m.addProperty("parent", "minecraft:item/generated");
            JsonObject t = new JsonObject();
            t.addProperty("layer0", ref(tex, "textures/", ".png"));
            m.add("textures", t);
            Files.createDirectories(root.resolve(model).getParent());
            Files.writeString(root.resolve(model), GSON.toJson(m), StandardCharsets.UTF_8);
         }
      }
   }

   private static Set<String> files(Path root) throws IOException {
      Set<String> out = new TreeSet<>();

      try (Stream<Path> s = Files.walk(root)) {
         s.filter(x$0 -> Files.isRegularFile(x$0)).forEach(p -> out.add(root.relativize(p).toString().replace('\\', '/')));
      }

      return out;
   }

   private static String ref(String path, String kind, String ext) {
      String rest = path.substring("assets/".length());
      int slash = rest.indexOf(47);
      return rest.substring(0, slash) + ":" + rest.substring(slash + 1 + kind.length(), rest.length() - ext.length());
   }

   private static String norm(String ref) {
      return ref.indexOf(58) < 0 ? "minecraft:" + ref : ref;
   }

   private static JsonElement parse(String json) {
      if (json == null) {
         return null;
      } else {
         try {
            return JsonParser.parseString(json.replace("\ufeff", ""));
         } catch (RuntimeException var2) {
            return null;
         }
      }
   }

   private static boolean isString(JsonElement e) {
      return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString();
   }

   private static void collectTextures(JsonElement e, boolean item, Set<String> out) {
      if (e instanceof JsonObject o) {
         for (Entry<String, JsonElement> en : o.entrySet()) {
            if (en.getKey().equals("textures") && en.getValue().isJsonObject() && !item) {
               for (Entry<String, JsonElement> t : en.getValue().getAsJsonObject().entrySet()) {
                  JsonElement v = t.getValue();
                  if (isString(v) && !v.getAsString().startsWith("#")) {
                     out.add(norm(v.getAsString()));
                  }
               }
            } else {
               collectTextures(en.getValue(), item, out);
            }
         }
      } else if (e instanceof JsonArray) {
         for (JsonElement x : (JsonArray)e) {
            collectTextures(x, item, out);
         }
      }
   }

   private static boolean usesVanillaModel(String itemJson, boolean enchanted) {
      JsonElement json = parse(itemJson);
      if (json == null) {
         return true;
      } else {
         List<String> models = new ArrayList<>();
         collectModels(json, models);
         return models.contains(enchanted ? "minecraft:item/enchanted_golden_apple" : "minecraft:item/golden_apple");
      }
   }

   private static void collectModels(JsonElement e, List<String> out) {
      if (e instanceof JsonObject o) {
         for (Entry<String, JsonElement> en : o.entrySet()) {
            if ((en.getKey().equals("model") || en.getKey().equals("base")) && isString(en.getValue())) {
               out.add(norm(en.getValue().getAsString()));
            } else {
               collectModels(en.getValue(), out);
            }
         }
      } else if (e instanceof JsonArray) {
         for (JsonElement x : (JsonArray)e) {
            collectModels(x, out);
         }
      }
   }

   private static boolean rewrite(JsonElement e, boolean item, Map<String, String> tex, Map<String, String> models) {
      boolean changed = false;
      if (e instanceof JsonObject o) {
         for (String k : new ArrayList<String>(o.keySet())) {
            JsonElement v = o.get(k);
            if (isString(v) && (k.equals("model") || k.equals("base") || k.equals("parent") && !item)) {
               String n = models.get(norm(v.getAsString()));
               if (n != null) {
                  o.addProperty(k, n);
                  changed = true;
               }
            } else if (k.equals("textures") && v.isJsonObject() && !item) {
               JsonObject t = v.getAsJsonObject();

               for (String tk : new ArrayList<String>(t.keySet())) {
                  JsonElement tv = t.get(tk);
                  if (isString(tv) && !tv.getAsString().startsWith("#")) {
                     String n = tex.get(norm(tv.getAsString()));
                     if (n != null) {
                        t.addProperty(tk, n);
                        changed = true;
                     }
                  }
               }
            } else {
               changed |= rewrite(v, item, tex, models);
            }
         }
      } else if (e instanceof JsonArray) {
         for (JsonElement x : (JsonArray)e) {
            changed |= rewrite(x, item, tex, models);
         }
      }

      return changed;
   }
}
