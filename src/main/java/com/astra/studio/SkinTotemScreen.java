package com.astra.studio;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.importer.SkinTotem;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class SkinTotemScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final Identifier SOURCE_TEX = Identifier.fromNamespaceAndPath("astrax", "skin_totem_source");
   private static final Identifier TOTEM_TEX = Identifier.fromNamespaceAndPath("astrax", "skin_totem_preview");
   private final Screen parent;
   private final List<SkinTotemScreen.Hot> hots = new ArrayList<>();
   private static boolean screenshotMode;
   private BufferedImage source;
   private byte[] totemPng;
   private String sourceName = "";
   private int[] crop;
   private boolean removeBackground = true;
   private boolean draggingCrop;
   private double grabX;
   private double grabY;
   private String message;
   private boolean messageError;
   private long messageUntil;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int imgX;
   private int imgY;
   private int imgW;
   private int imgH;

   public SkinTotemScreen(Screen parent) {
      super(Component.literal("Astra - Skin Totem"));
      this.parent = parent;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 560);
      this.ph = Math.min(this.vh - 10, 320);
      int[] pos = this.windowPos("skintotem", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
   }

   @Override
   protected void onWindowMoved() {
      this.initScaled();
   }

   private void load(Path file) {
      try {
         BufferedImage img = ImageIO.read(file.toFile());
         if (img == null) {
            throw new IllegalArgumentException("kein Bild");
         }

         int max = Math.max(img.getWidth(), img.getHeight());
         if (!SkinTotem.isSkin(img) && max > 1600) {
            double k = 1600.0 / max;
            BufferedImage small = new BufferedImage((int)(img.getWidth() * k), (int)(img.getHeight() * k), 2);
            Graphics2D g = small.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, small.getWidth(), small.getHeight(), null);
            g.dispose();
            img = small;
         }

         this.source = img;
         this.sourceName = file.getFileName().toString().replaceAll("(?i)\\.(png|jpe?g)$", "").replaceAll("[_\\-]+", " ").trim();
         if (this.sourceName.isEmpty()) {
            this.sourceName = "Skin";
         }

         screenshotMode = !SkinTotem.isSkin(img);
         this.crop = screenshotMode ? SkinTotem.autoCrop(img) : null;
         ByteArrayOutputStream out = new ByteArrayOutputStream();
         ImageIO.write(img, "png", out);
         NativeImage ni = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
         this.minecraft
            .getTextureManager()
            .register(SOURCE_TEX, screenshotMode ? Compat.smoothTexture("skin totem source", ni) : Compat.previewTexture("skin totem source", ni));
         this.rebuild();
         this.show(
            screenshotMode
               ? Lang.t("Move the frame onto your figure, mouse wheel = size.", "Rahmen auf deine Figur schieben, Mausrad = Größe.")
               : Lang.t("Looks good? Then save it.", "Gefällt dir? Dann speichern."),
            false
         );
      } catch (Exception var8) {
         this.source = null;
         this.totemPng = null;
         this.show(Lang.t("Could not read the image.", "Bild konnte nicht gelesen werden."), true);
      }
   }

   private void rebuild() {
      if (this.source != null) {
         try {
            BufferedImage totem = screenshotMode
               ? SkinTotem.fromPicture(this.source, this.crop[0], this.crop[1], this.crop[2], this.removeBackground)
               : SkinTotem.make(this.source);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(totem, "png", out);
            this.totemPng = out.toByteArray();
            NativeImage ni = NativeImage.read(new ByteArrayInputStream(this.totemPng));
            this.minecraft.getTextureManager().register(TOTEM_TEX, Compat.previewTexture("skin totem", ni));
         } catch (IllegalArgumentException var4) {
            this.totemPng = null;
            this.show(Lang.t("That is not a skin file - switch to \"Screenshot\".", "Das ist keine Skin-Datei - stell auf \"Screenshot\"."), true);
         } catch (Exception var5) {
            this.totemPng = null;
         }
      }
   }

   private void setMode(boolean screenshot) {
      if (screenshotMode != screenshot) {
         screenshotMode = screenshot;
         if (this.source != null) {
            if (screenshot && this.crop == null) {
               this.crop = SkinTotem.autoCrop(this.source);
            }

            this.rebuild();
         }
      }
   }

   private void save() {
      if (this.totemPng != null) {
         try {
            String name = (screenshotMode ? "Bild " : "Skin ") + this.sourceName;
            PackImporter.Imported imp = PackImporter.importFiles(
               StyleCatalog.Category.TOTEM, name, Map.of("assets/minecraft/textures/item/totem_of_undying.png", this.totemPng)
            );
            this.minecraft.getResourcePackRepository().reload();
            StyleSwitcher.applySelection(this.minecraft, Map.of(StyleCatalog.Category.TOTEM, PackImporter.packNameOf(imp)));
            this.show(Lang.t("Saved and put on! You find it under Totems.", "Gespeichert und angezogen! Du findest es bei den Totems."), false);
         } catch (Exception var3) {
            this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + var3.getMessage(), true);
         }
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 7000L;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      String title = "+ Skin-Totem";
      Theme.gradientText(ctx, this.font, title, tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = Lang.t("A totem from your skin or a screenshot", "Ein Totem aus deinem Skin oder einem Screenshot");
      int subX = tx + this.font.width(title) + 8;
      if (subX + this.font.width(sub) * 0.75F < this.px + this.pw - 16) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      int x1 = this.px + 12;
      int x2 = this.px + this.pw - 12;
      int y1 = this.py + 28 + 8;
      int y2 = this.py + this.ph - 30;
      int mid = x1 + (x2 - x1) * 3 / 5;
      int lx2 = mid - 6;
      String m1 = Lang.t("Skin file", "Skin-Datei");
      String m2 = "Screenshot";
      int sw1 = this.font.width(m1) + 16;
      int sw2 = this.font.width(m2) + 16;
      this.segment(ctx, x1, y1, sw1, m1, !screenshotMode, mx, my, () -> this.setMode(false));
      this.segment(ctx, x1 + sw1 + 3, y1, sw2, m2, screenshotMode, mx, my, () -> this.setMode(true));
      if (screenshotMode && this.source != null) {
         String bg = (this.removeBackground ? "✔ " : "") + Lang.t("Remove background", "Hintergrund entfernen");
         int bw = this.font.width(bg) + 16;
         this.segment(ctx, lx2 - bw, y1, bw, bg, this.removeBackground, mx, my, () -> {
            this.removeBackground = !this.removeBackground;
            this.rebuild();
         });
      }

      int ly1 = y1 + 22;
      float t = (float)(Util.getMillis() % 2000L) / 2000.0F;
      Theme.round(ctx, x1, ly1, lx2, y2, Theme.withAlpha(-15855594, 0.75F));
      Theme.outline(ctx, x1, ly1, lx2, y2, Theme.accent(t));
      int lcx = (x1 + lx2) / 2;
      if (this.source == null) {
         int ay = (ly1 + y2) / 2 - 34 + Math.round((float)Math.sin(t * Math.PI * 2.0) * 2.0F);
         ctx.fill(lcx - 2, ay, lcx + 2, ay + 12, Theme.ACCENT_SOFT);

         for (int i = 0; i < 6; i++) {
            ctx.fill(lcx - 6 + i, ay + 8 + i, lcx + 6 - i, ay + 9 + i, Theme.ACCENT_SOFT);
         }

         String drop = screenshotMode
            ? Lang.t("Drag a screenshot in here", "Zieh einen Screenshot hier rein")
            : Lang.t("Drag your skin (.png) in here", "Zieh deinen Skin (.png) hier rein");
         ctx.drawString(this.font, drop, lcx - this.font.width(drop) / 2, (ly1 + y2) / 2 - 12, -920842, false);
         String hint = screenshotMode
            ? Lang.t("Best: your figure from the front (F5)", "Am besten: deine Figur von vorne (F5)")
            : Lang.t("e.g. from minecraft.net or NameMC", "z. B. von minecraft.net oder NameMC");
         Theme.smallText(ctx, this.font, hint, lcx - this.font.width(hint) * 0.75F / 2.0F, (ly1 + y2) / 2.0F, -10525067, 0.75F, false);
         String pick = screenshotMode ? Lang.t("Choose screenshot…", "Screenshot auswählen…") : Lang.t("Choose skin…", "Skin auswählen…");
         int pickW = this.font.width(pick) + 16;
         this.button(ctx, lcx - pickW / 2, (ly1 + y2) / 2 + 14, pickW, 15, pick, true, mx, my, this::choose);
      } else {
         this.drawSource(ctx, x1 + 6, ly1 + 6, lx2 - x1 - 12, y2 - ly1 - 26, mx, my);
         String other = Lang.t("Other image…", "Anderes Bild…");
         int ow = this.font.width(other) + 12;
         this.button(ctx, lcx - ow / 2, y2 - 18, ow, 14, other, false, mx, my, this::choose);
      }

      int rx1 = mid + 6;
      Theme.round(ctx, rx1, y1, x2, y2, Theme.CARD);
      int size = Math.min(x2 - rx1 - 20, y2 - y1 - 50);
      size = Math.max(32, size / 32 * 32);
      int tcx = (rx1 + x2) / 2;
      int ty = y1 + 10;
      if (this.totemPng != null) {
         int bob = Math.round((float)Math.sin(Util.getMillis() / 500.0) * 2.0F);
         ctx.blit(RenderPipelines.GUI_TEXTURED, TOTEM_TEX, tcx - size / 2, ty + bob, 0.0F, 0.0F, size, size, 32, 32, 32, 32);
         String save = Lang.t("Save as totem & put on", "Als Totem speichern & anziehen");
         int saveW = Math.min(x2 - rx1 - 12, this.font.width(save) + 20);
         this.button(ctx, tcx - saveW / 2, y2 - 24, saveW, 16, save, true, mx, my, this::save);
      } else {
         String none = Lang.t("Your totem appears here", "Hier erscheint dein Totem");
         Theme.smallText(ctx, this.font, none, tcx - this.font.width(none) * 0.75F / 2.0F, (y1 + y2) / 2.0F - 3.0F, -10525067, 0.75F, false);
      }

      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String back = Lang.t("Back", "Zurück");
      int backW = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, back, false, mx, my, this::onClose);
      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, (int)((this.pw - backW - 30) / 0.75F));
         Theme.smallText(ctx, this.font, m, this.px + 12, fy + 5, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      }
   }

   private void drawSource(GuiGraphics ctx, int x, int y, int w, int h, int mx, int my) {
      int sw = this.source.getWidth();
      int sh = this.source.getHeight();
      float f = Math.min((float)w / sw, (float)h / sh);
      if (!screenshotMode) {
         f = Math.max(1, (int)f);
      }

      this.imgW = Math.round(sw * f);
      this.imgH = Math.round(sh * f);
      this.imgX = x + (w - this.imgW) / 2;
      this.imgY = y + (h - this.imgH) / 2;
      ctx.blit(RenderPipelines.GUI_TEXTURED, SOURCE_TEX, this.imgX, this.imgY, 0.0F, 0.0F, this.imgW, this.imgH, sw, sh, sw, sh);
      if (screenshotMode && this.crop != null) {
         int cx1 = this.imgX + Math.round(this.crop[0] * f);
         int cy1 = this.imgY + Math.round(this.crop[1] * f);
         int cx2 = cx1 + Math.round(this.crop[2] * f);
         int cy2 = cy1 + Math.round(this.crop[2] * f);
         int dark = -1879048192;
         ctx.fill(this.imgX, this.imgY, this.imgX + this.imgW, cy1, dark);
         ctx.fill(this.imgX, cy2, this.imgX + this.imgW, this.imgY + this.imgH, dark);
         ctx.fill(this.imgX, cy1, cx1, cy2, dark);
         ctx.fill(cx2, cy1, this.imgX + this.imgW, cy2, dark);
         boolean hover = this.draggingCrop || mx >= cx1 && mx < cx2 && my >= cy1 && my < cy2;
         Theme.outline(ctx, cx1, cy1, cx2, cy2, hover ? Theme.ACCENT_B : -1);
      }
   }

   private void choose() {
      if (screenshotMode) {
         FileDialogs.chooseFiles(
            Lang.t("Choose screenshot", "Screenshot wählen"), Lang.t("Images", "Bilder"), List.of("png", "jpg", "jpeg"), paths -> this.load(paths.get(0))
         );
      } else {
         FileDialogs.chooseFiles(Lang.t("Choose skin", "Skin wählen"), "Skin (*.png)", List.of("png"), paths -> this.load(paths.get(0)));
      }
   }

   private void segment(GuiGraphics ctx, int x, int y, int w, String label, boolean active, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
      Theme.round(
         ctx, x, y, x + w, y + 16, active ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
      );
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 4, active ? -1 : (hover ? -920842 : -6511697), active);
      this.hots.add(new SkinTotemScreen.Hot(x, y, x + w, y + 16, action));
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      String shown = Theme.ellipsize(this.font, label, w - 6);
      ctx.drawString(
         this.font, shown, x + (w - this.font.width(shown)) / 2, y + (h - 8) / 2, accent ? -1 : (hover ? -920842 : -6511697), accent
      );
      this.hots.add(new SkinTotemScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (SkinTotemScreen.Hot h : this.hots) {
            if (click.x() >= h.x1() && click.x() < h.x2() && click.y() >= h.y1() && click.y() < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         if (screenshotMode
            && this.source != null
            && this.crop != null
            && click.x() >= this.imgX
            && click.x() < this.imgX + this.imgW
            && click.y() >= this.imgY
            && click.y() < this.imgY + this.imgH) {
            float f = (float)this.imgW / this.source.getWidth();
            double ix = (click.x() - this.imgX) / f;
            double iy = (click.y() - this.imgY) / f;
            if (ix < this.crop[0] || iy < this.crop[1] || ix >= this.crop[0] + this.crop[2] || iy >= this.crop[1] + this.crop[2]) {
               this.moveCrop(ix - this.crop[2] / 2.0, iy - this.crop[2] / 2.0);
            }

            this.draggingCrop = true;
            this.grabX = ix - this.crop[0];
            this.grabY = iy - this.crop[1];
            return true;
         }

         if (click.x() >= this.px && click.x() < this.px + this.pw && click.y() >= this.py && click.y() < this.py + 28) {
            this.startMove(click.x(), click.y());
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   private void moveCrop(double x, double y) {
      this.crop[0] = (int)Math.round(Math.max(0.0, Math.min((double)(this.source.getWidth() - this.crop[2]), x)));
      this.crop[1] = (int)Math.round(Math.max(0.0, Math.min((double)(this.source.getHeight() - this.crop[2]), y)));
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.draggingCrop && this.source != null) {
         float f = (float)this.imgW / this.source.getWidth();
         this.moveCrop((click.x() - this.imgX) / f - this.grabX, (click.y() - this.imgY) / f - this.grabY);
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      if (this.draggingCrop) {
         this.draggingCrop = false;
         this.rebuild();
         return true;
      } else {
         return super.mouseReleasedScaled(click);
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (screenshotMode && this.source != null && this.crop != null) {
         int max = Math.min(this.source.getWidth(), this.source.getHeight());
         int side = (int)Math.round(this.crop[2] * (vertical > 0.0 ? 0.92 : 1.0869565217391304));
         side = Math.max(16, Math.min(max, side));
         double cx = this.crop[0] + this.crop[2] / 2.0;
         double cy = this.crop[1] + this.crop[2] / 2.0;
         this.crop[2] = side;
         this.moveCrop(cx - side / 2.0, cy - side / 2.0);
         this.rebuild();
         return true;
      } else {
         return true;
      }
   }

   public void onFilesDrop(List<Path> paths) {
      for (Path p : paths) {
         String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
         if (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            this.load(p);
            return;
         }
      }

      this.show(Lang.t("Only .png or .jpg images work.", "Nur .png- oder .jpg-Bilder gehen."), true);
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   void loadForTest(Path image) {
      this.load(image);
   }

   void saveForTest() {
      this.save();
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
