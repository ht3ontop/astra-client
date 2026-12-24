package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/**
 * Debug keys: the F3 shortcuts (F3+A reload chunks, F3+B hitboxes...) on a single key of your
 * choice, e.g. A -> 6 or B -> Z. Pressing the key runs exactly what Minecraft does for F3+key.
 * Saved in config/astra/debugkeys.json.
 */
public final class DebugKeys {
   /** binding: Minecraft's own F3 shortcut for it (in 1.21.11 those are key bindings too). */
   public record Action(String id, String name, java.util.function.Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping> binding) {
      public String hint() {
         Minecraft c = Minecraft.getInstance();
         return "F3 + " + this.binding.apply(c.options).getTranslatedKeyMessage().getString();
      }
   }

   public static final List<Action> ALL = List.of(
      new Action("reload_chunks", "Reload chunks", o -> o.keyDebugReloadChunk),
      new Action("hitboxes", "Show hitboxes", o -> o.keyDebugShowHitboxes),
      new Action("chunk_borders", "Chunk borders", o -> o.keyDebugShowChunkBorders),
      new Action("copy_location", "Copy location", o -> o.keyDebugCopyLocation),
      new Action("clear_chat", "Clear chat", o -> o.keyDebugClearChat),
      new Action("tooltips", "Advanced tooltips", o -> o.keyDebugShowAdvancedTooltips),
      new Action("copy_data", "Copy block/entity data", o -> o.keyDebugCopyRecreateCommand),
      new Action("spectator", "Creative ⇄ Spectator", o -> o.keyDebugSpectate),
      new Action("gamemodes", "Game mode switcher", o -> o.keyDebugSwitchGameMode),
      new Action("pause_focus", "Pause when unfocused", o -> o.keyDebugFocusPause),
      new Action("reload_packs", "Reload resource packs", o -> o.keyDebugReloadResourcePacks),
      new Action("debug_options", "Debug options", o -> o.keyDebugDebugOptions),
      new Action("profiling", "Profiling", o -> o.keyDebugProfiling),
      new Action("fps_chart", "FPS chart", o -> o.keyDebugFpsCharts),
      new Action("network_chart", "Network chart", o -> o.keyDebugNetworkCharts),
      new Action("profiling_chart", "Profiling chart", o -> o.keyDebugPofilingChart),
      new Action("version", "Version info", o -> o.keyDebugDumpVersion),
      new Action("dump_textures", "Dump textures", o -> o.keyDebugDumpDynamicTextures)
   );

   private static final Map<String, Integer> KEYS = new ConcurrentHashMap<>();
   /** Per action: press edges of its key, ignoring presses during F3 + key or other combos. */
   private static final Map<String, KeyCombo.Edge> EDGES = new ConcurrentHashMap<>();
   private static long hintAt;
   /** Actions that repeat while their key is held (stored as "hold:<id>" = 1 / 0). */
   private static final Map<String, Boolean> HOLD = new ConcurrentHashMap<>();
   private static final Map<String, Long> NEXT = new ConcurrentHashMap<>();
   /** Holding: the first repeat after this long, then one every REPEAT_MS. */
   private static final long FIRST_MS = 120L;
   private static final long REPEAT_MS = 45L;
   private static boolean loaded;

   private DebugKeys() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("debugkeys.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            o.entrySet().forEach(e -> {
               if (e.getKey().startsWith("hold:")) {
                  HOLD.put(e.getKey().substring(5), e.getValue().getAsInt() == 1);
               } else {
                  KEYS.put(e.getKey(), e.getValue().getAsInt());
               }
            });
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read debugkeys.json: {}", e.toString());
      }
   }

   /** The key bound to an action (GLFW code), or -1. */
   public static int key(Action a) {
      load();
      return KEYS.getOrDefault(a.id, -1);
   }

   /** Does holding the key repeat the action? On by default for reloading chunks. */
   public static boolean holds(Action a) {
      load();
      return HOLD.getOrDefault(a.id, a.id.equals("reload_chunks"));
   }

   public static synchronized void setHold(Action a, boolean on) {
      load();
      HOLD.put(a.id, on);
      save();
   }

   public static synchronized void bind(Action a, int key) {
      load();
      if (key < 0) {
         KEYS.remove(a.id);
      } else {
         KEYS.put(a.id, key);
      }

      save();
   }

   private static void save() {
      JsonObject o = new JsonObject();
      KEYS.forEach(o::addProperty);
      HOLD.forEach((id, on) -> o.addProperty("hold:" + id, on ? 1 : 0));
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save debugkeys.json: {}", e.toString());
      }
   }

   public static String keyName(int key) {
      if (key < 0) {
         return "—";
      }

      return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
   }

   /** Runs an action as if F3 + its key were pressed. Returns whether Minecraft did something. */
   public static boolean run(Action a) {
      Minecraft c = Minecraft.getInstance();
      int code = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(a.binding.apply(c.options)).getValue();
      boolean done = ((com.astra.mixin.KeyboardAccessor)c.keyboardHandler).astra$handleDebugKeys(new KeyEvent(code, 0, 0));
      if (!done && a.id.equals("gamemodes") && c.player != null) {
         c.setScreen(new net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen());
         return true;
      }

      return done;
   }

   /** Every tick: a bound key that was just pressed (and nothing open) runs its action. */
   public static void tick(Minecraft c) {
      load();
      watchHitboxCombo(c);
      if (KEYS.isEmpty()) {
         return;
      }

      for (Action a : ALL) {
         Integer key = KEYS.get(a.id);
         if (key == null) {
            continue;
         }

         // Only the key on its own: if it is also part of F3 + key (say the hitbox key is B), F3 + B
         // would toggle twice (Minecraft, then this) and nothing would change.
         KeyCombo.Edge edge = EDGES.computeIfAbsent(a.id, id -> new KeyCombo.Edge());
         int e = edge.update(key, -1);
         if (!edge.held() || c.screen != null || c.player == null) {
            continue;
         }

         long now = System.currentTimeMillis();
         if (e == KeyCombo.Edge.PRESS) {
            if (a.id.equals("hitboxes") && c.player.isReducedDebugInfo()) {
               reducedHint(c);
            }

            run(a);
            NEXT.put(a.id, now + FIRST_MS);
         } else if (holds(a) && now >= NEXT.getOrDefault(a.id, Long.MAX_VALUE)) {
            // Held down: keeps going (e.g. reloads the chunks again and again).
            run(a);
            NEXT.put(a.id, now + REPEAT_MS);
         }
      }
   }

   /** F3 + B on a server with reduced debug info: Minecraft refuses silently, so say why. */
   private static void watchHitboxCombo(Minecraft c) {
      if (c.player == null || c.screen != null) {
         hitboxWas = false;
         return;
      }

      InputConstants.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(c.options.keyDebugShowHitboxes);
      boolean down = k.getType() == InputConstants.Type.KEYSYM && com.astra.compat.Keys.down(k.getValue());
      if (down && !hitboxWas && KeyCombo.debugHeld() && c.player.isReducedDebugInfo()) {
         reducedHint(c);
      }

      hitboxWas = down;
   }

   private static boolean hitboxWas;

   static void reducedHint(Minecraft c) {
      long now = System.currentTimeMillis();
      if (now - hintAt < 1500L || c.player == null) {
         return;
      }

      hintAt = now;
      c.player.displayClientMessage(net.minecraft.network.chat.Component.literal("This server hides debug info - hitboxes are off here."), true);
   }
}
