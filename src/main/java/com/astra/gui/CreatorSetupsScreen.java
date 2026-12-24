package com.astra.gui;

import com.astra.CreatorSetups;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Creator setups: the styles creators play with. "Load" puts one on (your own look is kept and comes back with one click). */
public class CreatorSetupsScreen extends Screen {
   private static final int ROW = 24;
   private final AstraScreen parent;
   private List<CreatorSetups.Setup> setups = List.of();
   private boolean canShare;
   private String message = "Loading…";
   private int page;

   public CreatorSetupsScreen(AstraScreen parent) {
      super(Component.literal("Creator setups"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      if ("Loading…".equals(this.message) && this.setups.isEmpty()) {
         CreatorSetups.list().whenComplete((l, err) -> this.minecraft.execute(() -> {
            if (err != null) {
               this.message = "Couldn't load the setups: " + (err.getCause() != null ? err.getCause() : err).getMessage();
            } else {
               this.setups = l.setups();
               this.canShare = l.canShare();
               this.message = this.setups.isEmpty() ? "No creator has shown a setup yet" : "";
            }
            this.rebuildWidgets();
         }));
      }

      int w = Math.min(360, this.width - 40);
      int x = (this.width - w) / 2;
      int top = 50;
      int rows = Math.max(1, (this.height - top - 60) / ROW);
      int from = this.page * rows;
      for (int i = from; i < Math.min(this.setups.size(), from + rows); i++) {
         CreatorSetups.Setup s = this.setups.get(i);
         int y = top + (i - from) * ROW;
         this.addRenderableWidget(Button.builder(Component.literal("Load"), b -> {
            this.minecraft.setScreen(this.parent);
            this.parent.loadCreatorSetup(s.code(), s.name());
         }).bounds(x + w - 60, y, 60, 20).build());
      }

      int by = this.height - 30;
      if (this.setups.size() > rows) {
         this.addRenderableWidget(Button.builder(Component.literal("‹"), b -> {
            this.page = Math.max(0, this.page - 1);
            this.rebuildWidgets();
         }).bounds(x, by, 20, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal("›"), b -> {
            this.page = Math.min((this.setups.size() - 1) / rows, this.page + 1);
            this.rebuildWidgets();
         }).bounds(x + 24, by, 20, 20).build());
      }

      int bx = x + w;
      bx -= 60;
      this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> this.onClose()).bounds(bx, by, 60, 20).build());
      if (com.astra.Profiles.get(CreatorSetups.BACKUP) != null) {
         bx -= 104;
         this.addRenderableWidget(Button.builder(Component.literal("My look back"), b -> {
            this.minecraft.setScreen(this.parent);
            this.parent.restoreBeforeCreator();
         }).bounds(bx, by, 100, 20).build());
      }
      if (this.canShare) {
         bx -= 114;
         this.addRenderableWidget(Button.builder(Component.literal("Show my setup"), b -> {
            this.message = "Sharing your setup…";
            this.parent.shareCreatorSetup(err -> {
               this.message = err == null ? "✔ Your setup is shown here now" : "✖ " + err;
               this.setups = List.of();
               this.message = err == null ? "Loading…" : this.message;
               this.rebuildWidgets();
            });
         }).bounds(bx, by, 110, 20).build());
      }
   }

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         int w = Math.min(360, this.width - 40);
         int x = (this.width - w) / 2;
         LabUi.sheet(ctx, x - 10.0F, 4.0F, w + 20.0F, this.height - 8.0F, this.openedAt);
         int top = 50;
         int rows = Math.max(1, (this.height - top - 60) / ROW);
         int from = this.page * rows;
         com.astra.gui.lab.Lab.begin(ctx);
         for (int i = from; i < Math.min(this.setups.size(), from + rows); i++) {
            int y = top + (i - from) * ROW;
            LabUi.card(x - 2.0F, y - 1.5F, w + 4.0F, 23.0F, LabUi.hover("creator" + (i - from), LabUi.over(mx, my, x - 2.0F, y - 1.5F, w + 4.0F, 23.0F)));
         }

         com.astra.gui.lab.Lab.end();
      }
   }

   /** Rank colours: owner red, admin blue. */
   private static int rankColour(String rank) {
      return switch (rank) {
         case "owner" -> 0xFFFF5A5A;
         case "admin" -> 0xFF4FA3FF;
         case "media" -> 0xFFFF8AD8;
         case "vip" -> 0xFFFFD36B;
         default -> 0xFFB79CFF;
      };
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         LabUi.frame();
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         int w = Math.min(360, this.width - 40);
         int x = (this.width - w) / 2;
         int top = 50;
         int rows = Math.max(1, (this.height - top - 60) / ROW);
         int from = this.page * rows;
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.heading(this.width / 2.0F, 18.0F, this.title.getString(), "The styles creators play with. Your own look stays saved");
         for (int i = from; i < Math.min(this.setups.size(), from + rows); i++) {
            CreatorSetups.Setup s = this.setups.get(i);
            int y = top + (i - from) * ROW;
            String rank = switch (s.rank()) {
               case "owner" -> "Owner";
               case "admin" -> "Admin";
               case "media" -> "Media";
               case "vip" -> "Astra+";
               default -> "Creator";
            };
            int rc = rankColour(s.rank());
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, s.name(), w - 80.0F), x + 6.0F, y + 5.0F, d.text);
            float rw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 5.8F, rank) + 8.0F;
            com.astra.gui.lab.Lab.rect(x + 6.0F, y + 11.5F, rw, 8.0F, 4.0F, com.astra.gui.lab.Lab.fade(rc, 0.2F));
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 5.8F, rank, x + 10.0F, y + 15.5F, rc);
            if (!s.desc().isEmpty()) {
               com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.6F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 6.6F, s.desc(), w - rw - 84.0F), x + 10.0F + rw, y + 15.5F, d.muted);
            }
         }

         if (!this.message.isEmpty()) {
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.2F, this.message.replace("\u2714 ", "").replace("\u2716 ", ""), this.width / 2.0F, this.height - 40.0F, d.muted);
         }

         com.astra.gui.lab.Lab.end();
         return;
      }

      int w = Math.min(360, this.width - 40);
      int x = (this.width - w) / 2;
      ctx.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
      ctx.drawCenteredString(this.font, Component.literal("The styles creators play with. Your own look stays saved"), this.width / 2, 30, 0xFFB4B0C4);
      int top = 50;
      int rows = Math.max(1, (this.height - top - 60) / ROW);
      int from = this.page * rows;
      for (int i = from; i < Math.min(this.setups.size(), from + rows); i++) {
         CreatorSetups.Setup s = this.setups.get(i);
         int y = top + (i - from) * ROW;
         ctx.fill(x, y - 2, x + w, y + 22, 0x40000000);
         String rank = switch (s.rank()) {
            case "owner" -> "Owner";
            case "admin" -> "Admin";
            case "media" -> "Media";
            case "vip" -> "Astra+";
            default -> "Creator";
         };
         ctx.drawString(this.font, s.name(), x + 6, y + 2, 0xFFFFFFFF);
         ctx.drawString(this.font, rank + (s.desc().isEmpty() ? "" : " · " + s.desc()), x + 6, y + 12, 0xFF9D7BFF);
      }
      if (!this.message.isEmpty()) {
         ctx.drawCenteredString(this.font, Component.literal(this.message), this.width / 2, this.height - 44, 0xFFB4B0C4);
      }
   }

   public void showForTest(List<CreatorSetups.Setup> list, boolean share) {
      this.setups = list;
      this.canShare = share;
      this.message = "";
      this.rebuildWidgets();
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
