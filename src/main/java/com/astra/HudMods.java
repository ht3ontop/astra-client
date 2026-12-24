package com.astra;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Three HUD modules named like the mods they replace:
 * <ul>
 * <li><b>Keystrokes Overlay</b> - port of "Keystrokes Overlay (Lua)" by altrossell (MIT, see
 * licenses/keystrokes-overlay-MIT.txt): a whole keyboard / PvP keys / hotbar keys and the mouse, with its
 * four themes (Classic, Modern, Apple, Lunar) drawn in Java instead of Lua.</li>
 * <li><b>CPS Counter</b> - like the CPS Counter mod (its code is not used): "L | R" clicks per second,
 * counted from every mouse press.</li>
 * <li><b>Advanced Reach Display</b> - like the mod (GPL, its code is not used): the distance to what you
 * aim at, your last hit and the average of your last hits, from your eyes to the closest point of the
 * hitbox.</li>
 * </ul>
 * All of them can be moved in the HUD editor.
 */
public final class HudMods {
   private HudMods() {
   }

   public static boolean keysOn() {
      return Effects.keyOverlay && !MiniMods.installed("keyoverlay");
   }

   public static boolean cpsOn() {
      return Effects.cpsCounter && !MiniMods.installed("cps-counter");
   }

   public static boolean reachOn() {
      return Effects.reachDisplay && !MiniMods.installed("advanced_reach_display");
   }

   public static void render(GuiGraphics ctx, Minecraft mc) {
      // In menus nothing is drawn, but the HUD editor shows everything so it can be moved.
      if (mc.player == null || mc.screen != null && !editing(mc)) {
         return;
      }

      if (keysOn()) {
         keys(ctx, mc);
      }

      if (cpsOn()) {
         cps(ctx, mc);
      }

      if (reachOn()) {
         reach(ctx, mc);
      }

      com.astra.browser.BrowserHud.render(ctx, mc);
      PvpHud.render(ctx, mc, editing(mc));
   }

   // --- Keystrokes Overlay ----------------------------------------------------------------------------

   public static final String[] LAYOUTS = {"Full", "No numpad", "Hotbar", "Tryhard"};
   public static final String[] THEMES = {"Classic", "Modern", "Apple", "Rounded"};
   /** Each theme's own accent colour (the mod set it when a theme loads). */
   public static final int[] THEME_ACCENT = {0xFF00FF00, 0xFF00FFFF, 0xFFFFFFFF, 0xFF000000};

   /** label, x, y, w, h, GLFW key code. */
   private record Key(String label, int x, int y, int w, int h, int code) {
   }

   private static Key k(String label, int x, int y, int code) {
      return new Key(label, x, y, 20, 20, code);
   }

   private static Key k(String label, int x, int y, int w, int code) {
      return new Key(label, x, y, w, 20, code);
   }

