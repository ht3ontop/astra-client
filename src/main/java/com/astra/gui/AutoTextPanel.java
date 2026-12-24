package com.astra.gui;

import com.astra.AutoText;
import com.astra.DebugKeys;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/** Auto Text: five chat macros on keys, and the message sent after a kill. */
final class AutoTextPanel extends PanelBase {
   private final EditBox[] fields = new EditBox[AutoText.SLOTS];
   private EditBox gg;
   private int waiting = -1;

   AutoTextPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private int keyW() {
      return 90;
   }

   @Override
   protected void init() {
      AutoText.load();
      int y = this.y + 16;
      for (int i = 0; i < AutoText.SLOTS; i++) {
         int idx = i;
         EditBox f = this.field(this.x + 6, y + 2, this.w - this.keyW() - 20, "Message or /command", AutoText.TEXT[i], 256);
         f.setResponder(t -> {
            AutoText.TEXT[idx] = t;
            AutoText.save();
         });
         this.fields[i] = f;
         y += 20;
      }

      y += 4;
      this.gg = this.field(this.x + 60, y + 1, this.w - 60 - this.keyW() - 14, "Message after a kill", AutoText.ggText, 256);
      this.gg.setResponder(t -> {
         AutoText.ggText = t;
         AutoText.save();
      });
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, this.fit("A key sends the message (or a /command) in game. Click the key button, then press a key (Esc = none)", this.w), this.x, this.y, MenuTheme.subtext());
      int y = this.y + 16;
      for (int i = 0; i < AutoText.SLOTS; i++) {
         int idx = i;
         String label = this.waiting == i ? "press a key…" : AutoText.KEY[i] < 0 ? "No key" : DebugKeys.keyName(AutoText.KEY[i]);
         this.button(ctx, this.x + this.w - this.keyW() - 6, y + 1, this.keyW(), 18, label, mx, my, this.waiting == i || AutoText.KEY[i] >= 0,
            () -> this.waiting = this.waiting == idx ? -1 : idx);
         y += 20;
      }

      y += 4;
      this.text(ctx, "Auto GG", this.x + 6, y + 5, MenuTheme.text());
      boolean on = AutoText.autoGg;
      this.button(ctx, this.x + this.w - this.keyW() - 6, y + 1, this.keyW(), 18, on ? "ON" : "OFF", mx, my, on, () -> {
         AutoText.autoGg = !AutoText.autoGg;
         AutoText.save();
      });
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.waiting < 0) {
         return false;
      }

      AutoText.KEY[this.waiting] = key.isEscape() ? -1 : key.key();
      AutoText.save();
      this.waiting = -1;
      return true;
   }
}
