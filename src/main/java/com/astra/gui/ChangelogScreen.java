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
   private final Glide glide = new Glide();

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
      int by = com.astra.gui.lab.Lab.on() ? this.height - 32 : this.height - 28;
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
         .bounds(this.width / 2 - 60, by, 120, 20).build());
      this.layoutW = -1.0F;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         LabUi.frame();
         float[] wn = this.labWin();
         float open = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
         com.astra.gui.lab.Lab.begin(ctx);
         com.astra.gui.lab.Lab.alpha(open);
         LabUi.window(wn[0], wn[1] + (1.0F - open) * 8.0F, wn[2], wn[3]);
         com.astra.gui.lab.Lab.end();
      }
   }

   private final long openedAt = System.currentTimeMillis();
   private float scrollTarget;
   private float layoutW = -1.0F;
   private float layoutH;
   /** Laid out lines: kind (0 banner, 1 version, 2 date, 3 bullet line, 4 more line), y, text. */
   private final List<Object[]> layout = new ArrayList<>();

   private float[] labWin() {
      float w = Math.min(440.0F, this.width - 30.0F);
      return new float[]{(this.width - w) / 2.0F, 8.0F, w, this.height - 14.0F};
   }

   private float[] labList() {
      float[] wn = this.labWin();
      return new float[]{wn[0] + 10.0F, wn[1] + 44.0F, wn[2] - 20.0F, wn[3] - 44.0F - 40.0F};
   }

   private void labLayout(float room) {
      if (room == this.layoutW) {
         return;
      }

      this.layoutW = room;
      this.layout.clear();
      float y = 0.0F;
      for (Changelog.Entry e : Changelog.all()) {
         if (!e.title().isEmpty()) {
            this.layout.add(new Object[]{0, y, e.title()});
            y += 30.0F;
         }

         this.layout.add(new Object[]{1, y, "v" + e.version()});
         if (!e.date().isEmpty()) {
            this.layout.add(new Object[]{2, y, e.date()});
         }

         y += 16.0F;
         for (String line : e.lines()) {
            List<String> wrapped = LabUi.wrap(com.astra.gui.lab.Lab.MEDIUM, 7.5F, line, room - 14.0F);
            for (int i = 0; i < wrapped.size(); i++) {
               this.layout.add(new Object[]{i == 0 ? 3 : 4, y, wrapped.get(i)});
               y += 11.0F;
            }
         }

         y += 12.0F;
      }

      this.layoutH = y;
   }

   private void renderLab(GuiGraphics ctx, int mx, int my) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float[] wn = this.labWin();
      float open = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
      float slide = (1.0F - open) * 8.0F;
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(open);
      float hy = wn[1] + slide + 23.0F;
      LabUi.well(com.astra.gui.lab.Icon.SPARKLE, wn[0] + 12.0F, hy - 12.0F, 24.0F, true);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 12.0F, "What's new", wn[0] + 44.0F, hy - 5.0F, d.text);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "Every change in Astra Client, newest on top", wn[0] + 44.0F, hy + 7.0F, d.muted);
      float[] l = this.labList();
      l[1] += slide;
      LabUi.panel(l[0], l[1], l[2], l[3]);
      float pad = 12.0F;
      float room = l[2] - 2.0F * pad - 6.0F;
      this.labLayout(room);
      float view = l[3] - 2.0F * pad;
      float max = Math.max(0.0F, this.layoutH - view);
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      float scroll = com.astra.gui.lab.Lab.anim("changelog:scroll", this.scrollTarget, 16.0F);
      com.astra.gui.lab.Lab.clip(l[0] + 1.0F, l[1] + 4.0F, l[2] - 2.0F, l[3] - 8.0F);
      float x = l[0] + pad;
      float top = l[1] + pad - scroll;
      if (this.layout.isEmpty()) {
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 8.0F, "No changes listed yet: the next big update brings a fresh changelog.", l[0] + l[2] / 2.0F, l[1] + 24.0F, d.muted);
      }

      for (Object[] o : this.layout) {
         int kind = (Integer)o[0];
         float y = top + (Float)o[1];
         String s = (String)o[2];
         if (y < l[1] - 30.0F || y > l[1] + l[3] + 10.0F) {
            continue;
         }

         switch (kind) {
            case 0 -> {
               float r = Math.min(d.rowRadius * 0.5F, 11.0F);
               com.astra.gui.lab.Lab.rect(x - 4.0F, y, room + 4.0F, 22.0F, r, com.astra.gui.lab.Lab.fade(d.accent, 0.20F), com.astra.gui.lab.Lab.fade(d.accent, 0.08F));
               com.astra.gui.lab.Lab.border(x - 4.0F, y, room + 4.0F, 22.0F, r, 1.0F, com.astra.gui.lab.Lab.fade(d.accent, 0.4F), com.astra.gui.lab.Lab.fade(d.accent, 0.15F));
               com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.STAR, x + 6.0F, y + 11.0F, 9.0F, d.iconStroke, d.accent);
               com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 10.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.BOLD, 10.5F, s, room - 24.0F), x + 16.0F, y + 11.0F, d.text);
            }
            case 1 -> {
               float vw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, s) + 12.0F;
               com.astra.gui.lab.Lab.rect(x, y, vw, 12.0F, 6.0F, com.astra.gui.lab.Lab.fade(d.accent, 0.18F));
               com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, s, x + 6.0F, y + 6.0F, d.accent);
            }
            case 2 -> com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, s, x + room - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.0F, s), y + 6.0F, d.muted);
            default -> {
               if (kind == 3) {
                  com.astra.gui.lab.Lab.rect(x + 2.0F, y + 2.5F, 3.0F, 3.0F, 1.5F, com.astra.gui.lab.Lab.fade(d.accent, 0.85F));
               }

               com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, s, x + 11.0F, y + 4.0F, d.text);
            }
         }
      }

      com.astra.gui.lab.Lab.unclip();
      LabUi.scrollbar(l[0] + l[2] - 7.0F, l[1] + 8.0F, l[3] - 16.0F, scroll, max, view);
      com.astra.gui.lab.Lab.end();
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      int w = this.cardW();
      int x = (this.width - w) / 2;
      int top = 34;
      int bottom = this.height - 36;
      ctx.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFF000000 | MenuTheme.accent());
      MenuTheme.roundR(ctx, x - 8, top - 6, w + 16, bottom - top + 12, 8, 0xE0101016);
      MenuTheme.outlineR(ctx, x - 8, top - 6, w + 16, bottom - top + 12, 8, MenuTheme.edgeSoft());
      ctx.enableScissor(x - 8, top - 4, x + w + 8, bottom + 4);
      // Smooth scrolling (classic look too): the text glides after the scroll value.
      int drawn = this.glide.follow(this.scroll);
      int y = top - drawn;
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
      this.contentH = y + drawn - top;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      if (com.astra.gui.lab.Lab.on()) {
         this.scrollTarget -= (float)(v * 28.0);
         return true;
      }

      int max = Math.max(0, this.contentH - (this.height - 36 - 34));
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(v * 20.0)));
      return true;
   }
}