   private static final Key[] MAIN = {
      k("Esc", 0, 0, 256), k("F1", 42, 0, 290), k("F2", 64, 0, 291), k("F3", 86, 0, 292), k("F4", 108, 0, 293), k("F5", 140, 0, 294), k("F6", 162, 0, 295),
      k("F7", 184, 0, 296), k("F8", 206, 0, 297), k("F9", 238, 0, 298), k("F10", 260, 0, 299), k("F11", 282, 0, 300), k("F12", 304, 0, 301),
      k("Prt", 336, 0, 283), k("ScLk", 358, 0, 281), k("Paus", 380, 0, 284),
      k("`", 0, 22, 96), k("1", 22, 22, 49), k("2", 44, 22, 50), k("3", 66, 22, 51), k("4", 88, 22, 52), k("5", 110, 22, 53), k("6", 132, 22, 54), k("7", 154, 22, 55),
      k("8", 176, 22, 56), k("9", 198, 22, 57), k("0", 220, 22, 48), k("-", 242, 22, 45), k("=", 264, 22, 61), k("Bksp", 286, 22, 42, 259),
      k("Ins", 340, 22, 260), k("Home", 362, 22, 268), k("PgUp", 384, 22, 266),
      k("Tab", 0, 44, 30, 258), k("Q", 32, 44, 81), k("W", 54, 44, 87), k("E", 76, 44, 69), k("R", 98, 44, 82), k("T", 120, 44, 84), k("Y", 142, 44, 89),
      k("U", 164, 44, 85), k("I", 186, 44, 73), k("O", 208, 44, 79), k("P", 230, 44, 80), k("[", 252, 44, 91), k("]", 274, 44, 93), k("\\", 296, 44, 32, 92),
      k("Del", 340, 44, 261), k("End", 362, 44, 269), k("PgDn", 384, 44, 267),
      k("Caps", 0, 66, 36, 280), k("A", 38, 66, 65), k("S", 60, 66, 83), k("D", 82, 66, 68), k("F", 104, 66, 70), k("G", 126, 66, 71), k("H", 148, 66, 72),
      k("J", 170, 66, 74), k("K", 192, 66, 75), k("L", 214, 66, 76), k(";", 236, 66, 59), k("'", 258, 66, 39), k("Enter", 280, 66, 48, 257),
      k("Shift", 0, 88, 48, 340), k("Z", 50, 88, 90), k("X", 72, 88, 88), k("C", 94, 88, 67), k("V", 116, 88, 86), k("B", 138, 88, 66), k("N", 160, 88, 78),
      k("M", 182, 88, 77), k(",", 204, 88, 44), k(".", 226, 88, 46), k("/", 248, 88, 47), k("Shift", 270, 88, 58, 344), k("Up", 362, 88, 265),
      k("Ctrl", 0, 110, 30, 341), k("Win", 32, 110, 343), k("Alt", 54, 110, 30, 342), k("Space", 86, 110, 134, 32), k("Alt", 222, 110, 30, 346),
      k("Win", 254, 110, 347), k("Menu", 276, 110, 348), k("Ctrl", 298, 110, 30, 345), k("Left", 340, 110, 263), k("Down", 362, 110, 264), k("Right", 384, 110, 262)
   };
   private static final Key[] NUMPAD = {
      k("NumLk", 416, 22, 282), k("/", 438, 22, 331), k("*", 460, 22, 332), k("-", 482, 22, 333),
      k("7", 416, 44, 327), k("8", 438, 44, 328), k("9", 460, 44, 329), new Key("+", 482, 44, 20, 42, 334),
      k("4", 414, 66, 324), k("5", 436, 66, 325), k("6", 458, 66, 326),
      k("1", 416, 88, 321), k("2", 438, 88, 322), k("3", 460, 88, 323), new Key("Ent", 482, 88, 20, 42, 335),
      k("0", 416, 110, 42, 320), k(".", 460, 110, 330)
   };
   /** The full keyboard (main block + numpad), joined once instead of every frame. */
   private static final Key[] FULL = concat(MAIN, NUMPAD);

   private static final Key[] HOTBAR = {
      k("1", 0, 0, 49), k("2", 22, 0, 50), k("3", 44, 0, 51), k("4", 66, 0, 52), k("5", 88, 0, 53), k("6", 110, 0, 54), k("7", 132, 0, 55), k("8", 154, 0, 56), k("9", 176, 0, 57)
   };
   private static final Key[] TRYHARD = {
      k("Tab", 0, 0, 30, 258), k("Q", 32, 0, 81), k("W", 54, 0, 87), k("E", 76, 0, 69), k("R", 98, 0, 82),
      k("Shift", 0, 22, 30, 340), k("A", 32, 22, 65), k("S", 54, 22, 83), k("D", 76, 22, 68), k("C", 98, 22, 67),
      k("Ctrl", 0, 44, 30, 341), k("Alt", 32, 44, 30, 342), k("Space", 64, 44, 60, 32)
   };

   private static Key[] layout() {
      return switch (Effects.keyOverlayLayout) {
         case 1 -> MAIN;
         case 2 -> HOTBAR;
         case 3 -> TRYHARD;
         default -> FULL;
      };
   }

   private static Key[] concat(Key[] a, Key[] b) {
      Key[] out = java.util.Arrays.copyOf(a, a.length + b.length);
      System.arraycopy(b, 0, out, a.length, b.length);
      return out;
   }

   private static int[] size(Key[] keys) {
      int w = 0;
      int h = 0;
      for (Key key : keys) {
         w = Math.max(w, key.x + key.w + 2);
         h = Math.max(h, key.y + key.h + 2);
      }

      return new int[]{w - 2, h - 2};
   }

