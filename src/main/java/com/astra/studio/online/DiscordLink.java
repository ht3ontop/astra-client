package com.astra.studio.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.RoleSign;
import net.minecraft.util.Util;

public final class DiscordLink {
   public static final int LONG_TEXT = 1;
   public static final int OWN_COLOR = 2;
   public static final int MEDIA = 8;
   public static final int VIP = 16;
   public static final int PREMIUM = 32;
   public static final String NO_COLOR = "-";
   private static final long REFRESH = 1800000L;
   private static final long WAITING = 4000L;
   private static final long RETRY = 30000L;
   private static volatile DiscordLink.Info info;
   private static volatile String problem = "";
   private static volatile String code = "";
   private static volatile long codeUntil;
   private static volatile boolean busy;
   private static volatile long nextAsk;
   private static volatile long shownAt;
   private static boolean askFresh;
   private static volatile int round;

   private DiscordLink() {
   }

   public static boolean has(int perk) {
      // In Astra every perk (VIP, Premium, Media, long text, own color) comes with Astra+.
      if (com.astra.Plus.has()) {
         return true;
      }

      DiscordLink.Info i = info;
      if (i == null) {
         return false;
      } else {
         return perk == 32 && (i.perks() & 16) != 0 ? true : (i.perks() & perk) != 0;
      }
   }

   public static boolean known() {
      return info != null;
   }

   public static boolean linked() {
      DiscordLink.Info i = info;
      return i != null && i.linked();
   }

   public static boolean fixed() {
      DiscordLink.Info i = info;
      return i != null && i.fixed();
   }

   public static List<DiscordLink.Role> roles() {
      DiscordLink.Info i = info;
      return i == null ? List.of() : i.roles();
   }

   public static DiscordLink.Role top() {
      DiscordLink.Info i = info;
      return i == null ? null : i.top();
   }

   public static List<String> otherRoles() {
      DiscordLink.Info i = info;
      return i == null ? List.of() : i.names();
   }

   public static DiscordLink.Role wanted() {
      String want = has(2) ? ModConfig.get().badgeRole : "";
      DiscordLink.Role first = null;

      for (DiscordLink.Role r : roles()) {
         if (r.color() >= 0) {
            if ("-".equals(want)) {
               return null;
            }

            if (r.id().equals(want)) {
               return r;
            }

            if (first == null) {
               first = r;
            }
         }
      }

      return first;
   }

   public static DiscordLink.Role colorRole() {
      DiscordLink.Role r = wanted();
      if (r == null && pickedTaken()) {
         for (DiscordLink.Role x : roles()) {
            if (x.color() >= 0) {
               return x;
            }
         }

         return null;
      } else {
         return r;
      }
   }

   public static boolean pickedTaken() {
      ModConfig c = ModConfig.get();
      return !c.badgeAuto && !c.badgeRainbow && taken(c.badgeColor);
   }

