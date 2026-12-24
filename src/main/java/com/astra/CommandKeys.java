package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Command Keys: keys that send chat messages or commands, replacing the CommandKeys mod. Several messages
 * per key (with delays), send / type / edit / cycle / random / repeat, placeholders (%player%, %x% %y% %z%,
 * %edit%), a rate limit, and the old CommandKeys config is taken over (config/commandkeys.json, once).
 * Keys are polled (no input hooks), only in game with no menu open. Saved in config/astra/commandkeys.json.
 */
public final class CommandKeys {
   public static final String[] MODES = {"Send", "Type", "Edit", "Cycle", "Random", "Repeat"};
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Random RANDOM = new Random();

   public static final class Msg {
      public String text = "";
      public int delay;

      public Msg() {
      }

      public Msg(String text, int delay) {
         this.text = text;
         this.delay = delay;
      }
   }

   public static final class Macro {
      public String name = "";
      /** GLFW key code, -1 = none. */
      public int key = -1;
      /** A key that has to be held as well (a modifier), -1 = none. */
      public int limitKey = -1;
      public int mode;
      /** 0 = hold (repeat mode runs while held), 1 = press, 2 = when the key is released. */
      public int activation;
      public int spaceTicks;
      public int maxRepeats;
      /** true = send only when no other game key uses this key (CommandKeys "Submit"). */
      public boolean submit = true;
      public List<Msg> messages = new ArrayList<>();
      transient boolean wasDown;
      /** Press / release of the key, ignoring presses during F3 + key and other combos. */
      transient KeyCombo.Edge edge;
      transient int cycle = -1;
      transient int held;
      transient int repeats;
   }

   public static final List<Macro> MACROS = new ArrayList<>();
   /** Rate limit: at most this many macro runs within RATE_TICKS (like CommandKeys' default 4 / 20). */
   public static int rateCount = 4;
   /** Show what a key just sent ("▶ /home") above the hotbar. Warnings (key taken, too fast) always show. */
   public static boolean showSent = true;
   public static int rateTicks = 20;
   private static final List<Integer> RECENT = new ArrayList<>();
   private static final List<long[]> SCHEDULED = new ArrayList<>();
   private static final List<String> SCHEDULED_TEXT = new ArrayList<>();
   private static boolean loaded;
   /** True when the CommandKeys mod itself is installed: it does the job, so this module stays quiet. */
   private static final boolean MOD_PRESENT = FabricLoader.getInstance().isModLoaded("commandkeys");

