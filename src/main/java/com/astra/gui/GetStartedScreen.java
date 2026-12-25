package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import com.astra.compat.Gui;
import com.astra.compat.Keys;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Icon;
import com.astra.gui.lab.Lab;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * The quick start guide: five short cards on the first start (after the colour pick), and any time from
 * Settings › About. The last card offers the guided tour through the real menu (QuickTour).
 * Everything it draws is laid out once per init or page change: nothing is built per frame.
 */
public class GetStartedScreen extends AstraBaseScreen {
   private static final Identifier ICON = Identifier.fromNamespaceAndPath("astra", "icon.png");
   private static final String[] TITLES = {"Welcome to Astra", "Modules", "Looks", "Wardrobe", "Settings, profiles and help"};
   private static final Icon[] ICONS = {Icon.LOGO, Icon.GRID, Icon.PALETTE, Icon.SHIRT, Icon.SLIDERS};
   private static final String[] COUNTERS = {"1 / 5", "2 / 5", "3 / 5", "4 / 5", "5 / 5"};
   private static final String[] NUMBERS = {"1", "2", "3", "4", "5"};
   private static final int PAGES = TITLES.length;
   private static final float TEXT = 7.8F;
   private final Screen parent;
   private final String[] texts = new String[PAGES];
   private int page;
   private final long openedAt = System.currentTimeMillis();
   private long changedAt;
   private int dir = 1;
   /** Wrapped text of every page (one of the two, by the look the lines were made for). */
   private List<String>[] labLines;
   private List<FormattedCharSequence>[] vanillaLines;
   private boolean linesLab;
   private int maxLines;
   // Layout (GUI units), set in layout().
   private int cw;
   private int ch;
   private int cx0;
   private int cy0;
   /** Buttons (x, y, w, h; w 0 = hidden): back, next / take the tour, skip (last card), small skip (top right). */
   private final int[] back = new int[4];
   private final int[] next = new int[4];
   private final int[] skip = new int[4];
   private final int[] corner = new int[4];

   public GetStartedScreen(Screen parent) {
      super(Component.literal("Quick start"));
      this.parent = parent;
   }

   /** Game test: open on a card. */
   public GetStartedScreen(Screen parent, int page) {
      this(parent);
      this.page = Math.max(0, Math.min(PAGES - 1, page));
   }

   @Override
   protected void init() {
      String key = com.astra.AstraClient.openKeyName();
      this.texts[0] = "Press " + key + " anywhere to open the Astra menu. On the title screen you can also click the Astra button in the corner. Everything Astra does lives in that menu.";
      this.texts[1] = "Every feature is a card. Click its switch to turn it on or off, and click the card itself to open its settings. The search box finds any module or setting.";
      this.texts[2] = "Texture styles for swords, totems, crystals, armour, the sky and more. Open the Looks page, pick a style and it applies right away.";
      this.texts[3] = "Capes, wings, hats, pets and emotes for your player. Claim free tokens there every day and spend them on new cosmetics.";
      this.texts[4] = "Settings has the HUD editor, keys and chat options. Profiles saves your whole setup. Settings › About opens this guide again and lets you report a bug.";
      this.wrap();
      this.layout();
   }

   @SuppressWarnings("unchecked")
   private void wrap() {
      this.linesLab = Lab.on();
      int w = Math.min(300, this.width - 24) - 40;
      this.maxLines = 0;
      if (this.linesLab) {
         this.labLines = new List[PAGES];
         for (int i = 0; i < PAGES; i++) {
            this.labLines[i] = LabUi.wrap(Lab.MEDIUM, TEXT, this.texts[i], w);
            this.maxLines = Math.max(this.maxLines, this.labLines[i].size());
         }
      } else {
         this.vanillaLines = new List[PAGES];
         for (int i = 0; i < PAGES; i++) {
            this.vanillaLines[i] = this.font.split(Component.literal(this.texts[i]), w);
            this.maxLines = Math.max(this.maxLines, this.vanillaLines[i].size());
         }
      }
   }

   private static void set(int[] r, int x, int y, int w, int h) {
      r[0] = x;
      r[1] = y;
      r[2] = w;
      r[3] = h;
   }

