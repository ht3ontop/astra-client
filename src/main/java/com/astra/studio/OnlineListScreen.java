package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.Friends;
import com.astra.studio.online.OnlineList;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class OnlineListScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int ROW_H = 12;
   private static final int CELL_MIN = 118;
   private static final int CELL_MAX = 186;
   private static final int GAP = 3;
   private static final int MAX_COLS = 5;
   private static final int MAX_ROWS = 16;
   private final Screen parent;
   private final List<OnlineListScreen.Hot> hots = new ArrayList<>();
   private List<OnlineList.Person> everyone = List.of();
   private long builtAt;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int page;
   private static final String[] STAR = new String[]{
      "....x....", "....x....", "...xxx...", "xxxxxxxxx", ".xxxxxxx.", "..xxxxx..", "..xxxxx..", ".xxx.xxx.", ".x.....x."
   };
   private static final String[] GEM = new String[]{
      ".........", "..xxxxx..", ".xxxxxxx.", "xxxxxxxxx", ".xxxxxxx.", "..xxxxx..", "...xxx...", "....x....", "........."
   };

   public OnlineListScreen(Screen parent) {
      super(Component.literal("Astra - Online"));
      this.parent = parent;
   }

   OnlineListScreen pageForTest(int page) {
      this.page = page;
      return this;
   }

   @Override
   protected void initScaled() {
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      OnlineList.refresh();
      long now = Util.getMillis();
      if (this.builtAt == 0L || now - this.builtAt > 250L) {
         this.builtAt = now;
         this.everyone = OnlineList.everyone(OnlineList.here());
      }

      List<OnlineList.Person> list = this.everyone;
      int cell = 118;

      for (OnlineList.Person p : this.everyone) {
         cell = Math.max(cell, this.width(p));
      }

      cell = Math.min(cell, 186);
      int fit = Math.max(1, Math.min(5, (this.vw - 20 - 24 + 3) / (cell + 3)));
      int maxRows = Math.max(3, Math.min(16, (this.vh - 20 - 94) / 12));
      int most = this.everyone.size();
      int cols = 1;

      while (cols < fit && (most + cols - 1) / cols > 6) {
         cols++;
      }

      int rows = Math.max(3, Math.min(maxRows, (most + cols - 1) / cols));
      int inner = cols * (cell + 3) - 3;
      this.pw = Math.min(this.vw - 10, Math.max(250, inner + 24));
      this.ph = 60 + rows * 12 + 34;
      this.px = (this.vw - this.pw) / 2;
      this.py = (this.vh - this.ph) / 2;
      int each = cols * rows;
      int pages = Math.max(1, (list.size() + each - 1) / each);
      this.page = Math.max(0, Math.min(this.page, pages - 1));
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(
         ctx, this.font, Lang.t("Who uses the mod?", "Wer benutzt die Mod?"), this.px + 16, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B
      );
      int barW = Math.min(this.pw - 24, 180);
      this.title(ctx, this.px + (this.pw - barW) / 2, this.py + 34, barW, "User", this.everyone.size());
      int shown = Math.min(each, list.size() - this.page * each);
      int used = Math.max(1, (shown + rows - 1) / rows);
      int ly = this.py + 59;
      int lx = this.px + (this.pw - (used * (cell + 3) - 3)) / 2;
      Theme.round(ctx, this.px + 8, ly - 4, this.px + this.pw - 8, ly + rows * 12 + 3, Theme.withAlpha(-16118766, 0.62F));
      OnlineList.load(list.subList(this.page * each, this.page * each + shown), list);

      for (int i = 0; i < shown; i++) {
         this.entry(ctx, list.get(this.page * each + i), lx + i / rows * (cell + 3), ly + i % rows * 12, cell);
      }

      if (list.isEmpty()) {
         String none = OnlineList.loading() ? Lang.t("Loading...", "Lädt ...") : Lang.t("Nobody here right now.", "Hier ist gerade niemand.");
         ctx.drawString(this.font, none, this.px + (this.pw - this.font.width(none)) / 2, ly + rows * 12 / 2 - 4, -6511697, false);
      }

      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 5, this.px + this.pw - 8, fy - 4, Theme.withAlpha(-1, 0.06F));
      String back = Lang.t("Back", "Zurück");
      int backW = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, back, mx, my, this::onClose);
      int news = Friends.news();
      String mates = Lang.t("Friends", "Freunde") + (news > 0 ? " (" + news + ")" : "");
      int matesW = this.font.width(mates) + 16;
      this.button(ctx, this.px + this.pw - 14 - backW - matesW, fy, matesW, 16, mates, mx, my, () -> this.minecraft.setScreen(new FriendsScreen(this)));
      int left = this.px + 14;
      int right = this.px + this.pw - 24 - backW - matesW;
      if (pages > 1) {
         String num = this.page + 1 + " / " + pages;
         int w = this.font.width(num) + 12;
         this.button(ctx, left - 4, fy, 16, 16, "<", mx, my, () -> this.page--);
         ctx.drawString(this.font, num, left + 12 + 6, fy + 4, -6511697, false);
         this.button(ctx, left + 12 + w, fy, 16, 16, ">", mx, my, () -> this.page++);
         left += 12 + w + 24;
      }

      if (OnlineList.failed()) {
         String text = Lang.t("The list could not be loaded.", "Die Liste konnte nicht geladen werden.");
         Theme.smallText(
            ctx, this.font, Theme.ellipsize(this.font, text, Math.round((right - left) / 0.75F)), left, fy + 5, -680437, 0.75F, false
         );
      }
   }

   private static String name(OnlineList.Person p) {
      return p.name() == null ? "..." : (p.name().isEmpty() ? Lang.t("unknown name", "Name nicht gefunden") : p.name());
   }

   private int width(OnlineList.Person p) {
      return 14
         + (p.role() == null ? 0 : this.font.width(p.role().name()) + 5)
         + this.font.width(name(p))
         + 5
         + (OnlineList.tier(p) > 0 ? 10 : 0);
   }

   private void entry(GuiGraphics ctx, OnlineList.Person p, int x, int y, int w) {
      ctx.fill(x, y, x + w, y + 12 - 1, Theme.withAlpha(-1, p.you() ? 0.16F : 0.07F));
      Identifier skin = p.skin().body().texturePath();
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, x + 2, y + 1, 8.0F, 8.0F, 9, 9, 8, 8, 64, 64, -1);
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, x + 2, y + 1, 40.0F, 8.0F, 9, 9, 8, 8, 64, 64, -1);
      int tx = x + 14;
      int end = x + w - 3;
      if (p.role() != null) {
         String role = Theme.ellipsize(this.font, p.role().name(), w / 2);
         int c1 = p.role().color();
         int c2 = p.role().color2();
         if (c1 == c2) {
            ctx.drawString(this.font, role, tx, y + 2, c1, true);
         } else {
            Theme.gradientText(ctx, this.font, role, tx, y + 2, c1, c2);
         }

         tx += this.font.width(role) + 5;
      }

      int tier = OnlineList.tier(p);
      if (tier > 0) {
         tierSign(ctx, tier == 2, tx, y + 2);
         tx += 10;
      }

      ctx.drawString(
         this.font, Theme.ellipsize(this.font, name(p), end - tx), tx, y + 2, p.name() != null && !p.name().isEmpty() ? -920842 : -6511697, true
      );
   }

   private static void tierSign(GuiGraphics ctx, boolean gem, int x, int y) {
      String[] pic = gem ? GEM : STAR;
      int top = gem ? -4655873 : -6006;
      int low = gem ? -11891457 : -1007592;
      float shine = (float)(Util.getMillis() % 2600L) / 2600.0F * 40.0F - 6.0F;

      for (int j = 0; j < 9; j++) {
         for (int i = 0; i < 9; i++) {
            if (pic[j].charAt(i) == 'x') {
               int c = Theme.lerpColor(top, low, gem && j == 3 ? 0.15F : j / 8.0F);
               if (Math.abs(i + j - shine) < 1.6F) {
                  c = -1;
               }

               ctx.fill(x + i, y - 1 + j, x + i + 1, y + j, c);
            }
         }
      }
   }

   private void title(GuiGraphics ctx, int x, int y, int w, String label, int count) {
      Theme.round(ctx, x, y, x + w, y + 18, Theme.ITEM_SELECTED);
      Theme.accentOutline(ctx, x, y, x + w, y + 18, 0.9F);
      String num = String.valueOf(count);
      float sc = 0.75F;
      int lx = x + (w - this.font.width(label) - 5 - Math.round(this.font.width(num) * sc)) / 2;
      ctx.drawString(this.font, label, lx, y + 5, -920842, false);
      Theme.smallText(ctx, this.font, num, lx + this.font.width(label) + 5, y + 6, -10493830, sc, false);
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      Theme.round(ctx, x, y, x + w, y + h, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, hover ? -920842 : -6511697, false);
      this.hots.add(new OnlineListScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (OnlineListScreen.Hot h : this.hots) {
            if (click.x() >= h.x1() && click.x() < h.x2() && click.y() >= h.y1() && click.y() < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      this.page = this.page - (int)Math.signum(vertical);
      return true;
   }

   public boolean keyPressed(KeyEvent input) {
      if (input.key() != 263 && input.key() != 262) {
         return super.keyPressed(input);
      } else {
         this.page = this.page + (input.key() == 263 ? -1 : 1);
         return true;
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
