package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;

/**
 * Item models whose change is only where and how big the item is held ("display": small totem,
 * smaller gapples and pearls, small or side shield) go live without a reload: the new positions are
 * put on the item while it's drawn (ItemModelResolverMixin). A real reload bakes them in and clears this.
 */
public final class LiveModels {
   /** Model name under models/item ("shield_blocking") → its positions for every display context. */
   private static final Map<String, Map<ItemDisplayContext, ItemTransform>> OVERRIDES = new HashMap<>();

   private LiveModels() {
   }

   /** The positions to use for this model in this context, or null for the baked ones. */
   /** Nothing changed live: item renders skip the lookup. */
   public static boolean none() {
      return OVERRIDES.isEmpty();
   }

   public static ItemTransform get(String model, ItemDisplayContext ctx) {
      if (OVERRIDES.isEmpty()) {
         return null;
      }

      Map<ItemDisplayContext, ItemTransform> m = OVERRIDES.get(model);
      return m == null ? null : m.get(ctx);
   }

   /** A real reload baked every model again. */
   public static void clear() {
      OVERRIDES.clear();
   }

   /**
    * Checks the changed item models: when each one only moved or resized (its "display"), returns
    * their new positions; null when anything else changed (then they need loading).
    *
    * @param old  the model file as the game loaded it (null = it wasn't in Astra's pack)
    */
   public static Map<String, Map<ItemDisplayContext, ItemTransform>> prepare(Path assets, Map<String, byte[]> old, List<String> changed) {
      Map<String, Map<ItemDisplayContext, ItemTransform>> out = new HashMap<>();
      for (String rel : changed) {
         String name = rel.substring("minecraft/models/item/".length(), rel.length() - ".json".length());
         try {
            JsonObject before = old.containsKey(rel) ? parse(old.get(rel)) : underneath(name);
            Path now = assets.resolve(rel);
            JsonObject after = Files.isRegularFile(now) ? parse(Files.readAllBytes(now)) : underneath(name);
            if (before == null || after == null || !withoutDisplay(before).equals(withoutDisplay(after))) {
               return null;
            }

            out.put(name, transforms(after));
         } catch (Exception e) {
            AstraClient.LOGGER.info("Item model {} can't change live: {}", name, e.toString());
            return null;
         }
      }

      return out;
   }

   public static void apply(Map<String, Map<ItemDisplayContext, ItemTransform>> ready) {
      OVERRIDES.putAll(ready);
   }

   private static JsonObject parse(byte[] data) {
      return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
   }

   private static JsonObject withoutDisplay(JsonObject o) {
      JsonObject c = o.deepCopy();
      c.remove("display");
      return c;
   }

   /** The model from the packs below Astra's (or vanilla). */
   private static JsonObject underneath(String name) throws Exception {
      List<Resource> stack = Minecraft.getInstance().getResourceManager().getResourceStack(Identifier.withDefaultNamespace("models/item/" + name + ".json"));
      for (int i = stack.size() - 1; i >= 0; i--) {
         Resource r = stack.get(i);
         if (!r.sourcePackId().equals("file/" + PackBuilder.FOLDER)) {
            try (InputStream in = r.open()) {
               return parse(in.readAllBytes());
            }
         }
      }

      return null;
   }

   /** Every context's position, with the parents' "display" filled in like the game does. */
   private static Map<ItemDisplayContext, ItemTransform> transforms(JsonObject model) throws Exception {
      JsonObject display = new JsonObject();
      JsonObject m = model;
      for (int depth = 0; m != null && depth < 8; depth++) {
         if (m.has("display") && m.get("display").isJsonObject()) {
            for (var en : m.getAsJsonObject("display").entrySet()) {
               if (!display.has(en.getKey())) {
                  display.add(en.getKey(), en.getValue());
               }
            }
         }

         m = parent(m);
      }

      Map<ItemDisplayContext, ItemTransform> out = new EnumMap<>(ItemDisplayContext.class);
      for (ItemDisplayContext ctx : ItemDisplayContext.values()) {
         String key = ctx.getSerializedName();
         JsonElement e = display.get(key);
         // Left hands without their own position use the right hand's, like the game.
         if (e == null && key.endsWith("_lefthand")) {
            e = display.get(key.replace("_lefthand", "_righthand"));
         }

         out.put(ctx, e != null && e.isJsonObject() ? transform(e.getAsJsonObject()) : ItemTransform.NO_TRANSFORM);
      }

      return out;
   }

   private static JsonObject parent(JsonObject model) throws Exception {
      if (!model.has("parent")) {
         return null;
      }

      String p = model.get("parent").getAsString();
      if (p.startsWith("builtin/") || p.startsWith("minecraft:builtin/")) {
         return null;
      }

      Identifier id = Identifier.parse(p);
      var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(id.getNamespace(), "models/" + id.getPath() + ".json"));
      if (res.isEmpty()) {
         return null;
      }

      try (InputStream in = res.get().open()) {
         return parse(in.readAllBytes());
      }
   }

   /** Like the game reads "display" entries: translation in 1/16 blocks (±5), scale ±4. */
   private static ItemTransform transform(JsonObject o) {
      Vector3f rot = vec(o, "rotation", 0.0F);
      Vector3f tr = vec(o, "translation", 0.0F).mul(0.0625F);
      tr.set(clamp(tr.x, 5.0F), clamp(tr.y, 5.0F), clamp(tr.z, 5.0F));
      Vector3f sc = vec(o, "scale", 1.0F);
      sc.set(clamp(sc.x, 4.0F), clamp(sc.y, 4.0F), clamp(sc.z, 4.0F));
      return new ItemTransform(rot, tr, sc);
   }

   private static float clamp(float v, float max) {
      return Math.max(-max, Math.min(max, v));
   }

   private static Vector3f vec(JsonObject o, String key, float def) {
      if (!o.has(key) || !o.get(key).isJsonArray()) {
         return new Vector3f(def, def, def);
      }

      JsonArray a = o.getAsJsonArray(key);
      return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
   }
}
