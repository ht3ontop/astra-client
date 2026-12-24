package com.astra.gui;

import com.astra.PublicPacks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Public Styles: the packs on the Astra server, with Install / Remove. Installed packs appear in the styles. */
public class PublicPacksScreen extends Screen {
   private static final int ROW = 22;
   private final Screen parent;
   private int scroll;
   private int rows;

   public PublicPacksScreen(Screen parent) {
      super(Component.literal("Public Packs"));
      this.parent = parent;
      PublicPacks.refresh();
   }

   @Override
   protected void init() {
      this.rows = Math.max(3, (this.height - 70) / ROW);
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(this.width / 2 - 50, this.height - 26, 100, 20).build());
      List<PublicPacks.Entry> all = PublicPacks.entries();
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, all.size() - this.rows)));
      int left = Math.max(10, this.width / 2 - 170);
      int w = Math.min(340, this.width - 20);
      for (int i = 0; i < this.rows && this.scroll + i < all.size(); i++) {
         PublicPacks.Entry e = all.get(this.scroll + i);
         int y = 34 + i * ROW;
         Long prog = PublicPacks.progress(e);
         boolean busy = prog != null && prog >= 0;
         boolean have = PublicPacks.installed(e);
         String label = busy ? (e.size() > 0 ? Math.min(99, prog * 100 / e.size()) + "%" : "…") : have ? "Remove" : prog != null ? "Retry" : "Install";
         Button b = Button.builder(Component.literal(label), x -> {
            if (have) {
               PublicPacks.remove(e);
               this.rebuildWidgets();
            } else {
               PublicPacks.install(e, this::rebuildWidgets);
               this.rebuildWidgets();
            }
         }).bounds(left + w - 66, y, 66, 18).build();
         b.active = !busy;
         this.addRenderableWidget(b);
      }
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double dx, double dy) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(dy));
      this.rebuildWidgets();
      return true;
   }

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         int left = Math.max(10, this.width / 2 - 170);
         int w = Math.min(340, this.width - 20);
         LabUi.sheet(ctx, left - 10.0F, 2.0F, w + 20.0F, this.height - 4.0F, this.openedAt);
         List<PublicPacks.Entry> all = PublicPacks.entries();
         com.astra.gui.lab.Lab.begin(ctx);
         for (int i = 0; i < this.rows && this.scroll + i < all.size(); i++) {
            int y = 34 + i * ROW;
            LabUi.card(left - 4.0F, y - 1.0F, w + 8.0F, 20.0F, LabUi.hover("pack" + i, LabUi.over(mx, my, left - 4.0F, y - 1.0F, w + 8.0F, 20.0F)));
         }

         com.astra.gui.lab.Lab.end();
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         LabUi.frame();
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         List<PublicPacks.Entry> all = PublicPacks.entries();
         String st = PublicPacks.status();
         int left = Math.max(10, this.width / 2 - 170);
         int w = Math.min(340, this.width - 20);
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.heading(this.width / 2.0F, 12.0F, this.title.getString(), st.isEmpty() ? all.size() + " packs - installed ones show up in your styles" : st);
         for (int i = 0; i < this.rows && this.scroll + i < all.size(); i++) {
            PublicPacks.Entry e = all.get(this.scroll + i);
            int y = 34 + i * ROW;
            boolean have = PublicPacks.installed(e);
            com.astra.gui.lab.Lab.icon(have ? com.astra.gui.lab.Icon.CHECK : com.astra.gui.lab.Icon.LAYERS, left + 5.0F, y + 9.0F, 8.0F, d.iconStroke, have ? 0xFF7CFF8A : d.wellIcon);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.8F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.8F, e.name(), w - 160.0F), left + 15.0F, y + 9.0F, have ? 0xFF7CFF8A : d.text);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.8F, String.format(java.util.Locale.ROOT, "%.1f MB", e.size() / 1e6), left + w - 130.0F, y + 9.0F, d.muted);
         }

         com.astra.gui.lab.Lab.end();
         return;
      }

      ctx.drawCenteredString(this.font, this.title, this.width / 2, 10, -1);
      List<PublicPacks.Entry> all = PublicPacks.entries();
      String st = PublicPacks.status();
      ctx.drawCenteredString(this.font, Component.literal(st.isEmpty() ? all.size() + " packs - installed ones show up in your styles" : st).withStyle(ChatFormatting.GRAY), this.width / 2, 22, -1);
      int left = Math.max(10, this.width / 2 - 170);
      int w = Math.min(340, this.width - 20);
      for (int i = 0; i < this.rows && this.scroll + i < all.size(); i++) {
         PublicPacks.Entry e = all.get(this.scroll + i);
         int y = 34 + i * ROW;
         String name = this.font.plainSubstrByWidth(e.name(), w - 150);
         ctx.drawString(this.font, name, left, y + 5, PublicPacks.installed(e) ? 0xFF7CFF8A : -1);
         ctx.drawString(this.font, String.format(java.util.Locale.ROOT, "%.1f MB", e.size() / 1e6), left + w - 130, y + 5, 0xFF8C8C98);
      }
   }

   @Override
   public void tick() {
      // The list arrives after the screen opened, and downloads move on: redraw the buttons now and then.
      if (PublicPacks.entries().size() != this.lastCount) {
         this.lastCount = PublicPacks.entries().size();
         this.rebuildWidgets();
      }
   }

   private int lastCount = -1;

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
