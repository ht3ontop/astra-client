package com.astra.studio.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import com.astra.studio.FriendsScreen;
import com.astra.studio.Safe;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class Friends {
   public static final int MAX_TEXT = 120;
   private static final long OPEN = 5000L;
   private static final long LIVE = 300000L;
   private static final long NORMAL = 60000L;
   private static final long SHOW = 7000L;
   private static final long UNKNOWN_WAIT = 600000L;
   private static final int KEEP = 200;
   private static KeyMapping key;
   private static List<Friends.Person> friends = List.of();
   private static List<Friends.Person> asking = List.of();
   private static List<Friends.Person> asked = List.of();
   private static List<Friends.Person> blocked = List.of();
   private static final Map<UUID, List<Friends.Msg>> CHATS = new HashMap<>();
   private static final List<Friends.Toast> TOASTS = new ArrayList<>();
   private static final Set<UUID> ASKING_SEEN = new HashSet<>();
   private static UUID account;
   private static long last;
   private static long askedAt;
   private static long waitUntil;
   private static boolean busy;
   private static boolean loaded;
   private static boolean loadedMsgs;
   private static boolean test;
   private static String error = "";
   private static volatile boolean kick;
   private static int changes;
   private static int ticks;

   private Friends() {
   }

   public static void register(Category category) {
      key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.friends", Type.KEYSYM, com.astra.compat.Keys.NONE, category));
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "friend_messages"), (ctx, tick) -> Safe.run("Friends HUD", () -> render(ctx)));
   }

   static void hint() {
      kick = true;
   }

   public static void tick(Minecraft mc) {
      while (key != null && com.astra.KeyCombo.consumeClick(key)) {
         if (mc.screen == null && AccessControl.isAllowed()) {
            mc.setScreen(new FriendsScreen(null));
         }
      }

      if (!test && ++ticks % 10 == 0) {
         UUID me = mc.getUser().getProfileId();
         if (me == null ? account != null : !me.equals(account)) {
            account = me;
            clear();
         }

         boolean open = mc.screen instanceof FriendsScreen;
         if (OnlineCosmetics.enabled() && OnlineCosmetics.sessionToken() != null && (open || OnlineCosmetics.connected())) {
            long now = Util.getMillis();
            long gap = open ? 5000L : (LiveEmotes.open() ? 300000L : 60000L);
            if (!busy && now >= waitUntil && (kick || askedAt == 0L || now - askedAt >= gap)) {
               kick = false;
               refresh();
            }
         }
      }
   }

   private static void clear() {
      friends = asking = asked = blocked = List.of();
      CHATS.clear();
      TOASTS.clear();
      ASKING_SEEN.clear();
      waitUntil = 0L;
      askedAt = 0L;
      last = 0L;
      loadedMsgs = false;
      loaded = false;
      busy = false;
      error = "";
      changes++;
   }

   private static void refresh() {
      busy = true;
      askedAt = Util.getMillis();
      UUID me = account;
      ask("GET", "/v1/friends", null, me, r -> {
         people(r);
         ask("GET", "/v1/msgs?since=" + last, null, me, m -> {
            messages(m);
            busy = false;
         }, e -> busy = false);
      }, e -> busy = false);
   }

   private static void ask(String method, String path, JsonObject body, UUID me, Consumer<JsonObject> ok, Consumer<String> bad) {
      Minecraft mc = Minecraft.getInstance();
      OnlineCosmetics.ask(method, path, body == null ? null : body.toString(), (r, err) -> mc.execute(() -> {
         if (me == null || !me.equals(account)) {
            bad.accept("off");
         } else if (r != null) {
            error = "";

            try {
               ok.accept(r);
            } catch (RuntimeException var7) {
               OnlineCosmetics.LOGGER.info("Freunde: Antwort nicht lesbar ({})", var7.toString());
               bad.accept("?");
            }
         } else {
            String why = err == null ? "off" : err.replaceFirst(" \\(HTTP.*", "");
            if (why.equals("not_found")) {
               waitUntil = Util.getMillis() + 600000L;
            }

            if (method.equals("GET")) {
               error = why;
            }

            bad.accept(why);
         }
      }));
   }

   private static List<Friends.Person> list(JsonObject r, String k) {
      List<Friends.Person> out = new ArrayList<>();

      for (JsonElement e : r.has(k) && r.get(k).isJsonArray() ? r.getAsJsonArray(k) : new JsonArray()) {
         JsonObject o = e.getAsJsonObject();
         String u = o.get("u").getAsString();
         String n = o.get("n").getAsString();
         if (u.matches("[0-9a-f]{32}")) {
            out.add(new Friends.Person(OnlineCosmetics.fromHex(u), n.matches("[A-Za-z0-9_]{1,16}") ? n : "?", o.has("on") && o.get("on").getAsInt() == 1));
         }
      }

      out.sort((x, y) -> Boolean.compare(y.online(), x.online()));
      return List.copyOf(out);
   }

   private static void people(JsonObject r) {
      friends = list(r, "f");
      asking = list(r, "i");
      asked = list(r, "o");
      blocked = list(r, "b");

      for (Friends.Person p : asking) {
         if (ASKING_SEEN.add(p.id())) {
            toast(p.name(), Lang.t("wants to be your friend", "möchte mit dir befreundet sein"));
         }
      }

      ASKING_SEEN.removeIf(id -> asking.stream().noneMatch(px -> px.id().equals(id)));
      CHATS.keySet().removeIf(id -> friend(id) == null);
      loaded = true;
      changes++;
   }

   private static void messages(JsonObject r) {
      if (r.has("m")) {
         List<String[]> fresh = new ArrayList<>();

         for (JsonElement e : r.getAsJsonArray("m")) {
            JsonObject o = e.getAsJsonObject();
            UUID id = OnlineCosmetics.fromHex(o.get("u").getAsString());
            Friends.Msg m = new Friends.Msg(o.get("i").getAsLong(), o.get("y").getAsInt() == 1, o.get("x").getAsString(), o.get("t").getAsLong());
            last = Math.max(last, m.id());
            Friends.Person p = friend(id);
            if (p != null && add(id, m) && !m.mine() && m.id() > read(id) && !(Minecraft.getInstance().screen instanceof FriendsScreen s && s.shows(id))) {
               fresh.add(new String[]{p.name(), m.text()});
            }
         }

         if (!loadedMsgs && fresh.size() > 2) {
            toast(Lang.t("Messages", "Nachrichten"), Lang.t(fresh.size() + " new messages from friends", fresh.size() + " neue Nachrichten von Freunden"));
         } else {
            for (String[] f : fresh) {
               toast(f[0], f[1]);
            }
         }

         loadedMsgs = true;
      }
   }

   private static boolean add(UUID id, Friends.Msg m) {
      List<Friends.Msg> l = CHATS.computeIfAbsent(id, k -> new ArrayList<>());

      for (Friends.Msg x : l) {
         if (x.id() == m.id()) {
            return false;
         }
      }

      l.add(m);
      l.sort((xx, y) -> Long.compare(xx.id(), y.id()));

      while (l.size() > 200) {
         l.remove(0);
      }

      changes++;
      return true;
   }

   public static List<Friends.Person> friends() {
      return friends;
   }

   public static List<Friends.Person> asking() {
      return asking;
   }

   public static List<Friends.Person> asked() {
      return asked;
   }

   public static List<Friends.Person> blocked() {
      return blocked;
   }

   public static List<Friends.Msg> chat(UUID id) {
      return CHATS.getOrDefault(id, List.of());
   }

   public static Friends.Person friend(UUID id) {
      for (Friends.Person p : friends) {
         if (p.id().equals(id)) {
            return p;
         }
      }

      return null;
   }

   public static boolean loaded() {
      return loaded;
   }

   public static int changes() {
      return changes;
   }

   public static String keyName() {
      return key == null ? "J" : key.getTranslatedKeyMessage().getString();
   }

   private static long read(UUID id) {
      return ModConfig.get().friendsRead.getOrDefault(OnlineCosmetics.hex(id), 0L);
   }

   public static int unread(UUID id) {
      int n = 0;
      long r = read(id);

      for (Friends.Msg m : chat(id)) {
         if (!m.mine() && m.id() > r) {
            n++;
         }
      }

      return n;
   }

   public static int news() {
      int n = asking.size();

      for (Friends.Person p : friends) {
         n += unread(p.id());
      }

      return n;
   }

   public static void seen(UUID id) {
      if (unread(id) != 0) {
         List<Friends.Msg> l = chat(id);
         ModConfig c = ModConfig.get();
         c.friendsRead.put(OnlineCosmetics.hex(id), l.get(l.size() - 1).id());
         c.save();
      }
   }

   public static String problem() {
      if (!test && !OnlineCosmetics.enabled()) {
         return Lang.t("Online features are off (Settings - Cosmetics).", "Online ist aus (Einstellungen - Cosmetics).");
      } else if (!test && OnlineCosmetics.sessionToken() == null) {
         return Lang.t("Not connected yet. Join a world or server first.", "Noch nicht verbunden. Geh erst in eine Welt oder auf einen Server.");
      } else {
         return error.isEmpty() ? "" : text(error);
      }
   }

   public static String text(String err) {
      return switch (err) {
         case "unknown" -> Lang.t("Nobody with the mod has this name.", "Niemand mit der Mod heißt so.");
         case "name" -> Lang.t("This is not a Minecraft name.", "Das ist kein Minecraft-Name.");
         case "self" -> Lang.t("That's you.", "Das bist du selbst.");
         case "full" -> Lang.t("You have too many friends (100).", "Du hast schon 100 Freunde.");
         case "busy" -> Lang.t("This person has too many open requests.", "Diese Person hat zu viele offene Anfragen.");
         case "slow" -> Lang.t("Too fast - wait a moment.", "Zu schnell - warte kurz.");
         case "friend" -> Lang.t("You are not friends anymore.", "Ihr seid nicht mehr befreundet.");
         case "input" -> Lang.t("This text can't be sent.", "Dieser Text geht nicht.");
         case "not_found" -> Lang.t("The server can't do this yet.", "Der Server kann das noch nicht.");
         case "banned" -> Lang.t("This account is banned.", "Dieses Konto ist gesperrt.");
         default -> Lang.t("The server can't be reached right now.", "Der Server ist gerade nicht erreichbar.");
      };
   }

   public static void act(String what, UUID id, Consumer<String> done) {
      JsonObject b = new JsonObject();
      b.addProperty("do", what);
      b.addProperty("u", OnlineCosmetics.hex(id));
      change(b, done);
   }

   public static void add(String name, Consumer<String> done) {
      JsonObject b = new JsonObject();
      b.addProperty("do", "add");
      b.addProperty("n", name);
      change(b, done);
   }

   private static void change(JsonObject b, Consumer<String> done) {
      ask("POST", "/v1/friends", b, account, r -> {
         people(r);
         done.accept("");
      }, e -> done.accept(text(e)));
   }

   public static void send(UUID to, String text, Consumer<String> done) {
      JsonObject b = new JsonObject();
      b.addProperty("u", OnlineCosmetics.hex(to));
      b.addProperty("x", text);
      ask("POST", "/v1/msgs", b, account, r -> {
         add(to, new Friends.Msg(r.get("i").getAsLong(), true, r.get("x").getAsString(), r.get("t").getAsLong()));
         done.accept("");
      }, e -> done.accept(text(e)));
   }

   private static void toast(String title, String text) {
      if (ModConfig.get().friendNotes || test) {
         if (TOASTS.size() >= 3) {
            TOASTS.remove(0);
         }

         TOASTS.add(new Friends.Toast(title, text, Util.getMillis()));
      }
   }

   private static void render(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      long now = Util.getMillis();
      TOASTS.removeIf(tx -> now - tx.at() > 7000L);
      if (mc.screen instanceof FriendsScreen) {
         TOASTS.clear();
      }

      if (!TOASTS.isEmpty() && AccessControl.isAllowed()) {
         String reply = Lang.t("Reply: ", "Antworten: ") + keyName();
         int y = 6;
         int rw = Math.round(mc.font.width(reply) * 0.75F);

         for (Friends.Toast t : TOASTS) {
            float age = (float)(now - t.at()) / 1000.0F;
            float left = 7.0F - age;
            float in = Math.max(0.0F, Math.min(1.0F, Math.min(age / 0.25F, left / 0.35F)));
            in = 1.0F - (1.0F - in) * (1.0F - in);
            String text = Theme.ellipsize(mc.font, t.text(), 200);
            int w = Math.max(mc.font.width(text), mc.font.width(t.title()) + 14 + rw) + 16;
            int x = Math.round(6.0F - (w + 10) * (1.0F - in));
            Theme.round(ctx, x, y, x + w, y + 27, -434890976);
            ctx.fill(x, y + 4, x + 2, y + 23, -10493830);
            ctx.drawString(mc.font, t.title(), x + 8, y + 4, -1, true);
            Theme.smallText(ctx, mc.font, reply, x + w - 8 - rw, y + 5, -7629913, 0.75F, false);
            ctx.drawString(mc.font, text, x + 8, y + 15, -2762010, false);
            y += 30;
         }
      }
   }

   public static void forTest(String people, String msgs) {
      test = people != null;
      clear();
      if (test) {
         people(JsonParser.parseString(people).getAsJsonObject());
         messages(JsonParser.parseString(msgs).getAsJsonObject());
      }
   }

   public static void moreForTest(String msgs) {
      messages(JsonParser.parseString(msgs).getAsJsonObject());
   }

   public record Msg(long id, boolean mine, String text, long at) {
   }

   public record Person(UUID id, String name, boolean online) {
   }

   private record Toast(String title, String text, long at) {
   }
}
