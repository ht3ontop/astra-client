package com.astra.studio;

import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.media.LyricsBar;
import com.astra.studio.media.MediaHud;
import com.astra.studio.media.MediaSession;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public class MediaHudScreen extends ScaledScreen {
   static final MediaHudScreen.Target SPOTIFY_HUD = new MediaHudScreen.Target() {
      @Override
      public int[] position(int gw, int gh) {
         return MediaHud.position(gw, gh);
      }

      @Override
      public void draw(GuiGraphics ctx, int x, int y) {
         MediaSession.Track t = MediaSession.chosen();
         MediaHud.draw(ctx, t == null ? MediaHud.sample() : t, x, y, ModConfig.get().mediaScale, t != null);
      }

      @Override
      public void move(float x, float y) {
         ModConfig.get().mediaX = x;
         ModConfig.get().mediaY = y;
      }

      @Override
      public float scale() {
         return ModConfig.get().mediaScale;
      }

      @Override
      public void scale(float scale) {
         ModConfig.get().mediaScale = scale;
      }

      @Override
      public void reset() {
         ModConfig d = new ModConfig();
         ModConfig.get().mediaX = d.mediaX;
         ModConfig.get().mediaY = d.mediaY;
         ModConfig.get().mediaScale = d.mediaScale;
      }

      @Override
      public void editing(boolean on) {
         MediaHud.editing = on;
      }
   };
   static final MediaHudScreen.Target LYRICS_BAR = new MediaHudScreen.Target() {
      @Override
      public int[] position(int gw, int gh) {
         return LyricsBar.position(gw, gh);
      }

      @Override
      public void draw(GuiGraphics ctx, int x, int y) {
         LyricsBar.drawPreview(ctx, x, y, ModConfig.get().lyricsBarScale);
      }

      @Override
      public void move(float x, float y) {
         ModConfig.get().lyricsBarX = x;
         ModConfig.get().lyricsBarY = y;
      }

      @Override
      public float scale() {
         return ModConfig.get().lyricsBarScale;
      }

      @Override
      public void scale(float scale) {
         ModConfig.get().lyricsBarScale = scale;
      }

      @Override
      public void reset() {
         ModConfig d = new ModConfig();
         ModConfig.get().lyricsBarX = d.lyricsBarX;
         ModConfig.get().lyricsBarY = d.lyricsBarY;
         ModConfig.get().lyricsBarScale = d.lyricsBarScale;
      }

      @Override
      public void editing(boolean on) {
         LyricsBar.editing = on;
      }
   };
   private static final int SNAP = 6;
   private final Screen parent;
   private final MediaHudScreen.Target target;
   private boolean dragging;
   private double grabX;
   private double grabY;
   private int guideX = -1;
   private int guideY = -1;
   private int doneX1;
   private int doneX2;
   private int resetX1;
   private int resetX2;
   private int btnY;

   public MediaHudScreen(Screen parent) {
      this(parent, SPOTIFY_HUD);
   }

   MediaHudScreen(Screen parent, MediaHudScreen.Target target) {
      super(Component.literal(target == LYRICS_BAR ? "Astra - Lyrics" : "Astra - Spotify HUD"));
      this.parent = parent;
      this.target = target;
   }

   @Override
   protected void initScaled() {
      this.target.editing(true);
      int w1 = this.font.width(Lang.t("Done", "Fertig")) + 24;
      int w2 = this.font.width(Lang.t("Reset", "Zurücksetzen")) + 16;
      this.resetX1 = this.vw / 2 - (w1 + w2 + 6) / 2;
      this.resetX2 = this.resetX1 + w2;
      this.doneX1 = this.resetX2 + 6;
      this.doneX2 = this.doneX1 + w1;
      this.btnY = this.vh - 30;
   }

   private int guiW() {
      return this.minecraft.getWindow().getGuiScaledWidth();
   }

   private int guiH() {
      return this.minecraft.getWindow().getGuiScaledHeight();
   }

   public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.scale(1.0F / this.scale, 1.0F / this.scale);
      int gw = this.guiW();
      int gh = this.guiH();
      ctx.fill(0, 0, gw, gh, 1342177280);

      for (int x = 0; x < gw; x += 32) {
         ctx.fill(x, 0, x + 1, gh, 352321535);
      }

      for (int y = 0; y < gh; y += 32) {
         ctx.fill(0, y, gw, y + 1, 352321535);
      }

      ctx.fill(gw / 2, 0, gw / 2 + 1, gh, 587202559);
      ctx.fill(0, gh / 2, gw, gh / 2 + 1, 587202559);
      if (this.dragging && this.guideX >= 0) {
         ctx.fill(this.guideX, 0, this.guideX + 1, gh, Theme.withAlpha(Theme.ACCENT_B, 0.9F));
      }

      if (this.dragging && this.guideY >= 0) {
         ctx.fill(0, this.guideY, gw, this.guideY + 1, Theme.withAlpha(Theme.ACCENT_B, 0.9F));
      }

      int[] p = this.target.position(gw, gh);
      this.target.draw(ctx, p[0], p[1]);
      boolean hover = inside(realMx, realMy, p[0], p[1], p[0] + p[2], p[1] + p[3]);
      Theme.outline(ctx, p[0] - 2, p[1] - 2, p[0] + p[2] + 2, p[1] + p[3] + 2, this.dragging ? Theme.ACCENT_B : (hover ? -1056964609 : 1895825407));
      m.popMatrix();
      String hint = Lang.t("Drag the display  ·  Mouse wheel: size  ·  Esc: done", "Anzeige ziehen  ·  Mausrad: Größe  ·  Esc: fertig");
      String size = Lang.t("Size: ", "Größe: ") + Math.round(this.target.scale() * 100.0F) + "%";
      int bw = Math.max(this.font.width(hint), this.font.width(size)) + 20;
      float tx1 = p[0] / this.scale - 4.0F;
      float ty1 = p[1] / this.scale - 4.0F;
      float tx2 = (p[0] + p[2]) / this.scale + 4.0F;
      float ty2 = (p[1] + p[3]) / this.scale + 4.0F;
      int hy = 8;
      if (tx1 < (this.vw + bw) / 2.0F && tx2 > (this.vw - bw) / 2.0F && ty1 < hy + 28 && ty2 > hy) {
         int low = this.btnY - 34;
         if (!(ty1 < low + 28) || !(ty2 > low)) {
            hy = low;
         }
      }

      Theme.round(ctx, (this.vw - bw) / 2, hy, (this.vw + bw) / 2, hy + 28, -804253160);
      ctx.drawString(this.font, hint, (this.vw - this.font.width(hint)) / 2, hy + 5, -920842, false);
      ctx.drawString(this.font, size, (this.vw - this.font.width(size)) / 2, hy + 16, Theme.ACCENT_SOFT, false);
      this.button(ctx, this.resetX1, this.resetX2, Lang.t("Reset", "Zurücksetzen"), false, mx, my);
      this.button(ctx, this.doneX1, this.doneX2, Lang.t("Done", "Fertig"), true, mx, my);
   }

   private void button(GuiGraphics ctx, int x1, int x2, String label, boolean primary, int mx, int my) {
      boolean hover = inside(mx, my, x1, this.btnY, x2, this.btnY + 18);
      Theme.round(
         ctx,
         x1,
         this.btnY,
         x2,
         this.btnY + 18,
         primary ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 1.0F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
      );
      ctx.drawString(this.font, label, (x1 + x2 - this.font.width(label)) / 2, this.btnY + 5, primary ? -1 : -920842, primary);
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClickedScaled(click, doubled);
      } else {
         double mx = click.x();
         double my = click.y();
         if (inside(mx, my, this.doneX1, this.btnY, this.doneX2, this.btnY + 18)) {
            this.playClick();
            this.onClose();
            return true;
         } else if (inside(mx, my, this.resetX1, this.btnY, this.resetX2, this.btnY + 18)) {
            this.playClick();
            this.target.reset();
            return true;
         } else {
            double gx = mx * this.scale;
            double gy = my * this.scale;
            int[] p = this.target.position(this.guiW(), this.guiH());
            if (inside(gx, gy, p[0] - 2, p[1] - 2, p[0] + p[2] + 2, p[1] + p[3] + 2)) {
               this.dragging = true;
               this.grabX = gx - p[0];
               this.grabY = gy - p[1];
               return true;
            } else {
               return super.mouseClickedScaled(click, doubled);
            }
         }
      }
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (!this.dragging) {
         return super.mouseDraggedScaled(click, dx, dy);
      } else {
         int gw = this.guiW();
         int gh = this.guiH();
         int[] p = this.target.position(gw, gh);
         int w = p[2];
         int h = p[3];
         int x = (int)Math.round(click.x() * this.scale - this.grabX);
         int y = (int)Math.round(click.y() * this.scale - this.grabY);
         this.guideX = -1;
         this.guideY = -1;
         int[][] xs = new int[][]{{4, 4}, {gw - w - 4, gw - 4}, {(gw - w) / 2, gw / 2}};

         for (int[] s : xs) {
            if (Math.abs(x - s[0]) <= 6) {
               x = s[0];
               this.guideX = s[1];
            }
         }

         int[][] ys = new int[][]{{4, 4}, {gh - h - 4, gh - 4}, {(gh - h) / 2, gh / 2}};

         for (int[] sx : ys) {
            if (Math.abs(y - sx[0]) <= 6) {
               y = sx[0];
               this.guideY = sx[1];
            }
         }

         x = Math.max(0, Math.min(gw - w, x));
         y = Math.max(0, Math.min(gh - h, y));
         this.target.move(gw > w ? (float)x / (gw - w) : 0.0F, gh > h ? (float)y / (gh - h) : 0.0F);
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
      this.target.scale(Math.max(0.5F, Math.min(2.5F, Math.round((this.target.scale() + (float)vertical * 0.05F) * 20.0F) / 20.0F)));
      return true;
   }

   public void onClose() {
      this.target.editing(false);
      ModConfig.get().save();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      this.target.editing(false);
      super.removed();
   }

   void moveForTest(float x, float y) {
      this.target.move(x, y);
   }

   private void playClick() {
      if (ModConfig.get().sounds) {
         Compat.playClick();
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   interface Target {
      int[] position(int var1, int var2);

      void draw(GuiGraphics var1, int var2, int var3);

      void move(float var1, float var2);

      float scale();

      void scale(float var1);

      void reset();

      void editing(boolean var1);
   }
}
