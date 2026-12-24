package com.astra.gui;

import net.minecraft.client.gui.GuiGraphics;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Icon;
import com.astra.gui.lab.Lab;

/**
 * Small building blocks for screens and popups that are not part of the main Astra menu but should match its
 * Glass / Graphite look: window, panel, pill buttons, round icon buttons and a dim backdrop. Everything is drawn
 * between Lab.begin and Lab.end by the caller. Positions are GUI units.
 */
public final class LabUi {
   private static long lastTick;

   private LabUi() {
   }

   /** Moves the Lab animations on for a screen that is not the main menu (skipped if done a moment ago). */
   public static void frame() {
      long now = System.nanoTime();
      if (now - lastTick > 3_000_000L) {
         Lab.frame();
      }

      lastTick = now;
   }

   public static boolean over(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && my >= y && mx < x + w && my < y + h;
   }

   /** The dim layer behind a popup. */
   public static void backdrop(float w, float h, float a) {
      Design d = Lab.d();
      int base = d.seeThrough ? 0xA6050810 : 0xA0000000;
      Lab.rect(0.0F, 0.0F, w, h, 0.0F, Lab.fade(base, a));
   }

   /** The outer window (biggest radius, soft shadow). */
   public static void window(float x, float y, float w, float h) {
      Design d = Lab.d();
      float r = Math.min(d.windowRadius * 0.5F, Math.min(w, h) / 2.0F);
      Lab.shadow(x, y + (d.seeThrough ? 0.0F : 6.0F), w, h, r, 26.0F, d.shadow, d.seeThrough);
      Lab.rect(x, y, w, h, r, d.window, d.windowLow);
      Lab.border(x, y, w, h, r, 1.0F, d.windowLine, d.windowLineLow);
   }

   /** A panel inside a window. */
   public static void panel(float x, float y, float w, float h) {
      Design d = Lab.d();
      float r = Math.min(d.panelRadius * 0.5F, Math.min(w, h) / 2.0F);
      Lab.shadow(x, y + (d.seeThrough ? 0.0F : 2.0F), w, h, r, 9.0F, d.softShadow, d.seeThrough);
      Lab.rect(x, y, w, h, r, d.panel, d.panelLow);
      Lab.border(x, y, w, h, r, 1.0F, d.panelLine, d.panelLineLow);
   }

   /** A card (list row / tile). hover 0..1. */
   public static void card(float x, float y, float w, float h, float hover) {
      Design d = Lab.d();
      float r = Math.min(d.cardRadius * 0.5F, Math.min(w, h) / 2.0F);
      Lab.shadow(x, y + (d.seeThrough ? 0.0F : 1.5F), w, h, r, 6.0F, d.softShadow, d.seeThrough);
      Lab.rect(x, y, w, h, r, Lab.mix(d.card, d.cardHover, hover), Lab.mix(d.cardLow, d.cardHover, hover));
      Lab.border(x, y, w, h, r, 1.0F, Lab.mix(d.cardLine, d.muted, hover * 0.3F), Lab.mix(d.cardLineLow, d.muted, hover * 0.3F));
   }

   /** Hover amount (0..1) for a key; glides. */
   public static float hover(String key, boolean on) {
      if (on) {
         HoverSound.hover("labui:" + key);
      }

      return Lab.anim("labui:h:" + key, on ? 1.0F : 0.0F, 14.0F);
   }

