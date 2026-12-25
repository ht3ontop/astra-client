package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.Notices;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Icon;
import com.astra.gui.lab.Lab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * The owner's announcement / vote / survey, shown once on the title screen (Notices). Survey: a text box with a
 * counter and Send; vote: one row per option (plus an optional text box); announcement: just the text and OK.
 * X, Esc and Skip close it. Draws itself in all three looks (Glass / Graphite with the lab kit, Classic plain).
 */
public class NoticeScreen extends Screen {
   private static final float TEXT = 7.5F;
   private static final int LINE = 10;
   private static final int OPT_H = 18;
   private static final int AREA_H = 62;
   private static final int BTN_H = 18;

   private final Screen parent;
   private final Notices.Notice notice;
   private final boolean testOnly;
   private final long openedAt = System.currentTimeMillis();
   private final List<Integer> picked = new ArrayList<>();
   private String text = "";
   private int cursor;
   private boolean areaFocused = true;
   /** 0 = asking, 1 = sending, 2 = thanks. */
   private int stage;
   private String error;

   public NoticeScreen(Screen parent, Notices.Notice notice, boolean testOnly) {
      super(Component.literal(notice.title().isEmpty() ? "Astra" : notice.title()));
      this.parent = parent;
      this.notice = notice;
      this.testOnly = testOnly;
   }

   private boolean lab() {
      return Lab.on();
   }

   private boolean hasArea() {
      return this.notice.freeText() && this.notice.asks();
   }

   private boolean isVote() {
      return "vote".equals(this.notice.kind());
   }

   // --- measuring --------------------------------------------------------------------------------

   private float w(String s) {
      return this.lab() ? Lab.width(Lab.MEDIUM, TEXT, s) : this.font.width(s);
   }

   private float wBold(String s) {
      return this.lab() ? Lab.width(Lab.BOLD, 10.5F, s) : this.font.width(s);
   }

