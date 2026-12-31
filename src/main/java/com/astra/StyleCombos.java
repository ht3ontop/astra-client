package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Style combos: your own named sets of looks (Looks › Style Combos). A combo keeps every style you
 * picked (crystals, totems, blocks, TNT, snow...) together with the switches, shield colours and
 * cobweb see-through, the crosshair size (Auto / GUI 1-6) and every GUI Tweaks setting (GUI scales, blur, effect
 * timers, pause menu...), and puts them all back with one click. Modules stay as they are; combos saved before 1.56
 * have no crosshair size and older combos no GUI Tweaks, and those leave yours alone. Saved in config/astra_style_combos.json.
 */
public final class StyleCombos {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final Map<String, JsonObject> COMBOS = new LinkedHashMap<>();
   private static boolean loaded;
   /** How many looks each combo changes: worked out once, not every frame the list is drawn. */
   private static final Map<String, Integer> LOOKS = new java.util.HashMap<>();

   private StyleCombos() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_style_combos.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         Path f = file();
         if (Files.isRegularFile(f)) {
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
               if (e.getValue().isJsonObject()) {
                  COMBOS.put(e.getKey(), e.getValue().getAsJsonObject());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the style combos: {}", e.toString());
      }
   }

   private static synchronized void write() {
      LOOKS.clear();
      JsonObject root = new JsonObject();
      COMBOS.forEach(root::add);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.error("Couldn't save the style combos", e);
      }
   }

   public static synchronized List<String> names() {
      load();
      return new ArrayList<>(COMBOS.keySet());
   }

   public static synchronized Profiles.Setup get(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null) {
         return null;
      }

      Profiles.Setup s = Profiles.fromJson(o);
      // -1 = "this combo has no crosshair size" (saved before 1.56): yours stays
      int size = o.has("crosshair_size_set") ? Math.max(0, Math.min(6, o.has("crosshair_size") ? o.get("crosshair_size").getAsInt() : 0)) : -1;
      return new Profiles.Setup(s.selections(), s.toggles(), s.shieldColor(), size, s.disabledShieldColor(), s.cobwebOpacity());
   }

   /** Whether a combo carries GUI Tweaks (combos saved before this don't). */
   public static synchronized boolean hasGuiTweaks(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      return o != null && o.has("gui_tweaks") && o.get("gui_tweaks").isJsonObject();
   }

   /** How many looks a combo changes (for the list). */
   public static synchronized int looks(String name) {
      Integer known = LOOKS.get(name);
      if (known != null) {
         return known;
      }

      Profiles.Setup s = get(name);
      int n = s == null ? 0 : (int)s.selections().values().stream().filter(v -> !"vanilla".equals(v)).count();
      LOOKS.put(name, n);
      return n;
   }

   public static synchronized void save(String name, Profiles.Setup s) {
      load();
      JsonObject o = Profiles.toJson(s);
      // the crosshair size too, also Auto (0) - so a combo always puts its size back
      o.addProperty("crosshair_size", Math.max(0, s.crosshairSize()));
      o.addProperty("crosshair_size_set", true);
      // GUI Tweaks › Crosshair: your drawn crosshair (style, colour, length, thickness, gap, outline)
      JsonObject xh = new JsonObject();
      xh.addProperty("style", Effects.xhairStyle);
      xh.addProperty("color", Effects.xhairColor);
      xh.addProperty("length", Effects.xhairLength);
      xh.addProperty("thickness", Effects.xhairThickness);
      xh.addProperty("gap", Effects.xhairGap);
      xh.addProperty("outline", Effects.xhairOutline);
      o.add("crosshair_look", xh);
      // Every other GUI Tweaks setting (GUI scales, blur, durability, effect timers, pause menu...)
      o.add("gui_tweaks", guiTweaksNow());
      COMBOS.put(name, o);
      write();
   }

   /** Looks › GUI Tweaks as it is now (the crosshair size and drawn crosshair have their own keys). */
   private static JsonObject guiTweaksNow() {
      JsonObject g = new JsonObject();
      g.addProperty("no_blur", Effects.guiNoBlur);
      g.addProperty("durability", Effects.guiDurability);
      g.addProperty("effects", Effects.guiEffects);
      g.addProperty("effects_side", Effects.guiEffectsSide);
      g.addProperty("hud_scale", Effects.guiHudScale);
      g.addProperty("hotbar_scale", Effects.guiHotbarScale);
      g.addProperty("chat_scale", Effects.guiChatScale);
      g.addProperty("inventory_scale", Effects.guiInventoryScale);
      g.addProperty("menu_scale", Effects.guiMenuScale);
      g.addProperty("menu_backdrop", MenuTheme.menuBackdrop());
      g.addProperty("pause_style", MenuTheme.pauseStyle);
      g.addProperty("disconnect_on_top", Effects.pauseDisconnectUp);
      g.addProperty("leave_confirm", Effects.leaveConfirm);
      g.addProperty("xhair_vanilla_blend", Effects.xhairVanillaBlend);
      return g;
   }

   private static double scaleOf(JsonObject g, String key, double now) {
      if (!g.has(key)) {
         return now;
      }

      double v = g.get(key).getAsDouble();
      return v <= 0 ? 0 : Math.max(1.0, Math.min(GuiScales.MAX, v));
   }

   private static boolean flag(JsonObject g, String key, boolean now) {
      return g.has(key) ? g.get(key).getAsBoolean() : now;
   }

   /**
    * Puts the combo's GUI Tweaks back (GUI scales, blur, durability, effect timers, pause menu...). Combos
    * saved before this have none and leave yours alone. The new scales are picked up on the next tick.
    */
   public static synchronized boolean applyGuiTweaks(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null || !o.has("gui_tweaks") || !o.get("gui_tweaks").isJsonObject()) {
         return false;
      }

      try {
         JsonObject g = o.getAsJsonObject("gui_tweaks");
         Effects.guiNoBlur = flag(g, "no_blur", Effects.guiNoBlur);
         Effects.guiDurability = flag(g, "durability", Effects.guiDurability);
         Effects.guiEffects = flag(g, "effects", Effects.guiEffects);
         Effects.guiEffectsSide = g.has("effects_side") ? Math.max(0, Math.min(1, g.get("effects_side").getAsInt())) : Effects.guiEffectsSide;
         Effects.guiHudScale = scaleOf(g, "hud_scale", Effects.guiHudScale);
         Effects.guiHotbarScale = scaleOf(g, "hotbar_scale", Effects.guiHotbarScale);
         Effects.guiChatScale = scaleOf(g, "chat_scale", Effects.guiChatScale);
         Effects.guiInventoryScale = scaleOf(g, "inventory_scale", Effects.guiInventoryScale);
         Effects.guiMenuScale = scaleOf(g, "menu_scale", Effects.guiMenuScale);
         Effects.pauseDisconnectUp = flag(g, "disconnect_on_top", Effects.pauseDisconnectUp);
         Effects.leaveConfirm = flag(g, "leave_confirm", Effects.leaveConfirm);
         Effects.xhairVanillaBlend = flag(g, "xhair_vanilla_blend", Effects.xhairVanillaBlend);
         // read the menu theme first, so saving it doesn't read the file over what we set
         boolean backdrop = flag(g, "menu_backdrop", MenuTheme.menuBackdrop());
         MenuTheme.menuBackdrop = backdrop;
         if (g.has("pause_style")) {
            MenuTheme.pauseStyle = Math.floorMod(g.get("pause_style").getAsInt(), MenuTheme.PAUSE_STYLES.length);
         }

         MenuTheme.save();
         Effects.save();
         return true;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't put the GUI Tweaks of combo '{}' back: {}", name, e.toString());
         return false;
      }
   }

   /** Puts the combo's drawn crosshair back (GUI Tweaks › Crosshair); combos saved before this leave yours alone. */
   public static synchronized boolean applyCrosshairLook(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null || !o.has("crosshair_look") || !o.get("crosshair_look").isJsonObject()) {
         return false;
      }

      JsonObject xh = o.getAsJsonObject("crosshair_look");
      Effects.xhairStyle = Math.max(0, Math.min(CustomCrosshair.STYLES.length - 1, xh.has("style") ? xh.get("style").getAsInt() : Effects.xhairStyle));
      Effects.xhairColor = xh.has("color") ? xh.get("color").getAsInt() & 0xFFFFFF : Effects.xhairColor;
      Effects.xhairLength = Math.max(1, Math.min(20, xh.has("length") ? xh.get("length").getAsInt() : Effects.xhairLength));
      Effects.xhairThickness = Math.max(1, Math.min(6, xh.has("thickness") ? xh.get("thickness").getAsInt() : Effects.xhairThickness));
      Effects.xhairGap = Math.max(0, Math.min(15, xh.has("gap") ? xh.get("gap").getAsInt() : Effects.xhairGap));
      Effects.xhairOutline = xh.has("outline") ? xh.get("outline").getAsBoolean() : Effects.xhairOutline;
      Effects.save();
      return true;
   }

   public static synchronized void delete(String name) {
      load();
      if (COMBOS.remove(name) != null) {
         write();
      }
   }

   public static synchronized void rename(String from, String to) {
      load();
      JsonObject o = COMBOS.get(from);
      if (o == null || to.isBlank() || COMBOS.containsKey(to)) {
         return;
      }

      Map<String, JsonObject> copy = new LinkedHashMap<>();
      COMBOS.forEach((k, v) -> copy.put(k.equals(from) ? to : k, v));
      COMBOS.clear();
      COMBOS.putAll(copy);
      write();
   }

   /** A combo as a share code ("ASC" + the combo as URL-safe base64), or null when there is no such combo. */
   public static synchronized String shareCode(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null) {
         return null;
      }

      return "ASC" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(o.toString().getBytes(StandardCharsets.UTF_8));
   }

   /**
    * Saves a shared combo under a free name (the name, or "name (2)" ...) and returns that name; null when
    * the code isn't a combo.
    */
   public static synchronized String importCode(String name, String code) {
      load();
      if (code == null || !code.startsWith("ASC")) {
         return null;
      }

      JsonObject o;
      try {
         String json = new String(java.util.Base64.getUrlDecoder().decode(code.substring(3)), StandardCharsets.UTF_8);
         o = JsonParser.parseString(json).getAsJsonObject();
         Profiles.fromJson(o);
      } catch (Exception e) {
         return null;
      }

      String base = name == null || name.isBlank() ? "Shared combo" : name.trim();
      String free = base;
      for (int i = 2; COMBOS.containsKey(free) && !o.equals(COMBOS.get(free)); i++) {
         free = base + " (" + i + ")";
      }

      COMBOS.put(free, o);
      write();
      return free;
   }

   /** Game test: forget what was read so the file is read again. */
   public static synchronized void reloadForTest() {
      COMBOS.clear();
      loaded = false;
   }
}
