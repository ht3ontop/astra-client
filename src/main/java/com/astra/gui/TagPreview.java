package com.astra.gui;

import com.astra.Extras;
import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** A flat copy of the in-game nametag (style colours + animation) for the nametag settings screen. */
final class TagPreview {
   private TagPreview() {
   }

   /** Draws the name centred at cx / cy (the middle of the line), animated like it is over your head. */
   static void draw(GuiGraphics ctx, Font font, String name, String style, String anim, int cx, int cy, float scale) {
      Component styled = Extras.styled(Component.literal(name), style == null ? "" : style, false);
      List<Component> letters = new ArrayList<>();
      styled.visit((st, text) -> {
         for (int i = 0; i < text.length(); i++) {
            letters.add(Component.literal(String.valueOf(text.charAt(i))).setStyle(st));
         }

         return java.util.Optional.empty();
      }, Style.EMPTY);
      int total = font.width(styled);
      double t = System.currentTimeMillis() / 1000.0;
      float sx = 1.0F;
      float gy = 0.0F;
      switch (anim) {
         case "pulse" -> sx = 1.0F + 0.16F * (float)Math.sin(t * 4.0);
         case "heartbeat" -> {
            double p = t % 1.1;
            sx = 1.0F + 0.22F * (float)(Math.exp(-Math.pow((p - 0.1) * 14, 2)) + 0.7 * Math.exp(-Math.pow((p - 0.32) * 14, 2)));
         }
         case "bounce" -> gy = -(float)Math.abs(Math.sin(t * 4.0)) * 2.5F;
         case "float" -> gy = (float)Math.sin(t * 1.6) * 1.8F;
         default -> {
         }
      }

      float hx = "spin".equals(anim) ? (float)Math.cos(t * 2.5) : sx;
      float hy = "spin".equals(anim) ? 1.0F : sx;
      java.util.Random r = new java.util.Random((long)(t * 30.0));
      float shx = "shake".equals(anim) ? (r.nextFloat() - 0.5F) * 1.6F : 0.0F;
      float shy = "shake".equals(anim) ? (r.nextFloat() - 0.5F) * 1.2F : 0.0F;
      int pad = 4;
      int boxW = (int)((total + pad * 2) * scale) + 6;
      int boxH = (int)(18 * scale);
      AstraScreen.round(ctx, cx - boxW / 2, cy - boxH / 2, boxW, boxH, 0x70000000);
      Gui.push(ctx);
      Gui.translate(ctx, cx + shx * scale, cy + (gy + shy) * scale);
      Gui.scale(ctx, scale * (Math.abs(hx) < 0.05F ? 0.05F : hx), scale * hy);
      float x = -total / 2.0F;
      for (int i = 0; i < letters.size(); i++) {
         float ly = -4.0F;
         if ("wave".equals(anim)) {
            ly += (float)Math.sin(t * 5.0 - i * 0.7) * 2.6F;
         } else if ("sway".equals(anim)) {
            ly += (float)(Math.sin(t * 2.0) * 0.12 * (x + font.width(letters.get(i)) / 2.0F));
         }

         ctx.drawString(font, letters.get(i), Math.round(x), Math.round(ly), -1, true);
         x += font.width(letters.get(i));
      }

      Gui.pop(ctx);
   }
}