   /** A pill button with a label (and optional icon). primary = filled with the accent colour. */
   public static void button(String key, String label, Icon icon, float x, float y, float w, float h, double mx, double my, boolean primary) {
      Design d = Lab.d();
      float hv = hover(key, over(mx, my, x, y, w, h));
      float in = Lab.pressed("labui:" + key) * 1.2F;
      float bx = x + in;
      float by = y + in;
      float bw = w - 2.0F * in;
      float bh = h - 2.0F * in;
      float r = bh / 2.0F;
      int fg;
      if (primary) {
         Lab.shadow(bx, by + 1.0F, bw, bh, r, 6.0F, Lab.fade(d.accent, 0.25F + 0.2F * hv), false);
         Lab.rect(bx, by, bw, bh, r, Lab.mix(d.accent, 0xFFFFFFFF, 0.12F * hv), Lab.mix(d.accent, 0xFF000000, 0.1F));
         fg = d.knobOn;
      } else {
         Lab.rect(bx, by, bw, bh, r, Lab.mix(d.control, d.cardHover, hv));
         Lab.border(bx, by, bw, bh, r, 1.0F, Lab.mix(d.controlLine, d.muted, hv * 0.35F), d.controlLine);
         fg = d.text;
      }

      float size = Math.min(8.5F, h * 0.42F);
      float tw = Lab.width(Lab.SEMIBOLD, size, label);
      float iw = icon == null ? 0.0F : size + 4.0F;
      float tx = x + (w - tw - iw) / 2.0F;
      float cy = y + h / 2.0F;
      if (icon != null) {
         Lab.icon(icon, tx + size / 2.0F, cy, size, d.iconStroke, fg);
      }

      Lab.text(Lab.SEMIBOLD, size, label, tx + iw, cy, fg);
   }

   /** Call from mouseClicked on a button so it dips in. */
   public static void press(String key) {
      Lab.press("labui:" + key);
   }

   /** A round button with one icon (close, back...). */
   public static void iconButton(String key, Icon icon, float x, float y, float size, double mx, double my) {
      Design d = Lab.d();
      float hv = hover(key, over(mx, my, x, y, size, size));
      float in = Lab.pressed("labui:" + key) * 1.2F;
      float s = size - 2.0F * in;
      Lab.rect(x + in, y + in, s, s, s / 2.0F, Lab.mix(d.control, d.cardHover, hv));
      Lab.border(x + in, y + in, s, s, s / 2.0F, 1.0F, Lab.mix(d.controlLine, d.muted, hv * 0.35F), d.controlLine);
      Lab.icon(icon, x + size / 2.0F, y + size / 2.0F, size * 0.48F, d.iconStroke, d.text);
   }

   /** A round well with an icon (like the module cards). */
   public static void well(Icon icon, float x, float y, float size, boolean on) {
      Design d = Lab.d();
      float r = Math.min(d.wellRadius * 0.5F, size / 2.0F);
      Lab.rect(x, y, size, size, r, on ? d.wellOn : d.wellFill);
      Lab.border(x, y, size, size, r, 1.0F, d.wellLine, d.wellLine);
      Lab.icon(icon, x + size / 2.0F, y + size / 2.0F, size * 0.46F, d.iconStroke, on ? d.wellOnIcon : d.wellIcon);
   }

   /** A text field box (the text itself is drawn by the caller). */
   public static void field(float x, float y, float w, float h, boolean focused) {
      Design d = Lab.d();
      float r = Math.min(d.rowRadius * 0.5F, h / 2.0F);
      Lab.rect(x, y, w, h, r, d.control);
      Lab.border(x, y, w, h, r, 1.0F, focused ? Lab.fade(d.accent, 0.8F) : d.controlLine, focused ? Lab.fade(d.accent, 0.5F) : d.controlLine);
   }

   /**
    * A screen's window drawn behind its widgets (call from renderBackground, after super.renderBackground):
    * fades and glides in during the first 300 ms after openedAt. Returns the y offset of the glide.
    */
   public static float sheet(net.minecraft.client.gui.GuiGraphics ctx, float x, float y, float w, float h, long openedAt) {
      float k = ease((System.currentTimeMillis() - openedAt) / 300.0F);
      float slide = (1.0F - k) * 8.0F;
      Lab.begin(ctx);
      Lab.alpha(k);
      window(x, y + slide, w, h);
      Lab.end();
      return slide;
   }

