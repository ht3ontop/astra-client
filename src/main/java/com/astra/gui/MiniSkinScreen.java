package com.astra.gui;

import com.astra.Extras;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Type any Minecraft name: your Mini Me wears that player's skin (empty = your own skin). */
public class MiniSkinScreen extends Screen {
   private final Screen parent;
   private EditBox name;

   public MiniSkinScreen(Screen parent) {
      super(Component.literal("Pocket Player skin"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int y = this.height / 2 - 30;
      this.name = new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("Name"));
      this.name.setMaxLength(16);
      this.name.setValue(Extras.miniSkin());
      this.name.setHint(Component.literal("Player name, e.g. test (empty = your skin)").withStyle(ChatFormatting.DARK_GRAY));
      this.addRenderableWidget(this.name);
      this.setFocused(this.name);
      this.addRenderableWidget(Button.builder(Component.literal("Use this skin"), b -> this.done(this.name.getValue())).bounds(cx - 100, y + 28, 98, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("My own skin"), b -> this.done("")).bounds(cx + 2, y + 28, 98, 20).build());
   }

   private void done(String skin) {
      String s = skin.trim();
      if (!s.isEmpty() && !s.matches("[A-Za-z0-9_]{1,16}")) {
         return;
      }

      Extras.setMiniSkin(s);
      this.minecraft.setScreen(this.parent);
   }

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         LabUi.sheet(ctx, this.width / 2.0F - 116.0F, this.height / 2.0F - 66.0F, 232.0F, 96.0F, this.openedAt);
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.heading(this.width / 2.0F, this.height / 2.0F - 50.0F, this.title.getString(), null);
         com.astra.gui.lab.Lab.end();
         return;
      }

      ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 50, -1);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
