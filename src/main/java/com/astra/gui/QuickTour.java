package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.Keys;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Icon;
import com.astra.gui.lab.Lab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The guided tour: walks through the real Astra menu page by page. Each step switches the page, dims everything
 * but the part it talks about, outlines that part and shows a small box with Next / Back / End tour. Esc ends it.
 * Drawn on top of AstraScreen (which hands it the mouse and keys while it runs). Nothing is allocated per frame:
 * the text is wrapped once per step and look, the boxes are reused arrays.
 */
public final class QuickTour {
   /** What a step points at (MenuShell.tourBox), or TAB = the page's own tab. */
   private static final int BAR = 0, PAGE = 1, SEARCH = 2, CARDS = 3;

   private record Step(MenuShell.Nav nav, int box, String title, String text) {
   }

   private static final Step[] STEPS = {
      new Step(MenuShell.Nav.MODULES, BAR, "Your Astra menu", "Open it any time with %KEY%. All of its pages are here: click one to switch."),
      new Step(MenuShell.Nav.MODULES, CARDS, "Modules", "Every card is one feature. Click its switch to turn it on or off, click the card to open its settings."),
      new Step(MenuShell.Nav.MODULES, SEARCH, "Search", "Looking for something? Type here to find any module or setting."),
      new Step(MenuShell.Nav.EFFECTS, CARDS, "Effects", "Kill effects, hit colours, trails, particles and other fight effects."),
      new Step(MenuShell.Nav.LOOKS, CARDS, "Looks", "Texture styles for swords, totems, crystals, the sky and more. Click one to try it."),
      new Step(MenuShell.Nav.DESIGN, PAGE, "Design", "The menu's look: Glass, Graphite or Classic, your accent colour and the pause menu."),
      new Step(MenuShell.Nav.WARDROBE, PAGE, "Wardrobe", "Capes, wings, hats, pets and emotes. Claim your free tokens here every day."),
      new Step(MenuShell.Nav.PROFILES, PAGE, "Profiles", "Save your whole setup and switch between setups in one click."),
      new Step(MenuShell.Nav.SETTINGS, PAGE, "Settings and help", "HUD editor, keys and chat. Under About you can open the guide or this tour again and report a bug."),
   };
   private static final String[] COUNTERS = new String[STEPS.length];

   static {
      for (int i = 0; i < STEPS.length; i++) {
         COUNTERS[i] = (i + 1) + " / " + STEPS.length;
      }
   }

   private static final float BOX_W = 200.0F;
   private static final float TEXT = 7.6F;
   private static AstraScreen screen;
   private static int step;
   private static String keyName = "Right Shift";
   /** Snap the highlight to its first place (no glide in from nowhere). */
   private static boolean snap;
   private static final float[] target = new float[4];
   private static float ax;
   private static float ay;
   private static float aw;
   private static float ah;
   private static long lastNanos;
   private static final long[] stepAt = new long[1];
   // The wrapped text of the current step (made again only when the step, the look or the width changes).
   private static int wrapStep = -1;
   private static boolean wrapLab;
   private static List<String> labLines;
   private static List<FormattedCharSequence> vanillaLines;
   private static String stepText = "";
   // The box and its buttons (x, y, w, h).
   private static final float[] box = new float[4];
   private static final float[] backBtn = new float[4];
   private static final float[] nextBtn = new float[4];
   private static final float[] endBtn = new float[4];

   private QuickTour() {
   }

   /** Starts the tour in the Astra menu: the open one, or a new one over the given screen. */
   public static void start(Screen from) {
      Minecraft mc = Minecraft.getInstance();
      AstraScreen a = from instanceof AstraScreen s ? s : new AstraScreen(from);
      keyName = com.astra.AstraClient.openKeyName();
      wrapStep = -1;
      step = 0;
      screen = a;
      snap = true;
      if (mc.screen != a) {
         mc.setScreen(a);
      }

      // After the click that started it is through (the menu lays itself out again then).
      mc.execute(QuickTour::apply);
   }

   public static boolean on(AstraScreen s) {
      return s != null && screen == s;
   }

   public static void end() {
      screen = null;
      wrapStep = -1;
      labLines = null;
      vanillaLines = null;
   }

