package com.astra.gui;

import com.astra.MenuTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Pick the accent colour of the whole client: presets or your own hex / RGB, with a preview. Shown once on the
 * first start (skippable, then it goes on to the tour) and any time from Settings › Appearance › Custom colour.
 * The colour is MenuTheme.setAccent, the one place every Astra screen reads it from.
 */
public class ColourSetupScreen extends Screen {
   private static final int PW = 280;
   private static final int PH = 214;
   private final Screen parent;
   private final boolean first;
   /** The colour picked (RGB), or -1 = the theme's own. */
   private int rgb;
   private EditBox hex;
   private EditBox[] chan = new EditBox[3];
   private boolean syncing;
   private final Button[] swatch = new Button[MenuTheme.SETUP_COLOURS.length];

   public ColourSetupScreen(Screen parent, boolean first) {
      super(Component.literal("Astra colour"));
      this.parent = parent;
      this.first = first;
      this.rgb = MenuTheme.customAccent >= 0 || first ? MenuTheme.accentRgb() : -1;
   }

   private int top() {
      return Math.max(6, (this.height - PH) / 2);
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int top = this.top();
      int sx = cx - (9 * 20 + 8 * 4) / 2;
      for (int i = 0; i < swatch.length; i++) {
         int c = MenuTheme.SETUP_COLOURS[i];
         this.swatch[i] = this.addRenderableWidget(Button.builder(Component.empty(), b -> this.pick(c)).bounds(sx + i * 24, top + 56, 20, 20).build());
      }

      int ry = top + 94;
      int x = cx - PW / 2 + 12;
      this.hex = new EditBox(this.font, x + 24, ry, 62, 16, Component.literal("Hex"));
      this.hex.setMaxLength(7);
      this.hex.setResponder(s -> {
         if (!this.syncing) {
            this.typedHex(s);
         }
      });
      this.addRenderableWidget(this.hex);
      String[] names = {"R", "G", "B"};
      for (int i = 0; i < 3; i++) {
         int idx = i;
         this.chan[i] = new EditBox(this.font, x + 98 + 14 + i * 56, ry, 34, 16, Component.literal(names[i]));
         this.chan[i].setMaxLength(3);
         this.chan[i].setResponder(s -> {
            if (!this.syncing) {
               this.typedChannel(idx, s);
            }
         });
         this.addRenderableWidget(this.chan[i]);
      }

      this.fields();
      int by = top + PH - 28;
      this.addRenderableWidget(Button.builder(Component.literal("Finish"), b -> this.finish(true)).bounds(cx - 104, by, 100, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal(this.first ? "Skip" : "Cancel"), b -> this.finish(false)).bounds(cx + 4, by, 60, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
         this.rgb = -1;
         this.fields();
      }).bounds(cx + 68, by, 40, 20).build());
   }

   private void pick(int c) {
      this.rgb = c;
      this.fields();
   }

   /** Puts the colour into the hex and RGB boxes. */
   private void fields() {
      this.syncing = true;
      int c = this.rgb < 0 ? MenuTheme.current().accent() & 0xFFFFFF : this.rgb;
      this.hex.setValue(String.format("#%06X", c));
      this.chan[0].setValue(Integer.toString(c >> 16 & 0xFF));
      this.chan[1].setValue(Integer.toString(c >> 8 & 0xFF));
      this.chan[2].setValue(Integer.toString(c & 0xFF));
      this.syncing = false;
   }

   private void typedHex(String s) {
      String t = s.startsWith("#") ? s.substring(1) : s;
      if (t.length() == 6 && t.matches("[0-9a-fA-F]{6}")) {
         this.rgb = Integer.parseInt(t, 16);
         this.syncing = true;
         for (int i = 0; i < 3; i++) {
            this.chan[i].setValue(Integer.toString(this.rgb >> (16 - 8 * i) & 0xFF));
         }

         this.syncing = false;
      }
   }

   private void typedChannel(int i, String s) {
      if (!s.matches("\\d{1,3}")) {
         return;
      }

      int cur = this.rgb < 0 ? MenuTheme.current().accent() & 0xFFFFFF : this.rgb;
      int v = Math.min(255, Integer.parseInt(s));
      int shift = 16 - 8 * i;
      this.rgb = cur & ~(255 << shift) | v << shift;
      this.syncing = true;
      this.hex.setValue(String.format("#%06X", this.rgb));
      this.syncing = false;
   }

   private void finish(boolean save) {
      if (save) {
         MenuTheme.setAccent(this.rgb);
      }

      if (this.first) {
         this.minecraft.setScreen(new GetStartedScreen(this.parent));
      } else {
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public void onClose() {
      this.finish(false);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private static void frame(GuiGraphics g, int x, int y, int w, int h, int c) {
      g.fill(x, y, x + w, y + 1, c);
      g.fill(x, y + h - 1, x + w, y + h, c);
      g.fill(x, y, x + 1, y + h, c);
      g.fill(x + w - 1, y, x + w, y + h, c);
   }

   /** The panel, texts and preview go under the widgets (drawn with the background; it may only be drawn once per frame). */
   @Override
   public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
      super.renderBackground(g, mx, my, delta);
      int cx = this.width / 2;
      int top = this.top();
      int left = cx - PW / 2;
      int accent = 0xFF000000 | (this.rgb < 0 ? MenuTheme.current().accent() & 0xFFFFFF : this.rgb);
      int hover = 0xFF000000 | MenuTheme.lerp(accent, 0xFFFFFF, 0.25F) & 0xFFFFFF;
      g.fill(left, top, left + PW, top + PH, 0xF0101014);
      frame(g, left, top, PW, PH, 0xFF000000 | MenuTheme.lerp(accent, 0x101014, 0.55F) & 0xFFFFFF);
      g.drawCenteredString(this.font, this.first ? "Welcome to Astra Client" : "Accent colour", cx, top + 12, 0xFFFFFFFF);
      g.drawCenteredString(this.font, "Pick your colour. Change it any time in Settings.", cx, top + 28, 0xFFA9A7B6);
      g.drawCenteredString(this.font, "Presets", cx, top + 44, 0xFF8C8C98);

   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float delta) {
      super.render(g, mx, my, delta);
      int cx = this.width / 2;
      int top = this.top();
      int left = cx - PW / 2;
      int accent = 0xFF000000 | (this.rgb < 0 ? MenuTheme.current().accent() & 0xFFFFFF : this.rgb);
      int hover = 0xFF000000 | MenuTheme.lerp(accent, 0xFFFFFF, 0.25F) & 0xFFFFFF;
      for (int i = 0; i < this.swatch.length; i++) {
         Button b = this.swatch[i];
         int c = 0xFF000000 | MenuTheme.SETUP_COLOURS[i];
         g.fill(b.getX() + 3, b.getY() + 3, b.getX() + b.getWidth() - 3, b.getY() + b.getHeight() - 3, c);
         if (this.rgb == MenuTheme.SETUP_COLOURS[i]) {
            frame(g, b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4, 0xFFFFFFFF);
         }
      }

      int ry = this.top() + 94;
      int x = left + 12;
      g.drawString(this.font, "Hex", x, ry + 4, 0xFF8C8C98, false);
      String[] names = {"R", "G", "B"};
      for (int i = 0; i < 3; i++) {
         g.drawString(this.font, names[i], x + 98 + i * 56, ry + 4, 0xFF8C8C98, false);
      }

      // Live preview: what the accent does to a title, a button, a switch and a bar.
      int py = top + 128;
      g.drawString(this.font, "Preview", x, py - 11, 0xFF8C8C98, false);
      g.fill(x, py, left + PW - 12, py + 50, 0xFF18181E);
      g.drawString(this.font, "Astra Client", x + 8, py + 8, accent, false);
      g.fill(x + 8, py + 26, x + 84, py + 42, accent);
      g.drawCenteredString(this.font, "Button", x + 46, py + 30, this.light(accent) ? 0xFF101014 : 0xFFFFFFFF);
      g.fill(x + 92, py + 26, x + 160, py + 42, hover);
      g.drawCenteredString(this.font, "Hovered", x + 126, py + 30, this.light(hover) ? 0xFF101014 : 0xFFFFFFFF);
      g.fill(x + 176, py + 29, x + 202, py + 39, accent);
      g.fill(x + 192, py + 31, x + 200, py + 37, 0xFFFFFFFF);
      g.fill(x + 212, py + 33, x + 244, py + 35, 0xFF3A3A44);
      g.fill(x + 212, py + 33, x + 232, py + 35, accent);
   }

   private boolean light(int argb) {
      int r = argb >> 16 & 0xFF;
      int gr = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      return r * 299 + gr * 587 + b * 114 > 150000;
   }
}
