package com.astra.gui;

import com.astra.MenuTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.network.chat.Component;

/**
 * Astra's friend notification: a rounded glass card with the friend's head, their name, a coloured
 * status dot ("is online now", invites, requests...) and a bar that runs down while it shows.
 */
public class FriendToast implements Toast {
   private static final long SHOW = 5000L;
   private final String name;
   private final String text;
   private final int dot;
   private Visibility visibility = Visibility.SHOW;
   private long shownFor;

   public FriendToast(String name, String text) {
      this.name = name;
      this.text = text;
      String low = text.toLowerCase(java.util.Locale.ROOT);
      this.dot = low.contains("online") ? 0xFF4CE08A : low.contains("offline") || low.contains("left") ? 0xFF8A8A96
         : low.contains("invite") || low.contains("join") ? 0xFF5BB8FF : low.contains("request") ? 0xFFFFC857 : MenuTheme.accent() | 0xFF000000;
   }

   @Override
   public Visibility getWantedVisibility() {
      return this.visibility;
   }

   @Override
   public void update(ToastManager manager, long fullyVisibleFor) {
      this.shownFor = fullyVisibleFor;
      if (fullyVisibleFor >= SHOW) {
         this.visibility = Visibility.HIDE;
      }
   }

   @Override
   public int width() {
      return 172;
   }

   @Override
   public int height() {
      return 34;
   }

   @Override
   public void render(GuiGraphics ctx, Font font, long fullyVisibleFor) {
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         this.renderLab(ctx, font);
         return;
      }

      int w = this.width();
      int h = this.height();
      int accent = MenuTheme.accent() | 0xFF000000;
      // card
      MenuTheme.roundR(ctx, 0, 0, w, h, 7, 0xE6121019);
      MenuTheme.outlineR(ctx, 0, 0, w, h, 7, (accent & 0xFFFFFF) | 0x70000000);
      ctx.fill(4, 6, 6, h - 6, accent);
      // the friend's head, big
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, 11.0F, 6.0F);
      com.astra.compat.Gui.scale(ctx, 2.75F, 2.75F);
      ctx.drawString(font, Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(
         com.astra.MiniMods.headProfile(this.name), true)), 0, 0, 0xFFFFFFFF, false);
      com.astra.compat.Gui.pop(ctx);
      // status dot on the head's corner
      ctx.fill(30, 22, 36, 28, 0xFF121019);
      ctx.fill(31, 23, 35, 27, this.dot);
      // name + text
      String shownName = font.plainSubstrByWidth(this.name, w - 50);
      ctx.drawString(font, Component.literal(shownName).withStyle(net.minecraft.ChatFormatting.BOLD), 42, 7, 0xFFFFFFFF, false);
      String shownText = font.plainSubstrByWidth(this.text, w - 50);
      ctx.drawString(font, shownText, 42, 19, 0xFFB4B0C4, false);
      // time left
      float left = 1.0F - Math.min(1.0F, this.shownFor / (float)SHOW);
      ctx.fill(8, h - 3, 8 + Math.round((w - 16) * left), h - 2, (accent & 0xFFFFFF) | 0xB0000000);
   }

   /** The Glass / Graphite card: rounded window, the head in a round well, a status dot and a thin time bar. */
   private void renderLab(GuiGraphics ctx, Font font) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float w = this.width();
      float h = this.height();
      float r = Math.min(d.panelRadius * 0.5F, h / 2.0F);
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.shadow(0.0F, d.seeThrough ? 0.0F : 2.0F, w, h, r, 10.0F, d.shadow, d.seeThrough);
      com.astra.gui.lab.Lab.rect(0.0F, 0.0F, w, h, r, d.window, d.windowLow);
      com.astra.gui.lab.Lab.border(0.0F, 0.0F, w, h, r, 1.0F, d.windowLine, d.windowLineLow);
      com.astra.gui.lab.Lab.rect(6.0F, 6.0F, 22.0F, 22.0F, 7.0F, d.wellFill);
      com.astra.gui.lab.Lab.end();
      // the friend's head (a vanilla sprite)
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, 9.0F, 9.0F);
      com.astra.compat.Gui.scale(ctx, 2.0F, 2.0F);
      ctx.drawString(font, Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(
         com.astra.MiniMods.headProfile(this.name), true)), 0, 0, 0xFFFFFFFF, false);
      com.astra.compat.Gui.pop(ctx);
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.rect(23.0F, 23.0F, 8.0F, 8.0F, 4.0F, d.seeThrough ? 0xFF0C1220 : d.window);
      com.astra.gui.lab.Lab.rect(24.5F, 24.5F, 5.0F, 5.0F, 2.5F, this.dot);
      float tx = 36.0F;
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 8.5F, this.name, w - tx - 8.0F), tx, 12.0F, d.text);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, this.text, w - tx - 8.0F), tx, 22.5F, d.muted);
      float left = 1.0F - Math.min(1.0F, this.shownFor / (float)SHOW);
      float bw = w - 2.0F * r;
      com.astra.gui.lab.Lab.rect(r, h - 3.5F, bw, 1.5F, 0.75F, com.astra.gui.lab.Lab.fade(d.trackOff, 0.7F));
      if (left > 0.0F) {
         com.astra.gui.lab.Lab.rect(r, h - 3.5F, Math.max(1.5F, bw * left), 1.5F, 0.75F, com.astra.gui.lab.Lab.fade(this.dot, 0.9F));
      }

      com.astra.gui.lab.Lab.end();
   }
}
