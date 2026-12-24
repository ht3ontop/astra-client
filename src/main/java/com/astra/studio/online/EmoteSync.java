package com.astra.studio.online;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import com.astra.studio.emote.EmoteMoves;
import com.astra.studio.emote.Emotes;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;

public final class EmoteSync {
   private static final ExecutorService THREADS = Executors.newCachedThreadPool(r -> {
      Thread t = new Thread(r, "Astra emotes");
      t.setDaemon(true);
      return t;
   });
   private static final AtomicInteger RUNNING = new AtomicInteger();
   static volatile int holdMax;
   static volatile boolean liveOk;
   private static final Map<UUID, Long> KNOWN = new ConcurrentHashMap<>();
   private static volatile boolean waiting;
   private static volatile boolean kick;
   private static volatile long waitOffUntil;
   private static volatile int round;
   private static String want = "";
   private static boolean wantGroup;
   private static UUID wantHost;
   private static long wantAt;
   private static boolean unsent;
   private static volatile boolean sending;
   private static String sent = "";
   private static float sendLeft = 6.0F;
   private static float earlyLeft = 12.0F;
   private static long refilledAt;

   private EmoteSync() {
   }

   public static void mine(String id, boolean group, UUID host) {
      want = id;
      wantGroup = group;
      wantHost = host;
      wantAt = Util.getMillis();
      unsent = true;
   }

   public static void tick(Minecraft mc) {
      long now = Util.getMillis();
      if (refilledAt != 0L) {
         float s = Math.min(600.0F, (float)(now - refilledAt) / 1000.0F);
         sendLeft = Math.min(6.0F, sendLeft + s / 5.0F);
         earlyLeft = Math.min(12.0F, earlyLeft + s / 10.0F);
      }

      refilledAt = now;
      boolean live = liveOk && holdMax > 0 && OnlineCosmetics.connected() && mc.getConnection() != null && mc.getConnection().getOnlinePlayers().size() > 1;
      LiveEmotes.tick(live, OnlineCosmetics.serverUrl(), OnlineCosmetics.sessionToken());
      if (unsent && !sending) {
         EmoteMoves.Def d = EmoteMoves.byId(want);
         boolean late = d != null && !d.loop() && (float)(now - wantAt) > d.seconds() * 1000.0F || want.isEmpty() && sent.isEmpty();
         if (!late && holdMax > 0 && OnlineCosmetics.connected()) {
            if (!(sendLeft < 1.0F)) {
               sendLeft--;
               unsent = false;
               sending = true;
               String id = want;
               String host = wantHost == null ? null : OnlineCosmetics.hex(wantHost);
               boolean group = wantGroup;
               THREADS.execute(
                  () -> {
                     try {
                        JsonObject b = new JsonObject();
                        b.addProperty("i", id);
                        if (group) {
                           b.addProperty("g", 1);
                        }

                        if (host != null) {
                           b.addProperty("j", host);
                        }

                        OnlineCosmetics.sendEmote(b.toString());
                        sent = id;
                     } catch (Exception var7x) {
                        OnlineCosmetics.LOGGER
                           .info("Emotes: nicht gesendet ({})", var7x.getMessage() == null ? var7x.getClass().getSimpleName() : var7x.getMessage());
                     } finally {
                        sending = false;
                     }
                  }
               );
            }
         } else {
            if (late || now - wantAt > 30000L) {
               unsent = false;
            }
         }
      }
   }

   static boolean waiting() {
      return waiting;
   }

   static boolean kicked() {
      if (!kick) {
         return false;
      } else {
         kick = false;
         return true;
      }
   }

   static boolean canWait(long now) {
      return holdMax > 0 && !LiveEmotes.open() && now >= waitOffUntil && RUNNING.get() < 3;
   }

   static boolean early() {
      if (earlyLeft < 1.0F) {
         return false;
      } else {
         earlyLeft--;
         return true;
      }
   }

   static void wait(long every, EmoteSync.Ask ask) {
      waiting = true;
      int hold = (int)Math.max(5L, Math.min((long)holdMax, every / 1000L));
      int r = round;
      RUNNING.incrementAndGet();
      THREADS.execute(() -> {
         try {
            ask.run(hold, r);
         } catch (Exception var7) {
            waitOffUntil = Util.getMillis() + 60000L;
         } finally {
            RUNNING.decrementAndGet();
            if (r == round) {
               waiting = false;
               kick = true;
            }
         }
      });
   }

   static boolean current(int r) {
      return r == round;
   }

   static JsonObject known(List<String> uuids) {
      JsonObject k = new JsonObject();

      for (String u : uuids) {
         Long t = KNOWN.get(OnlineCosmetics.fromHex(u));
         if (t != null) {
            k.addProperty(u, t);
         }
      }

      return k;
   }

   static boolean read(UUID id, JsonObject p) {
      if (p != null && p.has("m") && p.get("m").isJsonObject()) {
         try {
            JsonObject m = p.getAsJsonObject("m");
            long t = m.get("t").getAsLong();
            long age = Math.max(0L, m.get("a").getAsLong());
            String i = m.get("i").getAsString();
            Long before = KNOWN.get(id);
            if (before != null && before >= t) {
               return false;
            } else {
               KNOWN.put(id, t);
               boolean group = group(m);
               UUID host = host(m);
               Minecraft.getInstance().execute(() -> Emotes.remote(id, i, age, group, host));
               return true;
            }
         } catch (RuntimeException var11) {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean group(JsonObject o) {
      return o.has("g") && o.get("g").isJsonPrimitive() && o.get("g").getAsInt() == 1;
   }

   static UUID host(JsonObject o) {
      String j = o.has("j") && o.get("j").isJsonPrimitive() ? o.get("j").getAsString() : "";
      return j.matches("[0-9a-f]{32}") ? OnlineCosmetics.fromHex(j) : null;
   }

   static void live(UUID id, String i, long t, boolean group, UUID host) {
      int r = round;
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (r == round && mc.level != null && mc.player != null && !id.equals(mc.player.getUUID())) {
            boolean here = false;

            for (Player p : mc.level.players()) {
               if (p.getUUID().equals(id)) {
                  here = true;
                  break;
               }
            }

            if (here) {
               Long before = KNOWN.get(id);
               if (before == null || before < t) {
                  KNOWN.put(id, t);
                  Emotes.remote(id, i, 0L, group, host);
               }
            }
         }
      });
   }

   static void reset() {
      LiveEmotes.close();
      round++;
      waiting = false;
      KNOWN.clear();
      unsent = false;
      sent = "";
   }

   static List<String> nearMods(Minecraft mc) {
      List<String> out = new ArrayList<>();
      if (mc.level != null && mc.player != null) {
         for (Player p : mc.level.players()) {
            UUID id = p.getUUID();
            if (!id.equals(mc.player.getUUID()) && id.version() == 4 && OnlineCosmetics.of(id) != null && out.size() < 100) {
               out.add(OnlineCosmetics.hex(id));
            }
         }

         return out;
      } else {
         return out;
      }
   }

   interface Ask {
      void run(int var1, int var2) throws Exception;
   }
}
