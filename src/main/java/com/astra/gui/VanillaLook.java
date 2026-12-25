package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Lab;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * Vanilla buttons and sliders (pause menu, options, server list, every other screen) in the look of the Glass and
 * Graphite menus: rounded see-through body, soft border, a hover glow that fades in, a small dip when clicked and a
 * slider knob that glides. Used when "Themed buttons" is on and the menu look is Glass or Graphite; the Classic
 * look keeps the older glass buttons (MenuTheme.drawGlass). All animations run by time, not by frames.
 */
public final class VanillaLook {
   private static final Map<AbstractWidget, State> STATE = new WeakHashMap<>();

   private static final class State {
      float hover;
      float press;
      float knob;
      long last;
      boolean fresh = true;
   }

   private VanillaLook() {
   }

   /** The new look is on (and the Astra menu is not in the middle of its own drawing). */
   public static boolean on() {
      return MenuTheme.themedButtons && MenuTheme.lab() && !Lab.drawing();
   }

   /** A click on a button: it dips in and eases back. */
   public static void pressed(AbstractWidget w) {
      State s = STATE.get(w);
      if (s != null) {
         s.press = 1.0F;
      }
   }

   private static State state(AbstractWidget w) {
      return STATE.computeIfAbsent(w, k -> new State());
   }

   /** Seconds since this widget was last drawn (at most 0.1, 0 the first time). */
   private static float step(State s) {
      long now = System.nanoTime();
      float dt = s.last == 0L ? 0.0F : Math.min(0.1F, (now - s.last) / 1.0E9F);
      s.last = now;
      return dt;
   }

   private static float ease(float v, float target, float dt, float speed) {
      v += (target - v) * (1.0F - (float)Math.exp(-dt * speed));
      return Math.abs(target - v) < 0.002F ? target : v;
   }

   public static void button(GuiGraphics g, AbstractWidget w, boolean danger, float alpha) {
      State s = state(w);
      float dt = step(s);
      float target = w.active && w.isHoveredOrFocused() ? 1.0F : 0.0F;
      if (s.fresh) {
         s.fresh = false;
         s.hover = target;
      }

      // ~120 ms to fade in at the standard "Smooth" speed; the Appearance setting can make it slower or faster.
      s.hover = ease(s.hover, target, dt, MenuTheme.btnAnimSpeed());
      s.press = ease(s.press, 0.0F, dt, 12.0F);
      begin(g, w, alpha);
      body(w.getX(), w.getY(), w.getWidth(), w.getHeight(), s.hover, s.press, w.active, danger);
      Lab.end();
   }

   public static void slider(GuiGraphics g, AbstractWidget w, double value, float alpha) {
      State s = state(w);
      float dt = step(s);
      float v = (float)Math.max(0.0, Math.min(1.0, value));
      float target = w.active && w.isHoveredOrFocused() ? 1.0F : 0.0F;
      if (s.fresh) {
         s.fresh = false;
         s.hover = target;
         s.knob = v;
      }

      s.hover = ease(s.hover, target, dt, MenuTheme.btnAnimSpeed());
      s.knob = ease(s.knob, v, dt, 22.0F);
      Design d = Lab.d();
      float x = w.getX();
      float y = w.getY();
      float bw = w.getWidth();
      float bh = w.getHeight();
      begin(g, w, alpha);
      body(x, y, bw, bh, s.hover, 0.0F, w.active, false);
      float pad = 2.0F;
      float kw = 6.0F;
      float kx = x + pad + s.knob * (bw - 2.0F * pad - kw);
      float r = radius(bh);
      int accent = d.accent;
      float fa = w.active ? 1.0F : 0.4F;
      // The filled part of the track, up to the knob.
      float fw = kx + kw - (x + pad);
      if (fw > 1.0F) {
         Lab.rect(x + pad, y + pad, fw, bh - 2.0F * pad, Math.max(0.0F, r - pad),
            Lab.fade(accent, (0.26F + 0.12F * s.hover) * fa), Lab.fade(accent, (0.10F + 0.08F * s.hover) * fa));
      }

      int knobTop;
      int knobLow;
      if (d.seeThrough) {
         knobTop = Lab.mix(0xE6DCE6F2, 0xF8FFFFFF, s.hover);
         knobLow = Lab.mix(0xCCAFBED4, accent, s.hover * 0.8F);
      } else {
         knobTop = Lab.mix(0xFFB4B4BE, 0xFFF4F4F7, s.hover);
         knobLow = Lab.mix(0xFF8E8E99, 0xFFD0D0D8, s.hover);
      }

      if (!w.active) {
         knobTop = Lab.fade(knobTop, 0.45F);
         knobLow = Lab.fade(knobLow, 0.45F);
      }

      float ky = y + pad;
      float kh = bh - 2.0F * pad;
      Lab.shadow(kx, ky + 0.5F, kw, kh, kw / 2.0F, 2.5F, Lab.fade(0xFF000000, 0.35F * fa), true);
      Lab.rect(kx, ky, kw, kh, kw / 2.0F, knobTop, knobLow);
      Lab.border(kx, ky, kw, kh, kw / 2.0F, 1.0F, 0x40FFFFFF, 0x18000000);
      Lab.end();
   }

