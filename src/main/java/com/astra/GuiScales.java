package com.astra;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * GUI Tweaks › GUI scales, after "Precise GUI Scale" by Zexn (MIT, see licenses/precise-gui-scale):
 * the HUD, the hotbar, the chat, inventories and menus each get their own GUI scale, also between
 * the vanilla steps (2.5, 3.25…). The window's scaled size is worked out from that scale directly,
 * so switching between them never re-lays out the whole game; 0 = like the normal GUI scale.
 * <p>On 26.x the GUI projection can't be adjusted, so scales are rounded to whole steps there.
 */
public final class GuiScales {
   public static final double MAX = 4.5;
   private static final Set<Screen> UNSCALED = Collections.newSetFromMap(new WeakHashMap<>());
   private static final ThreadLocal<Double> OVERRIDE = new ThreadLocal<>();
   private static double vanilla = 1.0;
   private static double lastScale = Double.NaN;
   private static Mode lastMode;
   private static int lastWidth = -1;
   private static int lastHeight = -1;
   private static boolean refreshing;

   public enum Mode {
      IN_GAME,
      CHAT,
      INVENTORY,
      MENU
   }

   /** Implemented by the window (GuiScaleWindowMixin). */
   public interface Fractional {
      void astra$refreshScale();
   }

   private GuiScales() {
   }

   /** The Precise GUI Scale mod does all this itself: Astra stays out of its way then. */
   public static boolean otherMod() {
      return OTHER_MOD;
   }

   /** Mods can't come or go while the game runs (asked several times per frame through the window's scale getters). */
   private static final boolean OTHER_MOD = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("precise-gui-scale")
      // NoRisk Client draws its own HUD and menus for the normal GUI scale: Astra's scales shifted them to the top left.
      || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nrcclient");

   /** Anything set at all (else every hook does nothing). */
   public static boolean active() {
      return !otherMod() && (astraMenu(Minecraft.getInstance()) || Effects.guiHudScale > 0 || Effects.guiHotbarScale > 0 || Effects.guiChatScale > 0 || Effects.guiInventoryScale > 0 || Effects.guiMenuScale > 0);
   }

   /**
    * NoRisk Client's own screens (HUD editor, mod menu...) lay themselves out for the normal GUI scale and draw
    * their HUD in the same pass, so a different scale for menus or the HUD shifts them (title off to the left):
    * they always keep the normal scale.
    */
   private static boolean normalOnly(Screen screen) {
      return screen != null && screen.getClass().getName().startsWith("gg.norisk.");
   }

   /** A screen that always keeps the normal GUI scale. */
   public static Screen exempt(Screen screen) {
      if (screen != null) {
         UNSCALED.add(screen);
      }

      return screen;
   }

   /** Astra's menu (and the screens it opens) is open and has its own fixed size. */
   public static boolean astraMenu(Minecraft mc) {
      if (Effects.guiAstraScale <= 0 || mc == null) {
         return false;
      }
      Screen s = mc.screen;
      return s != null && s.getClass().getName().startsWith("com.astra.gui.") && !(s instanceof com.astra.gui.HudEditorScreen);
   }

   /** The biggest whole GUI scale the window allows (like vanilla's "Auto"). */
   private static double maxFor(Minecraft mc) {
      if (mc.getWindow() == null) {
         return MAX;
      }
      int w = mc.getWindow().getWidth();
      int h = mc.getWindow().getHeight();
      return Math.max(1, Math.min(w / 320, h / 240));
   }

