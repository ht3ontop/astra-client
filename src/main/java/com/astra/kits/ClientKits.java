// Client Kits by walksy / RedVortex, MIT License (resources/licenses/clientkits-MIT.txt) - rebuilt for Astra without WalksyLib.
package com.astra.kits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * Client Kits (what the Client Kits mod did, without WalksyLib): save your whole inventory (armour and offhand too)
 * as a kit and put it back with a key, /ck load or a click - in creative it's instant, otherwise Astra switches to
 * creative for a moment when you're allowed (/gamemode) and back afterwards. Ender chest kits fill an open ender chest.
 * Kits can be shared as "clientkits:" codes (the same codes the mod uses). The mod's kits are taken over once.
 */
public final class ClientKits {
   /** A kit: slot -> {id, count, nbt}; inventory slots 0-35, 36 feet, 37 legs, 38 chest, 39 head, 40 offhand. Ender kits use 9-35. */
   public static final class Kit {
      public final JsonObject slots;
      public int key = -1;

      Kit(JsonObject slots) {
         this.slots = slots == null ? new JsonObject() : slots;
      }

      public int count() {
         return this.slots.size();
      }
   }

   public enum Kind {
      INVENTORY("inventory"),
      ENDER("ender");

      final String id;

      Kind(String id) {
         this.id = id;
      }
   }

   private static final Map<String, Kit> KITS = new LinkedHashMap<>();
   private static final Map<String, Kit> ENDER = new LinkedHashMap<>();
   private static boolean autoCreative = true;
   private static boolean loaded;
   private static final String PREFIX = "clientkits:";

   private enum State { IDLE, SWITCHING, RESTORING }

   private static State state = State.IDLE;
   private static GameType before;
   private static Kit pending;
   private static Kit pendingEnder;
   private static String pendingName;
   private static int timer;
   private static final java.util.Set<Integer> HELD = new java.util.HashSet<>();

   private ClientKits() {
   }

   /** Game test: forget what was loaded (the next use reads / takes over again). */
   public static synchronized void reloadForTest() {
      loaded = false;
      KITS.clear();
      ENDER.clear();
      reset();
   }

   public static boolean busyForTest() {
      return state != State.IDLE;
   }

   public static boolean on() {
      return com.astra.Effects.clientKits && !com.astra.MiniMods.installed("clientkits");
   }

