package com.astra.studio.online;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import net.minecraft.util.Util;

final class LiveEmotes {
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private static final long PING = 45000L;
   private static final long DEAD = 120000L;
   private static volatile WebSocket socket;
   private static volatile String openUrl;
   private static volatile boolean connecting;
   private static volatile long retryAt;
   private static volatile long pingAt;
   private static volatile long heardAt;
   private static volatile int fails;
   private static volatile int round;

   private LiveEmotes() {
   }

   static boolean open() {
      return socket != null;
   }

   static void tick(boolean want, String url, String token) {
      long now = Util.getMillis();
      WebSocket s = socket;
      if (want && url != null && token != null) {
         if ((s != null || connecting) && !url.equals(openUrl)) {
            OnlineCosmetics.LOGGER.info("Emotes: anderer Server, verbinde neu");
            close();
            retryAt = 0L;
         } else if (s != null) {
            if (now - heardAt > 120000L) {
               OnlineCosmetics.LOGGER.info("Emotes: Leitung antwortet nicht mehr, verbinde neu");
               close();
               retryAt = now + 2000L;
            } else {
               if (now - pingAt >= 45000L) {
                  pingAt = now;

                  try {
                     s.sendText("p", true);
                  } catch (Exception var8) {
                     close();
                  }
               }
            }
         } else if (!connecting && now >= retryAt) {
            connecting = true;
            openUrl = url;
            int r = round;

            try {
               HTTP.newWebSocketBuilder()
                  .header("Authorization", "Bearer " + token)
                  .connectTimeout(Duration.ofSeconds(10L))
                  .buildAsync(URI.create("wss" + url.substring(url.indexOf(58)) + "/v1/live"), new LiveEmotes.Listener(r))
                  .whenComplete((ws, e) -> {
                     if (r != round) {
                        if (ws != null) {
                           ws.abort();
                        }
                     } else {
                        connecting = false;
                        if (e == null && ws != null) {
                           socket = ws;
                           fails = 0;
                           pingAt = heardAt = Util.getMillis();
                           OnlineCosmetics.LOGGER.info("Emotes: Leitung offen (Emotes kommen sofort)");
                        } else {
                           failed(e == null ? "?" : e.getClass().getSimpleName());
                        }
                     }
                  });
            } catch (Exception var9) {
               connecting = false;
               failed(var9.getClass().getSimpleName());
            }
         }
      } else {
         if (s != null || connecting) {
            close();
         }
      }
   }

   static void close() {
      round++;
      connecting = false;
      WebSocket s = socket;
      socket = null;
      if (s != null) {
         s.abort();
      }
   }

   private static void failed(String why) {
      fails = Math.min(10, fails + 1);
      long wait = Math.min(300000L, 5000L << Math.min(6, fails));
      retryAt = Util.getMillis() + wait;
      if (fails <= 3) {
         OnlineCosmetics.LOGGER.info("Emotes: Leitung zu ({}), naechster Versuch in {} s", why, wait / 1000L);
      }
   }

   private static void read(String msg) {
      if (!msg.equals("o")) {
         try {
            JsonObject o = JsonParser.parseString(msg).getAsJsonObject();
            if (o.has("c") && !o.has("i")) {
               String who = o.get("u").getAsString();
               if (who.length() == 32) {
                  OnlineCosmetics.changed(who);
               }

               return;
            }

            if (o.has("f")) {
               Friends.hint();
               return;
            }

            String u = o.get("u").getAsString();
            String i = o.get("i").getAsString();
            long t = o.get("t").getAsLong();
            if (u.length() == 32 && i.length() <= 24) {
               EmoteSync.live(OnlineCosmetics.fromHex(u), i, t, EmoteSync.group(o), EmoteSync.host(o));
            }
         } catch (RuntimeException var6) {
         }
      }
   }

   private static void gone(int r, String why) {
      if (r == round) {
         round++;
         connecting = false;
         socket = null;
         failed(why);
      }
   }

   private static final class Listener implements WebSocket.Listener {
      private final int r;
      private final StringBuilder text = new StringBuilder();

      Listener(int r) {
         this.r = r;
      }

      @Override
      public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
         if (this.text.length() < 2048) {
            this.text.append(data);
         }

         if (last) {
            String msg = this.text.toString();
            this.text.setLength(0);
            if (this.r == LiveEmotes.round) {
               LiveEmotes.heardAt = Util.getMillis();
               LiveEmotes.read(msg);
            }
         }

         ws.request(1L);
         return null;
      }

      @Override
      public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
         LiveEmotes.gone(this.r, "zu " + code);
         return null;
      }

      @Override
      public void onError(WebSocket ws, Throwable error) {
         LiveEmotes.gone(this.r, error == null ? "?" : error.getClass().getSimpleName());
      }
   }
}
