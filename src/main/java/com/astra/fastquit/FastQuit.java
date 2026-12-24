package com.astra.fastquit;

import com.astra.Effects;
import com.astra.MiniMods;
import com.astra.mixin.FastQuitLevelStorageAccessAccessor;
import com.astra.mixin.FastQuitMinecraftAccessor;
import com.astra.mixin.FastQuitMinecraftServerAccessor;
import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast Quit: leaving a singleplayer world returns to the title screen at once while the integrated
 * server keeps saving in the background. Worlds that are still saving can't be opened, edited,
 * backed up or deleted until they're done (a waiting screen is shown), and a toast says when a world
 * finished saving.
 *
 * <p>Port of <a href="https://github.com/contariaa/FastQuit">FastQuit</a> 3.1.3 by contaria
 * (MIT License, see {@code licenses/fastquit-MIT.txt}). Only active while {@link Effects#fastQuit}
 * is on, and does nothing at all when the original "fastquit" mod is installed.
 */
public final class FastQuit {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String LOG_PREFIX = "[Astra FastQuit] ";
   /** The original FastQuit mod is installed: Astra's port stays completely off. */
   public static final boolean REPLACED = MiniMods.installed("fastquit");
   public static final boolean HAS_WORLDPLAYTIME = FabricLoader.getInstance().isModLoaded("worldplaytime");
   public static final Map<IntegratedServer, WorldInfo> savingWorlds = Collections.synchronizedMap(new HashMap<>());
   public static final List<LevelStorageSource.LevelStorageAccess> occupiedSessions = Collections.synchronizedList(new ArrayList<>());

   private FastQuit() {
   }

   /** Call once from client init: loads the settings. */
   public static void register() {
      FastQuitSettings.load();
      if (REPLACED) {
         log("FastQuit is installed, Astra's Fast Quit stays off.");
      }
   }

   /** Fast Quit is switched on: leaving a world returns at once. */
   public static boolean enabled() {
      return Effects.fastQuit && !REPLACED;
   }

   /**
    * The guards (wait for saving worlds, share their session...) are needed: Fast Quit is on, or it was
    * switched off while a world is still saving in the background. Otherwise everything is vanilla.
    */
   public static boolean engaged() {
      return !REPLACED && (Effects.fastQuit || !savingWorlds.isEmpty());
   }

   public static void log(String msg) {
      LOGGER.info(LOG_PREFIX + msg);
   }

   public static void warn(String msg) {
      LOGGER.warn(LOG_PREFIX + msg);
   }

   public static void error(String msg, Throwable throwable) {
      LOGGER.error(LOG_PREFIX + msg, throwable);
   }

   /** The client left this integrated server: let it save in the background. */
   public static void onDisconnect(IntegratedServer server) {
      savingWorlds.put(server, new WorldInfo());
      if (FastQuitSettings.backgroundPriority != 0) {
         server.getRunningThread().setPriority(FastQuitSettings.backgroundPriority);
      }
      log("Disconnected \"" + server.getWorldData().getLevelName() + "\" from the client.");
   }

   /** The server thread finished (MinecraftServer#onServerExit). */
   public static void onServerExit(IntegratedServer server) {
      WorldInfo info = savingWorlds.remove(server);
      if (info == null) {
         if (enabled()) {
            warn("\"" + server.getWorldData().getLevelName() + "\" was not registered in currently saving worlds!");
         }
         return;
      }
      String name = server.getWorldData().getLevelName();
      MutableComponent description = Component.literal(info.deleted ? "\"" + name + "\" was deleted" : "Finished saving \"" + name + "\"");
      if (FastQuitSettings.showSavingTime != FastQuitSettings.ShowSavingTime.FALSE && !info.deleted) {
         description.append(" (" + info.getTimeSaving() + ")");
      }
      if (FastQuitSettings.showToasts) {
         Minecraft.getInstance().submit(() -> {
            if (com.astra.gui.lab.Lab.on()) {
               com.astra.gui.AstraToast.show(null, "FastQuit done!", description.getString());
               return;
            }

            Minecraft.getInstance().getToastManager()
               .addToast(new SystemToast(SystemToast.SystemToastId.WORLD_BACKUP, Component.literal("FastQuit done!"), description));
         });
      }
      log(description.getString());
   }

   public static void exit() {
      if (REPLACED || savingWorlds.isEmpty()) {
         return;
      }
      try {
         log("Exiting FastQuit.");
         wait(savingWorlds.keySet());
      } catch (Throwable throwable) {
         error("Something went horribly wrong when exiting FastQuit!", throwable);
         new ArrayList<>(savingWorlds.keySet()).forEach(server -> {
            try {
               server.getRunningThread().join();
            } catch (Throwable throwable2) {
               error("Failed to wait for \"" + server.getWorldData().getLevelName() + "\"", throwable2);
            }
         });
      }
   }

   public static void wait(IntegratedServer server) {
      wait(Collections.singleton(server), null);
   }

   public static void wait(IntegratedServer server, @Nullable CallbackInfo cancellable) {
      wait(Collections.singleton(server), cancellable);
   }

   public static void wait(Collection<IntegratedServer> servers) {
      wait(servers, null);
   }

   public static void wait(Collection<IntegratedServer> servers, @Nullable CallbackInfo cancellable) {
      if (servers == null || servers.isEmpty()) {
         return;
      }
      // copy: the live key set shrinks while the servers finish
      List<IntegratedServer> list = List.copyOf(servers);
      Minecraft client = Minecraft.getInstance();
      if (!client.isSameThread()) {
         if (list.stream().anyMatch(server -> Thread.currentThread() == server.getRunningThread())) {
            throw new IllegalStateException("Tried to call FastQuit.wait(...) from one of the servers it's supposed to wait for.");
         }
         client.submit(() -> wait(list)).join();
         return;
      }
      Screen oldScreen = client.screen;
      Component stillSaving = Component.literal("Waiting for \""
         + String.join("\" & \"", list.stream().map(server -> server.getWorldData().getLevelName()).toList())
         + "\" to finish saving...");
      log(stillSaving.getString());
      list.forEach(server -> server.getRunningThread().setPriority(Thread.NORM_PRIORITY));
      try {
         client.setScreen(new WaitingScreen(stillSaving, cancellable));
         while (list.stream().anyMatch(server -> !server.isShutdown())) {
            if (cancellable != null && cancellable.isCancelled()) {
               if (FastQuitSettings.backgroundPriority != 0) {
                  list.forEach(server -> server.getRunningThread().setPriority(FastQuitSettings.backgroundPriority));
               }
               log("Cancelled waiting for currently saving worlds.");
               break;
            }
            ((FastQuitMinecraftAccessor) client).astra$fastquitRunTick(false);
         }
      } finally {
         //#if MC >= 26.1
         //$$ client.setScreenAndShow(oldScreen);
         //#else
         if (oldScreen != null && oldScreen.getClass().getName().equals("caeruleusTait.WorldGen.gui.screens.WGConfigScreen")) {
            client.screen = oldScreen;
         } else {
            client.setScreenAndShow(oldScreen);
         }
         //#endif
      }
   }

   private static LevelStorageSource.LevelStorageAccess sessionOf(IntegratedServer server) {
      return ((FastQuitMinecraftServerAccessor) server).astra$fastquitStorageSource();
   }

   public static Optional<IntegratedServer> getSavingWorld(Path path) {
      if (REPLACED || savingWorlds.isEmpty()) {
         return Optional.empty();
      }
      synchronized (savingWorlds) {
         return savingWorlds.keySet().stream()
            .filter(server -> ((FastQuitLevelStorageAccessAccessor) sessionOf(server)).astra$fastquitLevelDirectory().path().equals(path))
            .findFirst();
      }
   }

   public static Optional<IntegratedServer> getSavingWorld(LevelStorageSource.LevelStorageAccess session) {
      if (REPLACED || savingWorlds.isEmpty()) {
         return Optional.empty();
      }
      synchronized (savingWorlds) {
         return savingWorlds.keySet().stream().filter(server -> sessionOf(server) == session).findFirst();
      }
   }

   /** The session of a world that is still saving, so the world list can edit/delete it through that one. */
   public static Optional<LevelStorageSource.LevelStorageAccess> getSession(Path path) {
      return getSavingWorld(path).flatMap(server -> {
         LevelStorageSource.LevelStorageAccess session = sessionOf(server);
         synchronized (session) {
            if (((FastQuitLevelStorageAccessAccessor) session).astra$fastquitLock().isValid()) {
               occupiedSessions.add(session);
               return Optional.of(session);
            }
            return Optional.empty();
         }
      });
   }
}
