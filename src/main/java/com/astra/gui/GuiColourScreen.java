package com.astra.gui;

import com.astra.DrawnParts;
import com.astra.GuiThemes;
import com.astra.AstraClient;
import com.astra.Variant;
import com.astra.compat.AstraBaseScreen;
import com.mojang.blaze3d.platform.NativeImage;
import com.astra.compat.Gui;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

public class GuiColourScreen extends AstraBaseScreen {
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
      com.astra.MenuTheme.accent(),
      -10682432,
      -41846,
      -3221,
      -5239888,
      -23296
   };
   private static final Identifier PREVIEW_ID = Identifier.fromNamespaceAndPath("astra", "gui_colour_preview");
   private final AstraScreen parent;
   private final int[] colours = new int[]{(com.astra.MenuTheme.accent() & 0xFFFFFF), 3909631};
   private int editing;
   private boolean gradient;
   private char dir = 'v';
   private float hue;
   private float sat;
   private float val;
   private int[] base;
   private int bw;
   private int bh;
   private DynamicTexture preview;
   private boolean dirty = true;
   private final List<GuiColourScreen.Btn> buttons = new ArrayList<>();
   private int panelX;
   private int svX;
   private int svY;
   private int svW;
   private int svH;
   private int hueY;
   private int palY;
   private int drag;

   public GuiColourScreen(AstraScreen parent, String current) {
      super(Component.literal("GUI colours"));
      this.parent = parent;
      if (current != null && current.startsWith("guigrad:")) {
         Variant.GuiGradientVariant g = Variant.GuiGradientVariant.of(current);
         if (g != null) {
            this.colours[0] = g.a;
            this.colours[1] = g.b;
            this.dir = g.dir;
            this.gradient = true;
         }
      } else if (current != null && current.startsWith("recolour:")) {
         Variant.RecolourVariant r = Variant.RecolourVariant.of(current);
         if (r != null) {
            this.colours[0] = r.color & 16777215;
         }
      }

      try (NativeImage inv = DrawnParts.vanillaPart(guiPart())) {
         if (inv != null) {
            this.bw = inv.getWidth();
            this.bh = inv.getHeight();
            this.base = new int[this.bw * this.bh];

            for (int y = 0; y < this.bh; y++) {
               for (int x = 0; x < this.bw; x++) {
                  this.base[y * this.bw + x] = Gui.px(inv, x, y);
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load the inventory for the GUI colour preview", e);
      }

      this.pickColour(0);
   }

   private static DrawnParts.Part guiPart() {
      return new DrawnParts.Part(null, "Inventory", "gui/container/inventory.png", new int[]{0, 0, 176, 166});
   }

   private void pickColour(int i) {
      this.editing = i;
      int c = this.colours[i];
      float[] hsv = Color.RGBtoHSB(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, null);
      this.hue = hsv[0];
      this.sat = hsv[1];
      this.val = hsv[2];
   }

   private void setColour(int rgb) {
      this.colours[this.editing] = rgb & 16777215;
      this.pickColour(this.editing);
      this.dirty = true;
   }

   @Override
   protected void init() {
      this.buttons.clear();
      int top = 34;
      int bottom = this.height - 10;
      int pw = 194;
      this.panelX = this.width - 206;
      int y = top;
      int hw = (pw - 3) / 2;
      this.buttons.add(new GuiColourScreen.Btn(this.panelX, y, pw, 16, "Gradient: " + (this.gradient ? "On" : "Off"), () -> {
         this.gradient = !this.gradient;
         if (!this.gradient) {
            this.pickColour(0);
         }

         this.dirty = true;
      }, this.gradient));
      y += 20;
      if (this.gradient) {
         this.buttons.add(new GuiColourScreen.Btn(this.panelX, y, hw, 16, "Colour 1", () -> this.pickColour(0), this.editing == 0));
         this.buttons.add(new GuiColourScreen.Btn(this.panelX + hw + 3, y, hw, 16, "Colour 2", () -> this.pickColour(1), this.editing == 1));
         y += 20;
         int tw = (pw - 6) / 3;
         String[][] dirs = new String[][]{{"v", "Top-Bottom"}, {"h", "Left-Right"}, {"d", "Diagonal"}};

         for (int i = 0; i < 3; i++) {
            char d = dirs[i][0].charAt(0);
            this.buttons.add(new GuiColourScreen.Btn(this.panelX + i * (tw + 3), y, tw, 16, dirs[i][1], () -> {
               this.dir = d;
               this.dirty = true;
            }, this.dir == d));
         }

         y += 20;
      }

      this.svX = this.panelX;
      this.svW = pw;
      this.svY = y + 14;
      this.svH = Math.max(14, Math.min(44, bottom - 70 - this.svY));
      this.hueY = this.svY + this.svH + 4;
      this.palY = this.hueY + 10;
      int sw = (pw - 3) / 2;
      this.buttons.add(new GuiColourScreen.Btn(this.panelX, bottom - 20, sw, 18, "✔ Save", this::save, true));
      this.buttons.add(new GuiColourScreen.Btn(this.panelX + sw + 3, bottom - 20, sw, 18, "Cancel", this::onClose, false));
   }

   private void save() {
      String id = this.gradient
         ? (new Variant.GuiGradientVariant(this.colours[0], this.colours[1], this.dir)).id
         : (new Variant.RecolourVariant(this.colours[0])).id;
      this.parent.onGuiColour(id);
      this.onClose();
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void removed() {
      if (this.preview != null) {
         this.minecraft.getTextureManager().release(PREVIEW_ID);
         this.preview = null;
      }

      super.removed();
   }

   private void pick(double mx, double my) {
      if (this.drag == 1) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - this.svY) / (this.svH - 1)));
      } else {
         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
      }

      this.colours[this.editing] = Mth.hsvToRgb(this.hue, this.sat, this.val) & 16777215;
      this.dirty = true;
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (click.button() == 0) {
         for (GuiColourScreen.Btn b : this.buttons) {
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
            this.pick(mx, my);
            return true;
         }

         if (mx >= this.svX && mx < this.svX + this.svW && my >= this.hueY - 2 && my < this.hueY + 8) {
            this.drag = 2;
            this.pick(mx, my);
            return true;
         }

         for (int i = 0; i < PALETTE.length; i++) {
            int sx = this.svX + i % 12 * 16;
            int sy = this.palY + i / 12 * 15;
            if (mx >= sx && mx < sx + 14 && my >= sy && my < sy + 13) {
               this.setColour(PALETTE[i]);
               return true;
            }
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.drag != 0) {
         this.pick(click.x(), click.y());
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

   private void updatePreview() {
      if (this.base != null) {
         if (this.preview == null) {
            this.preview = Gui.dynamicTexture("GUI colour preview", this.bw, this.bh);
            this.minecraft.getTextureManager().register(PREVIEW_ID, this.preview);
         }

         NativeImage img = this.preview.getPixels();
         if (img != null) {
            for (int y = 0; y < this.bh; y++) {
               for (int x = 0; x < this.bw; x++) {
                  Gui.setPx(img, x, y, this.base[y * this.bw + x]);
               }
            }

            if (this.gradient) {
               GuiThemes.applyGradient(img, this.colours[0], this.colours[1], this.dir);
            } else {
               for (int y = 0; y < this.bh; y++) {
                  for (int x = 0; x < this.bw; x++) {
                     int c = Gui.px(img, x, y);
                     if (c >>> 24 != 0) {
                        Gui.setPx(img, x, y, Variant.RecolourVariant.recolour(c, this.colours[0]));
                     }
                  }
               }
            }

            this.preview.upload();
            this.dirty = false;
         }
      }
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
      Component title = Component.literal("✎ GUI colours ")
         .setStyle(Style.EMPTY.withBold(true).withColor(AstraScreen.accent(time * 0.15) & 16777215))
         .append(
            Component.literal(this.gradient ? "— a gradient of two colours" : "— one colour for the whole GUI")
               .setStyle(Style.EMPTY.withBold(false).withColor(13222364))
         );
      ctx.drawString(this.font, title, 14, 14, -1, true);
      if (this.dirty) {
         this.updatePreview();
      }

      if (this.preview != null) {
         int areaW = this.panelX - 24;
         int areaH = this.height - 44 - 30;
         float s = Math.min((float)areaW / this.bw, (float)areaH / this.bh);
         if (s > 1.0F) {
            s = (float)Math.floor(s);
         }

         int dw = Math.round(this.bw * s);
         int dh = Math.round(this.bh * s);
         int px = 12 + (areaW - dw) / 2;
         int py = 34 + (areaH - dh) / 2;
         Gui.texture(ctx, PREVIEW_ID, px, py, dw, dh, this.bw, this.bh, -1);
      }

      ctx.drawString(this.font, "Colours every inventory, chest, button and the hotbar", 12, this.height - 24, -7502429, false);

      for (GuiColourScreen.Btn b : this.buttons) {
         boolean hov = b.contains(mouseX, mouseY);
         boolean main = b.label().startsWith("✔");
         if (main) {
            ctx.fillGradient(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), AstraScreen.accent(time * 0.15), AstraScreen.accent(time * 0.15 + 0.33));
         } else {
            AstraScreen.round(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() ? -12964779 : (hov ? -14542033 : -15264993));
         }

         AstraScreen.outline(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() && !main ? AstraScreen.accent(time * 0.2) : (hov ? -1 : -13884103));
         ctx.drawCenteredString(this.font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2, -1);
      }

      int c = 0xFF000000 | this.colours[this.editing];
      ctx.fill(this.svX, this.svY - 12, this.svX + 10, this.svY - 2, c);
      AstraScreen.outline(ctx, this.svX, this.svY - 12, 10, 10, -1);
      String label = (this.gradient ? "Colour " + (this.editing + 1) : "Colour") + String.format("  #%06X", this.colours[this.editing]);
      ctx.drawString(this.font, label, this.svX + 14, this.svY - 11, com.astra.MenuTheme.subtext(), false);
      if (this.gradient) {
         int gx = this.svX + 120;
         int gw = this.svW - 120;

         for (int i = 0; i < gw; i++) {
            ctx.fill(gx + i, this.svY - 11, gx + i + 1, this.svY - 3, 0xFF000000 | GuiThemes.mix(this.colours[0], this.colours[1], (float)i / (gw - 1)));
         }
      }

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
         AstraScreen.outline(ctx, sx, sy, 14, 13, (PALETTE[i] & 16777215) == this.colours[this.editing] ? -1 : com.astra.MenuTheme.cardHover());
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: one window, pill buttons, round swatches and knobs; the preview and the colour fields are unchanged. */
   private void renderLab(GuiGraphics ctx, int mouseX, int mouseY) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
      if (this.dirty) {
         this.updatePreview();
      }

      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      LabUi.window(6.0F, 6.0F, this.width - 12.0F, this.height - 12.0F);
      LabUi.well(com.astra.gui.lab.Icon.PALETTE, 12.0F, 11.0F, 20.0F, false);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 10.0F, "GUI colours", 38.0F, 17.0F, d.text);
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 10.0F, "GUI colours");
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, this.gradient ? "a gradient of two colours" : "one colour for the whole GUI", 44.0F + tw, 17.5F, d.muted);
      int areaW = this.panelX - 24;
      int areaH = this.height - 44 - 30;
      float pr = Math.min(d.panelRadius * 0.5F, 12.0F);
      com.astra.gui.lab.Lab.rect(12.0F, 34.0F, areaW, areaH, pr, d.panel, d.panelLow);
      com.astra.gui.lab.Lab.border(12.0F, 34.0F, areaW, areaH, pr, 1.0F, d.panelLine, d.panelLineLow);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "Colours every inventory, chest, button and the hotbar", 12.0F, this.height - 20.0F, d.muted);
      for (GuiColourScreen.Btn b : this.buttons) {
         boolean main = b.label().startsWith("\u2714");
         String label = b.label().replaceFirst("^[^A-Za-z0-9]+", "").trim();
         if (b.selected() && !main) {
            com.astra.gui.lab.Lab.rect(b.x(), b.y(), b.w(), b.h(), Math.min(d.rowRadius, b.h() / 2.0F), d.selected, d.selectedLow);
            com.astra.gui.lab.Lab.border(b.x(), b.y(), b.w(), b.h(), Math.min(d.rowRadius, b.h() / 2.0F), 1.2F, d.accent, com.astra.gui.lab.Lab.fade(d.accent, 0.5F));
            LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, label, b.x() + b.w() / 2.0F, b.y() + b.h() / 2.0F, d.selectedText);
         } else {
            LabUi.button("guicolour:" + b.label(), label, main ? com.astra.gui.lab.Icon.CHECK : null, b.x(), b.y(), b.w(), b.h(), mouseX, mouseY, main);
         }
      }

      int c = 0xFF000000 | this.colours[this.editing];
      com.astra.gui.lab.Lab.rect(this.svX, this.svY - 12.0F, 10.0F, 10.0F, 5.0F, c);
      com.astra.gui.lab.Lab.border(this.svX, this.svY - 12.0F, 10.0F, 10.0F, 5.0F, 1.0F, d.text, d.text);
      String label = (this.gradient ? "Colour " + (this.editing + 1) : "Colour") + String.format("  #%06X", this.colours[this.editing]);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, label, this.svX + 14.0F, this.svY - 7.0F, d.muted);
      for (int i = 0; i < PALETTE.length; i++) {
         float sx = this.svX + i % 12 * 16 + 7.0F;
         float sy = this.palY + i / 12 * 15 + 6.5F;
         boolean on = (PALETTE[i] & 16777215) == this.colours[this.editing];
         if (on) {
            com.astra.gui.lab.Lab.border(sx - 7.5F, sy - 7.5F, 15.0F, 15.0F, 7.5F, 1.5F, d.text, d.text);
         }

         com.astra.gui.lab.Lab.rect(sx - 5.5F, sy - 5.5F, 11.0F, 11.0F, 5.5F, PALETTE[i]);
      }

      com.astra.gui.lab.Lab.end();
      if (this.preview != null) {
         float s = Math.min((float)(areaW - 8) / this.bw, (float)(areaH - 8) / this.bh);
         if (s > 1.0F) {
            s = (float)Math.floor(s);
         }

         int dw = Math.round(this.bw * s);
         int dh = Math.round(this.bh * s);
         Gui.texture(ctx, PREVIEW_ID, 12 + (areaW - dw) / 2, 34 + (areaH - dh) / 2, dw, dh, this.bw, this.bh, -1);
      }

      if (this.gradient) {
         int gx = this.svX + 120;
         int gw = this.svW - 120;
         for (int i = 0; i < gw; i++) {
            ctx.fill(gx + i, this.svY - 11, gx + i + 1, this.svY - 3, 0xFF000000 | GuiThemes.mix(this.colours[0], this.colours[1], (float)i / (gw - 1)));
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
