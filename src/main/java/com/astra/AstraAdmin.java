package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

/**
 * Astra admin commands, for accounts with the admin or owner role:
 * {@code /astra announce <text>}, {@code online}, {@code survey [list|start <id>|stop|new <question>]},
 * {@code dm <player> <text>}, {@code tokens <player> <amount>}, {@code plus <player> <days>}, {@code confirm}.
 * Hiding them from everyone else is only cosmetic: the backend checks the role on every call. Everything shows up only
 * in your own chat (never sent to the Minecraft server) and only changes Astra data.
 * Announcements and private Astra messages arrive through the friends poll (Social) and are shown once per id.
 */
public final class AstraAdmin {
   public static final int MAX_LEN = 200;
   /** Above these the client asks for /astra confirm first (the backend asks too, and caps one grant). */
   public static final int TOKENS_CONFIRM = 1000;
   public static final int PLUS_CONFIRM_DAYS = 30;
   private static final Deque<String> SEEN = new ArrayDeque<>();
   private static boolean loaded;
   /** A big grant waiting for /astra confirm: backend path, body, what it does, when it ends. */
   private static String pendingPath;
   private static JsonObject pendingBody;
   private static String pendingWhat;
   private static long pendingUntil;
   /** Astra players online, from the last /api/admin/online (tab completion). */
   private static volatile List<String> names = List.of();
   private static volatile long namesAt;
   /** Game test: how many announcements / messages were shown. */
   public static int shownForTest;

   private AstraAdmin() {
   }

   /** Only cosmetic: hides / shows the commands. The backend decides. */
   public static boolean staff() {
      return Vip.admin() || Vip.owner();
   }

   // --- commands ----------------------------------------------------------------------------------------------------

