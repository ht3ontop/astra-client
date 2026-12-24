package com.astra;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Leave Confirm: the pause menu's Disconnect / Save and Quit button has to be clicked twice (within 3
 * seconds), so a misclick in a fight doesn't throw you off the server.
 */
public final class LeaveConfirm {
   private static final long WINDOW_MS = 3000L;
   private static boolean logged;

   private LeaveConfirm() {
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (!(screen instanceof PauseScreen) || client.level == null) {
            return;
         }

         AbstractWidget leave = null;
         for (AbstractWidget b : Screens.getButtons(screen)) {
            if (b.getMessage().getContents() instanceof TranslatableContents t
               && (t.getKey().equals("menu.disconnect") || t.getKey().equals("menu.returnToMenu"))) {
               leave = b;
            }
         }

         if (!logged) {
            // Once per start: what this pause menu holds (other mods and server packs change it).
            logged = true;
            StringBuilder b = new StringBuilder();
            for (AbstractWidget bw : Screens.getButtons(screen)) {
               String key = bw.getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : "-";
               b.append(" | ").append(bw.getClass().getSimpleName()).append(" '").append(bw.getMessage().getString()).append("' ").append(key)
                  .append(" @").append(bw.getX()).append(',').append(bw.getY());
            }

            AstraClient.LOGGER.info("Pause menu ({}): {}", screen.getClass().getName(), b);
         }

         if (leave == null) {
            return;
         }

         if (Effects.pauseDisconnectUp) {
            // With your own escape menu layout the editor places the buttons (it does this swap itself first).
            if (!com.astra.gui.PauseEditor.hasLayout()) {
               swapWithMods(screen, leave);
            }

            // A GUI scale change (Menu GUI scale, other scale mods) lays the menu out again and puts
            // the buttons back: swap again whenever that happened.
            AbstractWidget l = leave;
            ScreenEvents.afterTick(screen).register(s -> {
               if (!com.astra.gui.PauseEditor.hasLayout()) {
                  swapWithMods(s, l);
               }
            });
         }

         AbstractWidget button = leave;
         Component original = button.getMessage();
         long[] armedUntil = {0L};
         ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
            if (!Effects.leaveConfirm || com.astra.gui.PauseEditor.isEditing() || !button.visible || !button.active || !button.isMouseOver(click.x(), click.y())) {
               return true;
            }

            return confirm(button, original, armedUntil);
         });
         ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) -> {
            // Enter / Space on the focused button counts as a click too.
            boolean press = key.key() == com.astra.compat.Keys.of(257) || key.key() == com.astra.compat.Keys.of(335) || key.key() == com.astra.compat.Keys.of(32);
            if (!Effects.leaveConfirm || !press || !button.isFocused()) {
               return true;
            }

            return confirm(button, original, armedUntil);
         });
         ScreenEvents.afterTick(screen).register(s -> {
            if (armedUntil[0] != 0L && System.currentTimeMillis() > armedUntil[0]) {
               armedUntil[0] = 0L;
               button.setMessage(original);
            }
         });
      });
   }

   /** "Disconnect on top" for a pause menu that was just laid out (used by the escape menu editor before it places the buttons). */
   public static void swapNow(net.minecraft.client.gui.screens.Screen screen) {
      if (!Effects.pauseDisconnectUp) {
         return;
      }

      for (AbstractWidget b : Screens.getButtons(screen)) {
         if (b.getMessage().getContents() instanceof TranslatableContents t
            && (t.getKey().equals("menu.disconnect") || t.getKey().equals("menu.returnToMenu"))) {
            swapWithMods(screen, b);
            return;
         }
      }
   }

   /** "Disconnect on top": Disconnect takes the place of Mod Menu's "Mods" button and "Mods" goes to the bottom. */
   private static void swapWithMods(net.minecraft.client.gui.screens.Screen screen, AbstractWidget leave) {
      if (!Effects.pauseDisconnectUp) {
         return;
      }

      for (AbstractWidget b : Screens.getButtons(screen)) {
         // Mod Menu's own widget (its text can carry a mod count), or any button that says "Mods".
         boolean mods = b.getClass().getName().contains("ModMenuButton")
            || b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("modmenu.title")
            || b.getMessage().getString().startsWith("Mods");
         // Already swapped (Disconnect above Mods): nothing to do.
         if (mods && b != leave && b.getY() < leave.getY()) {
            int x = b.getX();
            int y = b.getY();
            int w = b.getWidth();
            b.setX(leave.getX());
            b.setY(leave.getY());
            b.setWidth(leave.getWidth());
            leave.setX(x);
            leave.setY(y);
            leave.setWidth(w);
            return;
         }
      }
   }

   /** First press arms the button (and is swallowed), a second one within 3 s goes through. */
   private static boolean confirm(AbstractWidget button, Component original, long[] armedUntil) {
      if (armedUntil[0] != 0L && System.currentTimeMillis() <= armedUntil[0]) {
         armedUntil[0] = 0L;
         button.setMessage(original);
         return true;
      }

      armedUntil[0] = System.currentTimeMillis() + WINDOW_MS;
      button.setMessage(Component.literal("Click again to leave").withStyle(ChatFormatting.RED));
      return false;
   }

   /** For the game test: whether the leave button is waiting for the second click. */
   public static boolean armedForTest(net.minecraft.client.gui.screens.Screen screen) {
      return Screens.getButtons(screen).stream().anyMatch(b -> b.getMessage().getString().equals("Click again to leave"));
   }
}
