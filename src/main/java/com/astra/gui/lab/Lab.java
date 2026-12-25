package com.astra.gui.lab;

import com.astra.MenuTheme;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The Glass and Graphite menus: smooth rounded shapes, soft shadows, sharp fonts and line icons, drawn in real
 * screen pixels. Callers give positions in GUI units (like every other Astra screen); this turns them into pixels.
 * Animations run by time, so they look the same at 30 and at 300 fps.
 */
public final class Lab {
   public static final int MEDIUM = 0, SEMIBOLD = 1, BOLD = 2;
   private static final String[] WEIGHTS = {"-medium", "-semibold", "-bold"};
   private static final Map<String, Float> ANIMS = new HashMap<>();
   private static Atlas atlas;
   private static String atlasKey = "";
   private static Canvas c;
   private static int gs = 1;
   private static long lastFrame;
   /** Seconds since the last frame (at most 0.1). */
   public static float dt;

   private Lab() {
   }

   /** Glass or Graphite is picked (Classic is the old menu). */
   public static boolean on() {
      //#if MC >= 26.3
      //$$ // Before the first resource load our shader doesn't exist yet on 26.3: draw the classic way until then.
      //$$ if (!Canvas.compiled()) {
      //$$    return false;
      //$$ }
      //#endif
      return MenuTheme.lab();
   }

   /** Game test: draw like before the fix (the fixed Glass / Graphite colors), for before / after pictures. */
   public static boolean oldColorsForTest;
   private static Design tinted;
   private static Design tintedFrom;
   private static int tintedFor;

   /**
    * The current design. With an accent, theme or style picked in Design, its accent parts take that
    * color (before 2.3 the Glass and Graphite menus kept their own fixed colors, so picking one changed nothing).
    */
   public static Design d() {
      Design base = Design.ALL.get(MenuTheme.menuLook == 1 ? 0 : 1);
      if (!MenuTheme.themePicked() || oldColorsForTest) {
         return base;
      }

      int accent = MenuTheme.accent() | 0xFF000000;
      if (tinted == null || tintedFrom != base || tintedFor != accent) {
         tinted = base.withAccent(accent);
         tintedFrom = base;
         tintedFor = accent;
      }

      return tinted;
   }

   /** Brightness 0..1 of a color (for dark or light text on it). */
   public static float luma(int argb) {
      return ((argb >> 16 & 255) * 0.299F + (argb >> 8 & 255) * 0.587F + (argb & 255) * 0.114F) / 255.0F;
   }

   /** Call once per frame, before any drawing: moves every animation on. */
   public static void frame() {
      long now = System.nanoTime();
      dt = lastFrame == 0L ? 0.0F : Math.min((now - lastFrame) / 1.0E9F, 0.1F);
      lastFrame = now;
   }

   public static void begin(GuiGraphics g) {
      end();
      gs = Math.max(1, (int)Minecraft.getInstance().getWindow().getGuiScale());
      String key = d().font + gs;
      if (atlas == null || !key.equals(atlasKey) || atlas.isFull()) {
         int size = atlas != null && atlas.isFull() ? 4096 : gs >= 3 ? 2048 : 1024;
         if (atlas != null) {
            Atlas old = atlas;
            // The last frame may still draw with the old texture: free it once that frame is through.
            RenderSystem.queueFencedTask(old::close);
         }

         atlas = new Atlas(size);
         atlasKey = key;
      }

      c = new Canvas(g, atlas, gs, 1.0F, 0.0F, 0.0F);
      // Follow a scissor that is already on (lists that scroll inside a box).
      net.minecraft.client.gui.navigation.ScreenRectangle s = g.scissorStack.peek();
      if (s != null) {
         c.clipGui(s);
      }
   }

   /** Hands everything drawn since begin to the game (call before vanilla text or items go on top). */
   private static boolean logged;

   public static void end() {
      if (c != null) {
         c.flush();
         c = null;
         if (!logged) {
            logged = true;
            org.slf4j.LoggerFactory.getLogger("astra").info("Astra menu: {} drawn", d().name);
         }
      }
   }

   public static boolean drawing() {
      return c != null;
   }

   public static void alpha(float a) {
      if (c != null) {
         c.alpha = a;
      }
   }

   /** One real pixel in GUI units (the width of thin lines). */
   public static float px() {
      return 1.0F / gs;
   }

   public static void rect(float x, float y, float w, float h, float r, int color) {
      c.rect(x * gs, y * gs, w * gs, h * gs, r * gs, color);
   }