   /** The normal GUI scale the video setting asks for (passed = what setGuiScale got, used when that can't be worked out). */
   public static int vanillaFromOptions(int passed) {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.options != null && mc.getWindow() != null) {
            return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
         }
      } catch (Throwable ignored) {
         // too early in start-up
      }

      return passed;
   }

   /** Game test: the scale Astra treats as normal. */
   public static double vanillaForTest() {
      return vanilla;
   }

   public static void setVanilla(double scale) {
      vanilla = Math.max(1.0, scale);
   }

   public static Mode modeFor(Minecraft mc) {
      Screen screen = mc.screen;
      if (screen instanceof ChatScreen) {
         return Mode.CHAT;
      } else if (screen instanceof AbstractContainerScreen) {
         return Mode.INVENTORY;
      } else if (screen != null) {
         return Mode.MENU;
      } else {
         return mc.level != null ? Mode.IN_GAME : Mode.MENU;
      }
   }

   private static double setting(double v) {
      if (v <= 0.0) {
         return vanilla;
      }

      double s = Math.max(1.0, Math.min(MAX, v));
      //#if MC >= 26.1
      //$$ s = Math.max(1.0, Math.round(s));
      //#endif
      return s;
   }

   /** The (possibly fractional) GUI scale right now. */
   public static double scaleFor(Minecraft mc) {
      if (!active() || mc == null) {
         return vanilla;
      }

      if (mc.screen != null && (UNSCALED.contains(mc.screen) || normalOnly(mc.screen))) {
         return vanilla;
      }

      Double o = OVERRIDE.get();
      if (o != null) {
         return o;
      }

      if (astraMenu(mc)) {
         return Math.min(setting(Effects.guiAstraScale), maxFor(mc));
      }

      return switch (modeFor(mc)) {
         // The chat screen is drawn at the chat's scale, so typing and the open chat match.
         case CHAT -> setting(Effects.guiChatScale > 0 ? Effects.guiChatScale : Effects.guiHudScale);
         case INVENTORY -> setting(Effects.guiInventoryScale);
         case MENU -> setting(Effects.guiMenuScale);
         case IN_GAME -> setting(Effects.guiHudScale);
      };
   }

   public static int integerScaleFor(Minecraft mc) {
      return Math.max(1, (int)Math.round(scaleFor(mc)));
   }

   public static int scaledSize(int framebuffer, double scale) {
      return Math.max(1, (int)Math.ceil(framebuffer / Math.max(0.5, Math.min(8.0, scale))));
   }

   // --- fractional scales: projection + scissor (1.21.11) -----------------------------------------

   public static int adjustedScissorSize(int value) {
      return Math.max(0, (int)Math.round(value * scissorFactor(Minecraft.getInstance())));
   }

   public static int adjustedScissorY(int value) {
      Minecraft mc = Minecraft.getInstance();
      int h = mc.getWindow().getHeight();
      return Math.max(0, (int)Math.round(h - (h - value) * scissorFactor(mc)));
   }

   private static double scissorFactor(Minecraft mc) {
      return active() && mc.screen != null && !(mc.screen instanceof ChatScreen) ? scaleFor(mc) / integerScaleFor(mc) : 1.0;
   }

   public static float adjustedProjectionWidth(float original) {
      Minecraft mc = Minecraft.getInstance();
      return adjustProjection(original, mc.getWindow().getWidth()) ? (float)(mc.getWindow().getWidth() / scaleFor(mc)) : original;
   }

   public static float adjustedProjectionHeight(float original) {
      Minecraft mc = Minecraft.getInstance();
      return adjustProjection(original, mc.getWindow().getHeight()) ? (float)(mc.getWindow().getHeight() / scaleFor(mc)) : original;
   }

   private static boolean adjustProjection(float original, int framebuffer) {
      Minecraft mc = Minecraft.getInstance();
      if (!active() || mc == null || mc.getWindow() == null) {
         return false;
      }

      double fractional = scaleFor(mc);
      int whole = Math.max(1, integerScaleFor(mc));
      // Only the GUI's projection (framebuffer / whole GUI scale), never the world's.
      return Math.abs(original - framebuffer / (double)whole) < 0.75 && Math.abs(fractional - whole) > 0.001;
   }

   // --- keeping the window in step ----------------------------------------------------------------

   private static void refreshFields(Minecraft mc) {
      if (mc != null && (Object)mc.getWindow() instanceof Fractional f) {
         f.astra$refreshScale();
      }
   }

   /** After a screen or world change: new scale, and the open screen laid out for it. */
   public static void refresh(Minecraft mc) {
      if (mc == null || mc.getWindow() == null) {
         return;
      }

      Mode mode = modeFor(mc);
      double scale = scaleFor(mc);
      refreshFields(mc);
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();
      if (!refreshing && mc.screen != null && (w != lastWidth || h != lastHeight)) {
         refreshing = true;
         try {
            mc.screen.resize(w, h);
         } finally {
            refreshing = false;
         }
      }

      lastMode = mode;
      lastScale = scale;
      lastWidth = w;
      lastHeight = h;
   }

   /** A new screen: refresh when scales are on, or when the last screen had its own (Astra's menu). */
   public static void afterScreen(Minecraft mc) {
      if (active() || !Double.isNaN(lastScale) && Double.compare(scaleFor(mc), lastScale) != 0) {
         refresh(mc);
      }
   }

   /** Every tick: catches setting changes and anything that changed the mode behind our back. */
   public static void tick(Minecraft mc) {
      if (modeFor(mc) != lastMode || Double.compare(scaleFor(mc), lastScale) != 0) {
         refresh(mc);
      }
   }

   // --- hotbar and chat on the HUD (no screen open) -------------------------------------------------

   /** How much bigger the hotbar is drawn than the rest of the HUD (1 = no change). */
   public static float hotbar(Minecraft mc) {
      if (!active() || mc == null || Effects.guiHotbarScale <= 0) {
         return 1.0F;
      }

      return (float)(setting(Effects.guiHotbarScale) / scaleFor(mc));
   }

   /** The chat relative to whatever scale is drawing right now (the HUD, or the open chat). */
   public static float chat(Minecraft mc) {
      if (!active() || mc == null || Effects.guiChatScale <= 0) {
         return 1.0F;
      }

      return (float)(setting(Effects.guiChatScale) / scaleFor(mc));
   }

   /**
    * The HUD behind an open screen (inventory, chat, menu) keeps the HUD's own size instead of
    * growing or shrinking with the screen: Gui.render runs at the HUD scale, mapped onto the screen's.
    * Returns the factor to scale by, or 0 when nothing needs to change.
    */
   public static float beginHud(Minecraft mc) {
      if (!active() || mc == null || mc.screen == null || normalOnly(mc.screen)) {
         return 0.0F;
      }

      double now = scaleFor(mc);
      double hud = setting(Effects.guiHudScale);
      if (Math.abs(hud - now) < 0.001) {
         return 0.0F;
      }

      OVERRIDE.set(hud);
      refreshFields(mc);
      return (float)(hud / now);
   }

   public static void endHud(Minecraft mc) {
      OVERRIDE.remove();
      refreshFields(mc);
   }

   /** Gametest / other code: the scale an override (e.g. the chat) wants while drawing. */
   public static void withScale(double scale, Runnable draw) {
      OVERRIDE.set(scale);
      try {
         draw.run();
      } finally {
         OVERRIDE.remove();
      }
   }
}
