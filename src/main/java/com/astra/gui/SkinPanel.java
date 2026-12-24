package com.astra.gui;

import com.astra.Accounts;
import com.astra.MenuTheme;
import com.astra.SkinHistory;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * Wardrobe › Skin, per account: the skin the signed-in account wears now as a big turning figure, and every skin that
 * account has worn as cards - click one to wear it again, ✕ to forget it. Upload a file, take any player's skin by
 * name, pick the arm type, or go back to the default skin.
 */
final class SkinPanel extends PanelBase {
   private static final String[] ARMS = {"Arms: auto", "Arms: wide", "Arms: slim"};
   private static int arms;
   private String message = "";
   private boolean busy;
   private int scroll;
   private final Glide glide = new Glide();

   private String lastAccount;

   SkinPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private static void stage(GuiGraphics ctx, int x, int y, int w, int h, boolean lit) {
      MenuTheme.shadow(ctx, x, y, w, h, 7, 5, lit ? 70 : 45);
      roundBox(ctx, x, y, w, h, 0xFF121722);
      com.astra.compat.Gui.texture(ctx, com.astra.Baked.glow(32), x, y, w, h, 64, 64, lit ? 0x602E6CA8 : 0x40264C78);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      String account = SkinHistory.account();
      if (!account.equals(this.lastAccount)) {
         // Another account: its own list, from the top, and ask Mojang what it really wears.
         this.lastAccount = account;
         this.scroll = 0;
         this.glide.jump(0);
         this.message = "";
         Accounts.currentProfile().exceptionally(e -> null);
      }

      String who = Minecraft.getInstance().getUser().getName();
      this.text(ctx, "Skins of " + who, this.x, this.y + 2, MenuTheme.text());
      String sub = "Each account keeps its own skins";
      this.text(ctx, sub, this.x + this.w - this.font.width(sub), this.y + 2, MenuTheme.subtext());
      // Buttons
      int by = this.y + 14;
      int bw = Math.max(60, Math.min(96, (this.w - 12) / 4));
      this.button(ctx, this.x, by, bw, 16, "Upload…", mx, my, true, () -> com.astra.PhotoFill.choose("Choose a skin (64x64 png)", this::upload));
      this.button(ctx, this.x + (bw + 4), by, bw, 16, "From name…", mx, my, false,
         () -> TextPrompt.open("Take the skin of which player?", "", 16, name -> {
            if (name != null && !name.isBlank()) {
               this.fromName(name);
            }
         }));
      this.button(ctx, this.x + 2 * (bw + 4), by, bw, 16, ARMS[arms], mx, my, false, () -> arms = (arms + 1) % ARMS.length);
      this.button(ctx, this.x + 3 * (bw + 4), by, bw, 16, "Default", mx, my, false, () -> {
         this.busy = true;
         this.after(Accounts.resetSkin(), "✔ Default skin - others see it after rejoining");
      });
      String msg = this.busy ? "Talking to Mojang…" : this.message;
      int top = by + 22;
      if (!msg.isEmpty()) {
         this.text(ctx, this.fit(msg, this.w), this.x, top, msg.startsWith("✔") ? 0xFF7CE38B : msg.startsWith("✖") ? 0xFFFF6B6B : MenuTheme.subtext());
         top += 12;
      }

      float yaw = (float)(System.nanoTime() / 1.0E9 * 0.6);
      List<SkinHistory.Entry> all = SkinHistory.all();
      String now = SkinHistory.current();
      // Left: what this account wears now, big.
      int lw = Math.min(96, this.w / 4);
      int lh = this.bottom - top;
      stage(ctx, this.x, top, lw, lh, true);
      this.textCentered(ctx, "Wearing", this.x + (lw - this.font.width("Wearing")) / 2, this.x + (lw) / 2.0F, top + 4, MenuTheme.accent() | 0xFF000000);
      boolean slimNow = all.stream().filter(e -> e.url().equals(now)).findFirst().map(SkinHistory.Entry::slim).orElse(false);
      Identifier nowTex = now == null ? null : AccountPanel.texture(now);
      int[] nowSize = now == null ? null : AccountPanel.SIZES.get(now);
      if (nowTex != null && nowSize != null) {
         int k = Math.max(2, Math.min(4, (lh - 24) / 34));
         AccountPanel.drawSkin3D(ctx, nowTex, nowSize[1] >= 64, slimNow, this.x + lw / 2, top + lh - 8, k, yaw, null, null);
      } else {
         String d = now == null ? "Default skin" : "…";
         this.textCentered(ctx, d, this.x + (lw - this.font.width(d)) / 2, this.x + (lw) / 2.0F, top + lh / 2 - 4, MenuTheme.subtext());
      }

      // Right: every skin this account has worn.
      int gx = this.x + lw + 10;
      int gw = this.w - lw - 10;
      if (all.isEmpty()) {
         this.text(ctx, this.fit("Skins this account wears show up here.", gw), gx, top + 4, MenuTheme.subtext());
         return;
      }

      int cw = 54;
      int ch = 80;
      int gap = 6;
      int cols = Math.max(1, (gw + gap) / (cw + gap));
      int rows = (all.size() + cols - 1) / cols;
      int visible = Math.max(1, (this.bottom - top + gap) / (ch + gap));
      this.scroll = Math.max(0, Math.min(this.scroll, rows - visible));
      // Smooth scrolling: card rows glide, cut off at the edges of the grid.
      int listEnd = Math.min(this.bottom, top + visible * (ch + gap));
      int drawn = this.beginList(ctx, this.glide, this.scroll, ch + gap, top, listEnd);
      for (int i = drawn / (ch + gap) * cols; i < all.size(); i++) {
         SkinHistory.Entry e = all.get(i);
         int cx = gx + i % cols * (cw + gap);
         int cy = top + i / cols * (ch + gap) - drawn;
         if (cy >= listEnd) {
            break;
         }

         boolean hover = over(mx, my, cx, cy, cw, ch) && this.inList(my);
         boolean worn = e.url().equals(now);
         stage(ctx, cx, cy, cw, ch, hover || worn);
         outlineBox(ctx, cx, cy, cw, ch, worn ? MenuTheme.accent() | 0xFF000000 : hover ? AstraScreen.withAlpha(MenuTheme.accent(), 140) : MenuTheme.edgeSoft());
         Identifier tex = AccountPanel.texture(e.url());
         int[] size = AccountPanel.SIZES.get(e.url());
         if (tex != null && size != null) {
            AccountPanel.drawSkin3D(ctx, tex, size[1] >= 64, e.slim(), cx + cw / 2, cy + ch - 16, 2, hover ? yaw : 0.5F, null, null);
         } else {
            this.text(ctx, "…", cx + cw / 2 - 3, cy + ch / 2 - 4, MenuTheme.subtext());
         }

         String label = worn ? "Wearing" : hover ? "Wear" : date(e.seen());
         this.textCentered(ctx, label, cx + (cw - this.font.width(label)) / 2, cx + (cw) / 2.0F, cy + ch - 11, worn ? MenuTheme.accent() | 0xFF000000 : hover ? -1 : MenuTheme.subtext());
         if (!worn) {
            this.hit(cx, cy, cw, ch, () -> this.wear(e));
            if (hover) {
               // Forget this skin (only from this account's list).
               int xx = cx + cw - 11;
               int xy = cy + 2;
               boolean xh = over(mx, my, xx, xy, 9, 9);
               roundBox(ctx, xx, xy, 9, 9, xh ? 0xFFE0475A : 0x80000000);
               this.text(ctx, "✕", xx + 2, xy + 1, -1);
               this.hit(xx, xy, 9, 9, () -> SkinHistory.remove(e.url()));
            }
         }
      }

      this.endList(ctx);
   }


