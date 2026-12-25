package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Friends: add each other by name, chat, send pictures and play in each other's singleplayer world.
 *
 * Everything goes through the astra backend. A background thread long-polls it for events, so
 * messages, requests and invites arrive right away. Playing together needs no port forwarding: the
 * host's world is opened to LAN and each friend's connection is tunnelled through the backend.
 */
public final class Social {
   public record Friend(UUID uuid, String name, boolean online, String status, boolean hosting, long played, long first) {
   }

   /** Your own numbers for Social › You (null until the first answer). */
   public record Me(long played, long first, int friends, int tokens, boolean vip, long vipUntil, int invites) {
   }

   private static volatile Me me;

   public static Me me() {
      return me;
   }

   public record Request(UUID uuid, String name) {
   }

   public record Msg(String id, UUID from, long at, String text, String image) {
   }

   private static volatile List<Friend> friends = List.of();
   private static volatile List<Request> requests = List.of();
   private static volatile boolean hadState;
   /** Requests you sent that the other player hasn't answered yet. */
   private static volatile List<Request> sent = List.of();
   private static final Map<UUID, List<Msg>> CHATS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> UNREAD = new ConcurrentHashMap<>();
   private static final Map<String, Identifier> PICTURES = new ConcurrentHashMap<>();
   private static final Map<String, int[]> PICTURE_SIZE = new ConcurrentHashMap<>();
   private static final java.util.Set<String> LOADING = ConcurrentHashMap.newKeySet();

   /** Low Memory Mode: lets go of every picture (they load again when needed). Game thread. */
   public static void freeMemory() {
      var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
      PICTURES.values().forEach(tm::release);
      PICTURES.clear();
      LOADING.clear();
   }
   private static volatile long seq;
   private static volatile boolean started;
   private static volatile boolean ready;
   private static volatile String problem = "Connecting...";
   private static volatile long lastSignIn;
   /** The friend whose chat is open in the menu (their messages don't pop up as toasts). */
   public static volatile UUID viewing;
   private static volatile int lanPort = -1;
   private static volatile boolean hosting;
   private static volatile ServerSocket joinSocket;
   private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

   private Social() {
   }

   public static List<Friend> friends() {
      return friends;
   }

   public static List<Request> requests() {
      return requests;
   }

   public static List<Request> sent() {
      return sent;
   }

   /** Takes back a friend request you sent. */
   public static void cancel(UUID who) {
      JsonObject o = new JsonObject();
      o.addProperty("who", who.toString());
      call("/api/social/cancel", o).whenComplete((r, e) -> refresh());
   }

   public static List<Msg> chat(UUID with) {
      return CHATS.getOrDefault(with, List.of());
   }

   public static int unread(UUID with) {
      return UNREAD.getOrDefault(with, 0);
   }

   public static int unreadTotal() {
      return UNREAD.values().stream().mapToInt(Integer::intValue).sum() + requests.size();
   }

   public static void read(UUID with) {
      UNREAD.remove(with);
   }

   /** Null when everything works, otherwise what's wrong (shown in the Friends tab). */
   public static String problem() {
      return ready ? null : problem;
   }

   public static boolean isHosting() {
      return hosting;
   }

   /** Called whenever friends, requests or chats change (on the game thread). */
   public static void onChange(Runnable r) {
      LISTENERS.add(r);
   }

   public static void removeListener(Runnable r) {
      LISTENERS.remove(r);
   }

   private static void changed() {
      Minecraft.getInstance().execute(() -> LISTENERS.forEach(Runnable::run));
   }

   public static String nameOf(UUID id) {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      if (id.equals(me)) {
         return Minecraft.getInstance().getUser().getName();
      }

      return friends.stream().filter(f -> f.uuid.equals(id)).map(Friend::name).findFirst().orElse(id.toString().substring(0, 8));
   }

   // --- backend calls -----------------------------------------------------------------------------

   private static JsonObject auth() {
      JsonObject o = new JsonObject();
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      o.addProperty("uuid", me == null ? "" : me.toString());
      o.addProperty("secret", Stats.badgeSecret());
      return o;
   }

