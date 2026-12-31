package com.astra;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * InvSee Summary and Player Totem Counter.
 * <p>Summary: after /invsee (typed or by the InvSee key) a list left of the inventory counts the
 * items you picked (totems, crystals, gapples by default).
 * <p>Totem Counter: every few seconds Astra runs /invsee on the player you look at (or the nearest),
 * reads the inventory without ever showing it, closes it again and shows their totems above the
 * nametag. Needs the /invsee permission on the server, like the command itself.
 */
public final class InvSee {
   public static final int MAX_ITEMS = 64;
   private static final Pattern CMD = Pattern.compile("^/?invsee\\s+([A-Za-z0-9_]{2,16})\\b", Pattern.CASE_INSENSITIVE);
   private static final long OPEN_WINDOW_MS = 2500L;
   /** Totem counts older than this aren't shown any more. */
   private static final long FRESH_MS = 60_000L;

   /** Name of the last /invsee and when it was sent (typed or by the key). */
   private static volatile String lastName;
   private static volatile long lastAt;
   /** Which open screen shows whose inventory. */
   private static final Map<Screen, String> SCREENS = new WeakHashMap<>();

   // --- silent /invsee (Totem Counter) ---
   private static volatile String silentName;
   private static volatile long silentAt;
   private static volatile int silentContainer = -1;
   private static boolean sending;
   private static long nextScoutAt;
   /** A player who just popped a totem: looked up next, right away. */
   private static volatile String popped;
   private static final Map<String, long[]> TOTEMS = new ConcurrentHashMap<>();

   private InvSee() {
   }