   public static void rect(float x, float y, float w, float h, float r, int top, int bottom) {
      c.rect(x * gs, y * gs, w * gs, h * gs, r * gs, top, bottom);
   }

   /** A line around the inside of the shape, `width` real pixels wide. */
   public static void border(float x, float y, float w, float h, float r, float width, int top, int bottom) {
      c.border(x * gs, y * gs, w * gs, h * gs, r * gs, width, top, bottom);
   }

   public static void shadow(float x, float y, float w, float h, float r, float blur, int color, boolean outsideOnly) {
      c.shadow(x * gs, y * gs, w * gs, h * gs, r * gs, blur * gs, color, outsideOnly);
   }

   public static void icon(Icon icon, float cx, float cy, float size, float stroke, int color) {
      c.icon(icon, cx * gs, cy * gs, Math.max(6, Math.round(size * gs)), stroke, color);
   }

   public static void logo(float cx, float cy, float size, int color) {
      c.logo(cx * gs, cy * gs, Math.max(8, Math.round(size * gs)), color);
   }

   private static String facesFont;
   private static final Atlas.Face[] FACES = new Atlas.Face[WEIGHTS.length];

   /** The font file for a weight, remembered (this ran for every piece of text, building a string each time). */
   private static Atlas.Face face(int weight) {
      String font = d().font;
      if (!font.equals(facesFont)) {
         java.util.Arrays.fill(FACES, null);
         facesFont = font;
      }

      Atlas.Face f = FACES[weight];
      if (f == null) {
         FACES[weight] = f = Atlas.Face.load(font + WEIGHTS[weight]);
      }

      return f;
   }

   /** Text with its capitals centred on cy. Returns the x after the text. */
   public static float text(int weight, float size, String s, float x, float cy, int color) {
      return c.text(face(weight), Math.round(size * gs), s, x * gs, cy * gs, color) / gs;
   }

   public static float width(int weight, float size, String s) {
      return Canvas.width(face(weight), Math.round(size * (float)Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale())), s)
         / (float)Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
   }

   /** Shortens the text with "..." until it fits. */
   public static String fit(int weight, float size, String s, float room) {
      if (width(weight, size, s) <= room) {
         return s;
      }

      while (!s.isEmpty() && width(weight, size, s + "...") > room) {
         s = s.substring(0, s.length() - 1);
      }

      return s.stripTrailing() + "...";
   }

   public static void clip(float x, float y, float w, float h) {
      // Newer Minecraft refuses a scissor that reaches past the window, so keep it inside.
      var win = net.minecraft.client.Minecraft.getInstance().getWindow();
      float sw = win.getGuiScaledWidth();
      float sh = win.getGuiScaledHeight();
      float x0 = Math.max(0.0F, Math.min(sw, x));
      float y0 = Math.max(0.0F, Math.min(sh, y));
      float x1 = Math.max(x0, Math.min(sw, x + w));
      float y1 = Math.max(y0, Math.min(sh, y + h));
      c.clip(x0 * gs, y0 * gs, (x1 - x0) * gs, (y1 - y0) * gs);
   }

   public static void unclip() {
      c.unclip();
   }

   /** Moves a stored value towards target; the first call starts at the target. Speed ~14 is a quick glide. */
   public static float anim(String key, float target, float speed) {
      float v = ANIMS.getOrDefault(key, target);
      v += (target - v) * (1.0F - (float)Math.exp(-dt * speed));
      if (Math.abs(target - v) < 0.002F) {
         v = target;
      }

      ANIMS.put(key, v);
      return v;
   }

   /** Sets a value right away (no glide). */
   public static void set(String key, float v) {
      ANIMS.put(key, v);
   }

   /** A press: jumps to 1 and eases back to 0 (read it with pressed). */
   public static void press(String key) {
      ANIMS.put("press:" + key, 1.0F);
   }

   /** How pressed something is now: 1 right after a click, 0 a moment later. */
   public static float pressed(String key) {
      return anim("press:" + key, 0.0F, 11.0F);
   }

   public static void forget(String prefix) {
      ANIMS.keySet().removeIf(k -> k.startsWith(prefix));
   }

   public static int mix(int a, int b, float t) {
      return Colors.mix(a, b, Math.max(0.0F, Math.min(1.0F, t)));
   }

   public static int fade(int argb, float a) {
      return Colors.fade(argb, a);
   }
}