   private static boolean taken(int color) {
      DiscordLink.Info i = info;
      if (i == null) {
         return false;
      } else {
         for (DiscordLink.Role r : i.roles()) {
            if (r.color() >= 0 && near(color, r.color())) {
               return false;
            }
         }

         for (int t : i.taken()) {
            if (near(color, t)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean near(int a, int b) {
      int r = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
      int g = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
      int l = (a & 0xFF) - (b & 0xFF);
      return r * r + g * g + l * l < 2304;
   }

   static JsonObject write() {
      JsonObject o = new JsonObject();
      String want = ModConfig.get().badgeRole;
      if (!want.isEmpty()) {
         o.addProperty("r", want);
      }

      ModConfig c = ModConfig.get();
      int size = Math.round(c.roleSignSize * 100.0F);
      if (!c.roleSignOn) {
         o.addProperty("o", 0);
      } else if (size != 100) {
         o.addProperty("o", size);
      }

      if (RoleSign.live()) {
         o.addProperty("l", 1);
      }

      if (c.nameFx > 0 && has(32)) {
         o.addProperty("f", c.nameFx);
         if (NameFx.own(c.nameFx)) {
            o.addProperty("f1", c.nameFxColor1 & 16777215);
            o.addProperty("f2", c.nameFxColor2 & 16777215);
         }
      }

      return o;
   }

   public static void shown() {
      long now = Util.getMillis();
      if (now - shownAt > 3000L) {
         askFresh = true;
         nextAsk = 0L;
      }

      shownAt = now;
   }

   public static String code() {
      return Util.getMillis() < codeUntil ? code : "";
   }

   public static int codeSeconds() {
      return (int)Math.max(0L, (codeUntil - Util.getMillis()) / 1000L);
   }

   public static String problem() {
      return problem;
   }

   public static boolean busy() {
      return busy;
   }

   public static void newCode() {
      if (!busy) {
         busy = true;
         problem = "";
         int r = round;
         OnlineCosmetics.ask("POST", "/v1/discord/code", (res, err) -> {
            if (r == round) {
               busy = false;
               if (res != null && res.has("code")) {
                  code = res.get("code").getAsString();
                  codeUntil = Util.getMillis() + (res.has("seconds") ? res.get("seconds").getAsLong() : 600L) * 1000L;
                  nextAsk = Util.getMillis() + 4000L;
               } else {
                  problem = sorry(err);
               }
            }
         });
      }
   }

   static String sorry(String err) {
      return err != null && err.contains("not_found")
         ? Lang.t("The server cannot do this yet - try again later.", "Der Server kann das noch nicht - probier es später nochmal.")
         : Lang.t("That did not work, try again in a moment.", "Das hat nicht geklappt, probier es gleich nochmal.") + (err == null ? "" : " (" + err + ")");
   }

   static void tick(long now) {
      if (!busy && now >= nextAsk) {
         boolean waiting = !code().isEmpty() && now - shownAt < 2000L;
         boolean fresh = askFresh;
         askFresh = false;
         busy = true;
         int r = round;
         nextAsk = now + 30000L;
         OnlineCosmetics.ask("GET", fresh ? "/v1/discord?fresh=1" : "/v1/discord", (res, err) -> {
            if (r == round) {
               busy = false;
               if (res == null) {
                  if (info == null && err != null) {
                     problem = sorry(err);
                  }
               } else {
                  boolean was = linked();
                  DiscordLink.Info now2 = read(res);
                  info = now2;
                  problem = "";
                  if (now2.linked() && !was) {
                     code = "";
                  }

                  nextAsk = Util.getMillis() + (waiting && !now2.linked() ? 4000L : 1800000L);
               }
            }
         });
      }
   }

   static void reset() {
      round++;
      info = null;
      code = "";
      problem = "";
      busy = false;
      nextAsk = 0L;
   }

   private static DiscordLink.Info read(JsonObject o) {
      List<DiscordLink.Role> roles = new ArrayList<>();
      if (o.has("roles") && o.get("roles").isJsonArray()) {
         for (JsonElement e : o.getAsJsonArray("roles")) {
            if (e.isJsonObject() && roles.size() < 25) {
               JsonObject r = e.getAsJsonObject();
               roles.add(new DiscordLink.Role(r.get("id").getAsString(), r.get("name").getAsString(), r.get("c").getAsInt(), r.get("g").getAsInt()));
            }
         }
      }

      List<Integer> taken = new ArrayList<>();
      if (o.has("taken") && o.get("taken").isJsonArray()) {
         for (JsonElement ex : o.getAsJsonArray("taken")) {
            if (taken.size() < 25) {
               taken.add(ex.getAsInt());
            }
         }
      }

      List<String> names = new ArrayList<>();
      if (o.has("names") && o.get("names").isJsonArray()) {
         for (JsonElement exx : o.getAsJsonArray("names")) {
            if (names.size() < 25) {
               names.add(exx.getAsString());
            }
         }
      }

      DiscordLink.Role top = readRole(o.get("top"));
      return new DiscordLink.Info(
         o.has("linked") && o.get("linked").getAsBoolean(),
         o.has("perks") ? o.get("perks").getAsInt() : 0,
         List.copyOf(roles),
         o.has("fixed") && o.get("fixed").getAsBoolean(),
         List.copyOf(taken),
         List.copyOf(names),
         top
      );
   }

   static DiscordLink.Role readRole(JsonElement e) {
      if (e != null && e.isJsonObject()) {
         JsonObject t = e.getAsJsonObject();
         return t.has("n")
            ? new DiscordLink.Role("", t.get("n").getAsString(), t.has("c") ? t.get("c").getAsInt() : -1, t.has("g") ? t.get("g").getAsInt() : -1)
            : null;
      } else {
         return null;
      }
   }

   public static void forTest(boolean linked, int perks, DiscordLink.Role... roles) {
      List<String> others = new ArrayList<>(List.of("Owner", "Manager", "Admin", "Mod", "Helper", "Partner", "Media"));

      for (DiscordLink.Role r : roles) {
         others.remove(r.name());
      }

      info = new DiscordLink.Info(
         linked, perks, List.of(roles), (perks & 2) == 0, List.of(15277667, 16741370, 3447003), List.copyOf(others), roles.length == 0 ? null : roles[0]
      );
      problem = "";
      code = "";
   }

   public static void codeForTest(String c) {
      code = c;
      codeUntil = Util.getMillis() + 583000L;
   }

   public static void clearForTest() {
      reset();
   }

   private record Info(boolean linked, int perks, List<DiscordLink.Role> roles, boolean fixed, List<Integer> taken, List<String> names, DiscordLink.Role top) {
   }

   public record Role(String id, String name, int color, int color2) {
   }
}
