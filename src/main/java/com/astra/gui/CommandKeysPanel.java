package com.astra.gui;

import com.astra.CommandKeys;
import com.astra.DebugKeys;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/** Command Keys: one row per macro (messages, key, mode), add / remove, and taking over the old CommandKeys config. */
final class CommandKeysPanel extends PanelBase {
   private static final int ROW = 20;
   private int waiting = -1;
   private int page;

   CommandKeysPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private int perPage() {
      return Math.max(1, (this.bottom - this.y - 56) / ROW);
   }

   @Override
   protected void init() {
      CommandKeys.load();
      int per = this.perPage();
      this.page = Math.max(0, Math.min(this.page, (Math.max(1, CommandKeys.MACROS.size()) - 1) / per));
      int y = this.y + 16;
      for (int i = this.page * per; i < Math.min(CommandKeys.MACROS.size(), (this.page + 1) * per); i++) {
         CommandKeys.Macro m = CommandKeys.MACROS.get(i);
         EditBox f = this.field(this.x + 6, y + 2, this.w - 238, "Message or /command  (more: a ;; b)", CommandKeys.line(m), 512);
         f.setResponder(t -> {
            CommandKeys.setLine(m, t);
            CommandKeys.save();
         });
         y += ROW;
      }
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, this.fit("A key sends the message or /command. Click the key button, press a key (Esc = none). %player% %x% %y% %z% work in messages.", this.w), this.x, this.y, MenuTheme.subtext());
      int per = this.perPage();
      int y = this.y + 16;
      for (int i = this.page * per; i < Math.min(CommandKeys.MACROS.size(), (this.page + 1) * per); i++) {
         int idx = i;
         CommandKeys.Macro m = CommandKeys.MACROS.get(i);
         int bx = this.x + this.w - 226;
         String key = this.waiting == i ? "press a key…" : m.key < 0 ? "No key" : DebugKeys.keyName(m.key);
         this.button(ctx, bx, y + 1, 100, 18, key, mx, my, this.waiting == i || m.key >= 0, () -> this.waiting = this.waiting == idx ? -1 : idx);
         this.button(ctx, bx + 104, y + 1, 70, 18, CommandKeys.MODES[m.mode], mx, my, true, () -> {
            m.mode = (m.mode + 1) % CommandKeys.MODES.length;
            CommandKeys.save();
         });
         this.button(ctx, bx + 178, y + 1, 40, 18, "Delete", mx, my, false, () -> {
            CommandKeys.MACROS.remove(idx);
            CommandKeys.save();
            this.screen.rebuild();
         });
         y += ROW;
      }

      y += 4;
      int bx = this.x + 6;
      this.button(ctx, bx, y, 90, 18, "+ Add macro", mx, my, true, () -> {
         CommandKeys.MACROS.add(new CommandKeys.Macro());
         this.page = (CommandKeys.MACROS.size() - 1) / per;
         CommandKeys.save();
         this.screen.rebuild();
      });
      bx += 96;
      if (CommandKeys.MACROS.size() > per) {
         this.button(ctx, bx, y, 22, 18, "‹", mx, my, false, () -> {
            this.page = Math.max(0, this.page - 1);
            this.screen.rebuild();
         });
         this.text(ctx, (this.page + 1) + " / " + ((CommandKeys.MACROS.size() - 1) / per + 1), bx + 28, y + 5, MenuTheme.text());
         this.button(ctx, bx + 66, y, 22, 18, "›", mx, my, false, () -> {
            this.page = Math.min((CommandKeys.MACROS.size() - 1) / per, this.page + 1);
            this.screen.rebuild();
         });
         bx += 94;
      }

      this.button(ctx, bx, y, 120, 18, CommandKeys.showSent ? "Show sent: On" : "Show sent: Off", mx, my, CommandKeys.showSent, () -> {
         CommandKeys.showSent = !CommandKeys.showSent;
         CommandKeys.save();
         this.screen.rebuild();
      });
      bx += 126;
      if (CommandKeys.oldConfigExists()) {
         this.button(ctx, bx, y, 170, 18, "Import CommandKeys config", mx, my, false, () -> {
            try {
               CommandKeys.importOld();
               CommandKeys.save();
            } catch (Exception ignored) {
            }

            this.screen.rebuild();
         });
      }
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.waiting < 0) {
         return false;
      }

      CommandKeys.MACROS.get(this.waiting).key = key.isEscape() ? -1 : key.key();
      CommandKeys.save();
      this.waiting = -1;
      return true;
   }
}
