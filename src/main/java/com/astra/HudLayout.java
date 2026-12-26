package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Where the HUD elements sit when you moved them in the HUD editor. A moved element is stored as a
 * fraction of the free space (0 = left/top, 1 = right/bottom), so it stays put at any window size
 * and GUI scale. Elements nobody moved keep their corner setting.
 */
public final class HudLayout {
   public record Box(int x, int y, int w, int h) {
      public boolean in(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   public static final Map<String, String> NAMES = Map.ofEntries(
      Map.entry("keystrokes", "Keystrokes"), Map.entry("browser", "Browser window"), Map.entry("info", "Ping / Sprint"), Map.entry("fps", "FPS"), Map.entry("totems", "Totem Pop Counter"),
      Map.entry("armor", "Armor HUD"), Map.entry("playertotems", "Player Totems"), Map.entry("sprintdisplay", "Toggle Sprint Display"),
      Map.entry("keyoverlay", "Keystrokes Overlay"), Map.entry("keyoverlay_mouse", "Keystrokes Overlay (mouse)"), Map.entry("cps", "CPS Counter"),
      Map.entry("reach_live", "Reach: distance"), Map.entry("reach_hit", "Reach: last hit"), Map.entry("reach_avg", "Reach: average"),
      Map.entry("pop_list", "Totem pops"), Map.entry("pop_panel", "Totem Pop Panel"), Map.entry("price_ping", "Price ping"), Map.entry("framemon", "Frame Monitor"), Map.entry("dirhud", "Direction HUD"), Map.entry("itemcounter", "Item Counter"),
      Map.entry("combo", "Combo Counter"), Map.entry("stunslam", "Stun Slam Streak"), Map.entry("cooldowns", "Cooldown HUD")
   );
   private static final Map<String, float[]> POS = new HashMap<>();
   /** Where each element was drawn last frame (for the editor). */
   public static final Map<String, Box> SEEN = new LinkedHashMap<>();
   private static boolean loaded;

   private HudLayout() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("hud.json");
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String k : o.keySet()) {
               if ("targethud".equals(k)) {
                  continue; // removed element (Target HUD): dropped from old layouts
               }
               JsonObject p = o.getAsJsonObject(k);
               if (p.get("x").getAsFloat() >= 0.0F) {
                  POS.put(k, new float[]{p.get("x").getAsFloat(), p.get("y").getAsFloat()});
               }
               if (p.has("s")) {
                  SCALE.put(k, p.get("s").getAsFloat());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read hud.json: {}", e.toString());
      }
   }

   public static void save() {
      try {
         JsonObject o = new JsonObject();
         java.util.Set<String> ids = new java.util.LinkedHashSet<>(POS.keySet());
         ids.addAll(SCALE.keySet());
         for (String k : ids) {
            JsonObject p = new JsonObject();
            float[] v = POS.get(k);
            p.addProperty("x", v == null ? -1.0F : v[0]);
            p.addProperty("y", v == null ? -1.0F : v[1]);
            if (SCALE.containsKey(k)) {
               p.addProperty("s", SCALE.get(k));
            }

            o.add(k, p);
         }
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save hud.json: {}", e.toString());
      }
   }

   public static boolean moved(String id) {
      load();
      return POS.containsKey(id) || SCALE.containsKey(id);
   }

   // --- size (HUD editor: mouse wheel) -----------------------------------------------------------------

   private static final Map<String, Float> SCALE = new HashMap<>();
   /** The element drawn last with its own size: its transform is still on the pose stack. */
   private static GuiGraphics open;

   public static float scale(String id) {
      load();
      return SCALE.getOrDefault(id, 1.0F);
   }

   public static void setScale(String id, float s) {
      load();
      s = Math.round(Math.max(0.5F, Math.min(3.0F, s)) * 20.0F) / 20.0F;
      if (Math.abs(s - 1.0F) < 0.001F) {
         SCALE.remove(id);
      } else {
         SCALE.put(id, s);
      }
   }

   /** Ends the size of the element drawn last (called between the HUD parts). */
   public static void done(GuiGraphics ctx) {
      if (open != null) {
         com.astra.compat.Gui.pop(open);
         open = null;
      }
   }

   /** The element's top-left corner: where you moved it, else (defX, defY). */
   public static int[] place(String id, GuiGraphics ctx, int w, int h, int defX, int defY) {
      load();
      done(ctx);
      float s = scale(id);
      int sw = Math.round(w * s);
      int sh = Math.round(h * s);
      float[] p = POS.get(id);
      int x = defX;
      int y = defY;
      if (p != null && p[0] >= 0.0F) {
         x = Math.round(p[0] * Math.max(0, ctx.guiWidth() - sw));
         y = Math.round(p[1] * Math.max(0, ctx.guiHeight() - sh));
      }

      SEEN.put(id, new Box(x, y, sw, sh));
      if (s != 1.0F) {
         // the element draws at (x, y) in its own size; this makes it bigger / smaller around that corner
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, x, y);
         com.astra.compat.Gui.scale(ctx, s, s);
         com.astra.compat.Gui.translate(ctx, -x, -y);
         open = ctx;
      }

      return new int[]{x, y};
   }

   /** Records where an element was drawn without moving it (elements placed by other rules). */
   public static void seen(String id, int x, int y, int w, int h) {
      SEEN.put(id, new Box(x, y, w, h));
   }

   public static void move(String id, int x, int y, int sw, int sh) {
      Box b = SEEN.get(id);
      if (b == null) {
         return;
      }

      float fx = sw > b.w() ? Math.max(0.0F, Math.min(1.0F, x / (float)(sw - b.w()))) : 0.0F;
      float fy = sh > b.h() ? Math.max(0.0F, Math.min(1.0F, y / (float)(sh - b.h()))) : 0.0F;
      POS.put(id, new float[]{fx, fy});
   }

   public static void reset(String id) {
      POS.remove(id);
      SCALE.remove(id);
      save();
   }

   /** The module page that holds an element's settings (right-click in the HUD editor), or null. */
   public static com.astra.Group settingsOf(String id) {
      return switch (id) {
         case "keystrokes" -> com.astra.Group.MOD_KEYSTROKES;
         case "info" -> com.astra.Group.MOD_PING;
         case "fps", "totems" -> com.astra.Group.EFFECTS_TOTEMS;
         case "armor" -> com.astra.Group.MOD_ARMOR_HUD;
         case "playertotems" -> com.astra.Group.MOD_TOTEM_SCOUT;
         case "sprintdisplay" -> com.astra.Group.MOD_SPRINT_DISPLAY;
         case "keyoverlay", "keyoverlay_mouse" -> com.astra.Group.MOD_KEY_OVERLAY;
         case "cps" -> com.astra.Group.MOD_CPS_COUNTER;
         case "combo" -> com.astra.Group.MOD_COMBO;
         case "stunslam" -> com.astra.Group.MOD_STUN_STREAK;
         case "cooldowns" -> com.astra.Group.MOD_COOLDOWN_HUD;
         case "reach_live", "reach_hit", "reach_avg" -> com.astra.Group.MOD_REACH_DISPLAY;
         case "pop_list", "pop_panel" -> com.astra.Group.EFFECTS_COMBAT;
         case "dirhud" -> com.astra.Group.MOD_DIRECTION_HUD;
         case "itemcounter" -> com.astra.Group.MOD_ITEM_COUNTER;
         case "browser" -> com.astra.Group.MOD_BROWSER;
         default -> null;
      };
   }
}