   /** Adds the admin sub-commands to /astra. */
   public static LiteralArgumentBuilder<FabricClientCommandSource> addTo(LiteralArgumentBuilder<FabricClientCommandSource> astra) {
      SuggestionProvider<FabricClientCommandSource> players = (c, b) -> {
         String typed = b.getRemaining().toLowerCase(Locale.ROOT);
         for (String n : names()) {
            if (n.toLowerCase(Locale.ROOT).startsWith(typed)) {
               b.suggest(n);
            }
         }

         return b.buildFuture();
      };
      return astra
         .then(staffOnly("announce").then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
            .executes(c -> announce(StringArgumentType.getString(c, "text")))))
         .then(staffOnly("online").executes(c -> online()))
         .then(staffOnly("survey").executes(c -> survey("list", null))
            .then(ClientCommandManager.literal("list").executes(c -> survey("list", null)))
            .then(ClientCommandManager.literal("stop").executes(c -> survey("stop", null)))
            .then(ClientCommandManager.literal("start").then(ClientCommandManager.argument("id", StringArgumentType.word())
               .executes(c -> survey("start", StringArgumentType.getString(c, "id")))))
            .then(ClientCommandManager.literal("new").then(ClientCommandManager.argument("question", StringArgumentType.greedyString())
               .executes(c -> survey("new", StringArgumentType.getString(c, "question"))))))
         .then(staffOnly("dm").then(ClientCommandManager.argument("player", StringArgumentType.word()).suggests(players)
            .then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
               .executes(c -> dm(StringArgumentType.getString(c, "player"), StringArgumentType.getString(c, "text"))))))
         .then(staffOnly("tokens").then(ClientCommandManager.argument("player", StringArgumentType.word()).suggests(players)
            .then(ClientCommandManager.argument("amount", IntegerArgumentType.integer(-10000, 10000))
               .executes(c -> tokens(StringArgumentType.getString(c, "player"), IntegerArgumentType.getInteger(c, "amount"))))))
         .then(staffOnly("plus").then(ClientCommandManager.argument("player", StringArgumentType.word()).suggests(players)
            .then(ClientCommandManager.argument("days", IntegerArgumentType.integer(1, 365))
               .executes(c -> plus(StringArgumentType.getString(c, "player"), IntegerArgumentType.getInteger(c, "days"))))))
         .then(staffOnly("confirm").executes(c -> confirm()));
   }

   private static LiteralArgumentBuilder<FabricClientCommandSource> staffOnly(String name) {
      return ClientCommandManager.<FabricClientCommandSource>literal(name).requires(s -> staff());
   }

   static int announce(String text) {
      String t = text(text);
      if (t != null) {
         JsonObject b = new JsonObject();
         b.addProperty("text", t);
         call("/api/admin/announce", b, o -> feedback("Announcement sent to every Astra player.", ChatFormatting.GREEN));
      }

      return 1;
   }

   static int online() {
      call("/api/admin/online", new JsonObject(), o -> {
         JsonArray ps = o.has("players") ? o.getAsJsonArray("players") : new JsonArray();
         List<String> got = new ArrayList<>();
         MutableComponent line = Component.empty();
         int shown = 0;
         for (JsonElement e : ps) {
            JsonObject p = e.getAsJsonObject();
            String n = p.get("name").getAsString();
            got.add(n);
            if (shown < 40) {
               String where = p.has("server") && !p.get("server").getAsString().isEmpty() ? p.get("server").getAsString() : "menu / singleplayer";
               line.append(Component.literal((shown++ > 0 ? ", " : "") + n).withStyle(s -> com.astra.compat.Gui.hover(s.withColor(ChatFormatting.WHITE),
                  Component.literal(n + "\nAstra " + p.get("version").getAsString() + "\n" + where + "\n" + p.get("minutes").getAsInt() + " min"))));
            }
         }

         names = List.copyOf(got);
         namesAt = System.currentTimeMillis();
         int count = o.has("count") ? o.get("count").getAsInt() : got.size();
         feedback(Component.literal(count + " playing with Astra now: ").withStyle(ChatFormatting.GRAY).append(line)
            .append(Component.literal(count > shown ? " …" : "").withStyle(ChatFormatting.GRAY)));
      });
      return 1;
   }

   static int survey(String what, String arg) {
      JsonObject b = new JsonObject();
      b.addProperty("do", what);
      if ("start".equals(what)) {
         b.addProperty("id", arg);
      } else if ("new".equals(what)) {
         String t = text(arg);
         if (t == null) {
            return 1;
         }

         b.addProperty("text", t);
      }

      call("/api/admin/survey", b, o -> {
         switch (what) {
            case "start" -> feedback("Survey started: " + o.get("title").getAsString() + " (players see it at the next game start).", ChatFormatting.GREEN);
            case "stop" -> feedback(o.has("stopped") && !o.get("stopped").isJsonNull()
               ? "Survey ended: " + o.get("stopped").getAsString() : "No survey was running.", ChatFormatting.GREEN);
            case "new" -> feedback("Survey started (id " + o.get("id").getAsString() + "). Answers: admin panel › Umfragen.", ChatFormatting.GREEN);
            default -> {
               JsonArray ns = o.getAsJsonArray("notices");
               if (ns.isEmpty()) {
                  feedback("No surveys yet. /astra survey new <question>", ChatFormatting.GRAY);
               }

               for (JsonElement e : ns) {
                  JsonObject n = e.getAsJsonObject();
                  feedback(Component.literal(n.get("id").getAsString() + "  ").withStyle(ChatFormatting.DARK_GRAY)
                     .append(Component.literal(n.get("title").getAsString()).withStyle(n.get("active").getAsBoolean() ? ChatFormatting.GREEN : ChatFormatting.WHITE))
                     .append(Component.literal("  " + n.get("kind").getAsString() + ", " + n.get("answers").getAsInt() + " answers"
                        + (n.get("active").getAsBoolean() ? ", running" : "")).withStyle(ChatFormatting.GRAY)));
               }
            }
         }
      });
      return 1;
   }

   static int dm(String player, String text) {
      String t = text(text);
      if (t != null) {
         JsonObject b = new JsonObject();
         b.addProperty("who", player);
         b.addProperty("text", t);
         call("/api/admin/dm", b, o -> feedback("Message sent to " + o.get("name").getAsString() + ".", ChatFormatting.GREEN));
      }

      return 1;
   }

   static int tokens(String player, int amount) {
      if (amount == 0) {
         feedback("Amount can't be 0.", ChatFormatting.RED);
         return 1;
      }

      JsonObject b = new JsonObject();
      b.addProperty("who", player);
      b.addProperty("amount", amount);
      String what = (amount > 0 ? "give " + amount + " tokens to " : "take " + -amount + " tokens from ") + player;
      grant("/api/admin/tokens", b, what, Math.abs(amount) > TOKENS_CONFIRM,
         o -> feedback(o.get("name").getAsString() + " now has " + o.get("tokens").getAsInt() + " tokens.", ChatFormatting.GREEN));
      return 1;
   }

   static int plus(String player, int days) {
      JsonObject b = new JsonObject();
      b.addProperty("who", player);
      b.addProperty("days", days);
      grant("/api/admin/plus", b, "give Astra+ for " + days + " days to " + player, days > PLUS_CONFIRM_DAYS,
         o -> feedback(o.get("name").getAsString() + " has Astra+ now" + (o.has("until") && !o.get("until").isJsonNull()
            ? " until " + new java.text.SimpleDateFormat("dd.MM.yyyy").format(new java.util.Date(o.get("until").getAsLong() * 1000L)) : "") + ".",
            ChatFormatting.GREEN));
      return 1;
   }

   /** Tokens / Astra+: big ones wait for /astra confirm. */
   private static void grant(String path, JsonObject body, String what, boolean big, Consumer<JsonObject> done) {
      if (big) {
         askConfirm(path, body, what);
         return;
      }

      call(path, body, done, () -> askConfirm(path, body, what));
   }

   private static synchronized void askConfirm(String path, JsonObject body, String what) {
      pendingPath = path;
      pendingBody = body;
      pendingWhat = what;
      pendingUntil = System.currentTimeMillis() + 60_000L;
      feedback(Component.literal("Really " + what + "? ").withStyle(ChatFormatting.YELLOW)
         .append(Component.literal("Type /astra confirm within 60 seconds.").withStyle(ChatFormatting.GOLD)));
   }

   static synchronized int confirm() {
      if (pendingPath == null || System.currentTimeMillis() > pendingUntil) {
         pendingPath = null;
         feedback("Nothing to confirm.", ChatFormatting.GRAY);
         return 1;
      }

      JsonObject b = pendingBody.deepCopy();
      b.addProperty("confirm", true);
      String path = pendingPath;
      String what = pendingWhat;
      pendingPath = null;
      call(path, b, o -> feedback("Done: " + what + (o.has("tokens") ? " (now " + o.get("tokens").getAsInt() + " tokens)" : "") + ".", ChatFormatting.GREEN));
      return 1;
   }

   /** Player names for tab completion; asks the backend again when older than a minute. */
   static List<String> names() {
      if (System.currentTimeMillis() - namesAt > 60_000L && staff()) {
         namesAt = System.currentTimeMillis();
         call("/api/admin/online", new JsonObject(), o -> {
            List<String> got = new ArrayList<>();
            o.getAsJsonArray("players").forEach(e -> got.add(e.getAsJsonObject().get("name").getAsString()));
            names = List.copyOf(got);
         }, null, true);
      }

      return names;
   }

   private static String text(String raw) {
      String t = raw == null ? "" : raw.strip();
      if (t.isEmpty()) {
         feedback("Write a message first.", ChatFormatting.GRAY);
         return null;
      }

      if (t.length() > MAX_LEN) {
         feedback("Too long (" + t.length() + "/" + MAX_LEN + " characters).", ChatFormatting.RED);
         return null;
      }

      return t;
   }

   // --- backend -----------------------------------------------------------------------------------------------------

   private static void call(String path, JsonObject extra, Consumer<JsonObject> done) {
      call(path, extra, done, null, false);
   }

   private static void call(String path, JsonObject extra, Consumer<JsonObject> done, Runnable needsConfirm) {
      call(path, extra, done, needsConfirm, false);
   }

   /** Posts to the backend with this install's sign-in (and the owner's hardware id); answers on the game thread. */
   private static void call(String path, JsonObject extra, Consumer<JsonObject> done, Runnable needsConfirm, boolean quiet) {
      Minecraft mc = Minecraft.getInstance();
      UUID me = mc.getUser().getProfileId();
      if (Backend.URL.isEmpty() || me == null) {
         if (!quiet) {
            feedback("Can't reach the Astra server right now.", ChatFormatting.RED);
         }

         return;
      }

      JsonObject body = extra.deepCopy();
      body.addProperty("uuid", me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      if (Hardware.OWNER_ACCOUNT.equals(me)) {
         body.addProperty("hw", Hardware.id());
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path))
         .timeout(Duration.ofSeconds(15L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         JsonObject o;
         try {
            o = r.body().isEmpty() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         } catch (Exception e) {
            o = new JsonObject();
            o.addProperty("error", r.statusCode() == 404 ? "the Astra server doesn't know this command yet" : "bad answer from the Astra server");
         }

         JsonObject answer = o;
         mc.execute(() -> {
            if (r.statusCode() == 200) {
               try {
                  done.accept(answer);
               } catch (Exception e) {
                  AstraClient.LOGGER.warn("Astra admin answer failed: {}", e.toString());
               }
            } else if (r.statusCode() == 409 && answer.has("confirm") && needsConfirm != null) {
               needsConfirm.run();
            } else if (!quiet) {
               feedback("Not done: " + (answer.has("error") ? answer.get("error").getAsString() : "the Astra server said " + r.statusCode()), ChatFormatting.RED);
            }
         });
      }).exceptionally(e -> {
         if (!quiet) {
            feedback("Not done: can't reach the Astra server.", ChatFormatting.RED);
         }

         return null;
      });
   }

   private static void feedback(String text, ChatFormatting colour) {
      feedback(Component.literal(text).withStyle(colour));
   }

   private static void feedback(Component c) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> mc.gui.getChat().addMessage(prefix().append(c)));
   }

   private static MutableComponent prefix() {
      return Component.literal("[Astra] ").withStyle(s -> s.withColor(MenuTheme.accent() & 0xFFFFFF));
   }

   // --- receiving ---------------------------------------------------------------------------------------------------

   /** From the friends poll (background thread): announcements and private messages the backend still lists. */
   public static void received(JsonArray announcements, JsonArray messages) {
      take(announcements, true);
      take(messages, false);
   }

   private static void take(JsonArray list, boolean announcement) {
      if (list == null) {
         return;
      }

      for (JsonElement e : list) {
         try {
            JsonObject a = e.getAsJsonObject();
            String id = a.get("id").getAsString();
            String text = a.get("text").getAsString();
            String from = a.has("name") ? a.get("name").getAsString() : "";
            String kind = announcement ? "announce" : a.has("kind") ? a.get("kind").getAsString() : "dm";
            Minecraft.getInstance().execute(() -> show(id, kind, text, from));
         } catch (Exception ex) {
            AstraClient.LOGGER.warn("Astra message skipped: {}", ex.toString());
         }
      }
   }

   /** Shows one announcement / message once (game thread). kind: announce, dm, tokens, plus. */
   public static void show(String id, String kind, String text, String from) {
      load();
      if (id == null || SEEN.contains(id)) {
         return;
      }

      SEEN.addLast(id);
      while (SEEN.size() > 60) {
         SEEN.removeFirst();
      }

      Effects.announceSeen = String.join(",", SEEN);
      Effects.save();
      Minecraft mc = Minecraft.getInstance();
      // plain text only: no formatting codes, no links, one line
      String clean = text.replaceAll("\u00a7.?", "").replaceAll("\\p{Cntrl}", " ").strip();
      if (clean.length() > MAX_LEN) {
         clean = clean.substring(0, MAX_LEN);
      }

      String name = from == null ? "" : from.replaceAll("[^A-Za-z0-9_]", "");
      int accent = MenuTheme.accent() & 0xFFFFFF;
      String head = switch (kind) {
         case "announce" -> "[Astra] Announcement";
         case "dm" -> "[Astra] Message" + (name.isEmpty() ? "" : " from " + name);
         default -> "[Astra]";
      };
      MutableComponent line = Component.literal(head)
         .withStyle(s -> s.withColor(accent).withBold(true))
         .append(Component.literal(" » ").withStyle(s -> s.withColor(ChatFormatting.DARK_GRAY).withBold(false)))
         .append(Component.literal(clean).withStyle(s -> s.withColor(ChatFormatting.WHITE).withBold(false)));
      if ("announce".equals(kind) && !name.isEmpty()) {
         line.append(Component.literal("  - " + name).withStyle(s -> s.withColor(ChatFormatting.GRAY).withBold(false)));
      }

      mc.gui.getChat().addMessage(line);
      if (Effects.announceSound) {
         // forUI: master volume, so the player's own sound settings apply
         mc.getSoundManager().play(SimpleSoundInstance.forUI("announce".equals(kind) ? SoundEvents.NOTE_BLOCK_BELL : SoundEvents.NOTE_BLOCK_CHIME, 1.2F));
      }

      if ("plus".equals(kind)) {
         Vip.refresh();  // the new Astra+ shows up right away
      }

      shownForTest++;
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      for (String s : (Effects.announceSeen == null ? "" : Effects.announceSeen).split(",")) {
         if (!s.isBlank()) {
            SEEN.addLast(s.strip());
         }
      }
   }
}
