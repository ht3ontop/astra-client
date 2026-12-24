package com.astra;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;

/**
 * Item Scale: dropped items in the world bigger or smaller - one size for all, and an own size for any
 * item from the list of every item (the Item Scale mod's idea, rebuilt; its code is not used).
 */
public final class ItemScale {
   /** item id -> size (1 = normal). */
   public static final Map<String, Float> SIZES = new ConcurrentHashMap<>();
   private static final Map<Object, Float> STATE_SCALE = java.util.Collections.synchronizedMap(new WeakHashMap<>());

   private ItemScale() {
   }

   public static boolean on() {
      return Effects.itemScale && !MiniMods.installed("item_drops_scale");
   }

   public static String id(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).toString();
   }

   public static float of(Item item) {
      Float s = SIZES.get(id(item));
      return s == null ? Effects.itemScaleGlobal : s;
   }

   public static void set(Item item, float size) {
      if (Math.abs(size - 1.0F) < 0.001F) {
         SIZES.remove(id(item));
      } else {
         SIZES.put(id(item), size);
      }
   }

   /** While the dropped item's render state is filled: its size (with the distance factor). */
   public static void remember(Object state, ItemEntity entity) {
      if (!on()) {
         STATE_SCALE.remove(state);
         return;
      }

      float s = of(entity.getItem().getItem());
      if (Effects.itemScaleDistance > 0.0F) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.gameRenderer != null && mc.gameRenderer.getMainCamera() != null) {
            double d = Math.sqrt(entity.distanceToSqr(mc.gameRenderer.getMainCamera().position()));
            s *= 1.0F + Effects.itemScaleDistance * (float)d / 16.0F;
         }
      }

      if (Math.abs(s - 1.0F) < 0.001F) {
         STATE_SCALE.remove(state);
      } else {
         STATE_SCALE.put(state, s);
      }
   }

   public static float scaleOf(Object state) {
      Float s = STATE_SCALE.get(state);
      return s == null ? 1.0F : s;
   }

   static void load(JsonObject o) {
      SIZES.clear();
      if (o.has("item_scales") && o.get("item_scales").isJsonObject()) {
         for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("item_scales").entrySet()) {
            SIZES.put(e.getKey(), Math.max(0.1F, Math.min(5.0F, e.getValue().getAsFloat())));
         }
      }
   }

   static void save(JsonObject o) {
      JsonObject m = new JsonObject();
      SIZES.forEach(m::addProperty);
      o.add("item_scales", m);
   }
}
