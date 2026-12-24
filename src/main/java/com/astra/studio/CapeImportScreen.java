package com.astra.studio;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.CustomCapes;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class CapeImportScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int ROW = 20;
   private final Screen parent;
   private final List<CapeImportScreen.Hot> hots = new ArrayList<>();
   private String message;
   private boolean messageError;
   private long messageUntil;
   private String confirmDelete;
   private Cosmetics.Def hovered;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int lx1;
   private int lx2;
   private int rx1;
   private int rx2;
   private int by1;
   private int by2;
   private float scroll;
   private final com.astra.gui.Glide glide = new com.astra.gui.Glide();


   public CapeImportScreen(Screen parent) {
      super(Component.literal("Astra - Capes"));
      this.parent = parent;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 580);
      this.ph = Math.min(this.vh - 10, 330);
      int[] pos = this.windowPos("capes", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.lx1 = this.px + 12;
      this.lx2 = this.px + Math.round(this.pw * 0.52F) - 6;
      this.rx1 = this.lx2 + 12;
      this.rx2 = this.px + this.pw - 12;
      this.by1 = this.py + 28 + 8;
      this.by2 = this.py + this.ph - 30;
   }

   @Override
   protected void onWindowMoved() {
      this.initScaled();
   }

   private void importFiles(List<Path> paths) {
      List<Cosmetics.Def> added = CustomCapes.importFiles(paths);
      if (added.isEmpty()) {
         this.show(Lang.t("Only .png or .jpg images work.", "Nur .png- oder .jpg-Bilder gehen."), true);
      } else {
         Cosmetics.Def first = added.get(0);
         if (!first.id().equals(Cosmetics.selectedId(Cosmetics.Slot.BACK))) {
            Cosmetics.toggle(first);
         }

         ModConfig.get().cosmeticsOn = true;
         ModConfig.get().saveCosmeticsOnly();
         this.show(
            added.size() == 1
               ? Lang.t("Cape imported and put on: ", "Cape importiert und angezogen: ") + first.label()
               : added.size() + Lang.t(" capes imported", " Capes importiert"),
            false
         );
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 6000L;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      this.hovered = null;
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      String title = Lang.t("+ Cape Import", "+ Cape-Import");
      Theme.gradientText(ctx, this.font, title, tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = Lang.t("Your own images as a cape - only you see it", "Eigene Bilder als Cape - nur du siehst es");
      int subX = tx + this.font.width(title) + 8;
      if (subX + this.font.width(sub) * 0.75F < this.px + this.pw - 16) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      this.renderList(ctx, mx, my);
      this.renderLeft(ctx, mx, my);
      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String back = Lang.t("Back", "Zurück");
      int backW = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, back, false, mx, my, this::onClose);
      String cos = "Cosmetics";
      int cosW = this.font.width(cos) + 16;
      this.button(ctx, this.px + this.pw - 16 - backW - cosW, fy, cosW, 16, cos, false, mx, my, () -> {
         CosmeticsScreen.setTabForTest(Cosmetics.Slot.BACK);
         this.minecraft.setScreen(new CosmeticsScreen(this));
      });
      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, (int)((this.pw - backW - cosW - 40) / 0.75F));
         Theme.smallText(ctx, this.font, m, this.px + 12, fy + 5, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      }
   }

   private void renderLeft(GuiGraphics ctx, int mx, int my) {
      int zy2 = this.by1 + 70;
      float t = (float)(Util.getMillis() % 2000L) / 2000.0F;
      Theme.round(ctx, this.lx1, this.by1, this.lx2, zy2, Theme.withAlpha(-15855594, 0.75F));
      Theme.outline(ctx, this.lx1, this.by1, this.lx2, zy2, Theme.accent(t));
      int cx = (this.lx1 + this.lx2) / 2;
      int ay = this.by1 + 10 + Math.round((float)Math.sin(t * Math.PI * 2.0) * 2.0F);
      ctx.fill(cx - 2, ay, cx + 2, ay + 12, Theme.ACCENT_SOFT);

      for (int i = 0; i < 6; i++) {
         ctx.fill(cx - 6 + i, ay + 8 + i, cx + 6 - i, ay + 9 + i, Theme.ACCENT_SOFT);
      }

      String drop = Lang.t("Drag your images (.png / .jpg) in here", "Zieh deine Bilder (.png / .jpg) hier rein");
      drop = Theme.ellipsize(this.font, drop, this.lx2 - this.lx1 - 8);
      ctx.drawString(this.font, drop, cx - this.font.width(drop) / 2, this.by1 + 34, -920842, false);
      String pick = Lang.t("Choose image…", "Bild auswählen…");
      int pickW = this.font.width(pick) + 16;
      this.button(
         ctx,
         cx - pickW / 2,
         this.by1 + 48,
         pickW,
         15,
         pick,
         true,
         mx,
         my,
         () -> FileDialogs.chooseImages(Lang.t("Choose cape image", "Cape-Bild wählen"), Lang.t("Images", "Bilder"), this::importFiles)
      );
      int ty = zy2 + 6;
      String[] tips = new String[]{
         Lang.t("Best: portrait image (10:16), e.g. 500 x 800.", "Am besten: Hochformat (10:16), z. B. 500 x 800."),
         Lang.t("Other images: the middle is used.", "Andere Bilder: die Mitte wird genommen."),
         Lang.t("Minecraft cape files (64 x 32) work too.", "Minecraft-Cape-Dateien (64 x 32) gehen auch.")
      };

      for (String tip : tips) {
         Theme.smallText(
            ctx, this.font, Theme.ellipsize(this.font, tip, Math.round((this.lx2 - this.lx1) / 0.7F)), this.lx1 + 2, ty, -10525067, 0.7F, false
         );
         ty += 9;
      }

      int vy1 = ty + 4;
      int vy2 = this.by2;
      if (vy2 - vy1 >= 40) {
         Theme.round(ctx, this.lx1, vy1, this.lx2, vy2, Theme.CARD);
         String id = this.hovered != null ? this.hovered.id() : Cosmetics.selectedId(Cosmetics.Slot.BACK);
         if (id.isEmpty() || !CustomCapes.isCustom(Cosmetics.byId(id))) {
            List<Cosmetics.Def> mine = CustomCapes.all();
            id = mine.isEmpty() ? "" : mine.get(0).id();
         }

         if (!id.isEmpty()) {
            float yaw = 200.0F + (float)Math.sin(Util.getMillis() / 1400.0) * 25.0F;
            ctx.enableScissor(this.lx1, vy1, this.lx2, vy2);
            StylePreviews.cosmeticPreview(ctx, this.lx1, vy1 + 2, this.lx2 - this.lx1, vy2 - vy1 - 4, id, yaw);
            ctx.disableScissor();
         } else {
            String none = Lang.t("Your cape will show up here", "Hier siehst du dein Cape");
            Theme.smallText(
               ctx,
               this.font,
               none,
               (this.lx1 + this.lx2 - this.font.width(none) * 0.75F) / 2.0F,
               (vy1 + vy2) / 2.0F - 3.0F,
               -10525067,
               0.75F,
               false
            );
         }
      }
   }

   private void renderList(GuiGraphics ctx, int mx, int my) {
      ctx.fill(this.rx1 - 7, this.by1, this.rx1 - 6, this.by2, Theme.withAlpha(-1, 0.08F));
      List<Cosmetics.Def> mine = CustomCapes.all();
      String head = Lang.t("YOUR CAPES", "DEINE CAPES");
      Theme.label(ctx, this.font, head, this.rx1, this.by1, -920842);
      Theme.smallText(
         ctx, this.font, String.valueOf(mine.size()), this.rx1 + this.font.width(head) + 12, this.by1 + 2, -10525067, 0.75F, false
      );
      int y1 = this.by1 + 14;
      int content = mine.size() * 23;
      this.scroll = Math.max(0.0F, Math.min((float)Math.max(0, content - (this.by2 - y1)), this.scroll));
      if (mine.isEmpty()) {
         Theme.smallText(ctx, this.font, Lang.t("No own capes yet.", "Noch keine eigenen Capes."), this.rx1 + 2, y1 + 4, -6511697, 0.75F, false);
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("They are saved and stay forever.", "Sie werden gespeichert und bleiben."),
            this.rx1 + 2,
            y1 + 13,
            -10525067,
            0.75F,
            false
         );
      } else {
         String worn = Cosmetics.selectedId(Cosmetics.Slot.BACK);
         ctx.enableScissor(this.rx1, y1, this.rx2, this.by2);
         // Smooth scrolling: the rows glide (the click areas are made from the same drawn place).
         int drawn = this.glide.follow(Math.round(this.scroll));

         for (int i = 0; i < mine.size(); i++) {
            Cosmetics.Def d = mine.get(i);
            int y = y1 + i * 23 - drawn;
            if (y + 20 >= y1 && y <= this.by2) {
               boolean on = d.id().equals(worn);
               boolean hover = inside(mx, my, this.rx1, Math.max(y, y1), this.rx2, Math.min(y + 20, this.by2));
               if (hover) {
                  this.hovered = d;
               }

               Theme.round(ctx, this.rx1, y, this.rx2, y + 20, on ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.CARD));
               if (on) {
                  Theme.accentOutline(ctx, this.rx1, y, this.rx2, y + 20, 0.9F);
               }

               boolean asking = d.id().equals(this.confirmDelete);
               int delW = asking ? Math.round(this.font.width(Lang.t("Delete?", "Löschen?")) * 0.75F) + 10 : 16;
               int delX = this.rx2 - 3 - delW;
               String wear = on ? Lang.t("✔ On", "✔ An") : Lang.t("Wear", "Anziehen");
               int wearW = Math.round(this.font.width(wear) * 0.75F) + 12;
               int wearX = delX - 4 - wearW;
               String name = Theme.ellipsize(this.font, d.label(), wearX - this.rx1 - 10);
               ctx.drawString(this.font, name, this.rx1 + 6, y + 6, !on && !hover ? -6511697 : -920842, false);
               boolean overWear = inside(mx, my, wearX, y + 3, wearX + wearW, y + 20 - 3);
               Theme.round(ctx, wearX, y + 3, wearX + wearW, y + 20 - 3, on ? Theme.ACCENT_A : (overWear ? Theme.CARD_HOVER : Theme.FIELD));
               Theme.smallText(ctx, this.font, wear, wearX + 6, y + 7, -1, 0.75F, false);
               if (y >= y1 - 20) {
                  this.hots.add(new CapeImportScreen.Hot(wearX, Math.max(y + 3, y1), wearX + wearW, Math.min(y + 20 - 3, this.by2), () -> {
                     ModConfig.get().cosmeticsOn = true;
                     Cosmetics.toggle(d);
                  }));
               }

               boolean overDel = inside(mx, my, delX, y + 3, delX + delW, y + 20 - 3);
               Theme.round(ctx, delX, y + 3, delX + delW, y + 20 - 3, asking ? (overDel ? -2078648 : -4705742) : (overDel ? -9753034 : Theme.FIELD));
               if (asking) {
                  Theme.smallText(ctx, this.font, Lang.t("Delete?", "Löschen?"), delX + 5, y + 7, -1, 0.75F, false);
               } else {
                  ctx.drawString(this.font, "×", delX + 5, y + 6, overDel ? -1 : -6511697, false);
               }

               if (y >= y1 - 20) {
                  this.hots.add(new CapeImportScreen.Hot(delX, Math.max(y + 3, y1), delX + delW, Math.min(y + 20 - 3, this.by2), () -> {
                     if (asking) {
                        this.confirmDelete = null;
                        String n = d.label();
                        CustomCapes.delete(d);
                        this.show(Lang.t("Deleted: ", "Gelöscht: ") + n, false);
                     } else {
                        this.confirmDelete = d.id();
                     }
                  }));
               }
            }
         }

         ctx.disableScissor();
      }
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      ctx.drawString(
         this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, accent ? -1 : (hover ? -920842 : -6511697), accent
      );
      this.hots.add(new CapeImportScreen.Hot(x, y, x + w, y + h, action));
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (CapeImportScreen.Hot h : this.hots) {
            if (inside(click.x(), click.y(), h.x1(), h.y1(), h.x2(), h.y2())) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         this.confirmDelete = null;
         if (inside(click.x(), click.y(), this.px, this.py, this.px + this.pw, this.py + 28)) {
            this.startMove(click.x(), click.y());
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (inside(mouseX, mouseY, this.rx1, this.by1, this.rx2, this.by2)) {
         this.scroll -= (float)vertical * 23.0F * 2.0F;
      }

      return true;
   }

   public void onFilesDrop(List<Path> paths) {
      this.importFiles(paths);
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   void importForTest(List<Path> paths) {
      this.importFiles(paths);
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