   // --- storage ---------------------------------------------------------------------------------------------

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_client_kits.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            autoCreative = !o.has("auto_creative") || o.get("auto_creative").getAsBoolean();
            readKits(o.getAsJsonObject("kits"), KITS);
            readKits(o.getAsJsonObject("ender"), ENDER);
         } else {
            migrate();
         }
      } catch (Exception e) {
         com.astra.AstraClient.LOGGER.warn("Couldn't read astra_client_kits.json: {}", e.toString());
      }
   }

   private static void readKits(JsonObject o, Map<String, Kit> into) {
      if (o == null) {
         return;
      }

      for (var e : o.entrySet()) {
         JsonObject k = e.getValue().getAsJsonObject();
         Kit kit = new Kit(k.has("slots") ? k.getAsJsonObject("slots") : new JsonObject());
         kit.key = k.has("key") ? k.get("key").getAsInt() : -1;
         into.put(e.getKey(), kit);
      }
   }

   /** The Client Kits mod's kits (config/clientkits.json), taken over the first time. */
   private static void migrate() {
      Path old = FabricLoader.getInstance().getConfigDir().resolve("clientkits.json");
      if (!Files.isRegularFile(old)) {
         return;
      }

      try {
         JsonObject groups = JsonParser.parseString(Files.readString(old, StandardCharsets.UTF_8)).getAsJsonObject()
            .getAsJsonObject("categories").getAsJsonObject("Kits").getAsJsonObject("groups");
         try {
            autoCreative = groups.getAsJsonObject("General").getAsJsonObject("options").get("Auto Switch To Creative").getAsBoolean();
         } catch (Exception ignored) {
         }

         int n = takeOver(groups, "Inventory Kits", KITS) + takeOver(groups, "Ender Chest Kits", ENDER);
         save();
         com.astra.AstraClient.LOGGER.info("Client Kits: took over {} kits from the Client Kits mod", n);
      } catch (Exception e) {
         com.astra.AstraClient.LOGGER.warn("Couldn't take over the Client Kits mod's kits: {}", e.toString());
      }
   }

   private static int takeOver(JsonObject groups, String group, Map<String, Kit> into) {
      JsonObject list = groups.getAsJsonObject(group).getAsJsonObject("options").getAsJsonObject("Kits");
      JsonObject pages = list.getAsJsonObject("pages");
      int n = 0;
      for (JsonElement nameEl : list.getAsJsonArray("value")) {
         String name = nameEl.getAsString();
         JsonObject page = pages.has(name) ? pages.getAsJsonObject(name) : null;
         if (page == null) {
            continue;
         }

         Kit kit = new Kit(page.getAsJsonObject("Items").getAsJsonObject("slots"));
         if (page.has("Keybind") && page.get("Keybind").isJsonObject()) {
            kit.key = page.getAsJsonObject("Keybind").get("value").getAsInt();
         }

         into.put(name, kit);
         n++;
      }

      return n;
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("auto_creative", autoCreative);
         o.add("kits", write(KITS));
         o.add("ender", write(ENDER));
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         com.astra.AstraClient.LOGGER.warn("Couldn't save astra_client_kits.json: {}", e.toString());
      }
   }

   private static JsonObject write(Map<String, Kit> kits) {
      JsonObject o = new JsonObject();
      kits.forEach((name, kit) -> {
         JsonObject k = new JsonObject();
         k.add("slots", kit.slots);
         k.addProperty("key", kit.key);
         o.add(name, k);
      });
      return o;
   }

   public static synchronized List<String> names(Kind kind) {
      load();
      return new ArrayList<>((kind == Kind.INVENTORY ? KITS : ENDER).keySet());
   }

   public static synchronized Kit get(Kind kind, String name) {
      load();
      return (kind == Kind.INVENTORY ? KITS : ENDER).get(name);
   }

   public static synchronized void delete(Kind kind, String name) {
      load();
      (kind == Kind.INVENTORY ? KITS : ENDER).remove(name);
      save();
   }

   public static boolean autoCreative() {
      load();
      return autoCreative;
   }

   public static void setAutoCreative(boolean v) {
      load();
      autoCreative = v;
      save();
   }

   public static synchronized void setKey(String name, int key) {
      Kit k = get(Kind.INVENTORY, name);
      if (k != null) {
         k.key = key;
         save();
      }
   }

   /** "Kit" / "Kit2"...: a free name (no spaces). */
   public static synchronized String freeName(Kind kind, String wanted) {
      load();
      Map<String, Kit> map = kind == Kind.INVENTORY ? KITS : ENDER;
      String stem = wanted == null || wanted.isBlank() ? (kind == Kind.INVENTORY ? "Kit" : "EnderKit") : wanted.trim().replaceAll("\\s+", "_");
      if (!map.containsKey(stem)) {
         return stem;
      }

      int n = 2;
      while (map.containsKey(stem + n)) {
         n++;
      }

      return stem + n;
   }

   // --- items <-> json ----------------------------------------------------------------------------------------

   private static net.minecraft.core.HolderLookup.Provider registries() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null ? mc.level.registryAccess() : mc.getConnection() != null ? mc.getConnection().registryAccess() : null;
   }

   public static ItemStack stackOf(JsonObject e) {
      try {
         var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(e.get("id").getAsString()));
         ItemStack s = new ItemStack(item, e.has("count") ? e.get("count").getAsInt() : 1);
         if (e.has("nbt") && !e.get("nbt").getAsString().isBlank() && registries() != null) {
            Tag tag = TagParser.parseCompoundFully(e.get("nbt").getAsString());
            DataComponentPatch patch = DataComponentPatch.CODEC.parse(registries().createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
            s.applyComponents(patch);
         }

         return s;
      } catch (Exception ex) {
         return ItemStack.EMPTY;
      }
   }

   public static JsonObject jsonOf(ItemStack s) {
      JsonObject e = new JsonObject();
      e.addProperty("id", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
      e.addProperty("count", s.getCount());
      DataComponentPatch patch = s.getComponentsPatch();
      if (!patch.isEmpty() && registries() != null) {
         try {
            Tag tag = DataComponentPatch.CODEC.encodeStart(registries().createSerializationContext(NbtOps.INSTANCE), patch).getOrThrow();
            e.addProperty("nbt", tag.toString());
         } catch (Exception ignored) {
         }
      }

      return e;
   }

   public static ItemStack stackAt(Kit kit, int slot) {
      JsonElement e = kit.slots.get(String.valueOf(slot));
      return e == null || !e.isJsonObject() ? ItemStack.EMPTY : stackOf(e.getAsJsonObject());
   }

   // --- saving ------------------------------------------------------------------------------------------------

   /** Your inventory now (with armour and offhand) as a kit; null = saved, otherwise why not. */
   public static String saveInventory(String name) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "You are not in a world";
      }

      String n = name.trim().replaceAll("\\s+", "_");
      if (n.isEmpty()) {
         return "Give the kit a name";
      }

      JsonObject slots = new JsonObject();
      var inv = mc.player.getInventory();
      for (int i = 0; i <= 40; i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty()) {
            slots.add(String.valueOf(i), jsonOf(s));
         }
      }

      synchronized (ClientKits.class) {
         load();
         Kit old = KITS.get(n);
         Kit kit = new Kit(slots);
         kit.key = old == null ? -1 : old.key;
         KITS.put(n, kit);
         save();
      }

      return null;
   }

   /** The open ender chest as an ender kit. */
   public static String saveEnder(String name) {
      ChestMenu menu = EnderChest.openMenu();
      if (menu == null) {
         return "Open an ender chest to save it";
      }

      JsonObject slots = new JsonObject();
      for (int i = 0; i < 27; i++) {
         ItemStack s = menu.getSlot(i).getItem();
         if (!s.isEmpty()) {
            slots.add(String.valueOf(9 + i), jsonOf(s));
         }
      }

      synchronized (ClientKits.class) {
         load();
         ENDER.put(name.trim().replaceAll("\\s+", "_"), new Kit(slots));
         save();
      }

      return null;
   }

   // --- loading -----------------------------------------------------------------------------------------------

   /** Puts a kit on: null = done or on its way (creative switch), otherwise why not. */
   public static String loadKit(String name) {
      Kit kit = get(Kind.INVENTORY, name);
      if (kit == null) {
         return "No kit named '" + name + "'";
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.gameMode == null) {
         return "You are not in a world";
      }

      if (mc.player.getAbilities().instabuild) {
         String err = apply(kit);
         if (err == null) {
            toast("Equipped kit: " + name);
         }

         return err;
      }

      String blocked = switchToCreative();
      if (blocked != null) {
         return blocked;
      }

      pending = kit;
      pendingName = "Equipped kit: " + name;
      return null;
   }

   public static String loadEnder(String name) {
      Kit kit = get(Kind.ENDER, name);
      if (kit == null) {
         return "No ender chest kit named '" + name + "'";
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.gameMode == null) {
         return "You are not in a world";
      }

      if (EnderChest.openMenu() == null) {
         return "Open an ender chest first";
      }

      if (mc.player.getAbilities().instabuild) {
         String err = applyEnder(kit);
         if (err == null) {
            toast("Loaded ender chest kit: " + name);
         }

         return err;
      }

      String blocked = switchToCreative();
      if (blocked != null) {
         return blocked;
      }

      pendingEnder = kit;
      pendingName = "Loaded ender chest kit: " + name;
      return null;
   }

   private static String switchToCreative() {
      Minecraft mc = Minecraft.getInstance();
      if (state != State.IDLE) {
         return "Still putting the last kit on";
      }

      if (!autoCreative()) {
         return "Switch on 'Switch to creative', or go into creative, to load a kit";
      }

      if (mc.player.connection.getCommands().getRoot().getChild("gamemode") == null) {
         return "You aren't allowed to switch to creative here, so the kit can't be loaded";
      }

      before = mc.gameMode.getPlayerMode();
      state = State.SWITCHING;
      timer = 60;
      mc.player.connection.sendCommand("gamemode creative");
      return null;
   }

   /** Every client tick: kit keys, and the creative switch there and back. */
   public static void tick(Minecraft mc) {
      if (!on()) {
         return;
      }

      keys(mc);
      if (state == State.IDLE) {
         return;
      }

      if (mc.player == null) {
         reset();
         return;
      }

      if (state == State.SWITCHING) {
         if (mc.player.getAbilities().instabuild) {
            String err = pending != null ? apply(pending) : pendingEnder != null ? applyEnder(pendingEnder) : null;
            if (err != null) {
               toast(err);
            } else if (pendingName != null) {
               toast(pendingName);
            }

            pending = null;
            pendingEnder = null;
            pendingName = null;
            timer = 20;
            state = State.RESTORING;
         } else if (--timer <= 0) {
            toast("Couldn't switch to creative - the kit wasn't put on");
            reset();
         }
      } else if (state == State.RESTORING && --timer <= 0) {
         if (before != null && before != GameType.CREATIVE) {
            mc.player.connection.sendCommand("gamemode " + before.getName());
         }

         reset();
      }
   }

   private static void reset() {
      state = State.IDLE;
      before = null;
      pending = null;
      pendingEnder = null;
      pendingName = null;
      timer = 0;
   }

   /** A kit's key, pressed while no screen is open: that kit goes on. */
   private static void keys(Minecraft mc) {
      if (mc.player == null || mc.screen != null) {
         HELD.clear();
         return;
      }

      long window = mc.getWindow().handle();
      List<Map.Entry<String, Kit>> kits;
      synchronized (ClientKits.class) {
         load();
         kits = new ArrayList<>(KITS.entrySet());
      }

      for (var e : kits) {
         int key = e.getValue().key;
         if (key <= 0) {
            continue;
         }

         boolean down = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), key);
         if (down && HELD.add(key) && com.astra.KeyCombo.isClean(key)) {
            String err = loadKit(e.getKey());
            if (err != null) {
               toast(err);
            }
         } else if (!down) {
            HELD.remove(key);
         }
      }
   }

   private static String apply(Kit kit) {
      try {
         Minecraft mc = Minecraft.getInstance();
         var player = mc.player;
         var inv = player.getInventory();
         for (int slot = 0; slot <= 40; slot++) {
            inv.setItem(slot, stackAt(kit, slot));
         }

         var menu = player.inventoryMenu;
         for (int i = 0; i < menu.slots.size(); i++) {
            mc.gameMode.handleCreativeModeItemAdd(menu.slots.get(i).getItem(), i);
         }

         menu.broadcastChanges();
         return null;
      } catch (Exception e) {
         return "Couldn't put the kit on: " + e.getMessage();
      }
   }

   private static String applyEnder(Kit kit) {
      ChestMenu menu = EnderChest.openMenu();
      if (menu == null) {
         return "The ender chest was closed";
      }

      try {
         Minecraft mc = Minecraft.getInstance();
         var player = mc.player;
         ItemStack kept = player.getInventory().getItem(0).copy();
         for (int slot = 0; slot < 27; slot++) {
            ItemStack target = stackAt(kit, 9 + slot);
            if (ItemStack.matches(menu.getSlot(slot).getItem(), target)) {
               continue;
            }

            // the wanted stack into hotbar slot 1 (creative), then swapped into the chest slot
            stage(mc, target);
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.SWAP, player);
         }

         stage(mc, kept);
         return null;
      } catch (Exception e) {
         return "Couldn't fill the ender chest: " + e.getMessage();
      }
   }

   private static void stage(Minecraft mc, ItemStack stack) {
      mc.player.getInventory().setItem(0, stack.copy());
      mc.gameMode.handleCreativeModeItemAdd(stack.copy(), 36);
   }

   // --- sharing codes -----------------------------------------------------------------------------------------

   public static String copy(Kind kind, String name) {
      Kit kit = get(kind, name);
      if (kit == null) {
         return "No kit named '" + name + "'";
      }

      JsonObject root = new JsonObject();
      root.addProperty("v", 1);
      root.addProperty("kind", kind.id);
      root.addProperty("name", name);
      JsonObject items = new JsonObject();
      items.add("slots", kit.slots);
      root.add("items", items);
      Minecraft.getInstance().keyboardHandler.setClipboard(PREFIX + Base64.getEncoder().encodeToString(deflate(root.toString().getBytes(StandardCharsets.UTF_8))));
      return null;
   }

   /** A code from the clipboard as a new kit; returns the kit's name, or "!reason". */
   public static String paste() {
      String text = Minecraft.getInstance().keyboardHandler.getClipboard();
      int start = text == null ? -1 : text.indexOf(PREFIX);
      if (start < 0) {
         return "!Your clipboard has no Client Kits code";
      }

      StringBuilder b64 = new StringBuilder();
      for (int i = start + PREFIX.length(); i < text.length(); i++) {
         char c = text.charAt(i);
         if (Character.isLetterOrDigit(c) || c == '+' || c == '/' || c == '=') {
            b64.append(c);
         } else if (!Character.isWhitespace(c)) {
            break;
         }
      }

      try {
         JsonObject root = JsonParser.parseString(new String(inflate(Base64.getDecoder().decode(b64.toString())), StandardCharsets.UTF_8)).getAsJsonObject();
         Kind kind = "ender".equals(root.get("kind").getAsString()) ? Kind.ENDER : Kind.INVENTORY;
         JsonObject items = root.getAsJsonObject("items");
         JsonObject slots = items.has("slots") ? items.getAsJsonObject("slots") : items;
         String name = freeName(kind, root.has("name") ? root.get("name").getAsString() : "");
         synchronized (ClientKits.class) {
            (kind == Kind.INVENTORY ? KITS : ENDER).put(name, new Kit(slots));
            save();
         }

         return name;
      } catch (Exception e) {
         return "!That Client Kits code is broken";
      }
   }

   private static byte[] deflate(byte[] in) {
      Deflater d = new Deflater(9);
      try {
         d.setInput(in);
         d.finish();
         ByteArrayOutputStream out = new ByteArrayOutputStream();
         byte[] buf = new byte[1024];
         while (!d.finished()) {
            out.write(buf, 0, d.deflate(buf));
         }

         return out.toByteArray();
      } finally {
         d.end();
      }
   }

   private static byte[] inflate(byte[] in) throws DataFormatException {
      Inflater f = new Inflater();
      try {
         f.setInput(in);
         ByteArrayOutputStream out = new ByteArrayOutputStream();
         byte[] buf = new byte[1024];
         while (!f.finished()) {
            int n = f.inflate(buf);
            if (n == 0 && (f.needsInput() || f.needsDictionary())) {
               throw new DataFormatException("cut off");
            }

            out.write(buf, 0, n);
            if (out.size() > 1 << 20) {
               throw new DataFormatException("too big");
            }
         }

         return out.toByteArray();
      } finally {
         f.end();
      }
   }

   public static void toast(String text) {
      com.astra.Social.toast("Client Kits", text);
   }
}
