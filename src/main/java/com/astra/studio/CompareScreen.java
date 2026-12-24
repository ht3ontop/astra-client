package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Help;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class CompareScreen extends ScaledScreen {
   private static final int HEAD = 28;
   private static final int PAD = 10;
   private final Screen parent;
   private final StyleCatalog.Category cat;
   private final Function<StyleCatalog.Category, String> chosen;
   private final BiConsumer<StyleCatalog.Category, String> pick;
   private final List<StyleCatalog.Style> list = new ArrayList<>();
   private final int[] side = new int[2];
   private int px;
   private int py;
   private int pw;
   private int ph;
   private String toast;
   private long toastUntil;
   private final List<CompareScreen.Hot> hots = new ArrayList<>();

   public CompareScreen(
      Screen parent,
      StyleCatalog.Category cat,
      StyleCatalog.Style a,
      StyleCatalog.Style b,
      Function<StyleCatalog.Category, String> chosen,
      BiConsumer<StyleCatalog.Category, String> pick
   ) {
      super(Component.literal(Lang.t("Compare", "Vergleichen")));
      this.parent = parent;
      this.cat = cat;
      this.chosen = chosen;
      this.pick = pick;
      this.list.add(null);

      for (StyleCatalog.Style s : StyleCatalog.of(cat)) {
         if (StudioClient.isAvailable(s) && !StyleArchive.isArchived(s)) {
            this.list.add(s);
         }
      }

      this.side[0] = this.indexOf(a == null ? "" : a.packName());
      if (b != null) {
         this.side[1] = this.indexOf(b.packName());
      } else {
         int current = this.indexOf(chosen.apply(cat));
         this.side[1] = current != this.side[0] ? current : (this.side[0] + 1) % this.list.size();
      }
   }

   private int indexOf(String packName) {
      for (int i = 1; i < this.list.size(); i++) {
         if (this.list.get(i).packName().equals(packName)) {
            return i;
         }
      }

      return 0;
   }

   private String nameOf(int i) {
      StyleCatalog.Style s = this.list.get(i);
      return s == null ? Lang.t("Standard (Minecraft)", "Standard (Minecraft)") : Lang.style(s);
   }

   private String packOf(int i) {
      StyleCatalog.Style s = this.list.get(i);
      return s == null ? "" : s.packName();
   }

   @Override
   protected void initScaled() {
      this.pw = Math.max(300, Math.min(this.vw - 16, 560));
      this.ph = Math.max(200, Math.min(this.vh - 16, 330));
      int[] pos = this.windowPos("compare", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      long now = Util.getMillis();
      float time = ModConfig.get().animations ? (float)(now % 3600000L) / 1000.0F : 1.2F;
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(
         ctx,
         this.font,
         "⇄ " + Lang.t("Compare", "Vergleichen") + " · " + Lang.category(this.cat),
         this.px + 14,
         this.py + 10,
         Theme.ACCENT_SOFT,
         Theme.ACCENT_B
      );
      int bx = this.px + this.pw - 10;
      bx = this.headButton(ctx, bx, "✕", mx, my, this::onClose);
      this.headButton(ctx, bx, "?", mx, my, () -> {
         this.toast = String.join(" ", Help.text("compare"));
         this.toastUntil = Util.getMillis() + 6000L;
      });
      int gap = 22;
      int paneW = (this.pw - 20 - gap) / 2;
      int top = this.py + 28 + 8;
      int bottom = this.py + this.ph - 10;
      String current = this.chosen.apply(this.cat);

      for (int s = 0; s < 2; s++) {
         int x1 = this.px + 10 + s * (paneW + gap);
         int x2 = x1 + paneW;
         int prevY2 = bottom - 44;
         boolean over = inside(mx, my, x1, top, x2, prevY2);
         Theme.round(ctx, x1, top, x2, prevY2, Theme.CARD);
         ctx.fillGradient(x1 + 3, top + 3, x2 - 3, prevY2 - 3, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
         ctx.enableScissor(x1 + 3, top + 3, x2 - 3, prevY2 - 3);
         StylePreviews.draw(
            ctx,
            this.cat,
            this.list.get(this.side[s]) == null ? null : this.packOf(this.side[s]),
            x1 + 3,
            top + 3,
            paneW - 6,
            prevY2 - top - 6,
            time,
            over ? 1.0F : 0.4F
         );
         ctx.disableScissor();
         boolean isChosen = this.packOf(this.side[s]).equals(current);
         if (isChosen) {
            Theme.accentOutline(ctx, x1, top, x2, prevY2, 1.0F);
         }

         int ny = prevY2 + 5;
         int sideIndex = s;
         this.arrow(ctx, x1, ny, "‹", mx, my, () -> this.step(sideIndex, -1));
         this.arrow(ctx, x2 - 16, ny, "›", mx, my, () -> this.step(sideIndex, 1));
         String name = Theme.ellipsize(this.font, this.nameOf(this.side[s]), paneW - 40);
         ctx.drawString(this.font, name, x1 + (paneW - this.font.width(name)) / 2, ny + 4, -920842, false);
         String count = this.side[s] + " / " + (this.list.size() - 1);
         if (this.side[s] == 0) {
            count = "-";
         }

         Theme.smallText(ctx, this.font, count, x1 + (paneW - this.font.width(count) * 0.7F) / 2.0F, ny + 13.5F, -10525067, 0.7F, false);
         int ty = bottom - 18;
         String label = isChosen ? "✔ " + Lang.t("Chosen", "Gewählt") : Lang.t("Take this one", "Den nehmen");
         boolean hb = inside(mx, my, x1, ty, x2, bottom);
         int bg = isChosen ? Theme.FIELD : Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hb ? 1.0F : 0.4F);
         Theme.round(ctx, x1, ty, x2, bottom, bg);
         ctx.drawString(this.font, label, x1 + (paneW - this.font.width(label)) / 2, ty + 5, isChosen ? Theme.ACCENT_SOFT : -1, false);
         if (!isChosen) {
            this.hots.add(new CompareScreen.Hot(x1, ty, x2, bottom, () -> this.take(sideIndex)));
         }
      }

      int cx = this.px + 10 + paneW + gap / 2;
      int cy = top + (bottom - 44 - top) / 2;
      Theme.round(ctx, cx - 9, cy - 7, cx + 9, cy + 7, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F));
      Theme.smallText(ctx, this.font, "VS", cx - this.font.width("VS") * 0.75F / 2.0F, cy - 3, -1, 0.75F, false);
      if (this.toast != null && now < this.toastUntil) {
         String t = Theme.ellipsize(this.font, this.toast, this.pw - 40);
         int tw = this.font.width(t) + 14;
         int tx = this.px + (this.pw - tw) / 2;
         int ty = this.py + 28 + 2;
         Theme.round(ctx, tx, ty, tx + tw, ty + 14, -267382248);
         ctx.drawString(this.font, t, tx + 7, ty + 3, -920842, false);
      }
   }

   private void step(int s, int dir) {
      int n = this.list.size();
      this.side[s] = ((this.side[s] + dir) % n + n) % n;
   }

   private void take(int s) {
      this.pick.accept(this.cat, this.packOf(this.side[s]));
      this.toast = "✔ " + this.nameOf(this.side[s]) + Lang.t(" - loads when you close the menu", " - lädt beim Schließen des Menüs");
      this.toastUntil = Util.getMillis() + 3500L;
   }

   private void arrow(GuiGraphics ctx, int x, int y, String label, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + 16, y + 16);
      Theme.round(ctx, x, y, x + 16, y + 16, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x + (16 - this.font.width(label)) / 2, y + 4, hover ? -920842 : -6511697, false);
      this.hots.add(new CompareScreen.Hot(x, y, x + 16, y + 16, action));
   }

   private int headButton(GuiGraphics ctx, int right, String label, int mx, int my, Runnable action) {
      int w = this.font.width(label) + 10;
      int x1 = right - w;
      int y1 = this.py + 7;
      int y2 = y1 + 14;
      boolean hover = inside(mx, my, x1, y1, right, y2);
      Theme.round(ctx, x1, y1, right, y2, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x1 + 5, y1 + 3, hover ? -920842 : -6511697, false);
      this.hots.add(new CompareScreen.Hot(x1, y1, right, y2, action));
      return x1 - 4;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (CompareScreen.Hot h : List.copyOf(this.hots)) {
            if (inside(click.x(), click.y(), h.x1(), h.y1(), h.x2(), h.y2())) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         if (inside(click.x(), click.y(), this.px, this.py, this.px + this.pw, this.py + 28)) {
            this.startMove(click.x(), click.y());
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (vertical == 0.0) {
         return false;
      } else {
         this.step(mouseX < this.px + this.pw / 2.0 ? 0 : 1, vertical > 0.0 ? -1 : 1);
         return true;
      }
   }

   public boolean keyPressed(KeyEvent input) {
      int key = input.key();
      if (key != 263 && key != 262) {
         return super.keyPressed(input);
      } else {
         this.step(input.hasShiftDown() ? 0 : 1, key == 263 ? -1 : 1);
         return true;
      }
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }

   void stepForTest(int s, int dir) {
      this.step(s, dir);
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
