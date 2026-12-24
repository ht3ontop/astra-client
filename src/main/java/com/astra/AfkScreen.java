package com.astra;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * AFK Screen: after Effects.afkMinutes without any key, click, scroll or mouse move (and with no other
 * menu open), a calm screen shows: the time, how long you've been away, your head and name, drifting
 * stars. Any input closes it again. Only on your screen; nothing is sent to the server.
 */
public final class AfkScreen extends Screen {
   private static long lastInput = System.currentTimeMillis();
   private static double moveX = Double.NaN;
   private static double moveY;
   private final long openedAt = System.currentTimeMillis();
   private final long awaySince;
   private float fade;
   private long lastFrame;

   private AfkScreen(long awaySince) {
      super(Component.literal("AFK"));
      this.awaySince = awaySince;
   }

   /** A key, click or scroll: you're back. */
   public static void activity() {
      lastInput = System.currentTimeMillis();
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof AfkScreen afk && afk.ready()) {
         afk.leave();
      }
   }

   /** The mouse moved: counts only when it really moved (a few pixels), not when the cursor is re-centred. */
   public static void moved(double x, double y) {
      Minecraft mc = Minecraft.getInstance();
      boolean afk = mc.screen instanceof AfkScreen;
      if (Double.isNaN(moveX) || !afk) {
         moveX = x;
         moveY = y;
         lastInput = System.currentTimeMillis();
         return;
      }

      if (Math.abs(x - moveX) + Math.abs(y - moveY) > 6.0) {
         moveX = x;
         moveY = y;
         activity();
      }
   }

   public static void tick(Minecraft mc) {
      if (!Effects.afkScreen || mc.level == null || mc.player == null) {
         lastInput = Math.max(lastInput, System.currentTimeMillis() - 1000L);
         return;
      }

      if (mc.screen != null) {
         // with a menu open (or the AFK screen itself) the timer doesn't run on
         if (!(mc.screen instanceof AfkScreen)) {
            lastInput = System.currentTimeMillis();
         }

         return;
      }

      long now = System.currentTimeMillis();
      if (now - lastInput >= Effects.afkMinutes * 60_000L) {
         moveX = mc.mouseHandler.xpos();
         moveY = mc.mouseHandler.ypos();
         mc.setScreen(new AfkScreen(lastInput));
      }
   }

   private boolean ready() {
      return System.currentTimeMillis() - this.openedAt > 700L;
   }

   private void leave() {
      lastInput = System.currentTimeMillis();
      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return true;
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      long now = System.nanoTime();
      float dt = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      // fades in over about a second
      this.fade = Math.min(1.0F, this.fade + dt * 1.2F);
      float f = this.fade;
      int accent = MenuTheme.accent() & 0xFFFFFF;
      ctx.fillGradient(0, 0, this.width, this.height, Math.round(0xC8 * f) << 24 | 0x06070C,
         Math.round(0xE8 * f) << 24 | MenuTheme.lerp(0xFF06070C, 0xFF000000 | accent, 0.12F) & 0xFFFFFF);
      // drifting stars
      long ms = System.currentTimeMillis();
      for (int i = 0; i < 70; i++) {
         long h = i * 2654435761L;
         float sx = (float)((h & 0xFFFF) / 65535.0 * this.width + ms / (40.0 + i % 7 * 9)) % this.width;
         float sy = (float)((h >>> 16 & 0xFFFF) / 65535.0 * this.height);
         float tw = 0.45F + 0.55F * (float)(0.5 + 0.5 * Math.sin(ms / 600.0 + i));
         int a = Math.round(tw * f * (i % 5 == 0 ? 200 : 110));
         int size = i % 9 == 0 ? 2 : 1;
         ctx.fill((int)sx, (int)sy, (int)sx + size, (int)sy + size, a << 24 | (i % 6 == 0 ? accent : 0xFFFFFF));
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx);
         return;
      }

      Font font = this.font;
      float f = this.fade;
      int alpha = Math.max(4, Math.round(255 * f));
      int accent = MenuTheme.accent() & 0xFFFFFF;
      int cx = this.width / 2;
      int cy = this.height / 2;
      // the clock, big
      String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
      float big = 4.0F;
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, cx, cy - 58);
      com.astra.compat.Gui.scale(ctx, big, big);
      ctx.drawString(font, clock, -font.width(clock) / 2, 0, alpha << 24 | 0xFFFFFF, false);
      com.astra.compat.Gui.pop(ctx);
      // "AFK" pill
      String tag = "AFK";
      int tw = font.width(Component.literal(tag).withStyle(ChatFormatting.BOLD)) + 16;
      int ty = cy - 14;
      MenuTheme.shadow(ctx, cx - tw / 2, ty, tw, 14, 7, 4, Math.round(60 * f));
      MenuTheme.roundR(ctx, cx - tw / 2, ty, tw, 14, 7, Math.round(0xE0 * f) << 24 | accent);
      ctx.drawString(font, Component.literal(tag).withStyle(ChatFormatting.BOLD), cx - tw / 2 + 8, ty + 3, alpha << 24 | 0xFFFFFF, false);
      // how long you've been away
      long away = (System.currentTimeMillis() - this.awaySince) / 1000L;
      String awayText = "Away for " + (away >= 3600 ? away / 3600 + "h " : "") + (away / 60 % 60) + "m " + String.format("%02d", away % 60) + "s";
      ctx.drawString(font, awayText, cx - font.width(awayText) / 2, cy + 6, alpha << 24 | 0xC9D1D7, false);
      // you: head and name on a small card
      Minecraft mc = this.minecraft;
      if (mc != null && mc.player != null) {
         String name = mc.getUser().getName();
         String where = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer";
         int cw = Math.max(font.width(name), font.width(where)) + 40;
         int cardX = cx - cw / 2;
         int cardY = cy + 26;
         HudCard.panel(ctx, cardX, cardY, cw, 28, 8, f, 0.0F, accent);
         PlayerFaceRenderer.draw(ctx, mc.player.getSkin(), cardX + 6, cardY + 6, 16);
         ctx.drawString(font, name, cardX + 28, cardY + 5, alpha << 24 | 0xFFFFFF, false);
         ctx.drawString(font, where, cardX + 28, cardY + 16, alpha << 24 | 0x8E99A2, false);
      }

      // hint, gently pulsing
      String hint = "Press any key or move the mouse to come back";
      float pulse = 0.55F + 0.45F * (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 700.0));
      ctx.drawString(font, hint, cx - font.width(hint) / 2, this.height - 28, Math.max(4, Math.round(170 * f * pulse)) << 24 | 0xFFFFFF, false);
   }

   /** Glass / Graphite: a big sharp clock, an AFK pill, and you on a glass card. */
   private void renderLab(GuiGraphics ctx) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float f = this.fade;
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      Minecraft mc = this.minecraft;
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(f);
      String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
      com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.BOLD, 40.0F, clock, cx, cy - 40.0F, d.text);
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 7.0F, "AFK") + 18.0F;
      com.astra.gui.lab.Lab.shadow(cx - tw / 2.0F, cy - 10.0F, tw, 14.0F, 7.0F, 8.0F, com.astra.gui.lab.Lab.fade(d.accent, 0.35F), false);
      com.astra.gui.lab.Lab.rect(cx - tw / 2.0F, cy - 10.0F, tw, 14.0F, 7.0F, d.accent);
      com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.BOLD, 7.0F, "AFK", cx, cy - 3.0F, d.knobOn);
      long away = (System.currentTimeMillis() - this.awaySince) / 1000L;
      String awayText = "Away for " + (away >= 3600 ? away / 3600 + "h " : "") + (away / 60 % 60) + "m " + String.format("%02d", away % 60) + "s";
      com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 8.0F, awayText, cx, cy + 13.0F, d.muted);
      float cw = 0.0F;
      float cardX = 0.0F;
      float cardY = cy + 28.0F;
      String name = "";
      String where = "";
      boolean you = mc != null && mc.player != null;
      if (you) {
         name = mc.getUser().getName();
         where = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer";
         cw = Math.max(com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, name), com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.0F, where)) + 44.0F;
         cardX = cx - cw / 2.0F;
         com.astra.gui.LabUi.window(cardX, cardY, cw, 30.0F);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, name, cardX + 32.0F, cardY + 10.5F, d.text);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, where, cardX + 32.0F, cardY + 20.5F, d.muted);
      }

      float pulse = 0.55F + 0.45F * (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 700.0));
      com.astra.gui.lab.Lab.alpha(f * pulse);
      com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.5F, "Press any key or move the mouse to come back", cx, this.height - 24.0F, d.text);
      com.astra.gui.lab.Lab.end();
      if (you) {
         PlayerFaceRenderer.draw(ctx, mc.player.getSkin(), Math.round(cardX) + 9, Math.round(cardY) + 7, 16);
      }
   }

   /** Game test: open it right away. */
   public static void openForTest(Minecraft mc) {
      mc.setScreen(new AfkScreen(System.currentTimeMillis() - 312_000L));
   }
}
