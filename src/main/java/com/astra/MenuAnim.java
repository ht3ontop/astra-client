package com.astra;

import com.astra.compat.Gui;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

/**
 * Menu Animations: menus open smoothly instead of popping up - the Astra menu, the pause menu, chat,
 * the Tab list and (if wanted) every other menu. Styles: slide up, zoom, pop (zooms a little past and
 * settles) and drop (falls in from above). Only how they are drawn while opening changes.
 */
public final class MenuAnim {
   public static final String[] STYLES = {"Slide up", "Zoom", "Pop", "Drop"};
   private static final Map<Screen, Long> OPENED = new WeakHashMap<>();
   private static long tabOpened;
   /** The pose from before the opening transform, while a screen is animating (null otherwise). */
   private static org.joml.Matrix3x2f base;
   private static boolean tabShown;

   private MenuAnim() {
   }

   /** Whether this screen is animated by Menu Animations. */
   public static boolean handles(Screen s) {
      if (!Effects.menuAnim || s == null) {
         return false;
      }

      if (s instanceof com.astra.gui.AstraScreen) {
         return Effects.menuAnimAstra;
      }

      if (s instanceof PauseScreen) {
         return Effects.menuAnimPause;
      }

      if (s instanceof ChatScreen) {
         return Effects.menuAnimChat;
      }

      return Effects.menuAnimOther;
   }

   /** A screen was opened (not just resized). */
   public static void opened(Screen previous, Screen next) {
      if (next != null && (previous == null || previous.getClass() != next.getClass())) {
         OPENED.put(next, System.nanoTime());
      }
   }

   /** 0..1 how far the opening is (1 = done). */
   private static float progress(long start) {
      float t = (System.nanoTime() - start) / (Math.max(60, Effects.menuAnimMillis) * 1_000_000.0F);
      return Math.max(0.0F, Math.min(1.0F, t));
   }

   /** Applies the opening transform for this screen; true = pushed (pop afterwards). */
   public static boolean begin(GuiGraphics ctx, Screen s) {
      if (!handles(s)) {
         return false;
      }

      Long start = OPENED.get(s);
      if (start == null) {
         return false;
      }

      float t = progress(start);
      if (t >= 1.0F) {
         OPENED.remove(s);
         return false;
      }

      base = new org.joml.Matrix3x2f(ctx.pose());
      Gui.push(ctx);
      // Chat comes up from the bottom edge, whatever the style
      if (s instanceof ChatScreen) {
         float e = easeOut(t);
         Gui.translate(ctx, 0.0F, (1.0F - e) * 16.0F);
         return true;
      }

      transform(ctx, t, s.width / 2.0F, s.height / 2.0F);
      return true;
   }

   public static void end(GuiGraphics ctx, boolean pushed) {
      if (pushed) {
         Gui.pop(ctx);
         base = null;
      }
   }

   /**
    * Draws something that covers the whole screen (the dark shade behind a menu) without the opening
    * transform. Moved or shrunk with the menu, the shade left a bright strip at the edges that only
    * turned dark when the animation ended - so it flashed from bright to dark.
    */
   public static void flat(GuiGraphics ctx, Runnable draw) {
      if (base == null) {
         draw.run();
         return;
      }

      ctx.pose().pushMatrix();
      ctx.pose().set(base);
      try {
         draw.run();
      } finally {
         ctx.pose().popMatrix();
      }
   }

   private static void transform(GuiGraphics ctx, float t, float cx, float cy) {
      switch (Effects.menuAnimStyle) {
         case 1 -> {
            float k = 0.9F + 0.1F * easeOut(t);
            scaleAround(ctx, cx, cy, k);
         }
         case 2 -> {
            float k = 0.8F + 0.2F * easeOutBack(t);
            scaleAround(ctx, cx, cy, k);
         }
         case 3 -> Gui.translate(ctx, 0.0F, -(1.0F - easeOutBack(t)) * 24.0F);
         default -> Gui.translate(ctx, 0.0F, (1.0F - easeOut(t)) * 14.0F);
      }
   }

   private static void scaleAround(GuiGraphics ctx, float cx, float cy, float k) {
      Gui.translate(ctx, cx, cy);
      Gui.scale(ctx, k, k);
      Gui.translate(ctx, -cx, -cy);
   }

   // --- Tab list ---------------------------------------------------------------------------------

   public static void tabVisible(boolean visible) {
      if (visible && !tabShown) {
         tabOpened = System.nanoTime();
      }

      tabShown = visible;
   }

   /** The Tab list unfolds from the top. */
   public static boolean beginTab(GuiGraphics ctx, int screenWidth) {
      if (!Effects.menuAnim || !Effects.menuAnimTab || tabOpened == 0L) {
         return false;
      }

      float t = progress(tabOpened);
      if (t >= 1.0F) {
         return false;
      }

      float e = easeOutBack(t);
      Gui.push(ctx);
      Gui.translate(ctx, screenWidth / 2.0F, 0.0F);
      Gui.scale(ctx, 0.85F + 0.15F * e, Math.max(0.05F, e));
      Gui.translate(ctx, -screenWidth / 2.0F, 0.0F);
      return true;
   }

   private static float easeOut(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private static float easeOutBack(float t) {
      float c1 = 1.4F;
      float c3 = c1 + 1.0F;
      float u = t - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   /** Game test: how far the current screen's opening is (1 = done or not animated). */
   public static float progressForTest(Screen s) {
      Long start = OPENED.get(s);
      return start == null ? 1.0F : progress(start);
   }
}