   /** Word wrap for read-only text. */
   private List<String> wrap(String s, float room, boolean bold) {
      List<String> out = new ArrayList<>();
      for (String para : s.split("\n", -1)) {
         StringBuilder line = new StringBuilder();
         for (String word : para.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && (bold ? this.wBold(next) : this.w(next)) > room) {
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

   /** Line starts (index into text) for the text box: breaks at spaces when it can, else mid-word. */
   private List<int[]> editLines(float room) {
      List<int[]> out = new ArrayList<>();
      int start = 0;
      int n = this.text.length();
      while (true) {
         int end = start;
         int lastSpace = -1;
         while (end < n && this.text.charAt(end) != '\n' && this.w(this.text.substring(start, end + 1)) <= room) {
            if (this.text.charAt(end) == ' ') {
               lastSpace = end;
            }

            end++;
         }

         if (end < n && this.text.charAt(end) != '\n' && lastSpace >= start) {
            end = lastSpace + 1;
         } else if (end == start && end < n && this.text.charAt(end) != '\n') {
            end++;
         }

         out.add(new int[]{start, end});
         if (end >= n) {
            break;
         }

         start = this.text.charAt(end) == '\n' ? end + 1 : end;
         if (start >= n && this.text.charAt(end) == '\n') {
            out.add(new int[]{start, start});
            break;
         }
      }

      return out;
   }

   // --- layout -----------------------------------------------------------------------------------

   private float winW() {
      return Math.min(300.0F, this.width - 30.0F);
   }

   private float pad() {
      return 14.0F;
   }

   private float room() {
      return this.winW() - 2.0F * this.pad();
   }

   /** Heights: title lines, body lines. */
   private List<String> titleLines() {
      return this.wrap(this.notice.title(), this.room() - 20.0F, true);
   }

   private List<String> bodyLines() {
      return this.notice.text().isEmpty() ? List.of() : this.wrap(this.notice.text(), this.room(), false);
   }

   private float contentH() {
      float h = this.pad() + this.titleLines().size() * 13.0F + 4.0F + this.bodyLines().size() * LINE + 8.0F;
      if (this.stage == 2) {
         return this.pad() + 70.0F + BTN_H + this.pad();
      }

      if (this.isVote()) {
         h += this.notice.options().size() * (OPT_H + 4.0F) + 2.0F;
      }

      if (this.hasArea()) {
         h += AREA_H + 14.0F;
      }

      h += 12.0F + BTN_H + this.pad();
      return h;
   }

   private float[] win() {
      float ww = this.winW();
      float wh = Math.min(this.height - 20.0F, this.contentH());
      return new float[]{(this.width - ww) / 2.0F, (this.height - wh) / 2.0F, ww, wh};
   }

   private float[] closeRect() {
      float[] wn = this.win();
      return new float[]{wn[0] + wn[2] - 22.0F, wn[1] + 8.0F, 14.0F, 14.0F};
   }

   /** y where the options / text box start. */
   private float formTop() {
      float[] wn = this.win();
      return wn[1] + this.pad() + this.titleLines().size() * 13.0F + 4.0F + this.bodyLines().size() * LINE + 8.0F;
   }

   private float[] optRect(int i) {
      float[] wn = this.win();
      return new float[]{wn[0] + this.pad(), this.formTop() + i * (OPT_H + 4.0F), this.room(), OPT_H};
   }

   private float[] areaRect() {
      float[] wn = this.win();
      float y = this.formTop() + (this.isVote() ? this.notice.options().size() * (OPT_H + 4.0F) + 2.0F : 0.0F);
      return new float[]{wn[0] + this.pad(), y, this.room(), AREA_H};
   }

   /** Main button (Send / OK / Close) and the Skip button. */
   private float[] mainBtn() {
      float[] wn = this.win();
      float bw = this.stage == 2 || !this.notice.asks() ? 90.0F : 80.0F;
      float y = wn[1] + wn[3] - this.pad() - BTN_H;
      if (this.stage == 2 || !this.notice.asks()) {
         return new float[]{wn[0] + (wn[2] - bw) / 2.0F, y, bw, BTN_H};
      }

      return new float[]{wn[0] + wn[2] - this.pad() - bw, y, bw, BTN_H};
   }

   private float[] skipBtn() {
      float[] m = this.mainBtn();
      return new float[]{m[0] - 66.0F, m[1], 60.0F, BTN_H};
   }

   private boolean canSend() {
      if (this.stage != 0) {
         return false;
      }

      if (this.isVote()) {
         return !this.picked.isEmpty();
      }

      return this.text.trim().length() >= 2;
   }

   // --- drawing ----------------------------------------------------------------------------------

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (this.lab()) {
         this.renderLab(ctx, mx, my);
      } else {
         this.renderClassic(ctx, mx, my);
      }
   }

   private static boolean in(double mx, double my, float[] r) {
      return mx >= r[0] && my >= r[1] && mx < r[0] + r[2] && my < r[1] + r[3];
   }

   private String counter() {
      return this.text.length() + " / " + this.notice.maxLen();
   }

   private String hint() {
      return this.isVote() ? "Anything else? (optional)" : "Type your answer here...";
   }

   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      Design d = Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 280.0F);
      float[] wn = this.win();
      Lab.begin(ctx);
      LabUi.backdrop(this.width, this.height, k * 0.55F);
      Lab.alpha(k);
      LabUi.window(wn[0], wn[1], wn[2], wn[3]);
      float[] cr = this.closeRect();
      LabUi.iconButton("notice:x", Icon.CLOSE, cr[0], cr[1], cr[2], mx, my);
      float x = wn[0] + this.pad();
      float y = wn[1] + this.pad();
      if (this.stage == 2) {
         LabUi.well(Icon.CHECK, wn[0] + wn[2] / 2.0F - 13.0F, y, 26.0F, true);
         LabUi.centered(Lab.BOLD, 11.0F, "Thanks!", wn[0] + wn[2] / 2.0F, y + 37.0F, d.text);
         LabUi.centered(Lab.MEDIUM, TEXT, "Your answer was sent to the Astra team.", wn[0] + wn[2] / 2.0F, y + 51.0F, d.muted);
         float[] m = this.mainBtn();
         LabUi.button("notice:close", "Close", null, m[0], m[1], m[2], m[3], mx, my, true);
         Lab.end();
         return;
      }

      Lab.icon(this.notice.asks() ? Icon.CHAT : Icon.BELL, x + 4.0F, y + 6.0F, 9.0F, d.iconStroke, d.accent);
      for (String t : this.titleLines()) {
         Lab.text(Lab.BOLD, 10.5F, t, x + 13.0F, y + 6.0F, d.text);
         y += 13.0F;
      }

      y += 4.0F;
      for (String t : this.bodyLines()) {
         Lab.text(Lab.MEDIUM, TEXT, t, x, y + 4.0F, d.muted);
         y += LINE;
      }

      if (this.isVote()) {
         for (int i = 0; i < this.notice.options().size(); i++) {
            float[] r = this.optRect(i);
            boolean on = this.picked.contains(i);
            float hv = LabUi.hover("notice:o" + i, in(mx, my, r));
            LabUi.card(r[0], r[1], r[2], r[3], Math.max(hv * 0.7F, on ? 0.5F : 0.0F));
            float bx = r[0] + 6.0F;
            float by = r[1] + (r[3] - 9.0F) / 2.0F;
            float rad = this.notice.multi() ? 2.5F : 4.5F;
            Lab.rect(bx, by, 9.0F, 9.0F, rad, on ? d.accent : d.control);
            Lab.border(bx, by, 9.0F, 9.0F, rad, 1.0F, on ? d.accent : d.controlLine, on ? d.accent : d.controlLine);
            if (on) {
               Lab.icon(Icon.CHECK, bx + 4.5F, by + 4.5F, 6.5F, d.iconStroke, d.knobOn);
            }

            Lab.text(Lab.SEMIBOLD, TEXT, Lab.fit(Lab.SEMIBOLD, TEXT, this.notice.options().get(i), r[2] - 26.0F), bx + 15.0F, r[1] + r[3] / 2.0F, d.text);
         }
      }

      if (this.hasArea()) {
         float[] a = this.areaRect();
         LabUi.field(a[0], a[1], a[2], a[3], this.areaFocused && this.stage == 0);
         this.drawArea(a, d.text, d.muted, d.accent);
         Lab.text(Lab.MEDIUM, 6.5F, this.counter(), a[0] + a[2] - Lab.width(Lab.MEDIUM, 6.5F, this.counter()), a[1] + a[3] + 6.0F,
            this.text.length() >= this.notice.maxLen() ? 0xFFFF7070 : d.muted);
      }

      if (this.error != null) {
         float[] m = this.mainBtn();
         Lab.text(Lab.MEDIUM, 6.5F, Lab.fit(Lab.MEDIUM, 6.5F, this.error, this.room() - 150.0F), x, m[1] + m[3] / 2.0F, 0xFFFF7070);
      } else if (this.stage == 1) {
         float[] m = this.mainBtn();
         Lab.text(Lab.MEDIUM, 6.5F, "Sending...", x, m[1] + m[3] / 2.0F, d.muted);
      }

      float[] m = this.mainBtn();
      if (this.notice.asks()) {
         float[] s = this.skipBtn();
         LabUi.button("notice:skip", "Skip", null, s[0], s[1], s[2], s[3], mx, my, false);
         Lab.alpha(k * (this.canSend() ? 1.0F : 0.45F));
         LabUi.button("notice:send", "Send", null, m[0], m[1], m[2], m[3], mx, my, true);
         Lab.alpha(k);
      } else {
         LabUi.button("notice:ok", "OK", null, m[0], m[1], m[2], m[3], mx, my, true);
      }

      Lab.end();
   }

