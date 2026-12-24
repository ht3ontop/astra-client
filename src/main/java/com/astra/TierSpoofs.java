package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * Tier spoofs from the admin panel: a Minecraft name gets the tier the admins set on MCTiers / PvPTiers, for every
 * Astra player (the backend's /api/tierspoofs). They are laid over the real list: only the spoofed modes change,
 * the other modes of that player stay real.
 */
public final class TierSpoofs {
   /** One list of one player: the Global Rank (0 = not set) and the spoofed modes. */
   record Entry(int overall, Map<String, TierLists.Ranking> rankings) {
   }

   private static volatile Map<String, Map<String, Entry>> players = Map.of();
   private static volatile long lastAsk;

   private TierSpoofs() {
   }

   /** Asks the backend again at most every five minutes. */
   static void refreshSoon() {
      long now = System.currentTimeMillis();
      if (Backend.URL.isEmpty() || now - lastAsk < 300_000L) {
         return;
      }

      lastAsk = now;
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/tierspoofs")).timeout(Duration.ofSeconds(10L))
            .header("User-Agent", "Astra Client (tiers)").GET().build();
         Stats.HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
            if (r.statusCode() == 200) {
               players = parse(r.body());
            }
         }).exceptionally(e -> {
            lastAsk = 0L;
            return null;
         });
      } catch (Exception e) {
         lastAsk = 0L;
      }
   }

   static Map<String, Map<String, Entry>> parse(String body) {
      Map<String, Map<String, Entry>> out = new LinkedHashMap<>();
      try {
         JsonObject all = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("players");
         for (Map.Entry<String, JsonElement> p : all.entrySet()) {
            Map<String, Entry> lists = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> l : p.getValue().getAsJsonObject().entrySet()) {
               JsonObject lo = l.getValue().getAsJsonObject();
               Map<String, TierLists.Ranking> rk = new LinkedHashMap<>();
               for (Map.Entry<String, JsonElement> m : lo.getAsJsonObject("rankings").entrySet()) {
                  JsonObject r = m.getValue().getAsJsonObject();
                  rk.put(m.getKey(), new TierLists.Ranking(r.get("tier").getAsInt(), r.get("pos").getAsInt(), null, null, false));
               }

               lists.put(l.getKey(), new Entry(lo.has("overall") ? lo.get("overall").getAsInt() : 0, rk));
            }

            out.put(p.getKey().toLowerCase(Locale.ROOT), lists);
         }
      } catch (Exception ignored) {
         // a bad answer changes nothing
      }

      return out;
   }

   /** Game test: spoofs without asking the backend. */
   public static void setForTest(String body) {
      players = parse(body);
      lastAsk = Long.MAX_VALUE / 2;
   }

   private static String listKey(TierLists.Source s) {
      if (s == TierLists.PVPTIERS) {
         return "pvptiers";
      }

      return s == TierLists.MCTIERS ? "mctiers" : null;
   }

   private static String nameOf(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      if (id == null) {
         return null;
      }

      if (mc.getUser() != null && id.equals(mc.getUser().getProfileId())) {
         return mc.getUser().getName();
      }

      if (mc.getConnection() != null) {
         PlayerInfo info = mc.getConnection().getPlayerInfo(id);
         if (info != null) {
            return info.getProfile().name();
         }
      }

      return null;
   }

   /** The profile of a player with the spoofed modes laid over (or just the spoofs when the real one hasn't come yet). */
   public static TierLists.Profile apply(TierLists.Source s, UUID id, TierLists.Profile real) {
      return applyByName(s, nameOf(id), real);
   }

   public static TierLists.Profile applyByName(TierLists.Source s, String name, TierLists.Profile real) {
      refreshSoon();
      String key = listKey(s);
      if (key == null || name == null) {
         return real;
      }

      Map<String, Entry> lists = players.get(name.toLowerCase(Locale.ROOT));
      Entry e = lists == null ? null : lists.get(key);
      if (e == null || e.rankings().isEmpty()) {
         return real;
      }

      Map<String, TierLists.Ranking> merged = new LinkedHashMap<>();
      if (real != null) {
         merged.putAll(real.rankings());
      }

      merged.putAll(e.rankings());
      return new TierLists.Profile(merged, real == null ? null : real.region(), real == null ? 0 : real.points(),
         e.overall() > 0 ? e.overall() : real == null ? 0 : real.overall());
   }
}