   private static CompletableFuture<JsonObject> call(String path, JsonObject extra, int timeoutSeconds) {
      JsonObject body = auth();
      extra.entrySet().forEach(e -> body.add(e.getKey(), e.getValue()));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path))
         .timeout(Duration.ofSeconds(timeoutSeconds))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         JsonObject o = r.body().isEmpty() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         if (r.statusCode() != 200) {
            throw new IllegalStateException(o.has("error") ? o.get("error").getAsString() : "the backend said " + r.statusCode());
         }

         return o;
      });
   }

   private static CompletableFuture<JsonObject> call(String path, JsonObject extra) {
      return call(path, extra, 15);
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      if (t instanceof IllegalStateException && "not found".equals(t.getMessage())) {
         return "The Astra website is still on an old version (upload the new medc_backend.py)";
      }

      return t instanceof IllegalStateException ? t.getMessage() : "can't reach the Astra website";
   }

   /** Asks for a friend by Minecraft name. Completes with null on success, otherwise the reason. */
   public static CompletableFuture<String> add(String name) {
      JsonObject o = new JsonObject();
      o.addProperty("name", name.trim());
      return call("/api/social/add", o).handle((r, e) -> {
         refresh();
         return e == null ? null : reason(e);
      });
   }

   public static void accept(UUID who, boolean yes) {
      JsonObject o = new JsonObject();
      o.addProperty("who", who.toString());
      call(yes ? "/api/social/accept" : "/api/social/decline", o).whenComplete((r, e) -> refresh());
   }

   public static void remove(UUID who) {
      JsonObject o = new JsonObject();
      o.addProperty("who", who.toString());
      call("/api/social/remove", o).whenComplete((r, e) -> refresh());
   }

   public static CompletableFuture<String> send(UUID to, String text) {
      JsonObject o = new JsonObject();
      o.addProperty("to", to.toString());
      o.addProperty("text", text);
      return call("/api/social/send", o).handle((r, e) -> e == null ? null : reason(e));
   }

   /** Sends a picture (shrunk to at most 1280 px wide, as JPEG). */
   public static CompletableFuture<String> sendPicture(UUID to, Path file) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            BufferedImage img = ImageIO.read(file.toFile());
            if (img == null) {
               return "that isn't a picture";
            }

            JsonObject o = new JsonObject();
            o.addProperty("to", to.toString());
            o.addProperty("image", Base64.getEncoder().encodeToString(jpeg(img, 1280)));
            o.addProperty("text", "");
            call("/api/social/send", o, 30).join();
            return null;
         } catch (Exception e) {
            return reason(e);
         }
      });
   }

   private static byte[] jpeg(BufferedImage src, int maxWidth) throws Exception {
      int w = src.getWidth();
      int h = src.getHeight();
      if (w > maxWidth) {
         h = h * maxWidth / w;
         w = maxWidth;
      }

      BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
      java.awt.Graphics2D g = rgb.createGraphics();
      g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.drawImage(src, 0, 0, w, h, null);
      g.dispose();
      ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(out)) {
         writer.setOutput(stream);
         ImageWriteParam p = writer.getDefaultWriteParam();
         p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
         p.setCompressionQuality(0.85F);
         writer.write(null, new IIOImage(rgb, null, null), p);
      } finally {
         writer.dispose();
      }

      return out.toByteArray();
   }

   /** The newest screenshot in the game's screenshots folder, or null. */
   public static Path latestScreenshot() {
      Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
      try (Stream<Path> files = Files.list(dir)) {
         return files.filter(ImageColours::isImage).max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
      } catch (Exception e) {
         return null;
      }
   }

   public static void loadHistory(UUID with) {
      JsonObject o = new JsonObject();
      o.addProperty("with", with.toString());
      call("/api/social/history", o).thenAccept(r -> {
         List<Msg> list = new ArrayList<>();
         for (JsonElement e : r.getAsJsonArray("messages")) {
            list.add(msg(e.getAsJsonObject()));
         }

         CHATS.put(with, new CopyOnWriteArrayList<>(list));
         changed();
      });
   }

   private static Msg msg(JsonObject m) {
      return new Msg(
         m.get("id").getAsString(),
         UUID.fromString(m.get("from").getAsString()),
         m.get("at").getAsLong(),
         m.has("text") ? m.get("text").getAsString() : "",
         m.has("image") ? m.get("image").getAsString() : null
      );
   }

   /** A received picture as a texture, or null while it downloads. */
   public static Identifier picture(String id) {
      Identifier have = PICTURES.get(id);
      if (have != null || !LOADING.add(id)) {
         return have;
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/social/shot/" + id)).timeout(Duration.ofSeconds(30L)).build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofByteArray()).whenComplete((r, e) -> {
         if (e != null) {
            // a network hiccup: asked again in 15 s (it stayed blank until a restart)
            CompletableFuture.delayedExecutor(15L, java.util.concurrent.TimeUnit.SECONDS).execute(() -> LOADING.remove(id));
         }
      }).thenAccept(r -> {
         if (r.statusCode() != 200) {
            return;
         }

         try {
            BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(r.body()));
            if (img == null) {
               return;
            }

            int w = img.getWidth();
            int h = img.getHeight();
            int[] px = img.getRGB(0, 0, w, h, null, 0, w);
            Minecraft.getInstance().execute(() -> {
               NativeImage nat = WornArmour.toImage(px, w, h);
               Identifier tex = Identifier.fromNamespaceAndPath("astra", "friend_pictures/" + id);
               Minecraft.getInstance().getTextureManager().register(tex, com.astra.compat.Gui.dynamicTexture("friend picture", nat));
               PICTURE_SIZE.put(id, new int[]{w, h});
               PICTURES.put(id, tex);
            });
         } catch (Exception e) {
            AstraClient.LOGGER.info("Couldn't load a friend's picture: {}", e.toString());
         }
      });
      return null;
   }

   public static int[] pictureSize(String id) {
      return PICTURE_SIZE.get(id);
   }

   // --- background loop ---------------------------------------------------------------------------

   public static void start() {
      if (started || Backend.URL.isEmpty()) {
         return;
      }

      started = true;
      Thread t = new Thread(Social::loop, "Astra friends");
      t.setDaemon(true);
      t.start();
   }

   public static void refresh() {
      call("/api/social/state", new JsonObject()).thenAccept(Social::takeState).exceptionally(e -> null);
   }

   private static void takeState(JsonObject r) {
      List<Friend> fs = new ArrayList<>();
      for (JsonElement e : r.getAsJsonArray("friends")) {
         JsonObject f = e.getAsJsonObject();
         if (f.has("ranks") && f.get("ranks").isJsonArray()) {
            PlayerRanks.setFriend(UUID.fromString(f.get("uuid").getAsString()), f.getAsJsonArray("ranks"));
         }

         if (f.has("tags") && f.get("tags").isJsonArray()) {
            Tags.set(UUID.fromString(f.get("uuid").getAsString()), f.getAsJsonArray("tags"));
         }

         fs.add(new Friend(
            UUID.fromString(f.get("uuid").getAsString()),
            f.get("name").getAsString(),
            f.get("online").getAsBoolean(),
            f.get("status").getAsString(),
            f.has("hosting") && f.get("hosting").getAsBoolean(),
            f.has("played") ? f.get("played").getAsLong() : -1L,
            f.has("first") ? f.get("first").getAsLong() : 0L
         ));
      }

      if (r.has("me") && r.get("me").isJsonObject()) {
         JsonObject m = r.getAsJsonObject("me");
         if (m.has("tags") && m.get("tags").isJsonArray()) {
            Tags.set(Minecraft.getInstance().getUser().getProfileId(), m.getAsJsonArray("tags"));
         }

         me = new Me(
            m.has("played") ? m.get("played").getAsLong() : 0L,
            m.has("first") ? m.get("first").getAsLong() : 0L,
            m.has("friends") ? m.get("friends").getAsInt() : 0,
            m.has("tokens") ? m.get("tokens").getAsInt() : 0,
            m.has("vip") && m.get("vip").getAsBoolean(),
            m.has("vip_until") && !m.get("vip_until").isJsonNull() ? m.get("vip_until").getAsLong() : -1L,
            m.has("invites") ? m.get("invites").getAsInt() : 0
         );
      }

      List<Request> rs = new ArrayList<>();
      for (JsonElement e : r.getAsJsonArray("requests")) {
         JsonObject q = e.getAsJsonObject();
         rs.add(new Request(UUID.fromString(q.get("uuid").getAsString()), q.get("name").getAsString()));
      }

      List<Request> out = new ArrayList<>();
      if (r.has("sent")) {
         for (JsonElement e : r.getAsJsonArray("sent")) {
            JsonObject q = e.getAsJsonObject();
            out.add(new Request(UUID.fromString(q.get("uuid").getAsString()), q.get("name").getAsString()));
         }
      }

      // A friend who wasn't online before is now: tell (not on the very first list).
      if (!friends.isEmpty() || hadState) {
         for (Friend f : fs) {
            boolean wasOnline = friends.stream().anyMatch(o -> o.uuid().equals(f.uuid()) && o.online());
            if (f.online() && !wasOnline && friends.stream().anyMatch(o -> o.uuid().equals(f.uuid()))) {
               notify(f.name(), "is online now", Effects.notifyOnline);
            }
         }
      }

      hadState = true;
      friends = List.copyOf(fs);
      requests = List.copyOf(rs);
      sent = List.copyOf(out);
      changed();
   }

   private static void loop() {
      while (true) {
         try {
            if (!ready) {
               JsonObject st = call("/api/social/state", new JsonObject()).join();
               seq = st.get("seq").getAsLong();
               takeState(st);
               ready = true;
            }

            JsonObject o = new JsonObject();
            o.addProperty("since", seq);
            o.addProperty("wait", 20);
            o.addProperty("status", status());
            JsonObject r = call("/api/social/poll", o, 30).join();
            seq = r.get("seq").getAsLong();
            for (JsonElement e : r.getAsJsonArray("events")) {
               try {
                  handle(e.getAsJsonObject());
               } catch (Exception ex) {
                  AstraClient.LOGGER.warn("Friends event failed: {}", ex.toString());
               }
            }

            // Admin announcements and private Astra messages ride along with the poll (shown once per id).
            AstraAdmin.received(r.has("announcements") && r.get("announcements").isJsonArray() ? r.getAsJsonArray("announcements") : null,
               r.has("admin_messages") && r.get("admin_messages").isJsonArray() ? r.getAsJsonArray("admin_messages") : null);
         } catch (Exception e) {
            String why = reason(e);
            problem = why.contains("not registered") ? "Signing in to astra... (play on any server or world once if this stays)" : why;
            ready = false;
            // (not when a registration was just sent, e.g. the one at start that is still on its way: no second one)
            if (why.contains("not registered") && System.currentTimeMillis() - lastSignIn > 30000L
               && System.currentTimeMillis() - Badges.lastRegisterAt() > 15000L) {
               lastSignIn = System.currentTimeMillis();
               Badges.registerNow();
            }

            sleep(why.contains("not registered") ? 5000L : 10000L);
         }
      }
   }

   private static void sleep(long ms) {
      try {
         Thread.sleep(ms);
      } catch (InterruptedException ignored) {
      }
   }

   private static String status() {
      Minecraft c = Minecraft.getInstance();
      if (c.level == null) {
         return "In the menu";
      } else if (c.isLocalServer()) {
         return hosting ? "Playing in their world (open to friends)" : "Playing singleplayer";
      } else {
         ServerData s = c.getCurrentServer();
         return s == null ? "Playing" : "On " + s.ip;
      }
   }

   private static void handle(JsonObject e) {
      String type = e.get("type").getAsString();
      switch (type) {
         case "message" -> {
            UUID with = UUID.fromString(e.get("with").getAsString());
            Msg m = msg(e.getAsJsonObject("msg"));
            List<Msg> list = CHATS.computeIfAbsent(with, k -> new CopyOnWriteArrayList<>());
            if (list.stream().noneMatch(x -> x.id.equals(m.id))) {
               list.add(m);
            }

            UUID me = Minecraft.getInstance().getUser().getProfileId();
            if (!m.from.equals(me) && !with.equals(viewing)) {
               UNREAD.merge(with, 1, Integer::sum);
               notify(e.get("name").getAsString(), m.image != null ? "📷 sent you a picture" : m.text, true);
            }

            changed();
         }
         case "request" -> {
            notify("Friend request", e.get("name").getAsString() + " wants to be friends — open Astra (" + com.astra.AstraClient.openKeyName() + ") → Social", Effects.notifyRequests);
            refresh();
         }
         case "accepted" -> {
            notify("New friend", e.get("name").getAsString() + " accepted your request", Effects.notifyRequests);
            refresh();
         }
         case "invite" -> notify(e.get("name").getAsString() + " invites you", "Open Astra (" + com.astra.AstraClient.openKeyName() + ") → Social → Join their world", true);
         case "relay" -> acceptTunnel(e.get("conn").getAsString(), e.get("name").getAsString());
         // Friend groups (Social › Groups).
         case "groups", "group_invite", "group_joined", "group_message" -> SocialGroups.handle(e);
         default -> refresh();
      }
   }

   /** A friend pop-up, if friend notifications (and this kind) are on; with a sound if wanted. */
   static void notify(String title, String text, boolean kindOn) {
      if (!Effects.friendNotify || !kindOn) {
         return;
      }

      // Astra's own card (head, name, status dot) instead of the plain system toast.
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> mc.getToastManager().addToast(new com.astra.gui.FriendToast(title, text)));
      if (Effects.notifySound) {
         Minecraft c = Minecraft.getInstance();
         c.execute(() -> c.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL, 1.4F)));
      }
   }

   public static void toast(String title, String text) {
      Minecraft c = Minecraft.getInstance();
      if (com.astra.gui.lab.Lab.on()) {
         c.execute(() -> com.astra.gui.AstraToast.show(null, title, text));
         return;
      }

      c.execute(() -> SystemToast.add(
         c.getToastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal("Astra · " + title), Component.literal(text)
      ));
   }

   /** Like toast, but a newer one with the same id replaces the shown one instead of piling up. */
   public static void toastOnce(SystemToast.SystemToastId id, String title, String text) {
      Minecraft c = Minecraft.getInstance();
      if (com.astra.gui.lab.Lab.on()) {
         c.execute(() -> com.astra.gui.AstraToast.show(id, title, text));
         return;
      }

      c.execute(() -> SystemToast.addOrUpdate(c.getToastManager(), id, Component.literal("Astra · " + title), Component.literal(text)));
   }

   // --- playing together --------------------------------------------------------------------------

   /** Opens your singleplayer world to friends (LAN behind the scenes). Returns null or a reason. */
   public static String host() {
      Minecraft c = Minecraft.getInstance();
      IntegratedServer server = c.getSingleplayerServer();
      if (server == null) {
         return "Open a singleplayer world first";
      }

      if (!server.isPublished()) {
         int port = net.minecraft.util.HttpUtil.getAvailablePort();
         if (!server.publishServer(server.getDefaultGameType(), false, port)) {
            return "Couldn't open the world";
         }
      }

      lanPort = server.getPort();
      hosting = true;
      call("/api/social/host", new JsonObject()).exceptionally(e -> null);
      return null;
   }

   /** Another account is signed in: friends, requests and chats of the old one are dropped and read again. */
   public static void reloadForAccount() {
      stopHosting();
      me = null;
      friends = List.of();
      requests = List.of();
      sent = List.of();
      CHATS.clear();
      UNREAD.clear();
      viewing = null;
      SocialGroups.clear();
      seq = 0L;
      ready = false;
      changed();
   }

   public static void stopHosting() {
      if (hosting) {
         hosting = false;
         JsonObject o = new JsonObject();
         o.addProperty("stop", true);
         call("/api/social/host", o).exceptionally(e -> null);
      }
   }

   public static CompletableFuture<String> invite(UUID to) {
      String why = hosting ? null : host();
      if (why != null) {
         return CompletableFuture.completedFuture(why);
      }

      JsonObject o = new JsonObject();
      o.addProperty("to", to.toString());
      return call("/api/social/invite", o).handle((r, e) -> e == null ? null : reason(e));
   }

   /** Joins a friend's open world: a local port that tunnels through the backend, then connects to it. */
   public static String join(Friend host) {
      Minecraft c = Minecraft.getInstance();
      if (c.level != null) {
         return "Leave your world or server first";
      }

      try {
         if (joinSocket != null) {
            joinSocket.close();
         }

         ServerSocket local = new ServerSocket(0, 8, InetAddress.getLoopbackAddress());
         joinSocket = local;
         Thread t = new Thread(() -> {
            while (!local.isClosed()) {
               try {
                  Socket game = local.accept();
                  Thread p = new Thread(() -> {
                     try {
                        pipe(game, tunnel("/relay/join/" + host.uuid()));
                     } catch (Exception e) {
                        AstraClient.LOGGER.info("Couldn't reach {}'s world: {}", host.name(), e.getMessage());
                        toast("Can't join", host.name() + ": " + e.getMessage());
                        closeQuietly(game);
                     }
                  }, "Astra join tunnel");
                  p.setDaemon(true);
                  p.start();
               } catch (Exception e) {
                  return;
               }
            }
         }, "Astra join");
         t.setDaemon(true);
         t.start();
         String addr = "127.0.0.1:" + local.getLocalPort();
         ServerData info = new ServerData(host.name() + "'s world", addr, ServerData.Type.LAN);
         Screen parent = c.screen == null ? new TitleScreen() : c.screen;
         ConnectScreen.startConnecting(parent, c, ServerAddress.parseString(addr), info, false, null);
         return null;
      } catch (Exception e) {
         return e.getMessage();
      }
   }

   private static void acceptTunnel(String conn, String who) {
      if (!hosting || lanPort < 0) {
         return;
      }

      Thread t = new Thread(() -> {
         Socket up = null;
         try {
            up = tunnel("/relay/accept/" + conn);
            Socket world = new Socket(InetAddress.getLoopbackAddress(), lanPort);
            pipe(world, up);
         } catch (Exception e) {
            // the world is gone (closed, LAN stopped): let go of the relay too, or the friend waits forever
            if (up != null) {
               closeQuietly(up);
            }

            AstraClient.LOGGER.info("Couldn't let {} in: {}", who, e.getMessage());
         }
      }, "Astra host tunnel");
      t.setDaemon(true);
      t.start();
   }

   /** A raw connection to the backend's relay (an HTTP request answered with 101, then plain bytes). */
   private static Socket tunnel(String path) throws Exception {
      URI base = URI.create(Backend.URL);
      Socket s = new Socket(base.getHost(), base.getPort() < 0 ? 80 : base.getPort());
      s.setTcpNoDelay(true);
      JsonObject a = auth();
      String req = "POST " + path + "?uuid=" + a.get("uuid").getAsString() + "&secret=" + a.get("secret").getAsString()
         + " HTTP/1.1\r\nHost: " + base.getHost() + "\r\nContent-Length: 0\r\n\r\n";
      s.getOutputStream().write(req.getBytes(StandardCharsets.US_ASCII));
      s.getOutputStream().flush();
      InputStream in = s.getInputStream();
      ByteArrayOutputStream head = new ByteArrayOutputStream();
      int b;
      while ((b = in.read()) >= 0) {
         head.write(b);
         byte[] h = head.toByteArray();
         int n = h.length;
         if (n >= 4 && h[n - 4] == 13 && h[n - 3] == 10 && h[n - 2] == 13 && h[n - 1] == 10) {
            break;
         }
      }

      String header = head.toString(StandardCharsets.US_ASCII);
      if (!header.startsWith("HTTP/1.0 101") && !header.startsWith("HTTP/1.1 101")) {
         String body = new String(in.readNBytes(400), StandardCharsets.UTF_8);
         s.close();
         String why = body.contains("\"error\"") ? JsonParser.parseString(body).getAsJsonObject().get("error").getAsString() : header.split("\r\n")[0];
         throw new IllegalStateException(why);
      }

      return s;
   }

   private static void pipe(Socket a, Socket b) {
      Thread t = new Thread(() -> copy(b, a), "Astra tunnel");
      t.setDaemon(true);
      t.start();
      copy(a, b);
   }

   private static void copy(Socket from, Socket to) {
      byte[] buf = new byte[65536];
      try {
         InputStream in = from.getInputStream();
         OutputStream out = to.getOutputStream();
         int n;
         while ((n = in.read(buf)) >= 0) {
            out.write(buf, 0, n);
            out.flush();
         }
      } catch (Exception ignored) {
      }

      closeQuietly(from);
      closeQuietly(to);
   }

   private static void closeQuietly(Socket s) {
      try {
         s.close();
      } catch (Exception ignored) {
      }
   }
}
