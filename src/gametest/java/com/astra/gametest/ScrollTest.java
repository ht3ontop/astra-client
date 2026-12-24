package com.astra.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.lwjgl.glfw.GLFW;

/**
 * ASTRA_ONLY=scroll: smooth scrolling. A wheel notch on a few pages, a picture while the list glides and
 * one at rest, then a click after scrolling must hit the row / item that is drawn under the mouse.
 */
final class ScrollTest {
   private ScrollTest() {
   }

   static void run(ClientGameTestContext context) {
      context.runOnClient(client -> {
         com.astra.Effects.screenshotPreview = false;
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(2);
         client.resizeDisplay();
      });
      context.waitTicks(5);
      for (int look : new int[]{0, 2}) {
         context.runOnClient(client -> com.astra.MenuTheme.menuLook = look);
         itemPick(context, look);
         debugPanel(context, look);
         soundsPanel(context, look);
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      System.out.println("[scroll] all checks passed");
   }

   private static double scale(ClientGameTestContext context) {
      return context.computeOnClient(client -> client.getWindow().getGuiScale());
   }

   /** Wheel notches down, sent to the open screen like Minecraft does (at the mouse, in GUI pixels). */
   private static void wheel(ClientGameTestContext context, double gx, double gy, int notches) {
      context.runOnClient(client -> {
         for (int i = 0; i < notches; i++) {
            client.screen.mouseScrolled(gx, gy, 0.0, -1.0);
         }
      });
   }

   private static Object get(Object o, Class<?> c, String name) {
      try {
         Field f = c.getDeclaredField(name);
         f.setAccessible(true);
         return f.get(o);
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }
   }

   private static int geti(Object o, Class<?> c, String name) {
      return (Integer)get(o, c, name);
   }

   /** The item picker: a grid that glides by whole rows; a click after scrolling picks the item drawn there. */
   private static void itemPick(ClientGameTestContext context, int look) {
      AtomicReference<Object> picked = new AtomicReference<>();
      context.setScreen(() -> new com.astra.gui.ItemPickScreen(null, picked::set).allItems());
      context.waitTicks(10);
      double s = scale(context);
      context.getInput().setCursorPos(640, 400);
      context.waitTicks(1);
      wheel(context, 640 / s, 400 / s, 3);

      context.waitTicks(1);
      int[] mid = context.computeOnClient(client -> new int[]{
         geti(client.screen, client.screen.getClass(), "drawn"), geti(client.screen, client.screen.getClass(), "scroll")
      });
      context.takeScreenshot("scroll-" + look + "-itempick-mid");
      System.out.println("[scroll] item picker mid-glide: drawn " + mid[0] + " px, goal " + mid[1] * 22 + " px");
      if (mid[1] <= 0) {
         throw new AssertionError("The wheel didn't scroll the item picker");
      }

      context.waitTicks(12);
      context.takeScreenshot("scroll-" + look + "-itempick-rest");
      Object[] at = context.computeOnClient(client -> {
         Class<?> c = client.screen.getClass();
         return new Object[]{geti(client.screen, c, "drawn"), geti(client.screen, c, "scroll"), geti(client.screen, c, "gx"), geti(client.screen, c, "gy"), geti(client.screen, c, "cols"), get(client.screen, c, "list")};
      });
      int drawn = (Integer)at[0];
      int scroll = (Integer)at[1];
      if (drawn != scroll * 22) {
         throw new AssertionError("Item picker didn't come to rest: drawn " + drawn + " vs " + scroll * 22);
      }

      int gx = (Integer)at[2];
      int gy = (Integer)at[3];
      int cols = (Integer)at[4];
      List<?> list = (List<?>)at[5];
      // the third item of the second row shown
      context.getInput().setCursorPos((gx + 2 * 22 + 10) * s, (gy + 22 + 10) * s);
      context.waitTicks(1);
      context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
      context.waitTicks(2);
      Object want = list.get((scroll + 1) * cols + 2);
      if (picked.get() != want) {
         throw new AssertionError("Click after scrolling picked " + picked.get() + " instead of " + want);
      }

      System.out.println("[scroll] item picker click hit the drawn item: " + want);
   }

   private static Object panel(net.minecraft.client.Minecraft client) {
      try {
         Method m = com.astra.gui.AstraScreen.class.getDeclaredMethod("panel");
         m.setAccessible(true);
         return m.invoke(client.screen);
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }
   }

   private static Class<?> panelBase() {
      try {
         return Class.forName("com.astra.gui.PanelBase");
      } catch (ClassNotFoundException e) {
         throw new AssertionError(e);
      }
   }

   /** Debug keys (a PanelBase list): rows glide; clicking a row's key button after scrolling picks that row. */
   private static void debugPanel(ClientGameTestContext context, int look) {
      context.runOnClient(client -> {
         client.setScreen(new com.astra.gui.AstraScreen(null));
         ((com.astra.gui.AstraScreen)client.screen).openGroup(com.astra.Group.DEBUG);
      });
      context.waitTicks(15);
      double s = scale(context);
      int[] geo = context.computeOnClient(client -> {
         Object p = panel(client);
         Class<?> b = panelBase();
         return new int[]{geti(p, b, "x"), geti(p, b, "y"), geti(p, b, "w"), geti(p, b, "bottom")};
      });
      context.getInput().setCursorPos((geo[0] + geo[2] / 2) * s, (geo[1] + 60) * s);
      context.waitTicks(1);
      wheel(context, geo[0] + geo[2] / 2, geo[1] + 60, 3);

      context.takeScreenshot("scroll-" + look + "-debug-mid");
      context.waitTicks(12);
      context.takeScreenshot("scroll-" + look + "-debug-rest");
      int scroll = context.computeOnClient(client -> geti(panel(client), panel(client).getClass(), "scroll"));
      if (scroll <= 0) {
         throw new AssertionError("The wheel didn't scroll the debug keys (scroll " + scroll + ")");
      }

      // the key button of the second row shown
      int top = geo[1] + 14;
      int kx = geo[0] + geo[2] - 90 - 6;
      context.getInput().setCursorPos((kx + 45) * s, (top + 20 + 9) * s);
      context.waitTicks(1);
      context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
      context.waitTicks(2);
      Object waiting = context.computeOnClient(client -> get(panel(client), panel(client).getClass(), "waiting"));
      Object want = com.astra.DebugKeys.ALL.get(scroll + 1);
      if (waiting != want) {
         throw new AssertionError("Click after scrolling the debug keys hit " + waiting + " instead of " + want);
      }

      // no key waiting to be bound any more

      context.runOnClient(client -> {
         try {
            Field f = panel(client).getClass().getDeclaredField("waiting");
            f.setAccessible(true);
            f.set(panel(client), null);
         } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
         }
      });
      System.out.println("[scroll] debug keys click hit the drawn row: " + want);
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(2);
   }

   /** Sounds: a long list; pictures while it glides and at rest. */
   private static void soundsPanel(ClientGameTestContext context, int look) {
      context.runOnClient(client -> {
         client.setScreen(new com.astra.gui.AstraScreen(null));
         ((com.astra.gui.AstraScreen)client.screen).openGroup(com.astra.Group.SOUNDS);
      });
      context.waitTicks(15);
      double s = scale(context);
      int[] geo = context.computeOnClient(client -> {
         Object p = panel(client);
         Class<?> b = panelBase();
         return new int[]{geti(p, b, "x"), geti(p, b, "y"), geti(p, b, "w"), geti(p, b, "bottom")};
      });
      context.getInput().setCursorPos((geo[0] + geo[2] / 2) * s, (geo[1] + 80) * s);
      context.waitTicks(1);
      wheel(context, geo[0] + geo[2] / 2, geo[1] + 80, 4);

      context.takeScreenshot("scroll-" + look + "-sounds-mid");
      context.waitTicks(12);
      context.takeScreenshot("scroll-" + look + "-sounds-rest");
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(2);
   }
}
