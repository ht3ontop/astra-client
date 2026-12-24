package com.astra.studio;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Safe {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

   public static void run(String what, Runnable action) {
      try {
         action.run();
      } catch (LinkageError | RuntimeException var3) {
         report(what, var3);
      }
   }

   public static boolean test(String what, BooleanSupplier action, boolean fallback) {
      try {
         return action.getAsBoolean();
      } catch (LinkageError | RuntimeException var4) {
         report(what, var4);
         return fallback;
      }
   }

   public static EndTick tick(String what, Consumer<Minecraft> action) {
      return client -> run(what, () -> action.accept(client));
   }

   private static void report(String what, Throwable e) {
      if (REPORTED.add(what)) {
         LOGGER.error("{} ist ausgefallen (das Spiel laeuft weiter)", what, e);
      }
   }

   private Safe() {
   }
}