   private CommandKeys() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("commandkeys.json");
   }

   private static Path oldFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("commandkeys.json");
   }

   public static boolean oldConfigExists() {
      return Files.isRegularFile(oldFile());
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            rateCount = o.has("rate_count") ? o.get("rate_count").getAsInt() : rateCount;
            showSent = !o.has("show_sent") || o.get("show_sent").getAsBoolean();
            rateTicks = o.has("rate_ticks") ? o.get("rate_ticks").getAsInt() : rateTicks;
            if (o.has("macros")) {
               for (JsonElement e : o.getAsJsonArray("macros")) {
                  MACROS.add(GSON.fromJson(e, Macro.class));
               }
            }
         } else if (oldConfigExists()) {
            // First start without the CommandKeys mod: take over its config.
            int n = importOld();
            AstraClient.LOGGER.info("Command Keys: took over {} macros from the CommandKeys config", n);
            save();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read commandkeys.json: {}", e.toString());
      }
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("rate_count", rateCount);
         o.addProperty("show_sent", showSent);
         o.addProperty("rate_ticks", rateTicks);
         JsonArray a = new JsonArray();
         for (Macro m : MACROS) {
            a.add(GSON.toJsonTree(m));
         }

         o.add("macros", a);
         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save commandkeys.json: {}", e.toString());
      }
   }

   private static int keyCode(JsonObject kb, String field) {
      if (kb == null || !kb.has(field)) {
         return -1;
      }

      String name = kb.get(field).getAsString();
      if (name.isEmpty() || name.equals("key.keyboard.unknown")) {
         return -1;
      }

      try {
         InputConstants.Key k = InputConstants.getKey(name);
         return k.getType() == InputConstants.Type.KEYSYM ? k.getValue() : -1;
      } catch (Exception e) {
         return -1;
      }
   }

   /** Reads config/commandkeys.json (the CommandKeys mod): the macros of its profiles. Returns how many were taken. */
   public static synchronized int importOld() throws Exception {
      JsonObject root = JsonParser.parseString(Files.readString(oldFile(), StandardCharsets.UTF_8)).getAsJsonObject();
      int n = 0;
      if (root.has("ratelimitCount")) {
         rateCount = root.get("ratelimitCount").getAsInt();
      }

      if (root.has("ratelimitTicks")) {
         rateTicks = root.get("ratelimitTicks").getAsInt();
      }

      for (JsonElement pe : root.getAsJsonArray("profiles")) {
         JsonObject p = pe.getAsJsonObject();
         if (!p.has("macros")) {
            continue;
         }

         for (JsonElement me : p.getAsJsonArray("macros")) {
            JsonObject mo = me.getAsJsonObject();
            Macro m = new Macro();
            m.name = mo.has("name") ? mo.get("name").getAsString() : "";
            m.key = keyCode(mo.has("keybind") ? mo.getAsJsonObject("keybind") : null, "keyName");
            m.limitKey = keyCode(mo.has("keybind") ? mo.getAsJsonObject("keybind") : null, "limitKeyName");
            String mode = mo.has("sendMode") ? mo.get("sendMode").getAsString() : "SEND";
            m.mode = Math.max(0, java.util.Arrays.asList("SEND", "TYPE", "EDIT", "CYCLE", "RANDOM", "REPEAT").indexOf(mode));
            String act = mo.has("activationType") ? mo.get("activationType").getAsString() : "HOLD";
            m.activation = act.equals("RELEASE") ? 2 : act.equals("VANILLA") ? 1 : 0;
            m.spaceTicks = mo.has("spaceTicks") ? mo.get("spaceTicks").getAsInt() : 0;
            m.maxRepeats = mo.has("maxRepeats") ? mo.get("maxRepeats").getAsInt() : 0;
            m.submit = !mo.has("conflictStrategy") || mo.get("conflictStrategy").getAsString().equals("SUBMIT");
            if (mo.has("messages")) {
               for (JsonElement ge : mo.getAsJsonArray("messages")) {
                  JsonObject g = ge.getAsJsonObject();
                  m.messages.add(new Msg(g.has("string") ? g.get("string").getAsString() : "", g.has("delayTicks") ? g.get("delayTicks").getAsInt() : 0));
               }
            }

            if (m.key >= 0 || !m.messages.isEmpty()) {
               MACROS.add(m);
               n++;
            }
         }
      }

      return n;
   }

   /** The messages as one line for the editor: "a ;; b". */
   public static String line(Macro m) {
      StringBuilder sb = new StringBuilder();
      for (Msg g : m.messages) {
         sb.append(sb.length() == 0 ? "" : " ;; ").append(g.text);
      }

      return sb.toString();
   }

   /** Sets the messages from the editor line; delays are kept for messages that stay in place. */
   public static void setLine(Macro m, String line) {
      List<Msg> out = new ArrayList<>();
      String[] parts = line.split(" ;; ", -1);
      for (int i = 0; i < parts.length; i++) {
         if (parts[i].isBlank() && parts.length > 1) {
            continue;
         }

         out.add(new Msg(parts[i], i < m.messages.size() ? m.messages.get(i).delay : 0));
      }

      m.messages = out;
   }

   /** The game key that also uses this key (then a "Submit" macro stays quiet), or null. F3 debug keys
    * (F3+B, F3+G ...) only work with F3 held, so they don't count. */
   private static KeyMapping conflict(int key) {
      Minecraft mc = Minecraft.getInstance();
      for (KeyMapping km : mc.options.keyMappings) {
         if (km.isUnbound() || km.getName().startsWith("key.debug.")) {
            continue;
         }

         InputConstants.Key bound = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(km);
         if (bound.getValue() == key && bound.getType() == InputConstants.Type.KEYSYM) {
            return km;
         }
      }

      return null;
   }

   /** The key opens the chat (T, or / for commands): the game opens it before the macro can run. */
   private static boolean opensChat(Minecraft mc, int key) {
      for (KeyMapping km : new KeyMapping[]{mc.options.keyChat, mc.options.keyCommand}) {
         InputConstants.Key bound = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(km);
         if (!km.isUnbound() && bound.getValue() == key && bound.getType() == InputConstants.Type.KEYSYM) {
            return true;
         }
      }

      return false;
   }

   /** A short note above the hotbar, so you see the macro ran (or why not). */
   private static void note(Minecraft mc, String text) {
      if (mc.player != null) {
         mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.literal(text), false);
      }

      AstraClient.LOGGER.info("Command Keys: {}", text);
   }

   private static boolean allowed() {
      RECENT.replaceAll(t -> t + 1);
      return true;
   }

   private static boolean ratelimit(Minecraft mc) {
      if (mc.getSingleplayerServer() != null) {
         return true;
      }

      if (RECENT.size() >= rateCount) {
         return false;
      }

      RECENT.add(0);
      return true;
   }

   /** Every client tick. */
   public static void tick(Minecraft mc) {
      if (!Effects.commandKeys || MOD_PRESENT) {
         return;
      }

      load();
      allowed();
      RECENT.removeIf(t -> t > rateTicks);
      for (int i = SCHEDULED.size() - 1; i >= 0; i--) {
         if (--SCHEDULED.get(i)[0] <= 0) {
            long[] s = SCHEDULED.remove(i);
            String t = SCHEDULED_TEXT.remove(i);
            send(t);
         }
      }

      // A macro on the chat / command key: the game has just opened the chat with this key press. Close
      // that empty chat again and run the macro instead.
      if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen chat && chatJustOpened(chat)) {
         for (Macro m : MACROS) {
            if (!m.wasDown && m.key >= 0 && opensChat(mc, m.key) && com.astra.compat.Keys.down(m.key)
               && (m.limitKey < 0 || com.astra.compat.Keys.down(m.limitKey)) && KeyCombo.isClean(m.key, m.limitKey)) {
               mc.setScreen(null);
               break;
            }
         }
      }

      if (mc.player == null || mc.screen != null) {
         for (Macro m : MACROS) {
            m.wasDown = false;
            m.held = 0;
            if (m.edge != null) {
               m.edge.reset();
            }
         }

         return;
      }

      for (Macro m : MACROS) {
         // Only the key on its own counts: not F3 + key (debug combos like F3 + B), not with a
         // foreign Ctrl / Shift / Alt held, and not the release of a key pressed during such a combo.
         if (m.edge == null) {
            m.edge = new KeyCombo.Edge();
         }

         int edge = m.edge.update(m.key, m.limitKey);
         boolean down = m.edge.held();
         boolean pressed = edge == KeyCombo.Edge.PRESS;
         boolean released = edge == KeyCombo.Edge.RELEASE;
         m.wasDown = m.edge.down();
         if (m.mode == 5 && m.activation != 2) {
            // Repeat: runs every spaceTicks while the key is held (until maxRepeats).
            if (down) {
               int every = Math.max(1, m.spaceTicks);
               if (m.held % every == 0 && (m.maxRepeats <= 0 || m.repeats < m.maxRepeats)) {
                  m.repeats++;
                  run(m, mc);
               }

               m.held++;
            } else {
               m.held = 0;
               m.repeats = 0;
            }

            continue;
         }

         if (m.activation == 2 ? released : pressed) {
            KeyMapping other = m.submit && !opensChat(mc, m.key) ? conflict(m.key) : null;
            if (other != null) {
               note(mc, "Command Keys: " + label(m) + " not sent - the key is also " + net.minecraft.network.chat.Component.translatable(other.getName()).getString());
               continue;
            }

            if (!ratelimit(mc)) {
               note(mc, "Command Keys: too fast, wait a moment");
               continue;
            }

            run(m, mc);
         }
      }
   }

   /** Gametest: what blocks this key ("-" = nothing), whether it opens the chat, and running a macro. */
   public static String conflictForTest(int key) {
      KeyMapping km = conflict(key);
      return km == null ? "-" : km.getName();
   }

   public static boolean opensChatForTest(int key) {
      return opensChat(Minecraft.getInstance(), key);
   }

   /** Gametest: what one tick of key polling does for a macro (true = it would run now). */
   public static boolean firesForTest(Macro m, boolean down, boolean clean) {
      if (m.edge == null) {
         m.edge = new KeyCombo.Edge();
      }

      int e = m.edge.update(down, clean);
      return m.activation == 2 ? e == KeyCombo.Edge.RELEASE : e == KeyCombo.Edge.PRESS;
   }

   public static void runForTest(Macro m) {
      run(m, Minecraft.getInstance());
   }

   private static String label(Macro m) {
      return !m.name.isBlank() ? m.name : m.messages.isEmpty() ? "macro" : m.messages.get(0).text;
   }

   /** The chat was opened by a key just now: still empty, or only the "/" of the command key. */
   private static boolean chatJustOpened(net.minecraft.client.gui.screens.ChatScreen chat) {
      net.minecraft.client.gui.components.EditBox box = ((com.astra.mixin.ChatScreenInputAccessor)chat).astra$input();
      String v = box == null ? "" : box.getValue();
      return v.isEmpty() || v.equals("/");
   }

   /** Gametest: how many times a macro was run by its key. */
   public static int runsForTest;

   private static void run(Macro m, Minecraft mc) {
      runsForTest++;
      if (m.messages.isEmpty()) {
         return;
      }

      if (mc.getConnection() == null) {
         return;
      }

      switch (m.mode) {
         case 1 -> type(m.messages.get(0).text, false);
         case 2 -> type(m.messages.get(0).text, true);
         case 3 -> {
            m.cycle = (m.cycle + 1) % m.messages.size();
            schedule(m.messages.get(m.cycle).text, m.messages.get(m.cycle).delay);
         }
         case 4 -> {
            Msg g = m.messages.get(RANDOM.nextInt(m.messages.size()));
            schedule(g.text, g.delay);
         }
         default -> {
            // Send / Repeat: every message; with a space between them if one is set, else each its own delay.
            int total = 0;
            for (Msg g : m.messages) {
               total += m.spaceTicks > 0 ? m.spaceTicks : g.delay;
               schedule(g.text, m.spaceTicks > 0 ? total - m.spaceTicks : total);
            }
         }
      }
   }

   private static void schedule(String text, int delay) {
      if (text.isBlank()) {
         return;
      }

      if (delay <= 0) {
         send(text);
      } else {
         SCHEDULED.add(new long[]{delay});
         SCHEDULED_TEXT.add(text);
      }
   }

   /** %player%, %x% %y% %z% (your block position), %edit% is handled by the caller. */
   public static String fill(String s) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return s;
      }

      return s.replace("%player%", mc.player.getGameProfile().name())
         .replace("%x%", Integer.toString(mc.player.getBlockX()))
         .replace("%y%", Integer.toString(mc.player.getBlockY()))
         .replace("%z%", Integer.toString(mc.player.getBlockZ()));
   }

   private static void send(String text) {
      String t = fill(text).trim();
      AutoText.send(t);
      if (!showSent) {
         AstraClient.LOGGER.info("Command Keys: sent {}", t);
         return;
      }

      note(Minecraft.getInstance(), "\u25B6 " + (t.length() > 60 ? t.substring(0, 60) + "\u2026" : t));
   }

   /** Opens the chat with the text in it (Type), or asks for the %edit% part first (Edit): here just opens it. */
   private static void type(String text, boolean edit) {
      Minecraft mc = Minecraft.getInstance();
      String t = fill(text);
      int at = t.indexOf("%edit%");
      String shown = t.replace("%edit%", "");
      mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen(shown, false));
   }
}
