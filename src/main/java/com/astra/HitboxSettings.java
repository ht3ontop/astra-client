package com.astra;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/**
 * Hitboxes per entity type: shown or not, own colour (or the general one) and size in percent.
 * Saved with the module settings (so profiles keep them too).
 */
public final class HitboxSettings {
   /** color -1 = the general hitbox colour; size in percent of the real hitbox. */
   public record Entry(boolean shown, int color, int size) {
      public static final Entry DEFAULT = new Entry(true, -1, 100);
   }

   private static final Map<String, Entry> MAP = new HashMap<>();
   /** For the game test: how many hitboxes Minecraft drew so far. */
   public static volatile int drawn;

   private HitboxSettings() {
   }

   public static String key(EntityType<?> type) {
      return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
   }

   public static Entry get(EntityType<?> type) {
      if (MAP.isEmpty()) {
         return Entry.DEFAULT;
      }

      return MAP.getOrDefault(key(type), Entry.DEFAULT);
   }

   public static void set(EntityType<?> type, Entry e) {
      if (e.equals(Entry.DEFAULT)) {
         MAP.remove(key(type));
      } else {
         MAP.put(key(type), e);
      }
   }

   public static void clear() {
      MAP.clear();
   }

   public static int changed() {
      return MAP.size();
   }

   public static JsonObject toJson() {
      JsonObject o = new JsonObject();
      MAP.forEach((k, e) -> {
         JsonObject x = new JsonObject();
         x.addProperty("shown", e.shown());
         x.addProperty("color", e.color());
         x.addProperty("size", e.size());
         o.add(k, x);
      });
      return o;
   }

   public static void fromJson(JsonObject o) {
      MAP.clear();
      for (var en : o.entrySet()) {
         if (en.getValue().isJsonObject()) {
            JsonObject x = en.getValue().getAsJsonObject();
            Entry e = new Entry(
               !x.has("shown") || x.get("shown").getAsBoolean(),
               x.has("color") ? x.get("color").getAsInt() : -1,
               x.has("size") ? Math.max(10, Math.min(400, x.get("size").getAsInt())) : 100
            );
            if (!e.equals(Entry.DEFAULT)) {
               MAP.put(en.getKey(), e);
            }
         }
      }
   }
}