   public static void register() {
      net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(InvSee::onCommand);
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (!(screen instanceof AbstractContainerScreen<?> acs)) {
            return;
         }

         String name = lastName != null && System.currentTimeMillis() - lastAt < OPEN_WINDOW_MS ? lastName : null;
         if (name != null) {
            SCREENS.put(screen, name);
            lastName = null;
         }

         ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(acs, ctx));
         // More items than fit: the mouse wheel over the card scrolls it.
         net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.afterMouseScroll(screen).register((s, mx, my, hor, v, consumed) -> {
            int[] card = CARD.get(s);
            if (card != null && mx >= card[0] && mx < card[0] + card[2] && my >= card[1] && my < card[1] + card[3]) {
               SCROLL.merge(s, v > 0 ? -1 : 1, Integer::sum);
            }

            return true;
         });
      });
   }

   /** Every /invsee you send (typed in chat or from the InvSee key) — not Astra's own silent ones. */
   public static void onCommand(String command) {
      if (sending) {
         return;
      }

      Matcher m = CMD.matcher(command.trim());
      if (m.find()) {
         lastName = m.group(1);
         lastAt = System.currentTimeMillis();
         // You want to see this one: don't swallow it.
         silentName = null;
         silentContainer = -1;
      }
   }

   // --- settings helpers -------------------------------------------------------------------------

   public static List<Item> items() {
      List<Item> out = new ArrayList<>();
      for (String id : Effects.invseeItems.split(",")) {
         Item item = item(id.trim());
         if (item != null && item != Items.AIR && !out.contains(item)) {
            out.add(item);
         }
      }

      return out;
   }

   private static Item item(String id) {
      try {
         return id.isEmpty() ? null : BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
      } catch (Exception e) {
         return null;
      }
   }

   public static String id(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).toString();
   }

   public static boolean addItem(Item item) {
      List<Item> now = items();
      if (now.contains(item) || now.size() >= MAX_ITEMS) {
         return false;
      }

      now.add(item);
      store(now);
      return true;
   }

   public static void removeItem(Item item) {
      List<Item> now = items();
      now.remove(item);
      store(now);
   }

   private static void store(List<Item> list) {
      Effects.invseeItems = String.join(",", list.stream().map(InvSee::id).toList());
      Effects.save();
   }

   // --- counting ---------------------------------------------------------------------------------

   /** item -> count in the other side of a menu (never your own inventory). */
   public static Map<Item, Integer> count(AbstractContainerMenu menu, List<Item> wanted) {
      Map<Item, Integer> out = new LinkedHashMap<>();
      wanted.forEach(i -> out.put(i, 0));
      for (Slot slot : menu.slots) {
         if (slot.container instanceof Inventory) {
            continue;
         }

         ItemStack s = slot.getItem();
         if (!s.isEmpty() && out.containsKey(s.getItem())) {
            out.merge(s.getItem(), s.getCount(), Integer::sum);
         }
      }

      return out;
   }

   // --- the summary list -------------------------------------------------------------------------

   /** Every armour piece, head to feet, best material first (shown with its durability). */
   private static final List<Item> NETHERITE_ARMOR = List.of(
      Items.NETHERITE_HELMET, Items.DIAMOND_HELMET, Items.IRON_HELMET, Items.CHAINMAIL_HELMET, Items.GOLDEN_HELMET, Items.LEATHER_HELMET, Items.TURTLE_HELMET,
      Items.NETHERITE_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.IRON_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.LEATHER_CHESTPLATE, Items.ELYTRA,
      Items.NETHERITE_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.IRON_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.LEATHER_LEGGINGS,
      Items.NETHERITE_BOOTS, Items.DIAMOND_BOOTS, Items.IRON_BOOTS, Items.CHAINMAIL_BOOTS, Items.GOLDEN_BOOTS, Items.LEATHER_BOOTS);
   /** The card's place on each screen (for the mouse wheel) and how far it is scrolled. */
   private static final Map<net.minecraft.client.gui.screens.Screen, int[]> CARD = new java.util.WeakHashMap<>();
   private static final Map<net.minecraft.client.gui.screens.Screen, Integer> SCROLL = new java.util.WeakHashMap<>();

   /** Armour pieces in the other inventory (Show armor durability), at most 8. */
   static List<Item> armourIn(AbstractContainerMenu menu) {
      java.util.Set<Item> have = new java.util.HashSet<>();
      for (Slot slot : menu.slots) {
         if (!(slot.container instanceof Inventory) && !slot.getItem().isEmpty() && slot.getItem().isDamageableItem()) {
            have.add(slot.getItem().getItem());
         }
      }

      return NETHERITE_ARMOR.stream().filter(have::contains).limit(8).toList();
   }

   /** Durability left (0..1) of the most worn piece of this item on the other side of the menu, or -1. */
   static float durability(AbstractContainerMenu menu, Item item) {
      float worst = -1.0F;
      for (Slot slot : menu.slots) {
         if (slot.container instanceof Inventory) {
            continue;
         }

         ItemStack s = slot.getItem();
         if (s.getItem() == item && s.isDamageableItem()) {
            float left = 1.0F - s.getDamageValue() / (float)Math.max(1, s.getMaxDamage());
            worst = worst < 0.0F ? left : Math.min(worst, left);
         }
      }

      return worst;
   }

   public static List<Item> armourForTest(AbstractContainerMenu menu) {
      return armourIn(menu);
   }

   public static float durabilityForTest(AbstractContainerMenu menu, Item item) {
      return durability(menu, item);
   }

   static int durabilityColour(float left) {
      return left > 0.6F ? 0xFF6EE08A : left > 0.3F ? 0xFFFFD25C : 0xFFFF5A5A;
   }

   /**
    * The summary as an Astra glass card left of the inventory: their head and name, every picked item
    * with a big count, and picked netherite armor as icons with the durability left.
    */
   private static void render(AbstractContainerScreen<?> screen, GuiGraphics ctx) {
      if (!Effects.invseeSummary || !Ranks.friend("InvSee Summary")) {
         return;
      }

      String name = SCREENS.get(screen);
      if (name == null && !Effects.invseeEveryChest) {
         return;
      }

      List<Item> picked = items();
      if (picked.isEmpty()) {
         return;
      }

      AbstractContainerMenu menu = screen.getMenu();
      Map<Item, Integer> counts = count(menu, picked);
      // Only what they actually have. Show armor durability: their armour gets its own rows (every material).
      boolean showArmour = Effects.invseeArmor;
      List<Item> armor = showArmour ? armourIn(menu) : List.of();
      List<Item> wanted = picked.stream().filter(it -> counts.get(it) > 0 && !(showArmour && NETHERITE_ARMOR.contains(it))).toList();
      if (wanted.isEmpty() && armor.isEmpty()) {
         return;
      }

      var font = Minecraft.getInstance().font;
      int rowH = 20;
      if (!((Object)screen instanceof com.astra.mixin.MouseTweaksScreenAccessor pos)) {
         return;
      }

      int room = pos.mousetweaks$getLeftPos() - 16;
      boolean names = Effects.invseeNames;
      int w = 92;
      if (names) {
         for (Item i : wanted) {
            w = Math.max(w, 28 + font.width(new ItemStack(i).getHoverName()) + 14 + Math.round(font.width(String.valueOf(counts.get(i))) * 1.25F) + 10);
         }
      }

      if (!names || w > room) {
         // No room for names left of the inventory (small window): icon and count only.
         names = false;
         w = 92;
      }

      int armorRows = (armor.size() + 3) / 4;
      w = Math.max(w, Math.min(4, armor.size()) * 24 + 14);
      String title = name != null ? name : screen.getTitle().getString();
      int headH = 22;
      int armorH = armor.isEmpty() ? 0 : 14 + 32 * armorRows;
      int y = Math.max(4, pos.mousetweaks$getTopPos());
      // As many item rows as fit on the screen; the rest scrolls (mouse wheel over the card).
      int fit = Math.max(3, (screen.height - 4 - y - headH - 4 - armorH - 6) / rowH);
      int shownRows = Math.min(wanted.size(), fit);
      int maxScroll = Math.max(0, wanted.size() - shownRows);
      int scroll = Math.max(0, Math.min(maxScroll, SCROLL.getOrDefault(screen, 0)));
      SCROLL.put(screen, scroll);
      int h = headH + 4 + shownRows * rowH + armorH + 6;
      int x = Math.max(4, pos.mousetweaks$getLeftPos() - w - 10);
      CARD.put(screen, new int[]{x, y, w, h});
      int alpha = Math.max(0, Math.min(100, Effects.invseeBackground)) * 255 / 100;
      int accent = MenuTheme.accent() | 0xFF000000;
      // card
      MenuTheme.roundR(ctx, x, y, w, h, 6, alpha << 24 | 0x12101A);
      MenuTheme.outlineR(ctx, x, y, w, h, 6, (accent & 0xFFFFFF) | 0x80000000);
      // head + name
      if (name != null) {
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, x + 6.0F, y + 5.0F);
         com.astra.compat.Gui.scale(ctx, 1.5F, 1.5F);
         ctx.drawString(font, net.minecraft.network.chat.Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(
            com.astra.MiniMods.headProfile(name), true)), 0, 0, 0xFFFFFFFF, false);
         com.astra.compat.Gui.pop(ctx);
      }

      int tx = name != null ? x + 23 : x + 7;
      ctx.drawString(font, net.minecraft.network.chat.Component.literal(font.plainSubstrByWidth(title, x + w - tx - 6)).withStyle(net.minecraft.ChatFormatting.BOLD), tx, y + 8, 0xFFFFFFFF, false);
      ctx.fill(x + 6, y + headH, x + w - 6, y + headH + 1, (accent & 0xFFFFFF) | 0x90000000);
      // items
      int ry = y + headH + 4;
      if (maxScroll > 0) {
         // scroll bar on the right edge of the item rows
         int trackH = shownRows * rowH - 4;
         int barH = Math.max(8, trackH * shownRows / wanted.size());
         int barY = ry + 2 + (trackH - barH) * scroll / maxScroll;
         ctx.fill(x + w - 3, ry + 2, x + w - 2, ry + 2 + trackH, 0x30FFFFFF);
         ctx.fill(x + w - 4, barY, x + w - 1, barY + barH, (accent & 0xFFFFFF) | 0xC0000000);
      }

      for (Item i : wanted.subList(scroll, scroll + shownRows)) {
         int n = counts.get(i);
         ItemStack stack = new ItemStack(i);
         ctx.renderItem(stack, x + 6, ry + 1);
         if (names) {
            ctx.drawString(font, stack.getHoverName(), x + 27, ry + 6, 0xFFC9C5D6, false);
         }

         String c = String.valueOf(n);
         int cw = Math.round(font.width(c) * 1.25F);
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, x + w - 8 - cw, ry + 5.0F);
         com.astra.compat.Gui.scale(ctx, 1.25F, 1.25F);
         ctx.drawString(font, net.minecraft.network.chat.Component.literal(c).withStyle(net.minecraft.ChatFormatting.BOLD), 0, 0, 0xFFFFE08A, true);
         com.astra.compat.Gui.pop(ctx);
         ry += rowH;
      }

      // netherite armor: icons in a row, durability left under each
      if (!armor.isEmpty()) {
         ctx.fill(x + 6, ry + 5, x + w - 6, ry + 6, 0x30FFFFFF);
         String label = "Armor";
         int lw = font.width(label) + 6;
         ctx.fill(x + 8, ry + 1, x + 8 + lw, ry + 10, alpha << 24 | 0x12101A);
         ctx.drawString(font, label, x + 11, ry + 2, 0xFF9A96AA, false);
         ry += 14;
         // four per row: netherite in one, diamond in the next
         for (int k = 0; k < armor.size(); k++) {
            Item i = armor.get(k);
            int inRow = Math.min(4, armor.size() - k / 4 * 4);
            int ax = x + (w - inRow * 24) / 2 + (k % 4) * 24;
            if (k > 0 && k % 4 == 0) {
               ry += 32;
            }

            float left = durability(menu, i);
            ctx.renderItem(new ItemStack(i), ax + 4, ry);
            // the durability as a bar (like in the inventory) and the percent under it
            if (left >= 0.0F) {
               ctx.fill(ax + 3, ry + 17, ax + 21, ry + 19, 0xFF000000);
               ctx.fill(ax + 3, ry + 17, ax + 3 + Math.max(1, Math.round(18 * left)), ry + 18, durabilityColour(left));
            }

            String pct = left < 0.0F ? "-" : Math.round(left * 100.0F) + "%";
            ctx.drawString(font, pct, ax + 12 - font.width(pct) / 2, ry + 21, left < 0.0F ? 0xFF9A96AA : durabilityColour(left), true);
         }
      }
   }

   // --- Player Totem Counter -----------------------------------------------------------------------

   /** Every tick: runs the next silent /invsee when it's time. */
   public static void tick(Minecraft c) {
      long now = System.currentTimeMillis();
      if (silentName != null && now - silentAt > OPEN_WINDOW_MS) {
         silentName = null; // no answer (no permission, player gone): try someone else next time
         silentContainer = -1;
      }

      if (!Effects.totemScout || !Ranks.friend("Player Totem Counter") || c.player == null || c.getConnection() == null || !serverHasInvsee(c)
         || c.screen != null || c.player.containerMenu != c.player.inventoryMenu || silentName != null || now < nextScoutAt) {
         return;
      }

      Player target = target(c);
      if (target == null) {
         return;
      }

      nextScoutAt = now + Math.max(1, Effects.totemScoutSeconds) * 1000L;
      lastScoutAt = now;
      silentName = target.getGameProfile().name();
      silentAt = now;
      sending = true;
      try {
         c.getConnection().sendCommand("invsee " + silentName);
      } finally {
         sending = false;
      }
   }

   /** On the Totem Counter's exclude list (friends, teammates…). */
   public static boolean excluded(String name) {
      if (name == null || Effects.totemScoutExclude.isBlank()) {
         return false;
      }

      for (String n : Effects.totemScoutExclude.split(",")) {
         if (n.trim().equalsIgnoreCase(name)) {
            return true;
         }
      }

      return false;
   }

   /** Adds or removes a name on the exclude list; returns true when it's excluded now. */
   public static boolean toggleExcluded(String name) {
      java.util.List<String> list = new java.util.ArrayList<>();
      for (String n : Effects.totemScoutExclude.split(",")) {
         if (!n.isBlank()) {
            list.add(n.trim());
         }
      }

      boolean was = list.removeIf(n -> n.equalsIgnoreCase(name));
      if (!was) {
         list.add(name);
         TOTEMS.remove(name.toLowerCase(Locale.ROOT));
      }

      Effects.totemScoutExclude = String.join(", ", list);
      Effects.save();
      return !was;
   }

   /** Someone popped a totem: look them up again at once (if we're already counting their totems). */
   public static void onPop(Player p) {
      Minecraft c = Minecraft.getInstance();
      if (!Effects.totemScout || p == c.player || excluded(p.getGameProfile().name())) {
         return;
      }

      popped = p.getGameProfile().name();
      // Show it at once: the pop used one up (the next /invsee confirms the real number).
      long[] t = TOTEMS.get(popped.toLowerCase(Locale.ROOT));
      if (t != null && t[0] > 0) {
         TOTEMS.put(popped.toLowerCase(Locale.ROOT), new long[]{t[0] - 1, System.currentTimeMillis()});
      }
      // At most one command every 0.6 s, even in a pop-heavy fight (the server kicks for command spam).
      nextScoutAt = Math.min(nextScoutAt, Math.max(System.currentTimeMillis(), lastScoutAt + 600L));
   }

   private static long lastScoutAt;

   /** The server lets you use /invsee: it's in the command list the server sent (only commands you may run are). */
   public static boolean serverHasInvsee(Minecraft c) {
      try {
         return c.getConnection() != null && c.getConnection().getCommands().getRoot().getChild("invsee") != null;
      } catch (Exception e) {
         return false;
      }
   }

   /** The player who just popped, else the one you look at, else the nearest one (within 32 blocks) whose count is oldest. */
   private static Player target(Minecraft c) {
      // (players on the exclude list are never looked up)
      String pop = popped;
      popped = null;
      if (pop != null) {
         for (Player p : c.level.players()) {
            if (p != c.player && p.getGameProfile().name().equals(pop) && p.distanceToSqr(c.player) <= 64 * 64) {
               return p;
            }
         }
      }

      if (c.crosshairPickEntity instanceof Player p && p != c.player && fresh(p) < 0.5F && !excluded(p.getGameProfile().name())) {
         return p;
      }

      Player best = null;
      long oldest = Long.MAX_VALUE;
      for (Player p : c.level.players()) {
         if (p == c.player || p.distanceToSqr(c.player) > 32 * 32 || p.isSpectator() || excluded(p.getGameProfile().name())) {
            continue;
         }

         long[] t = TOTEMS.get(p.getGameProfile().name().toLowerCase(Locale.ROOT));
         long at = t == null ? 0L : t[1];
         if (at < oldest) {
            oldest = at;
            best = p;
         }
      }

      return best;
   }

   /** How old a player's count is, 0 (just now) .. 1 (stale). */
   private static float fresh(Player p) {
      long[] t = TOTEMS.get(p.getGameProfile().name().toLowerCase(Locale.ROOT));
      return t == null ? 1.0F : Math.min(1.0F, (System.currentTimeMillis() - t[1]) / (float)(Effects.totemScoutSeconds * 1000L));
   }

   /**
    * Called by the open-screen packet: true = this is Astra's silent /invsee, don't show it. Only a
    * window named after the player (or one that came back within 1.5 s while you didn't right-click
    * anything) counts, so a chest you open yourself is never swallowed.
    */
   public static boolean swallowOpen(int containerId, String title) {
      String name = silentName;
      if (name == null) {
         return false;
      }

      boolean named = title != null && title.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT));
      boolean quick = System.currentTimeMillis() - silentAt < 1500L && !Minecraft.getInstance().options.keyUse.isDown();
      if (!named && !quick) {
         return false;
      }

      silentContainer = containerId;
      return true;
   }

   public static int silentContainer() {
      return silentContainer;
   }

   /** The silent /invsee's contents have arrived: count the totems and close it again. */
   public static void silentContents(Minecraft c, AbstractContainerMenu menu) {
      String name = silentName;
      silentName = null;
      silentContainer = -1;
      if (name != null) {
         int totems = count(menu, List.of(Items.TOTEM_OF_UNDYING)).get(Items.TOTEM_OF_UNDYING);
         TOTEMS.put(name.toLowerCase(Locale.ROOT), new long[]{totems, System.currentTimeMillis()});
      }

      // Not closeContainer(): that also closes whatever screen you opened in the meantime.
      int id = menu.containerId;
      if (c.getConnection() != null) {
         c.getConnection().send(new net.minecraft.network.protocol.game.ServerboundContainerClosePacket(id));
      }

      if (c.player.containerMenu == menu) {
         c.player.containerMenu = c.player.inventoryMenu;
      }
   }

   /** Player Totem Counter HUD: everyone with a fresh count, their totems and pops. Movable in the HUD editor. */
   public static void renderHud(GuiGraphics ctx, Minecraft c) {
      if (!Effects.totemScout || !Effects.totemScoutHud || !Ranks.friend("Player Totem Counter") || c.level == null) {
         return;
      }

      long now = System.currentTimeMillis();
      List<String> lines = new java.util.ArrayList<>();
      List<Integer> colours = new java.util.ArrayList<>();
      for (Player p : c.level.players()) {
         if (p == c.player) {
            continue;
         }

         String name = p.getGameProfile().name();
         long[] t = excluded(name) ? null : TOTEMS.get(name.toLowerCase(Locale.ROOT));
         if (t == null || now - t[1] > FRESH_MS) {
            continue;
         }

         int n = (int)t[0];
         int pops = CombatTracker.pops(p.getUUID());
         lines.add(name + "  " + n + " totem" + (n == 1 ? "" : "s") + (pops > 0 ? " · " + pops + " pop" + (pops == 1 ? "" : "s") : ""));
         colours.add(n == 0 ? 0xFFFF5555 : n <= 3 ? 0xFFFFAA00 : 0xFF55FF55);
      }

      var font = c.font;
      String head = "Totems";
      int w = font.width(head) + 26;
      for (String l : lines) {
         w = Math.max(w, font.width(l) + 8);
      }

      int h = 14 + lines.size() * 11;
      int[] at = HudLayout.place("playertotems", ctx, w, h, ctx.guiWidth() - w - 4, ctx.guiHeight() / 2 - h / 2);
      int x = at[0];
      int y = at[1];
      ctx.fill(x, y, x + w, y + h, 0x60000000);
      ctx.renderItem(new net.minecraft.world.item.ItemStack(Items.TOTEM_OF_UNDYING), x + 1, y - 2);
      ctx.drawString(font, head, x + 19, y + 3, 0xFFFFFFFF, true);
      for (int i = 0; i < lines.size(); i++) {
         ctx.drawString(font, lines.get(i), x + 4, y + 14 + i * 11, colours.get(i), true);
      }
   }

   /** The line above a player's nametag, or null. */
   public static Component nametagLine(Player p) {
      if (!Effects.totemScout || !Ranks.friend("Player Totem Counter")) {
         return null;
      }

      long[] t = excluded(p.getGameProfile().name()) ? null : TOTEMS.get(p.getGameProfile().name().toLowerCase(Locale.ROOT));
      if (t == null || System.currentTimeMillis() - t[1] > FRESH_MS) {
         return null;
      }

      int n = (int)t[0];
      Component icon = Component.object(new net.minecraft.network.chat.contents.objects.AtlasSprite(
         net.minecraft.data.AtlasIds.ITEMS, Identifier.withDefaultNamespace("item/totem_of_undying")));
      int col = n == 0 ? 0xFF5555 : n <= 3 ? 0xFFAA00 : 0x55FF55;
      return Component.empty().append(icon).append(Component.literal(" " + n).withStyle(s -> s.withColor(col).withBold(true)));
   }

   /** Gametest: pretend a silent /invsee told us this. */
   public static void setForTest(String name, int totems) {
      TOTEMS.put(name.toLowerCase(Locale.ROOT), new long[]{totems, System.currentTimeMillis()});
   }
}
