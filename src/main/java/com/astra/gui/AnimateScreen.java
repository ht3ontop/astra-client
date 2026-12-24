package com.astra.gui;

import com.astra.Animations;
import com.astra.ItemTextures;
import com.astra.WornArmour;
import com.astra.compat.AstraBaseScreen;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public class AnimateScreen extends AstraBaseScreen {
   private static final int[] PALETTE = new int[]{
      -1,
      -3750202,
      -7631989,
      -11908534,
      -15066598,
      -16777216,
      -50373,
      -30177,
      -9925,
      -8519877,
      -13710272,
      -16717313,
      -12867585,
      -13677569,
      -7717889,
      -2540545,
      -37931,
      -7644629,
      -38037,
      -10682532,
      -10682369,
      -164,
      -5239888,
      -23296
   };
   private final AstraScreen parent;
   private final ItemTextures.Entry item;
   private final boolean existed;
   private final int[] base;
   private final int bw;
   private final int bh;
   private Animations.Effect effect = Animations.Effect.SHIMMER;
   private int color = -1;
   private int speed = 1;
   private boolean recolour;
   private float hue;
   private float sat;
   private float val = 1.0F;
   private int[][] frames;
   private final List<AnimateScreen.Btn> buttons = new ArrayList<>();
   private int panelX;
   private int svX;
   private int svY;
   private int svW;
   private int svH;
   private int hueY;
   private int palY;
   private int prevX;
   private int prevY;
   private int cell;
   private int drag;

   public AnimateScreen(AstraScreen parent, ItemTextures.Entry item) {
      super(Component.literal("Animate"));
      this.parent = parent;
      this.item = item;
      int[] size = new int[2];
      int[] px = Animations.previewBase(item, size);
      if (px == null) {
         px = new int[256];
         size[0] = size[1] = 16;
      }

      this.base = px;
      this.bw = size[0];
      this.bh = size[1];
      Animations.Anim a = Animations.get(item.id());
      this.existed = a != null;
      if (a != null) {
         this.effect = a.effect();
         this.color = a.color() | 0xFF000000;
         this.recolour = a.recolour();
         this.speed = a.speed();
      }

      float[] hsv = Color.RGBtoHSB(this.color >> 16 & 0xFF, this.color >> 8 & 0xFF, this.color & 0xFF, null);
      this.hue = hsv[0];
      this.sat = hsv[1];
      this.val = hsv[2];
      this.rebuild();
   }

   private Animations.Anim anim() {
      return new Animations.Anim(this.effect, this.color & 16777215, this.recolour, this.speed);
   }

   private void rebuild() {
      this.frames = Animations.frames(this.base, this.bw, this.bh, this.anim());
   }

   @Override
   protected void init() {
      this.buttons.clear();
      int top = 34;
      int bottom = this.height - 10;
      int pw = 194;
      this.panelX = this.width - 206;
      int areaW = this.panelX - 24;
      int areaH = bottom - top - 30;
      this.cell = Math.max(1, Math.min(areaW / this.bw, areaH / this.bh));
      this.prevX = 12 + (areaW - this.cell * this.bw) / 2;
      this.prevY = top + (areaH - this.cell * this.bh) / 2;
      int y = top + 10;
      Animations.Effect[] effects = Animations.Effect.values();
      int ew = (pw - 6) / 3;

      for (int i = 0; i < effects.length; i++) {
         Animations.Effect e = effects[i];
         this.buttons.add(new AnimateScreen.Btn(this.panelX + i % 3 * (ew + 3), y + i / 3 * 18, ew, 15, e.label, () -> {
            this.effect = e;
            this.rebuild();
         }, this.effect == e));
      }

      y += 18 * ((effects.length + 2) / 3) + 12;
      this.svX = this.panelX;
      this.svW = pw;
      this.svY = y + 12;
      this.svH = Math.max(12, Math.min(32, bottom - 150 - this.svY));
      this.hueY = this.svY + this.svH + 4;
      this.palY = this.hueY + 10;
      y = this.palY + 30 + 4;
      this.buttons.add(new AnimateScreen.Btn(this.panelX, y, pw, 15, "Recolour the item too: " + (this.recolour ? "On" : "Off"), () -> {
         this.recolour = !this.recolour;
         this.rebuild();
      }, this.recolour));
      y += 19;
      String[] speeds = new String[]{"Slow", "Normal", "Fast"};
      int sw3 = (pw - 6) / 3;

      for (int i = 0; i < 3; i++) {
         int s = i;
         this.buttons.add(new AnimateScreen.Btn(this.panelX + i * (sw3 + 3), y, sw3, 15, speeds[i], () -> this.speed = s, this.speed == i));
      }

      int sw = (pw - 6) / 3;
      this.buttons.add(new AnimateScreen.Btn(this.panelX, bottom - 20, sw, 18, "✔ Save", this::save, true));
      this.buttons.add(new AnimateScreen.Btn(this.panelX + sw + 3, bottom - 20, sw, 18, "Cancel", this::onClose, false));
      this.buttons.add(new AnimateScreen.Btn(this.panelX + 2 * (sw + 3), bottom - 20, sw, 18, "↺ Reset", this::reset, false));
   }

   private void save() {
      Animations.set(this.item.id(), this.anim());
      this.parent.onAnimated(this.item, true);
      this.minecraft.setScreen(this.parent);
   }

   private void reset() {
      this.effect = Animations.Effect.SHIMMER;
      this.recolour = false;
      this.speed = 1;
      this.setColor(16777215);
      if (this.existed) {
         Animations.set(this.item.id(), null);
         this.parent.onAnimated(this.item, false);
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   private void setColor(int c) {
      this.color = c | 0xFF000000;
      float[] hsv = Color.RGBtoHSB(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, null);
      this.hue = hsv[0];
      this.sat = hsv[1];
      this.val = hsv[2];
      this.rebuild();
   }

   private void pickColor(double mx, double my) {
      if (this.drag == 1) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - this.svY) / (this.svH - 1)));
      } else {
         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
      }

      this.color = 0xFF000000 | Mth.hsvToRgb(this.hue, this.sat, this.val);
      this.rebuild();
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (click.button() == 0) {
         for (AnimateScreen.Btn b : this.buttons) {
            if (b.contains(mx, my)) {
               b.action().run();
               if (this.minecraft.screen == this) {
                  this.rebuildWidgets();
               }

               return true;
            }
         }

         if (mx >= this.svX && mx < this.svX + this.svW && my >= this.svY && my < this.svY + this.svH) {
            this.drag = 1;
            this.pickColor(mx, my);
            return true;
         }

         if (mx >= this.svX && mx < this.svX + this.svW && my >= this.hueY - 2 && my < this.hueY + 8) {
            this.drag = 2;
            this.pickColor(mx, my);
            return true;
         }

         for (int i = 0; i < PALETTE.length; i++) {
            int sx = this.svX + i % 12 * 16;
            int sy = this.palY + i / 12 * 15;
            if (mx >= sx && mx < sx + 14 && my >= sy && my < sy + 13) {
               this.setColor(PALETTE[i]);
               return true;
            }
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.drag != 0) {
         this.pickColor(click.x(), click.y());
         return true;
      } else {
         return super.onDrag(click, dx, dy);
      }
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      this.drag = 0;
      return super.onRelease(click);
   }

   @Override
   public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      super.render(ctx, mouseX, mouseY, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mouseX, mouseY);
         return;
      }

      double time = Util.getMillis() / 1000.0;
      AstraScreen.round(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.panel());
      AstraScreen.outline(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.edge());
      Component title = Component.literal("✦ Animate ")
         .setStyle(Style.EMPTY.withBold(true).withColor(AstraScreen.accent(time * 0.15) & 16777215))
         .append(
            Component.literal("— " + new ItemStack(this.item.item()).getHoverName().getString())
               .setStyle(Style.EMPTY.withBold(false).withColor(13222364))
         );
      ctx.drawString(this.font, title, 14, 14, -1, true);
      int f = (int)(time * 20.0 / Animations.frameTime(this.speed)) % 16;
      int[] px = this.frames[f];

      for (int y = 0; y < this.bh; y++) {
         for (int x = 0; x < this.bw; x++) {
            int x0 = this.prevX + x * this.cell;
            int y0 = this.prevY + y * this.cell;
            ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, (x + y & 1) == 0 ? -14015178 : -14541268);
            int c = px[y * this.bw + x];
            if (c >>> 24 != 0) {
               ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, c);
            }
         }
      }

      AstraScreen.outline(ctx, this.prevX - 1, this.prevY - 1, this.bw * this.cell + 2, this.bh * this.cell + 2, AstraScreen.accent(time * 0.1));
      String hint = WornArmour.wornTarget(this.item.id()) != null
         ? "On your picked armour (Gear tab) — also plays when you wear it"
         : "Goes on top of how this item looks now — vanilla, your drawing or a pack";
      ctx.drawString(this.font, this.font.plainSubstrByWidth(hint, this.panelX - 24), 12, this.height - 24, -7502429, false);
      ctx.drawString(this.font, "Effect", this.panelX, 34, com.astra.MenuTheme.subtext(), false);
      int infoY = 44 + 18 * ((Animations.Effect.values().length + 2) / 3) + 1;
      ctx.drawString(
         this.font,
         this.font.plainSubstrByWidth(this.effect.info + (this.effect == Animations.Effect.RAINBOW ? " (colour not used)" : ""), this.svW),
         this.panelX,
         infoY,
         -7502429,
         false
      );

      for (AnimateScreen.Btn b : this.buttons) {
         boolean hov = b.contains(mouseX, mouseY);
         boolean save = b.label().startsWith("✔");
         if (save) {
            ctx.fillGradient(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), AstraScreen.accent(time * 0.15), AstraScreen.accent(time * 0.15 + 0.33));
         } else {
            AstraScreen.round(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() ? -12964779 : (hov ? -14542033 : -15264993));
         }

         AstraScreen.outline(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() && !save ? AstraScreen.accent(time * 0.2) : (hov ? -1 : -13884103));
         ctx.drawCenteredString(this.font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2, -1);
      }

      ctx.fill(this.svX, this.svY - 12, this.svX + 10, this.svY - 2, this.color);
      AstraScreen.outline(ctx, this.svX, this.svY - 12, 10, 10, -1);
      ctx.drawString(this.font, String.format("Colour  #%06X", this.color & 16777215), this.svX + 14, this.svY - 11, com.astra.MenuTheme.subtext(), false);

      for (int i = 0; i < this.svW; i++) {
         ctx.fillGradient(
            this.svX + i,
            this.svY,
            this.svX + i + 1,
            this.svY + this.svH,
            0xFF000000 | Mth.hsvToRgb(this.hue, (float)i / (this.svW - 1), 1.0F),
            -16777216
         );
         ctx.fill(this.svX + i, this.hueY, this.svX + i + 1, this.hueY + 6, 0xFF000000 | Mth.hsvToRgb((float)i / (this.svW - 1), 1.0F, 1.0F));
      }

      int kx = this.svX + Math.round(this.sat * (this.svW - 1));
      int ky = this.svY + Math.round((1.0F - this.val) * (this.svH - 1));
      AstraScreen.outline(ctx, kx - 2, ky - 2, 5, 5, -1);
      int hx = this.svX + Math.round(this.hue * (this.svW - 1));
      AstraScreen.round(ctx, hx - 2, this.hueY - 2, 5, 10, -1);

      for (int i = 0; i < PALETTE.length; i++) {
         int sx = this.svX + i % 12 * 16;
         int sy = this.palY + i / 12 * 15;
         AstraScreen.round(ctx, sx, sy, 14, 13, PALETTE[i]);
         AstraScreen.outline(ctx, sx, sy, 14, 13, PALETTE[i] == this.color ? -1 : com.astra.MenuTheme.cardHover());
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: one window, pill buttons, round swatches and knobs; the animated pixels are unchanged. */
   private void renderLab(GuiGraphics ctx, int mouseX, int mouseY) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
      double time = Util.getMillis() / 1000.0;
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      LabUi.window(6.0F, 6.0F, this.width - 12.0F, this.height - 12.0F);
      LabUi.well(com.astra.gui.lab.Icon.SPARKLE, 12.0F, 11.0F, 20.0F, false);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 10.0F, "Animate", 38.0F, 17.0F, d.text);
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 10.0F, "Animate");
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, new ItemStack(this.item.item()).getHoverName().getString(), 44.0F + tw, 17.5F, d.muted);
      float pw = this.bw * this.cell;
      float ph = this.bh * this.cell;
      com.astra.gui.lab.Lab.rect(this.prevX - 6.0F, this.prevY - 6.0F, pw + 12.0F, ph + 12.0F, 10.0F, d.panel, d.panelLow);
      com.astra.gui.lab.Lab.border(this.prevX - 6.0F, this.prevY - 6.0F, pw + 12.0F, ph + 12.0F, 10.0F, 1.0F, d.panelLine, d.panelLineLow);
      String hint = WornArmour.wornTarget(this.item.id()) != null
         ? "On your picked armour (Gear tab) - also plays when you wear it"
         : "Goes on top of how this item looks now - vanilla, your drawing or a pack";
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, hint, this.panelX - 24.0F), 12.0F, this.height - 20.0F, d.muted);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 6.5F, "EFFECT", this.panelX, 38.0F, d.muted);
      int infoY = 44 + 18 * ((Animations.Effect.values().length + 2) / 3) + 1;
      String info = this.effect.info + (this.effect == Animations.Effect.RAINBOW ? " (colour not used)" : "");
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, info, this.svW), this.panelX, infoY + 4.0F, d.muted);
      for (AnimateScreen.Btn b : this.buttons) {
         boolean save = b.label().startsWith("\u2714");
         String label = b.label().replaceFirst("^[^A-Za-z0-9]+", "").trim();
         if (b.selected() && !save) {
            float r = Math.min(d.rowRadius, b.h() / 2.0F);
            com.astra.gui.lab.Lab.rect(b.x(), b.y(), b.w(), b.h(), r, d.selected, d.selectedLow);
            com.astra.gui.lab.Lab.border(b.x(), b.y(), b.w(), b.h(), r, 1.2F, d.accent, com.astra.gui.lab.Lab.fade(d.accent, 0.5F));
            LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, label, b.w() - 4.0F), b.x() + b.w() / 2.0F, b.y() + b.h() / 2.0F, d.selectedText);
         } else {
            LabUi.button("animate:" + b.label(), label, save ? com.astra.gui.lab.Icon.CHECK : null, b.x(), b.y(), b.w(), b.h(), mouseX, mouseY, save);
         }
      }

      com.astra.gui.lab.Lab.rect(this.svX, this.svY - 12.0F, 10.0F, 10.0F, 5.0F, this.color | 0xFF000000);
      com.astra.gui.lab.Lab.border(this.svX, this.svY - 12.0F, 10.0F, 10.0F, 5.0F, 1.0F, d.text, d.text);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, String.format("Colour  #%06X", this.color & 16777215), this.svX + 14.0F, this.svY - 7.0F, d.muted);
      for (int i = 0; i < PALETTE.length; i++) {
         float sx = this.svX + i % 12 * 16 + 7.0F;
         float sy = this.palY + i / 12 * 15 + 6.5F;
         if (PALETTE[i] == this.color) {
            com.astra.gui.lab.Lab.border(sx - 7.5F, sy - 7.5F, 15.0F, 15.0F, 7.5F, 1.5F, d.text, d.text);
         }

         com.astra.gui.lab.Lab.rect(sx - 5.5F, sy - 5.5F, 11.0F, 11.0F, 5.5F, PALETTE[i]);
      }

      com.astra.gui.lab.Lab.end();
      int f = (int)(time * 20.0 / Animations.frameTime(this.speed)) % 16;
      int[] px = this.frames[f];
      for (int y = 0; y < this.bh; y++) {
         for (int x = 0; x < this.bw; x++) {
            int x0 = this.prevX + x * this.cell;
            int y0 = this.prevY + y * this.cell;
            ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, (x + y & 1) == 0 ? -14015178 : -14541268);
            int c = px[y * this.bw + x];
            if (c >>> 24 != 0) {
               ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, c);
            }
         }
      }

      for (int i = 0; i < this.svW; i++) {
         ctx.fillGradient(this.svX + i, this.svY, this.svX + i + 1, this.svY + this.svH, 0xFF000000 | Mth.hsvToRgb(this.hue, (float)i / (this.svW - 1), 1.0F), -16777216);
         ctx.fill(this.svX + i, this.hueY, this.svX + i + 1, this.hueY + 6, 0xFF000000 | Mth.hsvToRgb((float)i / (this.svW - 1), 1.0F, 1.0F));
      }

      com.astra.gui.lab.Lab.begin(ctx);
      int kx = this.svX + Math.round(this.sat * (this.svW - 1));
      int ky = this.svY + Math.round((1.0F - this.val) * (this.svH - 1));
      com.astra.gui.lab.Lab.border(kx - 3.5F, ky - 3.5F, 7.0F, 7.0F, 3.5F, 1.5F, 0xFFFFFFFF, 0xFFFFFFFF);
      int hx = this.svX + Math.round(this.hue * (this.svW - 1));
      com.astra.gui.lab.Lab.rect(hx - 4.0F, this.hueY - 1.0F, 8.0F, 8.0F, 4.0F, 0xFFFFFFFF);
      com.astra.gui.lab.Lab.rect(hx - 2.5F, this.hueY + 0.5F, 5.0F, 5.0F, 2.5F, 0xFF000000 | Mth.hsvToRgb(this.hue, 1.0F, 1.0F));
      com.astra.gui.lab.Lab.end();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean selected) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }
}
