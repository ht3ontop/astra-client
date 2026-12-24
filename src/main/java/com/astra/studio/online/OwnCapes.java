package com.astra.studio.online;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.OwnCape;
import com.astra.studio.ui.Lang;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

public final class OwnCapes {
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static final long REFRESH = 30000L;
   private static final long RETRY = 120000L;
   private static OwnCapes.State state = OwnCapes.State.UNKNOWN;
   private static String sentHash = "";
   private static String problem = "";
   private static boolean busy;
   private static long askedAt;
   private static final Map<String, String> DESIGNS = new HashMap<>();
   private static final Map<String, Long> ASKED = new HashMap<>();

   private OwnCapes() {
   }

   public static OwnCapes.State state() {
      if (state != OwnCapes.State.UNKNOWN && state != OwnCapes.State.NOT_SENT) {
         return sentHash.equals(OwnCape.hash()) ? state : OwnCapes.State.NOT_SENT;
      } else {
         return state;
      }
   }

   public static boolean busy() {
      return busy;
   }

   public static String text() {
      if (!problem.isEmpty()) {
         return problem;
      } else if (!OwnCape.painted()) {
         return Lang.t("You have not painted one yet.", "Du hast noch keinen gemalt.");
      } else {
         return switch (state()) {
            case UNKNOWN -> OnlineCosmetics.connected() ? Lang.t("Loading ...", "Lädt ...") : OnlineCosmetics.statusText();
            case NOT_SENT -> Lang.t(
               "Only you see it. Send it to the team, then everyone can see it.", "Nur du siehst ihn. Schick ihn ans Team, dann können ihn alle sehen."
            );
            case WAITING -> Lang.t("The team is checking it. Until then only you see it.", "Das Team schaut ihn sich an. Bis dahin siehst nur du ihn.");
            case OK -> Lang.t("Approved - everyone with the mod sees it.", "Freigegeben - alle mit der Mod sehen ihn.");
            case REJECTED -> Lang.t("The team did not allow this picture. Paint another one.", "Das Team hat dieses Bild nicht erlaubt. Mal ein anderes.");
         };
      }
   }

   public static int color() {
      if (!problem.isEmpty()) {
         return -38037;
      } else {
         return switch (state()) {
            case WAITING -> -14003;
            case OK -> -11870592;
            case REJECTED -> -38037;
            default -> -3617576;
         };
      }
   }

   public static void refresh() {
      long now = Util.getMillis();
      if (!TEST && !busy && OnlineCosmetics.connected() && DiscordLink.has(16) && (askedAt == 0L || now - askedAt >= 30000L)) {
         askedAt = now;
         busy = true;
         OnlineCosmetics.ask("GET", "/v1/cape", (res, err) -> Minecraft.getInstance().execute(() -> {
            busy = false;
            if (res != null) {
               read(res);
            }
         }));
      }
   }

   private static void read(JsonObject res) {
      problem = "";
      sentHash = res.has("h") && res.get("h").isJsonPrimitive() ? res.get("h").getAsString() : "";
      int s = res.has("s") && res.get("s").isJsonPrimitive() ? res.get("s").getAsInt() : -1;
      state = sentHash.isEmpty() ? OwnCapes.State.NOT_SENT : (s == 1 ? OwnCapes.State.OK : (s == 2 ? OwnCapes.State.REJECTED : OwnCapes.State.WAITING));
   }

   public static void submit() {
      if (!busy && OwnCape.painted()) {
         if (TEST) {
            stateForTest(OwnCapes.State.WAITING);
         } else if (OnlineCosmetics.connected()) {
            busy = true;
            problem = "";
            JsonObject o = new JsonObject();
            o.addProperty("d", ModConfig.get().ownCape);
            OnlineCosmetics.ask(
               "POST",
               "/v1/cape",
               o.toString(),
               (res, err) -> Minecraft.getInstance()
                  .execute(
                     () -> {
                        busy = false;
                        askedAt = Util.getMillis();
                        if (res != null) {
                           read(res);
                        } else {
                           problem = err != null && err.contains("slow")
                              ? Lang.t("Too many pictures today, try again tomorrow.", "Heute schon zu viele Bilder, probier es morgen wieder.")
                              : (err != null && err.contains("vip") ? Lang.t("You need VIP for this.", "Dafür brauchst du VIP.") : DiscordLink.sorry(err));
                        }
                     }
                  )
            );
         }
      }
   }

   public static String design(String hash) {
      String d = DESIGNS.get(hash);
      if (d != null) {
         return d;
      } else {
         long now = Util.getMillis();
         Long asked = ASKED.get(hash);
         if (!TEST && (asked == null || now - asked >= 120000L) && hash.matches("[0-9a-f]{16}")) {
            if (ASKED.size() > 400) {
               ASKED.clear();
            }

            ASKED.put(hash, now);
            OnlineCosmetics.ask("GET", "/v1/cape?h=" + hash, (res, err) -> {
               String got = res != null && res.has("d") && res.get("d").isJsonPrimitive() ? res.get("d").getAsString() : "";
               if (OwnCape.valid(got) && OwnCape.hash(got).equals(hash)) {
                  Minecraft.getInstance().execute(() -> put(hash, got));
               }
            });
            return null;
         } else {
            return null;
         }
      }
   }

   private static void put(String hash, String design) {
      if (DESIGNS.size() > 300) {
         DESIGNS.clear();
      }

      DESIGNS.put(hash, design);
   }

   public static void forTest(String design) {
      put(OwnCape.hash(design), design);
   }

   public static void stateForTest(OwnCapes.State s) {
      sentHash = OwnCape.hash();
      state = s;
   }

   public static enum State {
      UNKNOWN,
      NOT_SENT,
      WAITING,
      OK,
      REJECTED;
   }
}