   private static float radius(float h) {
      return Math.min(h / 2.0F, 5.5F);
   }

   /** Starts Lab drawing, clipped to the widget (plus room for its glow) and to any scroll area around it. */
   private static void begin(GuiGraphics g, AbstractWidget w, float alpha) {
      Lab.begin(g);
      Lab.alpha(alpha);
      // A tight area keeps Minecraft from putting every button on its own layer (one draw per button, not per screen).
      ScreenRectangle area = new ScreenRectangle(w.getX() - 5, w.getY() - 5, w.getWidth() + 10, w.getHeight() + 10).transformMaxBounds(g.pose());
      ScreenRectangle scissor = g.scissorStack.peek();
      if (scissor != null) {
         area = area.intersection(scissor);
      }

      if (area == null || area.width() <= 0 || area.height() <= 0) {
         area = new ScreenRectangle(0, 0, 0, 0);
      }

      Lab.clip(area.left(), area.top(), area.width(), area.height());
   }

   private static void body(float x, float y, float w, float h, float hover, float press, boolean active, boolean danger) {
      Design d = Lab.d();
      float in = press * 1.0F;
      float bx = x + in;
      float by = y + in;
      float bw = w - 2.0F * in;
      float bh = h - 2.0F * in;
      float r = radius(bh);
      int accent = danger ? 0xFFFF8E72 : d.accent;
      if (active && hover > 0.01F) {
         // Soft glow around the button, fading in with the hover.
         Lab.shadow(bx, by, bw, bh, r, 5.0F, Lab.fade(accent, (d.seeThrough ? 0.30F : 0.16F) * hover), true);
      }

      int top;
      int low;
      int lineTop;
      int lineLow;
      if (d.seeThrough) {
         top = Lab.mix(0x9C141C2E, 0xB0223250, hover);
         low = Lab.mix(0xAC0A101E, 0xBC162440, hover);
         int rest = danger ? 0x78FF9C84 : 0x55FFFFFF;
         lineTop = Lab.mix(rest, Lab.fade(accent, 0.95F), hover);
         lineLow = Lab.mix(0x18FFFFFF, Lab.fade(accent, 0.40F), hover);
      } else {
         top = Lab.mix(0xF0202024, 0xF82C2C32, hover);
         low = Lab.mix(0xF01B1B1F, 0xF8252529, hover);
         int rest = danger ? 0xFF5A3A36 : d.cardLine;
         lineTop = Lab.mix(rest, danger ? 0xFFC0705E : 0xFF5A5A64, hover);
         lineLow = Lab.mix(d.cardLineLow, danger ? 0xFF6A4038 : 0xFF3A3A42, hover);
      }

      // Design › Button colour (Purple, Blue, Theme accent...): the button takes that colour. Navy and Black keep this look.
      int bc = MenuTheme.btnColor;
      if (bc >= 2 && bc < MenuTheme.BTN_COLORS.length && !danger) {
         int base = MenuTheme.BTN_COLORS[bc] == -1 ? d.accent & 0xFFFFFF : MenuTheme.BTN_COLORS[bc];
         float k = base == 0xE8ECF4 ? 0.30F : 0.55F;
         top = Lab.mix(top, top & 0xFF000000 | base, k + 0.1F * hover);
         low = Lab.mix(low, low & 0xFF000000 | base, k * 0.8F);
      }

      if (!active) {
         top = Lab.fade(top, 0.55F);
         low = Lab.fade(low, 0.55F);
         lineTop = Lab.fade(lineTop, 0.45F);
         lineLow = Lab.fade(lineLow, 0.45F);
      }

      Lab.rect(bx, by, bw, bh, r, top, low);
      Lab.border(bx, by, bw, bh, r, 1.0F, lineTop, lineLow);
   }
}
