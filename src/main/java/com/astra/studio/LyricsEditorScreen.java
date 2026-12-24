package com.astra.studio;

import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.media.FloatingLyrics;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class LyricsEditorScreen extends ScaledScreen {
   private final Screen parent;
   private boolean dragging;
   private double lastX;
   private double lastY;
   private int btnY;
   private final int[][] buttons = new int[8][2];
   private static final Object[][] PRESETS = new Object[][]{
      {"Sky", "Himmel", 0.0F, 22.0F, 28.0F},
      {"Horizon", "Horizont", 0.0F, 4.0F, 36.0F},
      {"In front", "Vor dir", 0.0F, -4.0F, 7.0F},
      {"Left", "Links", -32.0F, 20.0F, 26.0F},
      {"Right", "Rechts", 32.0F, 20.0F, 26.0F}
   };

   public LyricsEditorScreen(Screen parent) {
      super(Component.literal("Astra - Floating Lyrics"));
      this.parent = parent;
   }

   @Override
   protected void initScaled() {
      FloatingLyrics.editing = true;
      this.btnY = this.vh - 30;
      String[] labels = this.labels();
      int total = -4;

      for (String l : labels) {
         total += this.font.width(l) + 16 + 4;
      }

      int x = (this.vw - total) / 2;

      for (int i = 0; i < labels.length; i++) {
         int w = this.font.width(labels[i]) + 16;
         this.buttons[i][0] = x;
         this.buttons[i][1] = x + w;
         x += w + 4;
      }
   }

   private String[] labels() {
      String[] out = new String[PRESETS.length + 2];

      for (int i = 0; i < PRESETS.length; i++) {
         out[i] = Lang.t((String)PRESETS[i][0], (String)PRESETS[i][1]);
      }

      out[PRESETS.length] = Lang.t("Reset", "Zurücksetzen");
      out[PRESETS.length + 1] = Lang.t("Done", "Fertig");
      return out;
   }

   public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      ModConfig c = ModConfig.get();
      String hint = Lang.t(
         "Drag: move  ·  Wheel: size  ·  Shift + wheel: distance  ·  Esc: done",
         "Ziehen: verschieben  ·  Mausrad: Größe  ·  Shift + Mausrad: Abstand  ·  Esc: fertig"
      );
      String info = Lang.t("Side ", "Seite ")
         + Math.round(c.lyricsYaw)
         + "°   "
         + Lang.t("Height ", "Höhe ")
         + Math.round(c.lyricsPitch)
         + "°   "
         + Lang.t("Distance ", "Abstand ")
         + Math.round(c.lyricsDistance)
         + "   "
         + Lang.t("Size ", "Größe ")
         + Math.round(c.lyricsSize * 100.0F)
         + "%";
      int bw = Math.max(this.font.width(hint), this.font.width(info)) + 20;
      int hy = c.lyricsBar && c.lyricsBarY < 0.3F ? this.btnY - 34 : 8;
      Theme.round(ctx, (this.vw - bw) / 2, hy, (this.vw + bw) / 2, hy + 28, -804253160);
      ctx.drawString(this.font, hint, (this.vw - this.font.width(hint)) / 2, hy + 5, -920842, false);
      ctx.drawString(this.font, info, (this.vw - this.font.width(info)) / 2, hy + 16, Theme.ACCENT_SOFT, false);
      String[] labels = this.labels();

      for (int i = 0; i < labels.length; i++) {
         boolean primary = i == labels.length - 1;
         boolean selected = i < PRESETS.length
            && Math.abs(c.lyricsYaw - (Float)PRESETS[i][2]) < 0.5F
            && Math.abs(c.lyricsPitch - (Float)PRESETS[i][3]) < 0.5F
            && Math.abs(c.lyricsDistance - (Float)PRESETS[i][4]) < 0.5F;
         boolean hover = inside(mx, my, this.buttons[i][0], this.btnY, this.buttons[i][1], this.btnY + 18);
         int bg = !primary && !selected ? (hover ? Theme.CARD_HOVER : Theme.CARD) : Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 1.0F : 0.0F);
         Theme.round(ctx, this.buttons[i][0], this.btnY, this.buttons[i][1], this.btnY + 18, bg);
         ctx.drawString(
            this.font,
            labels[i],
            (this.buttons[i][0] + this.buttons[i][1] - this.font.width(labels[i])) / 2,
            this.btnY + 5,
            !primary && !selected ? -920842 : -1,
            primary
         );
      }
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClickedScaled(click, doubled);
      } else {
         double mx = click.x();
         double my = click.y();
         ModConfig c = ModConfig.get();

         for (int i = 0; i < PRESETS.length + 2; i++) {
            if (inside(mx, my, this.buttons[i][0], this.btnY, this.buttons[i][1], this.btnY + 18)) {
               this.playClick();
               if (i < PRESETS.length) {
                  c.lyricsYaw = (Float)PRESETS[i][2];
                  c.lyricsPitch = (Float)PRESETS[i][3];
                  c.lyricsDistance = (Float)PRESETS[i][4];
               } else if (i == PRESETS.length) {
                  ModConfig d = new ModConfig();
                  c.lyricsYaw = d.lyricsYaw;
                  c.lyricsPitch = d.lyricsPitch;
                  c.lyricsDistance = d.lyricsDistance;
                  c.lyricsSize = d.lyricsSize;
               } else {
                  this.onClose();
               }

               return true;
            }
         }

         this.dragging = true;
         this.lastX = mx;
         this.lastY = my;
         return true;
      }
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (!this.dragging) {
         return super.mouseDraggedScaled(click, dx, dy);
      } else {
         ModConfig c = ModConfig.get();
         float degPerPx = (float)((Integer)this.minecraft.options.fov().get()).intValue() / Math.max(1, this.vh);
         c.lyricsYaw = Math.max(-80.0F, Math.min(80.0F, c.lyricsYaw + (float)(click.x() - this.lastX) * degPerPx));
         c.lyricsPitch = Math.max(-40.0F, Math.min(70.0F, c.lyricsPitch - (float)(click.y() - this.lastY) * degPerPx));
         this.lastX = click.x();
         this.lastY = click.y();
         return true;
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      this.dragging = false;
      return super.mouseReleasedScaled(click);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      ModConfig c = ModConfig.get();
      if (this.minecraft.hasShiftDown()) {
         c.lyricsDistance = Math.max(3.0F, Math.min(64.0F, (float)Math.round(c.lyricsDistance + (float)vertical * 2.0F)));
      } else {
         c.lyricsSize = Math.max(0.4F, Math.min(3.0F, Math.round((c.lyricsSize + (float)vertical * 0.05F) * 20.0F) / 20.0F));
      }

      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      FloatingLyrics.editing = false;
      ModConfig.get().save();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      FloatingLyrics.editing = false;
      super.removed();
   }

   private void playClick() {
      if (ModConfig.get().sounds) {
         Compat.playClick();
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }
}
