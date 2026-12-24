package com.astra.gametest;

import com.mojang.authlib.GameProfile;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * ASTRA_ONLY=crashfix: fixes for crashes / errors seen in real logs.
 * 1. getPlayerInfoIgnoreCase off the game thread while the tab list changes (CompletionException:
 *    ConcurrentModificationException, 3 crashes on a server): must never throw, and still finds a player.
 *    The same walk without the fix ("control") shows the race really happens in the test.
 * 2. AtomicIo saves a file another program has open for a moment (AccessDeniedException .tmp -> file).
 */
final class CrashFixTest {
   private CrashFixTest() {
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         lookupRace(context);
      } catch (Exception e) {
         System.out.println("[astra-test] crashfix world failed " + e);
      }

      lockedSave();
   }

   @SuppressWarnings("unchecked")
   private static void lookupRace(ClientGameTestContext context) {
      ClientPacketListener[] conn = new ClientPacketListener[1];
      String[] me = new String[1];
      Map<UUID, PlayerInfo>[] map = new Map[1];
      context.runOnClient(client -> {
         conn[0] = client.getConnection();
         me[0] = client.getUser().getName();
         try {
            var f = ClientPacketListener.class.getDeclaredField("playerInfoMap");
            f.setAccessible(true);
            map[0] = (Map<UUID, PlayerInfo>) f.get(conn[0]);
         } catch (Exception e) {
            System.out.println("[astra-test] crashfix no playerInfoMap " + e);
         }
      });
      if (conn[0] == null || map[0] == null) {
         System.out.println("[astra-test] crashfix lookup: no connection");
         return;
      }

      AtomicBoolean stop = new AtomicBoolean();
      AtomicInteger calls = new AtomicInteger();
      AtomicInteger thrown = new AtomicInteger();
      AtomicInteger foundMe = new AtomicInteger();
      AtomicInteger control = new AtomicInteger();
      AtomicInteger controlWalks = new AtomicInteger();
      String firstError[] = new String[1];
      Thread hammer = new Thread(() -> {
         while (!stop.get()) {
            try {
               calls.incrementAndGet();
               conn[0].getPlayerInfoIgnoreCase("astra_nobody_" + (calls.get() & 7));
               if (conn[0].getPlayerInfoIgnoreCase(me[0].toUpperCase()) != null) {
                  foundMe.incrementAndGet();
               }
            } catch (Throwable t) {
               thrown.incrementAndGet();
               if (firstError[0] == null) {
                  firstError[0] = t.toString();
               }
            }

            // control: the vanilla walk, as it was before the fix
            try {
               controlWalks.incrementAndGet();
               for (PlayerInfo info : map[0].values()) {
                  if (info.getProfile().name().equalsIgnoreCase("astra_nobody")) {
                     break;
                  }
               }
            } catch (ConcurrentModificationException e) {
               control.incrementAndGet();
            } catch (Throwable ignored) {
            }
         }
      }, "astra-test lookup hammer");
      hammer.setDaemon(true);
      hammer.start();
      for (int round = 0; round < 150; round++) {
         context.runOnClient(client -> {
            List<UUID> added = new ArrayList<>();
            long end = System.nanoTime() + 20_000_000L; // 20 ms of tab list changes per round
            while (System.nanoTime() < end) {
               for (int i = 0; i < 40; i++) {
                  UUID id = UUID.randomUUID();
                  map[0].put(id, new PlayerInfo(new GameProfile(id, "fake" + i), false));
                  added.add(id);
               }

               for (UUID id : added) {
                  map[0].remove(id);
               }

               added.clear();
            }
         });
      }

      stop.set(true);
      try {
         hammer.join(5000L);
      } catch (InterruptedException ignored) {
      }

      System.out.println("[astra-test] crashfix lookup: calls=" + calls.get() + " thrown=" + thrown.get() + " foundMe=" + foundMe.get()
         + " controlCME=" + control.get() + "/" + controlWalks.get() + (firstError[0] != null ? " first=" + firstError[0] : ""));
   }

   private static void lockedSave() {
      try {
         Path dir = Files.createTempDirectory("astra-crashfix");
         Path target = dir.resolve("locked.json");
         Files.writeString(target, "old");
         AtomicBoolean opened = new AtomicBoolean();
         Thread holder = new Thread(() -> {
            // like a virus scanner: the file open without "share delete" for a moment, so it can't be replaced
            try (FileChannel ch = FileChannel.open(target, StandardOpenOption.READ, com.sun.nio.file.ExtendedOpenOption.NOSHARE_DELETE)) {
               opened.set(true);
               Thread.sleep(150L);
            } catch (Exception e) {
               System.out.println("[astra-test] crashfix holder failed " + e);
               opened.set(true);
            }
         }, "astra-test file holder");
         holder.start();
         while (!opened.get()) {
            Thread.onSpinWait();
         }

         // control: a plain replace fails while the file is held
         String control;
         try {
            Path t2 = dir.resolve("control.tmp");
            Files.writeString(t2, "x");
            Files.move(t2, target, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            control = "replaced (not held?)";
         } catch (Exception e) {
            control = e.getClass().getSimpleName();
            Files.deleteIfExists(dir.resolve("control.tmp"));
         }

         String result;
         try {
            com.astra.AtomicIo.write(target, "new".getBytes());
            result = "saved content=" + Files.readString(target);
         } catch (Exception e) {
            result = "failed " + e;
         }

         holder.join();
         System.out.println("[astra-test] crashfix locked save: " + result + " control=" + control);
         Files.deleteIfExists(target);
         Files.deleteIfExists(dir.resolve("locked.json.tmp"));
         Files.deleteIfExists(dir);
      } catch (Exception e) {
         System.out.println("[astra-test] crashfix locked save error " + e);
      }
   }
}
