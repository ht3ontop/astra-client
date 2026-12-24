package com.astra;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * Astra's per-tick work, registered so an error in one feature can never crash the game: the error is
 * written to the log once and that tick of that feature is skipped (the game and every other feature go on).
 * Moments like switching servers (no world for a few ticks) used to be where such errors happened.
 */
public final class SafeTick {
   private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

   private SafeTick() {
   }

   public static void end(ClientTickEvents.EndTick tick) {
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         try {
            tick.onEndTick(mc);
         } catch (RuntimeException | LinkageError e) {
            report(tick, e);
         }
      });
   }

   public static void start(ClientTickEvents.StartTick tick) {
      ClientTickEvents.START_CLIENT_TICK.register(mc -> {
         try {
            tick.onStartTick(mc);
         } catch (RuntimeException | LinkageError e) {
            report(tick, e);
         }
      });
   }

   /** World drawing after entities: an error skips Astra's drawing for that frame only. */
   public static void afterEntities(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities r) {
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
         if (net.minecraft.client.Minecraft.getInstance().level == null) {
            return;
         }

         try {
            r.afterEntities(ctx);
         } catch (RuntimeException | LinkageError e) {
            report(r, e);
         }
      });
   }

   /** Joining a server or world. */
   public static void join(net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join j) {
      net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
         try {
            j.onPlayReady(handler, sender, client);
         } catch (RuntimeException | LinkageError e) {
            report(j, e);
         }
      });
   }

   /** Leaving a server or world. */
   public static void disconnect(net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect d) {
      net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         try {
            d.onPlayDisconnect(handler, client);
         } catch (RuntimeException | LinkageError e) {
            report(d, e);
         }
      });
   }

   private static void report(Object tick, Throwable e) {
      String where = tick.getClass().getName().replaceAll("\\$\\$Lambda.*", "");
      StackTraceElement[] st = e.getStackTrace();
      String key = where + ":" + e.getClass().getName() + ":" + (st.length > 0 ? st[0] : "");
      if (REPORTED.add(key)) {
         AstraClient.LOGGER.warn("Astra skipped a tick of {} after an error (the game goes on)", where, e);
      }
   }
}
