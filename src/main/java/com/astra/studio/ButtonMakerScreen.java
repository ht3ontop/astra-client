package com.astra.studio;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Help;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.StudioText;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

public class ButtonMakerScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int BOTTOM = 30;
   private static final String[] TEX_NAMES = new String[]{"normal", "hover", "disabled", "track", "handle", "handle_hover"};
   private static final Identifier[] TEX = new Identifier[TEX_NAMES.length];
   private static final int[] PALETTE;
   private final Screen parent;
   private ButtonMaker.Design design;
   private int target;
   private boolean texDirty = true;
   private boolean helpOpen;
   private String message;
   private boolean messageError;
   private long messageUntil;
   private EditBox nameField;
   private final List<ButtonMakerScreen.Hot> hots = new ArrayList<>();
   private ButtonMakerScreen.Drag drag;
   private int mx;
   private int my;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int cx1;
   private int cx2;
   private int clipY1;
   private int clipY2;
   private int vx1;
   private int vx2;
   private float scroll;
   private float scrollTarget;
   /** Smooth scrolling at the same speed as the rest of Astra, at any frame rate. */
   private final long[] glideClock = new long[1];

   private float contentH;
   private boolean inContent;
   String savedForTest;

   public ButtonMakerScreen(Screen parent) {
      super(Component.literal("Astra - GUI-Maker"));
      this.parent = parent;
      this.design = ButtonMaker.last();
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(460, this.vw - 16);
      this.ph = Math.min(320, this.vh - 16);
      int[] pos = this.windowPos("buttonmaker", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      int split = this.px + Math.round(this.pw * 0.48F);
      this.cx1 = this.px + 14;
      this.cx2 = split - 8;
      this.vx1 = split + 4;
      this.vx2 = this.px + this.pw - 12;
      this.clipY1 = this.py + 28 + 2;
      this.clipY2 = this.py + this.ph - 30 - 4;
      String old = this.nameField != null ? this.nameField.getValue() : Lang.t("My buttons", "Meine Knöpfe");
      this.nameField = new EditBox(this.font, this.cx1 + 30, this.py + this.ph - 22, 100, 14, Component.literal("Name"));
      this.nameField.setMaxLength(32);
      this.nameField.setValue(old);
      this.addRenderableWidget(this.nameField);
   }

   private void rebuildTextures() {
      this.texDirty = false;
      int[][] imgs = new int[][]{
         ButtonMaker.button(this.design, 0),
         ButtonMaker.button(this.design, 1),
         ButtonMaker.button(this.design, 2),
         ButtonMaker.sliderTrack(this.design, false),
         ButtonMaker.sliderHandle(this.design, false),
         ButtonMaker.sliderHandle(this.design, true)
      };

      for (int i = 0; i < imgs.length; i++) {
         int w = i >= 4 ? 16 : 400;
         int h = 40;
         NativeImage ni = new NativeImage(w, h, false);
         int[] pix = imgs[i];

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               ni.setPixel(x, y, pix[y * w + x]);
            }
         }

         this.minecraft.getTextureManager().register(TEX[i], Compat.previewTexture("button maker", ni));
      }
   }

   private void changed() {
      this.texDirty = true;
   }

   private void save() {
      String name = this.nameField.getValue().strip();
      if (name.isEmpty()) {
         name = Lang.t("My buttons", "Meine Knöpfe");
      }

      try {
         Map<String, byte[]> files = ButtonMaker.files(this.design);
         PackImporter.Imported imp = PackImporter.importFiles(StyleCatalog.Category.GUI, name, files);
         ButtonMaker.remember(this.design);
         this.minecraft.getResourcePackRepository().reload();
         StyleSwitcher.applySelection(this.minecraft, Map.of(StyleCatalog.Category.GUI, PackImporter.packNameOf(imp)));
         this.savedForTest = PackImporter.packNameOf(imp);
         this.show(Lang.t("Saved and put on! You find it under GUI & Buttons.", "Gespeichert und an! Du findest ihn bei GUI & Knöpfe."), false);
      } catch (Exception var4) {
         this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + var4.getMessage(), true);
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 7000L;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.mx = mx;
      this.my = my;
      this.hots.clear();
      if (this.texDirty) {
         this.rebuildTextures();
      }

      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * com.astra.gui.Glide.frame(this.glideClock);
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      Theme.gradientText(ctx, this.font, Lang.t("GUI maker", "GUI-Maker"), tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String back = Lang.t("Back", "Zurück");
      int bw = this.font.width(back) + 14;
      this.button(ctx, this.px + this.pw - 10 - bw, this.py + 7, bw, 14, back, false, this::onClose);
      this.button(ctx, this.px + this.pw - 10 - bw - 18, this.py + 7, 14, 14, "?", this.helpOpen, () -> this.helpOpen = !this.helpOpen);
      this.drawPreview(ctx);
      ctx.enableScissor(this.px + 2, this.clipY1, this.cx2 + 6, this.clipY2);
      int y = this.clipY1 + 6 - Math.round(this.scroll);
      this.inContent = true;

      try {
         y = this.drawControls(ctx, y);
      } finally {
         this.inContent = false;
      }

      this.contentH = y + Math.round(this.scroll) - this.clipY1;
      ctx.disableScissor();
      float maxScroll = Math.max(0.0F, this.contentH - (this.clipY2 - this.clipY1) + 6.0F);
      this.scrollTarget = Math.max(0.0F, Math.min(maxScroll, this.scrollTarget));
      if (maxScroll > 0.0F) {
         int track = this.clipY2 - this.clipY1 - 8;
         int bar = Math.max(16, Math.round(track * (this.clipY2 - this.clipY1) / (this.contentH + 6.0F)));
         int by = this.clipY1 + 4 + Math.round((track - bar) * (this.scroll / maxScroll));
         ctx.fill(this.cx2 + 3, by, this.cx2 + 5, by + bar, Theme.withAlpha(-1, 0.25F));
      }

      this.drawBottom(ctx);
      this.renderWidgets(ctx, mx, my, delta);
   }

   private void drawPreview(GuiGraphics ctx) {
      int y1 = this.clipY1 + 4;
      int y2 = this.clipY2;
      ctx.fillGradient(this.vx1, y1, this.vx2, y2, -14998733, -16052972);
      ctx.fill(this.vx1, y1, this.vx2, y2, 805306368);
      Theme.smallText(
         ctx, this.font, Lang.t("Preview - move the mouse over it", "Vorschau - Maus drüber halten"), this.vx1 + 6, y1 + 5, -1056964609, 0.75F, true
      );
      int w = Math.min(200, this.vx2 - this.vx1 - 16);
      int x = (this.vx1 + this.vx2 - w) / 2;
      int y = y1 + 22;
      int border = ButtonMaker.border(this.design);
      y = this.previewButton(ctx, x, y, w, Lang.t("Back to Game", "Zurück zum Spiel"), true) + 4;
      int half = (w - 4) / 2;
      this.previewButton(ctx, x, y, half, Lang.t("Advancements", "Fortschritte"), true);
      y = this.previewButton(ctx, x + w - half, y, half, Lang.t("Statistics", "Statistiken"), true) + 4;
      y = this.previewButton(ctx, x, y, w, Lang.t("Options...", "Optionen ..."), true) + 4;
      y = this.previewButton(ctx, x, y, w, Lang.t("Open to LAN", "Im LAN öffnen"), false) + 10;
      if (y + 20 <= y2 - 4) {
         this.nine(ctx, TEX[3], 400, x, y, w, border);
         float k = 0.5F + 0.5F * (float)Math.sin(Util.getMillis() / 900.0);
         boolean hover = this.inside(x, y, x + w, y + 20);
         int hx = x + Math.round((w - 8) * k);
         ctx.blit(RenderPipelines.GUI_TEXTURED, TEX[hover ? 5 : 4], hx, y, 0.0F, 0.0F, 8, 20, 16, 40, 16, 40);
         String text = Lang.t("Music: ", "Musik: ") + Math.round(k * 100.0F) + "%";
         int ty = y + 6;
         StudioText.plain(() -> ctx.drawString(this.font, text, x + (w - this.font.width(text)) / 2, ty, -1, true));
      }
   }

   private int previewButton(GuiGraphics ctx, int x, int y, int w, String text, boolean active) {
      boolean hover = active && this.inside(x, y, x + w, y + 20);
      this.nine(ctx, TEX[!active ? 2 : (hover ? 1 : 0)], 400, x, y, w, ButtonMaker.border(this.design));
      StudioText.plain(() -> {
         String shown = Theme.ellipsize(this.font, text, w - 8);
         ctx.drawString(this.font, shown, x + (w - this.font.width(shown)) / 2, y + 6, active ? -1 : -6250336, true);
      });
      return y + 20;
   }

   private void nine(GuiGraphics ctx, Identifier tex, int texW, int x, int y, int w, int border) {
      int s = 2;
      int texH = 40;
      int bt = border * s;
      border = Math.min(border, w / 2);
      bt = Math.min(bt, texW / 2);
      ctx.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, border, 20, bt, texH, texW, texH);
      ctx.blit(RenderPipelines.GUI_TEXTURED, tex, x + w - border, y, texW - bt, 0.0F, border, 20, bt, texH, texW, texH);
      if (w > 2 * border) {
         ctx.blit(RenderPipelines.GUI_TEXTURED, tex, x + border, y, bt, 0.0F, w - 2 * border, 20, texW - 2 * bt, texH, texW, texH);
      }
   }

   private int drawControls(GuiGraphics ctx, int y) {
      if (this.helpOpen) {
         y = this.help(ctx, y);
      }

      y = this.label(ctx, Lang.t("TEMPLATES", "VORLAGEN"), y);
      int sx = this.cx1;

      for (ButtonMaker.Preset p : ButtonMaker.PRESETS) {
         String text = Lang.t(p.en(), p.de());
         int cw = this.font.width(text) + 16;
         if (sx + cw > this.cx2) {
            sx = this.cx1;
            y += 18;
         }

         int sw = p.design().top;
         this.chip(ctx, sx, y, cw, text, false, () -> {
            this.design = p.design().copy();
            this.changed();
         });
         ctx.fill(sx + 3, y + 5, sx + 7, y + 10, 0xFF000000 | sw);
         sx += cw + 4;
      }

      y += 22;
      y = this.label(ctx, Lang.t("SHAPE", "FORM"), y);
      y = this.seg(
         ctx,
         y,
         new String[]{Lang.t("Square", "Eckig"), Lang.t("Round", "Rund"), Lang.t("Pill", "Pille"), Lang.t("Cut", "Schräg")},
         this.design.shape,
         i -> this.design.shape = i
      );
      y = this.label(ctx, Lang.t("FRAME", "RAND"), y);
      y = this.seg(
         ctx,
         y,
         new String[]{Lang.t("None", "Kein"), Lang.t("Thin", "Dünn"), Lang.t("Thick", "Dick")},
         this.design.borderWidth,
         i -> this.design.borderWidth = i
      );
      y = this.label(ctx, Lang.t("COLORS", "FARBEN"), y);
      y = this.seg(
         ctx,
         y,
         new String[]{Lang.t("Top", "Oben"), Lang.t("Bottom", "Unten"), Lang.t("Frame", "Rand"), Lang.t("Mouse", "Maus")},
         this.target,
         i -> this.target = i
      );
      int current = this.colorOf(this.target);
      int fx = this.cx1;
      int size = 13;

      for (int c : PALETTE) {
         if (fx + size > this.cx2) {
            fx = this.cx1;
            y += size + 3;
         }

         boolean on = current == c;
         boolean hover = this.inside(fx, y, fx + size, y + size);
         Theme.round(ctx, fx + 1, y + 1, fx + size - 1, y + size - 1, 0xFF000000 | c);
         if (on || hover) {
            Theme.outline(ctx, fx, y, fx + size, y + size, on ? -1 : -2130706433);
         }

         this.hot(fx, y, fx + size, y + size, () -> {
            this.setColor(this.target, c);
            this.changed();
         });
         fx += size + 3;
      }

      y += size + 6;
      if (this.target == 3) {
         y = this.toggle(ctx, y, Lang.t("Automatic (brighter frame)", "Automatisch (hellerer Rand)"), this.design.hoverBorder < 0, v -> {
            this.design.hoverBorder = v ? -1 : ButtonMaker.mix(this.design.border, 16777215, 0.55F);
            this.changed();
         });
      }

      float[] hsb = Color.RGBtoHSB(current >> 16 & 0xFF, current >> 8 & 0xFF, current & 0xFF, null);
      y = this.slider(ctx, y, Lang.t("Color", "Farbton"), hsb[0], v -> this.setHsb(v, hsb[1], hsb[2]), true);
      y = this.slider(ctx, y, Lang.t("Strength", "Stärke"), hsb[1], v -> this.setHsb(hsb[0], v, hsb[2]), false);
      y = this.slider(ctx, y, Lang.t("Brightness", "Helligkeit"), hsb[2], v -> this.setHsb(hsb[0], hsb[1], v), false);
      y = this.label(ctx, Lang.t("EFFECTS", "EFFEKTE"), y);
      y = this.toggle(ctx, y, Lang.t("Shine (light top)", "Glanz (heller oben)"), this.design.shine, v -> {
         this.design.shine = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Glow (frame shines inward)", "Leuchten (Rand strahlt nach innen)"), this.design.glow, v -> {
         this.design.glow = v;
         this.changed();
      });
      y = this.slider(ctx, y, Lang.t("Opacity", "Deckkraft"), this.design.opacity, v -> this.design.opacity = Math.max(0.05F, v), false);
      return y + 4;
   }

   private int colorOf(int t) {
      return switch (t) {
         case 0 -> this.design.top;
         case 1 -> this.design.bottom;
         case 2 -> this.design.border;
         default -> this.design.hoverBorder >= 0 ? this.design.hoverBorder : ButtonMaker.mix(this.design.border, 16777215, 0.55F);
      };
   }

   private void setColor(int t, int c) {
      switch (t) {
         case 0:
            this.design.top = c;
            break;
         case 1:
            this.design.bottom = c;
            break;
         case 2:
            this.design.border = c;
            break;
         default:
            this.design.hoverBorder = c;
      }
   }

   private void setHsb(float h, float s, float b) {
      this.setColor(this.target, Color.HSBtoRGB(h, s, b) & 16777215);
      this.changed();
   }

   private int help(GuiGraphics ctx, int y) {
      String[] lines = Help.text("buttonmaker");
      int yy = y + 6;

      for (String l : lines) {
         yy = this.note(ctx, l, yy, -920842, false);
      }

      int h = yy - y + 2;
      Theme.round(ctx, this.cx1 - 4, y, this.cx2 + 2, y + h, Theme.withAlpha(Theme.ACCENT_A, 0.14F));
      yy = y + 6;

      for (String l : lines) {
         yy = this.note(ctx, l, yy, -920842, true);
      }

      return y + h + 8;
   }

   private void drawBottom(GuiGraphics ctx) {
      int y2 = this.py + this.ph - 22;
      ctx.fill(this.px + 8, y2 - 5, this.px + this.pw - 8, y2 - 4, Theme.withAlpha(-1, 0.06F));
      Theme.smallText(ctx, this.font, "Name", this.cx1, y2 + 4, -6511697, 0.75F, false);
      int saveW = 104;
      this.nameField.setX(this.cx1 + 26);
      this.nameField.setY(y2);
      this.nameField.setWidth(Math.max(60, this.px + this.pw - 14 - saveW - 6 - this.cx1 - 26));
      this.button(ctx, this.px + this.pw - 14 - saveW, y2, saveW, 14, Lang.t("Save & put on", "Speichern & an"), true, this::save);
      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, Math.round((this.pw - 24) / 0.75F));
         int my1 = this.py + this.ph - 30 - 12;
         ctx.fill(this.px + 6, my1 - 2, this.px + this.pw - 6, my1 + 9, -535817704);
         Theme.smallText(ctx, this.font, m, this.cx1, my1, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      }
   }

   private boolean inside(int x1, int y1, int x2, int y2) {
      return this.mx >= x1 && this.mx < x2 && this.my >= y1 && this.my < y2;
   }

   private void hot(int x1, int y1, int x2, int y2, Runnable action) {
      if (!this.inContent || y2 > this.clipY1 && y1 < this.clipY2) {
         this.hots.add(new ButtonMakerScreen.Hot(x1, y1, x2, y2, action));
      }
   }

   private int label(GuiGraphics ctx, String text, int y) {
      Theme.label(ctx, this.font, text, this.cx1, y + 2, Theme.ACCENT_SOFT);
      return y + 14;
   }

   private int note(GuiGraphics ctx, String text, int y, int color, boolean draw) {
      int maxW = Math.round((this.cx2 - this.cx1 - 4) / 0.75F);
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (this.font.width(test) > maxW && !line.isEmpty()) {
            if (draw) {
               Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, color, 0.75F, false);
            }

            y += 9;
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(test);
         }
      }

      if (!line.isEmpty()) {
         if (draw) {
            Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, color, 0.75F, false);
         }

         y += 9;
      }

      return y + 4;
   }

   private void chip(GuiGraphics ctx, int x, int y, int w, String text, boolean on, Runnable action) {
      boolean hover = this.inside(x, y, x + w, y + 15);
      Theme.round(ctx, x, y, x + w, y + 15, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.2F) : (hover ? Theme.CARD_HOVER : Theme.CARD));
      String t = Theme.ellipsize(this.font, text, w - 12);
      ctx.drawString(this.font, t, x + 10, y + 4, on ? -1 : (hover ? -920842 : -6511697), false);
      this.hot(x, y, x + w, y + 15, action);
   }

   private int seg(GuiGraphics ctx, int y, String[] labels, int active, IntConsumer pick) {
      int w = this.cx2 - this.cx1;
      int bw = (w - (labels.length - 1) * 3) / labels.length;

      for (int i = 0; i < labels.length; i++) {
         int x = this.cx1 + i * (bw + 3);
         boolean on = i == active;
         boolean hover = this.inside(x, y, x + bw, y + 14);
         Theme.round(
            ctx, x, y, x + bw, y + 14, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
         );
         String t = Theme.ellipsize(this.font, labels[i], Math.round((bw - 4) / 0.75F));
         Theme.smallText(ctx, this.font, t, x + (bw - this.font.width(t) * 0.75F) / 2.0F, y + 4, on ? -1 : -6511697, 0.75F, false);
         int idx = i;
         this.hot(x, y, x + bw, y + 14, () -> {
            pick.accept(idx);
            this.changed();
         });
      }

      return y + 20;
   }

   private int slider(GuiGraphics ctx, int y, String label, float value, Consumer<Float> set, boolean rainbow) {
      Theme.smallText(ctx, this.font, label, this.cx1, y + 1, -6511697, 0.75F, false);
      String v = Math.round(value * 100.0F) + " %";
      if (!rainbow) {
         Theme.smallText(ctx, this.font, v, this.cx2 - this.font.width(v) * 0.75F, y + 1, -10525067, 0.75F, false);
      }

      int ty = y + 11;
      float k = Math.max(0.0F, Math.min(1.0F, value));
      if (rainbow) {
         for (int x = this.cx1; x < this.cx2; x++) {
            ctx.fill(x, ty, x + 1, ty + 3, 0xFF000000 | Color.HSBtoRGB((float)(x - this.cx1) / (this.cx2 - this.cx1), 0.85F, 1.0F));
         }
      } else {
         ctx.fill(this.cx1, ty, this.cx2, ty + 3, Theme.withAlpha(-1, 0.12F));
         int kx = this.cx1 + Math.round((this.cx2 - this.cx1) * k);
         Theme.hGradient(ctx, this.cx1, ty, Math.max(this.cx1 + 1, kx), ty + 3, Theme.ACCENT_A, Theme.ACCENT_B);
      }

      int kx = this.cx1 + Math.round((this.cx2 - this.cx1) * k);
      boolean hover = this.inside(this.cx1 - 2, ty - 4, this.cx2 + 2, ty + 7);
      ctx.fill(kx - 2, ty - 3, kx + 2, ty + 6, hover ? -1 : -1776404);
      this.hot(this.cx1 - 2, ty - 4, this.cx2 + 2, ty + 7, () -> this.drag = new ButtonMakerScreen.Drag(this.cx1, this.cx2, 0.0F, 1.0F, val -> {
         set.accept(val);
         this.changed();
      }));
      return y + 20;
   }

   private int toggle(GuiGraphics ctx, int y, String label, boolean value, Consumer<Boolean> set) {
      boolean hover = this.inside(this.cx1, y, this.cx2, y + 14);
      Theme.smallText(ctx, this.font, label, this.cx1, y + 4, hover ? -920842 : -6511697, 0.75F, false);
      int sx2 = this.cx2;
      int sx1 = sx2 - 20;
      int sy = y + 2;
      Theme.round(ctx, sx1, sy, sx2, sy + 10, value ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F) : Theme.withAlpha(-1, 0.14F));
      int knob = value ? sx2 - 9 : sx1 + 1;
      Theme.round(ctx, knob, sy + 1, knob + 8, sy + 9, -1);
      this.hot(this.cx1, y, this.cx2, y + 14, () -> set.accept(!value));
      return y + 17;
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, Runnable action) {
      boolean hover = this.inside(x, y, x + w, y + h);
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      String shown = Theme.ellipsize(this.font, label, Math.round((w - 6) / 0.75F));
      Theme.smallText(
         ctx,
         this.font,
         shown,
         x + (w - this.font.width(shown) * 0.75F) / 2.0F,
         y + (h - 6) / 2.0F,
         accent ? -1 : (hover ? -920842 : -6511697),
         0.75F,
         false
      );
      this.hot(x, y, x + w, y + h, action);
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         double x = click.x();
         double y = click.y();
         if (this.nameField.isMouseOver(x, y)) {
            return super.mouseClickedScaled(click, doubled);
         }

         this.nameField.setFocused(false);

         for (int i = this.hots.size() - 1; i >= 0; i--) {
            ButtonMakerScreen.Hot h = this.hots.get(i);
            if (x >= h.x1() && x < h.x2() && y >= h.y1() && y < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               if (this.drag != null) {
                  this.dragTo(x);
               }

               return true;
            }
         }

         if (x >= this.px && x < this.px + this.pw && y >= this.py && y < this.py + 28) {
            this.startMove(x, y);
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   private void dragTo(double x) {
      ButtonMakerScreen.Drag d = this.drag;
      float k = (float)Math.max(0.0, Math.min(1.0, (x - d.x1()) / Math.max(1, d.x2() - d.x1())));
      d.set().accept(d.min() + k * (d.max() - d.min()));
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.drag != null) {
         this.dragTo(click.x());
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      if (this.drag != null) {
         this.drag = null;
         return true;
      } else {
         return super.mouseReleasedScaled(click);
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX >= this.px && mouseX < this.cx2 + 6 && mouseY >= this.clipY1 && mouseY < this.clipY2) {
         this.scrollTarget -= (float)vertical * 24.0F;
         return true;
      } else {
         return super.mouseScrolledScaled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public void onClose() {
      ButtonMaker.remember(this.design);
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      if (this.minecraft != null) {
         for (Identifier id : TEX) {
            this.minecraft.getTextureManager().release(id);
         }
      }

      super.removed();
   }

   void presetForTest(int i) {
      this.design = ButtonMaker.PRESETS.get(i).design().copy();
      this.changed();
   }

   void saveForTest(String name) {
      this.nameField.setValue(name);
      this.save();
   }

   static {
      for (int i = 0; i < TEX.length; i++) {
         TEX[i] = Identifier.fromNamespaceAndPath("astrax", "buttonmaker_" + TEX_NAMES[i]);
      }

      PALETTE = new int[]{
         16777215,
         13158608,
         7237240,
         2764100,
         1118488,
         0,
         16732011,
         16747050,
         16767605,
         9237956,
         2864250,
         5092095,
         1987792,
         10181887,
         5974968,
         16743368,
         16762077,
         3135976
      };
   }

   private record Drag(int x1, int x2, float min, float max, Consumer<Float> set) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
