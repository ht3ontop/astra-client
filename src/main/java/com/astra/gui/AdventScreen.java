package com.astra.gui;

import com.astra.Advent;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * The Astra Advent calendar: a winter night with snow, 24 wrapped gift doors (one per day of December,
 * missed ones stay openable), a door that swings open with sparkles and a reward card, the days until
 * Christmas Eve and how many doors you have opened.
 */
public class AdventScreen extends Screen {
   private static final int COLS = 6;
   private static final int GAP = 7;
   /** Gift wrap colours: paper, darker paper, ribbon. */
   private static final int[][] WRAP = {
      {0xFFC8323F, 0xFF8E1F2B, 0xFFFFD36B},
      {0xFF2E8B57, 0xFF1D5E3A, 0xFFF4F0E6},
      {0xFF3466C2, 0xFF22468A, 0xFFE6ECFF},
      {0xFFE9B949, 0xFFB78A27, 0xFFC8323F},
      {0xFF8E5BD6, 0xFF6440A0, 0xFFFFD36B},
      {0xFFF2F2F2, 0xFFC9CDD6, 0xFFC8323F},
   };
   private static final int[] SPARK = {0xFFFFD36B, 0xFFFFFFFF, 0xFFFF6B7A, 0xFF8FE3A8};
   private final Screen parent;
   /** Doors that are swinging open: day -> when the click happened. */
   private final Map<Integer, Long> opening = new HashMap<>();
   private final List<float[]> sparks = new ArrayList<>();
   private final Map<Integer, Float> lift = new HashMap<>();
   private long openedAt = System.currentTimeMillis();
   private long lastFrame = System.currentTimeMillis();
   /** The reward card in the middle (null = none). */
   private String cardTitle;
   private List<String> cardLines = List.of();
   private boolean cardBad;
   private long cardAt;

