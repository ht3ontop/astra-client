package com.astra;

import com.google.gson.JsonObject;
import java.util.Map;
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
   /** Item -> its id string, worked out once (ids never change; no new string per dropped item per frame). */
   private static final Map<Item, String> IDS = new ConcurrentHashMap<>();

   private ItemScale() {
   }

   public static boolean on() {
      return Effects.itemScale && !MiniMods.installed("item_drops_scale");
   }

   public static String id(Item item) {
      String id = IDS.get(item);
      if (id == null) {
         id = BuiltInRegistries.ITEM.getKey(item).toString();
         IDS.put(item, id);
      }

      return id;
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
      if (!(state instanceof ItemScaleState st)) {
         return;
      }

      if (!on()) {
         st.astra$setItemScale(1.0F);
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

      // the size lives in the render state itself (ItemScaleStateMixin), not in a map keyed by a new state every frame
      st.astra$setItemScale(Math.abs(s - 1.0F) < 0.001F ? 1.0F : s);
   }

   public static float scaleOf(Object state) {
      return state instanceof ItemScaleState st ? st.astra$itemScale() : 1.0F;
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