   /** The text box contents (both looks): wrapped lines, hint when empty, blinking cursor. */
   private void drawArea(float[] a, int textCol, int mutedCol, int accent) {
      float ix = a[0] + 6.0F;
      float iy = a[1] + 5.0F;
      float room = a[2] - 12.0F;
      int maxLines = (int)((a[3] - 8.0F) / LINE);
      List<int[]> lines = this.editLines(room);
      int curLine = 0;
      for (int i = 0; i < lines.size(); i++) {
         if (this.cursor >= lines.get(i)[0] && this.cursor <= lines.get(i)[1]) {
            curLine = i;
            if (this.cursor < lines.get(i)[1] || i == lines.size() - 1) {
               break;
            }
         }
      }

      int first = Math.max(0, curLine - maxLines + 1);
      boolean blink = this.areaFocused && this.stage == 0 && (System.currentTimeMillis() / 500L) % 2L == 0L;
      if (this.text.isEmpty()) {
         this.drawText(this.hint(), ix, iy, mutedCol);
      }

      for (int i = first; i < Math.min(lines.size(), first + maxLines); i++) {
         int[] l = lines.get(i);
         float ly = iy + (i - first) * LINE;
         this.drawText(this.text.substring(l[0], l[1]).replace("\n", ""), ix, ly, textCol);
         if (blink && i == curLine) {
            float cx = ix + this.w(this.text.substring(l[0], Math.min(this.cursor, l[1])));
            if (this.lab()) {
               Lab.rect(cx, ly, 1.0F, 8.0F, 0.0F, accent);
            }
         }
      }

      this.cursorAt = null;
      if (blink && !this.lab() && curLine >= first) {
         int[] l = lines.get(curLine);
         this.cursorAt = new float[]{ix + this.w(this.text.substring(l[0], Math.min(this.cursor, l[1]))), iy + (curLine - first) * LINE};
      }
   }

