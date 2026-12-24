package com.astra.studio.online;

import com.google.gson.JsonObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.astra.studio.StudioClient;
import com.astra.studio.access.AccessControl;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

public final class BanCheck {
   private static final long FIRST = 3000L;
   private static final long EVERY = 1200000L;
   private static final long BANNED = 10000L;
   private static final long LOCKED = 15000L;
   private static final long WAITING = 4000L;
   private static final long RETRY = 15000L;
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra check");
      t.setDaemon(true);
      return t;
   });
   private static String account;
   private static long nextAt;
   private static long shownAt;
   private static volatile boolean busy;
   private static volatile BanCheck.State state = BanCheck.State.WORKING;
   private static volatile String code = "";
   private static volatile long codeUntil;

   private BanCheck() {
   }

   public static void tick(Minecraft mc) {
      if (mc.getUser() != null && mc.getOverlay() == null) {
         String uuid = AccessControl.sessionUuid();
         if (uuid != null) {
            long now = Util.getMillis();
            if (!uuid.equals(account)) {
               account = uuid;
               nextAt = now + 3000L;
               code = "";
               state = BanCheck.State.WORKING;
               if (AccessControl.useAccount(uuid)) {
                  StudioClient.accessChanged(mc);
               }
            }

            if (!TEST && OnlineCosmetics.serverUrl() != null && !busy && now >= nextAt) {
               boolean waiting = waiting(now);
               boolean locked = !AccessControl.isAllowed() && !AccessControl.isBanned();
               nextAt = now + (waiting ? 4000L : (AccessControl.isBanned() ? 10000L : (locked ? 15000L : 1200000L)));
               String name = mc.getUser().getName();
               busy = true;
               THREAD.execute(() -> {
                  try {
                     ask(mc, uuid, name, waiting, waiting || locked);
                  } catch (Exception var9) {
                     if (waiting && uuid.equals(account) && !AccessControl.isBanned()) {
                        state = BanCheck.State.OFFLINE;
                        nextAt = Util.getMillis() + 15000L;
                     }
                  } finally {
                     busy = false;
                  }
               });
            }
         }
      }
   }

   private static boolean waiting(long now) {
      return now - shownAt < 1500L && !AccessControl.isAllowed() && !AccessControl.isBanned();
   }

   private static void ask(Minecraft mc, String uuid, String name, boolean waiting, boolean fresh) throws Exception {
      String n = URLEncoder.encode(name, StandardCharsets.UTF_8);
      long b = ModUpdate.build();
      JsonObject r = OnlineCosmetics.asAccount(mc, uuid, "GET", "/v1/access?" + (fresh ? "fresh=1&" : "") + (b > 0L ? "b=" + b + "&" : "") + "n=" + n);
      if (r == null) {
         state = BanCheck.State.NO_KEY;
         fromServer(uuid, OnlineCosmetics.askBan(uuid, name));
      } else {
         ModUpdate.fromServer(r);
         boolean a = num(r, "a") == 1;
         boolean linked = num(r, "linked") == 1;
         boolean role = num(r, "role") == 1;
         state = a ? BanCheck.State.WORKING : (!role ? BanCheck.State.NO_ROLE_ON_SERVER : (linked ? BanCheck.State.NEED_ROLE : BanCheck.State.NEED_LINK));
         if (a || role) {
            granted(uuid, a, r.has("days") ? r.get("days").getAsInt() : 7);
         }

         if (!a && waiting && code().isEmpty()) {
            JsonObject c = OnlineCosmetics.asAccount(mc, uuid, "POST", "/v1/discord/code");
            if (c != null && c.has("code")) {
               code = c.get("code").getAsString();
               codeUntil = Util.getMillis() + (c.has("seconds") ? c.get("seconds").getAsLong() : 600L) * 1000L;
            }
         }
      }
   }

   private static int num(JsonObject o, String k) {
      try {
         return o.has(k) ? o.get(k).getAsInt() : 0;
      } catch (Exception var3) {
         return 0;
      }
   }

   private static void granted(String uuid, boolean ok, int days) {
      if (AccessControl.setAccess(uuid, ok, days)) {
         OnlineCosmetics.LOGGER.info(ok ? "Astra: Freigeschaltet (Discord, Mod Access)" : "Astra: Nicht mehr freigeschaltet - Mod aus");
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> StudioClient.accessChanged(mc));
      }
   }

   static void fromServer(boolean banned) {
      fromServer(AccessControl.sessionUuid(), banned);
   }

   public static void fromServer(String uuid, boolean banned) {
      if (uuid != null && AccessControl.setBanned(uuid, banned)) {
         OnlineCosmetics.LOGGER
            .info(banned ? "Astra: Dieses Konto wurde von Astra gesperrt - Mod aus" : "Astra: Sperre aufgehoben - Mod wieder an");
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> StudioClient.accessChanged(mc));
      }
   }

   public static void shown() {
      long now = Util.getMillis();
      if (now - shownAt > 1500L) {
         nextAt = 0L;
      }

      shownAt = now;
   }

   public static BanCheck.State state() {
      return state;
   }

   public static String code() {
      return Util.getMillis() < codeUntil ? code : "";
   }

   public static int codeSeconds() {
      return (int)Math.max(0L, (codeUntil - Util.getMillis()) / 1000L);
   }

   public static void forTest(BanCheck.State s, String c) {
      state = s;
      code = c;
      codeUntil = c.isEmpty() ? 0L : Util.getMillis() + 600000L;
   }

   public static void accessForTest(String uuid, boolean ok) {
      granted(uuid, ok, 7);
   }

   public static enum State {
      WORKING,
      NEED_LINK,
      NEED_ROLE,
      NO_ROLE_ON_SERVER,
      NO_KEY,
      OFFLINE;
   }
}
