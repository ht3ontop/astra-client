package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.UserApiService;
//#if MC < 26.3
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
//#endif
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

/**
 * Account switcher, skin changer and cape changer.
 *
 * Signing in uses Microsoft's device code flow with the client id Minecraft itself uses for
 * login.live.com: astra shows a code, you type it on microsoft.com/link in your own browser, and astra
 * only ever gets tokens (never your password). The tokens are kept in config/astra/accounts.json on this
 * PC so you can switch without signing in again; on Windows they are locked for your Windows user first
 * ({@link SealedTokens}, DPAPI). They only ever go to Microsoft / Xbox / Mojang, never to Astra's server.
 */
public final class Accounts {
   private static final String CLIENT_ID = "00000000402b5328";
   private static final String SCOPE = "service::user.auth.xboxlive.com::MBI_SSL";

   public static final class Account {
      public final UUID uuid;
      public String name;
      String refreshToken;
      String mcToken;
      long mcExpires;
      /** The tokens as saved, locked for this Windows user (null: not locked yet / not on Windows). */
      String refreshSealed;
      String mcSealed;

      Account(UUID uuid, String name, String refreshToken, String mcToken, long mcExpires) {
         this.uuid = uuid;
         this.name = name;
         this.refreshToken = refreshToken;
         this.mcToken = mcToken;
         this.mcExpires = mcExpires;
      }
   }

   /** The code to type on microsoft.com/link while signing in. */
   public record DeviceCode(String userCode, String verificationUri, String deviceCode, int interval, long expiresAt) {
   }

   public record Skin(String url, String variant) {
   }

   public record Cape(String id, String alias, String url, boolean active) {
   }

   public record Profile(UUID id, String name, Skin skin, List<Cape> capes) {
   }

   private static final List<Account> ACCOUNTS = new CopyOnWriteArrayList<>();
   private static boolean loaded;
   /** The account the launcher started the game with, so you can always switch back to it. */
   private static User launcherUser;

   private static Boolean switcher;

   /**
    * False in builds without the account switcher (the jar carries assets/astra/no_account_switcher):
    * no account card on the title screen and no account list in the menu; skins and capes stay.
    */
   public static boolean switcherEnabled() {
      if (switcher == null) {
         switcher = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("astra")
            .flatMap(m -> m.findPath("assets/astra/no_account_switcher")).isEmpty();
      }

      return switcher;
   }

