package com.astra.studio;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.importer.CrystalBuilder;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

public class CrystalBuilderScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int CARD_W = 64;
   private static final int CARD_H = 66;
   private static final int GAP = 5;
   private static final Identifier MIX_TEX = Identifier.fromNamespaceAndPath("astrax", "crystal_builder_mix");
   private final Screen parent;
   private final List<CrystalBuilderScreen.Hot> hots = new ArrayList<>();
   private StyleCatalog.Style frame;
   private StyleCatalog.Style core;
   private boolean pickCore;
   private boolean iconFromFrame = true;
   private boolean ready;
   private BufferedImage mix;
   private String query = "";
   private EditBox search;
   private final List<StyleCatalog.Style> list = new ArrayList<>();
   private float scroll;
   private float scrollTarget;
   /** Smooth scrolling at the same speed as the rest of Astra, at any frame rate. */
   private final long[] glideClock = new long[1];

   private String message;
   private boolean messageError;
   private long messageUntil;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int gx1;
   private int gy1;
   private int gx2;
   private int gy2;
   private int cols;

   public CrystalBuilderScreen(Screen parent) {
      super(Component.literal("Astra - Crystal Builder"));
      this.parent = parent;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 720);
      this.ph = Math.min(this.vh - 10, 390);
      int[] pos = this.windowPos("crystalbuilder", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.gx1 = this.px + 12;
      this.gx2 = this.px + (int)(this.pw * 0.6F);
      this.gy1 = this.py + 28 + 30;
      this.gy2 = this.py + this.ph - 30;
      this.cols = Math.max(1, (this.gx2 - this.gx1 - 6 + 5) / 69);
      int sw = Math.min(140, (this.gx2 - this.gx1) / 3);
      this.search = new EditBox(this.font, this.gx2 - sw + 4, this.py + 28 + 11, sw - 8, 10, Component.literal(Lang.t("Search", "Suche")));
      this.search.setBordered(false);
      this.search.setMaxLength(32);
      this.search.setTextColor(-920842);
      this.search.setHint(Component.literal(Lang.t("Search…", "Suchen…")).withColor(-10525067));
      this.search.setValue(this.query);
      this.search.setResponder(t -> {
         this.query = t;
         this.scroll = this.scrollTarget = 0.0F;
         this.rebuildList();
      });
      this.addRenderableWidget(this.search);
      this.rebuildList();
      if (!this.ready) {
         StyleCatalog.Style active = this.activeCrystal();
         this.frame = active;
         this.core = active;
         this.ready = true;
         this.rebuildMix();
      }
   }

   private StyleCatalog.Style activeCrystal() {
      for (String id : StyleSwitcher.activePackIds(this.minecraft)) {
         String name = StyleSwitcher.packNameOf(id);

         for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.CRYSTAL)) {
            if (s.packName().equals(name)) {
               return s;
            }
         }
      }

      return null;
   }

   private void rebuildList() {
      this.list.clear();
      this.list.add(null);
      String q = this.query.trim().toLowerCase(Locale.ROOT);

      for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.CRYSTAL)) {
         if (StudioClient.isAvailable(s)
            && (q.isEmpty() || Lang.style(s).toLowerCase(Locale.ROOT).contains(q) || s.label().toLowerCase(Locale.ROOT).contains(q))) {
            this.list.add(s);
         }
      }

      if (!q.isEmpty() && !Lang.t("Minecraft", "Minecraft").toLowerCase(Locale.ROOT).contains(q)) {
         this.list.remove(0);
      }
   }

   private void rebuildMix() {
      BufferedImage f = CrystalBuilder.texture(this.frame);
      BufferedImage c = CrystalBuilder.texture(this.core);
      if (f != null && c != null) {
         this.mix = CrystalBuilder.combine(f, c);

         try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(this.mix, "png", out);
            NativeImage ni = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
            this.minecraft.getTextureManager().register(MIX_TEX, Compat.previewTexture("crystal builder", ni));
         } catch (Exception var5) {
            this.mix = null;
         }
      } else {
         this.mix = null;
      }
   }

   private void save() {
      if (this.mix != null) {
         try {
            String name = "Mix " + name(this.frame) + " + " + name(this.core);
            Map<String, byte[]> files = CrystalBuilder.files(this.mix, this.frame, this.iconFromFrame ? this.frame : this.core);
            PackImporter.Imported imp = PackImporter.importFiles(StyleCatalog.Category.CRYSTAL, name, files);
            this.minecraft.getResourcePackRepository().reload();
            StyleSwitcher.applySelection(this.minecraft, Map.of(StyleCatalog.Category.CRYSTAL, PackImporter.packNameOf(imp)));
            this.show(Lang.t("Saved and put on! You find it under Crystals.", "Gespeichert und angezogen! Du findest ihn bei den Crystals."), false);
         } catch (Exception var4) {
            this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + var4.getMessage(), true);
         }
      }
   }

   private static String name(StyleCatalog.Style s) {
      return s == null ? "Minecraft" : Lang.style(s);
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 7000L;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      float time = (float)(Util.getMillis() % 3600000L) / 1000.0F;
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      String title = Lang.t("+ Crystal Builder", "+ Crystal-Baukasten");
      Theme.gradientText(ctx, this.font, title, tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = Lang.t("Frame of one crystal, core of another", "Rahmen von einem Crystal, Kern von einem anderen");
      int subX = tx + this.font.width(title) + 8;
      if (subX + this.font.width(sub) * 0.75F < this.px + this.pw - 16) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      int ty = this.py + 28 + 7;
      String t1 = "1  " + Lang.t("Frame & glass", "Rahmen & Glas");
      String t2 = "2  " + Lang.t("Core", "Kern");
      int w1 = this.font.width(t1) + 16;
      int w2 = this.font.width(t2) + 16;
      this.segment(ctx, this.gx1, ty, w1, t1, !this.pickCore, mx, my, () -> this.pickCore = false);
      this.segment(ctx, this.gx1 + w1 + 3, ty, w2, t2, this.pickCore, mx, my, () -> this.pickCore = true);
      int sx1 = this.search.getX() - 4;
      Theme.round(ctx, sx1, ty, this.gx2, ty + 16, Theme.FIELD);
      if (this.search.isFocused()) {
         Theme.accentOutline(ctx, sx1, ty, this.gx2, ty + 16, 1.0F);
      }

      this.renderGrid(ctx, mx, my, time);
      this.renderResult(ctx, mx, my, time);
      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String back = Lang.t("Back", "Zurück");
      int backW = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, back, false, mx, my, this::onClose);
      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, (int)((this.pw - backW - 30) / 0.75F));
         Theme.smallText(ctx, this.font, m, this.px + 12, fy + 5, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      } else {
         String hint = this.pickCore
            ? Lang.t("Click a crystal: its core goes into your mix", "Klick auf einen Crystal: sein Kern kommt in deinen Mix")
            : Lang.t("Click a crystal: its frame & glass go into your mix", "Klick auf einen Crystal: sein Rahmen & Glas kommen in deinen Mix");
         Theme.smallText(ctx, this.font, hint, this.px + 12, fy + 5, -10525067, 0.75F, false);
      }

      this.renderWidgets(ctx, mx, my, delta);
   }

   private void renderGrid(GuiGraphics ctx, int mx, int my, float time) {
      int rows = (this.list.size() + this.cols - 1) / this.cols;
      float max = Math.max(0, rows * 71 - 5 - (this.gy2 - this.gy1));
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * com.astra.gui.Glide.frame(this.glideClock);
      if (Math.abs(this.scrollTarget - this.scroll) < 0.3F) {
         this.scroll = this.scrollTarget;
      }

      ctx.enableScissor(this.gx1, this.gy1, this.gx2, this.gy2);

      for (int i = 0; i < this.list.size(); i++) {
         StyleCatalog.Style s = this.list.get(i);
         int x1 = this.gx1 + i % this.cols * 69;
         int y1 = this.gy1 + i / this.cols * 71 - Math.round(this.scroll);
         if (y1 <= this.gy2 && y1 + 66 >= this.gy1) {
            int x2 = x1 + 64;
            int y2 = y1 + 66;
            boolean hover = mx >= x1 && mx < x2 && my >= y1 && my < y2 && my >= this.gy1 && my < this.gy2;
            boolean isFrame = s == this.frame;
            boolean isCore = s == this.core;
            Theme.round(ctx, x1, y1, x2, y2, hover ? Theme.CARD_HOVER : Theme.CARD);
            ctx.fillGradient(x1 + 3, y1 + 3, x2 - 3, y2 - 15, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
            ctx.enableScissor(x1 + 3, y1 + 3, x2 - 3, y2 - 15);
            StylePreviews.draw(ctx, StyleCatalog.Category.CRYSTAL, s == null ? null : s.packName(), x1 + 3, y1 + 3, 58, 48, time, hover ? 1.0F : 0.0F);
            ctx.disableScissor();
            int bx = x1 + 3;
            if (isFrame) {
               bx = this.badge(ctx, bx, y1 + 3, Lang.t("F", "R"), Theme.ACCENT_A);
            }

            if (isCore) {
               this.badge(ctx, bx, y1 + 3, Lang.t("C", "K"), -1292135);
            }

            if (isFrame || isCore) {
               Theme.accentOutline(ctx, x1, y1, x2, y2, 1.0F);
            }

            String label = Theme.ellipsize(this.font, name(s), 58);
            Theme.smallText(
               ctx,
               this.font,
               label,
               x1 + (64.0F - this.font.width(label) * 0.75F) / 2.0F,
               y2 - 11,
               !isFrame && !isCore ? -6511697 : Theme.ACCENT_SOFT,
               0.75F,
               false
            );
            if (hover) {
               this.hots.add(new CrystalBuilderScreen.Hot(x1, Math.max(this.gy1, y1), x2, Math.min(this.gy2, y2), () -> {
                  if (this.pickCore) {
                     this.core = s;
                  } else {
                     this.frame = s;
                     this.pickCore = true;
                  }

                  this.rebuildMix();
               }));
            }
         }
      }

      ctx.disableScissor();
      if (max > 0.0F) {
         int trackH = this.gy2 - this.gy1;
         int thumbH = Math.max(14, Math.round(trackH * trackH / (trackH + max)));
         int thumbY = this.gy1 + Math.round((trackH - thumbH) * (this.scroll / max));
         ctx.fill(this.gx2 - 2, thumbY, this.gx2, thumbY + thumbH, -11117456);
      }
   }

   private int badge(GuiGraphics ctx, int x, int y, String text, int color) {
      int w = this.font.width(text) + 5;
      Theme.round(ctx, x, y, x + w, y + 10, color);
      ctx.drawString(this.font, text, x + 3, y + 1, -1, false);
      return x + w + 2;
   }

   private void renderResult(GuiGraphics ctx, int mx, int my, float time) {
      int rx1 = this.gx2 + 10;
      int rx2 = this.px + this.pw - 12;
      int y1 = this.py + 28 + 7;
      int y2 = this.gy2;
      Theme.round(ctx, rx1, y1, rx2, y2, Theme.CARD);
      Theme.label(ctx, this.font, Lang.t("YOUR MIX", "DEIN MIX"), rx1 + 8, y1 + 7, -920842);
      int pvY1 = y1 + 22;
      int pvY2 = Math.max(pvY1 + 60, y2 - 92);
      ctx.fillGradient(rx1 + 6, pvY1, rx2 - 6, pvY2, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
      if (this.mix != null) {
         ctx.enableScissor(rx1 + 6, pvY1, rx2 - 6, pvY2);
         StylePreviews.crystalTexture(ctx, MIX_TEX, rx1 + 6, pvY1, rx2 - rx1 - 12, pvY2 - pvY1, time, 1.0F);
         ctx.disableScissor();
      } else {
         String none = Lang.t("Could not read this crystal", "Dieser Crystal lässt sich nicht lesen");
         Theme.smallText(
            ctx, this.font, none, (rx1 + rx2) / 2.0F - this.font.width(none) * 0.375F, (pvY1 + pvY2) / 2.0F, -10525067, 0.75F, false
         );
      }

      int y = pvY2 + 6;
      this.line(ctx, rx1 + 8, y, rx2 - 8, Lang.t("Frame & glass: ", "Rahmen & Glas: ") + name(this.frame), !this.pickCore, () -> this.pickCore = false, mx, my);
      y += 13;
      this.line(ctx, rx1 + 8, y, rx2 - 8, Lang.t("Core: ", "Kern: ") + name(this.core), this.pickCore, () -> this.pickCore = true, mx, my);
      y += 16;
      Theme.smallText(ctx, this.font, Lang.t("Hotbar icon from", "Hotbar-Bild von"), rx1 + 8, y + 4, -6511697, 0.75F, false);
      int ix = rx1 + 8 + Math.round(this.font.width(Lang.t("Hotbar icon from", "Hotbar-Bild von")) * 0.75F) + 6;
      String a = Lang.t("Frame", "Rahmen");
      String b = Lang.t("Core", "Kern");
      int aw = this.font.width(a) + 12;
      int bw = this.font.width(b) + 12;
      this.segment(ctx, ix, y, aw, a, this.iconFromFrame, mx, my, () -> this.iconFromFrame = true);
      this.segment(ctx, ix + aw + 3, y, bw, b, !this.iconFromFrame, mx, my, () -> this.iconFromFrame = false);
      String save = Lang.t("Save & put on", "Speichern & anziehen");
      int saveW = Math.min(rx2 - rx1 - 16, this.font.width(save) + 24);
      this.button(ctx, (rx1 + rx2) / 2 - saveW / 2, y2 - 24, saveW, 16, save, true, mx, my, this::save);
   }

   private void line(GuiGraphics ctx, int x1, int y, int x2, String text, boolean active, Runnable action, int mx, int my) {
      boolean hover = mx >= x1 && mx < x2 && my >= y - 1 && my < y + 11;
      if (active) {
         ctx.fill(x1 - 4, y, x1 - 2, y + 9, Theme.ACCENT_A);
      }

      String shown = Theme.ellipsize(this.font, text, x2 - x1);
      ctx.drawString(this.font, shown, x1, y + 1, active ? -920842 : (hover ? -920842 : -6511697), false);
      this.hots.add(new CrystalBuilderScreen.Hot(x1 - 4, y - 1, x2, y + 11, action));
   }

   private void segment(GuiGraphics ctx, int x, int y, int w, String label, boolean active, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
      Theme.round(
         ctx, x, y, x + w, y + 16, active ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
      );
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 4, active ? -1 : (hover ? -920842 : -6511697), active);
      this.hots.add(new CrystalBuilderScreen.Hot(x, y, x + w, y + 16, action));
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      String shown = Theme.ellipsize(this.font, label, w - 6);
      ctx.drawString(
         this.font, shown, x + (w - this.font.width(shown)) / 2, y + (h - 8) / 2, accent ? -1 : (hover ? -920842 : -6511697), accent
      );
      this.hots.add(new CrystalBuilderScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (CrystalBuilderScreen.Hot h : this.hots) {
            if (click.x() >= h.x1() && click.x() < h.x2() && click.y() >= h.y1() && click.y() < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               if (this.search.isFocused()) {
                  this.search.setFocused(false);
                  this.setFocused(null);
               }

               h.action().run();
               return true;
            }
         }

         if (click.x() >= this.px && click.x() < this.px + this.pw && click.y() >= this.py && click.y() < this.py + 28) {
            this.startMove(click.x(), click.y());
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX >= this.gx1 && mouseX < this.gx2 && mouseY >= this.gy1 && mouseY < this.gy2) {
         this.scrollTarget -= (float)vertical * 71.0F * 0.7F;
         return true;
      } else {
         return super.mouseScrolledScaled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   void mixForTest(StyleCatalog.Style frameStyle, StyleCatalog.Style coreStyle) {
      this.frame = frameStyle;
      this.core = coreStyle;
      this.pickCore = true;
      this.rebuildMix();
   }

   void saveForTest() {
      this.save();
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