   private float[] cursorAt;
   private GuiGraphics classicCtx;

   private void drawText(String s, float x, float y, int col) {
      if (this.lab()) {
         Lab.text(Lab.MEDIUM, TEXT, s, x, y + 4.0F, col);
      } else {
         GuiGraphics ctx = this.classicCtx;
         ctx.drawString(this.font, s, (int)x, (int)y, col, false);
      }
   }

   private void renderClassic(GuiGraphics ctx, int mx, int my) {
      this.classicCtx = ctx;
      ctx.fill(0, 0, this.width, this.height, 0x90000000);
      float[] wn = this.win();
      int wx = (int)wn[0];
      int wy = (int)wn[1];
      int ww = (int)wn[2];
      int wh = (int)wn[3];
      int acc = 0xFF000000 | MenuTheme.accent();
      MenuTheme.roundR(ctx, wx, wy, ww, wh, 8, 0xF0101016);
      MenuTheme.outlineR(ctx, wx, wy, ww, wh, 8, MenuTheme.edgeSoft());
      float[] cr = this.closeRect();
      boolean xh = in(mx, my, cr);
      MenuTheme.roundR(ctx, (int)cr[0], (int)cr[1], (int)cr[2], (int)cr[3], 7, xh ? 0x50FFFFFF : 0x28FFFFFF);
      ctx.drawCenteredString(this.font, "\u2715", (int)(cr[0] + cr[2] / 2.0F), (int)(cr[1] + 3.0F), 0xFFFFFFFF);
      int x = wx + (int)this.pad();
      float y = wy + this.pad();
      if (this.stage == 2) {
         ctx.drawCenteredString(this.font, "\u2714", wx + ww / 2, (int)y + 4, acc);
         ctx.drawCenteredString(this.font, "Thanks!", wx + ww / 2, (int)y + 20, 0xFFFFFFFF);
         ctx.drawCenteredString(this.font, "Your answer was sent to the Astra team.", wx + ww / 2, (int)y + 34, MenuTheme.subtext());
         this.classicButton(ctx, this.mainBtn(), "Close", true, mx, my);
         return;
      }

      for (String t : this.titleLines()) {
         ctx.drawString(this.font, t, x, (int)y + 2, acc, true);
         y += 13.0F;
      }

      y += 4.0F;
      for (String t : this.bodyLines()) {
         ctx.drawString(this.font, t, x, (int)y, MenuTheme.text(), false);
         y += LINE;
      }

      if (this.isVote()) {
         for (int i = 0; i < this.notice.options().size(); i++) {
            float[] r = this.optRect(i);
            boolean on = this.picked.contains(i);
            boolean hv = in(mx, my, r);
            MenuTheme.roundR(ctx, (int)r[0], (int)r[1], (int)r[2], (int)r[3], 4, on ? 0x50000000 | (acc & 0xFFFFFF) : hv ? 0x30FFFFFF : 0x1CFFFFFF);
            int bx = (int)r[0] + 6;
            int by = (int)(r[1] + (r[3] - 8.0F) / 2.0F);
            ctx.fill(bx, by, bx + 8, by + 8, on ? acc : 0xFF55556A);
            ctx.drawString(this.font, this.notice.options().get(i), bx + 14, (int)(r[1] + (r[3] - 8.0F) / 2.0F), 0xFFFFFFFF, false);
         }
      }

      if (this.hasArea()) {
         float[] a = this.areaRect();
         MenuTheme.roundR(ctx, (int)a[0], (int)a[1], (int)a[2], (int)a[3], 4, 0xFF0C0C12);
         MenuTheme.outlineR(ctx, (int)a[0], (int)a[1], (int)a[2], (int)a[3], 4, this.areaFocused ? acc : 0xFF34343F);
         this.drawArea(a, 0xFFFFFFFF, 0xFF808090, acc);
         if (this.cursorAt != null) {
            ctx.fill((int)this.cursorAt[0], (int)this.cursorAt[1] - 1, (int)this.cursorAt[0] + 1, (int)this.cursorAt[1] + 9, acc);
         }

         String c = this.counter();
         ctx.drawString(this.font, c, (int)(a[0] + a[2] - this.font.width(c)), (int)(a[1] + a[3] + 3.0F),
            this.text.length() >= this.notice.maxLen() ? 0xFFFF7070 : MenuTheme.subtext(), false);
      }

      float[] m = this.mainBtn();
      if (this.error != null) {
         ctx.drawString(this.font, this.font.plainSubstrByWidth(this.error, (int)(this.room() - 150.0F)), x, (int)(m[1] + 5.0F), 0xFFFF7070, false);
      } else if (this.stage == 1) {
         ctx.drawString(this.font, "Sending...", x, (int)(m[1] + 5.0F), MenuTheme.subtext(), false);
      }

      if (this.notice.asks()) {
         this.classicButton(ctx, this.skipBtn(), "Skip", false, mx, my);
         this.classicButton(ctx, m, "Send", this.canSend(), mx, my);
      } else {
         this.classicButton(ctx, m, "OK", true, mx, my);
      }
   }

