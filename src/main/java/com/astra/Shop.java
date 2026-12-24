package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;

/**
 * Tokens and owned cosmetics. Every cosmetic is bought with tokens (VIP or not); admins hand tokens
 * out in the admin panel. The backend only lets you wear what you own, so this is just the client's
 * view of it: balance, prices and what you already have.
 */
public final class Shop {
   public static final Map<String, Integer> DEFAULT_PRICES = Map.ofEntries(
      Map.entry("cape", 800), Map.entry("wings", 1200), Map.entry("overlay", 500), Map.entry("mini", 900), Map.entry("pet", 1200), Map.entry("back", 900), Map.entry("face", 700), Map.entry("waist", 600), Map.entry("costume", 1500),
      Map.entry("nametag", 500), Map.entry("hat", 800), Map.entry("aura", 500), Map.entry("trail", 500), Map.entry("emote", 700)
   );
   private static final Map<String, Integer> PRICES = new ConcurrentHashMap<>(DEFAULT_PRICES);
   private static final Set<String> OWNED = ConcurrentHashMap.newKeySet();
   /** Cosmetics and emotes the admins switched off ("kind:id"); they don't show up anywhere. */
   private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();
   /** Prices the admins set for single items ("kind:id"), over the price of their kind. */
   private static final Map<String, Integer> ITEM_PRICES = new ConcurrentHashMap<>();
   private static volatile int plusPrice = 2500;
   private static volatile int plusDays = 2;
   private static volatile int tokens;
   private static volatile boolean loaded;
   private static volatile long lastRefresh;
   private static volatile String error;
   /** Counts account switches: an answer that was asked for by the previous account is dropped. */
   private static volatile int account;

   private Shop() {
   }

   /** Can be bought right now: always - there is no Item Shop, every cosmetic and emote can be bought any time with tokens. */
   public static boolean inShop(String kind, Object id) {
      return true;
   }

   public static int plusPrice() {
      return plusPrice;
   }

   public static int plusDays() {
      return plusDays;
   }

   /** Buys Astra+ for tokens (plusDays more days). Completes with null on success, else the reason. */
   public static CompletableFuture<String> buyPlus() {
      return call("/api/shop/buy_plus", new JsonObject()).thenApply(o -> {
         apply(o);
         Vip.refresh();
         return (String)null;
      }).exceptionally(Shop::reason);
   }

   public static int tokens() {
      return tokens;
   }

   public static boolean loaded() {
      return loaded;
   }

   public static String error() {
      return error;
   }

   public static int price(String kind) {
      return PRICES.getOrDefault(kind, 0);
   }

   public static int price(String kind, Object id) {
      Integer own = ITEM_PRICES.get(kind + ":" + id);
      return own != null ? own : price(kind);
   }

   public static boolean disabled(String kind, Object id) {
      return DISABLED.contains(kind + ":" + id);
   }

   /** Photo capes are always yours; everything else has to be bought. */
   public static boolean owns(String kind, Object id) {
      if (kind.equals("cape") && String.valueOf(id).equals("8990")) {
         return true;
      }

      if (kind.equals("cape") && (Vip.owner() || Vip.admin()) && id instanceof Number n && Cosmetics.isMcCape(Cosmetics.byId(n.intValue()))) {
         return true;
      }

      if (kind.equals("emote") && Emotes.everything()) {
         return true;
      }

      return OWNED.contains(kind + ":" + id);
   }

   /** Another account is signed in: its tokens and owned items come from the backend again. */
   static void reloadForAccount() {
      account++;
      OWNED.clear();
      tokens = 0;
      loaded = false;
      refresh(true);
   }

   /** Asks the backend again (at most every few seconds unless forced). */
   public static void refresh(boolean force) {
      long now = System.currentTimeMillis();
      if (!force && now - lastRefresh < 5000L) {
         return;
      }

      lastRefresh = now;
      int asked = account;
      call("/api/shop/state", new JsonObject()).thenAccept(o -> {
         if (asked == account) {
            apply(o);
         }
      }).exceptionally(e -> {
         error = reason(e);
         return null;
      });
   }

   /** Buys one cosmetic. Completes with null on success, else the reason. */
   public static CompletableFuture<String> buy(String kind, Object id) {
      JsonObject b = new JsonObject();
      b.addProperty("kind", kind);
      b.addProperty("id", String.valueOf(id));
      return call("/api/shop/buy", b).thenApply(o -> {
         apply(o);
         return (String)null;
      }).exceptionally(Shop::reason);
   }

   private static void apply(JsonObject o) {
      if (o.has("tokens")) {
         tokens = o.get("tokens").getAsInt();
      }

      if (o.has("owned") && o.get("owned").isJsonArray()) {
         OWNED.clear();
         for (JsonElement e : o.getAsJsonArray("owned")) {
            OWNED.add(e.getAsString());
         }
      }

      if (o.has("disabled") && o.get("disabled").isJsonArray()) {
         DISABLED.clear();
         for (JsonElement e : o.getAsJsonArray("disabled")) {
            DISABLED.add(e.getAsString());
         }
      }

      if (o.has("item_prices") && o.get("item_prices").isJsonObject()) {
         ITEM_PRICES.clear();
         for (var en : o.getAsJsonObject("item_prices").entrySet()) {
            ITEM_PRICES.put(en.getKey(), en.getValue().getAsInt());
         }
      }

      if (o.has("plus_price") && o.has("plus_days")) {
         plusPrice = o.get("plus_price").getAsInt();
         plusDays = o.get("plus_days").getAsInt();
      }

      if (o.has("prices") && o.get("prices").isJsonObject()) {
         for (var en : o.getAsJsonObject("prices").entrySet()) {
            PRICES.put(en.getKey(), en.getValue().getAsInt());
         }
      }

      loaded = true;
      error = null;
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      String m = t.getMessage() == null ? "can't reach the Astra website" : t.getMessage();
      // The Item Shop is gone (1.46): a server that still says so runs old code and needs a restart.
      if (m.contains("Item Shop")) {
         return "the Astra server still runs an old version (restart needed) - buying works again after that";
      }

      return m;
   }

   /** A signed-in request to the backend (uuid + install secret); fails with the backend's error. */
   public static CompletableFuture<JsonObject> call(String path, JsonObject extra) {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      JsonObject body = new JsonObject();
      body.addProperty("uuid", me == null ? "" : me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      extra.entrySet().forEach(en -> body.add(en.getKey(), en.getValue()));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         JsonObject o = r.body().isEmpty() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         if (r.statusCode() == 402 && o.has("tokens")) {
            tokens = o.get("tokens").getAsInt();
         }

         if (r.statusCode() != 200) {
            throw new IllegalStateException(o.has("error") ? o.get("error").getAsString() : "the website said " + r.statusCode());
         }

         return o;
      });
   }
}
