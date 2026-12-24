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

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      super.render(graphics, mouseX, mouseY, delta);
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