   private Accounts() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("accounts.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      launcherUser = Minecraft.getInstance().getUser();
      boolean legacy = false;
      try {
         if (Files.isRegularFile(file())) {
            for (JsonElement e : JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonArray()) {
               try {
                  JsonObject o = e.getAsJsonObject();
                  // Locked tokens stay locked until the account is used (switchTo): nothing is opened at start.
                  Account a = new Account(
                     UUID.fromString(o.get("uuid").getAsString()),
                     o.get("name").getAsString(),
                     o.has("refresh") ? o.get("refresh").getAsString() : null,
                     o.has("mc") ? o.get("mc").getAsString() : null,
                     o.has("mc_expires") ? o.get("mc_expires").getAsLong() : 0L
                  );
                  a.refreshSealed = o.has("refresh_sealed") ? o.get("refresh_sealed").getAsString() : null;
                  a.mcSealed = o.has("mc_sealed") ? o.get("mc_sealed").getAsString() : null;
                  if (a.refreshToken == null && a.refreshSealed == null) {
                     throw new IllegalStateException("no sign-in saved");
                  }

                  legacy |= a.refreshToken != null && SealedTokens.available();
                  ACCOUNTS.add(a);
               } catch (Exception bad) {
                  AstraClient.LOGGER.warn("Skipped an unreadable entry in accounts.json: {}", bad.toString());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read accounts.json: {}", e.toString());
      }

      if (legacy) {
         // Written by an older Astra with the tokens as plain text: lock them now (once).
         save();
      }
   }

   private static synchronized void save() {
      JsonArray arr = new JsonArray();
      for (Account a : ACCOUNTS) {
         JsonObject o = new JsonObject();
         o.addProperty("uuid", a.uuid.toString());
         o.addProperty("name", a.name);
         if (a.refreshSealed == null) {
            a.refreshSealed = SealedTokens.seal(a.refreshToken);
         }

         if (a.refreshSealed != null) {
            o.addProperty("refresh_sealed", a.refreshSealed);
         } else if (a.refreshToken != null) {
            o.addProperty("refresh", a.refreshToken); // no DPAPI on this system
         }

         if (a.mcSealed == null && a.mcToken != null) {
            a.mcSealed = SealedTokens.seal(a.mcToken);
         }

         if (a.mcSealed != null || a.mcToken != null) {
            if (a.mcSealed != null) {
               o.addProperty("mc_sealed", a.mcSealed);
            } else {
               o.addProperty("mc", a.mcToken);
            }

            o.addProperty("mc_expires", a.mcExpires);
         }

         arr.add(o);
      }

      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), arr.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save accounts.json: {}", e.toString());
      }
   }

   public static List<Account> list() {
      load();
      return List.copyOf(ACCOUNTS);
   }

   public static User launcherUser() {
      load();
      return launcherUser;
   }

   public static UUID current() {
      return Minecraft.getInstance().getUser().getProfileId();
   }

   /**
    * A settings file of the signed-in account: config/astra/accounts/&lt;uuid&gt;/&lt;name&gt;. Every account has its own
    * cosmetics, emote wheel, tints and photo cape. The first account that asks takes over the old shared file
    * (once), so nothing you set up before is lost.
    */
   public static Path dataFile(String name) {
      Path base = FabricLoader.getInstance().getConfigDir().resolve("astra");
      UUID id = null;
      try {
         id = Minecraft.getInstance().getUser() == null ? null : Minecraft.getInstance().getUser().getProfileId();
      } catch (Exception ignored) {
      }

      if (id == null) {
         return base.resolve(name);
      }

      Path f = base.resolve("accounts").resolve(id.toString()).resolve(name);
      Path legacy = base.resolve(name);
      Path claimed = base.resolve("accounts").resolve(".claimed_" + name);
      try {
         if (!Files.exists(f) && Files.isRegularFile(legacy) && !Files.exists(claimed)) {
            Files.createDirectories(f.getParent());
            Files.copy(legacy, f);
            Files.writeString(claimed, id.toString());
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't move {} to the account folder: {}", name, e.toString());
      }

      return f;
   }

   /** The signed-in account changed: everything that is saved per account is read again for the new one. */
   static void reloadAccountData() {
      com.astra.studio.config.AccountCosmetics.apply(com.astra.studio.config.ModConfig.get());
      Cosmetics.reloadForAccount();
      Emotes.reloadForAccount();
      Extras.reloadForAccount();
      PhotoCapes.reloadForAccount();
      Shop.reloadForAccount();
      Advent.reset();
      Social.reloadForAccount();
      Rewards.reloadForAccount();
   }

   public static void remove(UUID id) {
      load();
      ACCOUNTS.removeIf(a -> a.uuid.equals(id));
      save();
   }

   // --- HTTP helpers --------------------------------------------------------------------------------

   private static String form(Map<String, String> fields) {
      return fields.entrySet()
         .stream()
         .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
         .collect(Collectors.joining("&"));
   }

   private static HttpResponse<String> postForm(String url, Map<String, String> fields) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(20L))
         .header("content-type", "application/x-www-form-urlencoded")
         .POST(BodyPublishers.ofString(form(fields)))
         .build();
      return Stats.HTTP.send(req, BodyHandlers.ofString());
   }

   private static JsonObject postJson(String url, JsonObject body, String bearer) throws Exception {
      HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(20L))
         .header("content-type", "application/json")
         .header("accept", "application/json")
         .POST(BodyPublishers.ofString(body.toString()));
      if (bearer != null) {
         b.header("authorization", "Bearer " + bearer);
      }

      HttpResponse<String> r = Stats.HTTP.send(b.build(), BodyHandlers.ofString());
      JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
      if (r.statusCode() / 100 != 2) {
         throw new IllegalStateException(explain(url, r.statusCode(), o));
      }

