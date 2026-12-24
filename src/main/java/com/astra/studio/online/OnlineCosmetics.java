package com.astra.studio.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Signature;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Base64.Encoder;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.OwnCape;
import com.astra.studio.cosmetic.OwnWings;
import com.astra.studio.cosmetic.PetExtras;
import com.astra.studio.cosmetic.PetName;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.emote.Seat;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.RoleSign;
import com.astra.studio.view.TikTokTag;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.ProfileKeyPair;
import net.minecraft.world.entity.player.ProfilePublicKey;
import net.minecraft.util.SignatureValidator;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.world.entity.player.ProfilePublicKey.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OnlineCosmetics {
   static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final String[] SLOT_KEYS = new String[]{"head", "face", "back", "tail", "pet", "pet2", "aura"};
   private static volatile long every = 5000L;
   private static final long NEAR_MOD = 5000L;
   private static final long NEAR_NEW = 8000L;
   private static final long NEAR_OTHER = 30000L;
   private static final long FAR_MOD = 60000L;
   private static final long FAR_OTHER = 600000L;
   private static final long FAR_FIRST = 15000L;
   private static final long FAR_NEW = 60000L;
   private static final long FAR_EVERY = 20000L;
   private static long farAt;
   private static final long PUSH_AGAIN = 72000000L;
   private static final long HEARTBEAT = 120000L;
   private static final long COUNT_STALE = 600000L;
   private static volatile String ownText;
   private static String ownTextTest;
   private static volatile int onlineCount = -1;
   private static volatile long onlineAt;
   private static volatile long lastLookupAt;
   private static boolean countForTest;
   private static final Map<UUID, OnlineCosmetics.Entry> CACHE = new ConcurrentHashMap<>();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra online");
      t.setDaemon(true);
      return t;
   });
   private static volatile String url;
   private static List<String> urls = List.of();
   private static volatile long primaryAgainAt;
   private static final long FALLBACK_TIME = 180000L;
   private static final Set<String> HOT = ConcurrentHashMap.newKeySet();
   private static HttpClient http;
   private static volatile String token;
   private static String account = "";
   private static UUID firstAccount;
   private static volatile boolean busy;
   private static volatile long retryAt;
   private static volatile int failures;
   private static volatile OnlineCosmetics.State state = OnlineCosmetics.State.IDLE;
   private static volatile String detail = "";
   private static volatile String testResult = "";
   private static volatile String lastPushed = "";
   private static String pending = "";
   private static long pendingAt;
   private static volatile long lastPushAt;
   private static volatile boolean deleteDone;
   private static int ticks;
   private static volatile boolean gotEmote;
   private static boolean hadWorld;

   private static void writeVip(JsonObject e, JsonObject slots) {
      if (Seat.riding()) {
         e.addProperty("rd", 1);
      }

      int throne = Seat.throneAfter();
      if (throne > 0) {
         e.addProperty("th", throne);
         e.addProperty("tc", ModConfig.get().idleThroneColor & 16777215);
      }

      String back = slots.get("back").getAsString();
      if (back.equals("vip_cape_own") && OwnCape.painted()) {
         e.addProperty("cp", OwnCape.hash());
         if (ModConfig.get().ownCapeFx > 0) {
            e.addProperty("cf", ModConfig.get().ownCapeFx);
         }
      } else if (back.equals("vip_wings_own")) {
         e.addProperty("wg", OwnWings.plan());
      }
   }

   private static OnlineCosmetics.Vip readVip(JsonObject p) {
      JsonObject e = extra(p);
      String cape = text(e, "cp");
      String wings = text(e, "wg");
      OnlineCosmetics.Vip v = new OnlineCosmetics.Vip(
         num(e, "rd", 0) == 1,
         Math.max(0, Math.min(60, num(e, "th", 0))),
         num(e, "tc", 9427199) & 16777215,
         cape.matches("[0-9a-f]{16}") ? cape : "",
         Math.max(0, num(e, "cf", 0)),
         OwnWings.valid(wings) ? wings : ""
      );
      return !v.ride && v.throne <= 0 && v.cape.isEmpty() && v.wings.isEmpty() ? OnlineCosmetics.Vip.NONE : v;
   }

   private static String text(JsonObject o, String k) {
      return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
   }

   private OnlineCosmetics() {
   }

   public static void register() {
      urls = readUrls();
      url = urls.isEmpty() ? null : urls.get(0);
      if (url == null) {
         LOGGER.warn("Online-Cosmetics: keine Server-Adresse (assets/astrax/online-url.txt)");
      } else {
         http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
         firstAccount = Minecraft.getInstance().getUser().getProfileId();
      }
   }

   static String serverUrl() {
      return url;
   }

   static void changed(String uuid) {
      if (HOT.size() < 200) {
         HOT.add(uuid);
      }
   }

   static String sessionToken() {
      return token;
   }

   public static boolean connected() {
      return enabled() && (countForTest || state == OnlineCosmetics.State.CONNECTED);
   }

   public static int onlineCount() {
      if (!enabled()) {
         return -1;
      } else if (countForTest) {
         return onlineCount;
      } else {
         return state == OnlineCosmetics.State.CONNECTED && Util.getMillis() - onlineAt <= 600000L ? onlineCount : -1;
      }
   }

   public static String ownTextOverride() {
      if (ownTextTest != null) {
         return ownTextTest.isEmpty() ? null : ownTextTest;
      } else {
         return enabled() ? ownText : null;
      }
   }

   public static boolean enabled() {
      return url != null && ModConfig.get().onlineCosmetics && AccessControl.isAllowed();
   }

   public static OnlineCosmetics.Remote of(UUID id) {
      if (id == null) {
         return null;
      }

      if (enabled()) {
         OnlineCosmetics.Entry e = CACHE.get(id);
         // The old cosmetics server knows most Astra players only as "nothing worn": then the look from the
         // Astra server counts (before, that empty answer hid everyone's new cosmetics).
         if (e != null && e.remote() != null && !e.remote().slots().isEmpty()) {
            return e.remote();
         }
      }

      // Astra players' looks, sent through the Astra server (works without the old cosmetics server).
      return ModConfig.get().onlineCosmetics ? FROM_ASTRA.get(id) : null;
   }

   private static final Map<UUID, OnlineCosmetics.Remote> FROM_ASTRA = new java.util.concurrent.ConcurrentHashMap<>();

   /** Your own look as other Astra players get it. */
   public static JsonObject ownLook() {
      return own();
   }

   /** Another player's look from the Astra server; null removes it. */
   public static void fromAstra(UUID id, JsonObject look) {
      if (id == null) {
         return;
      }

      if (look == null) {
         FROM_ASTRA.remove(id);
         return;
      }

      try {
         OnlineCosmetics.Remote r = parse(id, look);
         if (r.slots().isEmpty()) {
            FROM_ASTRA.remove(id);
         } else {
            FROM_ASTRA.put(id, r);
         }
      } catch (RuntimeException e) {
         FROM_ASTRA.remove(id);
      }
   }

   public static OnlineCosmetics.Remote look(UUID id) {
      return ModConfig.get().seeOthersCosmetics ? of(id) : null;
   }

   public static Component tabName(UUID id, String account, Component shown) {
      if (shown != null && id != null && enabled()) {
         Minecraft mc = Minecraft.getInstance();
         boolean me = mc.player != null && mc.player.getUUID().equals(id);
         return (me ? connected() : of(id) != null) ? ModBadge.prefix(shown, (me ? ModBadge.own() : badge(id)).normal(), account) : shown;
      } else {
         return shown;
      }
   }

   /** The old cosmetics server's badge, only for players it knows (Astra's own badge is drawn elsewhere). */
   public static ModBadge.Look cachedBadge(UUID id) {
      OnlineCosmetics.Entry e = enabled() ? CACHE.get(id) : null;
      return e == null ? null : (e.badge() != null ? e.badge() : ModBadge.Look.DEFAULT);
   }

   public static ModBadge.Look badge(UUID id) {
      OnlineCosmetics.Entry e = CACHE.get(id);
      return e != null && e.badge() != null ? e.badge() : ModBadge.Look.DEFAULT;
   }

   public static TikTokTag.Line line(UUID id) {
      OnlineCosmetics.Entry e = enabled() && ModConfig.get().seeOthersText ? CACHE.get(id) : null;
      return e == null ? null : e.line();
   }

   public static RoleSign.Look sign(UUID id) {
      OnlineCosmetics.Entry e = enabled() ? CACHE.get(id) : null;
      return e == null ? null : e.sign();
   }

   public static boolean live(UUID id) {
      OnlineCosmetics.Entry e = enabled() ? CACHE.get(id) : null;
      return e != null && e.live();
   }

   public static int knownModUsers() {
      int n = 0;

      for (OnlineCosmetics.Entry e : CACHE.values()) {
         if (e.remote() != null) {
            n++;
         }
      }

      return n;
   }

   public static OnlineCosmetics.State state() {
      return state;
   }

   public static String statusText() {
      if (url == null) {
         return Lang.t("No server address in the mod.", "Keine Server-Adresse in der Mod.");
      } else if (!ModConfig.get().onlineCosmetics) {
         return Lang.t("Off - nobody else sees your cosmetics.", "Aus - niemand sonst sieht deine Cosmetics.");
      } else {
         return switch (state) {
            case IDLE -> Lang.t("Ready - connects as soon as you are in a world.", "Bereit - verbindet sich, sobald du in einer Welt bist.");
            case CONNECTING -> Lang.t("Connecting...", "Verbinde ...");
            case CONNECTED -> {
               int n = knownModUsers();
               yield Lang.t(
                  "Connected - " + n + (n == 1 ? " other player" : " other players") + " with the mod seen here.",
                  "Verbunden - hier " + n + " andere mit der Mod gesehen."
               );
            }
            case NO_KEY -> Lang.t(
               "Minecraft has no chat key for your account (offline account, or chat blocked in your Microsoft account). Online cosmetics need it.",
               "Minecraft hat keinen Chat-Schlüssel für dein Konto (Offline-Konto oder Chat im Microsoft-Konto gesperrt). Ohne geht es nicht."
            );
            case OFFLINE -> Lang.t(
               "Server not reachable - check your internet. Trying again soon.",
               "Server nicht erreichbar - prüf dein Internet. Ich versuche es gleich nochmal."
            );
            case SERVER_ERROR -> detail.equals("HTTP 429")
               ? Lang.t(
                  "Too many people used the mod today, the server is taking a break. It goes on by itself tonight.",
                  "Heute waren so viele mit der Mod online, dass der Server Pause macht. Nachts geht es von selbst weiter."
               )
               : Lang.t("Server says no: ", "Server sagt nein: ") + detail;
         };
      }
   }

   public static int statusColor() {
      if (url != null && ModConfig.get().onlineCosmetics) {
         return switch (state) {
            case IDLE, CONNECTING -> -2043297;
            case CONNECTED -> -10493830;
            default -> -38037;
         };
      } else {
         return -6250336;
      }
   }

   public static String testResult() {
      return testResult;
   }

   public static void testConnection() {
      if (url == null) {
         testResult = Lang.t("No server address in the mod.", "Keine Server-Adresse in der Mod.");
      } else {
         testResult = Lang.t("Testing...", "Teste ...");
         retryAt = 0L;
         WORKER.execute(
            () -> {
               try {
                  JsonObject h = send("GET", "/v1/health", null, null);
                  int players = h.has("players") ? h.get("players").getAsInt() : 0;
                  int version = h.has("version") ? h.get("version").getAsInt() : 0;
                  String on = h.has("online") ? ", " + h.get("online").getAsInt() + " online" : "";
                  testResult = Lang.t(
                     "Server OK (version " + version + ", " + players + " saved" + on + ").",
                     "Server OK (Version " + version + ", " + players + " gespeichert" + on + ")."
                  );
               } catch (OnlineCosmetics.ServerSaid var4) {
                  testResult = Lang.t("Server error: ", "Server-Fehler: ") + var4.getMessage();
               } catch (Exception var5) {
                  testResult = Lang.t("Server not reachable (", "Server nicht erreichbar (") + var5.getClass().getSimpleName() + ")";
               }

               LOGGER.info("Online-Cosmetics: Verbindungstest - {}", testResult);
            }
         );
      }
   }

   public static void tick(Minecraft mc) {
      if (url != null) {
         boolean world = mc.level != null && mc.player != null;
         if (!world) {
            if (hadWorld) {
               EmoteSync.reset();
               CACHE.clear();
               Cosmetics.clearRemote();
               TikTokTag.clearRemote();
               hadWorld = false;
            }

            if (state == OnlineCosmetics.State.CONNECTED) {
               state = OnlineCosmetics.State.IDLE;
            }
         } else {
            hadWorld = true;
            if (Cosmetics.remoteFull()) {
               Cosmetics.clearRemote();
            }

            boolean kicked = EmoteSync.kicked();
            if (++ticks % 20 == 0 || kicked || !HOT.isEmpty()) {
               EmoteSync.tick(mc);
               if (!busy) {
                  long now = Util.getMillis();
                  UUID self = mc.getUser().getProfileId();
                  String who = self == null ? "" : hex(self);
                  if (!who.equals(account)) {
                     if (!account.isEmpty()) {
                        LOGGER.info("Online-Cosmetics: Konto gewechselt, melde neu an");
                     }

                     account = who;
                     token = readToken();
                     lastPushed = "";
                     retryAt = 0L;
                     CACHE.clear();
                     EmoteSync.reset();
                     DiscordLink.reset();
                     ownText = null;
                     state = OnlineCosmetics.State.IDLE;
                  }

                  if (!enabled()) {
                     if (!CACHE.isEmpty()) {
                        CACHE.clear();
                        Cosmetics.clearRemote();
                        TikTokTag.clearRemote();
                     }

                     if (!ModConfig.get().onlineCosmetics && !deleteDone && token != null && now >= retryAt) {
                        String t = token;
                        busy = true;
                        WORKER.execute(() -> run(() -> {
                           try {
                              send("DELETE", "/v1/me", null, t);
                           } catch (OnlineCosmetics.SessionExpired var2x) {
                           }

                           deleteDone = true;
                           lastPushed = "";
                           LOGGER.info("Online-Cosmetics: ausgeschaltet, eigener Eintrag geloescht");
                        }));
                     }
                  } else {
                     deleteDone = false;
                     if (now >= retryAt) {
                        if (token == null) {
                           state = OnlineCosmetics.State.CONNECTING;
                           busy = true;
                           WORKER.execute(() -> run(OnlineCosmetics::login));
                        } else {
                           if (state == OnlineCosmetics.State.CONNECTED) {
                              DiscordLink.tick(now);
                           }

                           String mine = own().toString();
                           if (!mine.equals(pending)) {
                              pending = mine;
                              pendingAt = now;
                           }

                           if ((mine.equals(lastPushed) || !lastPushed.isEmpty() && now - pendingAt < 700L) && now - lastPushAt <= 72000000L) {
                              if (mc.getConnection() != null) {
                                 if (!HOT.isEmpty()) {
                                    List<String> hot = new ArrayList<>(HOT);
                                    HOT.removeAll(hot);
                                    String mineHex = hex(mc.player.getUUID());
                                    boolean meHot = hot.contains(mineHex);
                                    hot.removeIf(u -> u.equals(mineHex) || u.length() != 32 || mc.getConnection().getPlayerInfo(fromHex(u)) == null);
                                    if (hot.size() > 100) {
                                       hot.subList(100, hot.size()).clear();
                                    }

                                    if (!hot.isEmpty() || meHot) {
                                       busy = true;
                                       WORKER.execute(() -> run(() -> lookup(hot, 0, -1)));
                                       return;
                                    }
                                 }

                                 List<String> ask = new ArrayList<>();
                                 List<String> soon = new ArrayList<>();
                                 Set<UUID> near = new HashSet<>();

                                 for (Player p : mc.level.players()) {
                                    near.add(p.getUUID());
                                 }

                                 UUID me = mc.player.getUUID();
                                 boolean farTurn = now - farAt >= 20000L;
                                 boolean far = false;
                                 boolean fresh = false;
                                 List<String> mods = EmoteSync.canWait(now) ? EmoteSync.nearMods(mc) : List.of();
                                 boolean held = !mods.isEmpty();

                                 for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                                    UUID id = info.getProfile().id();
                                    if (id != null && !id.equals(me) && id.version() == 4) {
                                       OnlineCosmetics.Entry e = CACHE.get(id);
                                       long age = e == null ? Long.MAX_VALUE : now - e.fetchedAt();
                                       boolean mod = e != null && e.remote() != null;
                                       boolean seen = near.contains(id);
                                       int misses = e == null ? 0 : e.misses();
                                       long limit = seen
                                          ? (mod ? (held ? Math.max(5000L, every * 2L) : 5000L) : (misses < 5 ? 8000L : 30000L))
                                          : (mod ? 60000L : (misses < 2 ? 15000L : (misses < 6 ? 60000L : 600000L)));
                                       if (age <= limit) {
                                          if (seen && age > limit / 2L) {
                                             soon.add(hex(id));
                                          }
                                       } else {
                                          if (seen) {
                                             ask.add(0, hex(id));
                                          } else if (e != null && !farTurn) {
                                             soon.add(hex(id));
                                          } else {
                                             ask.add(hex(id));
                                          }

                                          if (!seen && e != null && farTurn) {
                                             far = true;
                                          }

                                          if (seen && e == null) {
                                             fresh = true;
                                          }
                                       }
                                    }
                                 }

                                 if (held && !fresh) {
                                    if (!EmoteSync.waiting() && (now - lastLookupAt >= every || gotEmote && EmoteSync.early())) {
                                       gotEmote = false;
                                       if (far) {
                                          farAt = now;
                                       }

                                       LinkedHashSet<String> list = new LinkedHashSet<>(mods);
                                       list.addAll(ask);
                                       list.addAll(soon);
                                       List<String> all = new ArrayList<>(list);
                                       if (all.size() > 100) {
                                          all.subList(100, all.size()).clear();
                                       }

                                       lastLookupAt = now;
                                       EmoteSync.wait(every, (hold, round) -> lookup(all, hold, round));
                                    }
                                 } else if (ask.isEmpty() || lastLookupAt == 0L || now - lastLookupAt >= (fresh ? Math.max(1000L, every / 3L) : every)) {
                                    if (far) {
                                       farAt = now;
                                    }

                                    if (!ask.isEmpty()) {
                                       ask.addAll(soon);
                                    }

                                    if (ask.size() > 100) {
                                       ask.subList(100, ask.size()).clear();
                                    }

                                    if (!ask.isEmpty() || lastLookupAt == 0L || now - lastLookupAt >= 120000L) {
                                       busy = true;
                                       WORKER.execute(() -> run(() -> lookup(ask, 0, -1)));
                                    }
                                 }
                              }
                           } else {
                              busy = true;
                              WORKER.execute(() -> run(() -> push(mine)));
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void run(OnlineCosmetics.Job job) {
      try {
         job.run();
         failures = 0;
      } catch (OnlineCosmetics.NoKey var7) {
         setState(OnlineCosmetics.State.NO_KEY, "");
         retryAt = Util.getMillis() + 600000L;
      } catch (OnlineCosmetics.ServerSaid var8) {
         setState(OnlineCosmetics.State.SERVER_ERROR, var8.getMessage());
         retryAt = Util.getMillis() + 300000L;
      } catch (Exception var9) {
         setState(OnlineCosmetics.State.OFFLINE, var9.getClass().getSimpleName());
         retryAt = Util.getMillis() + Math.min(120000L, 15000L << Math.min(3, failures++));
      } finally {
         busy = false;
      }
   }

   private static void setState(OnlineCosmetics.State s, String d) {
      if (s != state || !d.equals(detail)) {
         LOGGER.info("Online-Cosmetics: {}{}", s, d.isEmpty() ? "" : " (" + d + ")");
      }

      state = s;
      detail = d;
   }

   private static void login() throws Exception {
      Minecraft mc = Minecraft.getInstance();
      UUID id = mc.getUser().getProfileId();
      if (id == null) {
         throw new OnlineCosmetics.NoKey();
      } else {
         token = authenticate(mc, hex(id));
         lastPushed = "";
         setState(OnlineCosmetics.State.CONNECTED, "");
      }
   }

   static JsonObject asAccount(Minecraft mc, String uuid, String method, String path) throws Exception {
      String t = uuid.equals(account) ? token : null;
      if (t == null) {
         for (String x : tokens()) {
            if (x.startsWith(uuid + ".")) {
               t = x;
               break;
            }
         }
      }

      int i = 0;

      while (true) {
         if (t == null) {
            try {
               t = authenticate(mc, uuid);
            } catch (OnlineCosmetics.NoKey var7) {
               return null;
            }
         }

         try {
            return send(method, path, null, t);
         } catch (OnlineCosmetics.SessionExpired var8) {
            saveToken(uuid, null);
            if (i > 0) {
               throw var8;
            }

            t = null;
            i++;
         }
      }
   }

   private static String authenticate(Minecraft mc, String uuid) throws Exception {
      UUID id = mc.getUser().getProfileId();
      if (id != null && hex(id).equals(uuid)) {
         ProfileKeyPair pair = keyPair(mc.getProfileKeyPairManager());
         if (pair == null || !belongsTo(mc, pair, id)) {
            pair = keyPair(freshKeys(mc));
         }

         if (pair == null) {
            throw new OnlineCosmetics.NoKey();
         } else {
            Data data = pair.publicKey().data();
            if (data.hasExpired()) {
               throw new OnlineCosmetics.NoKey();
            } else {
               JsonObject start = post("/v1/auth/start", "{\"uuid\":\"" + uuid + "\"}", null);
               String serverId = start.get("serverId").getAsString();
               Signature sig = Signature.getInstance("SHA256withRSA");
               sig.initSign(pair.privateKey());
               sig.update(("astra-online|" + uuid + "|" + serverId).getBytes(StandardCharsets.UTF_8));
               Encoder b64 = Base64.getEncoder();
               JsonObject b = new JsonObject();
               b.addProperty("uuid", uuid);
               b.addProperty("serverId", serverId);
               b.addProperty("key", b64.encodeToString(data.key().getEncoded()));
               b.addProperty("keyExpires", data.expiresAt().toEpochMilli());
               b.addProperty("keySig", b64.encodeToString(data.keySignature()));
               b.addProperty("sig", b64.encodeToString(sig.sign()));
               JsonObject fin = post("/v1/auth/finish", b.toString(), null);
               String t = fin.get("token").getAsString();
               saveToken(uuid, t);
               return t;
            }
         }
      } else {
         throw new OnlineCosmetics.NoKey();
      }
   }

   private static ProfileKeyPair keyPair(ProfileKeyPairManager keys) {
      try {
         return keys == null ? null : (ProfileKeyPair)((Optional)keys.prepareKeyPair().get(20L, TimeUnit.SECONDS)).orElse(null);
      } catch (Exception var2) {
         return null;
      }
   }

   private static boolean belongsTo(Minecraft mc, ProfileKeyPair pair, UUID id) {
      SignatureValidator mojang = mc.services().profileKeySignatureValidator();
      if (mojang == null) {
         return id.equals(firstAccount);
      } else {
         try {
            ProfilePublicKey.createValidated(mojang, id, pair.publicKey().data());
            return true;
         } catch (Exception var5) {
            return false;
         }
      }
   }

   private static ProfileKeyPairManager freshKeys(Minecraft mc) {
      try {
         String access = mc.getUser().getAccessToken();
         UserApiService api = new YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(access);
         return ProfileKeyPairManager.create(api, mc.getUser(), mc.gameDirectory.toPath());
      } catch (Exception var3) {
         return null;
      }
   }

   private static String withName(String mine) {
      try {
         JsonObject o = JsonParser.parseString(mine).getAsJsonObject();
         o.addProperty("n", Minecraft.getInstance().getUser().getName());
         return o.toString();
      } catch (Exception var2) {
         return mine;
      }
   }

   static boolean askBan(String uuid, String name) throws Exception {
      String q = "/v1/ban?u=" + uuid + (name != null && name.matches("[A-Za-z0-9_]{1,16}") ? "&n=" + name : "");

      try {
         JsonObject o = send("GET", q, null, uuid.equals(account) ? token : null);
         return o.has("b") && o.get("b").getAsInt() == 1;
      } catch (OnlineCosmetics.ServerSaid var4) {
         if (String.valueOf(var4.getMessage()).startsWith("banned")) {
            return true;
         } else {
            throw var4;
         }
      }
   }

   private static void push(String mine) throws Exception {
      try {
         send("PUT", "/v1/me", withName(mine), token);
      } catch (OnlineCosmetics.SessionExpired var2) {
         dropToken();
         return;
      }

      lastPushed = mine;
      lastPushAt = Util.getMillis();
      setState(OnlineCosmetics.State.CONNECTED, "");
   }

   private static void lookup(List<String> uuids, int hold, int round) throws Exception {
      JsonObject body = new JsonObject();
      JsonArray arr = new JsonArray();

      for (String u : uuids) {
         arr.add(u);
      }

      body.add("uuids", arr);
      body.addProperty("w", 1);
      if (hold > 0) {
         body.addProperty("h", hold);
         body.add("k", EmoteSync.known(uuids));
      }

      lastLookupAt = Util.getMillis();

      JsonObject res;
      try {
         res = send("POST", "/v1/lookup", body.toString(), token, hold + 12);
      } catch (OnlineCosmetics.SessionExpired var16) {
         dropToken();
         return;
      }

      if (hold <= 0 || EmoteSync.current(round)) {
         EmoteSync.holdMax = res.has("h") && res.get("h").isJsonPrimitive() ? Math.max(0, Math.min(60, res.get("h").getAsInt())) : 0;
         EmoteSync.liveOk = res.has("live") && res.get("live").isJsonPrimitive() && res.get("live").getAsInt() == 1;
         if (res.has("online") && res.get("online").isJsonPrimitive()) {
            onlineCount = res.get("online").getAsInt();
            onlineAt = Util.getMillis();
         }

         if (res.has("every") && res.get("every").isJsonPrimitive()) {
            every = Math.max(2, Math.min(300, res.get("every").getAsInt())) * 1000L;
         }

         JsonElement me = res.has("me") && res.get("me").isJsonObject() ? res.getAsJsonObject("me").get("t") : null;
         ownText = me != null && me.isJsonPrimitive() && !me.getAsString().isBlank() ? me.getAsString() : null;
         JsonObject players = res.has("players") && res.get("players").isJsonObject() ? res.getAsJsonObject("players") : new JsonObject();
         long now = Util.getMillis();

         for (String u : uuids) {
            UUID id = fromHex(u);
            JsonObject p = players.has(u) && players.get(u).isJsonObject() ? players.getAsJsonObject(u) : null;
            OnlineCosmetics.Remote r = p == null ? null : parse(id, p);
            OnlineCosmetics.Entry old = CACHE.get(id);
            if (r != null && old != null && r.sameLook(old.remote())) {
               r = old.remote();
            }

            if (EmoteSync.read(id, p)) {
               gotEmote = true;
            }

            CACHE.put(
               id,
               new OnlineCosmetics.Entry(
                  r,
                  p == null ? null : ModBadge.read(p),
                  p == null ? null : readLine(p),
                  p == null ? null : readSign(p),
                  p != null && num(extra(p), "l", 0) == 1,
                  now,
                  r != null ? 0 : (old == null ? 1 : Math.min(100, old.misses() + 1))
               )
            );
         }

         setState(OnlineCosmetics.State.CONNECTED, "");
      }
   }

   static void fetchOnline(Consumer<OnlineCosmetics.Online> done) {
      String t = token;
      if (enabled() && t != null) {
         WORKER.execute(() -> {
            OnlineCosmetics.Online out = null;

            try {
               JsonObject res = send("GET", "/v1/online", null, t);
               if (res.has("online")) {
                  onlineCount = res.get("online").getAsInt();
                  onlineAt = Util.getMillis();
               }

               out = readOnline(res);
            } catch (Exception var4) {
               LOGGER.info("Online-Cosmetics: Liste nicht geladen ({})", var4.getMessage() == null ? var4.getClass().getSimpleName() : var4.getMessage());
            }

            done.accept(out);
         });
      } else {
         done.accept(null);
      }
   }

   static OnlineCosmetics.Online readOnline(JsonObject res) {
      List<UUID> ids = new ArrayList<>();

      for (JsonElement e : res.getAsJsonArray("uuids")) {
         String u = e.getAsString();
         if (u.matches("[0-9a-f]{32}") && ids.size() < 200) {
            ids.add(fromHex(u));
         }
      }

      Map<UUID, String> names = new HashMap<>();
      if (res.has("names") && res.get("names").isJsonObject()) {
         for (Map.Entry<String, JsonElement> ex : res.getAsJsonObject("names").entrySet()) {
            String n = ex.getValue().isJsonPrimitive() ? ex.getValue().getAsString() : "";
            if (ex.getKey().matches("[0-9a-f]{32}") && n.matches("[A-Za-z0-9_]{1,16}")) {
               names.put(fromHex(ex.getKey()), n);
            }
         }
      }

      Map<UUID, Integer> tiers = new HashMap<>();
      if (res.has("tiers") && res.get("tiers").isJsonObject()) {
         for (Map.Entry<String, JsonElement> exx : res.getAsJsonObject("tiers").entrySet()) {
            if (exx.getKey().matches("[0-9a-f]{32}")) {
               tiers.put(fromHex(exx.getKey()), num(res.getAsJsonObject("tiers"), exx.getKey(), 0));
            }
         }
      }

      if (res.has("roles") && res.get("roles").isJsonObject()) {
         Map<UUID, DiscordLink.Role> roles = new HashMap<>();

         for (Map.Entry<String, JsonElement> exxx : res.getAsJsonObject("roles").entrySet()) {
            DiscordLink.Role r = DiscordLink.readRole(exxx.getValue());
            if (r != null && exxx.getKey().matches("[0-9a-f]{32}")) {
               roles.put(fromHex(exxx.getKey()), r);
            }
         }

         JsonObject m = res.has("member") && res.get("member").isJsonObject() ? res.getAsJsonObject("member") : new JsonObject();
         List<String> order = new ArrayList<>();
         if (res.has("order") && res.get("order").isJsonArray()) {
            for (JsonElement exxxx : res.getAsJsonArray("order")) {
               order.add(exxxx.getAsString());
            }
         }

         return new OnlineCosmetics.Online(ids, names, roles, new DiscordLink.Role("", "Member", num(m, "c", -1), num(m, "g", -1)), order, tiers);
      } else {
         return new OnlineCosmetics.Online(ids, names, null, null, List.of(), tiers);
      }
   }

   static void ask(String method, String path, BiConsumer<JsonObject, String> done) {
      ask(method, path, null, done);
   }

   static void ask(String method, String path, String json, BiConsumer<JsonObject, String> done) {
      String t = token;
      if (enabled() && t != null) {
         WORKER.execute(() -> {
            JsonObject res = null;
            String err = null;

            try {
               res = send(method, path, json, t);
            } catch (Exception var8) {
               err = var8.getMessage() == null ? var8.getClass().getSimpleName() : var8.getMessage();
               LOGGER.info("Online-Cosmetics: {} {} ging nicht ({})", new Object[]{method, path, err});
            }

            done.accept(res, err);
         });
      } else {
         done.accept(null, null);
      }
   }

   static void sendEmote(String json) throws Exception {
      String t = token;
      if (t != null) {
         send("POST", "/v1/emote", json, t);
      }
   }

   private static void dropToken() {
      String t = token;
      token = null;
      if (t != null) {
         saveToken(t.substring(0, 32), null);
      }

      LOGGER.info("Online-Cosmetics: Sitzung abgelaufen, melde neu an");
   }

   static JsonObject own() {
      ModConfig c = ModConfig.get();
      JsonObject s = new JsonObject();
      List<String> worn = new ArrayList<>();

      for (Cosmetics.Slot slot : Cosmetics.Slot.values()) {
         String id = c.cosmeticsOn && !Cosmetics.hidden(slot) ? share(Cosmetics.selectedId(slot)) : "";
         s.addProperty(slot.name().toLowerCase(Locale.ROOT), id);
         if (!id.isEmpty()) {
            worn.add(id);
         }
      }

      String pet2 = c.cosmeticsOn && !Cosmetics.hidden(Cosmetics.Slot.PET) ? share(Cosmetics.selectedPet2Id()) : "";
      if (pet2.equals(c.cosmeticPet)) {
         pet2 = "";
      }

      s.addProperty("pet2", pet2);
      if (!pet2.isEmpty()) {
         worn.add(pet2);
      }

      JsonObject o = new JsonObject();
      o.add("s", s);
      JsonObject colors = new JsonObject();
      JsonObject heights = new JsonObject();
      JsonObject sizes = new JsonObject();
      JsonObject wl = new JsonObject();
      JsonObject wr = new JsonObject();
      JsonObject names = new JsonObject();

      for (String id : worn) {
         Integer col = c.cosmeticColors.get(id);
         if (col != null) {
            colors.addProperty(id, col & 16777215);
         }

         Integer col2 = c.cosmeticColors.get(id + "#2");
         if (col2 != null) {
            colors.addProperty(id + "#2", col2 & 16777215);
         }

         Float h = c.cosmeticHeights.get(id);
         Cosmetics.Def hd = Cosmetics.byId(id);
         if (h != null && h != 0.0F && (hd == null || hd.slot() != Cosmetics.Slot.PET)) {
            heights.addProperty(id, h);
         }

         Float z = c.cosmeticSizes.get(id);
         Cosmetics.Def def = Cosmetics.byId(id);
         boolean pet = def != null && def.slot() == Cosmetics.Slot.PET;
         if (pet && PetExtras.isBaby(def)) {
            z = Math.max(0.5F, Math.round((z == null ? 1.0F : z) * PetExtras.scale(def) * 100.0F) / 100.0F);
         }

         if (z != null && z != 1.0F) {
            sizes.addProperty(id, z);
         }

         Float l = pet ? PetExtras.wireHat(id) : c.wingLeft.get(id);
         if (l != null && l != 0.0F) {
            wl.addProperty(id, l);
         }

         Float r = pet ? PetExtras.wireGrowth(id) : c.wingRight.get(id);
         if (r != null && (pet || r != 0.0F)) {
            wr.addProperty(id, r);
         }

         String name = pet ? PetName.own(id) : "";
         if (!name.isEmpty()) {
            names.addProperty(id, name);
         }
      }

      o.add("c", colors);
      o.add("h", heights);
      o.add("z", sizes);
      o.add("wl", wl);
      o.add("wr", wr);
      if (names.size() > 0) {
         o.add("q", names);
      }

      PocketPlayer.Look mini = PocketPlayer.share();
      if (mini != null) {
         JsonObject m = new JsonObject();
         m.addProperty("n", mini.name());
         m.addProperty("p", mini.pose());
         m.addProperty("l", mini.left() ? 1 : 0);
         m.addProperty("z", Math.round(mini.size() * 100.0F) / 100.0F);
         o.add("m", m);
      }

      o.add("b", ModBadge.write());
      JsonObject extra = DiscordLink.write();
      if (c.ttShared && TikTokTag.active()) {
         o.add("t", writeLine(TikTokTag.own()));
         String full = c.ttCustom ? TextFilter.clean(c.ttText, 80) : "";
         if (full.length() > 40) {
            extra.addProperty("t", full);
         }

         if (TikTokTag.own().color2() != -1) {
            extra.addProperty("g", TikTokTag.own().color2() & 16777215);
         }

         if (TikTokTag.own().shimmer()) {
            extra.addProperty("a", 1);
         }
      }

      writeVip(extra, s);
      if (extra.size() > 0) {
         o.add("e", extra);
      }

      return o;
   }

   private static JsonObject writeLine(TikTokTag.Line l) {
      JsonObject o = new JsonObject();
      o.addProperty("x", TextFilter.clean(l.name()));
      o.addProperty("k", l.link() ? 1 : 0);
      o.addProperty("f", l.font());
      o.addProperty("b", l.background());
      o.addProperty("c", l.color() & 16777215);
      o.addProperty("r", l.rainbow() ? 1 : 0);
      o.addProperty("s", l.scale());
      o.addProperty("h", l.height());
      return o;
   }

   private static TikTokTag.Line readLine(JsonObject p) {
      if (p.has("t") && p.get("t").isJsonObject()) {
         try {
            JsonObject o = p.getAsJsonObject("t");
            boolean link = o.get("k").getAsInt() == 1;
            JsonObject e = extra(p);
            JsonElement full = link ? null : e.get("t");
            String text = full != null && full.isJsonPrimitive() ? full.getAsString() : o.get("x").getAsString();
            TikTokTag.Line l = new TikTokTag.Line(
               link,
               text,
               o.get("f").getAsString(),
               o.get("b").getAsString(),
               o.get("c").getAsInt(),
               o.get("r").getAsInt() == 1,
               o.get("s").getAsFloat(),
               o.get("h").getAsFloat(),
               num(e, "g", -1),
               num(e, "a", 0) == 1
            );
            return l.name().isEmpty() ? null : l;
         } catch (RuntimeException var7) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static RoleSign.Look readSign(JsonObject p) {
      JsonObject e = extra(p);
      if (e.has("n") && e.get("n").isJsonObject()) {
         try {
            JsonObject n = e.getAsJsonObject("n");
            return RoleSign.of(n.get("n").getAsString(), num(n, "c", -1), num(n, "g", -1), num(n, "z", 100) / 100.0F);
         } catch (RuntimeException var3) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static JsonObject extra(JsonObject p) {
      return p.has("e") && p.get("e").isJsonObject() ? p.getAsJsonObject("e") : new JsonObject();
   }

   private static int num(JsonObject o, String k, int other) {
      try {
         return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : other;
      } catch (RuntimeException var4) {
         return other;
      }
   }

   static String share(String id) {
      return sharable(id) ? id : "";
   }

   public static boolean sharable(String id) {
      return id != null
         && !id.isEmpty()
         && id.matches("[a-z0-9_]{1,64}")
         && !id.startsWith("custom_cape_")
         && !id.equals("spotify_cover_cape")
         && Cosmetics.byId(id) != null;
   }

   static OnlineCosmetics.Remote parse(UUID id, JsonObject p) {
      Map<String, String> slots = new HashMap<>();
      JsonObject s = p.has("s") && p.get("s").isJsonObject() ? p.getAsJsonObject("s") : new JsonObject();

      for (String k : SLOT_KEYS) {
         JsonElement v = s.get(k);
         String str = v != null && v.isJsonPrimitive() ? v.getAsString() : "";
         if (!str.isEmpty()) {
            slots.put(k, str);
         }
      }

      Map<String, Integer> colors = new HashMap<>();
      if (p.has("c") && p.get("c").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("c").entrySet()) {
            if (e.getValue().isJsonPrimitive()) {
               colors.put(e.getKey(), e.getValue().getAsInt() & 16777215 | 0xFF000000);
            }
         }
      }

      Map<String, String> petNames = new HashMap<>();
      if (p.has("q") && p.get("q").isJsonObject()) {
         for (Map.Entry<String, JsonElement> ex : p.getAsJsonObject("q").entrySet()) {
            String text = ex.getValue().isJsonPrimitive() ? TextFilter.clean(ex.getValue().getAsString(), 24) : "";
            if (!text.isEmpty()) {
               petNames.put(ex.getKey(), text);
            }
         }
      }

      return new OnlineCosmetics.Remote(
         id,
         slots,
         colors,
         nums(p, "h", -8.0F, 8.0F),
         nums(p, "z", 0.5F, 1.8F),
         nums(p, "wl", -8.0F, 8.0F),
         nums(p, "wr", -8.0F, 8.0F),
         petNames,
         readPocket(p),
         readVip(p)
      );
   }

   private static PocketPlayer.Look readPocket(JsonObject p) {
      if (p.has("m") && p.get("m").isJsonObject()) {
         try {
            JsonObject m = p.getAsJsonObject("m");
            return new PocketPlayer.Look(m.get("n").getAsString(), m.get("p").getAsString(), num(m, "l", 1) == 1, m.get("z").getAsFloat());
         } catch (RuntimeException var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Map<String, Float> nums(JsonObject o, String k, float min, float max) {
      Map<String, Float> m = new HashMap<>();
      if (o.has(k) && o.get(k).isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(k).entrySet()) {
            if (e.getValue().isJsonPrimitive()) {
               m.put(e.getKey(), Math.max(min, Math.min(max, e.getValue().getAsFloat())));
            }
         }
      }

      return m;
   }

   private static JsonObject post(String path, String json, String auth) throws Exception {
      return send("POST", path, json, auth);
   }

   private static JsonObject send(String method, String path, String json, String auth) throws Exception {
      return send(method, path, json, auth, 12);
   }

   private static JsonObject send(String method, String path, String json, String auth, int seconds) throws Exception {
      List<String> all = urls;
      String base = url;
      if (all.size() > 1 && !base.equals(all.get(0)) && Util.getMillis() >= primaryAgainAt) {
         base = use(all.get(0));
      }

      try {
         return sendTo(base, method, path, json, auth, seconds);
      } catch (IOException var14) {
         IOException e = var14;
         if (all.size() < 2) {
            throw var14;
         } else {
            if (base.equals(all.get(0)) && !(var14 instanceof HttpTimeoutException)) {
               Thread.sleep(2000L);

               try {
                  return sendTo(base, method, path, json, auth, seconds);
               } catch (IOException var13) {
                  e = var13;
               }
            }

            int i = all.indexOf(base);
            String next = all.get((i + 1) % all.size());
            if (next.equals(base)) {
               throw e;
            } else {
               if (!next.equals(all.get(0))) {
                  primaryAgainAt = Util.getMillis() + 180000L;
               }

               LOGGER.info("Online-Cosmetics: {} antwortet nicht ({}), nehme {}", new Object[]{host(base), e.getClass().getSimpleName(), host(next)});

               try {
                  return sendTo(use(next), method, path, json, auth, seconds);
               } catch (IOException var12) {
                  primaryAgainAt = 0L;
                  throw var12;
               }
            }
         }
      }
   }

   private static String use(String base) {
      url = base;
      return base;
   }

   private static String host(String base) {
      return base.replaceFirst("^https?://", "");
   }

   private static JsonObject sendTo(String base, String method, String path, String json, String auth, int seconds) throws Exception {
      Builder b = HttpRequest.newBuilder(URI.create(base + path))
         .timeout(Duration.ofSeconds(seconds))
         .header("Content-Type", "application/json")
         .header("User-Agent", "AstraStyles")
         .method(method, json == null ? BodyPublishers.noBody() : BodyPublishers.ofString(json, StandardCharsets.UTF_8));
      if (auth != null) {
         b.header("Authorization", "Bearer " + auth);
      }

      HttpResponse<String> res = http.send(b.build(), BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (res.statusCode() == 401) {
         throw new OnlineCosmetics.SessionExpired();
      } else {
         int code = res.statusCode();
         if (code >= 500) {
            throw new OnlineCosmetics.ServerDown("HTTP " + code);
         } else {
            JsonObject body;
            try {
               body = JsonParser.parseString(res.body()).getAsJsonObject();
            } catch (Exception var11) {
               throw new OnlineCosmetics.ServerDown("HTTP " + code);
            }

            if (res.statusCode() != 200) {
               String err = body.has("error") ? body.get("error").getAsString() : "?";
               if (res.statusCode() == 403 && err.equals("banned")) {
                  BanCheck.fromServer(true);
               }

               throw new OnlineCosmetics.ServerSaid(err + " (HTTP " + res.statusCode() + ")");
            } else {
               if (auth != null || path.equals("/v1/auth/finish")) {
                  BanCheck.fromServer(false);
               }

               return body;
            }
         }
      }
   }

   static String hex(UUID id) {
      return id.toString().replace("-", "");
   }

   static UUID fromHex(String h) {
      return UUID.fromString(h.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
   }

   private static List<String> readUrls() {
      List<String> out = new ArrayList<>();

      try {
         Optional<Path> p = ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow())
            .findPath("assets/astrax/online-url.txt");
         if (p.isEmpty()) {
            return out;
         }

         for (String line : Files.readAllLines(p.get(), StandardCharsets.UTF_8)) {
            String l = line.replace("\ufeff", "").trim();
            if (l.startsWith("https://")) {
               out.add(l.endsWith("/") ? l.substring(0, l.length() - 1) : l);
            }
         }
      } catch (Exception var5) {
      }

      return List.copyOf(out);
   }

   private static Path tokenFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("online-session.txt");
   }

   private static String readToken() {
      for (String t : tokens()) {
         if (!account.isEmpty() && t.startsWith(account + ".")) {
            return t;
         }
      }

      return null;
   }

   private static List<String> tokens() {
      List<String> out = new ArrayList<>();

      try {
         Path f = tokenFile();
         if (!Files.exists(f)) {
            return out;
         }

         for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
            if (l.trim().matches("[0-9a-f]{32}\\.[0-9]{1,12}\\.[0-9a-f]{64}")) {
               out.add(l.trim());
            }
         }
      } catch (Exception var4) {
      }

      return out;
   }

   private static void saveToken(String who, String t) {
      try {
         Path f = tokenFile();
         List<String> all = tokens();
         all.removeIf(x -> x.startsWith(who + "."));
         if (t != null) {
            all.add(0, t);
         }

         if (all.size() > 10) {
            all.subList(10, all.size()).clear();
         }

         if (all.isEmpty()) {
            Files.deleteIfExists(f);
            return;
         }

         Files.createDirectories(f.getParent());
         Files.writeString(f, String.join("\n", all) + "\n", StandardCharsets.UTF_8);
      } catch (Exception var4) {
      }
   }

   public static void injectForTest(UUID id, String json) {
      JsonObject p = JsonParser.parseString(json).getAsJsonObject();
      CACHE.put(
         id,
         new OnlineCosmetics.Entry(parse(id, p), ModBadge.read(p), readLine(p), readSign(p), num(extra(p), "l", 0) == 1, Util.getMillis() + 3600000L, 0)
      );
   }

   public static void ownTextForTest(String x) {
      ownTextTest = x;
   }

   public static String ownForTest() {
      return own().toString();
   }

   public static String accountForTest() {
      return (account.length() > 6 ? account.substring(0, 6) : account) + " zeichen=" + (token != null) + " " + state;
   }

   public static void clearForTest() {
      CACHE.clear();
      Cosmetics.clearRemote();
      TikTokTag.clearRemote();
      DiscordLink.clearForTest();
      countForTest = false;
      onlineCount = -1;
   }

   public static void countForTest(int n) {
      countForTest = n >= 0;
      onlineCount = n;
      onlineAt = Util.getMillis();
   }

   private record Entry(OnlineCosmetics.Remote remote, ModBadge.Look badge, TikTokTag.Line line, RoleSign.Look sign, boolean live, long fetchedAt, int misses) {
   }

   private interface Job {
      void run() throws Exception;
   }

   private static final class NoKey extends Exception {
   }

   record Online(
      List<UUID> ids, Map<UUID, String> names, Map<UUID, DiscordLink.Role> roles, DiscordLink.Role member, List<String> order, Map<UUID, Integer> tiers
   ) {
   }

   public record Remote(
      UUID id,
      Map<String, String> slots,
      Map<String, Integer> colors,
      Map<String, Float> heights,
      Map<String, Float> sizes,
      Map<String, Float> wingLeft,
      Map<String, Float> wingRight,
      Map<String, String> petNames,
      PocketPlayer.Look pocket,
      OnlineCosmetics.Vip vip
   ) {
      public String slot(String key) {
         return this.slots.getOrDefault(key, "");
      }

      boolean sameLook(OnlineCosmetics.Remote o) {
         return o != null
            && this.slots.equals(o.slots)
            && this.colors.equals(o.colors)
            && this.heights.equals(o.heights)
            && this.sizes.equals(o.sizes)
            && this.wingLeft.equals(o.wingLeft)
            && this.wingRight.equals(o.wingRight)
            && this.petNames.equals(o.petNames)
            && Objects.equals(this.pocket, o.pocket)
            && this.vip.equals(o.vip);
      }
   }

   private static final class ServerDown extends IOException {
      ServerDown(String what) {
         super(what);
      }
   }

   private static final class ServerSaid extends Exception {
      ServerSaid(String what) {
         super(what);
      }
   }

   private static final class SessionExpired extends Exception {
   }

   public static enum State {
      IDLE,
      CONNECTING,
      CONNECTED,
      NO_KEY,
      OFFLINE,
      SERVER_ERROR;
   }

   public record Vip(boolean ride, int throne, int throneColor, String cape, int capeFx, String wings) {
      static final OnlineCosmetics.Vip NONE = new OnlineCosmetics.Vip(false, 0, 0, "", 0, "");
   }
}
