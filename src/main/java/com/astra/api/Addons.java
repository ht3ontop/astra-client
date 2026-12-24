package com.astra.api;

import com.astra.AstraClient;
import com.astra.Effects;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;

/**
 * What add-ons (separate mods, see {@link AstraAddon}) can hook into: an entry in the Right Shift menu's
 * sidebar, entities that should glow, and their own settings saved with Astra's.
 */
public final class Addons {
   /** A sidebar entry in Astra's menu; clicking it runs open (usually the add-on's own screen). */
   public record MenuEntry(String label, Supplier<Item> icon, BooleanSupplier shown, Runnable open) {
   }

   private static final List<MenuEntry> MENU = new CopyOnWriteArrayList<>();
   private static final List<Predicate<Entity>> GLOW = new CopyOnWriteArrayList<>();
   private static final List<String> LOADED = new CopyOnWriteArrayList<>();

   private Addons() {
   }

   /** Starts every installed add-on (once, from Astra's client start). */
   public static void init() {
      for (var c : FabricLoader.getInstance().getEntrypointContainers("astra-addon", AstraAddon.class)) {
         String id = c.getProvider().getMetadata().getId();
         try {
            c.getEntrypoint().init();
            LOADED.add(id);
            AstraClient.LOGGER.info("Astra add-on loaded: {} {}", id, c.getProvider().getMetadata().getVersion().getFriendlyString());
         } catch (Throwable t) {
            AstraClient.LOGGER.error("Astra add-on {} failed to start", id, t);
         }
      }
   }

   /** Mod ids of the add-ons that started. */
   public static List<String> loaded() {
      return LOADED;
   }

   public static void addMenuEntry(MenuEntry e) {
      MENU.add(e);
   }

   /** The first sidebar entry that is shown right now, or null. */
   public static MenuEntry menuEntry() {
      for (MenuEntry e : MENU) {
         try {
            if (e.shown().getAsBoolean()) {
               return e;
            }
         } catch (Throwable ignored) {
         }
      }

      return null;
   }

   /** Entities for which test says true get a glowing outline (on your screen only). */
   public static void addGlow(Predicate<Entity> test) {
      GLOW.add(test);
   }

   public static boolean glows(Entity e) {
      if (GLOW.isEmpty()) {
         return false;
      }

      for (Predicate<Entity> p : GLOW) {
         try {
            if (p.test(e)) {
               return true;
            }
         } catch (Throwable t) {
            // an add-on's own bug must not crash the frame (asked for every entity while drawing): it is dropped
            GLOW.remove(p);
            AstraClient.LOGGER.error("An Astra add-on's glow check failed and was turned off", t);
         }
      }

      return false;
   }

   /** The add-on's own settings (saved in Astra's settings file under "addons" → id). Call {@link #save()} after a change. */
   public static JsonObject settings(String id) {
      JsonObject all = Effects.addonSettings;
      if (!all.has(id) || !all.get(id).isJsonObject()) {
         all.add(id, new JsonObject());
      }

      return all.getAsJsonObject(id);
   }

   /** Astra's settings as they were read at start (for add-ons that take over older settings), never null. */
   public static JsonObject startSettings() {
      return Effects.loadedSettings == null ? new JsonObject() : Effects.loadedSettings;
   }

   public static void save() {
      Effects.save();
   }
}