   /** One key in the chosen theme (what the mod's Lua themes draw); returns the label colour. */
   private static int theme(GuiGraphics g, boolean pressed, int x, int y, int w, int h) {
      int accent = Effects.keyOverlayAccent;
      switch (Effects.keyOverlayTheme) {
         case 1 -> {
            g.fill(x, y, x + w, y + h, pressed ? accent : 0x44000000);
            g.fill(x, y, x + w, y + 1, 0x40FFFFFF);
            return pressed ? 0xFF000000 : accent;
         }
         case 2 -> {
            int bg = pressed ? accent : 0xCCBBBBBB;
            g.fill(x + 1, y, x + w - 1, y + h, bg);
            g.fill(x, y + 1, x + 1, y + h - 1, bg);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, bg);
            return 0xFF222222;
         }
         case 3 -> {
            g.fill(x, y, x + w, y + h, pressed ? accent : 0x99000000);
            int border = pressed ? 0xFFFFFFFF : 0x88FFFFFF;
            g.fill(x, y, x + w, y + 1, border);
            g.fill(x, y + h - 1, x + w, y + h, border);
            g.fill(x, y, x + 1, y + h, border);
            g.fill(x + w - 1, y, x + w, y + h, border);
            return pressed ? 0xFF000000 : 0xFFFFFFFF;
         }
         default -> {
            g.fill(x, y, x + w, y + h, pressed ? accent : 0x80000000);
            return pressed ? 0xFF000000 : 0xFFFFFFFF;
         }
      }
   }

   private static void key(GuiGraphics g, Font font, String label, boolean pressed, int x, int y, int w, int h) {
      int text = theme(g, pressed, x, y, w, h);
      net.minecraft.util.FormattedCharSequence seq = label(label);
      g.drawString(font, seq, x + (w - font.width(seq)) / 2, y + (h - 8) / 2, text, false);
   }

   /**
    * The key labels in display order, made once (drawString(String) runs the bidi reordering for every label every
    * frame; with the full keyboard that was ~100 times a frame). Same result: it is what drawString(String) draws.
    */
   private static final java.util.Map<String, net.minecraft.util.FormattedCharSequence> LABELS = new java.util.HashMap<>();
   private static net.minecraft.locale.Language labelsLang;

   private static net.minecraft.util.FormattedCharSequence label(String s) {
      net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
      if (lang != labelsLang) {
         LABELS.clear();
         labelsLang = lang;
      }

      return LABELS.computeIfAbsent(s, k -> lang.getVisualOrder(net.minecraft.network.chat.FormattedText.of(k)));
   }

   private static void keys(GuiGraphics ctx, Minecraft mc) {
      Key[] keys = layout();
      int[] sz = size(keys);
      float s = Effects.keyOverlayScale;
      int[] at = HudLayout.place("keyoverlay", ctx, Math.round(sz[0] * s), Math.round(sz[1] * s), 10, 10);
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, at[0], at[1]);
      com.astra.compat.Gui.scale(ctx, s, s);
      for (Key key : keys) {
         key(ctx, mc.font, key.label, com.astra.compat.Keys.down(com.astra.compat.Keys.of(key.code)), key.x, key.y, key.w, key.h);
      }

      com.astra.compat.Gui.pop(ctx);
      if (Effects.keyOverlayMouse) {
         int[] m = HudLayout.place("keyoverlay_mouse", ctx, Math.round(64 * s), Math.round(42 * s), 10, Math.min(ctx.guiHeight() - 50, 150));
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, m[0], m[1]);
         com.astra.compat.Gui.scale(ctx, s, s);
         key(ctx, mc.font, "LMB", mouse(0), 0, 0, 20, 20);
         key(ctx, mc.font, "MMB", mouse(2), 22, 0, 20, 20);
         key(ctx, mc.font, "RMB", mouse(1), 44, 0, 20, 20);
         key(ctx, mc.font, "BWD", mouse(3), 0, 22, 31, 20);
         key(ctx, mc.font, "FWD", mouse(4), 33, 22, 31, 20);
         com.astra.compat.Gui.pop(ctx);
      }
   }

   private static final boolean[] BUTTONS = new boolean[8];

   private static boolean mouse(int button) {
      return button >= 0 && button < BUTTONS.length && BUTTONS[button];
   }

   // --- CPS Counter -----------------------------------------------------------------------------------

   private static final Deque<Long> LEFT = new ArrayDeque<>();
   private static final Deque<Long> RIGHT = new ArrayDeque<>();

   /** Every mouse press and release (MouseHandler.onButton, also with a menu open). */
   public static void onButton(int button, int action) {
      if (button >= 0 && button < BUTTONS.length) {
         BUTTONS[button] = action != 0;
      }

      if (action == 1) {
         long now = System.currentTimeMillis();
         if (button == 0) {
            LEFT.addLast(now);
         } else if (button == 1) {
            RIGHT.addLast(now);
         }
      }
   }

   /** Every client tick: clicks older than a second fall out. */
   public static void tick() {
      long now = System.currentTimeMillis();
      while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000L) {
         LEFT.pollFirst();
      }

      while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000L) {
         RIGHT.pollFirst();
      }
   }

   public static int leftCps() {
      return LEFT.size();
   }

   public static int rightCps() {
      return RIGHT.size();
   }

   private static void cps(GuiGraphics ctx, Minecraft mc) {
      String text = (Effects.cpsLabel ? "CPS " : "") + LEFT.size() + " | " + RIGHT.size();
      int w = mc.font.width(text);
      int[] at = HudLayout.place("cps", ctx, w, 9, ctx.guiWidth() / 2 + 10, ctx.guiHeight() / 2 - 40);
      ctx.drawString(mc.font, text, at[0], at[1], 0xFF000000 | Effects.cpsColor, Effects.cpsShadow);
   }

   // --- Advanced Reach Display -------------------------------------------------------------------------

   private static double lastHit = -1.0;
   private static final Deque<Double> HITS = new ArrayDeque<>();

   /** Eyes to the closest point of the hitbox. */
   static double reachTo(Player player, Entity target) {
      Vec3 eye = player.getEyePosition();
      AABB box = target.getBoundingBox();
      double x = Math.max(box.minX, Math.min(eye.x, box.maxX));
      double y = Math.max(box.minY, Math.min(eye.y, box.maxY));
      double z = Math.max(box.minZ, Math.min(eye.z, box.maxZ));
      return eye.distanceTo(new Vec3(x, y, z));
   }

   private static boolean counts(Entity e) {
      return e != null && (!Effects.reachPlayersOnly || e instanceof Player);
   }

   /** You hit something: the distance is your last hit and goes into the average. */
   public static void onAttack(Entity target) {
      Minecraft mc = Minecraft.getInstance();
      if (!reachOn() || mc.player == null || !counts(target)) {
         return;
      }

      lastHit = reachTo(mc.player, target);
      HITS.addLast(lastHit);
      while (HITS.size() > Math.max(2, Effects.reachAvgCount)) {
         HITS.pollFirst();
      }
   }

   /** Cut off, not rounded (like the mod): 2.999 -> 2.99. */
   static String format(double v) {
      return BigDecimal.valueOf(v).setScale(Math.max(1, Math.min(10, Effects.reachDecimals)), RoundingMode.DOWN).toPlainString();
   }

   private static void line(GuiGraphics ctx, Minecraft mc, String id, String text, float defY) {
      float s = Effects.reachScale;
      int w = Math.round(mc.font.width(text) * s) + 4;
      int h = Math.round(9 * s) + 4;
      int[] at = HudLayout.place(id, ctx, w, h, (ctx.guiWidth() - w) / 2, Math.round(ctx.guiHeight() * defY - h / 2.0F));
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, at[0] + 2, at[1] + 2);
      com.astra.compat.Gui.scale(ctx, s, s);
      ctx.drawString(mc.font, text, 0, 0, 0xFF000000 | Effects.reachColor, Effects.reachShadow);
      com.astra.compat.Gui.pop(ctx);
   }

   private static boolean editing(Minecraft mc) {
      return mc.screen instanceof com.astra.gui.HudEditorScreen;
   }

   private static void reach(GuiGraphics ctx, Minecraft mc) {
      boolean editor = editing(mc);
      if (Effects.reachLive) {
         Entity aim = mc.crosshairPickEntity;
         if (counts(aim) && !aim.isInvisibleTo(mc.player)) {
            line(ctx, mc, "reach_live", format(reachTo(mc.player, aim)), 0.55F);
         } else if (editor) {
            line(ctx, mc, "reach_live", format(3.0), 0.55F);
         }
      }

      if (Effects.reachHit && (lastHit >= 0.0 || editor)) {
         line(ctx, mc, "reach_hit", format(lastHit >= 0.0 ? lastHit : 2.85), 0.65F);
      }

      if (Effects.reachAvg && editor && HITS.isEmpty()) {
         line(ctx, mc, "reach_avg", format(2.9), 0.9F);
      } else if (Effects.reachAvg && !HITS.isEmpty()) {
         double sum = 0.0;
         for (double d : HITS) {
            sum += d;
         }

         line(ctx, mc, "reach_avg", format(sum / HITS.size()), 0.9F);
      }
   }
}