   private static boolean in(int[] r, double x, double y) {
      return r[2] > 0 && x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3];
   }

   private void layout() {
      this.cw = Math.min(300, this.width - 24);
      this.ch = 84 + this.maxLines * 11 + 56;
      this.cx0 = (this.width - this.cw) / 2;
      this.cy0 = Math.max(4, (this.height - this.ch) / 2);
      int by = this.cy0 + this.ch - 32;
      if (this.page == PAGES - 1) {
         set(this.back, this.cx0 + 14, by, 64, 20);
         set(this.next, this.cx0 + this.cw - 14 - 104, by, 104, 20);
         int sx = this.back[0] + this.back[2] + 6;
         set(this.skip, sx, by, this.next[0] - 6 - sx, 20);
         set(this.corner, 0, 0, 0, 0);
      } else {
         set(this.back, this.cx0 + 14, by, this.page > 0 ? 80 : 0, 20);
         set(this.next, this.cx0 + this.cw - 14 - 92, by, 92, 20);
         set(this.skip, 0, 0, 0, 0);
         int sw = this.font.width("Skip") + 12;
         set(this.corner, this.cx0 + this.cw - 8 - sw, this.cy0 + 7, sw, 14);
      }
   }

   private void go(int p) {
      int to = Math.max(0, Math.min(PAGES - 1, p));
      if (to == this.page) {
         return;
      }

      this.dir = to > this.page ? 1 : -1;
      this.changedAt = System.currentTimeMillis();
      this.page = to;
      this.layout();
   }

   private void tour() {
      // From Settings › About the menu itself is the parent: the tour walks through that one.
      QuickTour.start(this.parent);
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      double x = click.x();
      double y = click.y();
      if (in(this.next, x, y)) {
         LabUi.press("qs:next");
         if (this.page == PAGES - 1) {
            this.tour();
         } else {
            this.go(this.page + 1);
         }
      } else if (in(this.back, x, y)) {
         LabUi.press("qs:back");
         this.go(this.page - 1);
      } else if (in(this.skip, x, y) || in(this.corner, x, y)) {
         this.onClose();
      }

      return true;
   }

   @Override
   protected boolean onKey(AstraBaseScreen.Key input) {
      int k = input.key();
      if (input.isEscape()) {
         this.onClose();
      } else if (k == Keys.of(262) || k == Keys.of(257) || k == Keys.of(335)) {
         if (this.page == PAGES - 1) {
            this.tour();
         } else {
            this.go(this.page + 1);
         }
      } else if (k == Keys.of(263)) {
         this.go(this.page - 1);
      }

      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (Lab.on() != this.linesLab) {
         // The look changed while open (Glass / Graphite and Classic use different fonts).
         this.wrap();
         this.layout();
      }

      if (this.linesLab) {
         this.renderLab(ctx, mx, my);
      } else {
         this.renderClassic(ctx, mx, my);
      }
   }

   /** Glass / Graphite: one window, an icon well per card, the text sliding in when the card changes. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      Design d = Lab.d();
      long now = System.currentTimeMillis();
      float open = LabUi.ease((now - this.openedAt) / 320.0F);
      float turn = LabUi.ease((now - this.changedAt) / 300.0F);
      float x = this.cx0;
      float top = this.cy0;
      float w = this.cw;
      float cx = x + w / 2.0F;
      Lab.begin(ctx);
      LabUi.backdrop(this.width, this.height, open * 0.6F);
      Lab.alpha(open);
      LabUi.window(x, top + (1.0F - open) * 8.0F, w, this.ch);
      Lab.text(Lab.MEDIUM, 7.0F, COUNTERS[this.page], x + 14.0F, top + 14.0F, d.muted);
      if (this.corner[2] > 0) {
         float hv = LabUi.hover("qs:corner", in(this.corner, mx, my));
         Lab.text(Lab.SEMIBOLD, 7.5F, "Skip", this.corner[0] + 6.0F, this.corner[1] + this.corner[3] / 2.0F, Lab.mix(d.muted, d.text, hv));
      }

      float shift = (1.0F - turn) * 14.0F * this.dir;
      Lab.alpha(open * turn);
      float well = 34.0F;
      float wr = Math.min(d.wellRadius * 0.5F, well / 2.0F);
      Lab.rect(cx - well / 2.0F + shift, top + 16.0F, well, well, wr, d.wellOn);
      Lab.border(cx - well / 2.0F + shift, top + 16.0F, well, well, wr, 1.0F, d.wellLine, d.wellLine);
      if (this.page == 0) {
         Lab.logo(cx + shift, top + 16.0F + well / 2.0F, 18.0F, d.accent);
      } else {
         Lab.icon(ICONS[this.page], cx + shift, top + 16.0F + well / 2.0F, 16.0F, d.iconStroke, d.wellOnIcon);
      }

      LabUi.centered(Lab.BOLD, 12.0F, TITLES[this.page], cx + shift, top + 66.0F, d.text);
      float y = top + 84.0F;
      List<String> lines = this.labLines[this.page];
      for (int i = 0; i < lines.size(); i++) {
         LabUi.centered(Lab.MEDIUM, TEXT, lines.get(i), cx + shift, y, d.muted);
         y += 11.0F;
      }

      Lab.alpha(open);
      // Card dots: the current one is a longer pill.
      float dotsY = top + this.ch - 44.0F;
      float dx = cx - (PAGES * 8.0F + 6.0F) / 2.0F;
      for (int i = 0; i < PAGES; i++) {
         float dw = i == this.page ? 14.0F : 4.0F;
         Lab.rect(dx, dotsY - 2.0F, dw, 4.0F, 2.0F, i == this.page ? d.accent : d.trackOff);
         dx += dw + 4.0F;
      }

      boolean last = this.page == PAGES - 1;
      if (this.back[2] > 0) {
         LabUi.button("qs:back", "Back", Icon.BACK, this.back[0], this.back[1], this.back[2], this.back[3], mx, my, false);
      }

      if (this.skip[2] > 0) {
         LabUi.button("qs:skip", "Skip", null, this.skip[0], this.skip[1], this.skip[2], this.skip[3], mx, my, false);
      }

      LabUi.button("qs:next", last ? "Take the tour" : "Next", last ? Icon.COMPASS : Icon.NEXT, this.next[0], this.next[1], this.next[2], this.next[3], mx, my, true);
      Lab.end();
   }

   /** Classic: the old dark card with the Astra logo and flat buttons. */
   private void renderClassic(GuiGraphics ctx, int mx, int my) {
      int accent = 0xFF000000 | MenuTheme.accent();
      ctx.fill(0, 0, this.width, this.height, 0x66000000);
      MenuTheme.roundR(ctx, this.cx0, this.cy0, this.cw, this.ch, 8, 0xE8101016);
      MenuTheme.outlineR(ctx, this.cx0, this.cy0, this.cw, this.ch, 8, MenuTheme.edgeSoft());
      ctx.drawString(this.font, COUNTERS[this.page], this.cx0 + 10, this.cy0 + 10, MenuTheme.subtext(), false);
      if (this.corner[2] > 0) {
         ctx.drawString(this.font, "Skip", this.corner[0] + 6, this.corner[1] + 3, in(this.corner, mx, my) ? -1 : MenuTheme.subtext(), false);
      }

      int cx = this.cx0 + this.cw / 2;
      int top = this.cy0;
      if (this.page == 0) {
         Gui.texture(ctx, ICON, cx - 14, top + 18, 28, 28, 128, 128, -1);
      } else {
         MenuTheme.roundR(ctx, cx - 15, top + 17, 30, 30, 6, 0x30000000 | (accent & 0xFFFFFF));
         MenuTheme.outlineR(ctx, cx - 15, top + 17, 30, 30, 6, accent);
         ctx.drawString(this.font, NUMBERS[this.page], cx - 2, top + 28, accent, false);
      }

      ctx.drawCenteredString(this.font, TITLES[this.page], cx, top + 58, accent);
      int y = top + 78;
      List<FormattedCharSequence> lines = this.vanillaLines[this.page];
      for (int i = 0; i < lines.size(); i++) {
         ctx.drawCenteredString(this.font, lines.get(i), cx, y, MenuTheme.text());
         y += 11;
      }

      int dotsY = top + this.ch - 44;
      int dx = cx - (PAGES * 8 + 6) / 2;
      for (int i = 0; i < PAGES; i++) {
         int dw = i == this.page ? 14 : 4;
         ctx.fill(dx, dotsY - 1, dx + dw, dotsY + 2, i == this.page ? accent : 0x50FFFFFF);
         dx += dw + 4;
      }

      boolean last = this.page == PAGES - 1;
      if (this.back[2] > 0) {
         this.flatButton(ctx, this.back, "‹ Back", false, mx, my, accent);
      }

      if (this.skip[2] > 0) {
         this.flatButton(ctx, this.skip, "Skip", false, mx, my, accent);
      }

      this.flatButton(ctx, this.next, last ? "Take the tour" : "Next ›", true, mx, my, accent);
   }

   private void flatButton(GuiGraphics ctx, int[] r, String label, boolean primary, int mx, int my, int accent) {
      boolean h = in(r, mx, my);
      int fill = primary ? (h ? 0xF0000000 : 0xC0000000) | (accent & 0xFFFFFF) : h ? 0xFF3A3A46 : 0xFF2A2A33;
      MenuTheme.roundR(ctx, r[0], r[1], r[2], r[3], 5, fill);
      MenuTheme.outlineR(ctx, r[0], r[1], r[2], r[3], 5, primary ? accent : MenuTheme.edgeSoft());
      ctx.drawCenteredString(this.font, label, r[0] + r[2] / 2, r[1] + (r[3] - 8) / 2, -1);
   }

   /** Game test: the card shown. */
   public int pageForTest() {
      return this.page;
   }
}
