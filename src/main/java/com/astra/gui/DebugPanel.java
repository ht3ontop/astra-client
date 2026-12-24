package com.astra.gui;

import com.astra.DebugKeys;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Put the F3 shortcuts on single keys: click the key button, press a key (Esc removes it). */
final class DebugPanel extends PanelBase {
   private DebugKeys.Action waiting;
   private int scroll;

   DebugPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, this.fit("F3 shortcuts on one key: click the key button, press a key (Esc = none). Hold = repeats while held", this.w), this.x, this.y, MenuTheme.subtext());
      int rowH = 20;
      int top = this.y + 14;
      int visible = Math.max(1, (this.bottom - top) / rowH);
      this.scroll = Math.max(0, Math.min(this.scroll, DebugKeys.ALL.size() - visible));
      boolean inWorld = Minecraft.getInstance().player != null;
      int keyW = 90;
      int tryW = inWorld ? 34 : 0;
      int holdW = 56;
      for (int i = this.scroll; i < DebugKeys.ALL.size() && i < this.scroll + visible; i++) {
         DebugKeys.Action a = DebugKeys.ALL.get(i);
         int ry = top + (i - this.scroll) * rowH;
         boolean hover = over(mx, my, this.x, ry, this.w, rowH - 2);
         AstraScreen.round(ctx, this.x, ry, this.w, rowH - 2, hover ? MenuTheme.cardHover() : MenuTheme.card());
         this.text(ctx, a.name(), this.x + 6, ry + 5, MenuTheme.text());

         int key = DebugKeys.key(a);
         String label = a == this.waiting ? "press a key…" : DebugKeys.keyName(key);
         int kx = this.x + this.w - keyW - tryW - 6;
         boolean hold = DebugKeys.holds(a);
         this.button(ctx, kx - holdW - 3, ry + 1, holdW, rowH - 4, hold ? "Hold" : "Once", mx, my, hold, () -> DebugKeys.setHold(a, !hold));
         // The vanilla combo, right-aligned before the buttons (left out when the row is too narrow).
         String hint = a.hint();
         int hx = kx - holdW - 10 - this.font.width(hint);
         if (hx > this.x + 10 + this.font.width(a.name())) {
            this.text(ctx, hint, hx, ry + 5, MenuTheme.subtext());
         }
         this.button(ctx, kx, ry + 1, keyW, rowH - 4, label, mx, my, a == this.waiting || key >= 0, () -> this.waiting = a == this.waiting ? null : a);
         if (inWorld) {
            this.button(ctx, this.x + this.w - tryW - 3, ry + 1, tryW, rowH - 4, "Try", mx, my, false, () -> {
               this.screen.onClose();
               DebugKeys.run(a);
            });
         }
      }

      if (DebugKeys.ALL.size() > visible) {
         int barH = Math.max(10, (this.bottom - top) * visible / DebugKeys.ALL.size());
         int barY = top + (this.bottom - top - barH) * this.scroll / Math.max(1, DebugKeys.ALL.size() - visible);
         ctx.fill(this.x + this.w + 2, barY, this.x + this.w + 4, barY + barH, 0x80FFFFFF);
      }
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.waiting == null) {
         return false;
      }

      DebugKeys.bind(this.waiting, key.isEscape() ? -1 : key.key());
      this.waiting = null;
      return true;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