   private static String date(long ms) {
      if (ms < 946684800000L) {
         return "";
      }
      return new java.text.SimpleDateFormat("dd.MM.yy").format(new java.util.Date(ms));
   }

   private boolean slim(boolean before) {
      return arms == 0 ? before : arms == 2;
   }

   private void wear(SkinHistory.Entry e) {
      if (this.busy) {
         return;
      }
      this.busy = true;
      this.after(Accounts.setSkinUrl(e.url(), this.slim(e.slim())), "✔ Skin changed - others see it after rejoining");
   }

   private void fromName(String name) {
      this.busy = true;
      Accounts.skinOfName(name).whenComplete((e, err) -> Minecraft.getInstance().execute(() -> {
         if (err != null) {
            this.busy = false;
            Throwable t = err.getCause() != null ? err.getCause() : err;
            this.message = "✖ " + (t.getMessage() == null ? t.toString() : t.getMessage());
            return;
         }
         this.after(Accounts.setSkinUrl(e.url(), this.slim(e.slim())), "✔ Now wearing " + name.trim() + "'s skin");
      }));
   }

   private void upload(Path png) {
      this.busy = true;
      boolean slim = arms == 2;
      this.after(Accounts.uploadSkin(png, slim), "✔ New skin - others see it after rejoining");
   }

   private void after(java.util.concurrent.CompletableFuture<Accounts.Profile> f, String done) {
      f.whenComplete((p, err) -> Minecraft.getInstance().execute(() -> {
         this.busy = false;
         if (err != null) {
            Throwable t = err.getCause() != null ? err.getCause() : err;
            this.message = "✖ " + (t.getMessage() == null ? t.toString() : t.getMessage());
         } else {
            this.message = done;
            if (p != null && p.skin() != null) {
               com.astra.OwnSkin.wear(p.skin().url(), "slim".equalsIgnoreCase(p.skin().variant()));
            }
         }
      }));
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
