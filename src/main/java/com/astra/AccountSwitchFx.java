package com.astra;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The account switch animation: the screen dims softly, the old account's head slides away to the
 * left while the new one glides in from the right with a little pop, an accent ring fills around it and
 * "Now playing as ..." fades in - then everything fades out again. Drawn over any menu.
 */
public final class AccountSwitchFx {
   private static final long LENGTH = 2100L;
   private static long start;
   private static String from = "";
   private static String to = "";

   private AccountSwitchFx() {
   }

   public static void play(String oldName, String newName) {
      from = oldName == null ? "" : oldName;
      to = newName == null ? "" : newName;
      start = System.currentTimeMillis();
   }

   public static boolean active() {
      return start != 0L && System.currentTimeMillis() - start < LENGTH;
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float easeOut(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private static float easeBack(float t) {
      float c1 = 1.5F;
      float u = t - 1.0F;
      return 1.0F + (c1 + 1.0F) * u * u * u + c1 * u * u;
   }

   public static void render(GuiGraphics ctx) {
      if (!active()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      float ms = System.currentTimeMillis() - start;
      // whole overlay: in over 220 ms, out over the last 420 ms
      float alpha = clamp(ms / 220.0F) * clamp((LENGTH - ms) / 420.0F);
      int w = ctx.guiWidth();
      int h = ctx.guiHeight();
      int accent = MenuTheme.accent() & 0xFFFFFF;
      int accent2 = MenuTheme.accent2() & 0xFFFFFF;
      ctx.fillGradient(0, 0, w, h, Math.round(0xB0 * alpha) << 24 | 0x05060A,
         Math.round(0xD0 * alpha) << 24 | MenuTheme.lerp(0xFF05060A, 0xFF000000 | accent, 0.18F) & 0xFFFFFF);
      int cx = w / 2;
      int cy = h / 2 - 6;
      // a soft glow behind the card that breathes once when the new account lands
      float land = clamp((ms - 760.0F) / 500.0F);
      float glow = (0.35F + 0.65F * (float)Math.sin(Math.PI * land)) * alpha;
      for (int r = 5; r >= 1; r--) {
         int gr = 34 + r * 14;
         MenuTheme.roundR(ctx, cx - gr, cy - gr / 2 - 8, gr * 2, gr, gr / 2, Math.round(18 * glow) << 24 | accent);
      }

      // the card: springs up into place
      int cw = 236;
      int ch = 112;
      float cardIn = easeBack(clamp(ms / 420.0F));
      int cardY = cy - ch / 2 + Math.round((1.0F - cardIn) * 18.0F);
      HudCard.panel(ctx, cx - cw / 2, cardY, cw, ch, 14, alpha, 0.0F, accent);
      int size = 40;
      int hx = cx - size / 2;
      int hy = cardY + 14;
      // the head flips like a card: the old face turns away, the new one turns in
      float flip = clamp((ms - 260.0F) / 620.0F);
      float turn = (float)Math.cos(Math.PI * easeInOut(flip));
      String face = flip < 0.5F || from.isEmpty() ? from : to;
      if (from.isEmpty()) {
         face = to;
         turn = easeOut(clamp((ms - 260.0F) / 400.0F));
      }

      // progress ring around the head: spins while switching, closes when the new account is in
      float spin = (ms / 900.0F) % 1.0F;
      if (flip < 1.0F) {
         arc(ctx, cx, hy + size / 2, size / 2 + 8, spin, 0.28F, Math.round(220 * alpha) << 24 | accent2);
      } else {
         arc(ctx, cx, hy + size / 2, size / 2 + 8, 0.0F, easeOut(clamp((ms - 880.0F) / 380.0F)), Math.round(255 * alpha) << 24 | accent);
      }

      if (!face.isEmpty()) {
         float pop = flip >= 1.0F ? 1.0F + 0.12F * (float)Math.sin(Math.PI * clamp((ms - 880.0F) / 260.0F)) : 1.0F;
         headFlip(ctx, face, hx, hy, size, alpha, Math.abs(turn), pop);
      }

      // little sparks fly out when it lands
      float burst = clamp((ms - 880.0F) / 520.0F);
      if (burst > 0.0F && burst < 1.0F) {
         int sa = Math.round(255 * alpha * (1.0F - burst));
         for (int i = 0; i < 14; i++) {
            double ang = i * Math.PI * 2 / 14 + i * 0.37;
            float d = (size / 2 + 10) + easeOut(burst) * (22 + (i % 3) * 8);
            int px = cx + (int)Math.round(Math.cos(ang) * d);
            int py = hy + size / 2 + (int)Math.round(Math.sin(ang) * d);
            int c = (i % 2 == 0 ? accent : accent2) | sa << 24;
            ctx.fill(px - 1, py - 1, px + 1, py + 1, c);
         }
      }

      // the text
      int ty = hy + size + 14;
      float txt = clamp((ms - 900.0F) / 320.0F);
      if (txt > 0.0F) {
         int a = Math.max(4, Math.round(255 * alpha * txt));
         String line = "Now playing as";
         int dy = Math.round((1.0F - easeOut(txt)) * 6.0F);
         ctx.drawString(font, line, cx - font.width(line) / 2, ty + dy, a << 24 | 0x9AA4AC, false);
         // the name types itself in
         int shown = Math.min(to.length(), Math.max(1, Math.round(to.length() * clamp((ms - 960.0F) / 360.0F))));
         Component full = Component.literal(to).withStyle(ChatFormatting.BOLD);
         Component part = Component.literal(to.substring(0, shown)).withStyle(ChatFormatting.BOLD);
         ctx.drawString(font, part, cx - font.width(full) / 2, ty + 12 + dy, a << 24 | 0xFFFFFF, false);
      } else {
         String line = "Switching account";
         int dots = (int)(ms / 220.0F) % 4;
         int a = Math.max(4, Math.round(200 * alpha));
         ctx.drawString(font, line + ".".repeat(dots), cx - font.width(line + "...") / 2, ty + 6, a << 24 | 0x9AA4AC, false);
      }
   }

   private static float easeInOut(float t) {
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   /** The head squeezed sideways by `turn` (1 = facing you, 0 = edge on), like a card turning. */
   private static void headFlip(GuiGraphics ctx, String name, int x, int y, int size, float alpha, float turn, float scale) {
      if (turn < 0.03F) {
         return;
      }

      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, x + size / 2.0F, y + size / 2.0F);
      com.astra.compat.Gui.scale(ctx, turn * scale, scale);
      com.astra.compat.Gui.translate(ctx, -(x + size / 2.0F), -(y + size / 2.0F));
      head(ctx, name, x, y, size, alpha * (0.55F + 0.45F * turn), 1.0F);
      com.astra.compat.Gui.pop(ctx);
   }

   /** Part of a ring of dots around (cx, cy): from `from` (0..1, top = 0) for `length` of the way round. */
   private static void arc(GuiGraphics ctx, int cx, int cy, int r, float from, float length, int color) {
      int n = 96;
      int base = (color >>> 24) / 6 << 24 | 0xFFFFFF;
      for (int i = 0; i < n; i++) {
         float pos = i / (float)n;
         float rel = Math.floorMod(Math.round((pos - from) * 1000), 1000) / 1000.0F;
         boolean on = rel <= length;
         double ang = -Math.PI / 2 + pos * 2 * Math.PI;
         int x = cx + (int)Math.round(Math.cos(ang) * r);
         int y = cy + (int)Math.round(Math.sin(ang) * r);
         ctx.fill(x - 1, y - 1, x + 1, y + 1, on ? color : base);
      }
   }

   private static void head(GuiGraphics ctx, String name, int x, int y, int size, float alpha, float scale) {
      if (alpha <= 0.02F) {
         return;
      }

      int a = Math.round(255 * Math.min(1.0F, alpha));
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, x + size / 2.0F, y + size / 2.0F);
      com.astra.compat.Gui.scale(ctx, scale, scale);
      com.astra.compat.Gui.translate(ctx, -size / 2.0F, -size / 2.0F);
      MenuTheme.shadow(ctx, 0, 0, size, size, 6, 4, Math.round(60 * alpha));
      Identifier skin = MiniMeFeature.skinTexture(name);
      int tint = a << 24 | 0xFFFFFF;
      if (skin != null) {
         com.astra.compat.Gui.region(ctx, skin, 0, 0, size, size, 8, 8, 8, 8, 64, 64, tint);
         com.astra.compat.Gui.region(ctx, skin, 0, 0, size, size, 40, 8, 8, 8, 64, 64, tint);
      } else {
         int rgb = java.awt.Color.HSBtoRGB(Math.floorMod(name.hashCode(), 360) / 360.0F, 0.45F, 0.85F) & 0xFFFFFF;
         MenuTheme.roundR(ctx, 0, 0, size, size, 6, a << 24 | rgb);
         String i = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
         Font font = Minecraft.getInstance().font;
         ctx.drawString(font, i, size / 2 - font.width(i) / 2, size / 2 - 4, tint, false);
      }

      com.astra.compat.Gui.pop(ctx);
   }

   /** A ring of dots around (cx, cy) filled up to `progress` (0..1), starting at the top. */
   private static void ring(GuiGraphics ctx, int cx, int cy, int r, float progress, int color) {
      int n = 48;
      int lit = Math.round(n * progress);
      for (int i = 0; i < n; i++) {
         double ang = -Math.PI / 2 + i * 2 * Math.PI / n;
         int x = cx + (int)Math.round(Math.cos(ang) * r);
         int y = cy + (int)Math.round(Math.sin(ang) * r);
         int c = i < lit ? color : (color >>> 24) / 5 << 24 | 0xFFFFFF;
         ctx.fill(x - 1, y - 1, x + 1, y + 1, c);
      }
   }
}