   private void classicButton(GuiGraphics ctx, float[] r, String label, boolean primary, int mx, int my) {
      boolean hv = in(mx, my, r);
      int acc = 0xFF000000 | MenuTheme.accent();
      int fill = primary ? (hv ? acc : (acc & 0x00FFFFFF) | 0xD0000000) : (hv ? 0x50FFFFFF : 0x30FFFFFF);
      MenuTheme.roundR(ctx, (int)r[0], (int)r[1], (int)r[2], (int)r[3], 5, fill);
      ctx.drawCenteredString(this.font, label, (int)(r[0] + r[2] / 2.0F), (int)(r[1] + (r[3] - 8.0F) / 2.0F), 0xFFFFFFFF);
   }

   // --- input ------------------------------------------------------------------------------------

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }

      double mx = click.x();
      double my = click.y();
      if (in(mx, my, this.closeRect())) {
         LabUi.press("notice:x");
         this.onClose();
         return true;
      }

      if (in(mx, my, this.mainBtn())) {
         if (this.stage == 2 || !this.notice.asks()) {
            this.onClose();
         } else if (this.canSend()) {
            LabUi.press("notice:send");
            this.send();
         }

         return true;
      }

      if (this.notice.asks() && this.stage == 0 && in(mx, my, this.skipBtn())) {
         LabUi.press("notice:skip");
         this.onClose();
         return true;
      }

      if (this.stage == 0 && this.isVote()) {
         for (int i = 0; i < this.notice.options().size(); i++) {
            if (in(mx, my, this.optRect(i))) {
               Integer box = i;
               if (this.picked.contains(box)) {
                  this.picked.remove(box);
               } else {
                  if (!this.notice.multi()) {
                     this.picked.clear();
                  }

                  this.picked.add(box);
               }

               this.error = null;
               return true;
            }
         }
      }

      if (this.hasArea()) {
         this.areaFocused = in(mx, my, this.areaRect());
         if (this.areaFocused) {
            this.cursor = this.text.length();
         }
      }

      return true;
   }

   private void send() {
      this.stage = 1;
      this.error = null;
      if (this.testOnly) {
         this.stage = 2;
         return;
      }

      List<Integer> choices = new ArrayList<>(this.picked);
      Notices.answer(this.notice, this.text.trim(), choices).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         if (err == null) {
            this.stage = 2;
         } else {
            this.stage = 0;
            this.error = err;
         }
      }));
   }

   private void insert(String s) {
      if (this.stage != 0 || !this.hasArea() || !this.areaFocused) {
         return;
      }

      StringBuilder ok = new StringBuilder();
      s.codePoints().forEach(cp -> {
         if (cp == '\n' || (cp >= 32 && cp != 127 && !(cp >= 0x80 && cp < 0xA0))) {
            ok.appendCodePoint(cp == '\t' ? ' ' : cp);
         }
      });
      String add = ok.toString();
      int room = this.notice.maxLen() - this.text.length();
      if (room <= 0 || add.isEmpty()) {
         return;
      }

      if (add.length() > room) {
         add = add.substring(0, room);
      }

      this.text = this.text.substring(0, this.cursor) + add + this.text.substring(this.cursor);
      this.cursor += add.length();
      this.error = null;
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (this.hasArea() && this.areaFocused && this.stage == 0) {
         this.insert(event.codepointAsString());
         return true;
      }

      return super.charTyped(event);
   }

   @Override
   public boolean keyPressed(KeyEvent key) {
      int k = key.key();
      if (k == com.astra.compat.Keys.of(256)) {
         this.onClose();
         return true;
      }

      if (!this.hasArea() || !this.areaFocused || this.stage != 0) {
         if ((k == 257 || k == 335) && (this.stage == 2 || !this.notice.asks())) {
            this.onClose();
            return true;
         }

         return super.keyPressed(key);
      }

      boolean ctrl = key.hasControlDown();
      switch (k) {
         case 259 -> { // backspace
            if (this.cursor > 0) {
               this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
               this.cursor--;
            }
         }
         case 261 -> { // delete
            if (this.cursor < this.text.length()) {
               this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
            }
         }
         case 263 -> this.cursor = Math.max(0, this.cursor - 1);
         case 262 -> this.cursor = Math.min(this.text.length(), this.cursor + 1);
         case 268 -> this.cursor = 0;
         case 269 -> this.cursor = this.text.length();
         case 257, 335 -> {
            if (ctrl) {
               if (this.canSend()) {
                  this.send();
               }
            } else {
               this.insert("\n");
            }
         }
         case 86 -> {
            if (ctrl) {
               this.insert(Minecraft.getInstance().keyboardHandler.getClipboard());
            }
         }
         default -> {
            return super.keyPressed(key);
         }
      }

      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   // --- game test --------------------------------------------------------------------------------

   /** Game test: fills in an answer without typing. */
   public void typeForTest(String s) {
      this.insert(s);
   }

   public void pickForTest(int i) {
      if (!this.picked.contains(i)) {
         this.picked.add(i);
      }
   }

   public void sendForTest() {
      if (this.canSend()) {
         this.send();
      }
   }
}