   private static void apply() {
      AstraScreen s = screen;
      if (s == null || Minecraft.getInstance().screen != s) {
         end();
         return;
      }

      MenuShell.detail = false;
      s.goNavForTest(STEPS[step].nav().name());
      stepAt[0] = System.nanoTime();
   }

   private static void next() {
      if (step >= STEPS.length - 1) {
         end();
      } else {
         step++;
         apply();
      }
   }

   private static void back() {
      if (step > 0) {
         step--;
         apply();
      }
   }

   static boolean key(AstraScreen s, int key) {
      if (key == Keys.of(256)) {
         end();
      } else if (key == Keys.of(262) || key == Keys.of(257) || key == Keys.of(335) || key == Keys.of(32)) {
         next();
      } else if (key == Keys.of(263) || key == Keys.of(259)) {
         back();
      }

      return true;
   }

   static boolean click(AstraScreen s, double x, double y) {
      if (in(nextBtn, x, y)) {
         LabUi.press("qt:next");
         next();
      } else if (in(backBtn, x, y)) {
         LabUi.press("qt:back");
         back();
      } else if (in(endBtn, x, y)) {
         end();
      }

      // Everything else is held back while the tour runs.
      return true;
   }

   private static boolean in(float[] r, double x, double y) {
      return r[2] > 0.0F && x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3];
   }

   private static void set(float[] r, float x, float y, float w, float h) {
      r[0] = x;
      r[1] = y;
      r[2] = w;
      r[3] = h;
   }

   private static void wrap(Font font, boolean lab) {
      if (wrapStep == step && wrapLab == lab) {
         return;
      }

      wrapStep = step;
      wrapLab = lab;
      stepText = STEPS[step].text().replace("%KEY%", keyName);
      float room = BOX_W - 24.0F;
      if (lab) {
         labLines = LabUi.wrap(Lab.MEDIUM, TEXT, stepText, room);
         vanillaLines = null;
      } else {
         vanillaLines = font.split(Component.literal(stepText), (int)room);
         labLines = null;
      }
   }

   static void render(AstraScreen s, GuiGraphics ctx, int mx, int my) {
      MenuShell shell = s.shellForTour();
      if (shell == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      int sw = s.width;
      int sh = s.height;
      boolean lab = Lab.on();
      Step st = STEPS[step];
      shell.tourBox(st.box(), target);
      // A little room around the part, inside the screen.
      float tx = Math.max(2.0F, target[0] - 3.0F);
      float ty = Math.max(2.0F, target[1] - 3.0F);
      float tw = Math.min(sw - 2.0F, target[0] + target[2] + 3.0F) - tx;
      float th = Math.min(sh - 2.0F, target[1] + target[3] + 3.0F) - ty;
      long now = System.nanoTime();
      float dt = lastNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
      lastNanos = now;
      if (snap) {
         snap = false;
         ax = tx;
         ay = ty;
         aw = tw;
         ah = th;
      } else {
         float k = 1.0F - (float)Math.exp(-dt * 14.0F);
         ax += (tx - ax) * k;
         ay += (ty - ay) * k;
         aw += (tw - aw) * k;
         ah += (th - ah) * k;
      }

      wrap(mc.font, lab);
      int lines = lab ? labLines.size() : vanillaLines.size();
      float bw = Math.min(BOX_W, sw - 12.0F);
      float bh = 12.0F + 12.0F + 6.0F + lines * 10.0F + 8.0F + 18.0F + 10.0F;
      place(bw, bh, tx, ty, tw, th, sw, sh, st.box() == PAGE || st.box() == CARDS);
      float bx = box[0];
      float by = box[1];
      float btnY = by + bh - 10.0F - 18.0F;
      boolean last = step == STEPS.length - 1;
      float nw = last ? 56.0F : 52.0F;
      set(nextBtn, bx + bw - 12.0F - nw, btnY, nw, 18.0F);
      if (step > 0) {
         set(backBtn, nextBtn[0] - 4.0F - 48.0F, btnY, 48.0F, 18.0F);
      } else {
         set(backBtn, 0.0F, 0.0F, 0.0F, 0.0F);
      }

      float endW = lab ? Lab.width(Lab.SEMIBOLD, 7.5F, "End tour") + 8.0F : mc.font.width("End tour") + 8.0F;
      set(endBtn, bx + 8.0F, btnY, endW, 18.0F);
      float pulse = 0.65F + 0.35F * (float)Math.sin(now / 1.0E9 * 3.5);
      float fade = Math.min(1.0F, (now - stepAt[0]) / 1.8E8F);
      ctx.nextStratum();
      if (lab) {
         renderLab(ctx, sw, sh, bx, by, bw, bh, last, pulse, fade, mx, my);
      } else {
         renderClassic(ctx, mc.font, sw, sh, bx, by, bw, bh, last, pulse, mx, my);
      }
   }

   /**
    * Where the box goes: under the part, else over it, else beside it; a big part (a whole page) gets the box in
    * its lower right corner.
    */
   private static void place(float bw, float bh, float tx, float ty, float tw, float th, int sw, int sh, boolean big) {
      float gap = 8.0F;
      float cx = Math.max(6.0F, Math.min(sw - 6.0F - bw, tx + tw / 2.0F - bw / 2.0F));
      if (!big && ty + th + gap + bh <= sh - 6.0F) {
         set(box, cx, ty + th + gap, bw, bh);
      } else if (!big && ty - gap - bh >= 6.0F) {
         set(box, cx, ty - gap - bh, bw, bh);
      } else if (!big && tx + tw + gap + bw <= sw - 6.0F) {
         set(box, tx + tw + gap, Math.max(6.0F, Math.min(sh - 6.0F - bh, ty + 10.0F)), bw, bh);
      } else if (!big && tx - gap - bw >= 6.0F) {
         set(box, tx - gap - bw, Math.max(6.0F, Math.min(sh - 6.0F - bh, ty + 10.0F)), bw, bh);
      } else {
         float x = Math.max(6.0F, Math.min(sw - 6.0F - bw, tx + tw - bw - 10.0F));
         float y = Math.max(6.0F, Math.min(sh - 6.0F - bh, ty + th - bh - 10.0F));
         set(box, x, y, bw, bh);
      }
   }

   private static void renderLab(GuiGraphics ctx, int sw, int sh, float bx, float by, float bw, float bh, boolean last, float pulse, float fade,
      int mx, int my) {
      Design d = Lab.d();
      LabUi.frame();
      Lab.begin(ctx);
      int dim = d.seeThrough ? 0x9C050810 : 0x96000000;
      // Dim everything around the part (four bands, the part stays as it is).
      Lab.rect(0.0F, 0.0F, sw, ay, 0.0F, dim);
      Lab.rect(0.0F, ay + ah, sw, sh - ay - ah, 0.0F, dim);
      Lab.rect(0.0F, ay, ax, ah, 0.0F, dim);
      Lab.rect(ax + aw, ay, sw - ax - aw, ah, 0.0F, dim);
      float r = Math.min(8.0F, Math.min(aw, ah) / 2.0F);
      Lab.shadow(ax, ay, aw, ah, r, 10.0F, Lab.fade(d.accent, 0.35F * pulse), true);
      Lab.border(ax, ay, aw, ah, r, 1.6F, Lab.fade(d.accent, 0.6F + 0.4F * pulse), Lab.fade(d.accent, 0.6F + 0.4F * pulse));
      // The box.
      Lab.alpha(fade);
      float slide = (1.0F - fade) * 4.0F;
      by += slide;
      float br = Math.min(d.panelRadius * 0.5F, 10.0F);
      Lab.shadow(bx, by + 2.0F, bw, bh, br, 14.0F, d.shadow, false);
      // Solid under the (see-through) window colour, so the page behind doesn't show through the text.
      Lab.rect(bx, by, bw, bh, br, d.seeThrough ? 0xF60B1019 : 0xFF000000 | d.window & 0xFFFFFF);
      Lab.rect(bx, by, bw, bh, br, d.window, d.windowLow);
      Lab.border(bx, by, bw, bh, br, 1.0F, d.windowLine, d.windowLineLow);
      Step st = STEPS[step];
      Lab.text(Lab.BOLD, 9.5F, st.title(), bx + 12.0F, by + 16.0F, d.text);
      String c = COUNTERS[step];
      Lab.text(Lab.MEDIUM, 7.0F, c, bx + bw - 12.0F - Lab.width(Lab.MEDIUM, 7.0F, c), by + 16.0F, d.muted);
      float y = by + 32.0F;
      for (int i = 0; i < labLines.size(); i++) {
         Lab.text(Lab.MEDIUM, TEXT, labLines.get(i), bx + 12.0F, y, d.muted);
         y += 10.0F;
      }

      float endHover = LabUi.hover("qt:end", in(endBtn, mx, my - slide));
      Lab.text(Lab.SEMIBOLD, 7.5F, "End tour", endBtn[0] + 4.0F, endBtn[1] + slide + 9.0F, Lab.mix(d.muted, d.text, endHover));
      if (backBtn[2] > 0.0F) {
         LabUi.button("qt:back", "Back", null, backBtn[0], backBtn[1] + slide, backBtn[2], backBtn[3], mx, my, false);
      }

      LabUi.button("qt:next", last ? "Finish" : "Next", last ? Icon.CHECK : null, nextBtn[0], nextBtn[1] + slide, nextBtn[2], nextBtn[3], mx, my, true);
      Lab.end();
   }

   private static void renderClassic(GuiGraphics ctx, Font font, int sw, int sh, float bx, float by, float bw, float bh, boolean last, float pulse,
      int mx, int my) {
      int x0 = Math.round(ax);
      int y0 = Math.round(ay);
      int x1 = Math.round(ax + aw);
      int y1 = Math.round(ay + ah);
      int dim = 0x96000000;
      ctx.fill(0, 0, sw, y0, dim);
      ctx.fill(0, y1, sw, sh, dim);
      ctx.fill(0, y0, x0, y1, dim);
      ctx.fill(x1, y0, sw, y1, dim);
      int accent = MenuTheme.accent() & 0xFFFFFF;
      int a = (int)(0x90 + 0x6F * pulse) << 24;
      MenuTheme.outlineR(ctx, x0, y0, x1 - x0, y1 - y0, 6, a | accent);
      MenuTheme.outlineR(ctx, x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, 7, ((int)(0x40 * pulse) << 24) | accent);
      int ix = Math.round(bx);
      int iy = Math.round(by);
      int iw = Math.round(bw);
      int ih = Math.round(bh);
      MenuTheme.roundR(ctx, ix, iy, iw, ih, 6, 0xF0101016);
      MenuTheme.outlineR(ctx, ix, iy, iw, ih, 6, MenuTheme.edgeSoft());
      Step st = STEPS[step];
      ctx.drawString(font, st.title(), ix + 12, iy + 12, 0xFF000000 | accent, false);
      String c = COUNTERS[step];
      ctx.drawString(font, c, ix + iw - 12 - font.width(c), iy + 12, MenuTheme.subtext(), false);
      int y = iy + 28;
      for (int i = 0; i < vanillaLines.size(); i++) {
         ctx.drawString(font, vanillaLines.get(i), ix + 12, y, MenuTheme.text(), false);
         y += 10;
      }

      boolean endHover = in(endBtn, mx, my);
      ctx.drawString(font, "End tour", Math.round(endBtn[0]) + 4, Math.round(endBtn[1]) + 5, endHover ? -1 : MenuTheme.subtext(), false);
      if (backBtn[2] > 0.0F) {
         flat(ctx, font, backBtn, "‹ Back", false, mx, my, accent);
      }

      flat(ctx, font, nextBtn, last ? "Finish" : "Next ›", true, mx, my, accent);
   }

   private static void flat(GuiGraphics ctx, Font font, float[] r, String label, boolean primary, int mx, int my, int accent) {
      int x = Math.round(r[0]);
      int y = Math.round(r[1]);
      int w = Math.round(r[2]);
      int h = Math.round(r[3]);
      boolean hover = in(r, mx, my);
      int fill = primary ? (hover ? 0xF0000000 : 0xC0000000) | accent : hover ? 0xFF3A3A46 : 0xFF2A2A33;
      MenuTheme.roundR(ctx, x, y, w, h, 5, fill);
      MenuTheme.outlineR(ctx, x, y, w, h, 5, primary ? 0xFF000000 | accent : MenuTheme.edgeSoft());
      ctx.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, -1);
   }

   // --- game test ---------------------------------------------------------------------------------

   public static int stepsForTest() {
      return STEPS.length;
   }

   /** Game test: jump to a step right away (the highlight snaps there). */
   public static void goForTest(int i) {
      step = Math.max(0, Math.min(STEPS.length - 1, i));
      snap = true;
      apply();
      stepAt[0] = 0L;
   }

   public static boolean activeForTest() {
      return screen != null;
   }
}
