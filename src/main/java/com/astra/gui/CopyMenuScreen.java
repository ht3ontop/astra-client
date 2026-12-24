package com.astra.gui;

import com.astra.ChatToolsX;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Chat Tools › Copy Menu: a chat message copied as plain text, with colour codes, as JSON or its time. */
public class CopyMenuScreen extends Screen {
   private final ChatToolsX.Stored msg;
   private String preview = "";

   public CopyMenuScreen(ChatToolsX.Stored msg) {
      super(Component.literal("Copy Menu"));
      this.msg = msg;
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int y = this.height / 2 - 70;
      this.option("Plain text", () -> this.msg.message().getString(), cx - 202, y);
      this.option("Text with & codes", () -> ChatToolsX.withCodes(this.msg.message()), cx + 2, y);
      this.option("JSON", () -> ChatToolsX.json(this.msg.message()), cx - 202, y + 24);
      this.option("Time", () -> ChatToolsX.fullTime(this.msg.time()), cx + 2, y + 24);
      this.option("Unix time", () -> String.valueOf(this.msg.time() / 1000L), cx - 202, y + 48);
      this.option("Unix time (ms)", () -> String.valueOf(this.msg.time()), cx + 2, y + 48);
      this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(cx - 100, y + 84, 200, 20).build());
   }

   private void option(String label, Supplier<String> text, int x, int y) {
      Button b = Button.builder(Component.literal(label), btn -> {
         this.minecraft.keyboardHandler.setClipboard(text.get());
         com.astra.Social.toastOnce(new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(1500L), "Copied", label);
         this.onClose();
      }).bounds(x, y, 200, 20).build();
      this.addRenderableWidget(b);
      this.previews.put(b, text);
   }

   private final java.util.Map<Button, Supplier<String>> previews = new java.util.LinkedHashMap<>();

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         LabUi.sheet(ctx, this.width / 2.0F - 214.0F, this.height / 2.0F - 112.0F, 428.0F, 182.0F, this.openedAt);
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      boolean lab = com.astra.gui.lab.Lab.on();
      if (!lab) {
         ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 96, 0xFFFFFFFF);
      }

      this.preview = this.msg.message().getString();
      for (java.util.Map.Entry<Button, Supplier<String>> e : this.previews.entrySet()) {
         if (e.getKey().isHovered()) {
            this.preview = e.getValue().get();
         }
      }

      String shown = this.font.plainSubstrByWidth(this.preview.replace('\n', ' '), 380);
      if (shown.length() < this.preview.length()) {
         shown = this.font.plainSubstrByWidth(shown, 370) + "…";
      }

      if (lab) {
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.heading(this.width / 2.0F, this.height / 2.0F - 94.0F, this.title.getString(), "Pick how to copy the message");
         float pw = 400.0F;
         float px = this.width / 2.0F - pw / 2.0F;
         float py = this.height / 2.0F + 44.0F;
         com.astra.gui.lab.Lab.rect(px, py, pw, 16.0F, 8.0F, d.control);
         com.astra.gui.lab.Lab.border(px, py, pw, 16.0F, 8.0F, 1.0F, d.controlLine, d.controlLine);
         String flat = this.preview.replace('\n', ' ');
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, flat, pw - 16.0F), this.width / 2.0F, py + 8.0F, d.muted);
         com.astra.gui.lab.Lab.end();
         return;
      }

      ctx.drawCenteredString(this.font, shown, this.width / 2, this.height / 2 + 50, 0xFFB4B0C4);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
