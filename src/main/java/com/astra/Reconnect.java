package com.astra;

import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * On the "disconnected" screen: a Reconnect button (and, when turned on, reconnecting by itself
 * after a few seconds, at most a few times in a row), plus "Fix session" when the server said the
 * session is invalid: Astra signs the account in again with its saved Microsoft login.
 */
public final class Reconnect {
   private static ServerData lastServer;
   private static int triesInARow;
   private static long shownAt;
   private static boolean cancelled;
   private static boolean throttled;
   private static int throttleTries;
   private static String fixMessage = "";

   private Reconnect() {
   }

   /**
    * Every connect attempt (server list, direct connect, our own reconnect): that server is the one to go
    * back to, even when the join fails before the world loads (it used to go back to the last server you
    * had played on). A different server starts the auto tries from zero.
    */
   public static void connecting(ServerData s) {
      if (s == null) {
         return;
      }

      if (lastServer == null || !lastServer.ip.equalsIgnoreCase(s.ip)) {
         triesInARow = 0;
      }

      lastServer = s;
   }

   /** Game test: the server Reconnect would join. */
   public static String targetForTest() {
      return lastServer == null ? null : lastServer.ip;
   }

   /** On every join: the server to go back to; a working join resets the auto tries. */
   public static void joined(Minecraft mc) {
      ServerData s = mc.getCurrentServer();
      if (s != null) {
         lastServer = s;
      }

      triesInARow = 0;
      throttleTries = 0;
   }

   public static void init(Minecraft mc, Screen screen) {
      if (!(screen instanceof DisconnectedScreen) || lastServer == null) {
         return;
      }

      shownAt = System.currentTimeMillis();
      // "Connection throttled! Please wait before reconnecting": the server only wants a few seconds between joins.
      // That always retries by itself (even with Auto Reconnect off), a few times, until it lets us in.
      String why = reason(screen).toLowerCase();
      throttled = why.contains("throttl") || why.contains("wait before reconnect");
      if (throttled) {
         cancelled = throttleTries >= 12;
      } else {
         cancelled = !Effects.autoReconnect || triesInARow >= Effects.autoReconnectTries;
      }

      fixMessage = "";
      List<AbstractWidget> buttons = Screens.getButtons(screen);
      int cx = screen.width / 2;
      int y = screen.height - 30;
      boolean session = sessionProblem(screen);
      int w = session ? 98 : 200;
      Button again = Button.builder(label(), b -> connect(mc)).bounds(cx - 100, y, w, 20).build();
      buttons.add(again);
      if (session) {
         buttons.add(Button.builder(Component.literal("Fix session"), b -> fixSession(mc)).bounds(cx + 2, y, 98, 20).build());
      }

      ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
         again.setMessage(label());
         if (!cancelled && left() <= 0) {
            cancelled = true;
            if (throttled) {
               throttleTries++;
            } else {
               triesInARow++;
            }

            connect(mc);
         }

         if (!fixMessage.isEmpty()) {
            ctx.drawCenteredString(mc.font, fixMessage, cx, y - 12, 0xFFFFD25C);
         }
      });
      // Any key or click on the screen stops the countdown.
      net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.beforeMouseClick(screen).register((s, click) -> cancelled = true);
   }

   private static int left() {
      return (int)Math.ceil(((throttled ? 5 : Effects.autoReconnectDelay) * 1000L - (System.currentTimeMillis() - shownAt)) / 1000.0);
   }

   private static Component label() {
      return Component.literal(cancelled ? "⟳ Reconnect" : "⟳ Reconnect in " + Math.max(0, left()) + "s");
   }

   private static void connect(Minecraft mc) {
      ServerData s = lastServer;
      if (s != null) {
         ConnectScreen.startConnecting(new JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen()), mc, ServerAddress.parseString(s.ip), s, false, null);
      }
   }

   private static boolean sessionProblem(Screen screen) {
      String text = reason(screen).toLowerCase();
      return text.contains("session") || text.contains("authenticat") || text.contains("sitzung");
   }

   private static String reason(Screen screen) {
      try {
         return ((com.astra.mixin.DisconnectedScreenAccessor)screen).astra$details().reason().getString();
      } catch (Throwable e) {
         return "";
      }
   }

   /** Signs the current account in again (new Minecraft token) and reconnects. */
   private static void fixSession(Minecraft mc) {
      java.util.UUID me = mc.getUser().getProfileId();
      Accounts.Account acc = Accounts.list().stream().filter(a -> a.uuid.equals(me)).findFirst().orElse(null);
      if (acc == null) {
         fixMessage = "Add this account under Astra › Social › Accounts once, then Fix session works";
         return;
      }

      fixMessage = "Signing in again…";
      Accounts.refreshAndSwitch(acc).thenAccept(err -> mc.execute(() -> {
         if (err == null) {
            fixMessage = "✔ New session — reconnecting";
            connect(mc);
         } else {
            fixMessage = "✖ " + err;
         }
      }));
   }
}