   /** The box around every widget of a screen (x, y, w, h), or null when there is none. */
   public static float[] widgetBounds(java.util.List<? extends net.minecraft.client.gui.components.events.GuiEventListener> children) {
      float x0 = Float.MAX_VALUE;
      float y0 = Float.MAX_VALUE;
      float x1 = -Float.MAX_VALUE;
      float y1 = -Float.MAX_VALUE;
      for (var c : children) {
         if (c instanceof net.minecraft.client.gui.components.AbstractWidget w && w.visible) {
            x0 = Math.min(x0, w.getX());
            y0 = Math.min(y0, w.getY());
            x1 = Math.max(x1, w.getX() + w.getWidth());
            y1 = Math.max(y1, w.getY() + w.getHeight());
         }
      }

      return x0 > x1 ? null : new float[]{x0, y0, x1 - x0, y1 - y0};
   }

   /** A title (and an optional muted line under it) centred on cx. */
   public static void heading(float cx, float y, String title, String sub) {
      Design d = Lab.d();
      centered(Lab.BOLD, 10.5F, title, cx, y, d.text);
      if (sub != null && !sub.isEmpty()) {
         centered(Lab.MEDIUM, 6.8F, sub, cx, y + 11.0F, d.muted);
      }
   }

   /** Splits text into lines that fit `room` (GUI units) in the given font. */
   public static java.util.List<String> wrap(int weight, float size, String text, float room) {
      java.util.List<String> out = new java.util.ArrayList<>();
      for (String para : text.split("\n")) {
         StringBuilder line = new StringBuilder();
         for (String word : para.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && Lab.width(weight, size, next) > room) {
               out.add(line.toString());
               line = new StringBuilder(word);
            } else {
               line = new StringBuilder(next);
            }
         }

         out.add(line.toString());
      }

      return out;
   }

   /** Text centred on cx. */
   public static void centered(int weight, float size, String s, float cx, float cy, int color) {
      Lab.text(weight, size, s, cx - Lab.width(weight, size, s) / 2.0F, cy, color);
   }

   /** A thin scrollbar on the right of a list. */
   public static void scrollbar(float x, float y, float h, float scroll, float max, float view) {
      if (max <= 0.0F) {
         return;
      }

      Design d = Lab.d();
      float bar = Math.max(16.0F, h * view / (view + max));
      float by = y + (h - bar) * Math.max(0.0F, Math.min(1.0F, scroll / max));
      Lab.rect(x, y, 3.0F, h, 1.5F, Lab.fade(d.trackOff, 0.6F));
      Lab.rect(x, by, 3.0F, bar, 1.5F, Lab.fade(d.muted, 0.8F));
   }

   /** Ease out (cubic) of a 0..1 progress. */
   public static float ease(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   /** Ease out with a small overshoot (for things that pop in). */
   public static float back(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float c = 1.7F;
      float u = t - 1.0F;
      return 1.0F + (c + 1.0F) * u * u * u + c * u * u;
   }

   /** Game test: a plain screen that shows the colour picker popup. */
   public static net.minecraft.client.gui.screens.Screen colourPopupTestScreen() {
      return new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.literal("Colour test")) {
         private ColourPopup popup;

         @Override
         public void render(GuiGraphics ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);
            if (this.popup == null) {
               this.popup = new ColourPopup("Custom colour", 0x4FB8FF, this.width / 2 - 66, this.height / 2 - 46, 0, this.width, 0, this.height, c -> {
               });
            }

            this.popup.render(ctx, this.font, System.currentTimeMillis() / 1000.0);
         }
      };
   }

   /** Game test: a plain screen with the "Loading styles" card at 60 %. */
   public static net.minecraft.client.gui.screens.Screen loadingPillTestScreen() {
      return new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.literal("Pill test")) {
         @Override
         public void render(GuiGraphics ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);
            StyleLoadingPill.draw(ctx, this.width - 6, 6, 0.6F);
         }
      };
   }
}