   public AdventScreen(Screen parent) {
      super(Component.literal("Astra Advent Calendar"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      Advent.refresh();
      this.openedAt = System.currentTimeMillis();
   }

   private int tileW() {
      return Math.min(96, (this.width - 40 - (COLS - 1) * GAP) / COLS);
   }

   private int tileH() {
      return Math.max(34, Math.min(62, (this.height - 118 - 3 * GAP) / 4));
   }

   private int left() {
      return (this.width - (COLS * this.tileW() + (COLS - 1) * GAP)) / 2;
   }

   private int top() {
      return 58;
   }

   private int doorX(int day) {
      return this.left() + (day - 1) % COLS * (this.tileW() + GAP);
   }

   private int doorY(int day) {
      return this.top() + (day - 1) / COLS * (this.tileH() + GAP);
   }

   private static int a(int argb, float k) {
      int al = Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, k)));
      return al << 24 | argb & 0xFFFFFF;
   }

   private static int mix(int c1, int c2, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      int r = (int)((c1 >> 16 & 255) + ((c2 >> 16 & 255) - (c1 >> 16 & 255)) * k);
      int g = (int)((c1 >> 8 & 255) + ((c2 >> 8 & 255) - (c1 >> 8 & 255)) * k);
      int b = (int)((c1 & 255) + ((c2 & 255) - (c1 & 255)) * k);
      int al = (int)((c1 >>> 24) + ((c2 >>> 24) - (c1 >>> 24)) * k);
      return al << 24 | r << 16 | g << 8 | b;
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      // a winter night: deep blue sky, twinkling stars, a soft moon and snowy hills
      ctx.fillGradient(0, 0, this.width, this.height, 0xFF070B1C, 0xFF1A2447);
      long now = System.currentTimeMillis();
      for (int i = 0; i < 60; i++) {
         int sx = Math.floorMod(i * 97 + 13, Math.max(1, this.width));
         int sy = Math.floorMod(i * 53 + 7, Math.max(1, this.height * 2 / 3));
         float tw = 0.45F + 0.55F * (float)Math.sin(now / 700.0 + i * 1.7);
         ctx.fill(sx, sy, sx + 1, sy + 1, a(0xFFFFFFFF, 0.25F + 0.6F * tw));
      }

      // the moon: a round disc with a soft round glow
      int mxp = this.width - 60;
      this.disc(ctx, mxp, 30, 30, 0x0CFFF4D6);
      this.disc(ctx, mxp, 30, 20, 0x14FFF4D6);
      this.disc(ctx, mxp, 30, 13, 0x22FFF4D6);
      this.disc(ctx, mxp, 30, 9, 0xFFF7F1DC);
      this.disc(ctx, mxp + 3, 28, 2, 0xFFE4DCC2);
      this.disc(ctx, mxp - 3, 33, 1, 0xFFE4DCC2);
      this.hills(ctx, this.height - 52, 0xFF2B3A66, 0.011, 9, 0.0);
      this.hills(ctx, this.height - 34, 0xFFDCE8F7, 0.017, 6, 1.7);
   }

   private void disc(GuiGraphics ctx, int cx, int cy, int r, int colour) {
      for (int dy = -r; dy <= r; dy++) {
         int half = (int)Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
         ctx.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, colour);
      }
   }

   private void hills(GuiGraphics ctx, int base, int colour, double freq, int amp, double phase) {
      for (int x = 0; x < this.width; x += 2) {
         int y = base + (int)Math.round(Math.sin(x * freq + phase) * amp + Math.sin(x * freq * 2.3 + phase * 2) * amp * 0.4);
         ctx.fill(x, y, x + 2, this.height, colour);
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      long now = System.currentTimeMillis();
      float dt = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
      this.lastFrame = now;
      float intro = Math.min(1.0F, (now - this.openedAt) / 500.0F);
      intro = 1.0F - (1.0F - intro) * (1.0F - intro) * (1.0F - intro);
      // the falling snow from the winter menus
      com.astra.TitleSnow.flakes(ctx, this.width, this.height, intro);
      this.header(ctx, now);
      int w = this.tileW();
      int h = this.tileH();
      boolean card = this.cardTitle != null;
      for (Advent.Door d : Advent.doors()) {
         int x = this.doorX(d.day());
         int y = this.doorY(d.day());
         boolean hover = !card && mx >= x && mx < x + w && my >= y && my < y + h;
         // doors drop in one after the other when the calendar opens
         float in = Math.max(0.0F, Math.min(1.0F, ((now - this.openedAt) - d.day() * 22L) / 320.0F));
         float ease = 1.0F - (1.0F - in) * (1.0F - in);
         float l = this.lift.getOrDefault(d.day(), 0.0F);
         l += ((hover && (d.canOpen() || d.opened()) ? 1.0F : 0.0F) - l) * Math.min(1.0F, dt * 12.0F);
         this.lift.put(d.day(), l);
         int dy = Math.round((1.0F - ease) * -14.0F - l * 2.0F);
         if (ease > 0.01F) {
            this.door(ctx, d, x, y + dy, w, h, now, hover, ease);
         }
      }

      this.sparks(ctx, dt);
      if (!Advent.loaded() || Advent.doors().isEmpty()) {
         String s = !Advent.loaded() ? (Advent.error().isEmpty() ? "Loading the calendar..." : Advent.error()) : "The calendar is closed right now";
         ctx.drawCenteredString(this.font, s, this.width / 2, this.top() + 40, 0xFFDCE6FF);
      }

      this.doneButton(ctx, mx, my);
      if (card) {
         this.card(ctx, mx, my, now);
      }
   }

   private void header(GuiGraphics ctx, long now) {
      String title = "Advent Calendar";
      int tw = this.font.width(title) * 2;
      int tx = this.width / 2 - tw / 2;
      // a red ribbon behind the title
      int rw = tw + 44;
      AstraScreen.round(ctx, this.width / 2 - rw / 2, 6, rw, 24, 0xFFB52A37);
      ctx.fill(this.width / 2 - rw / 2 + 4, 9, this.width / 2 + rw / 2 - 4, 10, 0x40FFFFFF);
      ctx.pose().pushMatrix();
      ctx.pose().translate(tx, 10);
      ctx.pose().scale(2.0F, 2.0F);
      ctx.drawString(this.font, title, 1, 1, 0x80400A10, false);
      ctx.drawString(this.font, title, 0, 0, 0xFFFFF3D6, false);
      ctx.pose().popMatrix();
      float s = 0.6F + 0.4F * (float)Math.sin(now / 300.0);
      this.star(ctx, this.width / 2 - rw / 2 - 12, 18, 5, a(0xFFFFD36B, s));
      this.star(ctx, this.width / 2 + rw / 2 + 12, 18, 5, a(0xFFFFD36B, 1.4F - s));
      // days to Christmas Eve and how many doors are open
      LocalDate today = LocalDate.now();
      LocalDate eve = LocalDate.of(today.getMonthValue() == 12 && today.getDayOfMonth() > 26 ? today.getYear() + 1 : today.getYear(), 12, 24);
      long days = ChronoUnit.DAYS.between(today, eve);
      String left = days <= 0 ? "Merry Christmas!" : days == 1 ? "1 day until Christmas Eve" : days + " days until Christmas Eve";
      int opened = 0;
      for (Advent.Door d : Advent.doors()) {
         if (d.opened()) {
            opened++;
         }
      }

      int total = Math.max(1, Advent.doors().size());
      int bw = Math.min(230, this.width - 80);
      int bx = this.width / 2 - bw / 2;
      int by = 38;
      ctx.drawString(this.font, left, bx, by - 3, 0xFFDCE6FF, false);
      String prog = opened + " / " + Advent.doors().size() + " opened";
      ctx.drawString(this.font, prog, bx + bw - this.font.width(prog), by - 3, 0xFFFFD36B, false);
      AstraScreen.round(ctx, bx, by + 8, bw, 4, 0x40FFFFFF);
      int fill = Math.round(bw * Math.min(1.0F, opened / (float)total));
      if (fill > 0) {
         AstraScreen.round(ctx, bx, by + 8, Math.max(4, fill), 4, 0xFFFFD36B);
      }
   }

   private void star(GuiGraphics ctx, int cx, int cy, int r, int colour) {
      ctx.fill(cx - r, cy, cx + r + 1, cy + 1, colour);
      ctx.fill(cx, cy - r, cx + 1, cy + r + 1, colour);
      ctx.fill(cx - r / 2, cy - r / 2, cx + r / 2 + 1, cy + r / 2 + 1, a(colour, 0.6F));
   }

   private void door(GuiGraphics ctx, Advent.Door d, int x, int y, int w, int h, long now, boolean hover, float alpha) {
      int day = d.day();
      int[] wrap = day == 24 ? new int[]{0xFFE9B949, 0xFFA8761C, 0xFFFFFFFF} : WRAP[(day * 7) % WRAP.length];
      Long clicked = this.opening.get(day);
      float swing = clicked == null ? (d.opened() ? 1.0F : 0.0F) : Math.min(1.0F, (now - clicked) / 650.0F);
      boolean today = d.canOpen() && !d.opened() && clicked == null;
      AstraScreen.round(ctx, x + 1, y + 3, w, h, a(0x60000000, alpha));
      if (swing > 0.0F) {
         // the inside: warm light with the reward
         AstraScreen.round(ctx, x, y, w, h, a(0xFF3A2414, alpha));
         ctx.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, a(0xFF6B4523, alpha), a(0xFF2C1A0E, alpha));
         // the open door flap stays on the left: the inside starts right of it
         int open = Math.round(w * (1.0F - swing * 0.88F));
         int ix = x + Math.max(4, open + 4);
         int iw = x + w - 4 - ix;
         ctx.drawString(this.font, String.valueOf(day), ix, y + 4, a(0xFFFFD36B, alpha), false);
         int ty = y + 15;
         for (String r : d.rewards()) {
            for (FormattedCharSequence line : this.font.split(Component.literal(r), Math.max(10, iw))) {
               if (ty + 9 <= y + h - 2) {
                  ctx.drawString(this.font, line, ix, ty, a(0xFFFFF3D6, alpha * swing), false);
               }

               ty += 9;
            }
         }

         if (d.rewards().isEmpty()) {
            ctx.drawCenteredString(this.font, "✔", x + w / 2, y + h / 2 - 4, a(0xFF9FE3AE, alpha));
         }

         // the door flap folded to the left, getting thinner as it swings open
         int flap = Math.round(w * (1.0F - swing * 0.88F));
         if (flap > 2) {
            this.wrapped(ctx, x, y, flap, h, wrap, day, alpha, false, false, now);
            ctx.fill(x + flap - 1, y + 1, x + flap, y + h - 1, a(0x60000000, alpha));
         }

         return;
      }

      this.wrapped(ctx, x, y, w, h, wrap, day, alpha, today, hover, now);
      if (!d.canOpen()) {
         // a closed future door: dim, with a little lock
         AstraScreen.round(ctx, x, y, w, h, a(0x8C0A0F1F, alpha));
         int lx = x + w - 11;
         int ly = y + h - 12;
         int c = a(0xFFB8C0D0, alpha);
         ctx.fill(lx + 1, ly, lx + 6, ly + 1, c);
         ctx.fill(lx + 1, ly, lx + 2, ly + 3, c);
         ctx.fill(lx + 5, ly, lx + 6, ly + 3, c);
         ctx.fill(lx, ly + 3, lx + 7, ly + 8, c);
      }
   }

   /** A wrapped present: paper, a ribbon cross with a bow, snow on top and the day number on a tag. */
   private void wrapped(GuiGraphics ctx, int x, int y, int w, int h, int[] wrap, int day, float alpha, boolean today, boolean hover, long now) {
      int paper = hover ? mix(wrap[0], 0xFFFFFFFF, 0.12F) : wrap[0];
      AstraScreen.round(ctx, x, y, w, h, a(paper, alpha));
      ctx.fillGradient(x + 1, y + h / 2, x + w - 1, y + h - 1, 0x00000000, a(0x40000000, alpha));
      for (int i = 0; i < 8; i++) {
         int px = x + 4 + Math.floorMod(day * 13 + i * 23, Math.max(1, w - 8));
         int py = y + 4 + Math.floorMod(day * 7 + i * 17, Math.max(1, h - 8));
         ctx.fill(px, py, px + 1, py + 1, a(wrap[1], alpha));
      }

      if (w > 16) {
         int rib = wrap[2];
         int cx = x + w / 2;
         ctx.fill(cx - 2, y, cx + 2, y + h, a(rib, alpha));
         ctx.fill(x, y + h / 2 - 2, x + w, y + h / 2 + 2, a(rib, alpha));
         ctx.fill(cx - 1, y, cx, y + h, a(0x50FFFFFF, alpha));
         int by = y + h / 2;
         int dark = a(mix(rib, 0xFF000000, 0.25F), alpha);
         ctx.fill(cx - 7, by - 5, cx - 2, by - 1, a(rib, alpha));
         ctx.fill(cx + 2, by - 5, cx + 7, by - 1, a(rib, alpha));
         ctx.fill(cx - 6, by - 4, cx - 3, by - 2, dark);
         ctx.fill(cx + 3, by - 4, cx + 6, by - 2, dark);
         String num = String.valueOf(day);
         int nw = this.font.width(num) + 6;
         AstraScreen.round(ctx, x + 4, y + 4, nw, 11, a(0xFFF8F3E6, alpha));
         ctx.drawString(this.font, num, x + 7, y + 6, a(0xFF3A2414, alpha), false);
      }

      // snow lying on top
      for (int i = 1; i < w - 1; i++) {
         int sh = 1 + (int)Math.round(1.2 + Math.sin((x + i) * 0.35 + day) * 0.9);
         ctx.fill(x + i, y, x + i + 1, y + sh, a(0xFFF4F8FF, alpha));
      }

      if (today) {
         // today's door: a gold, breathing glow and "Open me!"
         float pulse = 0.5F + 0.5F * (float)Math.sin(now / 260.0);
         for (int r = 1; r <= 3; r++) {
            AstraScreen.outline(ctx, x - r, y - r, w + r * 2, h + r * 2, a(0xFFFFD36B, alpha * (0.55F - r * 0.13F) * (0.6F + 0.4F * pulse)));
         }

         String s = "Open me!";
         int sw = this.font.width(s) + 8;
         int sx = x + (w - sw) / 2;
         int sy = y + h - 13;
         AstraScreen.round(ctx, sx, sy, sw, 11, a(0xE0201410, alpha));
         ctx.drawString(this.font, s, sx + 4, sy + 2, a(0xFFFFD36B, alpha), false);
      }
   }

   private void burst(int x, int y, int w, int h) {
      for (int i = 0; i < 46; i++) {
         double ang = Math.random() * Math.PI * 2;
         double sp = 40 + Math.random() * 110;
         this.sparks.add(new float[]{x + w / 2.0F, y + h / 2.0F, (float)(Math.cos(ang) * sp), (float)(Math.sin(ang) * sp - 40), 1.0F, i % 4, 1 + (float)Math.floor(Math.random() * 2)});
      }
   }

   private void sparks(GuiGraphics ctx, float dt) {
      for (int i = this.sparks.size() - 1; i >= 0; i--) {
         float[] s = this.sparks.get(i);
         s[0] += s[2] * dt;
         s[1] += s[3] * dt;
         s[3] += 160.0F * dt;
         s[2] *= 1.0F - dt * 1.5F;
         s[4] -= dt * 0.9F;
         if (s[4] <= 0.0F) {
            this.sparks.remove(i);
            continue;
         }

         int sz = (int)s[6];
         int x = Math.round(s[0]);
         int y = Math.round(s[1]);
         ctx.fill(x, y, x + sz, y + sz, a(SPARK[(int)s[5]], s[4]));
      }
   }

   private int[] doneRect() {
      int bw = 90;
      return new int[]{this.width / 2 - bw / 2, this.height - 26, bw, 18};
   }

   private void doneButton(GuiGraphics ctx, int mx, int my) {
      int[] r = this.doneRect();
      boolean hov = this.cardTitle == null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
      AstraScreen.round(ctx, r[0], r[1], r[2], r[3], hov ? 0xFFC8323F : 0xFFA82835);
      ctx.fill(r[0] + 4, r[1] + 2, r[0] + r[2] - 4, r[1] + 3, 0x30FFFFFF);
      ctx.drawCenteredString(this.font, "Done", this.width / 2, r[1] + 5, 0xFFFFF3D6);
   }

   /** The reward card that pops up after a door opened. */
   private void card(GuiGraphics ctx, int mx, int my, long now) {
      float k = Math.min(1.0F, (now - this.cardAt) / 280.0F);
      float pop = 1.0F + 0.08F * (float)Math.sin(k * Math.PI) * (1.0F - k);
      ctx.fill(0, 0, this.width, this.height, a(0x90000000, k));
      int cw = Math.min(240, this.width - 40);
      int lines = Math.max(1, this.cardLines.size());
      int ch = 64 + lines * 11;
      int cx = this.width / 2;
      int cy = this.height / 2;
      ctx.pose().pushMatrix();
      ctx.pose().translate(cx, cy);
      float sc = (0.85F + 0.15F * k) * pop;
      ctx.pose().scale(sc, sc);
      int x = -cw / 2;
      int y = -ch / 2;
      AstraScreen.round(ctx, x + 2, y + 4, cw, ch, a(0x70000000, k));
      AstraScreen.round(ctx, x, y, cw, ch, a(this.cardBad ? 0xFF3A1A20 : 0xFF2A1810, k));
      ctx.fillGradient(x + 2, y + 2, x + cw - 2, y + 30, a(this.cardBad ? 0xFF6B2632 : 0xFF8A5A22, k), 0x00000000);
      AstraScreen.outline(ctx, x, y, cw, ch, a(this.cardBad ? 0xFFFF6B7A : 0xFFFFD36B, k));
      ctx.drawCenteredString(this.font, this.cardTitle, 0, y + 10, a(0xFFFFF3D6, k));
      int ly = y + 28;
      for (String line : this.cardLines) {
         ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(line, cw - 16), 0, ly, a(this.cardBad ? 0xFFFFC4CC : 0xFFFFD36B, k));
         ly += 11;
      }

      int bw = 70;
      int byy = y + ch - 24;
      boolean hov = mx >= cx - bw / 2 && mx < cx + bw / 2 && my >= cy + byy && my < cy + byy + 16;
      AstraScreen.round(ctx, -bw / 2, byy, bw, 16, a(hov ? 0xFFC8323F : 0xFFA82835, k));
      ctx.drawCenteredString(this.font, this.cardBad ? "OK" : "Nice!", 0, byy + 4, a(0xFFFFF3D6, k));
      ctx.pose().popMatrix();
   }

   private void showCard(int day, String msg) {
      this.cardAt = System.currentTimeMillis();
      this.cardBad = msg.startsWith("✖");
      String body = msg.replaceFirst("^[✔✖]\\s*", "");
      if (this.cardBad) {
         this.cardTitle = "Door " + day + " didn't open";
         this.cardLines = List.of(body);
         this.opening.remove(day);
      } else {
         this.cardTitle = "Door " + day + " is open!";
         String got = body.replaceFirst("^Door \\d+:\\s*", "");
         List<String> lines = new ArrayList<>();
         for (String part : got.split(",\\s*")) {
            if (!part.isBlank()) {
               lines.add("✦ " + part.trim());
            }
         }

         this.cardLines = lines.isEmpty() ? List.of("A little surprise!") : lines;
      }
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }

      double mx = click.x();
      double my = click.y();
      if (com.astra.gui.lab.Lab.on()) {
         return this.clickLab(mx, my) || super.mouseClicked(click, doubled);
      }

      if (this.cardTitle != null) {
         if (System.currentTimeMillis() - this.cardAt > 250L) {
            this.cardTitle = null;
         }

         return true;
      }

      int[] r = this.doneRect();
      if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
         this.onClose();
         return true;
      }

      int w = this.tileW();
      int h = this.tileH();
      for (Advent.Door d : Advent.doors()) {
         int x = this.doorX(d.day());
         int y = this.doorY(d.day());
         if (d.canOpen() && !d.opened() && !this.opening.containsKey(d.day()) && mx >= x && mx < x + w && my >= y && my < y + h) {
            int day = d.day();
            this.opening.put(day, System.currentTimeMillis());
            this.burst(x, y, w, h);
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHEST_OPEN, 1.3F));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
            Advent.open(day).thenAccept(msg -> mc.execute(() -> {
               this.showCard(day, msg);
               if (!this.cardBad) {
                  mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.6F));
               }
            }));
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   // ---------------------------------------------------------------------------------------------------------
   // Glass / Graphite look: a clean window with 24 rounded tiles that flip open.
   // ---------------------------------------------------------------------------------------------------------
   private static final int GOLD = 0xFFFFD36B;
   private static final int GREEN = 0xFF8FE3A8;

   /** Window: x, y, w, h. */
   private float[] labWin() {
      float w = Math.min(this.width - 20.0F, 480.0F);
      float h = Math.min(this.height - 16.0F, 316.0F);
      return new float[]{(this.width - w) / 2.0F, (this.height - h) / 2.0F, w, h};
   }

   /** The panel with the doors: x, y, w, h. */
   private float[] labGrid() {
      float[] wn = this.labWin();
      float head = 44.0F;
      // no Done button in this look (the X closes): the doors use the whole window
      float foot = 10.0F;
      return new float[]{wn[0] + 10.0F, wn[1] + head, wn[2] - 20.0F, wn[3] - head - foot};
   }

   /** One door: x, y, w, h. */
   private float[] labDoor(int day) {
      float[] g = this.labGrid();
      float pad = 7.0F;
      float gap = 6.0F;
      float tw = (g[2] - 2.0F * pad - (COLS - 1) * gap) / COLS;
      float th = (g[3] - 2.0F * pad - 3.0F * gap) / 4.0F;
      int i = day - 1;
      return new float[]{g[0] + pad + i % COLS * (tw + gap), g[1] + pad + i / COLS * (th + gap), tw, th};
   }

   private float[] labClose() {
      float[] wn = this.labWin();
      float s = 20.0F;
      return new float[]{wn[0] + wn[2] - 12.0F - s, wn[1] + 12.0F, s, s};
   }

   private float[] labCardRect() {
      int lines = Math.max(1, this.cardLines.size());
      float cw = Math.min(250.0F, this.width - 40.0F);
      float ch = 104.0F + lines * 19.0F;
      return new float[]{(this.width - cw) / 2.0F, (this.height - ch) / 2.0F, cw, ch};
   }

   private float[] labCardButton() {
      float[] c = this.labCardRect();
      float bw = 96.0F;
      return new float[]{c[0] + (c[2] - bw) / 2.0F, c[1] + c[3] - 30.0F, bw, 20.0F};
   }

   private static void centered(int weight, float size, String s, float cx, float cy, int color) {
      com.astra.gui.lab.Lab.text(weight, size, s, cx - com.astra.gui.lab.Lab.width(weight, size, s) / 2.0F, cy, color);
   }

   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      long now = System.currentTimeMillis();
      float dt = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
      this.lastFrame = now;
      float intro = LabUi.ease((now - this.openedAt) / 450.0F);
      com.astra.TitleSnow.flakes(ctx, this.width, this.height, intro);
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      boolean card = this.cardTitle != null;
      float[] wn = this.labWin();
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(intro);
      float slide = (1.0F - intro) * 10.0F;
      LabUi.window(wn[0], wn[1] + slide, wn[2], wn[3]);
      float wy = wn[1] + slide;
      // header: star well, title, days left, progress and close
      float hy = wy + 22.0F;
      float well = 24.0F;
      float wx = wn[0] + 12.0F;
      float wr = Math.min(d.wellRadius * 0.5F, well / 2.0F);
      com.astra.gui.lab.Lab.rect(wx, hy - well / 2.0F, well, well, wr, com.astra.gui.lab.Lab.fade(GOLD, 0.18F));
      com.astra.gui.lab.Lab.border(wx, hy - well / 2.0F, well, well, wr, 1.0F, com.astra.gui.lab.Lab.fade(GOLD, 0.45F), com.astra.gui.lab.Lab.fade(GOLD, 0.2F));
      float tw = 0.5F + 0.5F * (float)Math.sin(now / 420.0);
      com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.STAR, wx + well / 2.0F, hy, 12.0F, d.iconStroke + 0.2F * tw, GOLD);
      float tx = wx + well + 8.0F;
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 12.0F, "Advent Calendar", tx, hy - 5.0F, d.text);
      LocalDate today = LocalDate.now();
      LocalDate eve = LocalDate.of(today.getMonthValue() == 12 && today.getDayOfMonth() > 26 ? today.getYear() + 1 : today.getYear(), 12, 24);
      long days = ChronoUnit.DAYS.between(today, eve);
      String left = days <= 0 ? "Merry Christmas!" : days == 1 ? "1 day until Christmas Eve" : days + " days until Christmas Eve";
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, left, tx, hy + 7.0F, d.muted);
      int opened = 0;
      for (Advent.Door dd : Advent.doors()) {
         if (dd.opened()) {
            opened++;
         }
      }

      int total = Math.max(1, Advent.doors().size());
      float[] cl = this.labClose();
      cl[1] += slide;
      LabUi.iconButton("advent-close", com.astra.gui.lab.Icon.CLOSE, cl[0], cl[1], cl[2], card ? -1 : mx, card ? -1 : my);
      float bw = Math.min(130.0F, wn[2] * 0.28F);
      float bx = cl[0] - 12.0F - bw;
      if (bx > tx + com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 12.0F, "Advent Calendar") + 12.0F) {
         String prog = opened + " / " + Advent.doors().size() + " opened";
         float pw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, prog);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, prog, bx + bw - pw, hy - 4.0F, d.text);
         com.astra.gui.lab.Lab.rect(bx, hy + 4.0F, bw, 4.0F, 2.0F, d.trackOff);
         float fill = com.astra.gui.lab.Lab.anim("advent:prog", bw * Math.min(1.0F, opened / (float)total), 6.0F);
         if (fill > 1.0F) {
            com.astra.gui.lab.Lab.rect(bx, hy + 4.0F, Math.max(4.0F, fill), 4.0F, 2.0F, GOLD, com.astra.gui.lab.Lab.mix(GOLD, 0xFFFF9F5A, 0.5F));
         }
      }

      float[] g = this.labGrid();
      LabUi.panel(g[0], g[1] + slide, g[2], g[3]);
      com.astra.gui.lab.Lab.alpha(1.0F);
      int todayDay = Advent.today();
      for (Advent.Door door : Advent.doors()) {
         float[] r = this.labDoor(door.day());
         float in = LabUi.ease(((now - this.openedAt) - door.day() * 18L) / 360.0F);
         if (in <= 0.01F) {
            continue;
         }

         boolean hover = !card && LabUi.over(mx, my, r[0], r[1], r[2], r[3]);
         float hv = LabUi.hover("advent-door" + door.day(), hover && (door.canOpen() || door.opened()));
         com.astra.gui.lab.Lab.alpha(in * intro);
         this.labTile(door, r[0], r[1] + (1.0F - in) * 8.0F + slide - hv * 1.5F, r[2], r[3], hv, now, door.day() == todayDay);
      }

      com.astra.gui.lab.Lab.alpha(1.0F);
      this.labSparks(dt);
      if (!Advent.loaded() || Advent.doors().isEmpty()) {
         String s = !Advent.loaded() ? (Advent.error().isEmpty() ? "Loading the calendar..." : Advent.error()) : "The calendar is closed right now";
         centered(com.astra.gui.lab.Lab.MEDIUM, 8.5F, s, g[0] + g[2] / 2.0F, g[1] + g[3] / 2.0F, d.muted);
      }

      if (card) {
         this.labCard(mx, my, now);
      }

      com.astra.gui.lab.Lab.end();
   }

   /** One door tile: closed (today / missed / locked) or open, with a card flip while it opens. */
   private void labTile(Advent.Door door, float x, float y, float w, float h, float hv, long now, boolean isToday) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      int day = door.day();
      Long clicked = this.opening.get(day);
      float p = clicked == null ? (door.opened() ? 1.0F : 0.0F) : Math.min(1.0F, (now - clicked) / 700.0F);
      boolean showOpen = p >= 0.5F;
      // the flip: the tile narrows to a line, turns and widens again showing the inside
      float scale = clicked == null ? 1.0F : Math.abs((float)Math.cos(p * Math.PI));
      if (clicked != null && showOpen) {
         scale = LabUi.back((p - 0.5F) * 2.0F);
      }

      float cx = x + w / 2.0F;
      float sw = Math.max(1.0F, w * Math.max(0.0F, scale));
      float sx = cx - sw / 2.0F;
      float r = Math.min(d.cardRadius * 0.5F, Math.min(sw, h) / 2.0F);
      float content = Math.max(0.0F, Math.min(1.0F, (scale - 0.55F) / 0.45F));
      if (clicked != null && p < 1.0F) {
         // a ring of light that grows out of the door
         float k = LabUi.ease(p);
         float grow = k * 9.0F;
         int ring = com.astra.gui.lab.Lab.fade(GOLD, (1.0F - k) * 0.9F);
         com.astra.gui.lab.Lab.border(x - grow, y - grow, w + 2.0F * grow, h + 2.0F * grow, r + grow, 1.5F, ring, ring);
      }

      if (showOpen) {
         int top = com.astra.gui.lab.Lab.mix(d.card, GOLD, 0.10F);
         int bottom = com.astra.gui.lab.Lab.mix(d.cardLow, GOLD, 0.05F);
         com.astra.gui.lab.Lab.shadow(sx, y + (d.seeThrough ? 0.0F : 1.5F), sw, h, r, 6.0F, d.softShadow, d.seeThrough);
         com.astra.gui.lab.Lab.rect(sx, y, sw, h, r, com.astra.gui.lab.Lab.mix(top, d.cardHover, hv * 0.6F), bottom);
         com.astra.gui.lab.Lab.border(sx, y, sw, h, r, 1.0F, com.astra.gui.lab.Lab.fade(GOLD, 0.35F + 0.2F * hv), com.astra.gui.lab.Lab.fade(GOLD, 0.12F));
         if (content <= 0.0F) {
            return;
         }

         int txt = com.astra.gui.lab.Lab.fade(d.text, content);
         int mut = com.astra.gui.lab.Lab.fade(d.muted, content);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, String.valueOf(day), x + 6.0F, y + 8.0F, com.astra.gui.lab.Lab.fade(GOLD, content));
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.CHECK, x + w - 9.0F, y + 8.0F, 7.5F, d.iconStroke + 0.4F, com.astra.gui.lab.Lab.fade(GREEN, content));
         float ty = y + 19.0F;
         float room = w - 10.0F;
         List<String> rewards = door.rewards();
         if (rewards.isEmpty()) {
            centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, clicked != null && !door.opened() ? "Opening..." : "Opened", cx, y + h / 2.0F + 4.0F, mut);
         }

         int room2 = Math.max(1, (int)((y + h - 7.0F - ty) / 9.0F) + 1);
         int show = rewards.size() <= room2 ? rewards.size() : room2 - 1;
         for (int i = 0; i < show; i++) {
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.6F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 6.6F, rewards.get(i), room), x + 6.0F, ty, txt);
            ty += 9.0F;
         }

         if (show < rewards.size()) {
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.6F, "+" + (rewards.size() - show) + " more", x + 6.0F, ty, mut);
         }

         return;
      }

      boolean canOpen = door.canOpen() && !door.opened();
      boolean eve = day == 24;
      float pulse = 0.5F + 0.5F * (float)Math.sin(now / 320.0);
      int top = com.astra.gui.lab.Lab.mix(d.card, d.cardHover, hv);
      int bottom = com.astra.gui.lab.Lab.mix(d.cardLow, d.cardHover, hv);
      int edge = com.astra.gui.lab.Lab.mix(d.cardLine, d.muted, hv * 0.35F);
      int edgeLow = com.astra.gui.lab.Lab.mix(d.cardLineLow, d.muted, hv * 0.35F);
      if (isToday && canOpen) {
         com.astra.gui.lab.Lab.shadow(sx, y, sw, h, r, 10.0F, com.astra.gui.lab.Lab.fade(GOLD, 0.22F + 0.2F * pulse), false);
         top = com.astra.gui.lab.Lab.mix(top, GOLD, 0.16F);
         edge = com.astra.gui.lab.Lab.mix(GOLD, 0xFFFFFFFF, 0.2F * pulse);
         edgeLow = com.astra.gui.lab.Lab.fade(GOLD, 0.55F);
      } else if (canOpen) {
         edge = com.astra.gui.lab.Lab.mix(edge, d.accent, 0.45F);
      } else if (eve) {
         top = com.astra.gui.lab.Lab.mix(top, GOLD, 0.08F);
      }

      if (!(isToday && canOpen)) {
         com.astra.gui.lab.Lab.shadow(sx, y + (d.seeThrough ? 0.0F : 1.5F), sw, h, r, 6.0F, d.softShadow, d.seeThrough);
      }

      com.astra.gui.lab.Lab.rect(sx, y, sw, h, r, top, bottom);
      com.astra.gui.lab.Lab.border(sx, y, sw, h, r, isToday && canOpen ? 1.5F : 1.0F, edge, edgeLow);
      if (content <= 0.0F) {
         return;
      }

      boolean locked = !door.canOpen();
      float a = content * (locked ? 0.5F : 1.0F);
      float size = Math.max(10.0F, Math.min(17.0F, h * 0.36F));
      int numColor = isToday && canOpen ? GOLD : d.text;
      float numY = y + h / 2.0F - (h > 40.0F ? 3.0F : 1.0F);
      centered(com.astra.gui.lab.Lab.BOLD, size, String.valueOf(day), cx, numY, com.astra.gui.lab.Lab.fade(numColor, a));
      if (locked) {
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.LOCK, x + w - 9.0F, y + 9.0F, 7.0F, d.iconStroke, com.astra.gui.lab.Lab.fade(d.muted, content * 0.8F));
      } else if (eve) {
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.STAR, x + w - 9.0F, y + 9.0F, 7.5F, d.iconStroke, com.astra.gui.lab.Lab.fade(GOLD, content));
      } else {
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.SPARKLE, x + w - 9.0F, y + 9.0F, 7.0F, d.iconStroke, com.astra.gui.lab.Lab.fade(canOpen ? GOLD : d.muted, content * (canOpen ? 0.9F : 0.5F)));
      }

      if (canOpen && h > 34.0F) {
         String label = isToday ? "Today" : "Open";
         float lw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 5.8F, label) + 10.0F;
         float ly = y + h - 13.0F;
         int fill = isToday ? com.astra.gui.lab.Lab.fade(GOLD, 0.22F * content) : com.astra.gui.lab.Lab.fade(d.accent, 0.16F * content);
         com.astra.gui.lab.Lab.rect(cx - lw / 2.0F, ly, lw, 9.0F, 4.5F, fill);
         centered(com.astra.gui.lab.Lab.SEMIBOLD, 5.8F, label, cx, ly + 4.5F, com.astra.gui.lab.Lab.fade(isToday ? GOLD : d.accent, content));
      }
   }

   private void labSparks(float dt) {
      for (int i = this.sparks.size() - 1; i >= 0; i--) {
         float[] s = this.sparks.get(i);
         s[0] += s[2] * dt;
         s[1] += s[3] * dt;
         s[3] += 160.0F * dt;
         s[2] *= 1.0F - dt * 1.5F;
         s[4] -= dt * 0.9F;
         if (s[4] <= 0.0F) {
            this.sparks.remove(i);
            continue;
         }

         float sz = 1.2F + s[6] * 0.8F;
         com.astra.gui.lab.Lab.rect(s[0] - sz / 2.0F, s[1] - sz / 2.0F, sz, sz, sz / 2.0F, a(SPARK[(int)s[5]], s[4]));
      }
   }

   /** The reward popup in the Glass / Graphite look. */
   private void labCard(int mx, int my, long now) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((now - this.cardAt) / 320.0F);
      LabUi.backdrop(this.width, this.height, k);
      float[] c = this.labCardRect();
      float rise = (1.0F - LabUi.back(Math.min(1.0F, (now - this.cardAt) / 380.0F))) * 14.0F;
      com.astra.gui.lab.Lab.alpha(k);
      float x = c[0];
      float y = c[1] + rise;
      float w = c[2];
      float h = c[3];
      int tone = this.cardBad ? 0xFFFF6B7A : GOLD;
      if (d.seeThrough) {
         // Glass: a darker body so the doors behind do not show through the reward
         float br = Math.min(d.windowRadius * 0.5F, Math.min(w, h) / 2.0F);
         com.astra.gui.lab.Lab.rect(x, y, w, h, br, 0xD80A1020, 0xE8070B16);
      }

      LabUi.window(x, y, w, h);
      // a soft glow at the top of the card
      float rr = Math.min(d.windowRadius * 0.5F, w / 2.0F);
      com.astra.gui.lab.Lab.rect(x + 1.0F, y + 1.0F, w - 2.0F, 40.0F, rr, com.astra.gui.lab.Lab.fade(tone, 0.16F), com.astra.gui.lab.Lab.fade(tone, 0.0F));
      float cx = x + w / 2.0F;
      float well = 28.0F;
      float wr = Math.min(d.wellRadius * 0.5F, well / 2.0F);
      float spin = 1.0F + 0.08F * (float)Math.sin(now / 260.0);
      com.astra.gui.lab.Lab.rect(cx - well / 2.0F, y + 12.0F, well, well, wr, com.astra.gui.lab.Lab.fade(tone, 0.2F));
      com.astra.gui.lab.Lab.border(cx - well / 2.0F, y + 12.0F, well, well, wr, 1.0F, com.astra.gui.lab.Lab.fade(tone, 0.55F), com.astra.gui.lab.Lab.fade(tone, 0.25F));
      com.astra.gui.lab.Lab.icon(this.cardBad ? com.astra.gui.lab.Icon.CLOSE : com.astra.gui.lab.Icon.SPARKLE, cx, y + 12.0F + well / 2.0F, 14.0F * (this.cardBad ? 1.0F : spin), d.iconStroke + 0.2F, tone);
      centered(com.astra.gui.lab.Lab.BOLD, 11.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.BOLD, 11.0F, this.cardTitle, w - 20.0F), cx, y + 53.0F, d.text);
      centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, this.cardBad ? "Please try again in a moment" : "You got", cx, y + 65.0F, d.muted);
      float ly = y + 74.0F;
      for (int i = 0; i < this.cardLines.size(); i++) {
         String line = this.cardLines.get(i).replaceFirst("^✦\\s*", "");
         float li = LabUi.ease((now - this.cardAt - 120L - i * 90L) / 300.0F);
         com.astra.gui.lab.Lab.alpha(k * li);
         float rx = x + 14.0F + (1.0F - li) * 8.0F;
         float rw = w - 28.0F;
         LabUi.card(rx, ly, rw, 15.0F, 0.0F);
         if (!this.cardBad) {
            com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.STAR, rx + 9.0F, ly + 7.5F, 7.0F, d.iconStroke, GOLD);
         }

         float txx = rx + (this.cardBad ? 7.0F : 17.0F);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.2F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.2F, line, rx + rw - 6.0F - txx), txx, ly + 7.5F, this.cardBad ? 0xFFFFC4CC : d.text);
         ly += 19.0F;
      }

      com.astra.gui.lab.Lab.alpha(k);
      float[] b = this.labCardButton();
      LabUi.button("advent-nice", this.cardBad ? "OK" : "Nice!", null, b[0], b[1] + rise, b[2], b[3], mx, my, true);
      com.astra.gui.lab.Lab.alpha(1.0F);
   }

   private boolean clickLab(double mx, double my) {
      if (this.cardTitle != null) {
         if (System.currentTimeMillis() - this.cardAt > 250L) {
            LabUi.press("advent-nice");
            this.cardTitle = null;
         }

         return true;
      }

      float[] cl = this.labClose();
      if (LabUi.over(mx, my, cl[0], cl[1], cl[2], cl[3])) {
         this.onClose();
         return true;
      }

      for (Advent.Door d : Advent.doors()) {
         float[] r = this.labDoor(d.day());
         if (d.canOpen() && !d.opened() && !this.opening.containsKey(d.day()) && LabUi.over(mx, my, r[0], r[1], r[2], r[3])) {
            int day = d.day();
            this.opening.put(day, System.currentTimeMillis());
            this.burst(Math.round(r[0]), Math.round(r[1]), Math.round(r[2]), Math.round(r[3]));
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHEST_OPEN, 1.3F));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
            Advent.open(day).thenAccept(msg -> mc.execute(() -> {
               this.showCard(day, msg);
               if (!this.cardBad) {
                  mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.6F));
               }
            }));
            return true;
         }
      }

      return false;
   }

   /** Game test: shows the reward card for a door without asking the website. */
   public void showCardForTest(int day, String msg) {
      this.opening.put(day, System.currentTimeMillis() - 2000L);
      this.showCard(day, msg);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
