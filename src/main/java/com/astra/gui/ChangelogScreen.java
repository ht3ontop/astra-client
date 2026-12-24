package com.astra.gui;

import com.astra.Changelog;
import com.astra.MenuTheme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** "What's new": every version's changes in one scrollable card, newest on top. */
public class ChangelogScreen extends Screen {
   private final Screen parent;
   private int scroll;
   private int contentH;

   public ChangelogScreen(Screen parent) {
      super(Component.literal("What's new in Astra Client"));
      this.parent = parent;
   }

   private int cardW() {
      return Math.min(420, this.width - 40);
   }

   @Override
   protected void init() {
      Changelog.markSeen();
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
         .bounds(this.width / 2 - 60, this.height - 28, 120, 20).build());
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      int w = this.cardW();
      int x = (this.width - w) / 2;
      int top = 34;
      int bottom = this.height - 36;
      ctx.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFF000000 | MenuTheme.accent());
      MenuTheme.roundR(ctx, x - 8, top - 6, w + 16, bottom - top + 12, 8, 0xE0101016);
      MenuTheme.outlineR(ctx, x - 8, top - 6, w + 16, bottom - top + 12, 8, MenuTheme.edgeSoft());
      ctx.enableScissor(x - 8, top - 4, x + w + 8, bottom + 4);
      int y = top - this.scroll;
      if (Changelog.all().isEmpty()) {
         ctx.drawCenteredString(this.font, "No changes listed yet: the next big update brings a fresh changelog.", this.width / 2, top + 10, MenuTheme.subtext());
      }

      for (Changelog.Entry e : Changelog.all()) {
         if (!e.title().isEmpty()) {
            // A named update: a banner over its version, twice the size.
            MenuTheme.roundR(ctx, x - 2, y - 2, w + 4, 24, 5, 0x3088C8FF);
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, x + 6, y + 3);
            com.astra.compat.Gui.scale(ctx, 2.0F, 2.0F);
            ctx.drawString(this.font, e.title(), 0, 0, 0xFFD8F0FF, true);
            com.astra.compat.Gui.pop(ctx);
            y += 28;
         }
         ctx.drawString(this.font, "v" + e.version(), x, y, 0xFF000000 | MenuTheme.accent(), false);
         if (!e.date().isEmpty()) {
            ctx.drawString(this.font, e.date(), x + w - this.font.width(e.date()), y, MenuTheme.subtext(), false);
         }

         y += 14;
         for (String line : e.lines()) {
            List<FormattedCharSequence> wrapped = new ArrayList<>(this.font.split(Component.literal(line), w - 12));
            for (int i = 0; i < wrapped.size(); i++) {
               if (i == 0) {
                  ctx.drawString(this.font, "•", x + 2, y, MenuTheme.subtext(), false);
               }

               ctx.drawString(this.font, wrapped.get(i), x + 12, y, MenuTheme.text(), false);
               y += 11;
            }
         }

         y += 10;
      }

      ctx.disableScissor();
      this.contentH = y + this.scroll - top;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      int max = Math.max(0, this.contentH - (this.height - 36 - 34));
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(v * 20.0)));
      return true;
   }
}