      return o;
   }

   private static String explain(String url, int code, JsonObject o) {
      if (o.has("XErr")) {
         long x = o.get("XErr").getAsLong();
         if (x == 2148916233L) {
            return "this Microsoft account has no Xbox profile yet (sign in once on xbox.com)";
         } else if (x == 2148916238L) {
            return "child account: an adult has to add it to a Microsoft family first";
         } else if (x == 2148916227L || x == 2148916229L) {
            return "Xbox Live is blocked for this account";
         }

         return "Xbox said " + x;
      }

      if (url.contains("minecraftservices") && code == 404) {
         return "this account doesn't own Minecraft Java";
      }

      String msg = o.has("errorMessage") ? o.get("errorMessage").getAsString() : o.has("error") ? o.get("error").getAsString() : "";
      return "the login server said " + code + (msg.isEmpty() ? "" : " (" + msg + ")");
   }

   // --- signing in --------------------------------------------------------------------------------

   /** Only Microsoft's own page is ever opened for the code (whatever the answer says): microsoft.com/link. */
   static String officialLink(String uri) {
      try {
         URI u = URI.create(uri);
         String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
         if ("https".equals(u.getScheme()) && (host.equals("microsoft.com") || host.equals("www.microsoft.com") || host.equals("login.live.com"))) {
            return uri;
         }
      } catch (Exception ignored) {
      }

      return "https://www.microsoft.com/link";
   }

   /** Step 1: asks Microsoft for a code you type on microsoft.com/link. */
   public static CompletableFuture<DeviceCode> startLogin() {
      return CompletableFuture.supplyAsync(() -> {
         try {
            HttpResponse<String> r = postForm(
               "https://login.live.com/oauth20_connect.srf", Map.of("client_id", CLIENT_ID, "scope", SCOPE, "response_type", "device_code")
            );
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            if (!o.has("user_code")) {
               throw new IllegalStateException("Microsoft said " + r.statusCode());
            }

            return new DeviceCode(
               o.get("user_code").getAsString(),
               officialLink(o.get("verification_uri").getAsString()),
               o.get("device_code").getAsString(),
               o.has("interval") ? o.get("interval").getAsInt() : 5,
               System.currentTimeMillis() + o.get("expires_in").getAsLong() * 1000L
            );
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException("can't reach Microsoft", e);
         }
      });
   }

   /** Step 2: waits until you entered the code, then signs in to Xbox and Minecraft and saves the account. */
   public static CompletableFuture<Account> finishLogin(DeviceCode code) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            while (System.currentTimeMillis() < code.expiresAt()) {
               Thread.sleep(code.interval() * 1000L);
               HttpResponse<String> r = postForm(
                  "https://login.live.com/oauth20_token.srf",
                  Map.of("client_id", CLIENT_ID, "device_code", code.deviceCode(), "grant_type", "urn:ietf:params:oauth:grant-type:device_code")
               );
               JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
               if (o.has("access_token")) {
                  return signIn(o.get("access_token").getAsString(), o.get("refresh_token").getAsString());
               }

               String err = o.has("error") ? o.get("error").getAsString() : "";
               if (err.equals("slow_down")) {
                  Thread.sleep(5000L);
               } else if (!err.equals("authorization_pending")) {
                  throw new IllegalStateException(err.equals("expired_token") ? "the code ran out, try again" : "Microsoft said " + err);
               }
            }

            throw new IllegalStateException("the code ran out, try again");
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException(e.getMessage() == null ? e.toString() : e.getMessage(), e);
         }
      });
   }

   /** Microsoft token -> Xbox Live -> XSTS -> Minecraft token + profile; stores (or updates) the account. */
   private static Account signIn(String msToken, String refreshToken) throws Exception {
      JsonObject xbl = null;
      Exception last = null;
      // Tokens from this login.live.com flow go to Xbox as they are; "d=" is the form for Azure tokens.
      for (String ticket : new String[]{msToken, "t=" + msToken, "d=" + msToken}) {
         try {
            JsonObject props = new JsonObject();
            props.addProperty("AuthMethod", "RPS");
            props.addProperty("SiteName", "user.auth.xboxlive.com");
            props.addProperty("RpsTicket", ticket);
            JsonObject body = new JsonObject();
            body.add("Properties", props);
            body.addProperty("RelyingParty", "http://auth.xboxlive.com");
            body.addProperty("TokenType", "JWT");
            xbl = postJson("https://user.auth.xboxlive.com/user/authenticate", body, null);
            break;
         } catch (Exception e) {
            last = e;
         }
      }

      if (xbl == null) {
         throw last;
      }

      JsonObject xp = new JsonObject();
      xp.addProperty("SandboxId", "RETAIL");
      JsonArray userTokens = new JsonArray();
      userTokens.add(xbl.get("Token").getAsString());
      xp.add("UserTokens", userTokens);
      JsonObject xb = new JsonObject();
      xb.add("Properties", xp);
      xb.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
      xb.addProperty("TokenType", "JWT");
      JsonObject xsts = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xb, null);
      String uhs = xsts.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();
      JsonObject mb = new JsonObject();
      mb.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xsts.get("Token").getAsString());
      JsonObject mc = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mb, null);
      String mcToken = mc.get("access_token").getAsString();
      long expires = System.currentTimeMillis() + mc.get("expires_in").getAsLong() * 1000L;
      Profile p = profile(mcToken);
      load();
      Account a = ACCOUNTS.stream().filter(x -> x.uuid.equals(p.id())).findFirst().orElse(null);
      if (a == null) {
         a = new Account(p.id(), p.name(), refreshToken, mcToken, expires);
         ACCOUNTS.add(a);
      } else {
         a.name = p.name();
         a.refreshToken = refreshToken;
         a.mcToken = mcToken;
         a.mcExpires = expires;
         a.refreshSealed = null;
         a.mcSealed = null;
      }

      save();
      return a;
   }

   /** A fresh Minecraft token for a saved account (signing in again silently with its refresh token). */
   private static String token(Account a) throws Exception {
      if (a.mcToken == null && a.mcSealed != null && a.mcExpires - System.currentTimeMillis() > 600000L) {
         a.mcToken = SealedTokens.open(a.mcSealed);
      }

      if (a.mcToken != null && a.mcExpires - System.currentTimeMillis() > 600000L) {
         return a.mcToken;
      }

      if (a.refreshToken == null && a.refreshSealed != null) {
         a.refreshToken = SealedTokens.open(a.refreshSealed);
      }

      if (a.refreshToken == null) {
         throw new IllegalStateException("please add " + a.name + " again (its sign-in can't be opened on this PC)");
      }

      HttpResponse<String> r = postForm(
         "https://login.live.com/oauth20_token.srf",
         Map.of("client_id", CLIENT_ID, "refresh_token", a.refreshToken, "grant_type", "refresh_token", "scope", SCOPE)
      );
      JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
      if (!o.has("access_token")) {
         throw new IllegalStateException("please add " + a.name + " again (Microsoft sign-in expired)");
      }

      return signIn(o.get("access_token").getAsString(), o.get("refresh_token").getAsString()).mcToken;
   }

   // --- switching ---------------------------------------------------------------------------------

   /** Switches the game to a saved account. Completes with null on success, otherwise the reason. */
   public static CompletableFuture<String> switchTo(Account a) {
      if (Minecraft.getInstance().level != null) {
         return CompletableFuture.completedFuture("Leave your world or server first");
      }

      return CompletableFuture.supplyAsync(() -> {
         try {
            String tok = token(a);
            User user = new User(a.name, a.uuid, tok, Optional.empty(), Optional.empty());
            CompletableFuture<String> done = new CompletableFuture<>();
            Minecraft.getInstance().execute(() -> {
               try {
                  apply(user);
                  done.complete(null);
               } catch (Exception e) {
                  done.complete("couldn't switch: " + e.getMessage());
               }
            });
            return done.join();
         } catch (Exception e) {
            return e.getMessage() == null ? e.toString() : e.getMessage();
         }
      });
   }

   /** A fresh Minecraft token for the account (fixes "Invalid session"), then switches to it. */
   public static CompletableFuture<String> refreshAndSwitch(Account a) {
      a.mcExpires = 0L;
      return switchTo(a);
   }

   /** Back to the account the launcher started the game with. */
   public static String switchToLauncher() {
      if (Minecraft.getInstance().level != null) {
         return "Leave your world or server first";
      }

      apply(launcherUser());
      return null;
   }

   private static void apply(User user) {
      Minecraft c = Minecraft.getInstance();
      // the switch animation over the menu: old head out, new head in
      AccountSwitchFx.play(c.getUser().getName(), user.getName());
      com.astra.mixin.MinecraftClientAccessor acc = (com.astra.mixin.MinecraftClientAccessor)c;
      UserApiService api;
      try {
         //#if MC >= 26.3
         //$$ api = com.mojang.authlib.services.MinecraftServicesDiscoveryService.create(c.getProxy()).createUserApiService(user.getAccessToken());
         //#else
         api = new YggdrasilAuthenticationService(c.getProxy()).createUserApiService(user.getAccessToken());
         //#endif
      } catch (Exception e) {
         api = UserApiService.OFFLINE;
      }

      acc.astra$setUser(user);
      acc.astra$setUserApiService(api);
      acc.astra$setProfileKeys(net.minecraft.client.multiplayer.ProfileKeyPairManager.create(api, user, c.gameDirectory.toPath()));
      UserApiService fetch = api;
      acc.astra$setUserProperties(CompletableFuture.supplyAsync(() -> {
         try {
            return fetch.fetchProperties();
         } catch (Exception e) {
            return UserApiService.OFFLINE_PROPERTIES;
         }
      }));
      // Minecraft keeps the profile (skin, name) it fetched at start-up: the new account's, right away with its
      // name, and its skin as soon as Mojang answered (else the wardrobe and title screen still showed the old one).
      com.mojang.authlib.GameProfile bare = new com.mojang.authlib.GameProfile(user.getProfileId(), user.getName());
      acc.astra$setProfileFuture(CompletableFuture.completedFuture(new com.mojang.authlib.yggdrasil.ProfileResult(bare)));
      UUID switched = user.getProfileId();
      CompletableFuture.supplyAsync(() -> {
         try {
            return c.services().sessionService().fetchProfile(switched, true);
         } catch (Exception e) {
            return null;
         }
      }, net.minecraft.util.Util.nonCriticalIoPool()).thenAcceptAsync(full -> {
         if (full != null && switched.equals(c.getUser().getProfileId())) {
            acc.astra$setProfileFuture(CompletableFuture.completedFuture(full));
            com.astra.gui.TitleWardrobe.forgetSkin();
         }
      }, c);
      com.astra.gui.TitleWardrobe.forgetSkin();
      // Each account has its own cosmetics, emotes and extras: load the new account's before telling the backend.
      reloadAccountData();
      // astra's own backend learns about the new account (badge, cosmetics, friends).
      Badges.registerNow();
      AstraClient.LOGGER.info("Switched account to {}", user.getName());
      // The new account's real skin, for the wardrobe's skin list (each account has its own).
      currentProfile().exceptionally(e -> null);
   }

   /** Any player's skin by name (Mojang's public API): the texture URL and whether the arms are slim. */
   public static CompletableFuture<SkinHistory.Entry> skinOfName(String name) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(8)).build();
            String n = java.net.URLEncoder.encode(name.trim(), StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.mojang.com/users/profiles/minecraft/" + n))
               .timeout(java.time.Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200 || r.body().isBlank()) {
               throw new IllegalStateException("no player called " + name.trim());
            }
            String id = JsonParser.parseString(r.body()).getAsJsonObject().get("id").getAsString();
            HttpResponse<String> pr = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + id))
               .timeout(java.time.Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            JsonObject po = JsonParser.parseString(pr.body()).getAsJsonObject();
            for (com.google.gson.JsonElement el : po.getAsJsonArray("properties")) {
               JsonObject prop = el.getAsJsonObject();
               if (!"textures".equals(prop.get("name").getAsString())) {
                  continue;
               }
               JsonObject tex = JsonParser.parseString(new String(java.util.Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8))
                  .getAsJsonObject().getAsJsonObject("textures");
               JsonObject skin = tex == null ? null : tex.getAsJsonObject("SKIN");
               if (skin != null && skin.has("url")) {
                  boolean slim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
                  return new SkinHistory.Entry(skin.get("url").getAsString().replace("http://", "https://"), slim, System.currentTimeMillis());
               }
            }
            throw new IllegalStateException(name.trim() + " wears the default skin");
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException("couldn't reach Mojang: " + e.getMessage());
         }
      });
   }

   // --- skin and cape -----------------------------------------------------------------------------

   private static String currentToken() {
      return Minecraft.getInstance().getUser().getAccessToken();
   }

   /** The signed-in account's profile: skin and the capes it owns. */
   public static CompletableFuture<Profile> currentProfile() {
      return CompletableFuture.supplyAsync(() -> {
         try {
            return profile(currentToken());
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
         }
      });
   }

   private static Profile profile(String token) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"))
         .timeout(Duration.ofSeconds(20L))
         .header("authorization", "Bearer " + token)
         .build();
      HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
      JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
      if (r.statusCode() == 401) {
         throw new IllegalStateException("This account isn't signed in with Microsoft (offline). Add a Microsoft account on the left to change skin and cape.");
      } else if (r.statusCode() != 200) {
         throw new IllegalStateException(explain("minecraftservices", r.statusCode(), o));
      }

      return parseProfile(o);
   }

   private static Profile parseProfile(JsonObject o) {
      String raw = o.get("id").getAsString();
      UUID id = UUID.fromString(raw.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
      Skin skin = null;
      if (o.has("skins")) {
         for (JsonElement e : o.getAsJsonArray("skins")) {
            JsonObject s = e.getAsJsonObject();
            if ("ACTIVE".equals(s.get("state").getAsString())) {
               skin = new Skin(s.get("url").getAsString(), s.has("variant") ? s.get("variant").getAsString().toLowerCase() : "classic");
            }
         }
      }

      List<Cape> capes = new ArrayList<>();
      if (o.has("capes")) {
         for (JsonElement e : o.getAsJsonArray("capes")) {
            JsonObject c = e.getAsJsonObject();
            capes.add(new Cape(
               c.get("id").getAsString(),
               c.has("alias") ? c.get("alias").getAsString() : "Cape",
               c.get("url").getAsString(),
               "ACTIVE".equals(c.get("state").getAsString())
            ));
         }
      }

      return new Profile(id, o.get("name").getAsString(), skin, capes);
   }

   /** Uploads a skin PNG (64x64 or 64x32) for the signed-in account. */
   public static CompletableFuture<Profile> uploadSkin(Path png, boolean slim) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            byte[] data = Files.readAllBytes(png);
            String boundary = "astra" + UUID.randomUUID().toString().replace("-", "");
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            String head = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + (slim ? "slim" : "classic") + "\r\n"
               + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n";
            body.write(head.getBytes(StandardCharsets.UTF_8));
            body.write(data);
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
               .timeout(Duration.ofSeconds(30L))
               .header("authorization", "Bearer " + currentToken())
               .header("content-type", "multipart/form-data; boundary=" + boundary)
               .POST(BodyPublishers.ofByteArray(body.toByteArray()))
               .build();
            return answer(Stats.HTTP.send(req, BodyHandlers.ofString()));
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
         }
      });
   }

   /** Wears a skin that's already on Mojang's texture server again (from the skin history). */
   public static CompletableFuture<Profile> setSkinUrl(String url, boolean slim) {
      JsonObject o = new JsonObject();
      o.addProperty("variant", slim ? "slim" : "classic");
      o.addProperty("url", url.replace("https://", "http://"));
      return send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
         .header("content-type", "application/json").POST(BodyPublishers.ofString(o.toString())));
   }

   public static CompletableFuture<Profile> resetSkin() {
      return send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins/active")).DELETE());
   }

   /** Shows one of your capes, or none (null). */
   public static CompletableFuture<Profile> setCape(String capeId) {
      HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/capes/active"));
      if (capeId == null) {
         b.DELETE();
      } else {
         JsonObject o = new JsonObject();
         o.addProperty("capeId", capeId);
         b.header("content-type", "application/json").PUT(BodyPublishers.ofString(o.toString()));
      }

      return send(b);
   }

   private static CompletableFuture<Profile> send(HttpRequest.Builder b) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            return answer(Stats.HTTP.send(b.timeout(Duration.ofSeconds(20L)).header("authorization", "Bearer " + currentToken()).build(), BodyHandlers.ofString()));
         } catch (RuntimeException e) {
            throw e;
         } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
         }
      });
   }

   private static Profile answer(HttpResponse<String> r) {
      JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
      if (r.statusCode() / 100 != 2) {
         if (r.statusCode() == 401) {
            throw new IllegalStateException("not signed in to Minecraft (offline account?)");
         }

         throw new IllegalStateException(explain("minecraftservices", r.statusCode(), o));
      }

      Profile p = o.has("id") ? parseProfile(o) : null;
      // Every skin the account wears goes into the wardrobe's skin history.
      if (p != null && p.skin() != null && p.id() != null) {
         // Kept per account: the profile says whose skin it is.
         SkinHistory.record(p.id().toString(), p.skin().url(), "SLIM".equalsIgnoreCase(p.skin().variant()));
      }
      return p;
   }
}
