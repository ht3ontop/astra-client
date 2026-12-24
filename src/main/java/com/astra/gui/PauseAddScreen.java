package com.astra.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Escape menu editor > + Add button: pick what the new button does. Shortcuts to any module's settings, a switch for a module, the menus. */
final class PauseAddScreen extends Screen {
   private static final int PER_PAGE = 7;
   private final Screen parent;
   private EditBox search;
   private final List<AbstractWidget> rows = new ArrayList<>();
   private String query = "";
   private int page;

   PauseAddScreen(Screen parent) {
      super(Component.literal("Add a button"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      this.addRenderableWidget(Button.builder(Component.literal("Astra menu"), b -> PauseEditor.add(Minecraft.getInstance(), "Astra", "menu", "")).bounds(cx - 154, 34, 100, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("HUD editor"), b -> PauseEditor.add(Minecraft.getInstance(), "HUD editor", "hud", "")).bounds(cx - 50, 34, 100, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(cx + 54, 34, 100, 20).build());
      this.search = new EditBox(this.font, cx - 154, 60, 308, 18, Component.literal("Search"));
      this.search.setHint(Component.literal("Search a module…"));
      this.search.setValue(this.query);
      this.search.setResponder(text -> {
         this.query = text;
         this.page = 0;
         this.fill();
      });
      this.addRenderableWidget(this.search);
      this.fill();
   }

   private List<MenuShell.Module> matches() {
      String q = this.query.toLowerCase(java.util.Locale.ROOT).trim();
      List<MenuShell.Module> out = new ArrayList<>();
      for (MenuShell.Module m : MenuShell.modules()) {
         if (!m.shown().getAsBoolean()) {
            continue;
         }

         if (q.isEmpty() || m.name().toLowerCase(java.util.Locale.ROOT).contains(q) || m.cat().toLowerCase(java.util.Locale.ROOT).contains(q)) {
            out.add(m);
         }
      }

      return out;
   }

   /** The module rows of the current page, each with [Settings] and [On/Off]. */
   private void fill() {
      for (AbstractWidget w : this.rows) {
         this.removeWidget(w);
      }

      this.rows.clear();
      List<MenuShell.Module> list = this.matches();
      int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
      this.page = Math.max(0, Math.min(this.page, pages - 1));
      int cx = this.width / 2;
      int y = 86;
      for (int i = this.page * PER_PAGE; i < Math.min(list.size(), (this.page + 1) * PER_PAGE); i++) {
         MenuShell.Module m = list.get(i);
         Button settings = Button.builder(Component.literal("Settings"), b -> PauseEditor.add(Minecraft.getInstance(), m.name(), "settings", m.name()))
            .bounds(cx + 34, y, 58, 18).build();
         this.rows.add(this.addRenderableWidget(settings));
         if (m.set() != null && m.on() != null) {
            Button sw = Button.builder(Component.literal("Switch"), b -> PauseEditor.add(Minecraft.getInstance(), m.name(), "toggle", m.name()))
               .bounds(cx + 96, y, 58, 18).build();
            this.rows.add(this.addRenderableWidget(sw));
         }

         y += 22;
      }

      Button prev = Button.builder(Component.literal("‹"), b -> {
         this.page--;
         this.fill();
      }).bounds(cx - 154, this.height - 28, 30, 18).build();
      Button next = Button.builder(Component.literal("›"), b -> {
         this.page++;
         this.fill();
      }).bounds(cx + 124, this.height - 28, 30, 18).build();
      prev.active = this.page > 0;
      next.active = this.page < pages - 1;
      this.rows.add(this.addRenderableWidget(prev));
      this.rows.add(this.addRenderableWidget(next));
   }

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      super.renderBackground(graphics, mouseX, mouseY, delta);
      if (com.astra.gui.lab.Lab.on()) {
         int cx = this.width / 2;
         LabUi.sheet(graphics, cx - 166.0F, 4.0F, 332.0F, this.height - 8.0F, this.openedAt);
         List<MenuShell.Module> list = this.matches();
         com.astra.gui.lab.Lab.begin(graphics);
         int y = 86;
         for (int i = this.page * PER_PAGE; i < Math.min(list.size(), (this.page + 1) * PER_PAGE); i++) {
            LabUi.card(cx - 158.0F, y - 1.0F, 316.0F, 20.0F, LabUi.hover("pauseadd" + (i - this.page * PER_PAGE), LabUi.over(mouseX, mouseY, cx - 158.0F, y - 1.0F, 316.0F, 20.0F)));
            y += 22;
         }

         com.astra.gui.lab.Lab.end();
      }
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      super.render(graphics, mouseX, mouseY, delta);
      if (com.astra.gui.lab.Lab.on()) {
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         List<MenuShell.Module> list = this.matches();
         int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
         int cx = this.width / 2;
         com.astra.gui.lab.Lab.begin(graphics);
         LabUi.heading(cx, 18.0F, this.title.getString(), null);
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, (this.page + 1) + " / " + pages, cx, this.height - 19.0F, d.muted);
         int y = 86;
         for (int i = this.page * PER_PAGE; i < Math.min(list.size(), (this.page + 1) * PER_PAGE); i++) {
            MenuShell.Module m = list.get(i);
            com.astra.gui.lab.Lab.icon(com.astra.gui.lab.LabIcons.module(m.name(), m.cat()), cx - 146.0F, y + 9.0F, 8.5F, d.iconStroke, d.wellIcon);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.8F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.8F, m.name(), 160.0F), cx - 136.0F, y + 9.0F, d.text);
            y += 22;
         }

         com.astra.gui.lab.Lab.end();
         return;
      }

      graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
      List<MenuShell.Module> list = this.matches();
      int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
      int cx = this.width / 2;
      graphics.drawCenteredString(this.font, (this.page + 1) + " / " + pages, cx, this.height - 23, 0xFFA8A8B4);
      int y = 86;
      for (int i = this.page * PER_PAGE; i < Math.min(list.size(), (this.page + 1) * PER_PAGE); i++) {
         graphics.drawString(this.font, this.font.plainSubstrByWidth(list.get(i).name(), 170), cx - 154, y + 5, 0xFFFFFFFF, false);
         y += 22;
      }
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }
}
