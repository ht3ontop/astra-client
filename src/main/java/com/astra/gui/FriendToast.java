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
}
